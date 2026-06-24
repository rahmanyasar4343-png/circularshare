package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.ItemEntity
import com.example.data.local.MessageEntity
import com.example.data.local.RequestEntity
import com.example.data.local.UserEntity
import com.example.data.repository.CircularShareRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

class CircularShareViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CircularShareRepository
    
    // UI State variables
    private val _currentUserIdFlow = MutableStateFlow<String?>(null)
    val currentUserIdFlow: StateFlow<String?> = _currentUserIdFlow.asStateFlow()

    val currentUserId: String
        get() = _currentUserIdFlow.value ?: "user_yusuf"

    // Auth States
    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _registerError = MutableStateFlow<String?>(null)
    val registerError: StateFlow<String?> = _registerError.asStateFlow()
    
    // Bottom Navigation Tab: "EXPLORE", "SHARES", "LEND", "PROFILE"
    private val _currentTab = MutableStateFlow("EXPLORE")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    // Filter categories
    private val _selectedCategory = MutableStateFlow("Tümü")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Selected item for Detail sheet/screen
    private val _selectedItem = MutableStateFlow<ItemEntity?>(null)
    val selectedItem: StateFlow<ItemEntity?> = _selectedItem.asStateFlow()

    // Active request being viewed (for QR or chat)
    private val _activeRequest = MutableStateFlow<RequestEntity?>(null)
    val activeRequest: StateFlow<RequestEntity?> = _activeRequest.asStateFlow()

    // Confetti effect state
    private val _showConfetti = MutableStateFlow(false)
    val showConfetti: StateFlow<Boolean> = _showConfetti.asStateFlow()

    // Selected Pin on Map
    private val _selectedMapItem = MutableStateFlow<ItemEntity?>(null)
    val selectedMapItem: StateFlow<ItemEntity?> = _selectedMapItem.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = CircularShareRepository(database.circularShareDao())
        
        viewModelScope.launch {
            // Pre-populate database with detailed neighbor entries on first launch
            repository.checkAndPrepopulate()
        }
    }

    // Expose filtered items
    val items: StateFlow<List<ItemEntity>> = combine(
        repository.allItems,
        _selectedCategory,
        _searchQuery
    ) { allItems, category, query ->
        allItems.filter { item ->
            val matchesCategory = category == "Tümü" || item.category == category
            val matchesSearch = query.isEmpty() || 
                    item.title.contains(query, ignoreCase = true) || 
                    item.description.contains(query, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Expose current user details
    val currentUser: StateFlow<UserEntity?> = combine(
        repository.allUsers,
        _currentUserIdFlow
    ) { users, userId ->
        users.find { it.id == userId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    // Expose all users
    val allUsers: StateFlow<List<UserEntity>> = repository.allUsers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Expose active user requests
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val myRequests: StateFlow<List<RequestEntity>> = _currentUserIdFlow
        .flatMapLatest { userId ->
            if (userId != null) {
                repository.getRequestsForUser(userId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun login(emailInput: String, passwordInput: String): Boolean {
        _loginError.value = null
        if (emailInput.isBlank() || passwordInput.isBlank()) {
            _loginError.value = "Lütfen tüm alanları doldurun."
            return false
        }
        viewModelScope.launch {
            val users = repository.allUsers.first()
            val user = users.find { it.email.equals(emailInput, ignoreCase = true) && it.password == passwordInput }
            if (user != null) {
                _currentUserIdFlow.value = user.id
                _loginError.value = null
            } else {
                _loginError.value = "E-posta veya şifre hatalı!"
            }
        }
        return true
    }

    fun register(name: String, emailInput: String, passwordInput: String, address: String) {
        _registerError.value = null
        if (name.isBlank() || emailInput.isBlank() || passwordInput.isBlank() || address.isBlank()) {
            _registerError.value = "Lütfen tüm alanları doldurun."
            return
        }
        viewModelScope.launch {
            val users = repository.allUsers.first()
            if (users.any { it.email.equals(emailInput, ignoreCase = true) }) {
                _registerError.value = "Bu e-posta adresi zaten kayıtlı!"
                return@launch
            }

            val newId = "user_${Random.nextInt(10000, 99999)}"
            val newUser = UserEntity(
                id = newId,
                name = name,
                avatarUrl = name.take(2).uppercase(),
                address = address,
                rating = 5.0f,
                distanceMeters = 0,
                sustainabilityScore = 100,
                co2SavedKg = 0.0f,
                itemsSharedCount = 0,
                email = emailInput,
                password = passwordInput
            )
            repository.insertUser(newUser)
            _currentUserIdFlow.value = newId
            _registerError.value = null
        }
    }

    fun logout() {
        _currentUserIdFlow.value = null
        setTab("EXPLORE")
    }

    // Expose messages for selected active transaction/item
    private val _activeChatMessages = MutableStateFlow<List<MessageEntity>>(emptyList())
    val activeChatMessages: StateFlow<List<MessageEntity>> = _activeChatMessages.asStateFlow()

    fun setTab(tab: String) {
        _currentTab.value = tab
        // Clear secondary views
        _selectedItem.value = null
        _activeRequest.value = null
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectItem(item: ItemEntity?) {
        _selectedItem.value = item
    }

    fun selectMapItem(item: ItemEntity?) {
        _selectedMapItem.value = item
    }

    fun selectRequest(request: RequestEntity?) {
        _activeRequest.value = request
        if (request != null) {
            observeChatMessages(request.itemId)
        } else {
            _activeChatMessages.value = emptyList()
        }
    }

    private fun observeChatMessages(itemId: Long) {
        viewModelScope.launch {
            repository.getMessagesForItem(itemId).collect { messages ->
                _activeChatMessages.value = messages
            }
        }
    }

    // Submit a request to borrow an item
    fun submitBorrowRequest(item: ItemEntity) {
        viewModelScope.launch {
            val qrCodeData = "SHARE_QR_${item.id}_${Random.nextInt(100000, 999999)}"
            val newRequest = RequestEntity(
                itemId = item.id,
                itemTitle = item.title,
                borrowerId = currentUserId,
                borrowerName = currentUser.value?.name ?: "Yusuf Osman",
                lenderId = item.ownerId,
                lenderName = item.ownerName,
                status = "PENDING",
                qrCode = qrCodeData
            )
            repository.insertRequest(newRequest)
            
            // Update item status to requested
            repository.updateItem(item.copy(status = "REQUESTED"))
            
            // Auto generate neighbor welcoming chat message
            val welcomeMessage = MessageEntity(
                itemId = item.id,
                senderId = currentUserId,
                senderName = currentUser.value?.name ?: "Yusuf Osman",
                receiverId = item.ownerId,
                messageText = "Merhaba ${item.ownerName}, '${item.title}' eşyasını paylaşım ağından ödünç almak için talep gönderdim. Müsait olduğunda görüşebilir miyiz?"
            )
            repository.insertMessage(welcomeMessage)
        }
    }

    fun approveRequest(request: RequestEntity) {
        viewModelScope.launch {
            val updatedReq = request.copy(status = "APPROVED")
            repository.updateRequest(updatedReq)
            _activeRequest.value = updatedReq

            // Insert system message in chat
            repository.insertMessage(
                MessageEntity(
                    itemId = request.itemId,
                    senderId = "system",
                    senderName = "Sistem",
                    receiverId = "all",
                    messageText = "Talebiniz komşunuz tarafından onaylandı! Teslimat için QR kodunu gösterebilirsiniz."
                )
            )
        }
    }

    fun rejectRequest(request: RequestEntity) {
        viewModelScope.launch {
            val updatedReq = request.copy(status = "REJECTED")
            repository.updateRequest(updatedReq)
            _activeRequest.value = updatedReq

            // Update item back to available
            val item = repository.getItemById(request.itemId)
            if (item != null) {
                repository.updateItem(item.copy(status = "AVAILABLE"))
            }

            // Insert system message in chat
            repository.insertMessage(
                MessageEntity(
                    itemId = request.itemId,
                    senderId = "system",
                    senderName = "Sistem",
                    receiverId = "all",
                    messageText = "Ödünç alma talebi komşunuz tarafından reddedildi."
                )
            )
        }
    }

    // Handover Item (Confirm borrow completed)
    fun confirmHandover(request: RequestEntity) {
        viewModelScope.launch {
            val updatedReq = request.copy(
                status = "ACTIVE",
                pickupDate = System.currentTimeMillis()
            )
            repository.updateRequest(updatedReq)
            _activeRequest.value = updatedReq

            // Update item to borrowed
            val item = repository.getItemById(request.itemId)
            if (item != null) {
                repository.updateItem(item.copy(status = "BORROWED"))
            }

            // Insert system message in chat
            repository.insertMessage(
                MessageEntity(
                    itemId = request.itemId,
                    senderId = "system",
                    senderName = "Sistem",
                    receiverId = "all",
                    messageText = "Eşya başarıyla teslim alındı! Paylaşım dönemi aktif."
                )
            )
        }
    }

    // Return Item (Confirm sharing period finished)
    fun confirmReturn(request: RequestEntity) {
        viewModelScope.launch {
            val updatedReq = request.copy(
                status = "COMPLETED",
                returnDate = System.currentTimeMillis()
            )
            repository.updateRequest(updatedReq)
            _activeRequest.value = updatedReq

            // Update item back to available
            val item = repository.getItemById(request.itemId)
            if (item != null) {
                repository.updateItem(item.copy(status = "AVAILABLE"))
            }

            // Update user stats (Sustainability score, saved CO2, items lent count)
            val user = currentUser.value
            if (user != null) {
                val newScore = user.sustainabilityScore + 50 // +50 bonus points
                val newCo2 = user.co2SavedKg + 12.4f // Save 12.4kg CO2 on average per share
                repository.updateUser(
                    user.copy(
                        sustainabilityScore = newScore,
                        co2SavedKg = newCo2,
                        itemsSharedCount = user.itemsSharedCount + 1
                    )
                )
            }

            // Insert system message
            repository.insertMessage(
                MessageEntity(
                    itemId = request.itemId,
                    senderId = "system",
                    senderName = "Sistem",
                    receiverId = "all",
                    messageText = "Eşya güvenle iade edildi! Sürdürülebilirlik Kahramanı rozeti kazandınız. 🌳"
                )
            )

            // Trigger "Sürdürülebilirlik Kahramanı" confetti explosion!
            _showConfetti.value = true
        }
    }

    fun dismissConfetti() {
        _showConfetti.value = false
    }

    // Send chat message
    fun sendChatMessage(itemId: Long, text: String, receiverId: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val newMessage = MessageEntity(
                itemId = itemId,
                senderId = currentUserId,
                senderName = currentUser.value?.name ?: "Yusuf Osman",
                receiverId = receiverId,
                messageText = text
            )
            repository.insertMessage(newMessage)
        }
    }

    // Add a brand new item from Lend form
    fun publishNewItem(
        title: String,
        category: String,
        description: String,
        depositType: String,
        depositDetail: String,
        geofenceRadius: Int
    ) {
        viewModelScope.launch {
            // Generate random lat/long offset around the current user's location
            val latOffset = (Random.nextFloat() - 0.5f) * 0.006f
            val lonOffset = (Random.nextFloat() - 0.5f) * 0.006f
            val newIndex = Random.nextInt(1, 6)

            val newItem = ItemEntity(
                title = title,
                category = category,
                description = description,
                ownerId = currentUserId,
                ownerName = currentUser.value?.name ?: "Yusuf Osman",
                status = "AVAILABLE",
                depositType = depositType,
                depositDetail = depositDetail,
                geofenceRadius = geofenceRadius,
                latitudeOffset = latOffset,
                longitudeOffset = lonOffset,
                imageIndex = newIndex
            )
            repository.insertItem(newItem)
            
            // Award points for listing an item (+20 points!)
            val user = currentUser.value
            if (user != null) {
                repository.updateUser(
                    user.copy(
                        sustainabilityScore = user.sustainabilityScore + 20,
                        itemsSharedCount = user.itemsSharedCount + 1
                    )
                )
            }
        }
    }
}
