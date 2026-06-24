package com.example.data.repository

import com.example.data.local.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CircularShareRepository(private val dao: CircularShareDao) {

    val allItems: Flow<List<ItemEntity>> = dao.getAllItems()
    val allRequests: Flow<List<RequestEntity>> = dao.getAllRequests()
    val allUsers: Flow<List<UserEntity>> = dao.getAllUsers()

    fun getItemsByCategory(category: String): Flow<List<ItemEntity>> {
        return dao.getItemsByCategory(category)
    }

    fun getItemsByOwner(ownerId: String): Flow<List<ItemEntity>> {
        return dao.getItemsByOwner(ownerId)
    }

    fun getRequestsForUser(userId: String): Flow<List<RequestEntity>> {
        return dao.getRequestsForUser(userId)
    }

    suspend fun getRequestById(requestId: Long): RequestEntity? = withContext(Dispatchers.IO) {
        dao.getRequestById(requestId)
    }

    suspend fun getItemById(id: Long): ItemEntity? = withContext(Dispatchers.IO) {
        dao.getItemById(id)
    }

    suspend fun getUserById(id: String): UserEntity? = withContext(Dispatchers.IO) {
        dao.getUserById(id)
    }

    fun getMessagesForItem(itemId: Long): Flow<List<MessageEntity>> {
        return dao.getMessagesForItem(itemId)
    }

    suspend fun insertItem(item: ItemEntity): Long = withContext(Dispatchers.IO) {
        dao.insertItem(item)
    }

    suspend fun updateItem(item: ItemEntity) = withContext(Dispatchers.IO) {
        dao.updateItem(item)
    }

    suspend fun deleteItem(item: ItemEntity) = withContext(Dispatchers.IO) {
        dao.deleteItem(item)
    }

    suspend fun insertRequest(request: RequestEntity): Long = withContext(Dispatchers.IO) {
        dao.insertRequest(request)
    }

    suspend fun updateRequest(request: RequestEntity) = withContext(Dispatchers.IO) {
        dao.updateRequest(request)
    }

    suspend fun insertMessage(message: MessageEntity): Long = withContext(Dispatchers.IO) {
        dao.insertMessage(message)
    }

    suspend fun insertUser(user: UserEntity) = withContext(Dispatchers.IO) {
        dao.insertUser(user)
    }

    suspend fun updateUser(user: UserEntity) = withContext(Dispatchers.IO) {
        dao.updateUser(user)
    }

    suspend fun checkAndPrepopulate() = withContext(Dispatchers.IO) {
        val users = dao.getAllUsers().first()
        if (users.isEmpty()) {
            // Populate Users
            val currentUser = UserEntity(
                id = "user_yusuf",
                name = "Yusuf Osman Güzeler",
                avatarUrl = "Yusuf",
                address = "Yıldız Mahallesi No:57",
                rating = 5.0f,
                distanceMeters = 0,
                sustainabilityScore = 180,
                co2SavedKg = 42.5f,
                itemsSharedCount = 3,
                email = "yusuf@mail.com",
                password = "123"
            )
            val ahmet = UserEntity(
                id = "user_ahmet",
                name = "Ahmet Yılmaz (Komşu)",
                avatarUrl = "Ahmet",
                address = "Atatürk Caddesi No:12 (Üst Sokak)",
                rating = 4.9f,
                distanceMeters = 120,
                sustainabilityScore = 240,
                co2SavedKg = 58.0f,
                itemsSharedCount = 5,
                email = "ahmet@mail.com",
                password = "123"
            )
            val ayse = UserEntity(
                id = "user_ayse",
                name = "Ayşe Demir (Komşu)",
                avatarUrl = "Ayşe",
                address = "Papatya Sokak No:4",
                rating = 4.8f,
                distanceMeters = 340,
                sustainabilityScore = 150,
                co2SavedKg = 32.5f,
                itemsSharedCount = 2,
                email = "ayse@mail.com",
                password = "123"
            )
            val mehmet = UserEntity(
                id = "user_mehmet",
                name = "Mehmet Kaya (Komşu)",
                avatarUrl = "Mehmet",
                address = "Karanfil Sokak No:9",
                rating = 4.7f,
                distanceMeters = 450,
                sustainabilityScore = 310,
                co2SavedKg = 82.0f,
                itemsSharedCount = 8,
                email = "mehmet@mail.com",
                password = "123"
            )
            val can = UserEntity(
                id = "user_can",
                name = "Can Yıldız (Komşu)",
                avatarUrl = "Can",
                address = "Gül Sokak No:15",
                rating = 5.0f,
                distanceMeters = 600,
                sustainabilityScore = 90,
                co2SavedKg = 15.0f,
                itemsSharedCount = 1,
                email = "can@mail.com",
                password = "123"
            )

            dao.insertUser(currentUser)
            dao.insertUser(ahmet)
            dao.insertUser(ayse)
            dao.insertUser(mehmet)
            dao.insertUser(can)
        }
    }
}
