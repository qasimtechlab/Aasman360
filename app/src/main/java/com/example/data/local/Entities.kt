package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_satellites")
data class CachedSatelliteEntity(
    @PrimaryKey val noradCatId: Int,
    val objectName: String,
    val objectId: String,
    val category: String,
    val epoch: String,
    val meanMotion: Double,
    val eccentricity: Double,
    val inclination: Double,
    val raOfAscNode: Double,
    val argOfPericenter: Double,
    val meanAnomaly: Double,
    val bstar: Double,
    val meanMotionDot: Double,
    val meanMotionDdot: Double,
    val classificationType: String,
    val revAtEpoch: Int,
    val isActiveOperational: Boolean,
    val dataSource: String,
    val cachedAtMillis: Long
)

@Entity(tableName = "cached_weather")
data class CachedWeatherEntity(
    @PrimaryKey val locationKey: String,
    val payloadJson: String,
    val cachedAtMillis: Long
)

@Entity(tableName = "favorites")
data class FavoriteObjectEntity(
    @PrimaryKey val objectKey: String,
    val title: String,
    val category: String,
    val subtitle: String,
    val addedAtMillis: Long
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String,
    val content: String,
    val contextLabel: String?,
    val timestampMillis: Long
)

@Entity(tableName = "app_notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String,
    val timestampMillis: Long,
    val isRead: Boolean = false
)
