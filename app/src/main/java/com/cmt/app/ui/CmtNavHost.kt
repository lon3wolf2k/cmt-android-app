package com.cmt.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cmt.app.data.AppContainer
import com.cmt.app.ui.components.OfflineBanner
import com.cmt.app.ui.components.TorchController
import com.cmt.app.ui.components.TorchMode
import com.cmt.app.ui.components.rememberOnline
import com.cmt.app.ui.screens.EventScreen
import com.cmt.app.ui.screens.EventsScreen
import com.cmt.app.ui.screens.MapScreen
import com.cmt.app.ui.screens.RaceScreen
import com.cmt.app.ui.screens.SettingsScreen
import com.cmt.app.ui.screens.SosScreen

private object Routes {
    const val EVENTS = "events"
    const val SETTINGS = "settings"
    const val SOS = "sos?raceId={raceId}"
    const val EVENT = "event/{eventId}"
    const val RACE = "race/{eventId}/{raceId}"
    const val MAP = "map/{eventId}/{raceId}"
    /** [raceId]: the race being followed on the live map, if any. */
    fun sos(raceId: Long = 0L) = "sos?raceId=$raceId"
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

    val online = rememberOnline()

    // A flashing distress signal runs only while the app is on screen, so keep the screen on.
    val torchMode by TorchController.mode.collectAsStateWithLifecycle()
    val flashing = torchMode == TorchMode.SOS || torchMode == TorchMode.MOUNTAIN
    val view = LocalView.current
    DisposableEffect(flashing) {
        view.keepScreenOn = flashing
        onDispose { view.keepScreenOn = false }
    }
    val events by vm.events.collectAsStateWithLifecycle()

    // Without internet a thin strip sits above every screen; it takes the status
    // bar space, so the screens below must not add it again.
    Column(Modifier.fillMaxSize()) {
        if (!online) {
            OfflineBanner(events.lastSync, Modifier.windowInsetsPadding(WindowInsets.statusBars))
        }
        Box(if (!online) Modifier.weight(1f).consumeWindowInsets(WindowInsets.statusBars) else Modifier.weight(1f)) {
            AppNav(vm, nav, ids)
        }
    }
}

@Composable
private fun AppNav(
    vm: AppViewModel,
    nav: androidx.navigation.NavHostController,
    ids: List<androidx.navigation.NamedNavArgument>,
) {
    NavHost(navController = nav, startDestination = Routes.EVENTS) {
        composable(Routes.EVENTS) {
            EventsScreen(
                vm = vm,
                onOpenEvent = { nav.navigate(Routes.event(it)) },
                onOpenRace = { eventId, raceId -> nav.navigate(Routes.race(eventId, raceId)) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onOpenSos = { nav.navigate(Routes.sos()) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(vm = vm, onBack = { nav.popBackStack() })
        }
        composable(
            Routes.SOS,
            arguments = listOf(navArgument("raceId") { type = NavType.LongType; defaultValue = 0L }),
        ) { entry ->
            SosScreen(vm = vm, followedRaceId = entry.arguments?.getLong("raceId")?.takeIf { it > 0 }, onBack = { nav.popBackStack() })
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
            MapScreen(
                vm = vm,
                eventId = eventId,
                raceId = raceId,
                onBack = { nav.popBackStack() },
                onOpenSos = { nav.navigate(Routes.sos(raceId)) },
            )
        }
    }
}
