package com.solverai.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.solverai.app.data.local.AppSettings
import com.solverai.app.domain.model.ThemeMode
import com.solverai.app.ui.viewmodel.SolverViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: SolverViewModel) {
    val current by viewModel.settingsState.collectAsState()

    var apiKey by remember { mutableStateOf(current.apiKey) }
    var baseUrl by remember { mutableStateOf(current.baseUrl) }
    var modelName by remember { mutableStateOf(current.modelName) }
    var themeMode by remember { mutableStateOf(current.themeMode) }
    var fontScale by remember { mutableFloatStateOf(current.fontScale) }
    var savedBanner by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(current) {
        apiKey = current.apiKey
        baseUrl = current.baseUrl
        modelName = current.modelName
        themeMode = current.themeMode
        fontScale = current.fontScale
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Настройки",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = apiKey,
            onValueChange = {
                apiKey = it
                savedBanner = false
            },
            label = { Text("Gemini API Key") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = modelName,
            onValueChange = {
                modelName = it
                savedBanner = false
            },
            label = { Text("Модель AI") },
            placeholder = { Text(AppSettings.DEFAULT_MODEL) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = baseUrl,
            onValueChange = {
                baseUrl = it
                savedBanner = false
            },
            label = { Text("URL сервера (или прокси)") },
            placeholder = { Text(AppSettings.DEFAULT_BASE_URL) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(text = "Тема оформления", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = themeMode == mode,
                    onClick = {
                        themeMode = mode
                        savedBanner = false
                    },
                    label = { Text(mode.displayName) }
                )
            }
        }

        Text(
            text = "Размер шрифта решений: ${(fontScale * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge
        )
        Slider(
            value = fontScale,
            onValueChange = {
                fontScale = it
                savedBanner = false
            },
            valueRange = 0.85f..1.35f
        )

        Button(
            onClick = {
                viewModel.saveSettings(
                    AppSettings(
                        apiKey = apiKey,
                        baseUrl = baseUrl,
                        modelName = modelName,
                        themeMode = themeMode,
                        fontScale = fontScale
                    )
                )
                savedBanner = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Сохранить настройки")
        }

        if (savedBanner) {
            Text(
                text = "Настройки сохранены.",
                color = MaterialTheme.colorScheme.primary
            )
        }

        OutlinedButton(
            onClick = { confirmClear = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Очистить историю решений")
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Очистить историю?") },
            text = { Text("Все сохранённые решения будут удалены с устройства.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearHistory()
                    confirmClear = false
                }) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}
