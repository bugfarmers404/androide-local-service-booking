package com.bugfarmers.localservice

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "cached_payloads")
data class CachedPayload(
    @PrimaryKey val cacheKey: String,
    val payload: String,
    val savedAtMillis: Long
)

@Dao
interface CacheDao {
    @Query("SELECT * FROM cached_payloads WHERE cacheKey = :key")
    suspend fun get(key: String): CachedPayload?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(payload: CachedPayload): Long

    @Query("DELETE FROM cached_payloads")
    suspend fun clear(): Int
}

@Database(entities = [CachedPayload::class], version = 1, exportSchema = false)
abstract class CacheDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao

    companion object {
        @Volatile private var instance: CacheDatabase? = null
        fun get(context: Context): CacheDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, CacheDatabase::class.java, "service_booking_cache.db").build().also { instance = it }
        }
    }
}
