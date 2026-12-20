package com.solverai.app.domain.model

data class SolutionRecord(
    val id: Long = 0,
    val questionText: String,
    val imageUri: String? = null,
    val subject: Subject,
    val level: DifficultyLevel,
    val mode: SolveMode,
    val answerMarkdown: String,
    val isFavorite: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
