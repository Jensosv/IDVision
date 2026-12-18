package dev.emlabs.idvision

import dev.emlabs.idvision.domain.model.DocumentDimensions
import dev.emlabs.idvision.domain.model.DocumentSide
import dev.emlabs.idvision.domain.model.NoTextDetectedException
import dev.emlabs.idvision.domain.model.ScannedDocument
import dev.emlabs.idvision.domain.repository.OcrRepository
import dev.emlabs.idvision.domain.usecase.AnalyzeIdDocumentUseCase
import dev.emlabs.idvision.ui.scanner.ScannerError
import dev.emlabs.idvision.ui.scanner.ScannerViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScannerViewModelTest {

    private val sampleFront = ScannedDocument(
        fullText = "JUAN PEREZ",
        lines = emptyList(),
        averageConfidence = 0.96f,
        modelVersion = "2023-10-01",
        dimensions = DocumentDimensions(1000, 630)
    )

    private val sampleBack = ScannedDocument(
        fullText = "AV CENTRAL 123",
        lines = emptyList(),
        averageConfidence = 0.94f,
        modelVersion = "2023-10-01",
        dimensions = DocumentDimensions(1000, 630)
    )

    @Test
    fun `scans front then switches to back and stores both results`() = runTest {
        var nextResponse: Result<ScannedDocument> = Result.success(sampleFront)
        val viewModel = ScannerViewModel(
            AnalyzeIdDocumentUseCase(object : OcrRepository {
                override suspend fun analyzeDocument(imageBytes: ByteArray) = nextResponse
            })
        )

        viewModel.analyzeImageBytes(byteArrayOf(1, 2, 3))
        assertEquals(sampleFront, viewModel.uiState.value.frontResult)
        assertNull(viewModel.uiState.value.backResult)
        assertTrue(viewModel.uiState.value.showResultDialog)

        viewModel.onScanOtherSide()
        assertEquals(DocumentSide.BACK, viewModel.uiState.value.currentSide)
        assertFalse(viewModel.uiState.value.showResultDialog)

        nextResponse = Result.success(sampleBack)
        viewModel.analyzeImageBytes(byteArrayOf(4, 5, 6))
        assertEquals(sampleFront, viewModel.uiState.value.frontResult)
        assertEquals(sampleBack, viewModel.uiState.value.backResult)
        assertTrue(viewModel.uiState.value.showResultDialog)

        viewModel.onStartNewScan()
        assertEquals(DocumentSide.FRONT, viewModel.uiState.value.currentSide)
        assertNull(viewModel.uiState.value.frontResult)
        assertNull(viewModel.uiState.value.backResult)
    }

    @Test
    fun `sets NoTextDetected when OCR returns empty content`() = runTest {
        val emptyDoc = ScannedDocument(
            fullText = "",
            lines = emptyList(),
            averageConfidence = 0f,
            modelVersion = "2023-10-01",
            dimensions = DocumentDimensions(100, 100)
        )
        val viewModel = ScannerViewModel(
            AnalyzeIdDocumentUseCase(object : OcrRepository {
                override suspend fun analyzeDocument(imageBytes: ByteArray) = Result.success(emptyDoc)
            })
        )

        viewModel.analyzeImageBytes(byteArrayOf(1, 2, 3))

        assertEquals(ScannerError.NoTextDetected, viewModel.uiState.value.scannerError)
        assertFalse(viewModel.uiState.value.showResultDialog)
    }

    @Test
    fun `sets OcrFailure when repository returns error`() = runTest {
        val viewModel = ScannerViewModel(
            AnalyzeIdDocumentUseCase(object : OcrRepository {
                override suspend fun analyzeDocument(imageBytes: ByteArray) =
                    Result.failure<ScannedDocument>(IllegalStateException("Error OCR (401)"))
            })
        )

        viewModel.analyzeImageBytes(byteArrayOf(1, 2, 3))

        val error = viewModel.uiState.value.scannerError
        assertTrue(error is ScannerError.OcrFailure)
        assertEquals("Error OCR (401)", (error as ScannerError.OcrFailure).message)
    }

    @Test
    fun `use case returns NoTextDetectedException when document has no text`() = runTest {
        val useCase = AnalyzeIdDocumentUseCase(object : OcrRepository {
            override suspend fun analyzeDocument(imageBytes: ByteArray) = Result.success(
                ScannedDocument("", emptyList(), 0f, "", DocumentDimensions(0, 0))
            )
        })

        val result = useCase(byteArrayOf(9))
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NoTextDetectedException)
    }
}
