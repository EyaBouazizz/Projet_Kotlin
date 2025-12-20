package com.eya.smartshop.product

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.eya.smartshop.product.Product



@Dao
interface ProductDao {
    /**
     * Observes all products from the local database.
     * Returns a Flow that emits a new list whenever the table changes.
     */
    @Query("SELECT * FROM products")
    fun getAllProducts(): Flow<List<Product>>

    /**
     * Inserts or updates a single product.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product)

    /**
     * Batch insert or update for products.
     * Used mainly during synchronization with Firestore.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<Product>)

    /**
     * Deletes a specific product.
     */
    @Delete
    suspend fun deleteProduct(product: Product)
    
    /**
     * Wipes the entire product table.
     * Use with caution.
     */
    @Query("DELETE FROM products")
    suspend fun clearAll()
}
