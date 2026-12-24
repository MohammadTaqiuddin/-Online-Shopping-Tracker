package com.example.apptest2.data.repository

import com.example.apptest2.BuildConfig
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
    private val serpApiKey: String
        get() = BuildConfig.SERP_API_KEY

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
        if (serpApiKey.isBlank()) {
            throw IllegalStateException("SERP_API_KEY is not configured in local.properties.")
        }

        val response = apiService.searchProducts(query = query, apiKey = serpApiKey)
        val serpResults = response.shoppingResults

        return serpResults.mapNotNull {
            val title = it.title ?: return@mapNotNull null

            ShoppingItem(
                id = it.link ?: title.hashCode().toString(),
                name = title,
                price = parsePrice(it.price),
                source = it.storeName ?: it.source,
                description = "Rating: ${it.rating ?: "N/A"} (${it.ratingCount ?: 0} reviews)"
            )
        }
    }

    companion object {
        private val PRICE_REGEX = Regex("""\d[\d,]*(?:\.\d+)?""")

        internal fun parsePrice(priceStr: String?): Double? {
            if (priceStr.isNullOrBlank()) return null
            val match = PRICE_REGEX.find(priceStr)?.value ?: return null
            return match.replace(",", "").toDoubleOrNull()
        }
    }
}
