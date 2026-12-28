package com.calculator.app.data.remote

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.MediaType.Companion.toMediaType
import okio.Buffer

/**
 * 全量诊断拦截器（最外层），用于定位 WAF/后端对复刻通道的拦截层级。
 *
 * 记录：请求方法/URL、全量请求头、加密前明文 body；响应状态码、全量响应头、响应 body 全量。
 * 日志 tag 统一 O_DIAG，便于在 logcat 中单独过滤。
 */
class DiagnosticInterceptor : Interceptor {

    companion object {
        private const val TAG = "Calculator_DIAG"
        private const val MAX_BODY = 4096
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()

        val reqBody = req.body?.let { body ->
            val buf = Buffer()
            body.writeTo(buf)
            truncate(buf.readByteArray())
        } ?: ByteArray(0)

        Log.d(TAG, "── REQ ${req.method} ${req.url}")
        req.headers.forEach { (k, v) -> Log.d(TAG, "  H> $k: $v") }
        if (reqBody.isNotEmpty()) {
            Log.d(TAG, "  BODY> hex=${hex(reqBody)}")
            Log.d(TAG, "  BODY> ascii=${ascii(reqBody)}")
        }

        val resp = try {
            chain.proceed(req)
        } catch (t: Throwable) {
            Log.e(TAG, "  PROCEED failed: ${t.javaClass.simpleName}: ${t.message}", t)
            throw t
        }

        val respBody = resp.body?.bytes() ?: ByteArray(0)
        val head = truncate(respBody)

        Log.d(TAG, "── RESP code=${resp.code} proto=${resp.protocol} url=${resp.request.url}")
        resp.headers.forEach { (k, v) -> Log.d(TAG, "  H< $k: $v") }
        Log.d(TAG, "  BODY< len=${respBody.size} hex=${hex(head)}")
        Log.d(TAG, "  BODY< ascii=${ascii(head)}")

        // 把已消费的响应体回填，避免上层读到空 body。
        return resp.newBuilder()
            .body(respBody.toResponseBody("application/json".toMediaType()))
            .build()
    }

    private fun truncate(b: ByteArray): ByteArray =
        if (b.size <= MAX_BODY) b else b.copyOfRange(0, MAX_BODY)

    private fun hex(b: ByteArray): String =
        b.joinToString("") { "%02x".format(it) }

    private fun ascii(b: ByteArray): String =
        b.map { val v = it.toInt(); if (v in 32..126) Char(v) else '.' }.joinToString("")
}
