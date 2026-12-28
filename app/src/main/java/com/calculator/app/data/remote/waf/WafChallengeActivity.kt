package com.calculator.app.data.remote.waf

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.calculator.app.R
import java.net.URI
import java.net.URLDecoder

/**
 * WAF 挑战探针 Activity（路线 A 实测用）。
 *
 * 用一个独立 WebView 直接访问后端业务 URL，观察：
 *  1. 边缘是否在 WebView 内同样回 NC 滑块挑战页；
 *  2. 滑块能否渲染、成功后重放 URL 上的 u_asig/u_atoken/u_aref；
 *  3. 放行后边缘种植的 cookie；
 *  4. 业务响应（密文）是否回到 WebView。
 *
 * 日志全部落 logcat（tag O_WAF）与界面日志区，凭证写入 [WafCredentialStore]。
 */
class WafChallengeActivity : Activity() {

    private lateinit var webView: WebView
    private lateinit var logView: TextView
    private lateinit var urlInput: EditText
    private val logBuf = StringBuilder()

    companion object {
        private const val TAG = "Calculator_WAF"
        private const val DEFAULT_URL = "https://ak-0001.yyywu.com/v2/api/categories"
        private const val ORIGIN_UA =
            "Mozilla/5.0 (Linux; Android 13; Pixel 7 Build/TQ3A.230805.001; wv) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/120.0.0.0 Mobile Safari/537.36"
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 12, 12, 12)
        }

        urlInput = EditText(this).apply {
            setText(DEFAULT_URL)
            setSingleLine(true)
        }
        root.addView(urlInput, LinearLayout.LayoutParams(-1, -2))

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnLoad = Button(this).apply { text = "加载" }
        val btnCopy = Button(this).apply { text = "复制凭证" }
        val btnClear = Button(this).apply { text = "清日志" }
        val btnExit = Button(this).apply { text = "退出" }
        btnRow.addView(btnLoad, LinearLayout.LayoutParams(0, -2, 1f))
        btnRow.addView(btnCopy, LinearLayout.LayoutParams(0, -2, 1f))
        btnRow.addView(btnClear, LinearLayout.LayoutParams(0, -2, 1f))
        btnRow.addView(btnExit, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(btnRow, LinearLayout.LayoutParams(-1, -2))

        webView = WebView(this)
        root.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))

        logView = TextView(this).apply {
            textSize = 11f
            setTextIsSelectable(true)
        }
        val logScroll = ScrollView(this)
        logScroll.addView(logView)
        root.addView(logScroll, LinearLayout.LayoutParams(-1, 0, 0.7f))

        setContentView(root)

        val ws = webView.settings
        ws.javaScriptEnabled = true
        ws.domStorageEnabled = true
        ws.databaseEnabled = true
        ws.loadsImagesAutomatically = true
        ws.useWideViewPort = true
        ws.cacheMode = WebSettings.LOAD_DEFAULT
        ws.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        ws.userAgentString = ORIGIN_UA
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                log("== start: $url")
            }

            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                if (url != null) parseCredential(url)
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                log("== finished: $url")
                parseCredential(url ?: "")
                val host = URI(url ?: "").host ?: ""
                val ck = CookieManager.getInstance().getCookie(host)
                if (!ck.isNullOrEmpty()) WafCredentialStore.update(cookie = ck)
                dumpPageState(view)
            }

            override fun onReceivedError(
                view: WebView?,
                errorCode: Int,
                description: String?,
                failingUrl: String?
            ) {
                log("!! error $errorCode $description $failingUrl")
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(message: String?, lineNumber: Int, sourceId: String?) {
                log("[console] $message @$lineNumber")
            }
        }

        btnLoad.setOnClickListener {
            val u = urlInput.text.toString().trim()
            if (u.isNotEmpty()) webView.loadUrl(u)
        }
        btnCopy.setOnClickListener {
            val snap = WafCredentialStore.snapshot()
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("waf", snap))
            Toast.makeText(this, "凭证已复制", Toast.LENGTH_SHORT).show()
            log("[clipboard]\n$snap")
        }
        btnClear.setOnClickListener {
            logBuf.clear()
            renderLog()
        }
        btnExit.setOnClickListener { finish() }

        log("WAF 探针就绪，UA=$ORIGIN_UA")
        webView.loadUrl(urlInput.text.toString().trim())
    }

    private fun dumpPageState(view: WebView?) {
        view ?: return
        view.evaluateJavascript(
            "JSON.stringify({href:location.href,cookie:document.cookie," +
                "htmlLen:document.documentElement.outerHTML.length," +
                "isCaptcha:!!document.getElementById('renderData')||document.body.innerHTML.indexOf('aliyunCaptcha')>=0})"
        ) { json -> log("[page] $json") }
    }

    private fun parseCredential(url: String) {
        val uri = runCatching { URI(url) }.getOrNull() ?: return
        val raw = uri.rawQuery ?: return
        raw.split("&").forEach { kv ->
            val idx = kv.indexOf('=')
            val k = if (idx >= 0) kv.substring(0, idx) else kv
            val v = if (idx >= 0) {
                runCatching { URLDecoder.decode(kv.substring(idx + 1), "UTF-8") }
                    .getOrDefault(kv.substring(idx + 1))
            } else ""
            when (k) {
                "u_asig" -> WafCredentialStore.update(asig = v)
                "u_atoken" -> WafCredentialStore.update(atoken = v)
                "u_aref" -> WafCredentialStore.update(aref = v)
            }
        }
    }

    private fun log(msg: String) {
        Log.d(TAG, msg)
        synchronized(logBuf) {
            logBuf.append(msg).append('\n')
        }
        renderLog()
    }

    private fun renderLog() {
        val snap = WafCredentialStore.snapshot()
        logView.text = synchronized(logBuf) { logBuf.toString() } + "\n---- 凭证 ----\n$snap"
    }

    override fun onDestroy() {
        webView.apply {
            stopLoading()
            destroy()
        }
        super.onDestroy()
    }
}
