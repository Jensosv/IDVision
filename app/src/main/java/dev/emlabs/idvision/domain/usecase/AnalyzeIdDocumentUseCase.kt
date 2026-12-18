package dev.emlabs.idvision.domain.usecase

import dev.emlabs.idvision.domain.model.NoTextDetectedException
import dev.emlabs.idvision.domain.model.ScannedDocument
import dev.emlabs.idvision.domain.repository.OcrRepository
import javax.inject.Inject

class AnalyzeIdDocumentUseCase @Inject constructor(
    private val ocrRepository: OcrRepository
) {
    suspend operator fun invoke(imageBytes: ByteArray): Result<ScannedDocument> {
        if (imageBytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("La imagen capturada está vacía."))
        }

        return ocrRepository.analyzeDocument(imageBytes).fold(
            onSuccess = { document ->
                if (document.fullText.isBlank() && document.lines.isEmpty()) {
                    Result.failure(NoTextDetectedException())
                } else {
                    Result.success(document)
                }
            },
            onFailure = { error ->
                Result.failure(error)
            }
        )
    }
}
