package com.example.apptest2.data.repository

import com.example.apptest2.data.local.dao.ShoppingItemDao
import com.example.apptest2.data.model.ShoppingItem
import com.example.apptest2.data.remote.PriceApiService
import com.example.apptest2.data.remote.dto.SerpProductDto
import com.example.apptest2.data.remote.dto.SerpSearchResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShoppingRepositoryTest {

    @Test
    fun mapSerpResults_duplicateTitlesWithoutLink_produceUniqueIds() {
        val results = listOf(
            SerpProductDto(title = "Wireless Mouse", price = "₹599", source = "Store A", position = 1),
            SerpProductDto(title = "Wireless Mouse", price = "₹599", source = "Store A", position = 1),
            SerpProductDto(title = "Wireless Mouse", price = "₹649", source = "Store B", position = 2)
        )

        val mapped = ShoppingRepository.mapSerpResults(results)

        assertEquals(3, mapped.size)
        assertEquals(3, mapped.map { it.id }.toSet().size)
    }

    @Test
    fun mapSerpResults_duplicateProductIdsAndLinks_produceUniqueIdsWithoutSuffixCollision() {
        val results = listOf(
            SerpProductDto(productId = "prod-1", title = "Item A"),
            SerpProductDto(productId = "prod-1_2", title = "Item B"),
            SerpProductDto(productId = "prod-1", title = "Item C"),
            SerpProductDto(link = "https://example.com/p", title = "Item D"),
            SerpProductDto(link = "https://example.com/p", title = "Item E")
        )

        val mapped = ShoppingRepository.mapSerpResults(results)

        assertEquals(5, mapped.size)
        assertEquals(5, mapped.map { it.id }.toSet().size)
        assertEquals(listOf("prod-1", "prod-1_2", "prod-1_3", "https://example.com/p", "https://example.com/p_2"), mapped.map { it.id })
    }

    @Test
    fun mapSerpResults_prefersProductIdThenLinkThenProductLink_andSkipsBlankTitles() {
        val results = listOf(
            SerpProductDto(productId = "id-1", link = "https://link", productLink = "https://plink", title = "First"),
            SerpProductDto(productId = "", link = "https://link-2", productLink = "https://plink-2", title = "Second"),
            SerpProductDto(productLink = "https://plink-3", title = "Third"),
            SerpProductDto(title = null),
            SerpProductDto(title = "   ")
        )

        val mapped = ShoppingRepository.mapSerpResults(results)

        assertEquals(listOf("id-1", "https://link-2", "https://plink-3"), mapped.map { it.id })
    }

    @Test
    fun parsePrice_extractsNumericValueSafely() {
        assertEquals(1299.0, ShoppingRepository.parsePrice("Rs. 1,299"))
        assertEquals(599.5, ShoppingRepository.parsePrice("₹599.50"))
        assertNull(ShoppingRepository.parsePrice(null))
        assertNull(ShoppingRepository.parsePrice("   "))
        assertNull(ShoppingRepository.parsePrice("N/A"))
    }

    @Test
    fun insertShoppingItem_preservesExistingStoreLocationWhenNewItemHasNone() = runBlocking {
        val fakeDao = FakeShoppingItemDao()
        val repository = ShoppingRepository(fakeDao, FakePriceApiService())

        val existing = ShoppingItem(
            id = "prod-1",
            name = "Headphones",
            price = 1999.0,
            source = "Store A",
            storeLocationLat = 17.385,
            storeLocationLng = 78.4867,
            storeAddress = "Hyderabad"
        )
        repository.insertShoppingItem(existing)

        val reAdded = ShoppingItem(
            id = "prod-1",
            name = "Headphones",
            price = 1799.0,
            source = "Store A"
        )
        repository.insertShoppingItem(reAdded)

        val saved = fakeDao.getItemById("prod-1")
        assertEquals(1799.0, saved?.price)
        assertEquals(17.385, saved?.storeLocationLat)
        assertEquals(78.4867, saved?.storeLocationLng)
        assertEquals("Hyderabad", saved?.storeAddress)
    }

    @Test
    fun mapSerpResults_mapsThumbnailAndProductUrlWithFallback() {
        val results = listOf(
            SerpProductDto(
                productId = "p1",
                title = "Laptop",
                link = "https://store.example.com/laptop",
                productLink = "https://google.com/product/p1",
                thumbnail = "https://img.example.com/laptop.jpg"
            ),
            SerpProductDto(
                productId = "p2",
                title = "Mouse",
                link = "  ",
                productLink = "https://google.com/product/p2",
                thumbnail = ""
            )
        )

        val mapped = ShoppingRepository.mapSerpResults(results)

        assertEquals("https://img.example.com/laptop.jpg", mapped[0].thumbnailUrl)
        assertEquals("https://store.example.com/laptop", mapped[0].productUrl)
        assertNull(mapped[1].thumbnailUrl)
        assertEquals("https://google.com/product/p2", mapped[1].productUrl)
    }

    private class FakeShoppingItemDao : ShoppingItemDao {
        private val items = linkedMapOf<String, ShoppingItem>()
        private val flow = MutableStateFlow<List<ShoppingItem>>(emptyList())

        override fun getAllItems(): Flow<List<ShoppingItem>> = flow

        override suspend fun getItemById(id: String): ShoppingItem? = items[id]

        override suspend fun insert(item: ShoppingItem) {
            items[item.id] = item
            flow.value = items.values.toList()
        }

        override suspend fun delete(item: ShoppingItem) {
            items.remove(item.id)
            flow.value = items.values.toList()
        }

        override suspend fun update(item: ShoppingItem) {
            items[item.id] = item
            flow.value = items.values.toList()
        }
    }

    private class FakePriceApiService : PriceApiService {
        override suspend fun searchProducts(
            engine: String,
            query: String,
            apiKey: String,
            gl: String,
            hl: String,
            googleDomain: String
        ): SerpSearchResponse = SerpSearchResponse()
    }
}
