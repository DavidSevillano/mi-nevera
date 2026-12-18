package com.burixer85.minevera.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.burixer85.minevera.home.presentation.HomeRoute as HomeScreenRoute

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreenRoute(
                onOpenItem = { navController.navigate(DetailRoute(it)) },
                onScan = { navController.navigate(ScanRoute) },
            )
        }
        composable<DetailRoute> { Placeholder("Detalle") }
        composable<ScanRoute> { Placeholder("Escanear") }
        composable<ReviewRoute> { Placeholder("Revisar") }
        composable<DoneRoute> { Placeholder("Listo") }
    }
}

@Composable
private fun Placeholder(name: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(name) }
}
