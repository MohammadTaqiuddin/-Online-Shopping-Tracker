package com.example.apptest2.data.repository

import com.example.apptest2.data.local.dao.ShoppingItemDao
import com.example.apptest2.data.model.ShoppingItem
import com.example.apptest2.data.remote.PriceApiService
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class ShoppingRepository @Inject constructor(
    private val dao: ShoppingItemDao,
    private val apiService: PriceApiService
) {
    private val serpApiKey = "" // Replace with your actual SERP API key

    fun getShoppingItems(): Flow<List<ShoppingItem>> = dao.getAllItems()

    suspend fun insertShoppingItem(item: ShoppingItem) {
        dao.insert(item)
    }

    suspend fun updateShoppingItem(item: ShoppingItem) {
        dao.update(item)
    }


    suspend fun deleteShoppingItem(item: ShoppingItem) {
        dao.delete(item)
    }

    suspend fun searchProducts(query: String): List<ShoppingItem> {
        val response = apiService.searchProducts(query = query, apiKey = serpApiKey)
        val serpResults = response.shoppingResults

        return serpResults.mapNotNull {
            // Parse price string (like "$299.99" or "₹12,345") to Double safely
            val priceDouble = it.price?.let { priceStr ->
                priceStr.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: null
            }

            if (it.title == null) return@mapNotNull null

            ShoppingItem(
                id = it.link ?: it.title.hashCode().toString(),
                name = it.title,
                price = priceDouble,
                source = it.storeName ?: it.source,
                description = "Rating: ${it.rating ?: "N/A"} (${it.ratingCount ?: 0} reviews)"
            )
        }
    }
}
