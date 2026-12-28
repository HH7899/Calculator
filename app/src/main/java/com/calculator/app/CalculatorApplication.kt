package com.calculator.app

import android.app.Application
import android.util.Log
import coil.Coil
import coil.ImageLoader
import com.oiad.liangzi.x.N0
import com.calculator.app.data.download.DownloadManager
import com.calculator.app.data.local.AppDatabase
import com.calculator.app.data.remote.NetworkClient
import com.calculator.app.data.remote.V4OnlyDns
import com.calculator.app.data.repository.AppRepository
import com.calculator.app.ui.common.AppSettings
import okhttp3.OkHttpClient

/**
 * 应用入口。对应原包 MyApplication：持有数据库、网络客户端与仓库单例。
 */
class CalculatorApplication : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var repository: AppRepository
        private set

    lateinit var downloader: DownloadManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        AppSettings.init(this)
        // 封面图片走 Coil：复用强制 IPv4 DNS，规避当前网络公网 v6 出口不通导致的封面卡死。
        Coil.setImageLoader(
            ImageLoader.Builder(this)
                .okHttpClient(OkHttpClient.Builder().dns(V4OnlyDns).build())
                .build()
        )
        probeNative()
        database = AppDatabase.get(this)
        repository = AppRepository(NetworkClient(this).api, database)
        downloader = DownloadManager(this, repository, database)
    }

    /** 探针：验证 libq7.so 可加载、RegisterNatives 成功，并取原生返回的主机名。 */
    private fun probeNative() {
        runCatching {
            val hostNoProxy = N0.f1074a.e(false)
            val hostProxy = N0.f1074a.e(true)
            Log.d("Calculator_NATIVE", "host(noProxy)=$hostNoProxy host(proxy)=$hostProxy")
        }.onFailure {
            Log.e("Calculator_NATIVE", "native load/probe failed", it)
        }
    }

    companion object {
        lateinit var instance: CalculatorApplication
            private set
    }
}
