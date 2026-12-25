package com.example.apptest2.data.repository

import com.example.apptest2.BuildConfig
import com.example.apptest2.data.local.dao.ShoppingItemDao
import com.example.apptest2.data.model.ShoppingItem
import com.example.apptest2.data.remote.PriceApiService
import com.example.apptest2.data.remote.dto.SerpProductDto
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
        val existing = dao.getItemById(item.id)
        val merged = if (existing != null) {
            item.copy(
                storeLocationLat = item.storeLocationLat ?: existing.storeLocationLat,
                storeLocationLng = item.storeLocationLng ?: existing.storeLocationLng,
                storeAddress = item.storeAddress ?: existing.storeAddress,
                thumbnailUrl = item.thumbnailUrl ?: existing.thumbnailUrl,
                productUrl = item.productUrl ?: existing.productUrl
            )
        } else {
            item
        }
        dao.insert(merged)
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
        return mapSerpResults(response.shoppingResults)
    }

    companion object {
        private val PRICE_REGEX = Regex("""\d[\d,]*(?:\.\d+)?""")

        internal fun mapSerpResults(serpResults: List<SerpProductDto>): List<ShoppingItem> {
            val usedIds = mutableSetOf<String>()

            return serpResults.mapIndexedNotNull { index, product ->
                val title = product.title?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                val store = product.storeName ?: product.source

                val baseId = product.productId?.takeIf { it.isNotBlank() }
                    ?: product.link?.takeIf { it.isNotBlank() }
                    ?: product.productLink?.takeIf { it.isNotBlank() }
                    ?: "${title}_${store.orEmpty()}_${product.price.orEmpty()}_${product.position ?: index}"

                var uniqueId = baseId
                var suffix = 2
                while (!usedIds.add(uniqueId)) {
                    uniqueId = "${baseId}_$suffix"
                    suffix++
                }

                ShoppingItem(
                    id = uniqueId,
                    name = title,
                    price = parsePrice(product.price),
                    source = store,
                    description = "Rating: ${product.rating ?: "N/A"} (${product.ratingCount ?: 0} reviews)",
                    thumbnailUrl = product.thumbnail?.takeIf { it.isNotBlank() },
                    productUrl = product.link?.takeIf { it.isNotBlank() }
                        ?: product.productLink?.takeIf { it.isNotBlank() }
                )
            }
        }

        internal fun parsePrice(priceStr: String?): Double? {
            if (priceStr.isNullOrBlank()) return null
            val match = PRICE_REGEX.find(priceStr)?.value ?: return null
            return match.replace(",", "").toDoubleOrNull()
        }
    }
}
