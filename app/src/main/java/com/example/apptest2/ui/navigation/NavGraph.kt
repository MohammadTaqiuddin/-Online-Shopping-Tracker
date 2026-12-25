package com.example.apptest2.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.apptest2.ui.screens.budget.BudgetScreen
import com.example.apptest2.ui.screens.search.SearchScreen
import com.example.apptest2.ui.screens.shoppinglist.ShoppingListScreen

/**
 * Maps each [Screen] route to its Composable screen.
 * [Screen.ShoppingList] is the initial screen shown on app launch.
 */
@Composable
fun NavGraph(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = Screen.ShoppingList.route,
        modifier = modifier
    ) {
        composable(Screen.ShoppingList.route) {
            ShoppingListScreen()
        }
        composable(Screen.Search.route) {
            SearchScreen()
        }
        composable(Screen.Budget.route) {
            BudgetScreen()
        }
    }
}