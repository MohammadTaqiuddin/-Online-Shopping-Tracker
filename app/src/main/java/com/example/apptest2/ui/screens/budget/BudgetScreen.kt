package com.example.apptest2.ui.screens.budget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.apptest2.viewmodel.ShoppingViewModel
import java.text.NumberFormat
import java.util.*

/**
 * Budget tab displaying the persisted INR budget input, a threshold-colored progress bar
 * (green <75%, amber 75%–100%, red >100%) with remaining/over-budget delta, and item totals.
 */
@Composable
fun BudgetScreen(viewModel: ShoppingViewModel = hiltViewModel()) {

    val budget by viewModel.budget.collectAsState()
    val items by viewModel.shoppingItems.collectAsState()
    val totalPrice by viewModel.totalPrice.collectAsState()
    val alertMessage by viewModel.budgetAlertMessage.collectAsState()

    val currencyFormatter = remember {
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN"))
    }

    var inputBudget by remember { mutableStateOf(budget.toInt().toString()) }

    LaunchedEffect(budget) {
        val currentInput = inputBudget.toDoubleOrNull()
        if (inputBudget.isNotEmpty() && currentInput != budget) {
            inputBudget = budget.toInt().toString()
        }
    }

    val ratio = if (budget > 0) totalPrice / budget else 0.0
    val progress = ratio.coerceIn(0.0, 1.0).toFloat()
    val progressColor = when {
        ratio > 1.0 -> MaterialTheme.colorScheme.error
        ratio >= 0.75 -> Color(0xFFFFB300)
        else -> Color(0xFF4CAF50)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        /* Budget Card */

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {

            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    "Set your budget (₹)",
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = inputBudget,
                    onValueChange = { newValue ->
                        if (newValue.all { it.isDigit() } || newValue.isEmpty()) {
                            inputBudget = newValue
                            newValue.toDoubleOrNull()?.let {
                                viewModel.updateBudget(it)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Budget in INR") }
                )

                Spacer(Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = progressColor,
                    trackColor = progressColor.copy(alpha = 0.24f)
                )

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${currencyFormatter.format(totalPrice)} of ${currencyFormatter.format(budget)} used",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (budget > 0) {
                        val deltaText = if (totalPrice > budget) {
                            "${currencyFormatter.format(totalPrice - budget)} over"
                        } else {
                            "${currencyFormatter.format(budget - totalPrice)} left"
                        }
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (totalPrice > budget) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "Shopping Items",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(8.dp))

        if (items.isEmpty()) {

            Text(
                "No items added yet.",
                style = MaterialTheme.typography.bodyMedium
            )

        } else {

            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {

                items(items, key = { it.id }) { item ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            )

                            Text(
                                text = item.price?.let {
                                    currencyFormatter.format(it)
                                } ?: "Price N/A",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        /* Total Card */

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {

            Text(
                "Total: ${currencyFormatter.format(totalPrice)}",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.headlineSmall
            )
        }

        Spacer(Modifier.height(8.dp))

        /* Alert message */

        alertMessage?.let { message ->

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {

                Text(
                    message,
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}