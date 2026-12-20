package com.solverai.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.solverai.app.domain.model.DifficultyLevel
import com.solverai.app.domain.model.SolutionRecord
import com.solverai.app.domain.model.SolveMode
import com.solverai.app.domain.model.Subject

@Entity(tableName = "solutions")
data class SolutionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionText: String,
    val imageUri: String?,
    val subject: String,
    val level: String,
    val mode: String,
    val answerMarkdown: String,
    val isFavorite: Boolean,
    val createdAtMillis: Long
) {
    fun toDomain(): SolutionRecord = SolutionRecord(
        id = id,
        questionText = questionText,
        imageUri = imageUri,
        subject = Subject.fromName(subject),
        level = DifficultyLevel.fromName(level),
        mode = SolveMode.entries.firstOrNull { it.name == mode } ?: SolveMode.FULL,
        answerMarkdown = answerMarkdown,
        isFavorite = isFavorite,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(record: SolutionRecord): SolutionEntity = SolutionEntity(
            id = record.id,
            questionText = record.questionText,
            imageUri = record.imageUri,
            subject = record.subject.name,
            level = record.level.name,
            mode = record.mode.name,
            answerMarkdown = record.answerMarkdown,
            isFavorite = record.isFavorite,
            createdAtMillis = record.createdAtMillis
        )
    }
}
