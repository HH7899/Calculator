package com.calculator.app.data.remote.native

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * 签名材料（对照原包 oo0 context case 4，N0.a 第 4 参数）。
 *
 * A/B 对照：原版 App 上报的是自身签名证书 DER；O 使用独立 keystore，
 * 直接取本包签名会与原版不一致。这里内置从原版 APK META-INF/LIANGZI.RSA
 * 提取的签名证书 DER，作为第 4 个参数传给原生加密派生。
 */
object SignMaterial {

    /** 原版签名证书 DER（X.509，817 字节）。 */
    private val ORIG_CERT_HEX =
        "3082032d30820215a00302010202044706019f300d06092a864886f70d01010b05003046310b300906035504061302434e31143012060355040a130b796f7572636f6d6e616d65310b3009060355040b13024954311430120603550403130b796f7572636f6d6e616d653020170d3234303932373034303734365a180f32313234303930333034303734365a3046310b300906035504061302434e31143012060355040a130b796f7572636f6d6e616d65310b3009060355040b13024954311430120603550403130b796f7572636f6d6e616d6530820122300d06092a864886f70d01010105000382010f003082010a0282010100c9b9c53fbb2779f70175bfeac90b3e2ec13014ad461ad3d911dbeefaf5f531f275b089950f0f3a3958a798490aa71f27553d2adffa933b99795c1eb8f09bb85658838ff276953218d265b9762c94b5bee0862f13a065b9aececbf612288b6fdd69ee1b3692c6c53a9f86f2035b9b4c1213319aae6d25d852ef5391211009908c406f54e0d3d3f250c8b0e0e166e8f3b496e7b469e60093b285e87d764cfe464e5f599ca455f28f13b0434ab276983b6beed0810e9fcbd86092e95ba3be66bbd8b7b05de85c27d315d2f7a10b05b6b86ecca5cad0c8d5a83a9d7236aa54082a5cf3f9eab02f781d3e935be5544de791ce92b534198e0ca97e71c25ebac90f21f30203010001a321301f301d0603551d0e04160414366b9c0e00356937a549ed16dd4882b0f0a429a6300d06092a864886f70d01010b05000382010100c88d5f5408a10bdf32cdec9f839f8f600b47bcd350afb3a58bd4a0017486072730c89537092eda27f85573b6245399e02c40733d93665dcb701f5f99a4c128108fe67f638f5b3fb93c77653575a247bdef11491a4d61cf3db362fcc25693dd2b700359df661654f99e79a38b2f67c5dd2118727a86ff65b07634396027522dd6e912d533ec126ab24ba71c8969156c260390320f662569a26d97e1e023d7479f4e42cff557b253608ab5e901d40d74d3ccd40630e1fa617b1b6b715a24dcbb960f00bb7e22d98e6a88426c171cbd7f710f6864900ebe1d22ad6b5d2fd0ad26104b2f28e2dade9f837974a3d00c3d10b459a2f43b4f71e4cbedf80cb33bb4ba6a"

    fun signatureBytes(context: Context): ByteArray {
        return hexToBytes(ORIG_CERT_HEX)
    }

    /** 留作对照：取本包签名（O 独立 keystore 签名）。 */
    @Suppress("unused")
    fun ownSignatureBytes(context: Context): ByteArray {
        val pm = context.packageManager
        return runCatching {
            val packageName = context.packageName
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val pi = pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                pi.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                val pi = pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                pi.signatures
            }
            signatures?.firstOrNull()?.toByteArray() ?: ByteArray(0)
        }.getOrDefault(ByteArray(0))
    }

    private fun hexToBytes(hex: String): ByteArray {
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            out[i] = ((Character.digit(hex[i * 2], 16) shl 4)
                + Character.digit(hex[i * 2 + 1], 16)).toByte()
        }
        return out
    }
}
