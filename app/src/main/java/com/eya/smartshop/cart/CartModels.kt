package com.eya.smartshop.cart

import com.eya.smartshop.product.Product

data class CartItem(
    val product: Product,
    val quantity: Int
)

data class Order(
    val id: String = java.util.UUID.randomUUID().toString(),
    val userId: String = "",
    val userEmail: String = "",
    val items: List<Map<String, Any>> = emptyList(), // Store as map for Firestore simplicity
    val totalPrice: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val shippingAddress: String = "",
    val paymentMethod: String = "",
    val status: String = "Pending"
)
