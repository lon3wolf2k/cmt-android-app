package com.cmt.app.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cmt.app.data.AppContainer
import com.cmt.app.ui.screens.EventScreen
import com.cmt.app.ui.screens.EventsScreen
import com.cmt.app.ui.screens.MapScreen
import com.cmt.app.ui.screens.RaceScreen
import com.cmt.app.ui.screens.SettingsScreen
import com.cmt.app.ui.screens.SosScreen

private object Routes {
    const val EVENTS = "events"
    const val SETTINGS = "settings"
    const val SOS = "sos"
    const val EVENT = "event/{eventId}"
    const val RACE = "race/{eventId}/{raceId}"
    const val MAP = "map/{eventId}/{raceId}"
    fun event(id: Long) = "event/$id"
    fun race(eventId: Long, raceId: Long) = "race/$eventId/$raceId"
    fun map(eventId: Long, raceId: Long) = "map/$eventId/$raceId"
}

@Composable
fun CmtNavHost(container: AppContainer) {
    val vm: AppViewModel = viewModel(factory = AppViewModel.Factory(container))
    val nav = rememberNavController()
    // Sync when the app opens and each time it comes back to the foreground.
    LifecycleEventEffect(Lifecycle.Event.ON_START) { vm.refreshOnForeground() }
    val ids = listOf(
        navArgument("eventId") { type = NavType.LongType },
        navArgument("raceId") { type = NavType.LongType },
    )

    NavHost(navController = nav, startDestination = Routes.EVENTS) {
        composable(Routes.EVENTS) {
            EventsScreen(
                vm = vm,
                onOpenEvent = { nav.navigate(Routes.event(it)) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onOpenSos = { nav.navigate(Routes.SOS) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(vm = vm, onBack = { nav.popBackStack() })
        }
        composable(Routes.SOS) {
            SosScreen(vm = vm, onBack = { nav.popBackStack() })
        }
        composable(Routes.EVENT, arguments = ids.take(1)) { entry ->
            val eventId = entry.arguments?.getLong("eventId") ?: 0L
            EventScreen(
                vm = vm,
                eventId = eventId,
                onBack = { nav.popBackStack() },
                onOpenRace = { raceId -> nav.navigate(Routes.race(eventId, raceId)) },
            )
        }
        composable(Routes.RACE, arguments = ids) { entry ->
            val eventId = entry.arguments?.getLong("eventId") ?: 0L
            val raceId = entry.arguments?.getLong("raceId") ?: 0L
            RaceScreen(
                vm = vm,
                eventId = eventId,
                raceId = raceId,
                onBack = { nav.popBackStack() },
                onOpenMap = { nav.navigate(Routes.map(eventId, raceId)) },
            )
        }
        composable(Routes.MAP, arguments = ids) { entry ->
            val eventId = entry.arguments?.getLong("eventId") ?: 0L
            val raceId = entry.arguments?.getLong("raceId") ?: 0L
            MapScreen(vm = vm, eventId = eventId, raceId = raceId, onBack = { nav.popBackStack() })
        }
    }
}
