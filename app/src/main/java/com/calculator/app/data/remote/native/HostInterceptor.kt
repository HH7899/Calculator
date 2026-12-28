package com.calculator.app.data.remote.native

import android.content.Context
import android.net.ConnectivityManager
import com.oiad.liangzi.x.N0
import okhttp3.Interceptor
import okhttp3.Response

/**
 * 主机改写拦截器（对照原包 qa）。
 * 原生 N0.e(是否有代理) 返回业务主机名，把请求 host 改写为该主机。
 */
class HostInterceptor(context: Context) : Interceptor {

    private val appCtx = context.applicationContext

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val hasProxy = hasProxy()
        val host = N0.f1074a.e(hasProxy)
        if (host.isBlank() || request.url.host == host) {
            return chain.proceed(request)
        }
        val newUrl = request.url.newBuilder()
            .scheme("https")
            .host(host)
            .port(443)
            .build()
        return chain.proceed(request.newBuilder().url(newUrl).build())
    }

    private fun hasProxy(): Boolean {
        val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        return cm?.defaultProxy != null
    }
}
