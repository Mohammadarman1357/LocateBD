package com.example.data.local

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_lookups")
data class CachedLookupEntity(
    @PrimaryKey val normalizedNumber: String,
    val originalOperator: String,
    val riskLevel: String,
    val callerLabel: String,
    val favorite: Boolean,
    val updatedAtMillis: Long,
    val expiresAtMillis: Long
)

@Entity(tableName = "cached_callers")
data class CachedCallerEntity(
    @PrimaryKey val normalizedNumber: String,
    val callerLabel: String,
    val category: String,
    val reportCount: Int,
    val spamCount: Int,
    val riskLevel: String,
    val isVerifiedBusiness: Boolean,
    val cachedAtMillis: Long
)

@Dao
interface CachedLookupDao {
    @Query("SELECT * FROM cached_lookups WHERE expiresAtMillis > :nowMillis ORDER BY updatedAtMillis DESC LIMIT 50")
    fun observeRecentLookups(nowMillis: Long = System.currentTimeMillis()): Flow<List<CachedLookupEntity>>

    @Query("SELECT * FROM cached_lookups WHERE favorite = 1 ORDER BY updatedAtMillis DESC")
    fun observeFavoriteLookups(): Flow<List<CachedLookupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLookup(entry: CachedLookupEntity)

    @Query("DELETE FROM cached_lookups WHERE normalizedNumber = :normalizedNumber")
    suspend fun deleteLookup(normalizedNumber: String)

    @Query("DELETE FROM cached_lookups")
    suspend fun clearAll()
}

@Dao
interface CachedCallerDao {
    @Query("SELECT * FROM cached_callers WHERE normalizedNumber = :normalizedNumber LIMIT 1")
    suspend fun getCaller(normalizedNumber: String): CachedCallerEntity?

    @Query("SELECT * FROM cached_callers ORDER BY cachedAtMillis DESC LIMIT 100")
    fun observeCachedCallers(): Flow<List<CachedCallerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCaller(caller: CachedCallerEntity)

    @Query("DELETE FROM cached_callers")
    suspend fun clearAll()
}

@Database(
    entities = [CachedLookupEntity::class, CachedCallerEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LocateBdDatabase : RoomDatabase() {
    abstract fun cachedLookupDao(): CachedLookupDao
    abstract fun cachedCallerDao(): CachedCallerDao

    companion object {
        @Volatile
        private var INSTANCE: LocateBdDatabase? = null

        fun getInstance(context: Context): LocateBdDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocateBdDatabase::class.java,
                    "locatebd_local_cache.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
