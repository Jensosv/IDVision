package dev.emlabs.idvision.ui.scanner.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.emlabs.idvision.ui.scanner.ScannerError
import dev.emlabs.idvision.ui.theme.IDVisionTheme

@Composable
fun OcrErrorDialog(
    error: ScannerError,
    onRetry: () -> Unit,
    onPickFromGallery: () -> Unit,
    onRetake: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        OcrErrorCard(
            error = error,
            onRetry = onRetry,
            onPickFromGallery = onPickFromGallery,
            onRetake = onRetake
        )
    }
}

@Composable
private fun OcrErrorCard(
    error: ScannerError,
    onRetry: () -> Unit,
    onPickFromGallery: () -> Unit,
    onRetake: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNoData = error is ScannerError.NoTextDetected
    val title = if (isNoData) "Sin texto detectado" else "Error al analizar"
    val description = when (error) {
        is ScannerError.NoTextDetected ->
            "No pudimos leer texto claro en la imagen. Prueba acercarte más, mejorar la luz o elegir una foto nítida de tu galería."
        is ScannerError.OcrFailure -> error.message
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
        tonalElevation = 8.dp,
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .widthIn(max = 400.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isNoData) Icons.Rounded.FindInPage else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = if (isNoData) onRetake else onRetry,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp)
                    )
                    Text(if (isNoData) "Tomar otra foto" else "Reintentar")
                }

                OutlinedButton(
                    onClick = onPickFromGallery,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp)
                    )
                    Text("Elegir de galería")
                }

                if (!isNoData) {
                    TextButton(
                        onClick = onRetake,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Volver a la cámara")
                    }
                }
            }
        }
    }
}

@Preview(name = "No Data - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "No Data - Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun OcrErrorNoDataPreview() {
    IDVisionTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            OcrErrorCard(
                error = ScannerError.NoTextDetected,
                onRetry = {},
                onPickFromGallery = {},
                onRetake = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
