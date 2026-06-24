package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // e.g., "Matkap/Aletler", "Kamp/Outdoor", "Bahçe/Ev", "Elektronik"
    val description: String,
    val ownerId: String,
    val ownerName: String,
    val status: String, // "AVAILABLE", "REQUESTED", "BORROWED"
    val depositType: String, // "Ücretsiz", "Güvenli Paylaşım", "Sembolik Takas"
    val depositDetail: String,
    val geofenceRadius: Int, // meters (e.g. 300, 500, 1000)
    val latitudeOffset: Float, // coordinates for map offset
    val longitudeOffset: Float,
    val imageIndex: Int, // icon style index
    val createdAt: Long = System.currentTimeMillis()
)
