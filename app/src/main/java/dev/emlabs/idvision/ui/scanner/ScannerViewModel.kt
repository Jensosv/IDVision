package dev.emlabs.idvision.ui.scanner

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.emlabs.idvision.domain.model.DocumentSide
import dev.emlabs.idvision.domain.model.NoTextDetectedException
import dev.emlabs.idvision.domain.usecase.AnalyzeIdDocumentUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val analyzeIdDocumentUseCase: AnalyzeIdDocumentUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    fun onSelectSide(side: DocumentSide) {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                currentSide = side,
                pendingPhoto = null,
                scannerError = null
            )
        }
    }

    fun onCaptureStarted() {
        _uiState.update { it.copy(isCapturing = true) }
    }

    fun onPhotoReadyForReview(bitmap: Bitmap, isFromGallery: Boolean) {
        _uiState.update {
            it.copy(
                isCapturing = false,
                pendingPhoto = CapturedPhoto(bitmap = bitmap, isFromGallery = isFromGallery),
                scannerError = null
            )
        }
    }

    fun onCaptureFailed(message: String) {
        _uiState.update {
            it.copy(
                isCapturing = false,
                snackbarMessage = message
            )
        }
    }

    fun onRotatePendingPhoto() {
        val current = _uiState.value.pendingPhoto ?: return
        if (_uiState.value.isBusy) return

        viewModelScope.launch {
            val rotated = rotateBitmapClockwise(current.bitmap)
            _uiState.update {
                it.copy(pendingPhoto = current.copy(bitmap = rotated))
            }
        }
    }

    fun onRetakePhoto() {
        if (_uiState.value.isAnalyzing) return
        _uiState.update {
            it.copy(
                pendingPhoto = null,
                scannerError = null
            )
        }
    }

    fun onConfirmAnalyzePhoto() {
        val photo = _uiState.value.pendingPhoto ?: return
        if (_uiState.value.isAnalyzing) return

        viewModelScope.launch {
            val bytes = compressBitmapToJpeg(photo.bitmap)
            analyzeImageBytes(bytes)
        }
    }

    internal suspend fun analyzeImageBytes(imageBytes: ByteArray) {
        val side = _uiState.value.currentSide
        _uiState.update {
            it.copy(
                isAnalyzing = true,
                scannerError = null
            )
        }

        analyzeIdDocumentUseCase(imageBytes)
            .onSuccess { document ->
                _uiState.update { state ->
                    state.copy(
                        isAnalyzing = false,
                        pendingPhoto = null,
                        frontResult = if (side == DocumentSide.FRONT) document else state.frontResult,
                        backResult = if (side == DocumentSide.BACK) document else state.backResult,
                        showResultDialog = true
                    )
                }
            }
            .onFailure { error ->
                val typedError = when (error) {
                    is NoTextDetectedException -> ScannerError.NoTextDetected
                    else -> ScannerError.OcrFailure(
                        error.localizedMessage ?: "No se pudo analizar el documento."
                    )
                }
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        scannerError = typedError
                    )
                }
            }
    }

    fun onToggleTorch() {
        _uiState.update { it.copy(isTorchEnabled = !it.isTorchEnabled) }
    }

    fun onOpenResults() {
        if (_uiState.value.hasAnyResult) {
            _uiState.update { it.copy(showResultDialog = true) }
        }
    }

    fun onDismissResultDialog() {
        _uiState.update { it.copy(showResultDialog = false) }
    }

    fun onScanOtherSide() {
        val nextSide = when (_uiState.value.currentSide) {
            DocumentSide.FRONT -> DocumentSide.BACK
            DocumentSide.BACK -> DocumentSide.FRONT
        }
        _uiState.update {
            it.copy(
                currentSide = nextSide,
                showResultDialog = false,
                pendingPhoto = null,
                scannerError = null
            )
        }
    }

    fun onStartNewScan() {
        _uiState.update {
            it.copy(
                currentSide = DocumentSide.FRONT,
                pendingPhoto = null,
                frontResult = null,
                backResult = null,
                showResultDialog = false,
                scannerError = null
            )
        }
    }

    fun onToggleTips(show: Boolean) {
        _uiState.update { it.copy(showTipsDialog = show) }
    }

    fun onDismissError() {
        _uiState.update { it.copy(scannerError = null) }
    }

    fun onSnackbarShown() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
