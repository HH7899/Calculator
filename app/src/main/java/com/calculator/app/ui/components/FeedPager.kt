package com.calculator.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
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
import android.util.Log
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.calculator.app.CalculatorApplication
import com.calculator.app.data.remote.dto.NetworkVideoModel
import com.calculator.app.ui.common.AppSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 竖屏信息流共享页：初始拉取 + 临近末尾自动续拉去重，共享 ExoPlayer 翻页播放，
 * 右侧操作栏与清屏唤回。首页与分类落地页复用。分类切换为页内切换（不跳页）。
 */
@Composable
fun FeedPager(
    category: Int,
    onDownload: (NetworkVideoModel) -> Unit,
    onOpenPanel: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    sourceUrl: String? = null,
    sourceKind: String = "direct",
) {
    // 第三方源模式：sourceUrl 非空时不走后端分类流，按源直链逐条包装随机 mp4。
    val isSourceMode = !sourceUrl.isNullOrBlank()
    val repository = CalculatorApplication.instance.repository
    // 列表复用进程级缓存：从功能页返回后不重新拉取。
    val list = FeedStateHolder.list
    var state by remember {
        mutableStateOf(if (list.isNotEmpty()) FeedState.Data else FeedState.Loading)
    }
    var loadingMore by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(true) }
    val player = rememberFeedExoPlayer()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = FeedStateHolder.currentPage,
        pageCount = { list.size },
    )
    // 用户是否手动暂停。翻页/缓冲/退后台造成的瞬停不改动它，避免中央暂停钮在翻页时闪现。
    var userPaused by remember { mutableStateOf(FeedStateHolder.userPaused) }
    // 退后台暂停、回前台按用户意愿续播。
    LifecycleAwarePlayer(player) { userPaused }
    // 当前条目首帧是否已渲染：未出帧前表面盖黑遮罩，避免翻页时相邻页透出上一条末帧。
    var firstFrameReady by remember { mutableStateOf(false) }

    val autoPlay = AppSettings.autoPlay.value
    val fitAuto = AppSettings.fitAuto.value
    val muted = AppSettings.muted.value

    // 静音：跟随设置，进入即默认静音（volume=0），切换后实时生效。
    LaunchedEffect(muted) {
        player.volume = if (muted) 0f else 1f
    }

    // 连播开关：开=播完自动翻下一条（REPEAT_MODE_OFF）；关=循环当前条（REPEAT_MODE_ONE）
    LaunchedEffect(autoPlay) {
        player.repeatMode = if (autoPlay) ExoPlayer.REPEAT_MODE_OFF else ExoPlayer.REPEAT_MODE_ONE
    }

    // 播放结束：连播开启时滑到下一条
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    // 缓冲中：遮罩保持；READY 仅表示缓冲就绪、首帧未必上屏，不在这里撤遮罩，
                    // 否则新条还没出帧就透出上一条旧画面。真正首帧上屏由 onRenderedFirstFrame 触发。
                    Player.STATE_BUFFERING -> firstFrameReady = false
                    Player.STATE_ENDED -> if (AppSettings.autoPlay.value) {
                        val next = pagerState.currentPage + 1
                        if (next < list.size) {
                            scope.launch { pagerState.animateScrollToPage(next) }
                        }
                    }
                }
            }

            override fun onRenderedFirstFrame() {
                firstFrameReady = true
            }

            // 播放失败（坏样本/404/解封装失败）：短暂延迟后自动翻下一条重抽，避免卡死黑屏；
            // 已是末条则回第一页。源模式翻页会重新请求同一端点拿新随机 mp4。
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                scope.launch {
                    kotlinx.coroutines.delay(600)
                    val cur = pagerState.currentPage
                    val next = cur + 1
                    if (next < list.size) pagerState.animateScrollToPage(next)
                    else if (list.isNotEmpty()) pagerState.scrollToPage(0)
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    // 初始 / 换分类 / 换源：清空列表、回到第一页、释放旧媒体后重拉；
    // 与缓存的分类/源一致则为二级页返回恢复，直接复用列表与页位，不重拉、不清媒体。
    LaunchedEffect(category, sourceUrl) {
        val matchesCache = list.isNotEmpty() &&
            FeedStateHolder.category == category &&
            FeedStateHolder.sourceUrl == sourceUrl
        if (matchesCache) {
            state = FeedState.Data
            return@LaunchedEffect
        }
        list.clear()
        hasMore = true
        loadingMore = false
        player.pauseAndClear()
        val fetched = runCatching {
            if (isSourceMode) repository.sourceVideos(sourceUrl!!, 6, sourceKind)
            else repository.videoList(category, 6)
        }
        fetched.onSuccess { first ->
            list.addAll(first)
            FeedStateHolder.resetSelection(category, sourceUrl, sourceKind)
            Log.d("Calculator_FEED", "fetch success size=${list.size} urls=${list.map { it.url.take(40) }}")
            if (pagerState.currentPage != 0) pagerState.scrollToPage(0)
            state = if (list.isEmpty()) FeedState.Empty else FeedState.Data
        }.onFailure { state = FeedState.Error }
    }

    Box(modifier.fillMaxSize().background(Color.Black)) {
        when (state) {
            FeedState.Loading -> CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.align(Alignment.Center),
            )
            FeedState.Empty -> FeedEmptyText("暂无视频内容", Modifier.align(Alignment.Center))
            FeedState.Error -> FeedEmptyText("加载失败，请返回重试", Modifier.align(Alignment.Center))
            FeedState.Data -> {
                val current = list.getOrNull(pagerState.currentPage)

                LaunchedEffect(pagerState.currentPage) {
                    FeedStateHolder.currentPage = pagerState.currentPage
                    val m = list.getOrNull(pagerState.currentPage)
                    Log.d("Calculator_FEED", "page=${pagerState.currentPage} size=${list.size} id=${m?.videoId} url=${m?.url}")
                }

                // 当前条目变化（翻页或换分类）时加载对应媒体。等翻页停稳后再取当前条目，
                // 避免拖拽/吸附过程中 currentPage 抖动反复打断当前播放；停稳后已切走则放弃本次。
                LaunchedEffect(current?.videoId) {
                    val targetId = current?.videoId ?: return@LaunchedEffect
                    snapshotFlow { pagerState.isScrollInProgress }.first { !it }
                    val model = list.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
                    if (model.videoId != targetId) return@LaunchedEffect
                    // 二级页返回恢复：当前媒体未变则不重新 playMedia，避免重播当前条、重复记历史。
                    val currentUri = player.currentMediaItem?.localConfiguration?.uri?.toString()
                    if (currentUri == model.url) {
                        firstFrameReady = true
                        return@LaunchedEffect
                    }
                    firstFrameReady = false
                    userPaused = false
                    FeedStateHolder.userPaused = false
                    if (model.url.isNotBlank()) player.playMedia(model.url)
                    val src = if (isSourceMode) "api" else "category"
                    scope.launch { runCatching { repository.addHistory(model, src) } }
                }

                // 临近末尾自动续拉（按 videoId 去重；后端无游标，重复批次则结束）
                LaunchedEffect(pagerState.currentPage, hasMore) {
                    if (hasMore && !loadingMore && list.isNotEmpty() &&
                        pagerState.currentPage >= list.size - 2
                    ) {
                        loadingMore = true
                        try {
                            val more = runCatching {
                                if (isSourceMode) repository.sourceVideos(sourceUrl!!, 6, sourceKind)
                                else repository.videoList(category, 6)
                            }.getOrElse { emptyList() }
                            val existing = list.map { it.videoId }.toSet()
                            val fresh = more.filter { it.videoId !in existing }
                            list.addAll(fresh)
                            if (more.isEmpty() || fresh.isEmpty()) hasMore = false
                        } finally {
                            loadingMore = false
                        }
                    }
                }

                // 点按暂停/播放：手势挂在 Pager 槽位内部（而非外层共享表面），
                // 纵向拖拽由 Pager 优先抢占，静止点按才落到本层，避免覆盖层垄断事件挡住翻页。
                val onFeedTap: () -> Unit = {
                    Log.d("Calculator_FEED", "onTap userPaused=$userPaused")
                    if (userPaused) { player.play(); userPaused = false }
                    else { player.pause(); userPaused = true }
                    FeedStateHolder.userPaused = userPaused
                }

                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    // 槽位只做黑底占位 + 点按层；视频表面统一挂在 Pager 外层（单一 TextureView），
                    // 避免相邻槽位各建表面导致单例 player 反复 attach/detach。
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

                // 中央播放钮：仅用户手动暂停态显示，播放态总隐藏；点击继续播放。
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
                    onDownload = { current?.let(onDownload) },
                    onOpenPanel = onOpenPanel,
                    onOpenSettings = onOpenSettings,
                    sourceType = if (isSourceMode) "api" else "category",
                    player = player,
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }
    }
}

private sealed interface FeedState {
    object Loading : FeedState
    object Empty : FeedState
    object Error : FeedState
    object Data : FeedState
}

@Composable
private fun FeedEmptyText(message: String, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(message, color = Color.White.copy(alpha = 0.7f))
    }
}
