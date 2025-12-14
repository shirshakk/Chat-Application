package com.example.chatapplication.features.common.models

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val profileImageUrl: String = "",
    val status: String = "offline",
    val lastSeen: Long = 0
) {
    constructor() : this("", "", "", "", "", "offline", 0)
}
