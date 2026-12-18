package dev.emlabs.idvision.ui.scanner.components

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.emlabs.idvision.ui.theme.IDVisionTheme
import dev.emlabs.idvision.ui.theme.VisionCyan
import kotlin.math.min

@Composable
fun DocumentFrameOverlay(
    modifier: Modifier = Modifier,
    accentColor: Color = VisionCyan,
    scrimColor: Color = Color(0xFF090D16).copy(alpha = 0.72f),
    startInset: Dp = 24.dp,
    endInset: Dp = 24.dp,
    topInset: Dp = 24.dp,
    bottomInset: Dp = 24.dp,
    cornerRadius: Dp = 20.dp,
    bracketLength: Dp = 32.dp,
    strokeWidth: Dp = 3.5.dp,
    onCutoutChanged: (RectF) -> Unit = {}
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        val cardAspectRatio = 1.586f // Standard ISO/IEC 7810 ID-1 card ratio
        val startPx = startInset.toPx()
        val endPx = endInset.toPx()
        val topPx = topInset.toPx()
        val bottomPx = bottomInset.toPx()

        val availableWidth = (size.width - startPx - endPx).coerceAtLeast(0f)
        val availableHeight = (size.height - topPx - bottomPx).coerceAtLeast(0f)

        // Adapt automatically to both portrait (width-bound) and landscape (height-bound)
        val cutoutWidth = min(availableWidth, availableHeight * cardAspectRatio)
        val cutoutHeight = cutoutWidth / cardAspectRatio

        val left = startPx + (availableWidth - cutoutWidth) / 2f
        val top = topPx + (availableHeight - cutoutHeight) / 2f
        val right = left + cutoutWidth
        val bottom = top + cutoutHeight
        val radiusPx = cornerRadius.toPx().coerceAtMost(min(cutoutWidth, cutoutHeight) / 4f)

        if (size.width > 0f && size.height > 0f) {
            onCutoutChanged(
                RectF(
                    left / size.width,
                    top / size.height,
                    right / size.width,
                    bottom / size.height
                )
            )
        }

        // 1. Translucent dark scrim across full viewfinder
        drawRect(color = scrimColor)

        // 2. Transparent rounded-rect cutout for the ID card
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(cutoutWidth, cutoutHeight),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            blendMode = BlendMode.Clear
        )

        // 3. Subtle hairline border around cutout
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(left, top),
            size = Size(cutoutWidth, cutoutHeight),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = 1.dp.toPx())
        )

        // 4. Crisp rounded corner brackets
        val bracketPx = bracketLength.toPx().coerceAtMost(min(cutoutWidth, cutoutHeight) / 3f)
        val stroke = Stroke(
            width = strokeWidth.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // Top-left corner
        val topLeftPath = Path().apply {
            moveTo(left, top + bracketPx)
            lineTo(left, top + radiusPx)
            arcTo(
                rect = Rect(left, top, left + radiusPx * 2, top + radiusPx * 2),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
            lineTo(left + bracketPx, top)
        }
        drawPath(topLeftPath, color = accentColor, style = stroke)

        // Top-right corner
        val topRightPath = Path().apply {
            moveTo(right - bracketPx, top)
            lineTo(right - radiusPx, top)
            arcTo(
                rect = Rect(right - radiusPx * 2, top, right, top + radiusPx * 2),
                startAngleDegrees = 270f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
            lineTo(right, top + bracketPx)
        }
        drawPath(topRightPath, color = accentColor, style = stroke)

        // Bottom-left corner
        val bottomLeftPath = Path().apply {
            moveTo(left, bottom - bracketPx)
            lineTo(left, bottom - radiusPx)
            arcTo(
                rect = Rect(left, bottom - radiusPx * 2, left + radiusPx * 2, bottom),
                startAngleDegrees = 180f,
                sweepAngleDegrees = -90f,
                forceMoveTo = false
            )
            lineTo(left + bracketPx, bottom)
        }
        drawPath(bottomLeftPath, color = accentColor, style = stroke)

        // Bottom-right corner
        val bottomRightPath = Path().apply {
            moveTo(right - bracketPx, bottom)
            lineTo(right - radiusPx, bottom)
            arcTo(
                rect = Rect(right - radiusPx * 2, bottom - radiusPx * 2, right, bottom),
                startAngleDegrees = 90f,
                sweepAngleDegrees = -90f,
                forceMoveTo = false
            )
            lineTo(right, bottom - bracketPx)
        }
        drawPath(bottomRightPath, color = accentColor, style = stroke)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DocumentFrameOverlayPortraitPreview() {
    IDVisionTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF334155))
        ) {
            DocumentFrameOverlay()
        }
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    device = "spec:width=891dp,height=411dp,orientation=landscape"
)
@Composable
private fun DocumentFrameOverlayLandscapePreview() {
    IDVisionTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF334155))
        ) {
            DocumentFrameOverlay(
                startInset = 40.dp,
                endInset = 148.dp,
                topInset = 76.dp,
                bottomInset = 32.dp
            )
        }
    }
}
