package com.example.apptest2.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apptest2.data.local.BudgetStorage
import com.example.apptest2.data.model.ShoppingItem
import com.example.apptest2.data.repository.SearchStoreFilter
import com.example.apptest2.data.repository.ShoppingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Central state holder for the shopping list, multi-store search, persisted budget,
 * and lazy store-link resolution. Exposes read-only [StateFlow] streams to Compose screens.
 */
@HiltViewModel
class ShoppingViewModel @Inject constructor(
    private val repository: ShoppingRepository,
    private val budgetStorage: BudgetStorage
) : ViewModel() {

    private val _shoppingItems = MutableStateFlow<List<ShoppingItem>>(emptyList())
    val shoppingItems: StateFlow<List<ShoppingItem>> = _shoppingItems.asStateFlow()

    private val _searchResults = MutableStateFlow<List<ShoppingItem>>(emptyList())
    val searchResults: StateFlow<List<ShoppingItem>> = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _searchErrorMessage = MutableStateFlow<String?>(null)
    val searchErrorMessage: StateFlow<String?> = _searchErrorMessage.asStateFlow()

    private val _resolvingStoreItemId = MutableStateFlow<String?>(null)
    val resolvingStoreItemId: StateFlow<String?> = _resolvingStoreItemId.asStateFlow()

    private val _selectedStoreFilter = MutableStateFlow(SearchStoreFilter.ALL)
    val selectedStoreFilter: StateFlow<SearchStoreFilter> = _selectedStoreFilter.asStateFlow()

    // Persisted budget state in INR shared across screens
    val budget: StateFlow<Double> = budgetStorage.budget

    // Total price calculated from shopping items prices
    val totalPrice: StateFlow<Double> = shoppingItems
        .map { items -> items.mapNotNull { it.price }.sum() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0.0)

    // Alert messages based on total spending vs budget
    val budgetAlertMessage: StateFlow<String?> = combine(totalPrice, budget) { total, budgetValue ->
        if (budgetValue <= 0) null else {
            val ratio = total / budgetValue
            when {
                ratio > 1.0 -> "Budget exceeded! You've spent over 100% of your budget."
                ratio >= 0.75 -> "Warning: You have used over 75% of your budget."
                ratio >= 0.60 -> "Caution: You have used over 60% of your budget."
                ratio >= 0.40 -> "Alert: You have used over 40% of your budget."
                else -> null
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            repository.getShoppingItems()
                .catch { e ->
                    _errorMessage.value = e.localizedMessage ?: "Unknown error"
                }
                .collect { items ->
                    _shoppingItems.value = items
                }
        }
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun clearSearchErrorMessage() {
        _searchErrorMessage.value = null
    }

    fun updateStoreFilter(filter: SearchStoreFilter) {
        _selectedStoreFilter.value = filter
    }

    fun searchProducts(
        query: String,
        storeFilter: SearchStoreFilter = _selectedStoreFilter.value
    ) {
        Timber.tag("ShoppingViewModel").d("searchProducts called with query: $query, filter: $storeFilter")
        viewModelScope.launch {
            _isLoading.value = true
            _searchErrorMessage.value = null
            try {
                val results = repository.searchProducts(query, storeFilter)
                _searchResults.value = results
            } catch (e: Exception) {
                _searchErrorMessage.value = e.localizedMessage ?: "Search failed"
                _searchResults.value = emptyList()
                Timber.tag("ShoppingViewModel").e(e, "Search failed for query: $query")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addItem(item: ShoppingItem) {
        viewModelScope.launch {
            try {
                repository.insertShoppingItem(item)
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to add item"
                Timber.tag("ShoppingViewModel").e(e, "Failed to add item")
            }
        }
    }

    fun removeItem(item: ShoppingItem) {
        viewModelScope.launch {
            try {
                repository.deleteShoppingItem(item)
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to remove item"
                Timber.tag("ShoppingViewModel").e(e, "Failed to remove item")
            }
        }
    }

    fun updateItem(updatedItem: ShoppingItem) {
        viewModelScope.launch {
            try {
                repository.updateShoppingItem(updatedItem)
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to update item"
                Timber.tag("ShoppingViewModel").e(e, "Failed to update item")
            }
        }
    }

    fun updateItemAddress(updatedItem: ShoppingItem) {
        viewModelScope.launch {
            try {
                repository.updateShoppingItem(updatedItem)
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to update item address"
                Timber.tag("ShoppingViewModel").e(e, "Failed to update item address")
            }
        }
    }

    /**
     * Resolves a direct non-Google store URL for [item] and invokes [onOpenUrl] on success.
     * Refuses to pass `google.*` aggregator hosts so taps open the retailer app or site instead.
     */
    fun resolveAndOpenStore(item: ShoppingItem, onOpenUrl: (String) -> Unit) {
        viewModelScope.launch {
            _resolvingStoreItemId.value = item.id
            try {
                val resolvedUrl = repository.resolveDirectStoreUrl(item)
                if (!resolvedUrl.isNullOrBlank() && !ShoppingRepository.isGoogleHost(resolvedUrl)) {
                    _searchResults.value = _searchResults.value.map { current ->
                        if (current.id == item.id) current.copy(productUrl = resolvedUrl) else current
                    }
                    onOpenUrl(resolvedUrl)
                } else {
                    _errorMessage.value = "Could not find a direct store link for this item."
                }
            } catch (e: Exception) {
                Timber.tag("ShoppingViewModel").e(e, "Failed to resolve store link")
                val fallback = ShoppingRepository.extractDirectUrl(item.productUrl)
                    ?.takeIf { !ShoppingRepository.isGoogleHost(it) }
                    ?: ShoppingRepository.buildKnownStoreUrl(item.source, item.name)
                if (!fallback.isNullOrBlank()) {
                    onOpenUrl(fallback)
                } else {
                    _errorMessage.value = e.localizedMessage ?: "Failed to open store link"
                }
            } finally {
                if (_resolvingStoreItemId.value == item.id) {
                    _resolvingStoreItemId.value = null
                }
            }
        }
    }

    fun updateBudget(newBudget: Double) {
        budgetStorage.updateBudget(newBudget)
    }
}