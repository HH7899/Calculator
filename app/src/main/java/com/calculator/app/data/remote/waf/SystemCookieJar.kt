package com.calculator.app.data.remote.waf

import android.webkit.CookieManager
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/**
 * 委托系统 [CookieManager] 的 CookieJar。
 *
 * 同一 App 进程内，WebView 与 OkHttp 共用系统 CookieManager：
 * WebView 过 WAF 滑块后种入的信任 cookie，原生 OkHttp 请求自动带上；
 * 反之原生响应 Set-Cookie 也会回写系统 CookieManager。
 */
class SystemCookieJar : CookieJar {

    private val cm: CookieManager = CookieManager.getInstance()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies.forEach { cm.setCookie(url.toString(), it.toString()) }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val raw = cm.getCookie(url.toString()) ?: return emptyList()
        if (raw.isEmpty()) return emptyList()
        return raw.split("; ")
            .mapNotNull { Cookie.parse(url, it) }
    }
}
