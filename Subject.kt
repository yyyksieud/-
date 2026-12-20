package com.solverai.app.domain.model

enum class Subject(val displayName: String, val shortLabel: String) {
    AUTO("Автоопределение", "Авто"),
    MATH("Математика", "Матем."),
    PHYSICS("Физика", "Физика"),
    CHEMISTRY("Химия", "Химия"),
    CS("Информатика", "Инф."),
    RUSSIAN("Русский язык", "Русский"),
    ENGLISH("Английский язык", "Англ."),
    BIOLOGY("Биология", "Биол."),
    HISTORY("История", "История"),
    OTHER("Другой предмет", "Другое");

    companion object {
        fun fromName(value: String): Subject =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName == value }
                ?: AUTO
    }
}

enum class DifficultyLevel(val displayName: String) {
    SCHOOL("Школа (5–9 класс)"),
    OGE_EGE("ОГЭ / ЕГЭ"),
    HIGH_SCHOOL("Старшие классы (10–11)"),
    UNIVERSITY("Вуз / Олимпиады");

    companion object {
        fun fromName(value: String): DifficultyLevel =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SCHOOL
    }
}

enum class SolveMode(val displayName: String) {
    ANSWER_ONLY("Только ответ"),
    FULL("Полное решение"),
    HINT("Только подсказка"),
    SIMPLE("Объяснить проще")
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная");

    companion object {
        fun fromName(value: String): ThemeMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
    }
}
