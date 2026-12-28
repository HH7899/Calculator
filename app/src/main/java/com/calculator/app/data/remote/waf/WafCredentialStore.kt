package com.calculator.app.data.remote.waf

/**
 * WAF 挑战通过后的凭证缓存（内存级，重启失效）。
 *
 * 阿里 ESA NC 滑块通过后，重放原始业务请求时携带：
 *  - GET：u_asig / u_atoken / u_aref 作为 query 参数；
 *  - POST：作为隐藏表单字段；
 *  - 同时边缘可能在主域种植信任 cookie。
 *
 * 这些值先由 WebView 探针实测确认形态，再回填到原生 OkHttp 通道。
 */
object WafCredentialStore {

    @Volatile private var _cookie: String = ""
    @Volatile private var _uAsig: String = ""
    @Volatile private var _uAtoken: String = ""
    @Volatile private var _uAref: String = ""
    @Volatile private var _solvedAt: Long = 0

    val cookie: String get() = _cookie
    val uAsig: String get() = _uAsig
    val uAtoken: String get() = _uAtoken
    val uAref: String get() = _uAref
    val solvedAt: Long get() = _solvedAt

    @Synchronized
    fun isSolved(): Boolean = _solvedAt > 0

    @Synchronized
    fun update(
        cookie: String? = null,
        asig: String? = null,
        atoken: String? = null,
        aref: String? = null,
    ) {
        if (!cookie.isNullOrEmpty()) _cookie = cookie
        if (!asig.isNullOrEmpty()) _uAsig = asig
        if (!atoken.isNullOrEmpty()) _uAtoken = atoken
        if (!aref.isNullOrEmpty()) _uAref = aref
        _solvedAt = System.currentTimeMillis()
    }

    @Synchronized
    fun reset() {
        _cookie = ""
        _uAsig = ""
        _uAtoken = ""
        _uAref = ""
        _solvedAt = 0
    }

    @Synchronized
    fun snapshot(): String = buildString {
        append("solvedAt=").append(_solvedAt)
        append("\ncookie=").append(_cookie)
        append("\nu_asig=").append(_uAsig)
        append("\nu_atoken=").append(_uAtoken)
        append("\nu_aref=").append(_uAref)
    }
}
