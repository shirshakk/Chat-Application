package com.example.chatapplication.features.group

data class Group(
    val groupId: String = "",
    val groupName: String = "",
    val groupImageUrl: String = "",
    val adminId: String = "",
    val members: List<String> = emptyList(),
    val createdAt: Long = 0,
    val lastMessage: String = "",
    val lastMessageTime: Long = 0
) {
    constructor() : this("", "", "", "", emptyList(), 0, "", 0)
}
