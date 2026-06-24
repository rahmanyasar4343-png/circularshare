package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val avatarUrl: String,
    val address: String,
    val rating: Float,
    val distanceMeters: Int,
    val sustainabilityScore: Int = 100,
    val co2SavedKg: Float = 0.0f,
    val itemsSharedCount: Int = 0,
    val email: String = "",
    val password: String = ""
)
