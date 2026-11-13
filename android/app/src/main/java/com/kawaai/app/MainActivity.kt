package com.kawaai.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            KawaAITheme {
                val viewModel: MainViewModel = hiltViewModel()
                val state by viewModel.state.collectAsState()

                LaunchedEffect(state.ready, state.language) {
                    if (state.ready) AppLocale.apply(state.language)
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

@Composable
private fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = KawaGreen)
    }
}
