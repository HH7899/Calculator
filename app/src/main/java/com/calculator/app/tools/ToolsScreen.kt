package com.calculator.app.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.navigation.Routes

private data class Entry(val label: String, val icon: ImageVector, val route: String)

/**
 * 功能页：12 个入口直接三列平铺，不做本地数据/实用工具/设置等分组。
 */
@Composable
fun ToolsScreen(nav: NavHostController) {
    PageScaffold("功能", nav, showBack = true, showTitle = false) {
        val entries = listOf(
            Entry("收藏", Icons.Outlined.FavoriteBorder, Routes.FAVORITES),
            Entry("历史", Icons.Outlined.History, Routes.HISTORY),
            Entry("下载", Icons.Outlined.Download, Routes.DOWNLOADS),
            Entry("实时热点", Icons.Outlined.BarChart, Routes.HOT),
            Entry("壁纸", Icons.Outlined.Image, Routes.WALLPAPER),
            Entry("专属内容", Icons.Outlined.Lock, Routes.SECRET),
            Entry("视频解析", Icons.Outlined.PauseCircle, Routes.PARSE),
            Entry("测速", Icons.Outlined.Speed, Routes.TRAFFIC),
            Entry("二维码", Icons.Outlined.QrCode2, Routes.QR),
            Entry("网络接口", Icons.Outlined.Link, Routes.API_SETTINGS),
            Entry("缓存管理", Icons.Outlined.Delete, Routes.CACHE),
            Entry("关于我们", Icons.Outlined.Info, Routes.ABOUT),
        )

        entries.chunked(3).forEachIndexed { rowIndex, row ->
            if (rowIndex > 0) Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { e ->
                    EntryCell(e.label, e.icon, Modifier.weight(1f)) { nav.navigate(e.route) }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun EntryCell(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF2F2F2)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = Color(0xFF333333),
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF333333))
        }
    }
}
