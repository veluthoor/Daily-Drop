package com.dailydrop.app.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupabaseUser(
    @SerialName("id") val id: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("group_id") val groupId: String?,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class SupabaseGroup(
    @SerialName("id") val id: String,
    @SerialName("invite_code") val inviteCode: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class SupabasePoopCount(
    @SerialName("user_id") val userId: String,
    @SerialName("count") val count: Int,
    @SerialName("date") val date: String,
    @SerialName("last_updated") val lastUpdated: String
)

@Serializable
data class CreateUserRequest(
    @SerialName("id") val id: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("group_id") val groupId: String? = null
)

@Serializable
data class CreateGroupRequest(
    @SerialName("id") val id: String,
    @SerialName("invite_code") val inviteCode: String
)

@Serializable
data class UpdateCountRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("count") val count: Int,
    @SerialName("date") val date: String
)

@Serializable
data class UpdateUserGroupRequest(
    @SerialName("group_id") val groupId: String
)
