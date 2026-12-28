package com.calculator.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.calculator.app.data.local.dao.*
import com.calculator.app.data.local.entity.*

@Database(
    entities = [
        HistoryEntity::class,
        DownloadEntity::class,
        ApiVideoFavoriteEntity::class,
        CategoryVideoFavoriteEntity::class,
        WallpaperFavoriteEntity::class,
        WallpaperHistoryEntity::class,
        ApiVideoHistoryEntity::class,
        ApiConfigEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun downloadDao(): DownloadDao
    abstract fun apiVideoFavoriteDao(): ApiVideoFavoriteDao
    abstract fun categoryVideoFavoriteDao(): CategoryVideoFavoriteDao
    abstract fun wallpaperFavoriteDao(): WallpaperFavoriteDao
    abstract fun wallpaperHistoryDao(): WallpaperHistoryDao
    abstract fun apiVideoHistoryDao(): ApiVideoHistoryDao
    abstract fun apiConfigDao(): ApiConfigDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "calculator.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
