package com.calculator.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.calculator.app.ui.navigation.AppNavigation
import com.calculator.app.ui.theme.CalculatorTheme

/**
 * 主 Activity。先读隐私同意标记，已同意进主界面，未同意由导航层先弹隐私政策。
 */
class MainActivity : ComponentActivity() {

    private val privacyPrefs = "privacy_policy_prefs"
    private val privacyKey = "privacy_policy_agreed"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ensureStoragePermission()
        val agreed = getSharedPreferences(privacyPrefs, MODE_PRIVATE)
            .getBoolean(privacyKey, false)

        setContent {
            CalculatorTheme {
                AppNavigation(privacyAgreed = agreed)
            }
        }
    }

    /** Android 9 及以下下载写公共 Download 目录，需运行时申请存储权限。 */
    private fun ensureStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return
        val writeGranted = checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED
        if (!writeGranted) {
            requestPermissions(
                arrayOf(
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                ),
                1001
            )
        }
    }
}
