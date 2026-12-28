package com.calculator.app.ui.common

import android.content.Context
import androidx.compose.runtime.mutableStateOf

/**
 * 全局播放设置：自动连播 / 显示模式（自动适配 vs 铺满）。
 * 状态用 Compose mutableStateOf 驱动界面重组，持久化到 calculator_settings。
 */
object AppSettings {
    private const val PREFS = "calculator_settings"
    private const val K_AUTO = "auto_play"
    private const val K_FIT = "fit_auto"
    private const val K_HOME = "home_choice"
    private const val K_MUTED = "muted"

    /** 自动连播：播完当前条自动滑到下一条。 */
    val autoPlay = mutableStateOf(false)

    /** 显示模式：true=自动适配（保持比例，黑边）；false=铺满屏幕（裁剪填满）。 */
    val fitAuto = mutableStateOf(false)

    /** 默认主页：视频 / 壁纸 / 工具。 */
    val homeChoice = mutableStateOf("视频")

    /** 静音：进入播放页默认有声，可在右侧栏切换。 */
    val muted = mutableStateOf(false)

    /** 暗号已解锁：仅本次进程内有效，不写盘；进程被杀冷启动后回到计算器壳，需重输暗号。 */
    val unlocked = mutableStateOf(false)

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        autoPlay.value = p.getBoolean(K_AUTO, false)
        fitAuto.value = p.getBoolean(K_FIT, false)
        homeChoice.value = p.getString(K_HOME, "视频") ?: "视频"
        muted.value = p.getBoolean(K_MUTED, false)
    }

    fun setAutoPlay(context: Context, value: Boolean) {
        autoPlay.value = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_AUTO, value).apply()
    }

    fun setFitAuto(context: Context, value: Boolean) {
        fitAuto.value = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_FIT, value).apply()
    }

    fun setMuted(context: Context, value: Boolean) {
        muted.value = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_MUTED, value).apply()
    }

    fun setHomeChoice(context: Context, value: String) {
        homeChoice.value = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(K_HOME, value).apply()
    }

    /** 解锁标记只留在内存里，不持久化，避免冷启动后跳过计算器壳。 */
    fun setUnlocked(@Suppress("UNUSED_PARAMETER") context: Context, value: Boolean) {
        unlocked.value = value
    }
}
