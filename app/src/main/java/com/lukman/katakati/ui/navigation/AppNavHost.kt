package com.lukman.katakati.ui.navigation

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lukman.katakati.ui.about.AboutScreen
import com.lukman.katakati.ui.game.GameScreen
import com.lukman.katakati.ui.history.HistoryScreen
import com.lukman.katakati.ui.menu.MainMenuScreen
import com.lukman.katakati.ui.mode.GameMode
import com.lukman.katakati.ui.mode.ModeSelectionScreen
import com.lukman.katakati.ui.online.HostLobbyScreen
import com.lukman.katakati.ui.online.JoinLobbyScreen
import com.lukman.katakati.ui.online.OnlineHomeScreen
import com.lukman.katakati.ui.settings.SettingsScreen
import com.lukman.katakati.ui.setup.PlayerSelectionScreen
import com.lukman.katakati.ui.setup.PlayerSetupScreen
import com.lukman.katakati.ui.splash.SplashScreen
import com.lukman.katakati.ui.stats.PlayerProfileScreen
import com.lukman.katakati.ui.stats.ScoreboardScreen

object Routes {
    const val SPLASH = "splash"
    const val MENU = "menu"
    const val MODE = "mode?count={count}"
    const val SELECT = "select/{mode}"
    const val SETUP = "setup/{mode}/{count}"
    const val GAME = "game"
    const val ONLINE = "online"
    const val ONLINE_HOST = "online/host"
    const val ONLINE_JOIN = "online/join"
    const val ONLINE_GAME = "online/game"
    const val HISTORY = "history"
    const val SCOREBOARD = "scoreboard"
    const val PROFILE = "profile/{name}"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun mode(count: Int? = null) = if (count == null) "mode" else "mode?count=$count"
    fun select(mode: GameMode) = "select/${mode.name}"
    fun setup(mode: GameMode, count: Int) = "setup/${mode.name}/$count"
    fun profile(name: String) = "profile/${Uri.encode(name)}"
}

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    fun back() {
        navController.popBackStack()
    }

    fun toMenu() {
        if (!navController.popBackStack(Routes.MENU, inclusive = false)) {
            navController.navigate(Routes.MENU)
        }
    }

    fun openTable(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.MENU)
            launchSingleTop = true
        }
    }

    fun chooseMode(mode: GameMode, presetCount: Int?) {
        when (mode) {
            GameMode.ONLINE -> navController.navigate(Routes.ONLINE)
            GameMode.COMPUTER, GameMode.FRIENDS ->
                if (presetCount != null) navController.navigate(Routes.setup(mode, presetCount)) else navController.navigate(Routes.select(mode))
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        enterTransition = { fadeIn(tween(220)) },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(180)) },
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(onFinished = {
                navController.navigate(Routes.MENU) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                }
            })
        }
        composable(Routes.MENU) {
            MainMenuScreen(
                onResume = { openTable(Routes.GAME) },
                onNewGame = { navController.navigate(Routes.mode()) },
                onQuickStart = { count -> navController.navigate(Routes.mode(count)) },
                onHistory = { navController.navigate(Routes.HISTORY) },
                onScoreboard = { navController.navigate(Routes.SCOREBOARD) },
                onSettings = { navController.navigate(Routes.SETTINGS) },
                onAbout = { navController.navigate(Routes.ABOUT) },
            )
        }
        composable(
            route = Routes.MODE,
            arguments = listOf(navArgument("count") { type = NavType.IntType; defaultValue = -1 }),
        ) { entry ->
            val count = entry.arguments?.getInt("count") ?: -1
            val preset = if (count in 2..4) count else null
            ModeSelectionScreen(
                presetCount = preset,
                onBack = ::back,
                onSelect = { mode -> chooseMode(mode, preset) },
            )
        }
        composable(
            route = Routes.SELECT,
            arguments = listOf(navArgument("mode") { type = NavType.StringType }),
        ) { entry ->
            val mode = parseMode(entry.arguments?.getString("mode"))
            PlayerSelectionScreen(
                mode = mode,
                onBack = ::back,
                onSelect = { count -> navController.navigate(Routes.setup(mode, count)) },
            )
        }
        composable(
            route = Routes.SETUP,
            arguments = listOf(
                navArgument("mode") { type = NavType.StringType },
                navArgument("count") { type = NavType.IntType },
            ),
        ) { entry ->
            val mode = parseMode(entry.arguments?.getString("mode"))
            val count = (entry.arguments?.getInt("count") ?: 2).coerceIn(2, 4)
            PlayerSetupScreen(mode = mode, playerCount = count, onBack = ::back, onStarted = { openTable(Routes.GAME) })
        }
        composable(Routes.GAME) {
            GameScreen(
                online = false,
                onExitToMenu = ::toMenu,
                onNewGame = { navController.navigate(Routes.mode()) { popUpTo(Routes.MENU) } },
            )
        }
        composable(Routes.ONLINE) {
            OnlineHomeScreen(
                onBack = ::back,
                onHost = { navController.navigate(Routes.ONLINE_HOST) },
                onJoin = { navController.navigate(Routes.ONLINE_JOIN) },
            )
        }
        composable(Routes.ONLINE_HOST) {
            HostLobbyScreen(onBack = ::back, onStarted = { openTable(Routes.ONLINE_GAME) })
        }
        composable(Routes.ONLINE_JOIN) {
            JoinLobbyScreen(onBack = ::back, onStarted = { openTable(Routes.ONLINE_GAME) })
        }
        composable(Routes.ONLINE_GAME) {
            GameScreen(
                online = true,
                onExitToMenu = ::toMenu,
                onNewGame = { navController.navigate(Routes.mode()) { popUpTo(Routes.MENU) } },
            )
        }
        composable(Routes.HISTORY) {
            HistoryScreen(onBack = ::back, onOpenProfile = { name -> navController.navigate(Routes.profile(name)) })
        }
        composable(Routes.SCOREBOARD) {
            ScoreboardScreen(onBack = ::back, onOpenProfile = { name -> navController.navigate(Routes.profile(name)) })
        }
        composable(
            route = Routes.PROFILE,
            arguments = listOf(navArgument("name") { type = NavType.StringType }),
        ) { entry ->
            val name = entry.arguments?.getString("name").orEmpty()
            PlayerProfileScreen(name = name, onBack = ::back)
        }
        composable(Routes.SETTINGS) { SettingsScreen(onBack = ::back) }
        composable(Routes.ABOUT) { AboutScreen(onBack = ::back) }
    }
}

private fun parseMode(value: String?): GameMode =
    GameMode.entries.firstOrNull { it.name == value } ?: GameMode.FRIENDS
