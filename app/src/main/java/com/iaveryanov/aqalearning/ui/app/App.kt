package com.iaveryanov.aqalearning.ui.app

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.iaveryanov.aqalearning.ui.navigation.AqaBottomBar
import com.iaveryanov.aqalearning.ui.navigation.AqaNavHost
import com.iaveryanov.aqalearning.ui.theme.AqaLearningTheme

@Composable
fun App() {
    AqaLearningTheme {
        val navController = rememberNavController()

        Scaffold(
            bottomBar = { AqaBottomBar(navController = navController) },
        ) { innerPadding ->
            AqaNavHost(
                navController = navController,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

