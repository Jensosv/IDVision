package dev.emlabs.idvision.data.mapper

import dev.emlabs.idvision.data.remote.dto.AzureOcrResponseDto
import dev.emlabs.idvision.domain.model.DocumentDimensions
import dev.emlabs.idvision.domain.model.DocumentLine
import dev.emlabs.idvision.domain.model.DocumentWord
import dev.emlabs.idvision.domain.model.ScannedDocument

fun AzureOcrResponseDto.toDomain(): ScannedDocument {
    val blocks = readResult?.blocks.orEmpty()

    val (mappedLines, allConfidences) = if (blocks.isNotEmpty()) {
        // Azure AI Vision 2024-02-01 (GA): readResult.blocks[].lines[].text / words[]
        val lines = blocks.flatMap { block ->
            block.lines.map { line ->
                DocumentLine(
                    text = line.text,
                    words = line.words.map { word ->
                        DocumentWord(
                            text = word.text,
                            confidence = word.confidence
                        )
                    }
                )
            }
        }
        val confidences = blocks
            .flatMap { it.lines }
            .flatMap { it.words }
            .map { it.confidence }
        lines to confidences
    } else {
        // Fallback for 2023-02-01-preview: readResult.pages[].lines[].content / words[]
        val pages = readResult?.pages.orEmpty()
        val lines = pages.flatMap { page ->
            page.lines.map { line ->
                val lineWords = page.words
                    .filter { word ->
                        line.spans.any { span ->
                            word.span.offset >= span.offset &&
                                (word.span.offset + word.span.length) <= (span.offset + span.length)
                        }
                    }
                    .map { word ->
                        DocumentWord(
                            text = word.content,
                            confidence = word.confidence
                        )
                    }

                DocumentLine(
                    text = line.content,
                    words = lineWords
                )
            }
        }
        val confidences = pages.flatMap { it.words }.map { it.confidence }
        lines to confidences
    }

    val averageConfidence = if (allConfidences.isNotEmpty()) {
        allConfidences.average().toFloat()
    } else {
        0f
    }

    val resolvedFullText = readResult?.content
        ?.takeIf { it.isNotBlank() }
        ?: mappedLines.joinToString(separator = "\n") { it.text }

    return ScannedDocument(
        fullText = resolvedFullText,
        lines = mappedLines,
        averageConfidence = averageConfidence,
        modelVersion = modelVersion.ifBlank { readResult?.modelVersion.orEmpty() },
        dimensions = DocumentDimensions(
            width = metadata.width,
            height = metadata.height
        )
    )
}
