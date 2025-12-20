package com.eya.smartshop.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eya.smartshop.data.AppDatabase
import com.eya.smartshop.data.ProductRepository
import com.eya.smartshop.product.Product
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for managing Product data.
 * Bridges the UI and the Data Layer (Repository).
 * Handles CRUD operations, Wishlist, and Reviews.
 */
class ProductViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ProductRepository
    
    // StateFlow exposed to UI, collecting from Room's Flow
    val allProducts: StateFlow<List<Product>>

    init {
        val productDao = AppDatabase.getDatabase(application).productDao()
        repository = ProductRepository(productDao)
        allProducts = repository.allProducts.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
    }

    fun addProduct(name: String, quantity: Int, price: Double, category: String, imageUri: String?) {
        val newProduct = Product(
            name = name, 
            quantity = quantity, 
            price = price,
            category = category,
            imageUri = imageUri
        )
        viewModelScope.launch {
            repository.addProduct(newProduct)
        }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            repository.updateProduct(product)
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    // --- Extended Functionality (Wishlist & Reviews) ---

    private val _wishlist = kotlinx.coroutines.flow.MutableStateFlow<List<String>>(emptyList())
    val wishlist: StateFlow<List<String>> = _wishlist

    fun fetchWishlist() {
        viewModelScope.launch {
            _wishlist.value = repository.getWishlist()
        }
    }

    fun toggleWishlist(product: Product) {
        val currentList = _wishlist.value.toMutableList()
        if (currentList.contains(product.id)) {
            currentList.remove(product.id)
            viewModelScope.launch { repository.toggleWishlist(product.id, false) }
        } else {
            currentList.add(product.id)
            viewModelScope.launch { repository.toggleWishlist(product.id, true) }
        }
        _wishlist.value = currentList
    }

    private val _reviews = kotlinx.coroutines.flow.MutableStateFlow<List<com.eya.smartshop.product.Review>>(emptyList())
    val reviews: StateFlow<List<com.eya.smartshop.product.Review>> = _reviews

    fun fetchReviews(productId: String) {
        viewModelScope.launch {
            _reviews.value = repository.getReviews(productId)
        }
    }

    fun addReview(productId: String, rating: Float, comment: String, userId: String, userName: String) {
        val review = com.eya.smartshop.product.Review(
            productId = productId,
            userId = userId,
            userName = userName,
            rating = rating,
            comment = comment
        )
        viewModelScope.launch {
            repository.addReview(productId, review)
            fetchReviews(productId) // Refresh list
        }
    }
}
