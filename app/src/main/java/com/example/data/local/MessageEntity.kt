package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val senderId: String,
    val senderName: String,
    val receiverId: String,
    val messageText: String,
    val timestamp: Long = System.currentTimeMillis()
)
