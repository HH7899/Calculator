package com.calculator.app.ui.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.calculator.app.data.remote.dto.NetworkVideoModel
import com.calculator.app.ui.common.AppSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 收藏 / 历史 / 下载 三组记录共用的全屏沉浸播放器：上下滑逐条切换，
 * 滑到哪条播哪条。复用信息流同一套播放器、显示模式、联播与声音设置；
 * 不显示返回按钮、文件名、接口入口与功能页跳转。
 *
 * @param items 待播放条目（url 即播放地址）
 * @param initialIndex 进入时定位的下标
 * @param sourceType 点赞归属：api=接口视频收藏，其余=分类视频收藏
 */
@Composable
fun RecordFeedPager(
    items: List<NetworkVideoModel>,
    initialIndex: Int = 0,
    sourceType: String = "api",
    onDownload: ((NetworkVideoModel) -> Unit)? = null,
) {
    val player = rememberFeedExoPlayer()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, items.lastIndex.coerceAtLeast(0)),
        pageCount = { items.size },
    )
    var userPaused by remember { mutableStateOf(false) }
    var firstFrameReady by remember { mutableStateOf(false) }

    val fitAuto = AppSettings.fitAuto.value
    val muted = AppSettings.muted.value

    LaunchedEffect(muted) {
        player.volume = if (muted) 0f else 1f
    }

    LaunchedEffect(AppSettings.autoPlay.value) {
        player.repeatMode =
            if (AppSettings.autoPlay.value) ExoPlayer.REPEAT_MODE_OFF else ExoPlayer.REPEAT_MODE_ONE
    }

    LifecycleAwarePlayer(player) { userPaused }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> firstFrameReady = false
                    Player.STATE_ENDED -> if (AppSettings.autoPlay.value) {
                        val next = pagerState.currentPage + 1
                        if (next < items.size) scope.launch { pagerState.animateScrollToPage(next) }
                    }
                }
            }

            override fun onRenderedFirstFrame() {
                firstFrameReady = true
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                scope.launch {
                    kotlinx.coroutines.delay(600)
                    val cur = pagerState.currentPage
                    val next = cur + 1
                    if (next < items.size) pagerState.animateScrollToPage(next)
                    else if (items.isNotEmpty()) pagerState.scrollToPage(0)
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
            return@Box
        }

        val current = items.getOrNull(pagerState.currentPage)

        LaunchedEffect(pagerState.currentPage) {
            val m = items.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
            Log.d(
                "Calculator_RECORD",
                "page=${pagerState.currentPage} size=${items.size} id=${m.videoId} url=${m.url.take(40)}",
            )
        }

        LaunchedEffect(current?.videoId) {
            val targetId = current?.videoId ?: return@LaunchedEffect
            snapshotFlow { pagerState.isScrollInProgress }.first { !it }
            val model = items.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
            if (model.videoId != targetId) return@LaunchedEffect
            val currentUri = player.currentMediaItem?.localConfiguration?.uri?.toString()
            if (currentUri == model.url) {
                firstFrameReady = true
                return@LaunchedEffect
            }
            firstFrameReady = false
            userPaused = false
            if (model.url.isNotBlank()) player.playMedia(model.url)
        }

        val onFeedTap: () -> Unit = {
            if (userPaused) { player.play(); userPaused = false }
            else { player.pause(); userPaused = true }
        }

        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pointerInput(page) { detectTapGestures(onTap = { onFeedTap() }) },
            )
        }

        FeedVideoSurface(
            player = player,
            fitAuto = fitAuto,
            ready = firstFrameReady,
            modifier = Modifier.fillMaxSize(),
        )

        if (userPaused) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable { player.play(); userPaused = false },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "播放",
                    tint = Color.White,
                    modifier = Modifier.size(40.dp),
                )
            }
        }

        FeedActionRail(
            model = current,
            onDownload = { current?.let { onDownload?.invoke(it) } },
            sourceType = sourceType,
            player = player,
            showPanel = false,
            showSettings = false,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}
