package com.solverai.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.solverai.app.domain.model.DifficultyLevel
import com.solverai.app.domain.model.SolveMode
import com.solverai.app.domain.model.Subject
import com.solverai.app.ui.viewmodel.SolverViewModel

private val QUICK_SYMBOLS = listOf("²", "³", "√(", "π", "α", "Δ", "≤", "≥", "≠", "·", "/", "→", "∫", "∑")

@Composable
fun SolveScreen(
    viewModel: SolverViewModel,
    onOpenCamera: () -> Unit,
    onSolved: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.solveState.collectAsState()
    val settings by viewModel.settingsState.collectAsState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.onImageSelected(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "SolverAI",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Сфотографируйте задачу или введите условие текстом",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (settings.apiKey.isBlank()) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Для решений добавьте API-ключ",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenSettings) {
                        Text("Открыть")
                    }
                }
            }
        }

        // Выбор предмета
        Text(text = "Предмет", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Subject.entries.forEach { subject ->
                FilterChip(
                    selected = state.selectedSubject == subject,
                    onClick = { viewModel.onSubjectSelected(subject) },
                    label = { Text(subject.shortLabel) }
                )
            }
        }

        // Выбор уровня
        Text(text = "Уровень", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DifficultyLevel.entries.forEach { level ->
                FilterChip(
                    selected = state.selectedLevel == level,
                    onClick = { viewModel.onLevelSelected(level) },
                    label = { Text(level.displayName) }
                )
            }
        }

        // Поле ввода
        OutlinedTextField(
            value = state.questionText,
            onValueChange = viewModel::onQuestionChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            label = { Text("Условие задачи") },
            placeholder = { Text("Например: Найдите ускорение тела массой 2 кг под действием силы 10 Н...") }
        )

        // Панель символов
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QUICK_SYMBOLS.forEach { symbol ->
                AssistChip(
                    onClick = { viewModel.appendSymbol(symbol) },
                    label = { Text(symbol) }
                )
            }
        }

        // Кнопки камеры и галереи
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenCamera,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Камера")
            }
            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Галерея")
            }
        }

        // Превью фото
        state.selectedImageUri?.let { uri ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = "Фото задачи",
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Text(
                        text = "Фото прикреплено",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.onImageSelected(null) }) {
                        Icon(Icons.Default.Close, contentDescription = "Убрать фото")
                    }
                }
            }
        }

        state.errorMessage?.let { error ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Кнопки решения
        Button(
            onClick = { viewModel.solve(SolveMode.ANSWER_ONLY, onSolved) },
            enabled = !state.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.size(10.dp))
                Text("Ищу ответ...")
            } else {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Только ответ")
            }
        }

        OutlinedButton(
            onClick = { viewModel.solve(SolveMode.FULL, onSolved) },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Решить по шагам")
        }

        OutlinedButton(
            onClick = { viewModel.solve(SolveMode.HINT, onSolved) },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Lightbulb, contentDescription = null)
            Spacer(Modifier.size(6.dp))
            Text("Дать только подсказку")
        }
    }
}
