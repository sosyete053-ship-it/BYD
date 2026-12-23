package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface CockpitDao {
    @Query("SELECT * FROM saved_places ORDER BY CASE type WHEN 'HOME' THEN 0 WHEN 'WORK' THEN 1 ELSE 2 END, updatedAt DESC")
    fun observeSavedPlaces(): Flow<List<SavedPlaceEntity>>

    @Query("SELECT * FROM saved_places WHERE type = :type LIMIT 1")
    suspend fun getPlaceByType(type: String): SavedPlaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedPlace(place: SavedPlaceEntity)

    @Query("DELETE FROM saved_places WHERE id = :id")
    suspend fun deleteSavedPlace(id: String)

    @Query("SELECT * FROM route_history ORDER BY timestamp DESC LIMIT 20")
    fun observeHistory(): Flow<List<RouteHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: RouteHistoryEntity)

    @Query("DELETE FROM route_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM trip_logs WHERE timestamp >= :sinceMs ORDER BY timestamp DESC")
    suspend fun getTripsSince(sinceMs: Long): List<TripLogEntity>

    @Query("SELECT * FROM trip_logs ORDER BY timestamp DESC LIMIT 30")
    fun observeTrips(): Flow<List<TripLogEntity>>

    @Insert
    suspend fun insertTripLog(log: TripLogEntity)

    @Query("DELETE FROM trip_logs")
    suspend fun clearTripLogs()

    @Query("SELECT stationId FROM favorite_stations")
    fun observeFavoriteStationIds(): Flow<List<String>>

    @Query("SELECT * FROM favorite_stations ORDER BY addedAt DESC")
    fun observeFavoriteStations(): Flow<List<FavoriteStationEntity>>

    @Query("SELECT * FROM favorite_stations ORDER BY addedAt DESC")
    suspend fun getFavoriteStationsOnce(): List<FavoriteStationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteStation(station: FavoriteStationEntity)

    @Query("DELETE FROM favorite_stations WHERE stationId = :stationId")
    suspend fun deleteFavoriteStation(stationId: String)

    // Recent Media
    @Query("SELECT * FROM recent_media ORDER BY playedAt DESC LIMIT 30")
    fun observeRecentMedia(): Flow<List<RecentMediaEntity>>

    @Query("SELECT * FROM recent_media ORDER BY playedAt DESC LIMIT 20")
    suspend fun getRecentMediaOnce(): List<RecentMediaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentMedia(item: RecentMediaEntity)

    @Query("DELETE FROM recent_media")
    suspend fun clearRecentMedia()

    // YouTube Cache & Search History
    @Query("SELECT * FROM youtube_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun getYouTubeCache(key: String): YouTubeCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putYouTubeCache(entry: YouTubeCacheEntity)

    @Query("DELETE FROM youtube_cache WHERE cachedAt < :olderThanMs")
    suspend fun pruneYouTubeCache(olderThanMs: Long)

    @Query("SELECT * FROM youtube_search_history ORDER BY timestamp DESC LIMIT 15")
    fun observeYouTubeSearchHistory(): Flow<List<YouTubeSearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertYouTubeSearch(item: YouTubeSearchHistoryEntity)

    @Query("DELETE FROM youtube_search_history")
    suspend fun clearYouTubeSearchHistory()

    // Dynamically Discovered Radios
    @Query("SELECT * FROM discovered_radios ORDER BY name ASC")
    fun observeDiscoveredRadios(): Flow<List<DiscoveredRadioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiscoveredRadios(items: List<DiscoveredRadioEntity>)

    @Query("DELETE FROM discovered_radios")
    suspend fun clearDiscoveredRadios()

    @Query("SELECT * FROM vehicle_command_logs ORDER BY timestamp DESC LIMIT 40")
    fun observeVehicleCommandLogs(): Flow<List<VehicleCommandLogEntity>>

    @Insert
    suspend fun insertVehicleCommandLog(log: VehicleCommandLogEntity)

    @Query("DELETE FROM vehicle_command_logs")
    suspend fun clearVehicleCommandLogs()
}

@Database(
    entities = [
        SavedPlaceEntity::class,
        RouteHistoryEntity::class,
        TripLogEntity::class,
        FavoriteStationEntity::class,
        RecentMediaEntity::class,
        YouTubeCacheEntity::class,
        YouTubeSearchHistoryEntity::class,
        DiscoveredRadioEntity::class,
        VehicleCommandLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class CockpitDatabase : RoomDatabase() {
    abstract fun dao(): CockpitDao

    companion object {
        @Volatile
        private var INSTANCE: CockpitDatabase? = null

        fun getInstance(context: Context): CockpitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CockpitDatabase::class.java,
                    "byd_smart_cockpit.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}
