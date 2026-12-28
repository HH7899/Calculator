package com.calculator.app.tools.page

import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.calculator.app.ui.common.AppInput
import com.calculator.app.ui.common.GhostButton
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.common.PrimaryButton
import com.calculator.app.ui.common.SectionCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 二维码生成（对齐原版 QrCodeGenerateScreen）：
 * 输入文本/链接，本地用 zxing 编码成二维码 Bitmap，可保存到 Pictures/QRCode 相册。
 */
@Composable
fun QrCodeScreen(nav: NavHostController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var generating by remember { mutableStateOf(false) }

    fun generate() {
        if (text.isBlank()) return
        generating = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { encodeQr(text.trim(), 512) }
            bitmap = result
            generating = false
        }
    }

    fun save() {
        val bmp = bitmap ?: return
        scope.launch {
            val ok = withContext(Dispatchers.IO) { saveQrBitmap(context, bmp) }
            Toast.makeText(context, if (ok) "二维码已保存到相册" else "保存失败", Toast.LENGTH_SHORT).show()
        }
    }

    PageScaffold("二维码生成", nav) {
        SectionCard(title = "输入文本或链接生成二维码", titleGray = true) {
            AppInput(value = text, placeholder = "请输入文本或链接", onValueChange = { text = it }, minLines = 4)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GhostButton("清空", enabled = text.isNotEmpty(), modifier = Modifier.weight(1f)) {
                    text = ""
                    bitmap = null
                }
                GhostButton(
                    if (generating) "生成中..." else "生成",
                    enabled = text.isNotBlank() && !generating,
                    modifier = Modifier.weight(1f),
                ) { generate() }
            }
        }

        Spacer(Modifier.height(16.dp))

        bitmap?.let { bmp ->
            SectionCard(title = "二维码预览") {
                Box(
                    Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "二维码",
                        modifier = Modifier.size(240.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                PrimaryButton("保存到相册", enabled = true, modifier = Modifier.fillMaxWidth()) { save() }
            }
            Spacer(Modifier.height(16.dp))
        }

        SectionCard(title = "使用说明") {
            Text("• 输入文本或网址链接", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text("• 点击生成按钮创建二维码", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text("• 支持保存二维码到相册", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** zxing 编码文本为二维码 Bitmap（黑码白底）。 */
private fun encodeQr(content: String, size: Int): Bitmap? {
    return runCatching {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
        )
        val matrix: BitMatrix = MultiFormatWriter().encode(
            content, BarcodeFormat.QR_CODE, size, size, hints
        )
        matrixToBitmap(matrix)
    }.getOrNull()
}

private fun matrixToBitmap(matrix: BitMatrix): Bitmap {
    val w = matrix.width
    val h = matrix.height
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val fg = 0xFF000000.toInt()
    val bg = 0xFFFFFFFF.toInt()
    val pixels = IntArray(w * h)
    for (y in 0 until h) {
        val row = y * w
        for (x in 0 until w) {
            pixels[row + x] = if (matrix[x, y]) fg else bg
        }
    }
    bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    return bmp
}

/** 保存二维码到 Pictures/QRCode（对齐原版 vg case5），返回是否成功。 */
private fun saveQrBitmap(context: android.content.Context, bitmap: Bitmap): Boolean {
    val fileName = "QRCode_${System.currentTimeMillis()}.png"
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/QRCode")
            }
            val resolver = context.contentResolver
            val uri: Uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: return false
            true
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "QRCode")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.DATA, file.absolutePath)
            }
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            true
        }
    } catch (e: Exception) {
        false
    }
}
