package com.eya.smartshop.product

data class Review(
    val id: String = java.util.UUID.randomUUID().toString(),
    val productId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Float = 0f,
    val comment: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
