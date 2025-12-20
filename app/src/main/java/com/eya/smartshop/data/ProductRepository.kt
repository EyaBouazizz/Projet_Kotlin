package com.eya.smartshop.data

import android.util.Log
import com.eya.smartshop.product.Product
import com.eya.smartshop.product.ProductDao
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ProductRepository(private val productDao: ProductDao) {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private var snapshotListener: ListenerRegistration? = null
    
    // The UI observes this Flow from Room (Single Source of Truth)
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()

    init {
        // Start listening to Firestore changes when repository is created
        startSync()
    }

    /**
     * Starts listening to real-time updates from Firestore.
     * Synchronizes the local Room database with the Cloud data.
     */
    fun startSync() {
        val collectionRef = firestore.collection("products")

        snapshotListener = collectionRef.addSnapshotListener { snapshot, e ->
            if (e != null) {
                Log.e("ProductRepository", "Listen failed.", e)
                return@addSnapshotListener
            }

            if (snapshot != null) {
                CoroutineScope(Dispatchers.IO).launch {
                    val products = snapshot.toObjects(Product::class.java)
                    // Sync strategy: Overwrite local data with fresh cloud data
                    // This ensures the custom 'User' always sees the latest inventory
                    productDao.insertProducts(products)
                }
            }
        }
    }

    fun stopSync() {
        snapshotListener?.remove()
    }

    suspend fun addProduct(product: Product) {
        // Save to Firestore (Room will update via listener)
        // Optimistic update: Save to Room immediately? 
        // Yes, for responsiveness.
        productDao.insertProduct(product)
        
        try {
            firestore.collection("products")
                .document(product.id)
                .set(product)
                .await()
        } catch (e: Exception) {
            Log.e("ProductRepository", "Error adding product", e)
            // If failed, maybe mark as "unsynced" in Room (advanced)
        }
    }

    suspend fun updateProduct(product: Product) {
        productDao.insertProduct(product) // Optimistic update
        
        try {
            firestore.collection("products")
                .document(product.id)
                .set(product)
                .await()
        } catch (e: Exception) {
            Log.e("ProductRepository", "Error updating product", e)
        }
    }

    suspend fun deleteProduct(product: Product) {
        productDao.deleteProduct(product) // Optimistic update
        
        try {
            firestore.collection("products")
                .document(product.id)
                .delete()
                .await()
        } catch (e: Exception) {
            Log.e("ProductRepository", "Error deleting product", e)
        }
    }

    suspend fun getReviews(productId: String): List<com.eya.smartshop.product.Review> {
        return try {
            val snapshot = firestore.collection("products")
                .document(productId)
                .collection("reviews")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .await()
            snapshot.toObjects(com.eya.smartshop.product.Review::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun addReview(productId: String, review: com.eya.smartshop.product.Review) {
        try {
            val productRef = firestore.collection("products").document(productId)
            
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(productRef)
                val currentCount = snapshot.getLong("reviewCount")?.toInt() ?: 0
                val currentRating = snapshot.getDouble("rating")?.toFloat() ?: 0f
                
                val newCount = currentCount + 1
                val newRating = ((currentRating * currentCount) + review.rating) / newCount
                
                transaction.set(productRef.collection("reviews").document(review.id), review)
                transaction.update(productRef, "reviewCount", newCount, "rating", newRating)
            }.await()
        } catch (e: Exception) {
            Log.e("ProductRepository", "Error adding review", e)
        }
    }

    suspend fun toggleWishlist(productId: String, isAdded: Boolean) {
        val user = auth.currentUser ?: return
        try {
            val userRef = firestore.collection("users").document(user.uid)
            if (isAdded) {
                userRef.update("wishlist", com.google.firebase.firestore.FieldValue.arrayUnion(productId)).await()
            } else {
                userRef.update("wishlist", com.google.firebase.firestore.FieldValue.arrayRemove(productId)).await()
            }
        } catch (e: Exception) {
            Log.e("ProductRepository", "Error toggling wishlist", e)
        }
    }

    suspend fun getWishlist(): List<String> {
        val user = auth.currentUser ?: return emptyList()
        return try {
            val snapshot = firestore.collection("users").document(user.uid).get().await()
            (snapshot.get("wishlist") as? List<String>) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
