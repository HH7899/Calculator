package com.calculator.app.tools.page

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.common.SectionCard
import com.calculator.app.ui.theme.AccentGreen
import com.calculator.app.ui.theme.TextPrimary
import com.calculator.app.ui.theme.TextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * 网络测速：并发下载若干静态资源，只统计字节数不落盘；按 1s 窗口算下行速率，
 * 250ms 刷新当前速率、累计下载与用时。
 */
private val TRAFFIC_URLS = listOf(
    "https://ossweb-img.qq.com/images/lol/web201310/skin/big10001.jpg",
    "https://puui.qpic.cn/vpic_cover/g3346tki83w/g3346tki83w_hz.jpg",
    "https://lf3-cdn-tos.bytescm.com/obj/ttfe/ATSX/mainland/video-poster_1576231362701.png",
    "https://img.alicdn.com/imgextra/i1/O1CN01xA4P9S1JsW2WEg0e1_!!6000000001084-2-tps-2880-560.png",
)

@Composable
fun TrafficScreen(nav: NavHostController) {
    val client = remember {
        OkHttpClient.Builder()
            .dns(com.calculator.app.data.remote.V4OnlyDns)
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }
    val scope = rememberCoroutineScope()
    val totalBytes = remember { AtomicLong(0) }

    var running by remember { mutableStateOf(false) }
    var rate by remember { mutableStateOf(0.0) }
    var elapsedSec by remember { mutableStateOf(0) }
    var workerJob by remember { mutableStateOf<Job?>(null) }
    var pollJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            workerJob?.cancel()
            pollJob?.cancel()
        }
    }

    fun start() {
        totalBytes.set(0)
        rate = 0.0
        elapsedSec = 0
        running = true
        val startMs = System.currentTimeMillis()
        var lastSampleMs = startMs
        var lastSampleBytes = 0L

        workerJob = scope.launch(Dispatchers.IO) {
            var idx = 0
            while (isActive) {
                val url = TRAFFIC_URLS[idx % TRAFFIC_URLS.size]
                idx++
                runCatching {
                    client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                        val body = resp.body
                        val stream: InputStream = body?.byteStream() ?: return@use
                        val buf = ByteArray(131072)
                        while (isActive) {
                            val read = stream.read(buf)
                            if (read == -1) break
                            totalBytes.addAndGet(read.toLong())
                        }
                    }
                }
            }
        }

        pollJob = scope.launch {
            while (isActive) {
                delay(250)
                val now = System.currentTimeMillis()
                elapsedSec = ((now - startMs) / 1000).toInt()
                val total = totalBytes.get()
                val windowMs = now - lastSampleMs
                if (windowMs >= 1000) {
                    val sec = windowMs / 1000.0
                    val delta = (total - lastSampleBytes) / sec / 1048576.0
                    rate = delta.coerceAtLeast(0.0)
                    lastSampleMs = now
                    lastSampleBytes = total
                }
            }
        }
    }

    fun stop() {
        workerJob?.cancel()
        pollJob?.cancel()
        running = false
    }

    PageScaffold("网络测速", nav) {
        SectionCard(title = "下行测速") {
            Row {
                StatColumn("当前速率", "%.2f MB/s".format(rate), Modifier.weight(1f))
                StatColumn("累计下载", "%.2f MB".format(totalBytes.get() / 1048576.0), Modifier.weight(1f))
            }
            Spacer(Modifier.height(20.dp))
            StatColumn("测速用时", "${elapsedSec}s", Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { if (running) stop() else start() },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
            ) {
                Text(if (running) "停止测速" else "开始测速", color = Color.White, maxLines = 1, softWrap = false)
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionCard(title = "测速说明") {
            Text("• 通过并发下载静态资源测试当前网络下行速度", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text("• 测速数据只统计字节数，不写入本地存储", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text("• 速率受网络波动影响，结果仅供参考", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String, modifier: Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Text(value, color = AccentGreen, style = MaterialTheme.typography.titleMedium)
    }
}
