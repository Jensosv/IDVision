package dev.emlabs.idvision.domain.repository

import dev.emlabs.idvision.domain.model.ScannedDocument

interface OcrRepository {
    suspend fun analyzeDocument(imageBytes: ByteArray): Result<ScannedDocument>
}
