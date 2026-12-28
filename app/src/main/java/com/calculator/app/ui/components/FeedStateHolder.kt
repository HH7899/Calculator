package com.calculator.app.ui.components

import androidx.compose.runtime.mutableStateListOf
import com.calculator.app.data.remote.DEFAULT_CATEGORY
import com.calculator.app.data.remote.dto.NetworkVideoModel

/**
 * 跨导航保留的信息流状态。
 * 进入功能页等二级页再返回时，导航会把 HomeScreen 移出组合并清空 remember，
 * 这里用进程级单例缓存列表、当前页与分类/源选择，返回后直接恢复，不重新拉列表、不回第一页。
 */
object FeedStateHolder {
    val list = mutableStateListOf<NetworkVideoModel>()

    var currentPage: Int = 0
        set(value) { field = value.coerceAtLeast(0) }

    var category: Int = DEFAULT_CATEGORY
    var sourceUrl: String? = null
    var sourceKind: String = "direct"
    var userPaused: Boolean = false

    fun resetSelection(category: Int, sourceUrl: String?, sourceKind: String) {
        this.category = category
        this.sourceUrl = sourceUrl
        this.sourceKind = sourceKind
    }

    fun clear() {
        list.clear()
        currentPage = 0
        category = DEFAULT_CATEGORY
        sourceUrl = null
        sourceKind = "direct"
        userPaused = false
    }
}
