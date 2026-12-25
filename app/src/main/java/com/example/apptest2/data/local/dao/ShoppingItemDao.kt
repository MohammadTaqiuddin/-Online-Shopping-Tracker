// ShoppingItemDao.kt
package com.example.apptest2.data.local.dao

import androidx.room.*
import com.example.apptest2.data.model.ShoppingItem
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for SQLite operations on the `shopping_items` table.
 * [getAllItems] returns a reactive [Flow] so Room automatically pushes updates to the UI.
 */
@Dao
interface ShoppingItemDao {

    @Query("SELECT * FROM shopping_items ORDER BY name ASC")
    fun getAllItems(): Flow<List<ShoppingItem>>

    @Query("SELECT * FROM shopping_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: String): ShoppingItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ShoppingItem)

    @Delete
    suspend fun delete(item: ShoppingItem)

    @Update
    suspend fun update(item: ShoppingItem)
}