package dev.emlabs.idvision.ui.scanner.components

import android.content.Intent
import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.emlabs.idvision.domain.model.DocumentDimensions
import dev.emlabs.idvision.domain.model.DocumentLine
import dev.emlabs.idvision.domain.model.DocumentSide
import dev.emlabs.idvision.domain.model.DocumentWord
import dev.emlabs.idvision.domain.model.ScannedDocument
import dev.emlabs.idvision.ui.theme.IDVisionTheme
import kotlin.math.roundToInt

@Composable
fun ScannedResultDialog(
    initialSide: DocumentSide,
    frontResult: ScannedDocument?,
    backResult: ScannedDocument?,
    onScanOtherSide: () -> Unit,
    onStartNewScan: () -> Unit,
    onDismiss: () -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ScannedResultDialogCard(
            initialSide = initialSide,
            frontResult = frontResult,
            backResult = backResult,
            onCopyText = { text ->
                clipboardManager.setText(AnnotatedString(text))
            },
            onShareText = { text ->
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "IDVision - Datos extraídos")
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Compartir datos"))
            },
            onScanOtherSide = onScanOtherSide,
            onStartNewScan = onStartNewScan,
            onDismiss = onDismiss
        )
    }
}

@Composable
internal fun ScannedResultDialogCard(
    initialSide: DocumentSide,
    frontResult: ScannedDocument?,
    backResult: ScannedDocument?,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onScanOtherSide: () -> Unit,
    onStartNewScan: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var selectedSide by remember(initialSide, frontResult, backResult) {
        mutableStateOf(
            when {
                initialSide == DocumentSide.FRONT && frontResult != null -> DocumentSide.FRONT
                initialSide == DocumentSide.BACK && backResult != null -> DocumentSide.BACK
                frontResult != null -> DocumentSide.FRONT
                else -> DocumentSide.BACK
            }
        )
    }

    val activeDocument = when (selectedSide) {
        DocumentSide.FRONT -> frontResult ?: backResult
        DocumentSide.BACK -> backResult ?: frontResult
    } ?: return

    val missingOtherSide = frontResult == null || backResult == null
    val otherSideLabel = if (frontResult == null) "Escanear frontal" else "Escanear reverso"

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        tonalElevation = 8.dp,
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .widthIn(max = if (isLandscape) 640.dp else 440.dp)
            .fillMaxWidth()
            .heightIn(max = if (isLandscape) 350.dp else 640.dp)
    ) {
        if (isLandscape) {
            LandscapeDialogContent(
                document = activeDocument,
                selectedSide = selectedSide,
                hasFront = frontResult != null,
                hasBack = backResult != null,
                missingOtherSide = missingOtherSide,
                otherSideLabel = otherSideLabel,
                onSelectSide = { selectedSide = it },
                onCopyClick = { onCopyText(activeDocument.fullText) },
                onShareClick = { onShareText(activeDocument.fullText) },
                onScanOtherSide = onScanOtherSide,
                onStartNewScan = onStartNewScan,
                onDismiss = onDismiss
            )
        } else {
            PortraitDialogContent(
                document = activeDocument,
                selectedSide = selectedSide,
                hasFront = frontResult != null,
                hasBack = backResult != null,
                missingOtherSide = missingOtherSide,
                otherSideLabel = otherSideLabel,
                onSelectSide = { selectedSide = it },
                onCopyClick = { onCopyText(activeDocument.fullText) },
                onShareClick = { onShareText(activeDocument.fullText) },
                onScanOtherSide = onScanOtherSide,
                onStartNewScan = onStartNewScan,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun PortraitDialogContent(
    document: ScannedDocument,
    selectedSide: DocumentSide,
    hasFront: Boolean,
    hasBack: Boolean,
    missingOtherSide: Boolean,
    otherSideLabel: String,
    onSelectSide: (DocumentSide) -> Unit,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit,
    onScanOtherSide: () -> Unit,
    onStartNewScan: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ResultHeader(document = document, onDismiss = onDismiss)

        if (hasFront && hasBack) {
            SideTabsRow(selectedSide = selectedSide, onSelectSide = onSelectSide)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FullTextCard(fullText = document.fullText)

            if (document.lines.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                DetectedLinesSection(lines = document.lines)
            }
        }

        ResultActionsRow(
            canCopy = document.fullText.isNotBlank(),
            missingOtherSide = missingOtherSide,
            otherSideLabel = otherSideLabel,
            onCopyClick = onCopyClick,
            onShareClick = onShareClick,
            onScanOtherSide = onScanOtherSide,
            onStartNewScan = onStartNewScan
        )
    }
}

@Composable
private fun LandscapeDialogContent(
    document: ScannedDocument,
    selectedSide: DocumentSide,
    hasFront: Boolean,
    hasBack: Boolean,
    missingOtherSide: Boolean,
    otherSideLabel: String,
    onSelectSide: (DocumentSide) -> Unit,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit,
    onScanOtherSide: () -> Unit,
    onStartNewScan: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ResultHeader(document = document, onDismiss = onDismiss)

        if (hasFront && hasBack) {
            SideTabsRow(selectedSide = selectedSide, onSelectSide = onSelectSide)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FullTextCard(
                    fullText = document.fullText,
                    modifier = Modifier
                        .heightIn(max = 155.dp)
                        .verticalScroll(rememberScrollState())
                )
                ResultActionsRow(
                    canCopy = document.fullText.isNotBlank(),
                    missingOtherSide = missingOtherSide,
                    otherSideLabel = otherSideLabel,
                    onCopyClick = onCopyClick,
                    onShareClick = onShareClick,
                    onScanOtherSide = onScanOtherSide,
                    onStartNewScan = onStartNewScan
                )
            }

            if (document.lines.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DetectedLinesSection(lines = document.lines)
                }
            }
        }
    }
}

@Composable
private fun SideTabsRow(
    selectedSide: DocumentSide,
    onSelectSide: (DocumentSide) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = selectedSide == DocumentSide.FRONT,
            onClick = { onSelectSide(DocumentSide.FRONT) },
            label = { Text("Frontal") }
        )
        FilterChip(
            selected = selectedSide == DocumentSide.BACK,
            onClick = { onSelectSide(DocumentSide.BACK) },
            label = { Text("Reverso") }
        )
    }
}

@Composable
private fun ResultHeader(
    document: ScannedDocument,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Rounded.DocumentScanner,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "Datos extraídos",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (document.averageConfidence > 0f) {
                val percentage = (document.averageConfidence * 100f).roundToInt()
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$percentage%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cerrar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun FullTextCard(
    fullText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = fullText.ifBlank { "No se detectó texto en la imagen." },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = modifier.padding(14.dp)
        )
    }
}

@Composable
private fun DetectedLinesSection(lines: List<DocumentLine>) {
    Text(
        text = "Líneas detectadas (${lines.size})",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEach { line ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = line.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ResultActionsRow(
    canCopy: Boolean,
    missingOtherSide: Boolean,
    otherSideLabel: String,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit,
    onScanOtherSide: () -> Unit,
    onStartNewScan: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (missingOtherSide) {
            Button(
                onClick = onScanOtherSide,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flip,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(18.dp)
                )
                Text(text = otherSideLabel, maxLines = 1)
            }
        } else {
            Button(
                onClick = onStartNewScan,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(text = "Nuevo escaneo", maxLines = 1)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onCopyClick,
                enabled = canCopy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp)
                )
                Text(text = "Copiar", maxLines = 1)
            }

            OutlinedButton(
                onClick = onShareClick,
                enabled = canCopy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp)
                )
                Text(text = "Compartir", maxLines = 1)
            }
        }

        if (missingOtherSide) {
            TextButton(
                onClick = onStartNewScan,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Reiniciar escaneo", maxLines = 1)
            }
        }
    }
}

private val sampleFrontDocument = ScannedDocument(
    fullText = "REPÚBLICA DE EJEMPLO\nDOCUMENTO DE IDENTIDAD\nJUAN CARLOS PÉREZ\nID: 001-120495-0023A",
    lines = listOf(
        DocumentLine("REPÚBLICA DE EJEMPLO", listOf(DocumentWord("REPÚBLICA", 0.99f))),
        DocumentLine("DOCUMENTO DE IDENTIDAD", listOf(DocumentWord("DOCUMENTO", 0.97f))),
        DocumentLine("JUAN CARLOS PÉREZ", listOf(DocumentWord("JUAN", 0.98f))),
        DocumentLine("ID: 001-120495-0023A", listOf(DocumentWord("001-120495-0023A", 0.96f)))
    ),
    averageConfidence = 0.97f,
    modelVersion = "2023-10-01",
    dimensions = DocumentDimensions(width = 1000, height = 630)
)

private val sampleBackDocument = ScannedDocument(
    fullText = "DIRECCIÓN: AV. CENTRAL 123\nDEPARTAMENTO: SAN SALVADOR",
    lines = listOf(
        DocumentLine("DIRECCIÓN: AV. CENTRAL 123", listOf(DocumentWord("DIRECCIÓN", 0.96f))),
        DocumentLine("DEPARTAMENTO: SAN SALVADOR", listOf(DocumentWord("SAN", 0.98f)))
    ),
    averageConfidence = 0.97f,
    modelVersion = "2023-10-01",
    dimensions = DocumentDimensions(width = 1000, height = 630)
)

@Preview(name = "Dialog Portrait - Both Sides", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Dialog Portrait - Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun ScannedResultDialogPortraitPreview() {
    IDVisionTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ScannedResultDialogCard(
                initialSide = DocumentSide.FRONT,
                frontResult = sampleFrontDocument,
                backResult = sampleBackDocument,
                onCopyText = {},
                onShareText = {},
                onScanOtherSide = {},
                onStartNewScan = {},
                onDismiss = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(
    name = "Dialog Landscape - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=891dp,height=411dp,orientation=landscape"
)
@Composable
private fun ScannedResultDialogLandscapePreview() {
    IDVisionTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ScannedResultDialogCard(
                initialSide = DocumentSide.FRONT,
                frontResult = sampleFrontDocument,
                backResult = null,
                onCopyText = {},
                onShareText = {},
                onScanOtherSide = {},
                onStartNewScan = {},
                onDismiss = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
