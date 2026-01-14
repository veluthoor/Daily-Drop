package com.dailydrop.app.data

import androidx.room.*

@Dao
interface GroupDao {
    @Query("SELECT * FROM groups WHERE id = :groupId")
    suspend fun getGroup(groupId: String): Group?

    @Query("SELECT * FROM groups WHERE inviteCode = :inviteCode")
    suspend fun getGroupByInviteCode(inviteCode: String): Group?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: Group)
}
