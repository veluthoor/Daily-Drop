package com.dailydrop.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey
    val id: String,
    val displayName: String,
    val groupId: String?,
    val createdAt: Long
)
