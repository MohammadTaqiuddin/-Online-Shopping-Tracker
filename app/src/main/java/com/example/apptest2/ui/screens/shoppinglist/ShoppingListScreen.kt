package com.example.apptest2.ui.screens.shoppinglist

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.apptest2.data.model.ShoppingItem
import com.example.apptest2.data.remote.dto.LocationData
import com.example.apptest2.ui.components.ShoppingItemRow
import com.example.apptest2.ui.components.openStoreUrl
import com.example.apptest2.viewmodel.LocationViewModel
import com.example.apptest2.viewmodel.ShoppingViewModel
import java.text.NumberFormat
import java.util.*

/**
 * Saved shopping list tab with a unified Add/Edit item dialog (including optional vendor and
 * product URL fields), direct store links, and inline rendering of [LocationSelectionScreen].
 */
@Composable
fun ShoppingListScreen(
    shoppingViewModel: ShoppingViewModel = hiltViewModel(),
    locationViewModel: LocationViewModel = hiltViewModel()
) {

    var showItemDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var itemName by remember { mutableStateOf("") }
    var itemPrice by remember { mutableStateOf("") }
    var itemSource by remember { mutableStateOf("") }
    var itemProductUrl by remember { mutableStateOf("") }

    fun openAddDialog() {
        editingItem = null
        itemName = ""
        itemPrice = ""
        itemSource = ""
        itemProductUrl = ""
        showItemDialog = true
    }

    fun openEditDialog(item: ShoppingItem) {
        editingItem = item
        itemName = item.name
        itemPrice = item.price?.let {
            if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
        } ?: ""
        itemSource = item.source.orEmpty()
        itemProductUrl = item.productUrl.orEmpty()
        showItemDialog = true
    }

    val items by shoppingViewModel.shoppingItems.collectAsState()
    val errorMessage by shoppingViewModel.errorMessage.collectAsState()
    val resolvingItemId by shoppingViewModel.resolvingStoreItemId.collectAsState()
    val context = LocalContext.current
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")) }

    var selectedItemForAddress by remember { mutableStateOf<ShoppingItem?>(null) }

    if (selectedItemForAddress != null) {

        val item = selectedItemForAddress!!

        val initialLocation = LocationData(
            item.storeLocationLat ?: 17.385,
            item.storeLocationLng ?: 78.4867
        )

        LocationSelectionScreen(
            initialLocation = initialLocation,
            locationViewModel = locationViewModel,
            onLocationConfirmed = { location, address ->
                shoppingViewModel.updateItemAddress(
                    item.copy(
                        storeLocationLat = location.latitude,
                        storeLocationLng = location.longitude,
                        storeAddress = address
                    )
                )
                locationViewModel.clearAddressState()
                selectedItemForAddress = null
            },
            onCancel = {
                locationViewModel.clearAddressState()
                selectedItemForAddress = null
            }
        )
        return
    }

    if (showItemDialog) {
        val isEditing = editingItem != null
        AlertDialog(
            onDismissRequest = {
                showItemDialog = false
                editingItem = null
            },

            confirmButton = {
                Button(
                    enabled = itemName.isNotBlank(),
                    onClick = {
                        if (itemName.isNotBlank()) {
                            val parsedPrice = itemPrice.toDoubleOrNull()
                            val trimmedName = itemName.trim()
                            val trimmedSource = itemSource.trim()
                            val trimmedUrl = itemProductUrl.trim().ifBlank { null }
                            val currentEditing = editingItem
                            if (currentEditing != null) {
                                shoppingViewModel.updateItem(
                                    currentEditing.copy(
                                        name = trimmedName,
                                        price = parsedPrice,
                                        source = trimmedSource.ifBlank { null },
                                        productUrl = trimmedUrl
                                    )
                                )
                            } else {
                                shoppingViewModel.addItem(
                                    ShoppingItem(
                                        id = UUID.randomUUID().toString(),
                                        name = trimmedName,
                                        price = parsedPrice,
                                        source = trimmedSource.ifBlank { "Manual Entry" },
                                        productUrl = trimmedUrl
                                    )
                                )
                            }

                            itemName = ""
                            itemPrice = ""
                            itemSource = ""
                            itemProductUrl = ""
                            editingItem = null
                            showItemDialog = false
                        }
                    }
                ) {
                    Text(if (isEditing) "Save" else "Add")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = {
                        showItemDialog = false
                        editingItem = null
                    }
                ) {
                    Text("Cancel")
                }
            },

            title = { Text(if (isEditing) "Edit Item" else "Add New Item") },

            text = {
                Column {

                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("Item Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = itemPrice,
                        onValueChange = { newValue ->
                            if (newValue.matches(Regex("""\d*\.?\d*"""))) {
                                itemPrice = newValue
                            }
                        },
                        label = { Text("Price (optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = itemSource,
                        onValueChange = { itemSource = it },
                        label = { Text("Store / Vendor (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = itemProductUrl,
                        onValueChange = { itemProductUrl = it },
                        label = { Text("Product URL (optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            text = "Your Shopping List",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {

            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Button(
                    onClick = { openAddDialog() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add Item")
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Add items to track your spending",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        errorMessage?.let { message ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { shoppingViewModel.clearErrorMessage() }) {
                        Text("Dismiss")
                    }
                }
            }
        }

        if (items.isEmpty()) {

            Text(
                "No items in your shopping list.",
                style = MaterialTheme.typography.bodyMedium
            )

        } else {

            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {

                items(items, key = { it.id }) { item ->
                    ShoppingItemRow(
                        item = item,
                        currencyFormatter = currencyFormatter,
                        isResolvingStore = resolvingItemId == item.id,
                        onOpenStoreClick = {
                            shoppingViewModel.resolveAndOpenStore(item) { resolvedUrl ->
                                openStoreUrl(context, resolvedUrl)
                            }
                        },
                        onEditClick = { openEditDialog(item) },
                        onRemoveClick = { shoppingViewModel.removeItem(item) },
                        onAddressClick = {
                            locationViewModel.clearAddressState()
                            selectedItemForAddress = item
                        }
                    )
                }
            }
        }
    }
}