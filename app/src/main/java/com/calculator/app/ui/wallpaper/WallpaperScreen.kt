package com.calculator.app.ui.wallpaper

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.calculator.app.CalculatorApplication
import com.calculator.app.data.remote.dto.WallpaperCategory
import com.calculator.app.data.remote.dto.WallpaperCategoryTab
import com.calculator.app.data.remote.dto.WallpaperItem
import com.calculator.app.ui.common.EmptyState
import com.calculator.app.ui.navigation.Routes
import com.calculator.app.ui.theme.*
import kotlinx.coroutines.launch

/** 壁纸模块内部子页：收藏 / 历史。 */
private enum class WallpaperSection { FAVORITES, HISTORY }

/** 一级网格条目：分类卡片或固定入口卡片。 */
private sealed class GridEntry {
    data class CategoryEntry(val category: WallpaperCategory) : GridEntry()
    data class SectionEntry(val section: WallpaperSection, val name: String, val icon: ImageVector) : GridEntry()
}

/**
 * 壁纸页（对齐 OI 原版分类布局）：
 * 一级：分类封面网格 + 末尾「收藏 / 历史」两个固定入口；
 * 分类二级：子标签横滑行 + 壁纸 3 列网格；
 * 收藏 / 历史子页：2 列竖版封面网格，点壁纸进全屏大图预览；
 * 预览层：收藏 / 保存本地 / 复制链接，打开即写入浏览历史。
 */
@Composable
fun WallpaperScreen(nav: NavHostController) {
    val repository = CalculatorApplication.instance.repository
    val downloader = CalculatorApplication.instance.downloader
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var categories by remember { mutableStateOf<List<WallpaperCategory>>(emptyList()) }
    var categoriesLoading by remember { mutableStateOf(true) }
    var openCategory by remember { mutableStateOf<WallpaperCategory?>(null) }
    var openSection by remember { mutableStateOf<WallpaperSection?>(null) }
    var tabIdx by remember { mutableStateOf(0) }
    var items by remember { mutableStateOf<List<WallpaperItem>>(emptyList()) }
    var listLoading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<WallpaperItem?>(null) }

    val favItems by repository.wallpaperFavorites.collectAsState(initial = emptyList())
    val historyItems by repository.wallpaperHistory.collectAsState(initial = emptyList())
    val favIds = remember(favItems) { favItems.map { it.wallpaperId }.toSet() }

    // 拉取一级分类。
    LaunchedEffect(Unit) {
        categoriesLoading = true
        runCatching { repository.wallpaperCategories() }
            .onSuccess { categories = it }
        categoriesLoading = false
    }

    // 进入某分类 / 切换子标签时拉壁纸列表。
    LaunchedEffect(openCategory, tabIdx) {
        val cat = openCategory ?: return@LaunchedEffect
        val tabs = cat.tabs.ifEmpty { listOf(WallpaperCategoryTab(cat.id, "全部", "all", "")) }
        val tab = tabs.getOrNull(tabIdx) ?: tabs.first()
        listLoading = true
        failed = false
        runCatching { repository.wallpaperList(tab.type, tab.tag, 0, 30) }
            .onSuccess { data -> items = data?.items.orEmpty() }
            .onFailure { failed = true }
        listLoading = false
    }

    // 预览打开即写入壁纸浏览历史（去重置顶）。
    LaunchedEffect(preview?.id) {
        preview?.let { runCatching { repository.addWallpaperHistory(it) } }
    }

    val onToggleFavorite: (WallpaperItem) -> Unit = { p ->
        scope.launch {
            runCatching { repository.toggleWallpaperFavorite(p) }
                .onSuccess { fav ->
                    Toast.makeText(context, if (fav) "已收藏" else "已取消收藏", Toast.LENGTH_SHORT).show()
                }
                .onFailure { Toast.makeText(context, "操作失败", Toast.LENGTH_SHORT).show() }
        }
    }
    val onSave: (WallpaperItem) -> Unit = { p ->
        scope.launch {
            val msg = downloader.saveWallpaper(p)
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }
    val onCopyLink: (WallpaperItem) -> Unit = { p ->
        clipboard.setText(AnnotatedString(p.url))
        Toast.makeText(context, "链接已复制", Toast.LENGTH_SHORT).show()
    }

    Column(Modifier.fillMaxSize().background(PageBg)) {
        when {
            openSection != null -> SectionScreen(
                section = openSection!!,
                items = if (openSection == WallpaperSection.FAVORITES) {
                    favItems.map {
                        WallpaperItem(
                            id = it.wallpaperId,
                            url = it.url,
                            thumb = it.thumb.ifBlank { it.coverUrl },
                            tags = it.title,
                        )
                    }
                } else {
                    historyItems.map {
                        WallpaperItem(
                            id = it.wallpaperId,
                            url = it.url,
                            thumb = it.thumb.ifBlank { it.coverUrl },
                            tags = it.title,
                        )
                    }
                },
                onBack = { openSection = null },
                onOpenPreview = { preview = it },
                onClearHistory = { scope.launch { repository.clearWallpaperHistory() } },
            )
            openCategory == null -> CategoryGrid(
                categories = categories,
                loading = categoriesLoading,
                onOpen = { cat -> openCategory = cat; tabIdx = 0 },
                onOpenSection = { openSection = it },
                onBack = { if (!nav.popBackStack()) nav.navigate(Routes.TOOLS) { popUpTo(Routes.TOOLS) { inclusive = true } } },
            )
            else -> CategoryDetail(
                category = openCategory!!,
                tabIdx = tabIdx,
                onTabChange = { tabIdx = it },
                items = items,
                loading = listLoading,
                failed = failed,
                onBack = { openCategory = null },
                onOpenPreview = { preview = it },
            )
        }
    }

    preview?.let { p ->
        WallpaperPreview(
            item = p,
            favorite = p.id in favIds,
            onClose = { preview = null },
            onToggleFavorite = { onToggleFavorite(p) },
            onSave = { onSave(p) },
            onCopyLink = { onCopyLink(p) },
        )
    }
}

/** 一级：分类封面网格 + 收藏 / 历史固定入口。 */
@Composable
private fun CategoryGrid(
    categories: List<WallpaperCategory>,
    loading: Boolean,
    onOpen: (WallpaperCategory) -> Unit,
    onOpenSection: (WallpaperSection) -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(title = "壁纸", onBack = onBack)
        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            categories.isEmpty() -> EmptyState(Icons.Outlined.FavoriteBorder, "暂无分类")
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(categories, key = { it.id }) { cat ->
                    CategoryCard(cat, onClick = { onOpen(cat) })
                }
                item(key = "entry_fav") {
                    EntryCard(
                        name = "收藏",
                        icon = Icons.Outlined.FavoriteBorder,
                        onClick = { onOpenSection(WallpaperSection.FAVORITES) },
                    )
                }
                item(key = "entry_history") {
                    EntryCard(
                        name = "历史",
                        icon = Icons.Filled.History,
                        onClick = { onOpenSection(WallpaperSection.HISTORY) },
                    )
                }
            }
        }
    }
}

/** 分类封面卡片：封面图铺满 + 底部渐变遮罩 + 名称。 */
@Composable
private fun CategoryCard(cat: WallpaperCategory, onClick: () -> Unit) {
    Box(
        Modifier
            .aspectRatio(0.75f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFECECEC))
            .clickable { onClick() },
    ) {
        AsyncImage(
            model = cat.coverUrl.ifBlank { null },
            contentDescription = cat.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                    ),
                ),
        )
        Text(
            cat.name,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
        )
    }
}

/** 一级固定入口卡片（收藏 / 历史）：中性底 + 图标 + 名称。 */
@Composable
private fun EntryCard(name: String, icon: ImageVector, onClick: () -> Unit) {
    Box(
        Modifier
            .aspectRatio(0.75f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFECECEC))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = name, tint = TextPrimary, modifier = Modifier.size(28.dp))
            Text(name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

/** 二级：分类子标签行 + 壁纸网格。 */
@Composable
private fun CategoryDetail(
    category: WallpaperCategory,
    tabIdx: Int,
    onTabChange: (Int) -> Unit,
    items: List<WallpaperItem>,
    loading: Boolean,
    failed: Boolean,
    onBack: () -> Unit,
    onOpenPreview: (WallpaperItem) -> Unit,
) {
    val tabs = category.tabs.ifEmpty {
        listOf(WallpaperCategoryTab(category.id, "全部", "all", ""))
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(title = category.name, onBack = onBack)
        // 子标签横滑行。
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val active = index == tabIdx
                Column(
                    Modifier.clickable { onTabChange(index) }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        tab.name,
                        color = if (active) TextPrimary else TextSecondary,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        Modifier
                            .height(3.dp)
                            .width(20.dp)
                            .background(if (active) BannerRed else Color.Transparent, RoundedCornerShape(2.dp)),
                    )
                }
            }
        }

        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            failed -> EmptyState(Icons.Outlined.FavoriteBorder, "加载失败，请返回重试")
            items.isEmpty() -> EmptyState(Icons.Outlined.FavoriteBorder, "暂无壁纸")
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(items, key = { it.id }) { item ->
                    Box(
                        Modifier
                            .aspectRatio(0.72f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFECECEC))
                            .clickable { onOpenPreview(item) },
                    ) {
                        AsyncImage(
                            model = item.thumb.ifBlank { item.url },
                            contentDescription = item.tags,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

/** 收藏 / 历史子页：2 列竖版封面网格，点壁纸进全屏大图预览。 */
@Composable
private fun SectionScreen(
    section: WallpaperSection,
    items: List<WallpaperItem>,
    onBack: () -> Unit,
    onOpenPreview: (WallpaperItem) -> Unit,
    onClearHistory: () -> Unit,
) {
    val title = if (section == WallpaperSection.FAVORITES) "收藏" else "历史"
    Column(Modifier.fillMaxSize()) {
        TopBar(title = title, onBack = onBack, actions = {
            if (section == WallpaperSection.HISTORY && items.isNotEmpty()) {
                TextButton(onClick = onClearHistory) {
                    Text("清空", color = BannerRed, fontSize = 13.sp)
                }
            }
        })
        when {
            items.isEmpty() -> EmptyState(
                Icons.Outlined.FavoriteBorder,
                if (section == WallpaperSection.FAVORITES) "还没有收藏" else "暂无浏览记录",
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(items, key = { it.id }) { item ->
                    Box(
                        Modifier
                            .aspectRatio(0.72f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFECECEC))
                            .clickable { onOpenPreview(item) },
                    ) {
                        AsyncImage(
                            model = item.thumb.ifBlank { item.url },
                            contentDescription = item.tags,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

/** 顶部栏：返回 + 标题；onBack 为 null 时不显示返回（一级分类页）。actions 可选右侧操作。 */
@Composable
private fun TopBar(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE9E9E9))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
        }
        Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Spacer(Modifier.weight(1f))
        actions()
    }
}

/** 全屏壁纸预览：大图完整适配（留黑边）+ 返回 / 收藏 / 保存相册 / 复制链接。 */
@Composable
private fun WallpaperPreview(
    item: WallpaperItem,
    favorite: Boolean,
    onClose: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSave: () -> Unit,
    onCopyLink: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AsyncImage(
            model = item.url.ifBlank { item.thumb },
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(16.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PreviewAction(
                icon = if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                tint = Color.White,
                desc = "收藏",
                onClick = onToggleFavorite,
            )
            PreviewAction(
                icon = Icons.Outlined.Download,
                tint = Color.White,
                desc = "保存",
                onClick = onSave,
            )
            PreviewAction(
                icon = Icons.Outlined.ContentCopy,
                tint = Color.White,
                desc = "链接",
                onClick = onCopyLink,
            )
        }
    }
}

@Composable
private fun PreviewAction(
    icon: ImageVector,
    tint: Color,
    desc: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(24.dp))
    }
}
