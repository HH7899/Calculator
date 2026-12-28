package com.calculator.app.profile.page

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.compose.ui.viewinterop.AndroidView
import com.calculator.app.ui.components.LifecycleAwarePlayer
import com.calculator.app.ui.components.buildCalculatorPlayer
import com.calculator.app.ui.components.playMedia

/** 单条接口视频播放：全屏黑底，直接播放接口直链 mp4。 */
@Composable
fun ApiPlayerScreen(nav: NavHostController, url: String, title: String) {
    val context = LocalContext.current.applicationContext
    val player = remember { buildCalculatorPlayer(context, repeatMode = false) }
    var userPaused by remember { mutableStateOf(false) }
    LifecycleAwarePlayer(player) { userPaused }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    LaunchedEffect(url) {
        Log.d("Calculator_API", "play url=$url")
        if (url.isNotBlank()) player.playMedia(url)
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { pv ->
                pv.player = player
                pv.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            },
            modifier = Modifier.fillMaxSize(),
        )
        // 中央播放钮：仅用户手动暂停态显示；点击继续播放。
        if (userPaused) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                    .clickable { player.play(); userPaused = false },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "播放",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { nav.popBackStack() }) {
                Text("←", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Text(title.ifBlank { "接口视频" }, color = Color.White)
        }
    }
}
