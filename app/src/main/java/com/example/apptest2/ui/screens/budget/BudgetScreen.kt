package com.example.apptest2.ui.screens.budget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.apptest2.viewmodel.ShoppingViewModel
import java.text.NumberFormat
import java.util.*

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

    val progress =
        if (budget > 0) (totalPrice / budget).coerceIn(0.0, 1.0).toFloat()
        else 0f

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
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    "${currencyFormatter.format(totalPrice)} of ${currencyFormatter.format(budget)} used",
                    style = MaterialTheme.typography.bodySmall
                )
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
                                text = shortenName(item.name),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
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


/* Helper */

fun shortenName(name: String): String {
    val trimmed = name.trim()
    return if (trimmed.length <= 15)
        trimmed
    else
        trimmed.take(15).trimEnd() + "..."
}