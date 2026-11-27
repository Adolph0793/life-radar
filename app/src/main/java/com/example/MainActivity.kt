package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.di.AppContainer
import com.example.ui.LifeRadarViewModel
import com.example.ui.navigation.LifeRadarApp
import com.example.ui.theme.LifeRadarTheme

class MainActivity : ComponentActivity() {

    private lateinit var appContainer: AppContainer
    private lateinit var viewModel: LifeRadarViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        appContainer = AppContainer(applicationContext)
        val factory = LifeRadarViewModel.Factory(
            repository = appContainer.repository,
            preferencesRepository = appContainer.preferencesRepository,
            assistantService = appContainer.assistantService
        )
        viewModel = ViewModelProvider(this, factory)[LifeRadarViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            LifeRadarTheme(themeMode = uiState.preferences.themeMode) {
                LifeRadarApp(viewModel = viewModel)
            }
        }
    }
}
