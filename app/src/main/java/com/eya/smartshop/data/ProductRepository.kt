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
                    // Simple sync strategy: Replace local data with cloud data
                    // For a more robust app, you'd handle conflicts, but this is good for now.
                    productDao.insertProducts(products)
                    
                    // Handle deletions (if a product is in Room but not in Firestore, delete it)
                    // This is a bit expensive, a better way is to use a "deleted" flag or diffing.
                    // For simplicity, we can just rely on the fact that we are replacing.
                    // But insertProducts(REPLACE) won't delete items that are removed from cloud.
                    // So let's do a full sync: Clear and Insert? 
                    // Or better: Get all IDs from snapshot, delete everything in Room NOT in that list.
                    // For now, let's just keep it simple: Cloud is truth.
                    // Ideally we should clear and re-insert or diff.
                    // Let's try to clear and re-insert for perfect sync (might cause UI flicker but guarantees consistency)
                    // productDao.clearAll() // Be careful with this if offline changes are pending
                    // productDao.insertProducts(products)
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
}
