package com.solverai.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GenerateContentRequest(
    @SerialName("system_instruction") val systemInstruction: ContentDto? = null,
    val contents: List<ContentDto>,
    val generationConfig: GenerationConfigDto = GenerationConfigDto()
)

@Serializable
data class ContentDto(
    val role: String? = null,
    val parts: List<PartDto>
)

@Serializable
data class PartDto(
    val text: String? = null,
    @SerialName("inline_data") val inlineData: InlineDataDto? = null
)

@Serializable
data class InlineDataDto(
    @SerialName("mime_type") val mimeType: String,
    val data: String
)

@Serializable
data class GenerationConfigDto(
    val temperature: Double = 0.2,
    val maxOutputTokens: Int = 4096
)

@Serializable
data class GenerateContentResponse(
    val candidates: List<CandidateDto> = emptyList(),
    val error: ApiErrorDto? = null
)

@Serializable
data class CandidateDto(
    val content: ContentDto? = null
)

@Serializable
data class ApiErrorDto(
    val code: Int? = null,
    val message: String? = null
)
