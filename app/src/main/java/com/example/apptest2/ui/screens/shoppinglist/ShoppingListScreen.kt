package com.example.apptest2.ui.screens.shoppinglist

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.apptest2.data.model.ShoppingItem
import com.example.apptest2.data.remote.dto.LocationData
import com.example.apptest2.ui.components.ShoppingItemRow
import com.example.apptest2.viewmodel.LocationViewModel
import com.example.apptest2.viewmodel.ShoppingViewModel
import java.text.NumberFormat
import java.util.*

@Composable
fun ShoppingListScreen(
    shoppingViewModel: ShoppingViewModel = hiltViewModel(),
    locationViewModel: LocationViewModel = hiltViewModel()
) {

    var showAddItemDialog by remember { mutableStateOf(false) }
    var itemName by remember { mutableStateOf("") }
    var itemPrice by remember { mutableStateOf("") }

    val items by shoppingViewModel.shoppingItems.collectAsState()
    val errorMessage by shoppingViewModel.errorMessage.collectAsState()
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

    if (showAddItemDialog) {
        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },

            confirmButton = {
                Button(
                    onClick = {
                        if (itemName.isNotBlank()) {

                            shoppingViewModel.addItem(
                                ShoppingItem(
                                    id = UUID.randomUUID().toString(),
                                    name = itemName.trim(),
                                    price = itemPrice.toDoubleOrNull(),
                                    source = "Manual Entry"
                                )
                            )

                            itemName = ""
                            itemPrice = ""
                            showAddItemDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = { showAddItemDialog = false }
                ) {
                    Text("Cancel")
                }
            },

            title = { Text("Add New Item") },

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
                    onClick = { showAddItemDialog = true },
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