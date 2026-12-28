package com.calculator.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 本地库实体。表名与原包 AppDatabase 一致；字段为还原后的通用结构，
 * 接入真实报文后按实际列微调。
 */

/** 通用浏览历史（分类视频 / 接口视频）。 */
@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoId: String = "",
    val title: String = "",
    val cover: String = "",
    val playUrl: String = "",
    val sourceType: String = "category", // category / api
    val timestamp: Long = System.currentTimeMillis(),
)

/** 下载任务与记录。 */
@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val cover: String = "",
    val playUrl: String = "",
    val progress: Int = 0,
    val status: Int = 0, // 0 进行中 1 完成 2 失败
    val timestamp: Long = System.currentTimeMillis(),
)

/** 接口视频收藏。 */
@Entity(tableName = "api_video_favorites")
data class ApiVideoFavoriteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoId: String = "",
    val title: String = "",
    val cover: String = "",
    val playUrl: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

/** 分类视频收藏。 */
@Entity(tableName = "category_video_favorites")
data class CategoryVideoFavoriteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: String = "",
    val title: String = "",
    val cover: String = "",
    val playUrl: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

/** 壁纸收藏。 */
@Entity(tableName = "wallpaper_favorites")
data class WallpaperFavoriteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wallpaperId: String = "",
    val title: String = "",
    val coverUrl: String = "",
    val url: String = "",
    val thumb: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

/** 壁纸浏览历史（仅壁纸模块内部使用）。 */
@Entity(tableName = "wallpaper_history")
data class WallpaperHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wallpaperId: String = "",
    val title: String = "",
    val coverUrl: String = "",
    val url: String = "",
    val thumb: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

/** 接口视频浏览历史。 */
@Entity(tableName = "api_video_history")
data class ApiVideoHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoId: String = "",
    val title: String = "",
    val cover: String = "",
    val playUrl: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

/** 自定义/内置网络接口配置（用户添加的持久化到本地库；内置清单由默认值兜底）。 */
@Entity(tableName = "api_configs")
data class ApiConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "",
    val url: String = "",
    val source: String = "custom", // builtin / custom
    val valid: Int = 0, // 0 未测/失效 1 有效
    val timestamp: Long = System.currentTimeMillis(),
)
