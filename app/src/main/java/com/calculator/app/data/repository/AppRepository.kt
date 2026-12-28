package com.calculator.app.data.repository

import android.util.Log
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import com.calculator.app.CalculatorApplication
import com.calculator.app.data.local.AppDatabase
import com.calculator.app.data.local.entity.*
import com.calculator.app.data.remote.ApiService
import com.calculator.app.data.remote.dto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * 仓库层：界面只通过本类访问接口与本地库。
 * JSON 在这里手动编码 / 解码，不依赖 Retrofit 转换器。
 */
class AppRepository(
    private val api: ApiService,
    private val db: AppDatabase,
) {
    companion object {
        /** 免费 MCP 热榜网关（无状态、免 key）：返回微博/抖音等平台热搜 JSON。 */
        private const val HOT_MCP_URL = "https://mcp.pianam.cn/hot-mcp/mcp"
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val jsonType = "application/json".toMediaType()
    private val emptyBody = "{}".toRequestBody(jsonType)

    private fun <T> encodeBody(serializer: kotlinx.serialization.SerializationStrategy<T>, value: T): RequestBody =
        json.encodeToString(serializer, value).toRequestBody(jsonType)

    private inline fun <reified T> Response<ResponseBody>.parse(): T? {
        val raw = body()?.string() ?: return null
        return runCatching { json.decodeFromString<T>(raw) }.getOrNull()
    }

    // ---------- 接口 ----------

    /** v2/api/announcement 公告。 */
    suspend fun announcements(): List<Announcement> =
        api.announcement(emptyBody).parse<ApiEnvelope<List<Announcement>>>()?.data.orEmpty()

    /** v2/api/tools/categories 内置分类。 */
    suspend fun builtInCategories(): List<BuiltInApiResponse> =
        api.builtInCategories(emptyBody).parse<ApiEnvelope<List<BuiltInApiResponse>>>()?.data.orEmpty()

    /** v2/api/url 分类视频列表。解析失败（HTTP 错误/返回非 JSON）时抛出，供上层走错误空态。 */
    suspend fun videoList(category: Int, count: Int): List<NetworkVideoModel> {
        val body = encodeBody(serializer<VideoListRequest>(), VideoListRequest(category, count))
        val parsed = api.videoList(body).parse<VideoResponse>()
            ?: throw IllegalStateException("视频接口不可用")
        return parsed.data.orEmpty()
    }

    private val sourceClient by lazy {
        OkHttpClient.Builder()
            .dns(com.calculator.app.data.remote.V4OnlyDns)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * 第三方随机 mp4 源模式：
     *  - direct：源直链 302 到 mp4，每条包装源地址，播放器跟随重定向取真实 mp4；
     *  - json：先 GET 源端点，解析 JSON 取视频直链字段（pic/url/video/data.url/data.video）。
     * videoId 随机去重。
     */
    suspend fun sourceVideos(sourceUrl: String, count: Int, kind: String = "direct"): List<NetworkVideoModel> =
        withContext(Dispatchers.IO) {
            when {
                kind == "local" -> localVideos(sourceUrl, count)
                kind != "json" -> {
                    List(count) {
                        NetworkVideoModel(
                            videoId = java.util.UUID.randomUUID().toString(),
                            url = sourceUrl,
                            category = 0,
                        )
                    }
                }
                else -> {
                    val out = mutableListOf<NetworkVideoModel>()
                    val seen = mutableSetOf<String>()
                    repeat(count) {
                        val (mp4, pic) = runCatching { resolveJsonMp4(sourceUrl) }.getOrNull() ?: (null to null)
                        if (mp4 != null && mp4 !in seen) {
                            seen.add(mp4)
                            out.add(NetworkVideoModel(videoId = java.util.UUID.randomUUID().toString(), url = mp4, category = 0, thumbnailUrl = pic ?: ""))
                        }
                    }
                    out
                }
            }
        }

    /** 本地打包清单（assets/local_videos/<cat>.txt，每行一条 mp4 直链）：随机抽取 count 条，当批去重。 */
    private fun localVideos(catId: String, count: Int): List<NetworkVideoModel> {
        val urls = runCatching {
            CalculatorApplication.instance.assets.open("local_videos/$catId.txt")
                .bufferedReader().use { it.readLines() }
                .filter { it.startsWith("http") }
        }.getOrElse { emptyList() }
        if (urls.isEmpty()) return emptyList()
        val pool = urls.toMutableList()
        val rng = java.util.Random()
        val out = mutableListOf<NetworkVideoModel>()
        repeat(count) {
            if (pool.isEmpty()) return@repeat
            val u = pool.removeAt(rng.nextInt(pool.size))
            out.add(NetworkVideoModel(videoId = java.util.UUID.randomUUID().toString(), url = u, category = 0))
        }
        return out
    }

    /** GET json 端点并从常见字段路径提取 mp4 直链与封面图。返回 (mp4, pic)。 */
    private fun resolveJsonMp4(url: String): Pair<String?, String?> {
        val resp = sourceClient.newCall(
            Request.Builder().url(url).header("User-Agent", "TIK/2.0.3 (Android 9; Mi Note 3)").build()
        ).execute()
        val raw = resp.body?.string() ?: return null to null
        val root = runCatching { json.parseToJsonElement(raw) as? kotlinx.serialization.json.JsonObject }.getOrNull() ?: return null to null
        val data = root["data"] as? kotlinx.serialization.json.JsonObject
        val mp4Candidates = listOf(root["url"], root["video"], data?.let { it["url"] }, data?.let { it["video"] })
        val picCandidates = listOf(root["pic"], root["cover"], root["thumb"], data?.let { it["pic"] }, data?.let { it["cover"] })
        val mp4 = mp4Candidates.filterNotNull().map { it.toString().trim('"') }.firstOrNull { it.startsWith("http") }
        val pic = picCandidates.filterNotNull().map { it.toString().trim('"') }.firstOrNull { it.startsWith("http") }
        return mp4 to pic
    }

    /**
     * 实时热点：官方后端 v2/api/tools/hot 已不下发有效榜单，改走免费 MCP 网关
     * （无状态、无需 key）拉微博热搜、抖音热搜，归一化为 HotListSource。任一源失败不影响另一个。
     */
    suspend fun hotTrending(): List<HotListSource> = withContext(Dispatchers.IO) {
        val result = mutableListOf<HotListSource>()
        listOf("weibo" to "微博热搜", "douyin" to "抖音热搜").forEach { (platform, label) ->
            runCatching { fetchHotTrending(platform, label) }.getOrNull()?.let { result.add(it) }
        }
        result
    }

    private fun fetchHotTrending(platform: String, label: String): HotListSource? {
        val payload =
            """{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"hot.query_hot_trending","arguments":{"platform":"$platform","limit":20}}}"""
        val req = Request.Builder()
            .url(HOT_MCP_URL)
            .header("Accept", "application/json, text/event-stream")
            .header("User-Agent", "TIK/2.0.3 (Android 9; Mi Note 3)")
            .post(payload.toRequestBody(jsonType))
            .build()
        val resp = sourceClient.newCall(req).execute()
        val raw = resp.body?.string() ?: return null

        val envelope = json.parseToJsonElement(raw) as? JsonObject ?: return null
        val content = (envelope["result"] as? JsonObject)?.get("content") as? JsonArray ?: return null
        val text = (content.firstOrNull() as? JsonObject)?.get("text") as? JsonPrimitive ?: return null
        val inner = json.parseToJsonElement(text.content) as? JsonObject ?: return null
        val time = (inner["updated_at"] as? JsonPrimitive)?.content.orEmpty()
        val items = (inner["items"] as? JsonArray)?.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val t = (o["title"] as? JsonPrimitive)?.content.orEmpty()
            val u = (o["url"] as? JsonPrimitive)?.content.orEmpty()
            val r = (o["rank"] as? JsonPrimitive)?.content?.toIntOrNull() ?: 0
            val h = (o["hot"] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
            if (t.isBlank()) null else HotListItem(title = t, url = u, rank = r, hot = h)
        }.orEmpty()
        if (items.isEmpty()) return null
        return HotListSource(platform = label, time = time, items = items)
    }

    /** v2/api/categories 分类模型。 */
    suspend fun categories(): List<CategoryModel> =
        api.categories(emptyBody).parse<CategoryResponse>()?.data.orEmpty()

    /** v2/api/tools/wallpaper/categories 壁纸分类分组。 */
    suspend fun wallpaperCategories(): List<WallpaperCategory> {
        val body = "{}".toRequestBody(jsonType)
        return api.wallpaperCategories(body).parse<ApiEnvelope<List<WallpaperCategory>>>()?.data.orEmpty()
    }

    /** v2/api/tools/wallpaper/list 壁纸列表。 */
    suspend fun wallpaperList(type: String?, tag: String?, page: Int, limit: Int): WallpaperListData? {
        val body = encodeBody(
            serializer<WallpaperListRequest>(),
            WallpaperListRequest(type, tag, page, limit)
        )
        return api.wallpaperList(body).parse<ApiEnvelope<WallpaperListData>>()?.data
    }

    /** v2/api/tools/parse 链接解析。 */
    suspend fun parse(url: String): ParseData? {
        val body = encodeBody(serializer<ParseRequest>(), ParseRequest(url))
        return api.parse(body).parse<ApiEnvelope<ParseData>>()?.data
    }

    /** v2/api/check-update 版本检查。 */
    suspend fun checkUpdate(versionCode: Int): SystemData? {
        val body = encodeBody(serializer<SystemCheckRequest>(), SystemCheckRequest(versionCode))
        return api.checkUpdate(body).parse<ApiEnvelope<SystemData>>()?.data
    }

    /** v2/api/share/content 分享文案。 */
    suspend fun shareContent(): String =
        api.shareContent(emptyBody).parse<ApiEnvelope<ShareContentData>>()?.data?.shareText.orEmpty()

    /**
     * 专属详情数据源探测（临时调试）：遍历反编译 nc1 全部候选端点，把解密后原始 JSON
     * 打到 O_PROBE，供真机 logcat 判读详情屏真实走哪个端点 / 返回结构。
     */
    suspend fun probeSecretEndpoints(secretId: Int) {
        val tag = "Calculator_PROBE"
        Log.d(tag, "=== probe start secretId=$secretId ===")
        dumpProbe(tag, "share/content") { api.shareContent(emptyBody) }
        dumpProbe(tag, "categories") { api.categories(emptyBody) }
        dumpProbe(tag, "tools/categories") { api.builtInCategories(emptyBody) }
        dumpProbe(tag, "wallpaper/categories") { api.wallpaperCategories(emptyBody) }
        dumpProbe(tag, "announcement") { api.announcement(emptyBody) }
        val idBody = json.encodeToString(serializer<SecretProbeRequest>(), SecretProbeRequest(secretId))
            .toRequestBody(jsonType)
        dumpProbe(tag, "share/content#id") { api.shareContent(idBody) }
        dumpProbe(tag, "categories#id") { api.categories(idBody) }
        Log.d(tag, "=== probe end ===")
    }

    private suspend fun dumpProbe(
        tag: String,
        name: String,
        call: suspend () -> Response<ResponseBody>,
    ) {
        runCatching { call() }.onSuccess { resp ->
            val raw = resp.body()?.string() ?: "<null>"
            Log.d(tag, "[$name] code=${resp.code()} len=${raw.length}")
            Log.d(tag, "[$name] raw=${raw.take(3000)}")
        }.onFailure {
            Log.e(tag, "[$name] fail=${it.javaClass.simpleName}: ${it.message}")
        }
    }

    /** v2/api/download/permit 下载许可。 */
    suspend fun downloadPermit(deviceId: String, widevineId: String, requestId: String): DownloadPermitData? {
        val body = encodeBody(
            serializer<DownloadPermitRequest>(),
            DownloadPermitRequest(deviceId, widevineId, requestId)
        )
        return api.downloadPermit(body).parse<ApiEnvelope<DownloadPermitData>>()?.data
    }

    /** v2/api/report-invalid 举报失效视频。 */
    suspend fun reportInvalid(videoId: String, reason: String): Boolean {
        val body = encodeBody(
            serializer<ReportInvalidRequest>(),
            ReportInvalidRequest(videoId, reason)
        )
        return api.reportInvalid(body).isSuccessful
    }

    // ---------- 本地库 ----------

    val downloads: Flow<List<DownloadEntity>> = db.downloadDao().all()
    val apiFavorites: Flow<List<ApiVideoFavoriteEntity>> = db.apiVideoFavoriteDao().all()
    val categoryFavorites: Flow<List<CategoryVideoFavoriteEntity>> = db.categoryVideoFavoriteDao().all()
    val wallpaperFavorites: Flow<List<WallpaperFavoriteEntity>> = db.wallpaperFavoriteDao().all()
    // 浏览历史仅保留本次会话（进程内存），退出/重启 App 后即清空；点赞/收藏/下载仍持久化全量。
    private val _sessionHistory = MutableStateFlow<List<HistoryEntity>>(emptyList())
    private val _sessionApiHistory = MutableStateFlow<List<ApiVideoHistoryEntity>>(emptyList())
    private val _sessionWallpaperHistory = MutableStateFlow<List<WallpaperHistoryEntity>>(emptyList())
    val wallpaperHistory: Flow<List<WallpaperHistoryEntity>> = _sessionWallpaperHistory
    val history: Flow<List<HistoryEntity>> = _sessionHistory
    val apiHistory: Flow<List<ApiVideoHistoryEntity>> = _sessionApiHistory
    val apiConfigs: Flow<List<ApiConfigEntity>> = db.apiConfigDao().all()

    /** 添加自定义接口，返回新记录 id。 */
    suspend fun addApiConfig(name: String, url: String): Long =
        db.apiConfigDao().insert(ApiConfigEntity(name = name, url = url, source = "custom"))

    /** 删除自定义接口。 */
    suspend fun deleteApiConfig(item: ApiConfigEntity) = db.apiConfigDao().delete(item)

    /** 测试接口可达性：跟随重定向，2xx/3xx 视为有效。 */
    suspend fun testApiUrl(url: String): Boolean = withContext(Dispatchers.IO) {
        val client = OkHttpClient.Builder()
            .dns(com.calculator.app.data.remote.V4OnlyDns)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        runCatching {
            client.newCall(
                Request.Builder().url(url).header("User-Agent", "TIK/2.0.3 (Android 9; Mi Note 3)").build()
            ).execute().use { resp -> resp.isSuccessful || resp.code in 300..399 }
        }.getOrDefault(false)
    }

    /** 测试 OI1 分类流可达性：拉取单条列表，非空即视为有效。 */
    suspend fun testCategoryFeed(category: Int): Boolean = withContext(Dispatchers.IO) {
        runCatching { videoList(category, 1).isNotEmpty() }
            .onFailure { Log.e("Calculator_PROBE", "category $category probe fail", it) }
            .getOrDefault(false)
    }

    /** 收藏切换：已收藏则取消，未收藏则入库；返回切换后是否处于收藏态。 */
    suspend fun toggleApiFavorite(model: NetworkVideoModel): Boolean {
        val dao = db.apiVideoFavoriteDao()
        val existing = dao.findByVideoId(model.videoId)
        return if (existing != null) {
            dao.delete(existing)
            false
        } else {
            dao.insert(
                ApiVideoFavoriteEntity(
                    videoId = model.videoId,
                    title = model.videoId.ifBlank { model.url },
                    cover = model.thumbnailUrl,
                    playUrl = model.url,
                )
            )
            true
        }
    }

    /** 分类视频收藏切换：已收藏则取消，未收藏则入库；返回切换后是否处于收藏态。 */
    suspend fun toggleCategoryFavorite(model: NetworkVideoModel): Boolean {
        val dao = db.categoryVideoFavoriteDao()
        val existing = dao.findByCategoryId(model.videoId)
        return if (existing != null) {
            dao.delete(existing)
            false
        } else {
            dao.insert(
                CategoryVideoFavoriteEntity(
                    categoryId = model.videoId,
                    title = model.videoId.ifBlank { model.url },
                    cover = model.thumbnailUrl,
                    playUrl = model.url,
                )
            )
            true
        }
    }

    /** 壁纸收藏切换：已收藏则取消，未收藏则入库；返回切换后是否处于收藏态。 */
    suspend fun toggleWallpaperFavorite(item: WallpaperItem): Boolean {
        val dao = db.wallpaperFavoriteDao()
        val existing = dao.findByWallpaperId(item.id)
        return if (existing != null) {
            dao.delete(existing)
            false
        } else {
            dao.insert(
                WallpaperFavoriteEntity(
                    wallpaperId = item.id,
                    title = item.tags.ifBlank { item.id },
                    coverUrl = item.thumb.ifBlank { item.url },
                    url = item.url,
                    thumb = item.thumb,
                )
            )
            true
        }
    }

    /** 壁纸是否已收藏（一次性查询）。 */
    suspend fun isWallpaperFavorite(id: String): Boolean =
        db.wallpaperFavoriteDao().findByWallpaperId(id) != null

    /** 写入壁纸浏览历史（仅本次会话内存）；同 wallpaperId 去重，新记录置顶。 */
    suspend fun addWallpaperHistory(item: WallpaperItem) = withContext(Dispatchers.IO) {
        val record = WallpaperHistoryEntity(
            wallpaperId = item.id,
            title = item.tags.ifBlank { item.id },
            coverUrl = item.thumb.ifBlank { item.url },
            url = item.url,
            thumb = item.thumb,
        )
        _sessionWallpaperHistory.update { list ->
            list.filterNot { it.wallpaperId == item.id }.toMutableList().apply { add(0, record) }
        }
    }

    /** 清空壁纸浏览历史（仅本次会话内存）。 */
    suspend fun clearWallpaperHistory() {
        _sessionWallpaperHistory.update { emptyList() }
    }

    /** 播放时写入浏览历史（仅本次会话内存）；同 videoId 去重，新记录置顶。sourceType: category / api。 */
    suspend fun addHistory(model: NetworkVideoModel, sourceType: String) = withContext(Dispatchers.IO) {
        val title = model.videoId.ifBlank { model.url }
        if (sourceType == "api") {
            val record = ApiVideoHistoryEntity(
                videoId = model.videoId,
                title = title,
                cover = model.thumbnailUrl,
                playUrl = model.url,
            )
            _sessionApiHistory.update { list ->
                list.filterNot { it.videoId == model.videoId }.toMutableList().apply { add(0, record) }
            }
        } else {
            val record = HistoryEntity(
                videoId = model.videoId,
                title = title,
                cover = model.thumbnailUrl,
                playUrl = model.url,
                sourceType = "category",
            )
            _sessionHistory.update { list ->
                list.filterNot { it.videoId == model.videoId }.toMutableList().apply { add(0, record) }
            }
        }
    }

    /** 清空收藏：0 分类视频 1 接口视频 2 壁纸。 */
    suspend fun clearFavorites(tab: Int) = withContext(Dispatchers.IO) {
        when (tab) {
            0 -> db.categoryVideoFavoriteDao().clearAll()
            1 -> db.apiVideoFavoriteDao().clearAll()
            else -> db.wallpaperFavoriteDao().clearAll()
        }
    }

    /** 清空全部收藏（分类视频 + 接口视频 + 壁纸）。 */
    suspend fun clearFavoritesAll() = withContext(Dispatchers.IO) {
        db.categoryVideoFavoriteDao().clearAll()
        db.apiVideoFavoriteDao().clearAll()
        db.wallpaperFavoriteDao().clearAll()
    }

    /** 清空历史：0 分类视频 1 接口视频（仅本次会话内存）。 */
    suspend fun clearHistory(tab: Int) = withContext(Dispatchers.IO) {
        if (tab == 0) _sessionHistory.update { emptyList() } else _sessionApiHistory.update { emptyList() }
    }

    /** 清空全部历史（分类视频 + 接口视频，仅本次会话内存）。 */
    suspend fun clearHistoryAll() = withContext(Dispatchers.IO) {
        _sessionHistory.update { emptyList() }
        _sessionApiHistory.update { emptyList() }
    }

    /** 在线取视频首帧，压缩为缓存 JPG，返回本地绝对路径；取不到返回 null。 */
    private fun remoteThumb(videoId: String, url: String): String? {
        if (!url.startsWith("http")) return null
        val tmp = File(CalculatorApplication.instance.cacheDir, "thumb_src_${videoId.hashCode()}.mp4")
        val out = File(CalculatorApplication.instance.cacheDir, "thumb_${videoId.hashCode()}.jpg")
        var bmp: Bitmap? = null
        var retriever: MediaMetadataRetriever? = null
        var code = -1
        var contentType = ""
        var totalBytes = 0L
        return try {
            // retriever 直连 URL 会被防盗链/重定向阻断，先经 OkHttp（带 UA、跟随重定向、强制 v4）
            // 把首段拉到本地临时文件，再由 retriever 读本地文件截首帧（与下载链路同一可行路径）。
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "TIK/2.0.3 (Android 9; Mi Note 3)")
                .build()
            val downloaded = sourceClient.newCall(req).execute().use { resp ->
                code = resp.code
                contentType = resp.body?.contentType()?.toString().orEmpty()
                if (!resp.isSuccessful) {
                    Log.e("Calculator_THUMB", "remoteThumb http $code id=$videoId ct=$contentType")
                    return null
                }
                // 非视频响应（404 JSON / WAF 挑战页）不进截帧，避免 retriever 抛异常。
                if (!contentType.startsWith("video") && !contentType.contains("octet-stream")) {
                    Log.e("Calculator_THUMB", "remoteThumb non-video ct=$contentType id=$videoId")
                    return null
                }
                val body = resp.body ?: return null
                body.source().inputStream().use { input ->
                    FileOutputStream(tmp).use { o ->
                        val buf = ByteArray(64 * 1024)
                        // 放宽到 8MB，覆盖 moov 落在中后段的 mp4；短视频整段也会读完。
                        while (totalBytes < 8L * 1024 * 1024) {
                            val r = input.read(buf)
                            if (r == -1) break
                            o.write(buf, 0, r)
                            totalBytes += r
                        }
                    }
                }
                tmp.length()
            }
            if (downloaded < 1024) {
                Log.e("Calculator_THUMB", "remoteThumb too small bytes=$totalBytes id=$videoId")
                return null
            }
            retriever = MediaMetadataRetriever()
            retriever.setDataSource(tmp.absolutePath)
            // 首帧取不到时往后找最近关键帧：部分流 0 时刻无可解码帧。
            bmp = listOf(0L, 200_000L, 500_000L, 1_000_000L, 2_000_000L, 3_000_000L).firstNotNullOfOrNull {
                retriever.getFrameAtTime(it, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } ?: run {
                Log.e("Calculator_THUMB", "remoteThumb no frame id=$videoId bytes=$totalBytes")
                return null
            }
            // 缩略图按宽 480 等比缩放，压低缓存体积与内存占用。
            val raw = bmp!!
            val targetW = 480
            val scaled = if (raw.width > targetW) {
                val scale = targetW.toFloat() / raw.width
                val s = Bitmap.createScaledBitmap(raw, targetW, (raw.height * scale).toInt(), true)
                if (s != raw) raw.recycle()
                s
            } else raw
            FileOutputStream(out).use { scaled.compress(Bitmap.CompressFormat.JPEG, 70, it) }
            if (scaled != raw) scaled.recycle()
            retriever.release()
            tmp.delete()
            out.absolutePath
        } catch (e: Exception) {
            Log.e("Calculator_THUMB", "remoteThumb fail id=$videoId code=$code bytes=$totalBytes ct=$contentType", e)
            null
        } finally {
            bmp?.recycle()
            retriever?.release()
            if (tmp.exists()) tmp.delete()
        }
    }

    /**
     * 回填收藏/历史里空封面：后端流不下发封面图，这里对每条在线视频取首帧落缓存并更新记录；
     * 取不到首帧的保留原空封面，页面仍走占位兜底。
     */
    suspend fun backfillEmptyCovers() = withContext(Dispatchers.IO) {
        var ok = 0
        var total = 0
        suspend fun tryFill(cover: String, url: String, id: String, fill: suspend (String) -> Unit) {
            if (cover.isBlank() && url.isNotBlank()) {
                total++
                remoteThumb(id, url)?.let { fill(it); ok++ }
            }
        }
        for (h in db.historyDao().all().first()) {
            tryFill(h.cover, h.playUrl, h.videoId) { db.historyDao().updateCover(h.videoId, it) }
        }
        for (h in db.apiVideoHistoryDao().all().first()) {
            tryFill(h.cover, h.playUrl, h.videoId) { db.apiVideoHistoryDao().updateCover(h.videoId, it) }
        }
        for (f in db.apiVideoFavoriteDao().all().first()) {
            tryFill(f.cover, f.playUrl, f.videoId) { db.apiVideoFavoriteDao().updateCover(f.videoId, it) }
        }
        for (f in db.categoryVideoFavoriteDao().all().first()) {
            tryFill(f.cover, f.playUrl, f.categoryId) { db.categoryVideoFavoriteDao().updateCover(f.categoryId, it) }
        }
        Log.e("Calculator_THUMB", "backfill done total=$total ok=$ok")
    }
}
