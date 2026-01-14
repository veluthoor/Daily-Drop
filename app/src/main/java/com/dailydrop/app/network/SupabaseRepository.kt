package com.dailydrop.app.network

import android.util.Log
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SupabaseRepository {
    private val client = SupabaseClient.httpClient
    private val TAG = "SupabaseRepository"

    // Users API
    suspend fun createUser(userId: String, displayName: String, groupId: String? = null): Result<SupabaseUser> {
        return withContext(Dispatchers.IO) {
            try {
                if (!SupabaseClient.isConfigured()) {
                    return@withContext Result.failure(Exception("Supabase not configured"))
                }

                val request = CreateUserRequest(userId, displayName, groupId)
                val response = client.post("/rest/v1/users") {
                    setBody(request)
                    header("Prefer", "return=representation")
                }

                if (response.status.isSuccess()) {
                    val users = response.body<List<SupabaseUser>>()
                    Result.success(users.first())
                } else {
                    Result.failure(Exception("Failed to create user: ${response.status}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error creating user", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getUserById(userId: String): Result<SupabaseUser?> {
        return withContext(Dispatchers.IO) {
            try {
                if (!SupabaseClient.isConfigured()) {
                    return@withContext Result.failure(Exception("Supabase not configured"))
                }

                val response = client.get("/rest/v1/users") {
                    parameter("id", "eq.$userId")
                }

                if (response.status.isSuccess()) {
                    val users = response.body<List<SupabaseUser>>()
                    Result.success(users.firstOrNull())
                } else {
                    Result.failure(Exception("Failed to get user: ${response.status}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error getting user", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getUsersInGroup(groupId: String): Result<List<SupabaseUser>> {
        return withContext(Dispatchers.IO) {
            try {
                if (!SupabaseClient.isConfigured()) {
                    return@withContext Result.failure(Exception("Supabase not configured"))
                }

                val response = client.get("/rest/v1/users") {
                    parameter("group_id", "eq.$groupId")
                }

                if (response.status.isSuccess()) {
                    val users = response.body<List<SupabaseUser>>()
                    Result.success(users)
                } else {
                    Result.failure(Exception("Failed to get users: ${response.status}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error getting users in group", e)
                Result.failure(e)
            }
        }
    }

    suspend fun updateUserGroup(userId: String, groupId: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                if (!SupabaseClient.isConfigured()) {
                    return@withContext Result.failure(Exception("Supabase not configured"))
                }

                val request = UpdateUserGroupRequest(groupId)
                val response = client.patch("/rest/v1/users") {
                    parameter("id", "eq.$userId")
                    setBody(request)
                }

                if (response.status.isSuccess()) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Failed to update user group: ${response.status}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error updating user group", e)
                Result.failure(e)
            }
        }
    }

    // Groups API
    suspend fun createGroup(groupId: String, inviteCode: String): Result<SupabaseGroup> {
        return withContext(Dispatchers.IO) {
            try {
                if (!SupabaseClient.isConfigured()) {
                    return@withContext Result.failure(Exception("Supabase not configured"))
                }

                val request = CreateGroupRequest(groupId, inviteCode)
                val response = client.post("/rest/v1/groups") {
                    setBody(request)
                    header("Prefer", "return=representation")
                }

                if (response.status.isSuccess()) {
                    val groups = response.body<List<SupabaseGroup>>()
                    Result.success(groups.first())
                } else {
                    Result.failure(Exception("Failed to create group: ${response.status}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error creating group", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getGroupByInviteCode(inviteCode: String): Result<SupabaseGroup?> {
        return withContext(Dispatchers.IO) {
            try {
                if (!SupabaseClient.isConfigured()) {
                    return@withContext Result.failure(Exception("Supabase not configured"))
                }

                val response = client.get("/rest/v1/groups") {
                    parameter("invite_code", "eq.$inviteCode")
                }

                if (response.status.isSuccess()) {
                    val groups = response.body<List<SupabaseGroup>>()
                    Result.success(groups.firstOrNull())
                } else {
                    Result.failure(Exception("Failed to get group: ${response.status}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error getting group by invite code", e)
                Result.failure(e)
            }
        }
    }

    // Poop Counts API
    suspend fun upsertCount(userId: String, count: Int, date: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                if (!SupabaseClient.isConfigured()) {
                    return@withContext Result.failure(Exception("Supabase not configured"))
                }

                val request = UpdateCountRequest(userId, count, date)
                val response = client.post("/rest/v1/poop_counts") {
                    setBody(request)
                    header("Prefer", "resolution=merge-duplicates")
                }

                if (response.status.isSuccess()) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Failed to upsert count: ${response.status}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error upserting count", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getCountsForDate(date: String, groupId: String): Result<List<SupabasePoopCount>> {
        return withContext(Dispatchers.IO) {
            try {
                if (!SupabaseClient.isConfigured()) {
                    return@withContext Result.failure(Exception("Supabase not configured"))
                }

                // First get users in group
                val usersResult = getUsersInGroup(groupId)
                if (usersResult.isFailure) {
                    return@withContext Result.failure(usersResult.exceptionOrNull()!!)
                }

                val userIds = usersResult.getOrNull()?.map { it.id } ?: emptyList()
                if (userIds.isEmpty()) {
                    return@withContext Result.success(emptyList())
                }

                // Then get counts for those users on the date
                val response = client.get("/rest/v1/poop_counts") {
                    parameter("date", "eq.$date")
                    parameter("user_id", "in.(${userIds.joinToString(",")})")
                }

                if (response.status.isSuccess()) {
                    val counts = response.body<List<SupabasePoopCount>>()
                    Result.success(counts)
                } else {
                    Result.failure(Exception("Failed to get counts: ${response.status}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error getting counts for date", e)
                Result.failure(e)
            }
        }
    }

    suspend fun deleteOldCounts(beforeDate: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                if (!SupabaseClient.isConfigured()) {
                    return@withContext Result.failure(Exception("Supabase not configured"))
                }

                val response = client.delete("/rest/v1/poop_counts") {
                    parameter("date", "lt.$beforeDate")
                }

                if (response.status.isSuccess()) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Failed to delete old counts: ${response.status}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error deleting old counts", e)
                Result.failure(e)
            }
        }
    }
}
