package com.eya.smartshop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eya.smartshop.cart.Order
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class OrderViewModel : ViewModel() {
    private val firestore = FirebaseFirestore.getInstance()
    
    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders

    init {
        fetchOrders()
    }

    /**
     * Start a real-time listener for the orders collection.
     * Orders are sorted by timestamp descending (newest first).
     */
    fun fetchOrders() {
        viewModelScope.launch {
            try {
                firestore.collection("orders")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .addSnapshotListener { snapshot, e ->
                        if (e != null) return@addSnapshotListener
                        if (snapshot != null) {
                            val orderList = snapshot.documents.mapNotNull { doc ->
                                try {
                                    val data = doc.data ?: return@mapNotNull null
                                    Order(
                                        id = doc.id,
                                        userId = data["userId"] as? String ?: "",
                                        userEmail = data["userEmail"] as? String ?: "",
                                        items = (data["items"] as? List<Map<String, Any>>) ?: emptyList(),
                                        totalPrice = (data["totalPrice"] as? Number)?.toDouble() ?: 0.0,
                                        timestamp = (data["timestamp"] as? Number)?.toLong() ?: 0L,
                                        shippingAddress = data["shippingAddress"] as? String ?: "",
                                        paymentMethod = data["paymentMethod"] as? String ?: "",
                                        status = data["status"] as? String ?: "Pending"
                                    )
                                } catch (e: Exception) {
                                    null
                                }
                            }
                            _orders.value = orderList
                        }
                    }
            } catch (e: Exception) {
               // In a production app, we would handle this error (e.g., show a Snackbar)
            }
        }
    }

    /**
     * Updates the status of an order (e.g., "Shipped", "Delivered").
     * This action is typically performed by an admin.
     */
    fun updateOrderStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            try {
                firestore.collection("orders").document(orderId)
                    .update("status", newStatus).await()
            } catch (e: Exception) {
                // Ignore error for now
            }
        }
    }
}
