package com.calculator.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import com.calculator.app.CalculatorApplication
import com.calculator.app.data.remote.dto.NetworkVideoModel
import com.calculator.app.ui.common.AppSettings
import com.calculator.app.ui.common.AppToast
import kotlinx.coroutines.launch

/**
 * 播放页右侧竖排操作栏：所有按钮常驻平铺，不做折叠。
 *
 * @param showPanel 是否显示「接口」抽屉入口（主信息流显示，记录页不显示）。
 * @param showSettings 是否显示「三点」跳转功能页入口（主信息流显示，记录页不显示）。
 * @param onOpenPanel 打开接口抽屉。
 * @param onOpenSettings 跳转功能页。
 */
@Composable
fun FeedActionRail(
    model: NetworkVideoModel?,
    onDownload: () -> Unit,
    sourceType: String = "category",
    player: ExoPlayer,
    modifier: Modifier = Modifier,
    showPanel: Boolean = true,
    showSettings: Boolean = true,
    onOpenPanel: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val repository = CalculatorApplication.instance.repository
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val apiFavorites by repository.apiFavorites.collectAsState(initial = emptyList())
    val categoryFavorites by repository.categoryFavorites.collectAsState(initial = emptyList())
    val fav = if (sourceType == "api") {
        apiFavorites.any { it.videoId == model?.videoId }
    } else {
        categoryFavorites.any { it.categoryId == model?.videoId }
    }
    var fitAuto by remember { mutableStateOf(AppSettings.fitAuto.value) }
    var autoPlay by remember { mutableStateOf(AppSettings.autoPlay.value) }
    var muted by remember { mutableStateOf(AppSettings.muted.value) }

    Box(modifier) {
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        // 点赞
        RailCircleButton(
            icon = if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            desc = "点赞",
        ) {
            model?.let { m ->
                scope.launch {
                    if (sourceType == "api") repository.toggleApiFavorite(m)
                    else repository.toggleCategoryFavorite(m)
                }
            }
        }
        // 下载
        RailCircleButton(icon = Icons.Filled.Download, desc = "下载", onClick = onDownload)
        // 显示模式：点一下在 自动适配 / 铺满屏幕 之间直接切换
        RailCircleButton(
            icon = if (fitAuto) Icons.Filled.AspectRatio else Icons.Filled.Fullscreen,
            desc = "显示模式",
        ) {
            fitAuto = !fitAuto
            AppSettings.setFitAuto(context, fitAuto)
            AppToast.show(
                if (fitAuto) "自动适配" else "铺满屏幕",
            )
        }
        // 联播：点一下在 顺序连播 / 单曲循环 之间直接切换
        RailCircleButton(
            icon = if (autoPlay) Icons.Filled.Repeat else Icons.Filled.RepeatOne,
            desc = "联播",
        ) {
            autoPlay = !autoPlay
            AppSettings.setAutoPlay(context, autoPlay)
            AppToast.show(
                if (autoPlay) "顺序连播已开" else "单曲循环",
            )
        }
        // 声音：点一下在 有声 / 静音 之间直接切换
        RailCircleButton(
            icon = if (muted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
            desc = "声音",
        ) {
            muted = !muted
            AppSettings.setMuted(context, muted)
            player.volume = if (muted) 0f else 1f
            AppToast.show(
                if (muted) "已静音" else "已取消静音",
            )
        }
        // 接口：直达抽屉（仅主信息流）
        if (showPanel) {
            RailCircleButton(icon = Icons.Outlined.Link, desc = "接口", onClick = onOpenPanel)
        }
        // 设置：横向三点直达功能页（仅主信息流）
        if (showSettings) {
            RailCircleButton(icon = Icons.Filled.MoreHoriz, desc = "设置", onClick = onOpenSettings)
        }
        }
    }
}

@Composable
private fun RailCircleButton(
    icon: ImageVector,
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
        Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}
