package com.multiverse.continuity.data.remote.gemini

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * Request & response models for the Gemini Interactions REST API (`POST /v1/interactions`)
 * using `gemini-helium` with polymorphic `response_format` JSON Schema structured output.
 */
@Serializable
data class CreateInteractionRequestDto(
    val model: String = DEFAULT_GEMINI_MODEL,
    val input: String,
    val store: Boolean = false,
    @SerialName("response_format")
    val responseFormat: TextJsonSchemaResponseFormatDto
) {
    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-helium"
    }
}

/**
 * Major Wave 15 (`v8.0.0`) #2:
 * Multimodal Interactions API request supporting `[ImageContent, TextContent]` input blocks
 * (`{"type": "image", "mime_type": "image/jpeg", "data": "<base64>"}`) with structured JSON output.
 */
@Serializable
data class CreateMultimodalInteractionRequestDto(
    val model: String = CreateInteractionRequestDto.DEFAULT_GEMINI_MODEL,
    val input: JsonArray,
    val store: Boolean = false,
    @SerialName("response_format")
    val responseFormat: TextJsonSchemaResponseFormatDto
)

@Serializable
data class TextJsonSchemaResponseFormatDto(
    val type: String = "text",
    @SerialName("mime_type")
    val mimeType: String = "application/json",
    val schema: JsonObject
)

@Serializable
data class InteractionResponseDto(
    val id: String? = null,
    val status: String? = null,
    val steps: List<InteractionStepDto> = emptyList()
) {
    /**
     * Extracts the combined trailing `model_output` text parts (equivalent to SDK `output_text`).
     */
    fun extractOutputText(): String? {
        val trailingModelSteps = steps.takeLastWhile { it.type == "model_output" }
        val targetSteps = trailingModelSteps.ifEmpty {
            steps.filter { it.type == "model_output" }
        }
        val combined = targetSteps
            .flatMap { it.content }
            .filter { it.type == "text" && !it.text.isNullOrBlank() }
            .joinToString(separator = "") { it.text.orEmpty() }
            .trim()
        return combined.takeIf { it.isNotEmpty() }
    }
}

@Serializable
data class InteractionStepDto(
    val type: String,
    val content: List<InteractionContentPartDto> = emptyList()
)

@Serializable
data class InteractionContentPartDto(
    val type: String,
    val text: String? = null
)

@Serializable
data class GeminiStructuredPlacementOutputDto(
    val earthId: String,
    val inUniverseYearStart: Int,
    val chronologicalSortKey: Double,
    val narrativeMultiverseSortKey: Double,
    val placementReasoning: String
)

interface GeminiInteractionsApiService {
    @POST("v1/interactions")
    suspend fun createInteraction(
        @Header("x-goog-api-key") apiKey: String,
        @Header("Api-Revision") apiRevision: String = "2026-05-20",
        @Body body: CreateInteractionRequestDto
    ): InteractionResponseDto

    @POST("v1/interactions")
    suspend fun createMultimodalInteraction(
        @Header("x-goog-api-key") apiKey: String,
        @Header("Api-Revision") apiRevision: String = "2026-05-20",
        @Body body: CreateMultimodalInteractionRequestDto
    ): InteractionResponseDto {
        throw UnsupportedOperationException("Multimodal interaction not mocked")
    }

    companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/"
    }
}
