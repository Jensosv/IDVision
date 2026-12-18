package dev.emlabs.idvision.domain.model

data class ScannedDocument(
    val fullText: String,
    val lines: List<DocumentLine>,
    val averageConfidence: Float,
    val modelVersion: String,
    val dimensions: DocumentDimensions
)

data class DocumentLine(
    val text: String,
    val words: List<DocumentWord>
)

data class DocumentWord(
    val text: String,
    val confidence: Float
)

data class DocumentDimensions(
    val width: Int,
    val height: Int
)
