package com.example.apptest2.ui.screens.search


import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.apptest2.data.repository.SearchStoreFilter
import com.example.apptest2.ui.components.ShoppingItemRow
import com.example.apptest2.ui.components.openStoreUrl
import com.example.apptest2.viewmodel.ShoppingViewModel
import kotlinx.coroutines.launch
import timber.log.Timber
import java.text.NumberFormat
import java.util.*


/**
 * Product search tab with keyboard/icon search trigger, [SearchStoreFilter] chips,
 * direct store launching, and add-to-list feedback via snackbars.
 */
@Composable
fun SearchScreen(
    shoppingViewModel: ShoppingViewModel = hiltViewModel()
) {
    var searchTerm by remember { mutableStateOf("") }
    var hasSearched by remember { mutableStateOf(false) }
    val searchResults by shoppingViewModel.searchResults.collectAsState()
    val isLoading by shoppingViewModel.isLoading.collectAsState()
    val searchError by shoppingViewModel.searchErrorMessage.collectAsState()
    val listError by shoppingViewModel.errorMessage.collectAsState()
    val resolvingItemId by shoppingViewModel.resolvingStoreItemId.collectAsState()
    val selectedStoreFilter by shoppingViewModel.selectedStoreFilter.collectAsState()
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    fun performSearch() {
        if (isLoading || searchTerm.isBlank()) {
            Timber.tag("SearchScreen").d("Search ignored (loading=$isLoading, term='$searchTerm').")
            return
        }
        Timber.tag("SearchScreen").d("Search triggered. Term: '$searchTerm'")
        keyboardController?.hide()
        hasSearched = true
        shoppingViewModel.searchProducts(searchTerm.trim())
    }

    LaunchedEffect(listError) {
        listError?.let {
            snackbarHostState.showSnackbar(it)
            shoppingViewModel.clearErrorMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = searchTerm,
                onValueChange = { searchTerm = it },
                label = { Text("Search Products") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { performSearch() }),
                trailingIcon = {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(
                            onClick = { performSearch() },
                            enabled = searchTerm.isNotBlank()
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search")
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(SearchStoreFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedStoreFilter == filter,
                        onClick = {
                            shoppingViewModel.updateStoreFilter(filter)
                            if (searchTerm.isNotBlank() && hasSearched) {
                                shoppingViewModel.searchProducts(searchTerm.trim(), filter)
                            }
                        },
                        label = { Text(filter.label) },
                        enabled = !isLoading
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            searchError?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            if (hasSearched && !isLoading && searchError == null && searchResults.isEmpty()) {
                Text(
                    text = "No products found.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(searchResults, key = { it.id }) { item ->
                        ShoppingItemRow(
                            item = item,
                            currencyFormatter = currencyFormatter,
                            isResolvingStore = resolvingItemId == item.id,
                            onOpenStoreClick = {
                                shoppingViewModel.resolveAndOpenStore(item) { resolvedUrl ->
                                    openStoreUrl(context, resolvedUrl)
                                }
                            },
                            onAddClick = { selected ->
                                shoppingViewModel.addItem(selected)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Added \"${selected.name}\" to list")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
