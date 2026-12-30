package com.calculator.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calculator.app.ui.theme.TextPrimary
import kotlinx.coroutines.delay

/**
 * 全局纯文字轻提示：替代系统 Toast，避免 MIUI 在 Toast 左侧自动附带应用图标。
 * 仅显示文字气泡，不带任何图标。任意 Composable 内调用 [AppToast.show] 即可弹出。
 */
object AppToast {
    /** 当前提示内容；token 用于连续触发时重置自动消失计时。 */
    var message by mutableStateOf<String?>(null)
    var token by mutableStateOf(0L)
        private set

    fun show(msg: String) {
        message = msg
        token += 1
    }
}

/** 挂在根 Composition 最上层，消费 [AppToast] 状态渲染纯文字气泡。不拦截触摸。 */
@Composable
fun AppToastHost() {
    val msg = AppToast.message
    val token = AppToast.token

    LaunchedEffect(token) {
        if (AppToast.message != null) {
            delay(1800)
            if (AppToast.token == token) AppToast.message = null
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        if (msg != null) {
            Box(
                Modifier
                    .padding(bottom = 120.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White),
            ) {
                Text(
                    text = msg,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
        }
    }
}
