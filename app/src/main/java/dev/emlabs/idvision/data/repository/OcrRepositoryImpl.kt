package dev.emlabs.idvision.data.repository

import dev.emlabs.idvision.BuildConfig
import dev.emlabs.idvision.data.mapper.toDomain
import dev.emlabs.idvision.data.remote.api.AzureVisionApi
import dev.emlabs.idvision.domain.model.ScannedDocument
import dev.emlabs.idvision.domain.repository.OcrRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

class OcrRepositoryImpl @Inject constructor(
    private val azureVisionApi: AzureVisionApi
) : OcrRepository {

    override suspend fun analyzeDocument(imageBytes: ByteArray): Result<ScannedDocument> {
        if (BuildConfig.AZURE_VISION_BASE_URL.isBlank() || BuildConfig.AZURE_VISION_API_KEY.isBlank()) {
            return Result.failure(
                IllegalStateException(
                    "Configura AZURE_VISION_BASE_URL y AZURE_VISION_API_KEY en local.properties."
                )
            )
        }

        return withContext(Dispatchers.IO) {
            try {
                val requestBody = imageBytes.toRequestBody(OCTET_STREAM_MEDIA_TYPE)
                val response = azureVisionApi.analyzeDocument(imageBody = requestBody)

                if (response.isSuccessful) {
                    val body = response.body()
                        ?: return@withContext Result.failure(
                            IllegalStateException("El servicio OCR devolvió una respuesta vacía.")
                        )
                    Result.success(body.toDomain())
                } else {
                    val errorDetail = response.errorBody()?.string().orEmpty()
                    Result.failure(
                        IllegalStateException(
                            "Error OCR (${response.code()}): ${errorDetail.ifBlank { response.message() }}"
                        )
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                Result.failure(throwable)
            }
        }
    }

    companion object {
        private val OCTET_STREAM_MEDIA_TYPE = "application/octet-stream".toMediaType()
    }
}
