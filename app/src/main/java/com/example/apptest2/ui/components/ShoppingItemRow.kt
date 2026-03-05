package com.example.apptest2.ui.components


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Place
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.apptest2.data.model.ShoppingItem
import java.text.NumberFormat

@Composable
fun ShoppingItemRow(
    item: ShoppingItem,
    currencyFormatter: NumberFormat,
    onAddClick: ((ShoppingItem) -> Unit)? = null,
    onRemoveClick: (() -> Unit)? = null,
    onAddressClick: (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = item.name, style = MaterialTheme.typography.titleMedium)
                    val priceText = item.price?.let { currencyFormatter.format(it) } ?: "Price N/A"
                    Text(
                        text = "$priceText ${item.source ?: ""}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row {
                    when {
                        onRemoveClick != null -> {
                            IconButton(onClick = onRemoveClick) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove Item")
                            }
                        }
                        onAddClick != null -> {
                            Button(onClick = { onAddClick(item) }) {
                                Text("Add")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (onAddressClick != null) {
                        IconButton(onClick = {
                            onAddressClick()
                        }) {
                            Icon(Icons.Default.Place, contentDescription = "Add Address")
                        }
                    }
                }
            }

            item.storeAddress?.let { address ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Address: $address", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
