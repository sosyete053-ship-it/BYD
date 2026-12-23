package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_places")
data class SavedPlaceEntity(
    @PrimaryKey val id: String,
    val label: String, // "Ev", "İş", or custom name
    val type: String,  // "HOME", "WORK", "FAVORITE"
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "route_history")
data class RouteHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val queryOrName: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val isRoute: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "trip_logs")
data class TripLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val destinationName: String,
    val distanceKm: Double,
    val durationMinutes: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_stations")
data class FavoriteStationEntity(
    @PrimaryKey val stationId: String,
    val title: String,
    val moduleType: String,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
    val streamUrl: String? = null,
    val externalUrl: String? = null,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_media")
data class RecentMediaEntity(
    @PrimaryKey val itemId: String,
    val title: String,
    val subtitle: String,
    val moduleType: String,
    val streamUrl: String? = null,
    val thumbnailUrl: String? = null,
    val externalUrl: String? = null,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "youtube_cache")
data class YouTubeCacheEntity(
    @PrimaryKey val cacheKey: String,
    val payloadJson: String,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "youtube_search_history")
data class YouTubeSearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "discovered_radios")
data class DiscoveredRadioEntity(
    @PrimaryKey val stationId: String,
    val name: String,
    val categoryLabel: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val bitrateKbps: Int = 0,
    val codec: String = "",
    val lastVerifiedOk: Boolean = false,
    val lastCheckedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vehicle_command_logs")
data class VehicleCommandLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actionName: String,
    val payloadJson: String,
    val status: String,
    val detailMessage: String,
    val timestamp: Long = System.currentTimeMillis()
)
