package dev.emlabs.idvision.data.remote.api

import dev.emlabs.idvision.data.remote.dto.AzureOcrResponseDto
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

interface AzureVisionApi {

    @POST("computervision/imageanalysis:analyze")
    suspend fun analyzeDocument(
        @Body imageBody: RequestBody,
        @Query("api-version") apiVersion: String = DEFAULT_API_VERSION,
        @Query("language") language: String = DEFAULT_LANGUAGE,
        @Query("gender-neutral-caption") genderNeutralCaption: Boolean = false,
        @Query("features") features: String = DEFAULT_FEATURES,
        @Query("model-version") modelVersion: String = DEFAULT_MODEL_VERSION
    ): Response<AzureOcrResponseDto>

    companion object {
        const val DEFAULT_API_VERSION = "2024-02-01"
        const val DEFAULT_LANGUAGE = "es"
        const val DEFAULT_FEATURES = "read"
        const val DEFAULT_MODEL_VERSION = "latest"
    }
}
