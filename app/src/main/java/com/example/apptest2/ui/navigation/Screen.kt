package com.example.apptest2.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Closed set of top-level bottom-bar navigation destinations.
 * Centralizes route strings, tab titles, and icons to avoid string typos across navigation code.
 */
sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object ShoppingList : Screen("shopping_list", "List", Icons.AutoMirrored.Filled.List)
    object Search : Screen("search", "Search", Icons.Filled.Search)
    object Budget : Screen("budget", "Budget", Icons.Filled.AccountBalanceWallet)
}