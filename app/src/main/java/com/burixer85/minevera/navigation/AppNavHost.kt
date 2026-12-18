package com.burixer85.minevera.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.burixer85.minevera.detail.presentation.DetailRoute as DetailScreenRoute
import com.burixer85.minevera.done.presentation.DoneRoute as DoneScreenRoute
import com.burixer85.minevera.home.presentation.HomeRoute as HomeScreenRoute
import com.burixer85.minevera.reminders.presentation.ReminderBell
import com.burixer85.minevera.review.presentation.ReviewRoute as ReviewScreenRoute
import com.burixer85.minevera.scan.presentation.ScanRoute as ScanScreenRoute
import java.time.Clock

@Composable
fun AppNavHost(clock: Clock) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreenRoute(
                onOpenItem = { navController.navigate(DetailRoute(it)) },
                onScan = { navController.navigate(ScanRoute) },
                headerActions = { ReminderBell() },
            )
        }
        composable<DetailRoute> {
            DetailScreenRoute(onClose = { navController.popBackStack() }, clock = clock)
        }
        composable<ScanRoute> {
            ScanScreenRoute(
                onClose = { navController.popBackStack() },
                onReview = { navController.navigate(ReviewRoute) },
                clock = clock,
            )
        }
        composable<ReviewRoute> {
            ReviewScreenRoute(
                onBack = { navController.popBackStack() },
                onSaved = {
                    navController.navigate(DoneRoute) { popUpTo(HomeRoute) }
                },
            )
        }
        composable<DoneRoute> {
            DoneScreenRoute(
                onHome = {
                    navController.navigate(HomeRoute) { popUpTo<HomeRoute> { inclusive = true } }
                },
            )
        }
    }
}
