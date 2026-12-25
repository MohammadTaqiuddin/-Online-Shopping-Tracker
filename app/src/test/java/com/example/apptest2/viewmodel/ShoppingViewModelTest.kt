package com.example.apptest2.viewmodel

import com.example.apptest2.data.local.BudgetStorage
import com.example.apptest2.data.local.dao.ShoppingItemDao
import com.example.apptest2.data.model.ShoppingItem
import com.example.apptest2.data.remote.PriceApiService
import com.example.apptest2.data.remote.dto.SerpAmazonResponse
import com.example.apptest2.data.remote.dto.SerpFlipkartProductDto
import com.example.apptest2.data.remote.dto.SerpFlipkartResponse
import com.example.apptest2.data.remote.dto.SerpGoogleProductResponse
import com.example.apptest2.data.remote.dto.SerpImmersiveProductResponse
import com.example.apptest2.data.remote.dto.SerpSearchResponse
import com.example.apptest2.data.repository.SearchStoreFilter
import com.example.apptest2.data.repository.ShoppingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        dao: FakeShoppingItemDao = FakeShoppingItemDao(),
        api: FakePriceApiService = FakePriceApiService(),
        budgetStorage: FakeBudgetStorage = FakeBudgetStorage(10_000.0),
        apiKey: String = "test-key"
    ): ShoppingViewModel {
        val repository = ShoppingRepository(dao, api, serpApiKeyOverride = apiKey)
        return ShoppingViewModel(repository, budgetStorage)
    }

    @Test
    fun addUpdateAndRemoveItem_updateItemsAndTotalPrice() = runTest(testDispatcher) {
        val vm = createViewModel()
        val item = ShoppingItem(id = "1", name = "Mouse", price = 1000.0, source = "Flipkart")

        vm.addItem(item)
        advanceUntilIdle()
        assertEquals(listOf(item), vm.shoppingItems.value)
        assertEquals(1000.0, vm.totalPrice.value, 0.001)

        val updated = item.copy(name = "Wireless Mouse", price = 1500.0)
        vm.updateItem(updated)
        advanceUntilIdle()
        assertEquals(listOf(updated), vm.shoppingItems.value)
        assertEquals(1500.0, vm.totalPrice.value, 0.001)

        vm.removeItem(updated)
        advanceUntilIdle()
        assertTrue(vm.shoppingItems.value.isEmpty())
        assertEquals(0.0, vm.totalPrice.value, 0.001)
    }

    @Test
    fun budgetAlertMessage_updatesAcrossThresholds() = runTest(testDispatcher) {
        val budgetStorage = FakeBudgetStorage(1000.0)
        val vm = createViewModel(budgetStorage = budgetStorage)

        vm.addItem(ShoppingItem(id = "1", name = "Item", price = 300.0, source = "Manual"))
        advanceUntilIdle()
        assertNull(vm.budgetAlertMessage.value)

        vm.updateItem(ShoppingItem(id = "1", name = "Item", price = 400.0, source = "Manual"))
        advanceUntilIdle()
        assertEquals("Alert: You have used over 40% of your budget.", vm.budgetAlertMessage.value)

        vm.updateItem(ShoppingItem(id = "1", name = "Item", price = 600.0, source = "Manual"))
        advanceUntilIdle()
        assertEquals("Caution: You have used over 60% of your budget.", vm.budgetAlertMessage.value)

        vm.updateItem(ShoppingItem(id = "1", name = "Item", price = 750.0, source = "Manual"))
        advanceUntilIdle()
        assertEquals("Warning: You have used over 75% of your budget.", vm.budgetAlertMessage.value)

        vm.updateItem(ShoppingItem(id = "1", name = "Item", price = 1100.0, source = "Manual"))
        advanceUntilIdle()
        assertEquals("Budget exceeded! You've spent over 100% of your budget.", vm.budgetAlertMessage.value)
    }

    @Test
    fun searchProducts_setsResultsAndSeparatesSearchErrorState() = runTest(testDispatcher) {
        val api = FakePriceApiService(
            flipkartResponse = SerpFlipkartResponse(
                organicResults = listOf(
                    SerpFlipkartProductDto(
                        productId = "FK1",
                        title = "Keyboard",
                        link = "https://www.flipkart.com/keyboard/p/1",
                        extractedPrice = 1999.0
                    )
                )
            )
        )
        val vm = createViewModel(api = api)

        vm.updateStoreFilter(SearchStoreFilter.FLIPKART)
        assertEquals(SearchStoreFilter.FLIPKART, vm.selectedStoreFilter.value)

        vm.searchProducts("keyboard")
        advanceUntilIdle()

        assertEquals(1, vm.searchResults.value.size)
        assertEquals("flipkart_FK1", vm.searchResults.value.first().id)
        assertNull(vm.searchErrorMessage.value)
        assertNull(vm.errorMessage.value)

        api.throwOnFlipkart = true
        vm.searchProducts("keyboard")
        advanceUntilIdle()

        assertTrue(vm.searchResults.value.isEmpty())
        assertEquals("Flipkart error", vm.searchErrorMessage.value)
        assertNull(vm.errorMessage.value)

        vm.clearSearchErrorMessage()
        assertNull(vm.searchErrorMessage.value)
    }

    @Test
    fun resolveAndOpenStore_neverOpensGoogleHostAndUpdatesKnownStoreUrl() = runTest(testDispatcher) {
        val vm = createViewModel()
        val item = ShoppingItem(
            id = "old-fk",
            name = "Boat Rockerz",
            price = 1299.0,
            source = "Flipkart",
            productUrl = "https://www.google.co.in/shopping/product/123"
        )
        var openedUrl: String? = null

        vm.resolveAndOpenStore(item) { openedUrl = it }
        advanceUntilIdle()

        assertEquals("https://www.flipkart.com/search?q=Boat+Rockerz", openedUrl)
        assertNull(vm.resolvingStoreItemId.value)
    }

    private class FakeBudgetStorage(initialBudget: Double) : BudgetStorage {
        private val _budget = MutableStateFlow(initialBudget)
        override val budget: StateFlow<Double> = _budget.asStateFlow()

        override fun updateBudget(newBudget: Double) {
            _budget.value = newBudget
        }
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
        private val flipkartResponse: SerpFlipkartResponse = SerpFlipkartResponse(),
        var throwOnFlipkart: Boolean = false
    ) : PriceApiService {
        override suspend fun searchProducts(
            engine: String,
            query: String,
            apiKey: String,
            gl: String,
            hl: String,
            googleDomain: String,
            directLink: Boolean
        ): SerpSearchResponse = SerpSearchResponse()

        override suspend fun searchAmazon(
            engine: String,
            amazonDomain: String,
            query: String,
            apiKey: String
        ): SerpAmazonResponse = SerpAmazonResponse()

        override suspend fun searchFlipkart(
            engine: String,
            query: String,
            apiKey: String
        ): SerpFlipkartResponse {
            if (throwOnFlipkart) error("Flipkart error")
            return flipkartResponse
        }

        override suspend fun getImmersiveProduct(
            engine: String,
            pageToken: String,
            apiKey: String,
            gl: String,
            hl: String,
            moreStores: Boolean
        ): SerpImmersiveProductResponse = SerpImmersiveProductResponse()

        override suspend fun getGoogleProduct(
            engine: String,
            productId: String,
            apiKey: String,
            gl: String,
            hl: String,
            offers: Boolean,
            directLink: Boolean
        ): SerpGoogleProductResponse = SerpGoogleProductResponse()
    }
}
