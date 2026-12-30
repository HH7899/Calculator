package com.calculator.app.profile.page

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.calculator.app.CalculatorApplication
import com.calculator.app.ui.common.EmptyState
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.navigation.Routes
import com.calculator.app.ui.theme.TextSecondary

@Composable
fun DownloadsScreen(nav: NavHostController) {
    val repository = CalculatorApplication.instance.repository
    val downloads by repository.downloads.collectAsState(initial = emptyList())

    PageScaffold("下载管理", nav, scrollable = false) {
        if (downloads.isEmpty()) {
            EmptyState(Icons.Outlined.Download, "暂无下载")
            return@PageScaffold
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(downloads, key = { _, item -> item.id.toString() }) { index, item ->
                CoverTile(
                    cover = item.cover,
                    title = item.title,
                    status = item.status,
                    progress = item.progress,
                    onClick = {
                        val target = item.playUrl
                        if (target.isNotBlank()) {
                            nav.navigate(Routes.RECORD_FEED + "?index=$index&sourceType=download")
                        }
                    },
                )
            }
        }
    }
}
