package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "requests")
data class RequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val itemTitle: String,
    val borrowerId: String,
    val borrowerName: String,
    val lenderId: String,
    val lenderName: String,
    val status: String, // "PENDING", "APPROVED", "ACTIVE" (borrowed/handed over), "COMPLETED" (returned), "REJECTED"
    val qrCode: String,
    val requestDate: Long = System.currentTimeMillis(),
    val pickupDate: Long? = null,
    val returnDate: Long? = null
)
