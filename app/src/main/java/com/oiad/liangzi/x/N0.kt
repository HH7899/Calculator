package com.oiad.liangzi.x

/**
 * 原生加密桥接（保留原包名 com.oiad.liangzi.x.N0）。
 *
 * 原版 libq7.so 在 JNI_OnLoad 内通过 RegisterNatives 动态注册本类方法，
 * 类全限定名与方法名必须与原包一致，否则 FindClass / 注册失败。
 * 方法签名对照反编译 N0.java：
 *   a(byte[], String, String, byte[]) -> String[]   [handle, encryptedBody]
 *   b(long, byte[]) -> byte[]                       解密响应
 *   c(long) -> void                                 释放会话句柄
 *   d(int) -> int
 *   e(boolean) -> String                            业务主机名（按是否有代理）
 */
class N0 private constructor() {

    external fun a(body: ByteArray, method: String, path: String, sign: ByteArray): Array<String>

    external fun b(handle: Long, resp: ByteArray): ByteArray

    external fun c(handle: Long)

    external fun d(p: Int): Int

    external fun e(hasProxy: Boolean): String

    companion object {
        @JvmField
        val f1074a = N0()

        init {
            System.loadLibrary("q7")
        }
    }
}
