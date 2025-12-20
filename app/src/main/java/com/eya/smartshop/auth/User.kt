package com.eya.smartshop.auth

data class User(
    val id: String = "",
    val email: String = "",
    val role: String = "user",
    val address: String = "",
    val phoneNumber: String = ""
)
