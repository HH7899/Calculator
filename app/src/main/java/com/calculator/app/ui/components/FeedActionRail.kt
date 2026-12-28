package com.calculator.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import kotlinx.coroutines.launch

/** 平铺钮中需要弹出选项列表的切换项。 */
private enum class RailMenu { Fit, Repeat, Mute }

/**
 * 播放页右侧竖排操作栏：所有按钮常驻平铺，不做折叠。
 * 依次为：点赞 / 下载 / 显示模式 / 联播 / 声音 / 接口 / 设置。
 * 显示模式、联播、声音点一下弹出选项列表选择生效；接口直达抽屉，设置（横向三点）直达功能页。
 */
@Composable
fun FeedActionRail(
    model: NetworkVideoModel?,
    onDownload: () -> Unit,
    onOpenPanel: () -> Unit,
    onOpenSettings: () -> Unit,
    sourceType: String = "category",
    player: ExoPlayer,
    modifier: Modifier = Modifier,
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
    var activeMenu by remember { mutableStateOf<RailMenu?>(null) }

    Column(
        modifier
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
        // 显示模式
        RailButtonWithMenu(
            icon = if (fitAuto) Icons.Filled.AspectRatio else Icons.Filled.Fullscreen,
            desc = "显示模式",
            expanded = activeMenu == RailMenu.Fit,
            onOpen = { activeMenu = RailMenu.Fit },
            onDismiss = { activeMenu = null },
        ) {
            RailOption("自动适配", fitAuto) {
                activeMenu = null
                fitAuto = true
                AppSettings.setFitAuto(context, true)
                Toast.makeText(context, "自动适配", Toast.LENGTH_SHORT).show()
            }
            RailOption("铺满屏幕", !fitAuto) {
                activeMenu = null
                fitAuto = false
                AppSettings.setFitAuto(context, false)
                Toast.makeText(context, "铺满屏幕", Toast.LENGTH_SHORT).show()
            }
        }
        // 联播
        RailButtonWithMenu(
            icon = if (autoPlay) Icons.Filled.Repeat else Icons.Filled.RepeatOne,
            desc = "联播",
            expanded = activeMenu == RailMenu.Repeat,
            onOpen = { activeMenu = RailMenu.Repeat },
            onDismiss = { activeMenu = null },
        ) {
            RailOption("顺序连播", autoPlay) {
                activeMenu = null
                autoPlay = true
                AppSettings.setAutoPlay(context, true)
                Toast.makeText(context, "顺序连播已开", Toast.LENGTH_SHORT).show()
            }
            RailOption("单曲循环", !autoPlay) {
                activeMenu = null
                autoPlay = false
                AppSettings.setAutoPlay(context, false)
                Toast.makeText(context, "单曲循环", Toast.LENGTH_SHORT).show()
            }
        }
        // 声音
        RailButtonWithMenu(
            icon = if (muted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
            desc = "声音",
            expanded = activeMenu == RailMenu.Mute,
            onOpen = { activeMenu = RailMenu.Mute },
            onDismiss = { activeMenu = null },
        ) {
            RailOption("开启声音", !muted) {
                activeMenu = null
                muted = false
                AppSettings.setMuted(context, false)
                player.volume = 1f
                Toast.makeText(context, "已取消静音", Toast.LENGTH_SHORT).show()
            }
            RailOption("静音", muted) {
                activeMenu = null
                muted = true
                AppSettings.setMuted(context, true)
                player.volume = 0f
                Toast.makeText(context, "已静音", Toast.LENGTH_SHORT).show()
            }
        }
        // 接口：直达抽屉
        RailCircleButton(icon = Icons.Outlined.Link, desc = "接口", onClick = onOpenPanel)
        // 设置：横向三点直达功能页
        RailCircleButton(icon = Icons.Filled.MoreHoriz, desc = "设置", onClick = onOpenSettings)
    }
}

/** 带选项下拉的平铺圆钮：点击弹出 DropdownMenu。 */
@Composable
private fun RailButtonWithMenu(
    icon: ImageVector,
    desc: String,
    expanded: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box {
        RailCircleButton(icon = icon, desc = desc, onClick = onOpen)
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            content()
        }
    }
}

/** 下拉列表单选项：当前选中项打勾。 */
@Composable
private fun RailOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = onClick,
        trailingIcon = if (selected) {
            { Icon(Icons.Filled.Check, contentDescription = "已选", modifier = Modifier.size(18.dp)) }
        } else null,
    )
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
