package com.calculator.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.calculator.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY timestamp DESC")
    fun all(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE videoId = :videoId LIMIT 1")
    suspend fun findByVideoId(videoId: String): HistoryEntity?

    @Insert suspend fun insert(item: HistoryEntity)
    @Delete suspend fun delete(item: HistoryEntity)

    @Query("UPDATE history SET cover = :cover WHERE videoId = :videoId")
    suspend fun updateCover(videoId: String, cover: String)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY timestamp DESC")
    fun all(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE playUrl = :url LIMIT 1")
    suspend fun findByPlayUrl(url: String): DownloadEntity?

    @Insert suspend fun insert(item: DownloadEntity): Long
    @Update suspend fun update(item: DownloadEntity)
    @Delete suspend fun delete(item: DownloadEntity)
}

@Dao
interface ApiVideoFavoriteDao {
    @Query("SELECT * FROM api_video_favorites ORDER BY timestamp DESC")
    fun all(): Flow<List<ApiVideoFavoriteEntity>>

    @Query("SELECT * FROM api_video_favorites WHERE videoId = :videoId LIMIT 1")
    suspend fun findByVideoId(videoId: String): ApiVideoFavoriteEntity?

    @Insert suspend fun insert(item: ApiVideoFavoriteEntity)
    @Delete suspend fun delete(item: ApiVideoFavoriteEntity)

    @Query("UPDATE api_video_favorites SET cover = :cover WHERE videoId = :videoId")
    suspend fun updateCover(videoId: String, cover: String)

    @Query("DELETE FROM api_video_favorites")
    suspend fun clearAll()
}

@Dao
interface CategoryVideoFavoriteDao {
    @Query("SELECT * FROM category_video_favorites ORDER BY timestamp DESC")
    fun all(): Flow<List<CategoryVideoFavoriteEntity>>

    @Query("SELECT * FROM category_video_favorites WHERE categoryId = :id LIMIT 1")
    suspend fun findByCategoryId(id: String): CategoryVideoFavoriteEntity?

    @Insert suspend fun insert(item: CategoryVideoFavoriteEntity)
    @Delete suspend fun delete(item: CategoryVideoFavoriteEntity)

    @Query("UPDATE category_video_favorites SET cover = :cover WHERE categoryId = :categoryId")
    suspend fun updateCover(categoryId: String, cover: String)

    @Query("DELETE FROM category_video_favorites")
    suspend fun clearAll()
}

@Dao
interface WallpaperFavoriteDao {
    @Query("SELECT * FROM wallpaper_favorites ORDER BY timestamp DESC")
    fun all(): Flow<List<WallpaperFavoriteEntity>>

    @Insert suspend fun insert(item: WallpaperFavoriteEntity)
    @Delete suspend fun delete(item: WallpaperFavoriteEntity)

    @Query("SELECT * FROM wallpaper_favorites WHERE wallpaperId=:id LIMIT 1")
    suspend fun findByWallpaperId(id: String): WallpaperFavoriteEntity?

    @Query("DELETE FROM wallpaper_favorites")
    suspend fun clearAll()
}

@Dao
interface WallpaperHistoryDao {
    @Query("SELECT * FROM wallpaper_history ORDER BY timestamp DESC")
    fun all(): Flow<List<WallpaperHistoryEntity>>

    @Query("SELECT * FROM wallpaper_history WHERE wallpaperId = :id LIMIT 1")
    suspend fun findByWallpaperId(id: String): WallpaperHistoryEntity?

    @Insert suspend fun insert(item: WallpaperHistoryEntity)
    @Delete suspend fun delete(item: WallpaperHistoryEntity)

    @Query("DELETE FROM wallpaper_history")
    suspend fun clearAll()
}

@Dao
interface ApiVideoHistoryDao {
    @Query("SELECT * FROM api_video_history ORDER BY timestamp DESC")
    fun all(): Flow<List<ApiVideoHistoryEntity>>

    @Query("SELECT * FROM api_video_history WHERE videoId = :videoId LIMIT 1")
    suspend fun findByVideoId(videoId: String): ApiVideoHistoryEntity?

    @Insert suspend fun insert(item: ApiVideoHistoryEntity)
    @Delete suspend fun delete(item: ApiVideoHistoryEntity)

    @Query("UPDATE api_video_history SET cover = :cover WHERE videoId = :videoId")
    suspend fun updateCover(videoId: String, cover: String)

    @Query("DELETE FROM api_video_history")
    suspend fun clearAll()
}

@Dao
interface ApiConfigDao {
    @Query("SELECT * FROM api_configs ORDER BY timestamp DESC")
    fun all(): Flow<List<ApiConfigEntity>>

    @Insert suspend fun insert(item: ApiConfigEntity): Long

    @Query("UPDATE api_configs SET valid = :valid WHERE id = :id")
    suspend fun updateValid(id: Long, valid: Int)

    @Delete suspend fun delete(item: ApiConfigEntity)
}
