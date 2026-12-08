package com.fooddelivery.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ─── Entity ─────────────────────────────────────────────────────────────

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestamp: Long = System.currentTimeMillis()
)

// ─── DAO ─────────────────────────────────────────────────────────────────

@Dao
interface SearchHistoryDao {

    @Query("SELECT query FROM search_history ORDER BY timestamp DESC LIMIT 10")
    fun getHistory(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM search_history")
    suspend fun count(): Int
}

// ─── Database ────────────────────────────────────────────────────────────

@Database(entities = [SearchHistoryEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun searchHistoryDao(): SearchHistoryDao
}
