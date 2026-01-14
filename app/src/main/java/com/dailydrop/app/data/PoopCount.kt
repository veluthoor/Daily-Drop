package com.dailydrop.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "poop_counts")
data class PoopCount(
    @PrimaryKey
    val userId: String,
    val count: Int,
    val date: String, // ISO format (YYYY-MM-DD)
    val lastUpdated: Long // timestamp
)

data class UserCount(
    val userId: String,
    val displayName: String,
    val count: Int
)
