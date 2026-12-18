package dev.emlabs.idvision.ui.scanner.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.emlabs.idvision.ui.theme.IDVisionTheme

@Composable
fun ScanningTipsDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ScanningTipsCard(onDismiss = onDismiss)
    }
}

@Composable
private fun ScanningTipsCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        tonalElevation = 8.dp,
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .heightIn(max = 560.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 26.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centered large tip bulb badge
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.TipsAndUpdates,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Consejos de escaneo",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                TipRow(
                    icon = Icons.Rounded.LightMode,
                    title = "Buena iluminación",
                    description = "Usa un lugar bien iluminado o activa la linterna si hay poca luz."
                )
                TipRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Evita reflejos y sombras",
                    description = "Inclina ligeramente el documento para evitar brillos sobre el plástico."
                )
                TipRow(
                    title = "Encuadra las 4 esquinas",
                    description = "Coloca el documento completo dentro del marco sobre una superficie oscura.",
                    iconContent = {
                        RoundedCornersFrameIcon(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Entendido")
            }
        }
    }
}

@Composable
private fun TipRow(
    title: String,
    description: String,
    icon: ImageVector? = null,
    iconContent: (@Composable () -> Unit)? = null
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            modifier = Modifier.size(42.dp)
        ) {
            if (iconContent != null) {
                iconContent()
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(9.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RoundedCornersFrameIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokePx = 2.2.dp.toPx()
        val inset = strokePx / 2f
        val left = inset
        val top = inset
        val right = size.width - inset
        val bottom = size.height - inset
        val radius = size.minDimension * 0.22f
        val bracket = size.minDimension * 0.34f
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Top-left
        drawPath(
            Path().apply {
                moveTo(left, top + bracket)
                lineTo(left, top + radius)
                arcTo(Rect(left, top, left + radius * 2, top + radius * 2), 180f, 90f, false)
                lineTo(left + bracket, top)
            },
            color = color,
            style = stroke
        )
        // Top-right
        drawPath(
            Path().apply {
                moveTo(right - bracket, top)
                lineTo(right - radius, top)
                arcTo(Rect(right - radius * 2, top, right, top + radius * 2), 270f, 90f, false)
                lineTo(right, top + bracket)
            },
            color = color,
            style = stroke
        )
        // Bottom-left
        drawPath(
            Path().apply {
                moveTo(left, bottom - bracket)
                lineTo(left, bottom - radius)
                arcTo(Rect(left, bottom - radius * 2, left + radius * 2, bottom), 180f, -90f, false)
                lineTo(left + bracket, bottom)
            },
            color = color,
            style = stroke
        )
        // Bottom-right
        drawPath(
            Path().apply {
                moveTo(right - bracket, bottom)
                lineTo(right - radius, bottom)
                arcTo(Rect(right - radius * 2, bottom - radius * 2, right, bottom), 90f, -90f, false)
                lineTo(right, bottom - bracket)
            },
            color = color,
            style = stroke
        )
    }
}

@Preview(name = "Tips - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Tips - Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun ScanningTipsCardPreview() {
    IDVisionTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ScanningTipsCard(
                onDismiss = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
