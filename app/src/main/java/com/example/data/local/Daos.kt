package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SatelliteDao {
    @Query("SELECT * FROM cached_satellites ORDER BY objectName ASC")
    fun observeAll(): Flow<List<CachedSatelliteEntity>>

    @Query("SELECT * FROM cached_satellites WHERE category = :category ORDER BY objectName ASC")
    fun observeByCategory(category: String): Flow<List<CachedSatelliteEntity>>

    @Query("SELECT * FROM cached_satellites WHERE noradCatId = :noradId LIMIT 1")
    suspend fun getByNoradId(noradId: Int): CachedSatelliteEntity?

    @Query("SELECT MAX(cachedAtMillis) FROM cached_satellites WHERE category = :category")
    suspend fun getLatestCacheTime(category: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedSatelliteEntity>)

    @Query("DELETE FROM cached_satellites WHERE category = :category")
    suspend fun clearCategory(category: String)
}

@Dao
interface WeatherDao {
    @Query("SELECT * FROM cached_weather WHERE locationKey = :key LIMIT 1")
    suspend fun getByLocationKey(key: String): CachedWeatherEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedWeatherEntity)
}

@Dao
interface FavoritesDao {
    @Query("SELECT * FROM favorites ORDER BY addedAtMillis DESC")
    fun observeAll(): Flow<List<FavoriteObjectEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE objectKey = :key)")
    fun observeIsFavorite(key: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteObjectEntity)

    @Query("DELETE FROM favorites WHERE objectKey = :key")
    suspend fun deleteByKey(key: String)
}

@Dao
interface AiChatDao {
    @Query("SELECT * FROM ai_messages ORDER BY timestampMillis ASC")
    fun observeMessages(): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: AiMessageEntity)

    @Query("DELETE FROM ai_messages")
    suspend fun clearAll()
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM app_notifications ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity)

    @Query("UPDATE app_notifications SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM app_notifications")
    suspend fun clearAll()
}
