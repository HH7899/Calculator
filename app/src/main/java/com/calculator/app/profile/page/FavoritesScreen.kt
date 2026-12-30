package com.calculator.app.profile.page

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.calculator.app.CalculatorApplication
import com.calculator.app.data.remote.dto.NetworkVideoModel
import com.calculator.app.ui.common.EmptyState
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.navigation.Routes
import com.calculator.app.ui.theme.TextSecondary

/** 收藏/历史列表统一展示项：只取封面 + 播放地址，不在卡片上展示标题与链接。 */
data class CoverItem(
    val id: String,
    val cover: String,
    val url: String,
    val title: String = "",
    val isWallpaper: Boolean = false,
)

/** 记录项 → 播放模型（点赞归属用 api 收藏）。 */
private fun CoverItem.toModel() = NetworkVideoModel(
    videoId = id,
    url = url,
    thumbnailUrl = cover,
)

@Composable
fun FavoritesScreen(nav: NavHostController) {
    val repository = CalculatorApplication.instance.repository
    val categoryFav by repository.categoryFavorites.collectAsState(initial = emptyList())
    val apiFav by repository.apiFavorites.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    // 进入页面后台回填空封面（在线取首帧），取不到保留占位。
    LaunchedEffect(Unit) { scope.launch { repository.backfillEmptyCovers() } }

    // 合并分类视频、接口视频收藏为单一扁平列表（壁纸收藏归壁纸模块内部）。
    // 前半为分类收藏（fav），后半为接口收藏（apiFav），分组下标在跳转时区分。
    val categoryCount = categoryFav.size
    val items: List<CoverItem> = categoryFav.map { CoverItem(it.categoryId, it.cover, it.playUrl, it.title) } +
        apiFav.map { CoverItem(it.videoId, it.cover, it.playUrl, it.title) }

    PageScaffold("我的收藏", nav, scrollable = false, actions = {
        if (items.isNotEmpty()) {
            TextButton(onClick = { scope.launch { repository.clearFavoritesAll() } }) {
                Text("清空", color = MaterialTheme.colorScheme.onBackground)
            }
        }
    }) {
        if (items.isEmpty()) {
            EmptyState(Icons.Outlined.FavoriteBorder, "还没有收藏", "去首页观看视频，点击收藏按钮来收藏喜欢的视频吧")
        } else {
            CoverGrid(items, nav, categoryCount) { index ->
                val type = if (index < categoryCount) "fav" else "apiFav"
                val route = Routes.RECORD_FEED + "?index=$index&sourceType=$type"
                nav.navigate(route)
            }
        }
    }
}

@Composable
fun CoverGrid(
    items: List<CoverItem>,
    nav: NavHostController,
    categoryCount: Int = 0,
    onOpen: (Int) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(items, key = { _, it -> it.id.ifBlank { it.cover } }) { index, item ->
            CoverTile(
                cover = item.cover,
                title = item.title,
                showBadge = !item.isWallpaper,
                onClick = {
                    if (!item.isWallpaper && item.url.isNotBlank()) onOpen(index)
                },
            )
        }
    }
}

/**
 * 抖音喜欢页风格瓦片：竖版圆角封面铺满；有封面用封面，无封面灰底占位；
 * 右下角半透明小播放角标，不放大圆按钮。status: -1 纯展示 / 0 进行中 / 1 完成 / 2 失败。
 */
@Composable
fun CoverTile(
    cover: String,
    title: String,
    status: Int = -1,
    progress: Int = 0,
    showBadge: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFECECEC))
            .clickable(onClick = onClick),
    ) {
        // 本地缓存封面是裸绝对路径：显式包成 File，避免 Coil 2.6.0 把字符串当 Uri 解析而读不到；
        // 网络/ data URI 保留字符串。
        val coverModel: Any? = when {
            cover.isBlank() -> null
            cover.startsWith("/") -> cover
            else -> cover
        }
        if (coverModel != null) {
            AsyncImage(
                model = coverModel,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.aspectRatio(0.72f).fillMaxWidth(),
            )
        } else {
            Box(
                Modifier.aspectRatio(0.72f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Videocam,
                    contentDescription = null,
                    tint = Color(0xFFB7B7B7),
                    modifier = Modifier.size(32.dp),
                )
            }
        }

        if (showBadge && status != 2) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(24.dp)
                    .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(50)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "播放",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        when (status) {
            0 -> LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            )
            2 -> Box(
                Modifier.align(Alignment.Center),
                contentAlignment = Alignment.Center,
            ) {
                Text("下载失败", color = Color.White, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
