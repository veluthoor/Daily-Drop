package com.dailydrop.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PoopCountDao {
    @Query("SELECT * FROM poop_counts WHERE date = :date")
    fun getCountsForDate(date: String): Flow<List<PoopCount>>

    @Query("SELECT * FROM poop_counts WHERE userId = :userId AND date = :date")
    suspend fun getCountForUserAndDate(userId: String, date: String): PoopCount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCount(count: PoopCount)

    @Query("DELETE FROM poop_counts WHERE date < :date")
    suspend fun deleteOldCounts(date: String)

    @Query("UPDATE poop_counts SET count = count + 1, lastUpdated = :timestamp WHERE userId = :userId AND date = :date")
    suspend fun incrementCount(userId: String, date: String, timestamp: Long): Int

    @Transaction
    suspend fun incrementOrCreate(userId: String, date: String, timestamp: Long) {
        val updated = incrementCount(userId, date, timestamp)
        if (updated == 0) {
            insertCount(PoopCount(userId, 1, date, timestamp))
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(count: PoopCount)
}
