package com.solverai.app.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import com.solverai.app.data.local.SettingsDataStore
import com.solverai.app.data.local.SolutionDao
import com.solverai.app.data.local.SolutionEntity
import com.solverai.app.data.remote.ContentDto
import com.solverai.app.data.remote.GeminiApiService
import com.solverai.app.data.remote.GenerateContentRequest
import com.solverai.app.data.remote.InlineDataDto
import com.solverai.app.data.remote.PartDto
import com.solverai.app.domain.model.DifficultyLevel
import com.solverai.app.domain.model.SolutionRecord
import com.solverai.app.domain.model.SolveMode
import com.solverai.app.domain.model.Subject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

class SolverRepository(
    private val context: Context,
    private val dao: SolutionDao,
    private val settings: SettingsDataStore,
    private val apiFactory: (String) -> GeminiApiService
) {
    fun observeHistory(): Flow<List<SolutionRecord>> =
        dao.observeAll().map { list -> list.map(SolutionEntity::toDomain) }

    suspend fun getSolution(id: Long): SolutionRecord? =
        dao.getById(id)?.toDomain()

    suspend fun toggleFavorite(id: Long, favorite: Boolean) {
        dao.setFavorite(id, favorite)
    }

    suspend fun delete(record: SolutionRecord) {
        dao.delete(SolutionEntity.fromDomain(record))
    }

    suspend fun clearHistory() {
        dao.clearAll()
    }

    suspend fun solve(
        questionText: String,
        imageUri: Uri?,
        subject: Subject,
        level: DifficultyLevel,
        mode: SolveMode,
        previousAnswer: String? = null
    ): Result<SolutionRecord> = withContext(Dispatchers.IO) {
        runCatching {
            val currentSettings = settings.settingsFlow.first()
            require(currentSettings.apiKey.isNotBlank()) {
                "Укажите Gemini API-ключ в разделе «Настройки»."
            }
            require(questionText.isNotBlank() || imageUri != null) {
                "Введите условие задачи или прикрепите фото."
            }

            val parts = mutableListOf<PartDto>()
            val promptText = buildUserPrompt(questionText, subject, level, mode, previousAnswer)
            parts.add(PartDto(text = promptText))

            if (imageUri != null) {
                val (base64, mimeType) = encodeImage(imageUri)
                parts.add(PartDto(inlineData = InlineDataDto(mimeType = mimeType, data = base64)))
            }

            val sysPrompt = if (mode == SolveMode.ANSWER_ONLY) {
                "Ты отвечаешь максимально кратко. Выдавай ТОЛЬКО конечный правильный ответ на русском языке, без заголовков, пояснений и лишних слов."
            } else {
                SYSTEM_INSTRUCTION
            }
            val request = GenerateContentRequest(
                systemInstruction = ContentDto(parts = listOf(PartDto(text = sysPrompt))),
                contents = listOf(ContentDto(role = "user", parts = parts))
            )

            val cleanModel = sanitizeModelName(currentSettings.modelName)
            val modelsToTry = listOf(cleanModel, "gemini-3.5-flash-lite", "gemini-3.5-flash", "gemini-2.5-flash").distinct()
            val api = apiFactory(currentSettings.baseUrl)

            var lastError: Throwable? = null
            var text = ""
            for (tryModel in modelsToTry) {
                try {
                    val response = api.generateContent(
                        model = tryModel,
                        apiKey = currentSettings.apiKey,
                        body = request
                    )
                    if (response.error != null) {
                        val rawMsg = response.error.message.orEmpty()
                        lastError = IllegalStateException(translateError(rawMsg, response.error.code))
                        if (shouldFallback(rawMsg, response.error.code)) continue
                        throw lastError!!
                    }
                    text = response.candidates
                        .firstOrNull()
                        ?.content
                        ?.parts
                        ?.mapNotNull { it.text }
                        ?.joinToString("\n")
                        ?.trim()
                        .orEmpty()
                    if (text.isNotBlank()) break
                    lastError = IllegalStateException("Модель вернула пустой ответ. Попробуй переснять фото крупнее.")
                } catch (e: Throwable) {
                    val raw = e.message.orEmpty()
                    lastError = IllegalStateException(translateError(raw, null))
                    if (shouldFallback(raw, null)) continue
                    throw lastError!!
                }
            }

            if (text.isBlank()) {
                throw lastError ?: IllegalStateException("Сервер AI временно перегружен. Попробуй ещё раз через пару секунд.")
            }

            val savedText = if (questionText.isNotBlank()) questionText.trim() else "Задача по фото"
            val record = SolutionRecord(
                questionText = savedText,
                imageUri = imageUri?.toString(),
                subject = subject,
                level = level,
                mode = mode,
                answerMarkdown = text
            )
            val id = dao.insert(SolutionEntity.fromDomain(record))
            record.copy(id = id)
        }
    }

    private fun buildUserPrompt(
        questionText: String,
        subject: Subject,
        level: DifficultyLevel,
        mode: SolveMode,
        previousAnswer: String?
    ): String = buildString {
        appendLine("Предмет: ${subject.displayName}")
        appendLine("Уровень: ${level.displayName}")
        appendLine(
            when (mode) {
                SolveMode.ANSWER_ONLY -> "Режим: ТОЛЬКО ОТВЕТ. Напиши исключительно краткий итоговый ответ без объяснений, теории, шагов и лишнего текста."
                SolveMode.FULL -> "Режим: Полное пошаговое решение со структурой Дано → Теория и формулы → Решение → Ответ."
                SolveMode.HINT -> "Режим: Только подсказка! НЕ пиши конечный ответ и полное решение. Дай 1–2 наводящих шага и ключевую формулу/правило."
                SolveMode.SIMPLE -> "Режим: Объясни максимально просто, понятным языком и без лишнего жаргона, как для ученика, который видит тему впервые."
            }
        )
        if (questionText.isNotBlank()) {
            appendLine()
            appendLine("Условие задачи:")
            appendLine(questionText.trim())
        } else {
            appendLine()
            appendLine("Распознай условие задачи на прикреплённом изображении и реши её.")
        }
        if (!previousAnswer.isNullOrBlank()) {
            appendLine()
            appendLine("Предыдущее объяснение (переделай в соответствии с новым режимом):")
            appendLine(previousAnswer.take(3000))
        }
    }

    private fun encodeImage(uri: Uri): Pair<String, String> {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Не удалось прочитать изображение.")

        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: error("Неподдерживаемый формат изображения.")

        val rotated = applyExifRotation(rawBytes, decoded)
        val scaled = scaleDown(rotated, maxDimension = 1600)

        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, output)
        val base64 = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        return base64 to "image/jpeg"
    }

    private fun applyExifRotation(bytes: ByteArray, bitmap: Bitmap): Bitmap {
        val exif = runCatching { ExifInterface(bytes.inputStream()) }.getOrNull() ?: return bitmap
        val degrees = when (exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun sanitizeModelName(raw: String): String {
        return raw.trim()
            .replace(Regex("^model\\s*=\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[\"'`,;\\s]"), "")
            .replace(Regex("^models/", RegexOption.IGNORE_CASE), "")
            .ifBlank { "gemini-3.5-flash-lite" }
    }

    private fun shouldFallback(raw: String, code: Int?): Boolean {
        val low = raw.lowercase()
        return code == 503 || code == 404 ||
            low.contains("high demand") || low.contains("overloaded") ||
            low.contains("no longer available") || low.contains("not found")
    }

    private fun translateError(raw: String, code: Int?): String {
        val low = raw.lowercase()
        return when {
            low.contains("high demand") || low.contains("overloaded") || code == 503 ->
                "Сервер AI сейчас временно перегружен. Попробуй ещё раз через пару секунд."
            low.contains("unexpected model name format") ->
                "Неверный формат названия модели. Впиши в «Настройках» только имя модели, например gemini-3.5-flash-lite."
            low.contains("no longer available") || low.contains("not found") || code == 404 ->
                "Эта модель недоступна для твоего ключа. Выбери gemini-3.5-flash-lite в «Настройках»."
            low.contains("api key") || low.contains("permission_denied") || code == 401 || code == 403 ->
                "Неверный API-ключ. Проверь ключ в разделе «Настройки»."
            low.contains("quota") || low.contains("rate limit") || code == 429 ->
                "Превышен лимит запросов. Подожди минуту и попробуй снова."
            raw.isBlank() -> "Ошибка соединения с сервером AI."
            else -> "Ошибка AI: $raw"
        }
    }

    companion object {
        private val SYSTEM_INSTRUCTION = """
            Ты — опытный репетитор и помощник по всем школьным и вузовским предметам (математика, физика, химия, информатика, русский и английский языки, биология, история и др.).
            Отвечай на русском языке, чётко, аккуратно и без воды.
            Для полного решения используй ровно эти заголовки:
            ## Дано / Условие
            ## Теория и формулы
            ## Пошаговое решение
            ## Ответ
            Пиши формулы максимально читаемо (можно использовать стандартную запись с Unicode-символами вроде √, ², ³, π, α, Δ, ·, ≤, ≥, ≠, →, ÷ или аккуратную строчную нотацию).
            Обязательно проверяй арифметику и размерности в физике/химии.
            Если на фото текст неразборчив — честно скажи об этом и попроси переснять задачу крупнее.
        """.trimIndent()
    }
}
