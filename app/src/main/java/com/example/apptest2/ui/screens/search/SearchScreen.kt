package com.example.apptest2.ui.screens.search


import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.apptest2.ui.components.ShoppingItemRow
import com.example.apptest2.viewmodel.ShoppingViewModel
import kotlinx.coroutines.launch
import timber.log.Timber
import java.text.NumberFormat
import java.util.*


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
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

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
                trailingIcon = {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.Search, contentDescription = "Search Icon")
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    Timber.tag("SearchScreenButtonClick")
                        .d("Search button clicked. Term: '$searchTerm'")
                    if (searchTerm.isNotBlank()) {
                        hasSearched = true
                        shoppingViewModel.searchProducts(searchTerm)
                    } else {
                        Timber.tag("SearchScreenButtonClick")
                            .d("Search term is blank, not calling ViewModel.")
                    }
                },
                enabled = !isLoading && searchTerm.isNotBlank(),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Search")
            }

            Spacer(modifier = Modifier.height(16.dp))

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
