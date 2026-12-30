package com.calculator.app.profile.page

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import com.calculator.app.CalculatorApplication
import com.calculator.app.data.remote.dto.NetworkVideoModel
import com.calculator.app.ui.components.RecordFeedPager

/**
 * 收藏 / 历史 / 下载 三组记录的滑播宿主：按 sourceType 在进页时读取本地记录，
 * 一次性交给 [RecordFeedPager] 做上下滑沉浸播放，避免在路由间传大列表。
 * sourceType: fav=分类收藏 / apiFav=接口收藏 / history=历史 / download=下载。
 */
@Composable
fun RecordFeedHost(nav: NavHostController, initialIndex: Int, sourceType: String) {
    val repository = CalculatorApplication.instance.repository
    val downloader = CalculatorApplication.instance.downloader

    val categoryFav by repository.categoryFavorites.collectAsState(initial = emptyList())
    val apiFav by repository.apiFavorites.collectAsState(initial = emptyList())
    val categoryHistory by repository.history.collectAsState(initial = emptyList())
    val apiHistory by repository.apiHistory.collectAsState(initial = emptyList())
    val downloads by repository.downloads.collectAsState(initial = emptyList())

    val models: List<NetworkVideoModel> = remember(
        sourceType, categoryFav, apiFav, categoryHistory, apiHistory, downloads,
    ) {
        when (sourceType) {
            "fav" -> categoryFav.map { row ->
                NetworkVideoModel(videoId = row.categoryId, url = row.playUrl, thumbnailUrl = row.cover)
            }
            "apiFav" -> apiFav.map { row ->
                NetworkVideoModel(videoId = row.videoId, url = row.playUrl, thumbnailUrl = row.cover)
            }
            "history" -> {
                val mappedCat = categoryHistory.map { row ->
                    NetworkVideoModel(videoId = row.videoId, url = row.playUrl, thumbnailUrl = row.cover)
                }
                val mappedApi = apiHistory.map { row ->
                    NetworkVideoModel(videoId = row.videoId, url = row.playUrl, thumbnailUrl = row.cover)
                }
                mappedCat + mappedApi
            }
            "download" -> downloads.map { row ->
                val local = downloader.resolveLocalVideo(row) ?: row.playUrl
                NetworkVideoModel(videoId = row.id.toString(), url = local, thumbnailUrl = row.cover)
            }
            else -> emptyList()
        }.also {
            Log.d("Calculator_RECORD", "host sourceType=$sourceType size=${it.size}")
        }
    }

    RecordFeedPager(
        items = models,
        initialIndex = initialIndex,
        sourceType = if (sourceType == "fav") "category" else "api",
    )
}
