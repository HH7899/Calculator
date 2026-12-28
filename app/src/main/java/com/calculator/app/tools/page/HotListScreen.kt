package com.calculator.app.tools.page

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.calculator.app.CalculatorApplication
import com.calculator.app.data.remote.dto.HotListSource
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.theme.TextSecondary

@Composable
fun HotListScreen(nav: NavHostController) {
    val repository = CalculatorApplication.instance.repository
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var sources by remember { mutableStateOf<List<HotListSource>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        runCatching { repository.hotTrending() }
            .onSuccess { data ->
                sources = data
                // 默认优先展示抖音热搜，找不到则取第一个源。
                val dy = data.indexOfFirst { it.platform.contains("抖音") }
                selected = if (dy >= 0) dy else 0
                loading = false
            }
            .onFailure { loading = false; failed = true }
    }

    PageScaffold("实时热点", nav) {
        when {
            loading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 60.dp),
                color = MaterialTheme.colorScheme.primary,
            )
            failed -> EmptyStateText("加载失败，请返回重试")
            sources.isEmpty() -> EmptyStateText("暂无热点内容")
            else -> {
                TabRow(
                    selectedTabIndex = selected,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    sources.forEachIndexed { index, source ->
                        Tab(
                            selected = selected == index,
                            onClick = { selected = index },
                            text = { Text(shortName(source.platform), maxLines = 1) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                val current = sources[selected]
                Text(
                    current.platform,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
                current.items.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable {
                                clipboard.setText(AnnotatedString(item.url))
                                Toast.makeText(context, "链接已复制", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (item.rank > 0) "${item.rank}" else "·",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (item.rank in 1..3) MaterialTheme.colorScheme.primary else TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(28.dp),
                        )
                        Text(
                            item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (item.hot > 0) {
                            Text(
                                formatHot(item.hot),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
    }
}

/** 平台名简称：抖音热搜 → 抖音，微博热搜 → 微博。 */
private fun shortName(platform: String): String =
    platform.replace("热搜", "").trim().ifBlank { platform }

@Composable
private fun EmptyStateText(message: String) {
    Box(Modifier.fillMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) {
        Text(message, color = TextSecondary)
    }
}

/** 热度数值：过万以「x万」展示。 */
private fun formatHot(hot: Long): String = when {
    hot >= 10_000 -> "${hot / 10_000}万"
    else -> hot.toString()
}
