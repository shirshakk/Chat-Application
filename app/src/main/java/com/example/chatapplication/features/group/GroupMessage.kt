package com.example.chatapplication.features.group

data class GroupMessage(
    val messageId: String = "",
    val groupId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val message: String = "",
    val timestamp: Long = 0,
    val imageUrl: String = ""
) {
    constructor() : this("", "", "", "", "", 0, "")
}
