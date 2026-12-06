package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CachedSatelliteEntity::class,
        CachedWeatherEntity::class,
        FavoriteObjectEntity::class,
        AiMessageEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AasmanDatabase : RoomDatabase() {
    abstract fun satelliteDao(): SatelliteDao
    abstract fun weatherDao(): WeatherDao
    abstract fun favoritesDao(): FavoritesDao
    abstract fun aiChatDao(): AiChatDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        fun build(context: Context): AasmanDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AasmanDatabase::class.java,
                "aasman360_cache.db"
            ).fallbackToDestructiveMigration(true).build()
    }
}
