package com.calculator.app.data.remote

import android.content.Context
import com.calculator.app.data.remote.native.CryptoInterceptor
import com.calculator.app.data.remote.native.HostInterceptor
import com.calculator.app.data.remote.waf.SystemCookieJar
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * 网络客户端。
 *
 * 原版走「主机改写 → UA 补充 → 原生加解密（libq7.so）」拦截器链；
 * O 按移植原生层方案逐步接回。
 */
class NetworkClient(private val context: Context) {

    companion object {
        const val BASE_URL = "https://ak-0001.yyywu.com/"
    }

    val api: ApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttp())
            .build()
        retrofit.create(ApiService::class.java)
    }

    private fun okHttp(): OkHttpClient = OkHttpClient.Builder()
        // qa：原生主机改写 → oc：UA 补充 → ot1：原生加解密；最外层挂全量诊断日志
        .dns(V4OnlyDns)
        .protocols(listOf(Protocol.HTTP_1_1))
        .cookieJar(SystemCookieJar())
        .addInterceptor(DiagnosticInterceptor())
        .addInterceptor(HostInterceptor(context))
        .addInterceptor(UaInterceptor())
        .addInterceptor(CryptoInterceptor(context))
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    /** UA 补充：原包 oc。实测业务客户端 UA = TIK/2.0.3 (Android 9; Mi Note 3)，无 Accept/Accept-Language。 */
    private class UaInterceptor : Interceptor {
        private val defaultUa = "TIK/2.0.3 (Android 9; Mi Note 3)"

        override fun intercept(chain: Interceptor.Chain): Response {
            val req = chain.request().newBuilder()
                .header("User-Agent", defaultUa)
                .build()
            return chain.proceed(req)
        }
    }
}
