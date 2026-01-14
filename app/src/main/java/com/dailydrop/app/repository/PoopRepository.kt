package com.dailydrop.app.repository

import com.dailydrop.app.data.*
import com.dailydrop.app.network.SupabaseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.Instant
import java.util.UUID

class PoopRepository(
    private val database: AppDatabase,
    private val preferences: UserPreferences,
    private val supabaseRepository: SupabaseRepository = SupabaseRepository()
) {
    private val poopCountDao = database.poopCountDao()
    private val userDao = database.userDao()
    private val groupDao = database.groupDao()

    suspend fun incrementCount() {
        val userId = getCurrentUserId() ?: return
        val today = getCurrentDate()
        val timestamp = System.currentTimeMillis()

        // Update local database
        poopCountDao.incrementOrCreate(userId, today, timestamp)

        // Sync to Supabase
        syncCountToSupabase(userId, today)
    }

    private suspend fun syncCountToSupabase(userId: String, date: String) {
        try {
            val count = poopCountDao.getCountForUserAndDate(userId, date)
            count?.let {
                supabaseRepository.upsertCount(userId, it.count, date)
            }
        } catch (e: Exception) {
            // Log but don't fail - app works offline
            android.util.Log.e("PoopRepository", "Failed to sync count to Supabase", e)
        }
    }

    suspend fun getTodaysCounts(): Flow<List<UserCount>> {
        val groupId = getCurrentGroupId() ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        val today = getCurrentDate()

        return combine(
            userDao.getUsersInGroup(groupId),
            poopCountDao.getCountsForDate(today)
        ) { users, counts ->
            users.map { user ->
                val count = counts.find { it.userId == user.id }?.count ?: 0
                UserCount(user.id, user.displayName, count)
            }
        }
    }

    suspend fun createGroup(): String {
        val userId = getCurrentUserId() ?: throw IllegalStateException("No user ID")
        val groupId = UUID.randomUUID().toString()
        val inviteCode = generateInviteCode()

        // Create group locally
        val group = Group(groupId, inviteCode, System.currentTimeMillis())
        groupDao.insertGroup(group)

        // Update user's group locally
        userDao.updateUserGroup(userId, groupId)
        preferences.setGroupId(groupId)

        // Sync to Supabase
        try {
            supabaseRepository.createGroup(groupId, inviteCode)
            supabaseRepository.updateUserGroup(userId, groupId)
        } catch (e: Exception) {
            android.util.Log.e("PoopRepository", "Failed to sync group to Supabase", e)
        }

        return inviteCode
    }

    suspend fun joinGroup(inviteCode: String): Boolean {
        val userId = getCurrentUserId() ?: return false

        // Try to get group from Supabase first
        try {
            val supabaseGroupResult = supabaseRepository.getGroupByInviteCode(inviteCode)
            if (supabaseGroupResult.isSuccess) {
                val supabaseGroup = supabaseGroupResult.getOrNull()
                if (supabaseGroup != null) {
                    // Save group locally
                    val group = Group(
                        id = supabaseGroup.id,
                        inviteCode = supabaseGroup.inviteCode,
                        createdAt = System.currentTimeMillis()
                    )
                    groupDao.insertGroup(group)

                    // Update user's group
                    userDao.updateUserGroup(userId, group.id)
                    preferences.setGroupId(group.id)

                    // Sync to Supabase
                    supabaseRepository.updateUserGroup(userId, group.id)

                    return true
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("PoopRepository", "Failed to get group from Supabase", e)
        }

        // Fallback to local database
        val group = groupDao.getGroupByInviteCode(inviteCode) ?: return false

        userDao.updateUserGroup(userId, group.id)
        preferences.setGroupId(group.id)

        return true
    }

    suspend fun saveUser(displayName: String) {
        // First save to preferences to generate/get userId
        preferences.saveUser(displayName)
        val userId = getCurrentUserId() ?: UUID.randomUUID().toString()

        val user = User(userId, displayName, null, System.currentTimeMillis())

        // Save user locally
        userDao.insertUser(user)

        // Sync to Supabase
        try {
            supabaseRepository.createUser(userId, displayName)
        } catch (e: Exception) {
            android.util.Log.e("PoopRepository", "Failed to sync user to Supabase", e)
        }
    }

    suspend fun syncFromSupabase() {
        try {
            val groupId = getCurrentGroupId() ?: return
            val today = getCurrentDate()

            // Sync users in group
            val usersResult = supabaseRepository.getUsersInGroup(groupId)
            if (usersResult.isSuccess) {
                usersResult.getOrNull()?.forEach { supabaseUser ->
                    val user = User(
                        id = supabaseUser.id,
                        displayName = supabaseUser.displayName,
                        groupId = supabaseUser.groupId,
                        createdAt = System.currentTimeMillis()
                    )
                    userDao.insertUser(user)
                }
            }

            // Sync today's counts
            val countsResult = supabaseRepository.getCountsForDate(today, groupId)
            if (countsResult.isSuccess) {
                countsResult.getOrNull()?.forEach { supabaseCount ->
                    val count = PoopCount(
                        userId = supabaseCount.userId,
                        count = supabaseCount.count,
                        date = supabaseCount.date,
                        lastUpdated = System.currentTimeMillis()
                    )
                    poopCountDao.insertOrUpdate(count)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("PoopRepository", "Failed to sync from Supabase", e)
        }
    }

    suspend fun cleanupOldData() {
        val yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        poopCountDao.deleteOldCounts(yesterday)
    }

    private suspend fun getCurrentUserId(): String? {
        return preferences.userId.firstOrNull()
    }

    private suspend fun getCurrentGroupId(): String? {
        return preferences.groupId.firstOrNull()
    }

    private fun getCurrentDate(): String {
        return LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    private fun generateInviteCode(): String {
        return UUID.randomUUID().toString().take(8).uppercase()
    }
}

// Emoji mood helper function
fun getEmojiForCount(count: Int): String {
    return when (count) {
        0 -> "😠"        // Grumpy - no poops yet!
        1, 2 -> "😊"     // Happy - healthy amount
        3, 4 -> "😅"     // Nervous happy - getting frequent
        else -> "😭"     // Crying - 5+ is too much!
    }
}
