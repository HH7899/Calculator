package com.calculator.app.data.download

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.Log
import android.provider.Settings
import com.calculator.app.data.local.AppDatabase
import com.calculator.app.data.local.dao.DownloadDao
import com.calculator.app.data.local.entity.DownloadEntity
import com.calculator.app.data.remote.dto.NetworkVideoModel
import com.calculator.app.data.remote.dto.WallpaperItem
import com.calculator.app.data.repository.AppRepository
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 视频 / 壁纸下载执行器。
 *
 * 存储策略：全部落盘到应用私有目录（filesDir/calculator_dl、filesDir/calculator_wp），不写入 MediaStore，
 * 系统相册与其他应用均不可见，只能在本应用内查看。
 */
class DownloadManager(
    private val context: Context,
    private val repository: AppRepository,
    private val db: AppDatabase,
) {
    private val client = OkHttpClient.Builder()
        .dns(com.calculator.app.data.remote.V4OnlyDns)
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun videoDir(): File =
        File(context.filesDir, "calculator_dl").apply { if (!exists()) mkdirs() }

    private fun wallpaperDir(): File =
        File(context.filesDir, "calculator_wp").apply { if (!exists()) mkdirs() }

    private fun videoFileName(videoId: String): String =
        "calculator_${videoId.ifBlank { UUID.randomUUID() }}.mp4"

    /** 解析下载记录对应的本地私有文件，存在返回绝对路径，否则 null。 */
    fun resolveLocalVideo(entity: DownloadEntity): String? {
        val vid = entity.title.ifBlank { return null }
        val file = File(videoDir(), videoFileName(vid))
        return if (file.exists()) file.absolutePath else null
    }

    /** 下载一条视频，返回结果提示语（成功/失败）。 */
    suspend fun download(model: NetworkVideoModel): String = withContext(Dispatchers.IO) {
        if (model.url.isBlank()) return@withContext "无效的视频地址"
        val dao = db.downloadDao()

        // 同地址去重：已存在且未失败（0 进行中 / 1 完成）则不再插入第二条；失败记录允许重下。
        val existing = dao.findByPlayUrl(model.url)
        if (existing != null && existing.status != 2) {
            return@withContext "该视频已在下载列表中"
        }

        // 设备标识：对齐原版（deviceId / widevineId 取 android_id，requestId 随机 UUID）。
        val androidId = Settings.Secure.getString(
            context.contentResolver, Settings.Secure.ANDROID_ID
        ) ?: "calculator-device"
        val requestId = UUID.randomUUID().toString()
        runCatching { repository.downloadPermit(androidId, androidId, requestId) }
            .onSuccess { Log.d("Calculator_DOWN", "permit result=$it") }
            .onFailure { Log.e("Calculator_DOWN", "permit failed", it) }

        val fileName = videoFileName(model.videoId)
        val entity = DownloadEntity(
            title = model.videoId.ifBlank { fileName },
            cover = model.thumbnailUrl,
            playUrl = model.url,
            progress = 0,
            status = 0,
        )
        val rowId = dao.insert(entity)

        return@withContext try {
            val req = Request.Builder()
                .url(model.url)
                .header("User-Agent", "TIK/2.0.3 (Android 9; Mi Note 3)")
                .build()
            Log.d("Calculator_DOWN", "start download videoId=${model.videoId} url=${model.url}")
            var localTarget: File? = null
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val body = resp.body ?: throw IOException("响应体为空")
                val total = body.contentLength()
                val outFile = File(videoDir(), fileName)
                FileOutputStream(outFile).use { out ->
                    writeStream(body.source().inputStream(), out, total, dao, entity, rowId)
                }
                localTarget = outFile
            }
            // 优先保留网络清晰封面；仅当网络封面为空时，才从本地视频截帧兜底。
            // （老机型本地截帧易取到开头黑场或转场花屏帧，不覆盖好封面。）
            val thumb = if (entity.cover.isBlank()) {
                runCatching { extractThumb(localTarget, rowId) }.getOrNull()
            } else null
            dao.update(entity.copy(id = rowId, progress = 100, status = 1, cover = thumb ?: entity.cover))
            Log.d("Calculator_DOWN", "download done $fileName thumb=${thumb != null} netCover=${entity.cover.isNotBlank()}")
            "已保存到本地"
        } catch (e: Exception) {
            Log.e("Calculator_DOWN", "download failed", e)
            dao.update(entity.copy(id = rowId, status = 2))
            "下载失败：${e.message ?: "网络错误"}"
        }
    }

    /** 从本地视频取代表帧，压缩为缓存 JPG，返回绝对路径；失败或黑帧返回 null（回退网络封面）。 */
    private fun extractThumb(local: File?, rowId: Long): String? {
        local ?: return null
        val retriever = MediaMetadataRetriever()
        var bmp: Bitmap? = null
        try {
            retriever.setDataSource(local.absolutePath)
            // 取总时长 1/4 处的关键帧，避开开头黑场；取不到再退回首帧。
            val durationMs = runCatching {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            }.getOrNull() ?: 0L
            val targetUs = (durationMs * 1000L / 4).coerceAtLeast(1L)
            bmp = runCatching {
                retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull() ?: retriever.frameAtTime ?: return null
            if (isDarkFrame(bmp)) {
                Log.d("Calculator_DOWN", "thumb frame dark, fallback network cover")
                return null
            }
            val out = File(context.cacheDir, "thumb_$rowId.jpg")
            FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.JPEG, 70, it) }
            return out.absolutePath
        } catch (e: Exception) {
            Log.e("Calculator_DOWN", "extractThumb failed", e)
            return null
        } finally {
            bmp?.recycle()
            retriever.release()
        }
    }

    /** 缩小到 8x8 采样平均亮度，低于阈值判定为黑帧（避开视频开头黑场/渐变）。 */
    private fun isDarkFrame(bmp: Bitmap): Boolean {
        val w = 8.coerceAtMost(bmp.width)
        val h = 8.coerceAtMost(bmp.height)
        if (w <= 0 || h <= 0) return true
        val small = Bitmap.createScaledBitmap(bmp, w, h, true)
        var sum = 0L
        var count = 0
        try {
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val px = small.getPixel(x, y)
                    val r = (px ushr 16) and 0xFF
                    val g = (px ushr 8) and 0xFF
                    val b = px and 0xFF
                    sum += (r + g + b) / 3
                    count++
                }
            }
        } finally {
            if (small != bmp) small.recycle()
        }
        val avg = if (count > 0) sum / count else 255L
        return avg < 24
    }

    private suspend fun writeStream(
        input: InputStream,
        out: OutputStream,
        total: Long,
        dao: DownloadDao,
        entity: DownloadEntity,
        rowId: Long,
    ) {
        val buf = ByteArray(64 * 1024)
        var read: Int
        var downloaded = 0L
        while (input.read(buf).also { read = it } != -1) {
            out.write(buf, 0, read)
            downloaded += read
            if (total > 0) {
                val pct = (downloaded * 100 / total).toInt()
                dao.update(entity.copy(id = rowId, progress = pct, status = 0))
            }
        }
        out.flush()
    }

    /** 保存壁纸到应用私有目录（不进系统相册），返回结果提示语。 */
    suspend fun saveWallpaper(item: WallpaperItem): String = withContext(Dispatchers.IO) {
        val url = item.url.ifBlank { item.thumb }
        if (url.isBlank()) return@withContext "无效的壁纸地址"
        val ext = when {
            url.endsWith(".png", true) -> "png"
            url.endsWith(".webp", true) -> "webp"
            url.endsWith(".jpg", true) || url.endsWith(".jpeg", true) -> "jpg"
            else -> "jpg"
        }
        val fileName = "wp_${item.id.ifBlank { UUID.randomUUID() }}.$ext"
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "TIK/2.0.3 (Android 9; Mi Note 3)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val body = resp.body ?: throw IOException("响应体为空")
                val outFile = File(wallpaperDir(), fileName)
                FileOutputStream(outFile).use { out ->
                    body.source().inputStream().copyTo(out)
                }
            }
            "已保存到本地"
        } catch (e: Exception) {
            Log.e("Calculator_DOWN", "wallpaper save failed", e)
            "保存失败：${e.message ?: "网络错误"}"
        }
    }
}
