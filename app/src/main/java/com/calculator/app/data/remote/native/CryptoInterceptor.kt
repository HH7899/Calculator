package com.calculator.app.data.remote.native

import android.content.Context
import android.util.Log
import com.oiad.liangzi.x.N0
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

/**
 * 原生加解密拦截器（对照原包 ot1）。
 *
 * - 仅对带 body 的 POST 加密请求体：N0.a(明文body, method, path, 签名材料)
 *   返回 [handle, encryptedBody]；
 * - 响应体字节经 N0.b(handle, 密文) 解密为明文；
 * - 用完 N0.c(handle) 释放会话句柄。
 */
class CryptoInterceptor(context: Context) : Interceptor {

    private val sign: ByteArray = SignMaterial.signatureBytes(context)
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.method != "POST" || request.body == null) {
            return chain.proceed(request)
        }

        val buffer = Buffer()
        request.body!!.writeTo(buffer)
        val rawBody = buffer.readByteArray()

        val out = N0.f1074a.a(rawBody, request.method, request.url.encodedPath, sign)
        val handle = out[0].toLong()
        val encryptedBody = out[1]
        Log.d("Calculator_NATIVE", "enc path=${request.url.encodedPath} raw=${rawBody.size} enc=${encryptedBody.length}")

        return try {
            val encryptedRequest = request.newBuilder()
                .post(encryptedBody.toRequestBody(mediaType))
                .build()
            val response = chain.proceed(encryptedRequest)

            val respBytes = response.body?.bytes() ?: ByteArray(0)
            val head = respBytes.copyOfRange(0, minOf(respBytes.size, 96))
            Log.d("Calculator_NATIVE", "preDec path=${request.url.encodedPath} code=${response.code} resp=${respBytes.size} ct=${response.header("Content-Type")} headHex=${hex(head)} headAscii=${ascii(head)}")

            // 非密文一律不进 N0.b，否则原生抛 J2 杀进程：
            //  1) WAF 挑战页（阿里 ESA NC 滑块 HTML）；
            //  2) 业务层明文信封（含 code/msg，如 403「请求无效」或解密后的明文）。
            // 加密信封为 {"data":"<base64>"}，顶层无 code/msg 键，需进 N0.b 解密。
            if (isPlainText(respBytes, response.code)) {
                Log.w("Calculator_NATIVE", "plain-text resp detected code=${response.code} skip decrypt resp=${respBytes.size}")
                return response.newBuilder().body(respBytes.toResponseBody(mediaType)).build()
            }

            val plain = N0.f1074a.b(handle, respBytes)
            Log.d("Calculator_NATIVE", "dec path=${request.url.encodedPath} code=${response.code} resp=${respBytes.size} plain=${plain.size}")
            runCatching {
                val plainHead = plain.copyOfRange(0, minOf(plain.size, 2048))
                Log.d("Calculator_NATIVE", "plainAscii path=${request.url.encodedPath} :: ${String(plainHead, Charsets.UTF_8)}")
            }
            response.newBuilder().body(plain.toResponseBody(mediaType)).build()
        } catch (t: Throwable) {
            Log.e("Calculator_NATIVE", "crypto path=${request.url.encodedPath} failed", t)
            throw t
        } finally {
            N0.f1074a.c(handle)
        }
    }

    /** 响应体是否为非密文：WAF 挑战 HTML、含 code/msg 的明文信封；加密信封 {"data":...} 即使 4xx 也进解密。 */
    private fun isPlainText(b: ByteArray, code: Int): Boolean {
        if (b.isEmpty()) return false
        val head = String(b, 0, minOf(b.size, 4096), Charsets.UTF_8)
        val isChallenge = head.contains("aliyunCaptcha") || head.contains("renderData") ||
            head.contains("CF_APP_WAF") || head.contains("19x5u7lo")
        if (isChallenge) return true
        // 明文信封带 code/msg 字段。
        if (head.contains("\"code\"") || head.contains("\"msg\"")) return true
        // 加密信封 {"data":"<base64>"}：无论状态码都进 N0.b 解密。
        if (head.trimStart().startsWith("{\"data\"")) return false
        // 其余非 2xx 保守按明文错误透传。
        return code !in 200..299
    }

    private fun hex(b: ByteArray): String = b.joinToString("") { "%02x".format(it) }

    private fun ascii(b: ByteArray): String =
        b.map { val v = it.toInt(); if (v in 32..126) Char(v) else '.' }.joinToString("")
}
