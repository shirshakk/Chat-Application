package com.example.chatapplication.features.chat

data class Message(
    val messageId: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val message: String = "",
    val timestamp: Long = 0,
    val imageUrl: String = "",
    val isRead: Boolean = false
) {
    constructor() : this("", "", "", "", 0, "", false)
}
