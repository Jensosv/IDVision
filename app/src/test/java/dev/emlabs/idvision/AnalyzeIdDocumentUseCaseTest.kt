package dev.emlabs.idvision

import dev.emlabs.idvision.data.mapper.toDomain
import dev.emlabs.idvision.data.remote.dto.AzureOcrResponseDto
import dev.emlabs.idvision.data.remote.dto.DocumentPageDto
import dev.emlabs.idvision.data.remote.dto.ImageMetadataDto
import dev.emlabs.idvision.data.remote.dto.LineDto
import dev.emlabs.idvision.data.remote.dto.ReadBlockDto
import dev.emlabs.idvision.data.remote.dto.ReadLineDto
import dev.emlabs.idvision.data.remote.dto.ReadResultDto
import dev.emlabs.idvision.data.remote.dto.ReadWordDto
import dev.emlabs.idvision.data.remote.dto.SpanDto
import dev.emlabs.idvision.data.remote.dto.WordDto
import dev.emlabs.idvision.domain.model.DocumentDimensions
import dev.emlabs.idvision.domain.model.ScannedDocument
import dev.emlabs.idvision.domain.repository.OcrRepository
import dev.emlabs.idvision.domain.usecase.AnalyzeIdDocumentUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyzeIdDocumentUseCaseTest {

    @Test
    fun `returns failure when image bytes are empty`() = runTest {
        val fakeRepo = FakeOcrRepository()
        val useCase = AnalyzeIdDocumentUseCase(fakeRepo)

        val result = useCase(byteArrayOf())

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `delegates to repository when image bytes are non-empty`() = runTest {
        val expected = ScannedDocument(
            fullText = "NOMBRE APELLIDO",
            lines = emptyList(),
            averageConfidence = 0.98f,
            modelVersion = "2023-02-01-preview",
            dimensions = DocumentDimensions(width = 800, height = 500)
        )
        val fakeRepo = FakeOcrRepository(Result.success(expected))
        val useCase = AnalyzeIdDocumentUseCase(fakeRepo)

        val result = useCase(byteArrayOf(1, 2, 3))

        assertTrue(result.isSuccess)
        assertEquals(expected, result.getOrNull())
    }

    @Test
    fun `maps AzureOcrResponseDto to ScannedDocument accurately`() {
        val dto = AzureOcrResponseDto(
            modelVersion = "2023-02-01-preview",
            metadata = ImageMetadataDto(width = 1000, height = 630),
            readResult = ReadResultDto(
                content = "JUAN PEREZ",
                pages = listOf(
                    DocumentPageDto(
                        lines = listOf(
                            LineDto(
                                content = "JUAN PEREZ",
                                spans = listOf(SpanDto(offset = 0, length = 10))
                            )
                        ),
                        words = listOf(
                            WordDto(content = "JUAN", confidence = 0.99f, span = SpanDto(0, 4)),
                            WordDto(content = "PEREZ", confidence = 0.95f, span = SpanDto(5, 5))
                        )
                    )
                )
            )
        )

        val domain = dto.toDomain()

        assertEquals("JUAN PEREZ", domain.fullText)
        assertEquals(1, domain.lines.size)
        assertEquals(2, domain.lines.first().words.size)
        assertEquals(0.97f, domain.averageConfidence, 0.001f)
        assertEquals(1000, domain.dimensions.width)
        assertEquals(630, domain.dimensions.height)
    }

    @Test
    fun `maps Azure 2024-02-01 blocks response to ScannedDocument accurately`() {
        val dto = AzureOcrResponseDto(
            modelVersion = "2023-10-01",
            metadata = ImageMetadataDto(width = 1260, height = 800),
            readResult = ReadResultDto(
                blocks = listOf(
                    ReadBlockDto(
                        lines = listOf(
                            ReadLineDto(
                                text = "JUAN PEREZ",
                                words = listOf(
                                    ReadWordDto(text = "JUAN", confidence = 0.99f),
                                    ReadWordDto(text = "PEREZ", confidence = 0.95f)
                                )
                            ),
                            ReadLineDto(
                                text = "ID 123456",
                                words = listOf(
                                    ReadWordDto(text = "ID", confidence = 0.98f),
                                    ReadWordDto(text = "123456", confidence = 0.96f)
                                )
                            )
                        )
                    )
                )
            )
        )

        val domain = dto.toDomain()

        assertEquals("JUAN PEREZ\nID 123456", domain.fullText)
        assertEquals(2, domain.lines.size)
        assertEquals(2, domain.lines.first().words.size)
        assertEquals(0.97f, domain.averageConfidence, 0.001f)
        assertEquals(1260, domain.dimensions.width)
        assertEquals(800, domain.dimensions.height)
    }

    private class FakeOcrRepository(
        private val response: Result<ScannedDocument> = Result.failure(IllegalStateException("Not configured"))
    ) : OcrRepository {
        override suspend fun analyzeDocument(imageBytes: ByteArray): Result<ScannedDocument> = response
    }
}
