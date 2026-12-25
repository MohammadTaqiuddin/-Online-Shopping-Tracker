package com.example.apptest2.data.repository

import com.example.apptest2.data.local.dao.ShoppingItemDao
import com.example.apptest2.data.model.ShoppingItem
import com.example.apptest2.data.remote.PriceApiService
import com.example.apptest2.data.remote.dto.SerpAmazonProductDto
import com.example.apptest2.data.remote.dto.SerpAmazonResponse
import com.example.apptest2.data.remote.dto.SerpFlipkartProductDto
import com.example.apptest2.data.remote.dto.SerpFlipkartResponse
import com.example.apptest2.data.remote.dto.SerpGoogleProductResponse
import com.example.apptest2.data.remote.dto.SerpImmersiveProductResponse
import com.example.apptest2.data.remote.dto.SerpImmersiveProductResults
import com.example.apptest2.data.remote.dto.SerpImmersiveStoreDto
import com.example.apptest2.data.remote.dto.SerpOnlineSellerDto
import com.example.apptest2.data.remote.dto.SerpProductDto
import com.example.apptest2.data.remote.dto.SerpSearchResponse
import com.example.apptest2.data.remote.dto.SerpSellersResults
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

    @Test
    fun mapSerpResults_prioritizesAmazonAndFlipkartThenReputedSellers() {
        val results = listOf(
            SerpProductDto(productId = "1", title = "Phone", source = "Random Local Store", link = "https://localstore.in/p1"),
            SerpProductDto(productId = "2", title = "Phone", source = "Croma", link = "https://www.croma.com/p2"),
            SerpProductDto(productId = "3", title = "Phone", source = "Unknown Shop", productLink = "https://www.google.co.in/search?ibp=oshop"),
            SerpProductDto(productId = "4", title = "Phone", source = "Flipkart", link = "https://www.flipkart.com/p4"),
            SerpProductDto(productId = "5", title = "Phone", source = "Amazon.in", link = "https://www.amazon.in/dp/B001")
        )

        val mapped = ShoppingRepository.mapSerpResults(results)

        assertEquals(listOf("4", "5", "2", "1", "3"), mapped.map { it.id })
    }

    @Test
    fun mapSerpResults_unwrapsGoogleRedirectAndPrefersDirectLinkOverGoogleProductLink() {
        val results = listOf(
            SerpProductDto(
                productId = "p1",
                title = "Laptop",
                directLink = "https://www.amazon.in/dp/B123",
                link = "https://www.google.co.in/url?url=https%3A%2F%2Fwww.amazon.in%2Fdp%2FB123",
                productLink = "https://www.google.co.in/shopping/product/1"
            ),
            SerpProductDto(
                productId = "p2",
                title = "Mouse",
                link = "https://www.google.co.in/url?q=https%3A%2F%2Fwww.flipkart.com%2Fmouse%2Fp%2F123",
                productLink = "https://www.google.co.in/shopping/product/2"
            ),
            SerpProductDto(
                productId = "p3",
                title = "Keyboard",
                productLink = "https://www.google.co.in/search?ibp=oshop&q=keyboard",
                immersiveProductPageToken = "tok-3"
            )
        )

        val mapped = ShoppingRepository.mapSerpResults(results)

        assertEquals("https://www.amazon.in/dp/B123", mapped.first { it.id == "p1" }.productUrl)
        assertEquals("https://www.flipkart.com/mouse/p/123", mapped.first { it.id == "p2" }.productUrl)
        assertEquals("https://www.google.co.in/search?ibp=oshop&q=keyboard", mapped.first { it.id == "p3" }.productUrl)
        assertEquals("tok-3", mapped.first { it.id == "p3" }.immersivePageToken)
    }

    @Test
    fun resolveDirectStoreUrl_fetchesImmersiveStoresAndUpdatesSavedItem() = runBlocking {
        val fakeDao = FakeShoppingItemDao()
        val fakeApi = FakePriceApiService(
            immersiveResponse = SerpImmersiveProductResponse(
                productResults = SerpImmersiveProductResults(
                    stores = listOf(
                        SerpImmersiveStoreDto(name = "Other Store", link = "https://other.in/item"),
                        SerpImmersiveStoreDto(name = "Amazon.in", link = "https://www.amazon.in/dp/XYZ")
                    )
                )
            )
        )
        val repository = ShoppingRepository(fakeDao, fakeApi, serpApiKeyOverride = "test-key")

        val item = ShoppingItem(
            id = "p-imm",
            name = "Headphones",
            price = 2999.0,
            source = "Amazon.in",
            productUrl = "https://www.google.co.in/search?ibp=oshop",
            immersivePageToken = "token-xyz"
        )
        repository.insertShoppingItem(item)

        val resolved = repository.resolveDirectStoreUrl(item)

        assertEquals("https://www.amazon.in/dp/XYZ", resolved)
        assertEquals("https://www.amazon.in/dp/XYZ", fakeDao.getItemById("p-imm")?.productUrl)
    }

    @Test
    fun resolveDirectStoreUrl_fallsBackToGoogleProductSellersWhenNoImmersiveToken() = runBlocking {
        val fakeDao = FakeShoppingItemDao()
        val fakeApi = FakePriceApiService(
            googleProductResponse = SerpGoogleProductResponse(
                sellersResults = SerpSellersResults(
                    onlineSellers = listOf(
                        SerpOnlineSellerDto(name = "Amazon.in", link = "https://www.amazon.in/dp/ABC"),
                        SerpOnlineSellerDto(name = "Flipkart", link = "https://www.flipkart.com/item/p/123")
                    )
                )
            )
        )
        val repository = ShoppingRepository(fakeDao, fakeApi, serpApiKeyOverride = "test-key")

        val item = ShoppingItem(
            id = "987654",
            name = "Phone Case",
            price = 499.0,
            source = "Flipkart",
            productUrl = "https://www.google.co.in/shopping/product/987654",
            serpProductId = "987654"
        )
        repository.insertShoppingItem(item)

        val resolved = repository.resolveDirectStoreUrl(item)

        assertEquals("https://www.flipkart.com/item/p/123", resolved)
        assertEquals("https://www.flipkart.com/item/p/123", fakeDao.getItemById("987654")?.productUrl)
    }

    @Test
    fun resolveDirectStoreUrl_neverReturnsGoogleCoInForKnownSeller() = runBlocking {
        val fakeDao = FakeShoppingItemDao()
        val repository = ShoppingRepository(fakeDao, FakePriceApiService(), serpApiKeyOverride = "test-key")

        val item = ShoppingItem(
            id = "old-item",
            name = "Boat Airdopes",
            price = 1299.0,
            source = "Flipkart",
            productUrl = "https://www.google.co.in/shopping/product/111"
        )

        val resolved = repository.resolveDirectStoreUrl(item)

        assertEquals("https://www.flipkart.com/search?q=Boat+Airdopes", resolved)
    }

    @Test
    fun extractDirectUrl_unwrapsGoogleAdServicesAndSerpapiApiToken() {
        val unwrapped = ShoppingRepository.extractDirectUrl(
            "https://www.googleadservices.com/pagead/aclk?sa=L&adurl=https%3A%2F%2Fwww.flipkart.com%2Fp%2Fxyz"
        )
        assertEquals("https://www.flipkart.com/p/xyz", unwrapped)

        val mapped = ShoppingRepository.mapSerpResults(
            listOf(
                SerpProductDto(
                    title = "Watch",
                    source = "Flipkart",
                    productLink = "https://www.google.co.in/shopping/product/555666",
                    serpapiImmersiveProductApi = "https://serpapi.com/search.json?engine=google_immersive_product&page_token=abc%3D"
                )
            )
        )
        assertEquals("abc=", mapped.first().immersivePageToken)
        assertEquals("555666", mapped.first().serpProductId)
    }

    @Test
    fun isGoogleHost_and_extractDirectUrl_handleUnencodedCharacters() {
        val unencodedGoogleUrl = "https://www.google.co.in/search?ibp=oshop&q=laptop [16GB]|deal"
        assertEquals(true, ShoppingRepository.isGoogleHost(unencodedGoogleUrl))

        val unencodedRedirect = "https://www.google.co.in/url?q=https%3A%2F%2Fwww.flipkart.com%2Fp%2F1&sa=U|test"
        assertEquals("https://www.flipkart.com/p/1", ShoppingRepository.extractDirectUrl(unencodedRedirect))
    }

    @Test
    fun searchProducts_allFilter_interleavesFlipkartAndAmazonAndDeduplicatesGoogleShopping() = runBlocking {
        val fakeDao = FakeShoppingItemDao()
        val fakeApi = FakePriceApiService(
            flipkartResponse = SerpFlipkartResponse(
                organicResults = listOf(
                    SerpFlipkartProductDto(
                        productId = "FK1",
                        title = "Sony WH-1000XM5 (Flipkart)",
                        link = "https://www.flipkart.com/sony-wh1000xm5/p/itm1",
                        extractedPrice = 24990.0
                    ),
                    SerpFlipkartProductDto(
                        productId = "FK2",
                        title = "Sony WH-1000XM4 (Flipkart)",
                        link = "/sony-wh1000xm4/p/itm2",
                        price = "Rs. 19,990"
                    )
                )
            ),
            amazonResponse = SerpAmazonResponse(
                organicResults = listOf(
                    SerpAmazonProductDto(
                        asin = "B09XS7JWHH",
                        title = "Sony WH-1000XM5 (Amazon)",
                        linkClean = "https://www.amazon.in/dp/B09XS7JWHH/",
                        extractedPrice = 25490.0
                    )
                )
            ),
            searchResponse = SerpSearchResponse(
                shoppingResults = listOf(
                    SerpProductDto(productId = "g1", title = "Dup Flipkart", source = "Flipkart"),
                    SerpProductDto(productId = "g2", title = "Dup Amazon", source = "Amazon.in"),
                    SerpProductDto(
                        productId = "g3",
                        title = "Sony WH-1000XM5 (Croma)",
                        source = "Croma",
                        directLink = "https://www.croma.com/sony-wh1000xm5"
                    )
                )
            )
        )
        val repository = ShoppingRepository(fakeDao, fakeApi, serpApiKeyOverride = "test-key")

        val results = repository.searchProducts("sony headphones", SearchStoreFilter.ALL)

        assertEquals(
            listOf("flipkart_FK1", "amazon_B09XS7JWHH", "flipkart_FK2", "g3"),
            results.map { it.id }
        )
        assertEquals("https://www.flipkart.com/sony-wh1000xm4/p/itm2", results[2].productUrl)
        assertEquals(19990.0, results[2].price)
        assertEquals("https://www.amazon.in/dp/B09XS7JWHH/", results[1].productUrl)
    }

    @Test
    fun searchProducts_allFilter_succeedsWhenOneEngineFails() = runBlocking {
        val fakeDao = FakeShoppingItemDao()
        val fakeApi = FakePriceApiService(
            flipkartResponse = SerpFlipkartResponse(
                organicResults = listOf(
                    SerpFlipkartProductDto(
                        productId = "FK1",
                        title = "Laptop",
                        link = "https://www.flipkart.com/laptop/p/1",
                        extractedPrice = 49990.0
                    )
                )
            ),
            throwOnAmazon = true,
            throwOnGoogle = true
        )
        val repository = ShoppingRepository(fakeDao, fakeApi, serpApiKeyOverride = "test-key")

        val results = repository.searchProducts("laptop", SearchStoreFilter.ALL)

        assertEquals(1, results.size)
        assertEquals("flipkart_FK1", results.first().id)
        assertEquals("https://www.flipkart.com/laptop/p/1", results.first().productUrl)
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

    private class FakePriceApiService(
        private val searchResponse: SerpSearchResponse = SerpSearchResponse(),
        private val amazonResponse: SerpAmazonResponse = SerpAmazonResponse(),
        private val flipkartResponse: SerpFlipkartResponse = SerpFlipkartResponse(),
        private val immersiveResponse: SerpImmersiveProductResponse = SerpImmersiveProductResponse(),
        private val googleProductResponse: SerpGoogleProductResponse = SerpGoogleProductResponse(),
        private val throwOnAmazon: Boolean = false,
        private val throwOnGoogle: Boolean = false
    ) : PriceApiService {
        override suspend fun searchProducts(
            engine: String,
            query: String,
            apiKey: String,
            gl: String,
            hl: String,
            googleDomain: String,
            directLink: Boolean
        ): SerpSearchResponse {
            if (throwOnGoogle) error("Google Shopping unavailable")
            return searchResponse
        }

        override suspend fun searchAmazon(
            engine: String,
            amazonDomain: String,
            query: String,
            apiKey: String
        ): SerpAmazonResponse {
            if (throwOnAmazon) error("Amazon unavailable")
            return amazonResponse
        }

        override suspend fun searchFlipkart(
            engine: String,
            query: String,
            apiKey: String
        ): SerpFlipkartResponse = flipkartResponse

        override suspend fun getImmersiveProduct(
            engine: String,
            pageToken: String,
            apiKey: String,
            gl: String,
            hl: String,
            moreStores: Boolean
        ): SerpImmersiveProductResponse = immersiveResponse

        override suspend fun getGoogleProduct(
            engine: String,
            productId: String,
            apiKey: String,
            gl: String,
            hl: String,
            offers: Boolean,
            directLink: Boolean
        ): SerpGoogleProductResponse = googleProductResponse
    }
}
