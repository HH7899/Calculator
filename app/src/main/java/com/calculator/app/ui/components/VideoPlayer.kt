package com.calculator.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material3.CircularProgressIndicator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import android.content.Context
import android.graphics.Matrix
import android.view.TextureView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.calculator.app.data.remote.V4OnlyDns
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * 构建播放器：数据源开启跨协议重定向，允许 http 源 302 跳转到 https CDN
 * （默认拒绝跨协议跳转，会抛 InvalidResponseCodeException: 302）。
 */
internal fun buildCalculatorPlayer(context: Context, repeatMode: Boolean): ExoPlayer {
    // 播放器走 OkHttp 数据源并强制 IPv4：部分 WiFi 公网 v6 出口不通，
    // 双栈视频 CDN（amemv 等）优先 v6 会被卡住；OkHttp 可挂 V4OnlyDns 过滤 AAAA。
    val playerClient = OkHttpClient.Builder()
        .dns(V4OnlyDns)
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
    val dataSourceFactory = DefaultDataSource.Factory(context, OkHttpDataSource.Factory(playerClient))
    // 信息流起播缓冲：起播所需时长下调，首帧更早出来；保留中等缓冲，弱网下不至于刚起播就反复卡顿。
    val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            /* minBufferMs = */ 15_000,
            /* maxBufferMs = */ 30_000,
            /* bufferForPlaybackMs = */ 800,
            /* bufferForPlaybackAfterRebufferMs = */ 2_500,
        )
        .build()
    return ExoPlayer.Builder(context)
        .setLoadControl(loadControl)
        .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
        .build().apply {
            this.repeatMode = if (repeatMode) ExoPlayer.REPEAT_MODE_ONE else ExoPlayer.REPEAT_MODE_OFF
            playWhenReady = false
        }
}

/**
 * 竖屏信息流共享 ExoPlayer。进程级常驻单例：进入功能页等二级页返回后不重建、不重启解码，
 * 当前媒体与播放位置保留；仅在进程结束时回收。
 */
@Volatile
private var cachedPlayer: ExoPlayer? = null

@Composable
fun rememberFeedExoPlayer(): ExoPlayer {
    val context = LocalContext.current.applicationContext
    val player = remember {
        cachedPlayer ?: buildCalculatorPlayer(context, repeatMode = true).also { cachedPlayer = it }
    }
    return player
}

/**
 * 生命周期感知：App 退到后台（ON_STOP/ON_PAUSE）暂停解码，避免锁屏/切后台仍有声画；
 * 回到前台（ON_START/ON_RESUME）仅当用户没手动暂停过才自动续播。
 */
@Composable
fun LifecycleAwarePlayer(player: ExoPlayer, userPaused: () -> Boolean) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_RESUME, Lifecycle.Event.ON_START ->
                    if (!userPaused()) player.play()
                else -> {}
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}

/**
 * 单一共享视频表面。整个信息流只挂一个原生 TextureView（叠在 Pager 外层），
 * 翻页不再为相邻槽位各建表面，从根上消除单例 player 在多个 TextureView 间
 * 反复 attach/detach、解码器反复重建导致的黑屏与旧帧残留。
 * fitAuto=true 保持原始比例（黑边适配），false 居中裁剪填满屏幕。
 */
@Composable
fun FeedVideoSurface(
    player: ExoPlayer,
    fitAuto: Boolean,
    ready: Boolean,
    modifier: Modifier = Modifier,
) {
    var videoW by remember { mutableStateOf(0) }
    var videoH by remember { mutableStateOf(0) }
    var tvRef by remember { mutableStateOf<TextureView?>(null) }

    // 监听视频尺寸，用于 TextureView 缩放适配（fit 黑边 / zoom 裁剪填满）。
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                videoW = videoSize.width
                videoH = videoSize.height
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    // 表面只绑这一个 TextureView：进入组合绑定，离开组合解绑，不在 update 里反复切。
    DisposableEffect(tvRef) {
        val tv = tvRef
        if (tv != null) {
            player.setVideoTextureView(tv)
            onDispose { player.setVideoTextureView(null) }
        } else {
            onDispose {}
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        AndroidView(
            factory = { ctx ->
                // TextureView 不支持背景 drawable（setBackgroundColor 会抛
                // UnsupportedOperationException），黑底由外层 Box 承担，这里不要设背景。
                TextureView(ctx).also { tv ->
                    tvRef = tv
                    tv.post { applyVideoTransform(tv, videoW, videoH, fitAuto) }
                }
            },
            update = { tv ->
                tvRef = tv
                applyVideoTransform(tv, videoW, videoH, fitAuto)
            },
            modifier = Modifier.fillMaxSize(),
        )
        // 新条目首帧未渲染前：压一层半透明暗底（保留上一条末帧轮廓做过渡，不裸露清晰旧脸），
        // 中央放轻量转圈，避免翻页时整屏纯黑；首帧就绪后移除。
        if (!ready) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = Color.White.copy(alpha = 0.6f),
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

/** 按视频尺寸与显示模式，对 TextureView 做居中 FIT / CENTER_CROP 缩放。 */
private fun applyVideoTransform(tv: TextureView, vw: Int, vh: Int, fitAuto: Boolean) {
    val pw = tv.width.toFloat()
    val ph = tv.height.toFloat()
    val matrix = Matrix()
    // 尺寸未就绪时先保持 identity（不做缩放），避免首帧被错误放大；拿到尺寸后再按比例算。
    if (vw <= 0 || vh <= 0 || pw <= 0f || ph <= 0f) {
        tv.setTransform(matrix)
        return
    }
    val scale = if (fitAuto) minOf(pw / vw, ph / vh) else maxOf(pw / vw, ph / vh)
    matrix.postScale(scale, scale, pw / 2f, ph / 2f)
    tv.setTransform(matrix)
}

/**
 * 切到指定条目：先清掉旧媒体，再加载新 url。
 * 表面由外层单一 FeedVideoSurface 持有并绑定，这里不手动清 surface。
 */
fun ExoPlayer.playMedia(url: String) {
    if (url.isBlank()) return
    pauseAndClear()
    setMediaItem(MediaItem.fromUri(url))
    prepare()
    playWhenReady = true
    play()
}

/** 暂停并释放当前媒体（保留 TextureView 绑定，避免画面黑屏）。 */
fun ExoPlayer.pauseAndClear() {
    playWhenReady = false
    pause()
    clearMediaItems()
}
