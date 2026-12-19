package com.burixer85.minevera.navigation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.burixer85.minevera.detail.presentation.DetailRoute as DetailScreenRoute
import com.burixer85.minevera.done.presentation.DoneRoute as DoneScreenRoute
import com.burixer85.minevera.home.presentation.HomeRoute as HomeScreenRoute
import com.burixer85.minevera.reminders.presentation.ReminderBell
import com.burixer85.minevera.review.presentation.ReviewRoute as ReviewScreenRoute
import com.burixer85.minevera.scan.presentation.ScanRoute as ScanScreenRoute
import com.burixer85.minevera.share.presentation.ShareFridgeButton
import com.burixer85.minevera.shopping.presentation.ShoppingListButton
import com.burixer85.minevera.shopping.presentation.ShoppingListRoute as ShoppingListScreenRoute
import com.burixer85.minevera.voice.presentation.VoiceButton
import java.time.Clock

@Composable
fun AppNavHost(clock: Clock) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreenRoute(
                onOpenItem = { navController.navigate(DetailRoute(it)) },
                onScan = { navController.navigate(ScanRoute) },
                headerActions = {
                    ShareFridgeButton()
                    ShoppingListButton(onClick = { navController.navigate(ShoppingListRoute) })
                    Spacer(Modifier.size(8.dp))
                    ReminderBell()
                },
                voiceButton = { VoiceButton() },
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
        composable<ShoppingListRoute> {
            ShoppingListScreenRoute(onBack = { navController.popBackStack() })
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
