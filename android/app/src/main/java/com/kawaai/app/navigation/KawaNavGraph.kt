package com.kawaai.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.kawaai.app.ui.MainUiState
import com.kawaai.app.ui.MainViewModel
import com.kawaai.app.ui.screens.auth.LoginScreen
import com.kawaai.app.ui.screens.auth.RegisterScreen
import com.kawaai.app.ui.screens.diagnosis.DiagnosisResultScreen
import com.kawaai.app.ui.screens.help.HelpScreen
import com.kawaai.app.ui.screens.history.HistoryScreen
import com.kawaai.app.ui.screens.home.HomeScreen
import com.kawaai.app.ui.screens.landing.LandingScreen
import com.kawaai.app.ui.screens.more.MoreScreen
import com.kawaai.app.ui.screens.offline.OfflineDataScreen
import com.kawaai.app.ui.screens.profile.ProfileScreen
import com.kawaai.app.ui.screens.scan.ScanEntryScreen
import com.kawaai.app.ui.screens.weather.WeatherScreen

object Routes {
    const val LANDING = "landing"
    const val REGISTER = "register"
    const val LOGIN = "login"
    const val HOME = "home"
    const val SCAN = "scan"
    const val DIAGNOSIS = "diagnosis/{id}"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val WEATHER = "weather"
    const val MORE = "more"
    const val OFFLINE_DATA = "offline_data"
    const val HELP = "help"

    fun diagnosis(id: String) = "diagnosis/$id"
}

@Composable
fun KawaNavGraph(
    navController: NavHostController,
    viewModel: MainViewModel,
    state: MainUiState,
) {
    val navigateBottom: (String) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
            popUpTo(Routes.HOME) { saveState = true }
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (state.isLoggedIn) Routes.HOME else Routes.LANDING,
    ) {
        composable(Routes.LANDING) {
            LandingScreen(
                onGetStarted = { navController.navigate(Routes.REGISTER) },
                onLogin = { navController.navigate(Routes.LOGIN) },
                showLanguageSheet = !state.languageChosen,
                currentLanguage = state.language,
                onLanguageSelected = viewModel::setLanguage,
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                viewModel = viewModel,
                onSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LANDING) { inclusive = true }
                    }
                },
                onLogin = { navController.navigate(Routes.LOGIN) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                viewModel = viewModel,
                onSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LANDING) { inclusive = true }
                    }
                },
                onRegister = { navController.navigate(Routes.REGISTER) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                farmContext = state.farm,
                latestScan = state.latestScan,
                onScan = { navigateBottom(Routes.SCAN) },
                onWeather = { navigateBottom(Routes.WEATHER) },
                onNavigate = navigateBottom,
                onViewDiagnosis = { id -> navController.navigate(Routes.diagnosis(id)) },
                onViewHistory = { navController.navigate(Routes.HISTORY) },
            )
        }

        composable(Routes.SCAN) {
            ScanEntryScreen(
                viewModel = viewModel,
                onScanComplete = { id ->
                    navController.navigate(Routes.diagnosis(id)) {
                        popUpTo(Routes.SCAN) { inclusive = true }
                    }
                },
                onNavigate = navigateBottom,
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            Routes.DIAGNOSIS,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entry ->
            DiagnosisResultScreen(
                scanId = entry.arguments?.getString("id").orEmpty(),
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onViewHistory = { navController.navigate(Routes.HISTORY) },
            )
        }

        composable(Routes.HISTORY) {
            HistoryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenScan = { id -> navController.navigate(Routes.diagnosis(id)) },
            )
        }

        composable(Routes.PROFILE) {
            ProfileScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.WEATHER) {
            WeatherScreen(
                farmContext = state.farm,
                weather = state.weather,
                loading = state.weatherLoading,
                error = state.weatherError,
                onRefresh = viewModel::refreshWeather,
                onNavigate = navigateBottom,
            )
        }

        composable(Routes.MORE) {
            MoreScreen(
                farmContext = state.farm,
                onNavigate = navigateBottom,
                onEditProfile = { navController.navigate(Routes.PROFILE) },
                onHistory = { navController.navigate(Routes.HISTORY) },
                onOfflineData = { navController.navigate(Routes.OFFLINE_DATA) },
                onHelp = { navController.navigate(Routes.HELP) },
                onCropStageChange = viewModel::setCropStage,
                onAlertsChange = viewModel::setAlertsEnabled,
                onLanguageSelected = viewModel::setLanguage,
                onDarkModeChange = viewModel::setDarkMode,
                onLogOut = {
                    viewModel.logout()
                    navController.navigate(Routes.LANDING) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.OFFLINE_DATA) {
            OfflineDataScreen(
                viewModel = viewModel,
                weather = state.weather,
                onBack = { navController.popBackStack() },
                onHistory = { navController.navigate(Routes.HISTORY) },
            )
        }

        composable(Routes.HELP) {
            HelpScreen(onBack = { navController.popBackStack() })
        }
    }
}
