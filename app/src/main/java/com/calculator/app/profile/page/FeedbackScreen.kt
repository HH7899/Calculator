package com.calculator.app.profile.page

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavHostController
import com.calculator.app.ui.theme.TextPrimary

private const val FEEDBACK_URL = "https://my.feishu.cn/share/base/form/shrcnNFhBkCFgiYhD7RhF3KXGkf"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FeedbackScreen(nav: NavHostController) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
    ) {
        // 顶栏
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { nav.popBackStack() }) {
                Text("←", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
            Text("意见反馈", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
        }

        AndroidView(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            factory = { ctx ->
                val webView = WebView(ctx)
                webView.webViewClient = WebViewClient()
                webView.webChromeClient = WebChromeClient()
                CookieManager.getInstance().setAcceptCookie(true)

                webView.settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = false
                    // 沿用系统默认移动 UA，仅剥离 WebView 标记（对齐原版）
                    userAgentString = WebSettings.getDefaultUserAgent(ctx)
                        .replace(" wv", "")
                        .replace("(wv)", "")
                }

                val frame = FrameLayout(ctx)
                frame.setBackgroundColor(android.graphics.Color.WHITE)
                frame.addView(webView, FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ))
                webView.setBackgroundColor(android.graphics.Color.WHITE)
                webView.loadUrl(FEEDBACK_URL)
                frame
            },
        )
    }
}
