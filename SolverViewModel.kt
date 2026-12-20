package com.solverai.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.solverai.app.data.local.AppSettings
import com.solverai.app.data.local.SettingsDataStore
import com.solverai.app.data.repository.SolverRepository
import com.solverai.app.domain.model.DifficultyLevel
import com.solverai.app.domain.model.SolutionRecord
import com.solverai.app.domain.model.SolveMode
import com.solverai.app.domain.model.Subject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SolveUiState(
    val questionText: String = "",
    val selectedImageUri: Uri? = null,
    val selectedSubject: Subject = Subject.AUTO,
    val selectedLevel: DifficultyLevel = DifficultyLevel.SCHOOL,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val currentSolution: SolutionRecord? = null
)

class SolverViewModel(
    private val repository: SolverRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _solveState = MutableStateFlow(SolveUiState())
    val solveState: StateFlow<SolveUiState> = _solveState.asStateFlow()

    val history: StateFlow<List<SolutionRecord>> = repository.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settingsState: StateFlow<AppSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun onQuestionChange(text: String) {
        _solveState.update { it.copy(questionText = text, errorMessage = null) }
    }

    fun appendSymbol(symbol: String) {
        _solveState.update { it.copy(questionText = it.questionText + symbol) }
    }

    fun onImageSelected(uri: Uri?) {
        _solveState.update { it.copy(selectedImageUri = uri, errorMessage = null) }
    }

    fun onSubjectSelected(subject: Subject) {
        _solveState.update { it.copy(selectedSubject = subject) }
    }

    fun onLevelSelected(level: DifficultyLevel) {
        _solveState.update { it.copy(selectedLevel = level) }
    }

    fun clearError() {
        _solveState.update { it.copy(errorMessage = null) }
    }

    fun solve(mode: SolveMode, onSolved: (Long) -> Unit) {
        val state = _solveState.value
        if (state.isLoading) return
        viewModelScope.launch {
            _solveState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.solve(
                questionText = state.questionText,
                imageUri = state.selectedImageUri,
                subject = state.selectedSubject,
                level = state.selectedLevel,
                mode = mode
            )
            result.onSuccess { record ->
                _solveState.update { it.copy(isLoading = false, currentSolution = record) }
                onSolved(record.id)
            }.onFailure { err ->
                _solveState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Не удалось решить задачу."
                    )
                }
            }
        }
    }

    fun explainSimpler(record: SolutionRecord, onSolved: (Long) -> Unit) {
        if (_solveState.value.isLoading) return
        viewModelScope.launch {
            _solveState.update { it.copy(isLoading = true, errorMessage = null) }
            val uri = record.imageUri?.let(Uri::parse)
            val result = repository.solve(
                questionText = record.questionText,
                imageUri = uri,
                subject = record.subject,
                level = record.level,
                mode = SolveMode.SIMPLE,
                previousAnswer = record.answerMarkdown
            )
            result.onSuccess { simplified ->
                _solveState.update { it.copy(isLoading = false, currentSolution = simplified) }
                onSolved(simplified.id)
            }.onFailure { err ->
                _solveState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Не удалось упростить объяснение."
                    )
                }
            }
        }
    }

    fun openRecord(record: SolutionRecord) {
        _solveState.update { it.copy(currentSolution = record) }
    }

    fun loadRecordById(id: Long) {
        viewModelScope.launch {
            val found = repository.getSolution(id)
            if (found != null) {
                _solveState.update { it.copy(currentSolution = found) }
            }
        }
    }

    fun toggleFavorite(record: SolutionRecord) {
        viewModelScope.launch {
            val next = !record.isFavorite
            repository.toggleFavorite(record.id, next)
            _solveState.update { state ->
                if (state.currentSolution?.id == record.id) {
                    state.copy(currentSolution = state.currentSolution.copy(isFavorite = next))
                } else state
            }
        }
    }

    fun deleteRecord(record: SolutionRecord) {
        viewModelScope.launch { repository.delete(record) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun saveSettings(settings: AppSettings) {
        viewModelScope.launch { settingsDataStore.save(settings) }
    }
}

class SolverViewModelFactory(
    private val repository: SolverRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SolverViewModel(repository, settingsDataStore) as T
    }
}
