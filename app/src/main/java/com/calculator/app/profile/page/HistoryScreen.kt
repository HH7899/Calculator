package com.calculator.app.profile.page

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.calculator.app.CalculatorApplication
import kotlinx.coroutines.launch
import com.calculator.app.ui.common.EmptyState
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.navigation.Routes
import com.calculator.app.ui.theme.TextSecondary

@Composable
fun HistoryScreen(nav: NavHostController) {
    val repository = CalculatorApplication.instance.repository
    val categoryHistory by repository.history.collectAsState(initial = emptyList())
    val apiHistory by repository.apiHistory.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    // 进入页面后台回填空封面（在线取首帧），取不到保留占位。
    LaunchedEffect(Unit) { scope.launch { repository.backfillEmptyCovers() } }

    // 合并分类视频与接口视频历史为单一扁平列表，不再分 tab。
    val items: List<CoverItem> = categoryHistory.map { CoverItem(it.videoId, it.cover, it.playUrl, it.title) } +
        apiHistory.map { CoverItem(it.videoId, it.cover, it.playUrl, it.title) }

    PageScaffold("观看历史", nav, scrollable = false, actions = {
        if (items.isNotEmpty()) {
            TextButton(onClick = { scope.launch { repository.clearHistoryAll() } }) {
                Text("清空", color = MaterialTheme.colorScheme.onBackground)
            }
        }
    }) {
        if (items.isEmpty()) {
            EmptyState(Icons.Outlined.History, "暂无观看记录")
        } else {
            CoverGrid(items, nav) { index ->
                nav.navigate(Routes.RECORD_FEED + "?index=$index&sourceType=history")
            }
        }
    }
}
