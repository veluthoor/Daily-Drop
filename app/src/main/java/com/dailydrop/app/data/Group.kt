package com.dailydrop.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "groups")
data class Group(
    @PrimaryKey
    val id: String,
    val inviteCode: String,
    val createdAt: Long
)
