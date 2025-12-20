package com.eya.smartshop.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eya.smartshop.cart.CartItem
import com.eya.smartshop.cart.Order
import com.eya.smartshop.product.Product
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * ViewModel for managing the shopping cart.
 * Handles adding/removing items, quantity updates, and the checkout process.
 */
class CartViewModel(application: Application) : AndroidViewModel(application) {

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    /**
     * Adds a product to the cart. If it already exists, increments the quantity.
     */
    fun addToCart(product: Product) {
        val currentItems = _cartItems.value.toMutableList()
        val existingItem = currentItems.find { it.product.id == product.id }

        if (existingItem != null) {
            val updatedItem = existingItem.copy(quantity = existingItem.quantity + 1)
            currentItems[currentItems.indexOf(existingItem)] = updatedItem
        } else {
            currentItems.add(CartItem(product, 1))
        }
        _cartItems.value = currentItems
    }

    fun removeFromCart(product: Product) {
        val currentItems = _cartItems.value.toMutableList()
        currentItems.removeAll { it.product.id == product.id }
        _cartItems.value = currentItems
    }
    
    fun updateQuantity(product: Product, quantity: Int) {
        if (quantity <= 0) {
            removeFromCart(product)
            return
        }
        val currentItems = _cartItems.value.toMutableList()
        val existingItem = currentItems.find { it.product.id == product.id }
        if (existingItem != null) {
            val updatedItem = existingItem.copy(quantity = quantity)
            currentItems[currentItems.indexOf(existingItem)] = updatedItem
            _cartItems.value = currentItems 
        }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    /**
     * Processing Checkout:
     * 1. Validates user login and cart content.
     * 2. Calculates total.
     * 3. Runs a Firestore Transaction to:
     *    - Verify stock availability (READ).
     *    - Deduct stock (WRITE).
     *    - Create the Order record (WRITE).
     */
    fun checkout(shippingAddress: String, paymentMethod: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val user = auth.currentUser
            if (user == null) {
                onError("User not logged in")
                return@launch
            }

            val itemsToPurchase = _cartItems.value
            if (itemsToPurchase.isEmpty()) {
                onError("Cart is empty")
                return@launch
            }

            val total = itemsToPurchase.sumOf { it.product.price * it.quantity }
            
            // Map items for simpler Firestore storage (avoids complex object mapping issues)
            val itemsMap = itemsToPurchase.map { 
                mapOf(
                    "productId" to it.product.id,
                    "productName" to it.product.name,
                    "quantity" to it.quantity,
                    "price" to it.product.price,
                    "imageUri" to (it.product.imageUri ?: "")
                )
            }

            val order = Order(
                userId = user.uid,
                userEmail = user.email ?: "",
                items = itemsMap,
                totalPrice = total,
                shippingAddress = shippingAddress,
                paymentMethod = paymentMethod
            )

            try {
                firestore.runTransaction { transaction ->
                    // 1. All READS first: Check stock for all items
                    // Firestore requires all reads to happen before any writes in a transaction.
                    val snapshots = itemsToPurchase.map { cartItem ->
                        val productRef = firestore.collection("products").document(cartItem.product.id)
                        productRef to transaction.get(productRef)
                    }

                    // 2. All WRITES second: Deduct stock and Create order
                    snapshots.forEachIndexed { index, pair ->
                        val cartItem = itemsToPurchase[index]
                        val productRef = pair.first
                        val snapshot = pair.second
                        val currentStock = snapshot.getLong("quantity")?.toInt() ?: 0

                        if (currentStock < cartItem.quantity) {
                            throw Exception("Not enough stock for ${cartItem.product.name}")
                        }

                        transaction.update(productRef, "quantity", currentStock - cartItem.quantity)
                    }

                    val orderRef = firestore.collection("orders").document(order.id)
                    transaction.set(orderRef, order)
                }.await()

                clearCart()
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Checkout failed")
            }
        }
    }
}
