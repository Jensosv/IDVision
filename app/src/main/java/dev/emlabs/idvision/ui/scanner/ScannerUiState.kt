package dev.emlabs.idvision.ui.scanner

import android.graphics.Bitmap
import dev.emlabs.idvision.domain.model.DocumentSide
import dev.emlabs.idvision.domain.model.ScannedDocument

data class CapturedPhoto(
    val bitmap: Bitmap,
    val isFromGallery: Boolean
)

sealed interface ScannerError {
    data object NoTextDetected : ScannerError
    data class OcrFailure(val message: String) : ScannerError
}

data class ScannerUiState(
    val currentSide: DocumentSide = DocumentSide.FRONT,
    val isCapturing: Boolean = false,
    val isAnalyzing: Boolean = false,
    val isTorchEnabled: Boolean = false,
    val pendingPhoto: CapturedPhoto? = null,
    val frontResult: ScannedDocument? = null,
    val backResult: ScannedDocument? = null,
    val showResultDialog: Boolean = false,
    val showTipsDialog: Boolean = false,
    val scannerError: ScannerError? = null,
    val snackbarMessage: String? = null
) {
    val isBusy: Boolean
        get() = isCapturing || isAnalyzing

    val hasAnyResult: Boolean
        get() = frontResult != null || backResult != null

    val activeResult: ScannedDocument?
        get() = when (currentSide) {
            DocumentSide.FRONT -> frontResult ?: backResult
            DocumentSide.BACK -> backResult ?: frontResult
        }
}
