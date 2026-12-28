package com.calculator.app.profile.page

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.common.PrimaryButton
import com.calculator.app.ui.common.SectionCard
import com.calculator.app.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun CacheScreen(nav: NavHostController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var videoBytes by remember { mutableStateOf(0L) }
    var imageBytes by remember { mutableStateOf(0L) }

    suspend fun refresh() = withContext(Dispatchers.IO) {
        val cache = context.cacheDir
        var img = 0L
        var other = 0L
        cache.listFiles()?.forEach { child ->
            val size = dirSize(child)
            if (child.name.contains("coil", true) || child.name.contains("image", true)) {
                img += size
            } else {
                other += size
            }
        }
        imageBytes = img
        videoBytes = other
    }

    LaunchedEffect(Unit) { refresh() }

    PageScaffold("缓存管理", nav) {
        SectionCard(title = "缓存使用情况") {
            val total = videoBytes + imageBytes
            CacheRow("当前缓存", formatSize(total))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(
                    "视频缓存: ${formatSize(videoBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "图片缓存: ${formatSize(imageBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionCard(title = "缓存清理") {
            Text(
                "将删除所有已缓存的视频和图片数据，不会删除已下载的视频。",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton("清除所有缓存") {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                    }
                    refresh()
                    Toast.makeText(context, "缓存已清除", Toast.LENGTH_SHORT).show()
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "视频缓存上限 2GB，图片缓存上限 2GB；缓存写入超过上限时，会自动清理较久未使用的缓存。",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

private fun dirSize(file: File): Long {
    if (!file.exists()) return 0L
    if (file.isFile) return file.length()
    var size = 0L
    file.listFiles()?.forEach { size += dirSize(it) }
    return size
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1048576 -> "%.2f MB".format(bytes / 1048576.0)
    bytes >= 1024 -> "%.2f KB".format(bytes / 1024.0)
    else -> "${bytes} B"
}

@Composable
private fun CacheRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
