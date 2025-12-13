package com.eya.smartshop.product

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "",
    val quantity: Int = 0,
    val price: Double = 0.0
) {
    // No-argument constructor required by Firestore
    constructor() : this(java.util.UUID.randomUUID().toString(), "", 0, 0.0)
}
