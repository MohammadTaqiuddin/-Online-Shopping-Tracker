package com.example.apptest2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.navigation.compose.rememberNavController
import com.example.apptest2.ui.navigation.BottomBar
import com.example.apptest2.ui.navigation.NavGraph
import com.example.apptest2.ui.theme.AppTest2Theme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single launcher Activity hosting the Jetpack Compose UI tree.
 * Sets up the Material 3 theme, shared [Scaffold] with [BottomBar], and [NavGraph].
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTest2Theme {
                val navController = rememberNavController()
                Scaffold(
                    bottomBar = { BottomBar(navController = navController) }
                ) { padding ->
                    NavGraph(navController = navController,
                    modifier = androidx.compose.ui.Modifier.padding(padding))
                }
            }
        }
    }
}