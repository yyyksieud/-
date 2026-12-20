package com.solverai.app.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.solverai.app.ui.components.FormattedSolutionView
import com.solverai.app.ui.viewmodel.SolverViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolutionDetailScreen(
    recordId: Long,
    viewModel: SolverViewModel,
    onBack: () -> Unit,
    onOpenSimplified: (Long) -> Unit
) {
    val state by viewModel.solveState.collectAsState()
    val settings by viewModel.settingsState.collectAsState()

    LaunchedEffect(recordId) {
        if (state.currentSolution?.id != recordId) {
            viewModel.loadRecordById(recordId)
        }
    }

    val record = state.currentSolution

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(record?.subject?.displayName ?: "Решение") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (record != null) {
                        IconButton(onClick = { viewModel.toggleFavorite(record) }) {
                            Icon(
                                imageVector = if (record.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "В избранное"
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (record == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text("Загрузка решения...")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text(record.level.displayName) })
                AssistChip(onClick = {}, label = { Text(record.mode.displayName) })
            }

            Text(
                text = record.questionText,
                style = MaterialTheme.typography.titleMedium
            )

            FormattedSolutionView(
                markdown = record.answerMarkdown,
                fontScale = settings.fontScale
            )

            state.errorMessage?.let { err ->
                Text(text = err, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { viewModel.explainSimpler(record, onOpenSimplified) },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.size(8.dp))
                    Text("Упрощаю...")
                } else {
                    Icon(Icons.Default.Psychology, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Объясни проще")
                }
            }
        }
    }
}
