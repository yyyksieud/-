package com.solverai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solverai.app.ui.navigation.SolverNavigation
import com.solverai.app.ui.theme.SolverAITheme
import com.solverai.app.ui.viewmodel.SolverViewModel
import com.solverai.app.ui.viewmodel.SolverViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as SolverApp
        setContent {
            val viewModel: SolverViewModel = viewModel(
                factory = SolverViewModelFactory(app.repository, app.settings)
            )
            val settingsState by viewModel.settingsState.collectAsState()

            SolverAITheme(themeMode = settingsState.themeMode) {
                SolverNavigation(viewModel = viewModel)
            }
        }
    }
}
