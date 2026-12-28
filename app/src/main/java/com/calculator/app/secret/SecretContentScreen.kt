package com.calculator.app.secret

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import com.calculator.app.ui.theme.*

/**
 * 专属内容 · 详情屏（SecretContentScreen）。
 *
 * 对照原版反编译 + 真机二次 dump 闭环：当前版本详情屏主体为类型骨架占位
 * （真机 0 个真实 ImageView，仅骨架块），无按条目 id 下发的网络列表。
 * 本屏按原版骨架层级复刻：顶栏（返回 + 标题 + 网格/列表切换）、顶部横幅骨架、
 * 5 缩略图行、按类型分发的骨架卡片网格、底部 4 入口骨架栏；不绑定真实业务列表。
 */
private enum class SecretType { MOVIE, NOVEL, XHS, BILI, COMIC }

/** 条目 id → 内容类型映射（对齐原版 xs1.l switch）。 */
private fun secretType(id: Int): SecretType = when (id) {
    1, 3, 4, 7, 9, 11, 14 -> SecretType.MOVIE
    2, 5, 6, 8, 12, 13 -> SecretType.BILI
    10 -> SecretType.NOVEL
    else -> SecretType.COMIC
}

/** 骨架渐变：onSurface 0.07 → 0.14 → 0.07 水平线性渐变（对齐原版 SkeletonBrush）。 */
private val skeletonBrush = Brush.horizontalGradient(
    listOf(
        TextPrimary.copy(alpha = 0.07f),
        TextPrimary.copy(alpha = 0.14f),
        TextPrimary.copy(alpha = 0.07f),
    )
)

@Composable
private fun SkeletonBlock(modifier: Modifier, radius: Dp = 12.dp) {
    Box(modifier.clip(RoundedCornerShape(radius)).background(skeletonBrush))
}

@Composable
fun SecretContentScreen(nav: NavHostController, id: Int, title: String) {
    val type = remember(id) { secretType(id) }
    // 标题兜底：传入为空时按 id 反查本地清单，再兜底「内容」（对齐原版 ct1 本地表）。
    val resolvedTitle = title.ifBlank {
        SecretData.entries.find { it.id == id }?.title ?: "内容"
    }
    var isGrid by remember { mutableStateOf(true) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE9E9E9))
                        .clickable { nav.popBackStack() },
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
                Text(
                    resolvedTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { isGrid = !isGrid }) {
                    Icon(
                        imageVector = if (isGrid) Icons.Filled.List else Icons.Filled.GridView,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        bottomBar = { SecretSkeletonBottomBar() },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            // 顶部横幅骨架
            SkeletonBlock(Modifier.fillMaxWidth().height(162.dp), 12.dp)
            // 5 缩略图行
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(5) { SkeletonBlock(Modifier.weight(1f).height(48.dp), 10.dp) }
            }
            // 类型骨架网格
            TypeSkeletonGrid(type, isGrid)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun TypeSkeletonGrid(type: SecretType, isGrid: Boolean) {
    when (type) {
        SecretType.NOVEL -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) { NovelItemSkeleton() }
        }
        else -> {
            val cols = if (isGrid) 3 else 1
            val total = 6
            val rows = (total + cols - 1) / cols
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(rows) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(cols) { col ->
                            if (row * cols + col < total) {
                                GridCardSkeleton(Modifier.weight(1f), type)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 三列骨架卡片：封面 + 标题条 + 副标题条。 */
@Composable
private fun GridCardSkeleton(modifier: Modifier, type: SecretType) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        val coverRatio = when (type) {
            SecretType.BILI -> 1.778f // 16:9 横卡
            else -> 0.75f            // 影视/漫画竖卡
        }
        SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(coverRatio), 8.dp)
        SkeletonBlock(Modifier.fillMaxWidth(0.82f).height(10.dp), 4.dp)
        SkeletonBlock(Modifier.fillMaxWidth(0.56f).height(8.dp), 4.dp)
    }
}

/** 单列骨架条目：左书封 + 右侧两条文字条。 */
@Composable
private fun NovelItemSkeleton() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        SkeletonBlock(Modifier.width(72.dp).aspectRatio(0.72f), 7.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonBlock(Modifier.fillMaxWidth().height(12.dp), 4.dp)
            SkeletonBlock(Modifier.fillMaxWidth(0.78f).height(10.dp), 4.dp)
        }
    }
}

/** 底部 4 入口骨架栏：图标块 + 文字条（对齐原版 SecretSkeletonBottomBar）。 */
@Composable
private fun SecretSkeletonBottomBar() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(4) { idx ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val iconSize = if (idx == 0) 24.dp else 21.dp
                    val barWidth = if (idx == 0) 30.dp else 24.dp
                    SkeletonBlock(Modifier.size(iconSize), 12.dp)
                    SkeletonBlock(Modifier.width(barWidth).height(7.dp), 4.dp)
                }
            }
        }
    }
}
