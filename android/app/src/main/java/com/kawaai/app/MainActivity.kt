package com.kawaai.app

import android.os.Bundle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.rememberNavController
import com.kawaai.app.core.FarmContextState
import com.kawaai.app.core.LocalFarmContext
import com.kawaai.app.core.i18n.AppLocale
import com.kawaai.app.navigation.KawaNavGraph
import com.kawaai.app.ui.MainViewModel
import com.kawaai.app.ui.theme.KawaAITheme
import com.kawaai.app.ui.theme.KawaGreen
import com.kawaai.app.ui.theme.ScreenBg
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val requestNotifications = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { /* farmer's choice is respected; alerts are skipped if denied */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.POST_NOTIFICATIONS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val state by viewModel.state.collectAsState()
            val darkTheme = state.farm.darkMode

            // Language is applied by providing a localized context to Compose rather than by
            // recreating the activity, so changing language updates the screen in place.
            val baseContext = LocalContext.current
            val localizedContext = remember(baseContext, state.language) {
                AppLocale.localizedContext(baseContext, state.language)
            }

            // The localized context replaces the Activity's context in Compose, so the Activity's
            // result handler (used by the camera and gallery launchers) must be passed on explicitly.
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalActivityResultRegistryOwner provides this@MainActivity,
            ) {
                KawaAITheme(darkTheme = darkTheme) {
                    LaunchedEffect(darkTheme) {
                        WindowCompat.getInsetsController(window, window.decorView).apply {
                            isAppearanceLightStatusBars = !darkTheme
                            isAppearanceLightNavigationBars = !darkTheme
                        }
                    }

                    val lifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshWeather()
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                    }

                    val farmState = remember { FarmContextState() }
                    LaunchedEffect(state.farm) {
                        farmState.context = state.farm
                    }

                    Surface(modifier = Modifier.fillMaxSize(), color = ScreenBg) {
                        CompositionLocalProvider(LocalFarmContext provides farmState) {
                            if (state.ready) {
                                val navController = rememberNavController()
                                KawaNavGraph(
                                    navController = navController,
                                    viewModel = viewModel,
                                    state = state,
                                )
                            } else {
                                LoadingScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = KawaGreen)
    }
}
