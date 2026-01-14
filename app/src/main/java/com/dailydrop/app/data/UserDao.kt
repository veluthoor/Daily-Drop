package com.dailydrop.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun getUser(userId: String): User?

    @Query("SELECT * FROM users WHERE groupId = :groupId")
    fun getUsersInGroup(groupId: String): Flow<List<User>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Query("UPDATE users SET groupId = :groupId WHERE id = :userId")
    suspend fun updateUserGroup(userId: String, groupId: String)
}
