package dev.emlabs.idvision.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AzureOcrResponseDto(
    @SerialName("readResult")
    val readResult: ReadResultDto? = null,
    @SerialName("modelVersion")
    val modelVersion: String = "",
    @SerialName("metadata")
    val metadata: ImageMetadataDto = ImageMetadataDto()
)

@Serializable
data class ReadResultDto(
    // Azure AI Vision 2024-02-01 (GA)
    @SerialName("blocks")
    val blocks: List<ReadBlockDto> = emptyList(),
    // Azure AI Vision 2023-02-01-preview (legacy fallback)
    @SerialName("stringIndexType")
    val stringIndexType: String = "",
    @SerialName("content")
    val content: String = "",
    @SerialName("pages")
    val pages: List<DocumentPageDto> = emptyList(),
    @SerialName("modelVersion")
    val modelVersion: String = ""
)

@Serializable
data class ReadBlockDto(
    @SerialName("lines")
    val lines: List<ReadLineDto> = emptyList()
)

@Serializable
data class ReadLineDto(
    @SerialName("text")
    val text: String = "",
    @SerialName("words")
    val words: List<ReadWordDto> = emptyList()
)

@Serializable
data class ReadWordDto(
    @SerialName("text")
    val text: String = "",
    @SerialName("confidence")
    val confidence: Float = 0f
)

@Serializable
data class DocumentPageDto(
    @SerialName("height")
    val height: Float = 0f,
    @SerialName("width")
    val width: Float = 0f,
    @SerialName("angle")
    val angle: Float = 0f,
    @SerialName("pageNumber")
    val pageNumber: Int = 1,
    @SerialName("words")
    val words: List<WordDto> = emptyList(),
    @SerialName("spans")
    val spans: List<SpanDto> = emptyList(),
    @SerialName("lines")
    val lines: List<LineDto> = emptyList()
)

@Serializable
data class LineDto(
    @SerialName("content")
    val content: String = "",
    @SerialName("boundingBox")
    val boundingBox: List<Float> = emptyList(),
    @SerialName("spans")
    val spans: List<SpanDto> = emptyList()
)

@Serializable
data class WordDto(
    @SerialName("content")
    val content: String = "",
    @SerialName("boundingBox")
    val boundingBox: List<Float> = emptyList(),
    @SerialName("confidence")
    val confidence: Float = 0f,
    @SerialName("span")
    val span: SpanDto = SpanDto()
)

@Serializable
data class SpanDto(
    @SerialName("offset")
    val offset: Int = 0,
    @SerialName("length")
    val length: Int = 0
)

@Serializable
data class ImageMetadataDto(
    @SerialName("width")
    val width: Int = 0,
    @SerialName("height")
    val height: Int = 0
)
