package dev.emlabs.idvision.ui.scanner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.RectF
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emlabs.idvision.domain.model.DocumentSide
import dev.emlabs.idvision.ui.scanner.components.CameraPreview
import dev.emlabs.idvision.ui.scanner.components.DocumentFrameOverlay
import dev.emlabs.idvision.ui.scanner.components.OcrErrorDialog
import dev.emlabs.idvision.ui.scanner.components.ReviewDocumentOverlay
import dev.emlabs.idvision.ui.scanner.components.ScannedResultDialog
import dev.emlabs.idvision.ui.scanner.components.ScanningTipsDialog
import dev.emlabs.idvision.ui.scanner.components.rememberCameraPreviewController
import dev.emlabs.idvision.ui.theme.IDVisionTheme
import dev.emlabs.idvision.ui.theme.ObsidianBg
import dev.emlabs.idvision.ui.theme.SlateBorder
import dev.emlabs.idvision.ui.theme.SlateSurface
import dev.emlabs.idvision.ui.theme.SlateSurfaceVariant
import dev.emlabs.idvision.ui.theme.TextPrimaryDark
import dev.emlabs.idvision.ui.theme.TextSecondaryDark
import dev.emlabs.idvision.ui.theme.VisionCyan
import kotlinx.coroutines.launch

@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val cameraController = rememberCameraPreviewController()
    val coroutineScope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isPermissionPermanentlyDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            isPermissionPermanentlyDenied = false
        } else {
            val activity = context.findActivity()
            val canAskAgain = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
            } ?: false
            isPermissionPermanentlyDenied = !canAskAgain
        }
    }

    // Modern Android Photo Picker — requires zero storage permissions!
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val bitmap = loadBitmapFromGalleryUri(context, uri)
                if (bitmap != null) {
                    viewModel.onPhotoReadyForReview(bitmap = bitmap, isFromGallery = true)
                } else {
                    viewModel.onCaptureFailed("No se pudo abrir la imagen seleccionada.")
                }
            }
        }
    }

    val openGallery: () -> Unit = {
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    // Re-check permission automatically when returning from App Settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        hasCameraPermission = granted
        if (granted) {
            isPermissionPermanentlyDenied = false
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.onSnackbarShown()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val pendingPhoto = uiState.pendingPhoto

            when {
                pendingPhoto != null -> {
                    ReviewDocumentOverlay(
                        photo = pendingPhoto,
                        side = uiState.currentSide,
                        isAnalyzing = uiState.isAnalyzing,
                        onRotateClick = viewModel::onRotatePendingPhoto,
                        onRetakeClick = viewModel::onRetakePhoto,
                        onConfirmClick = viewModel::onConfirmAnalyzePhoto
                    )
                }

                !hasCameraPermission -> {
                    CameraPermissionPlaceholder(
                        isPermanentlyDenied = isPermissionPermanentlyDenied,
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onOpenSettings = { context.openAppSettings() },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    ScannerContent(
                        uiState = uiState,
                        onSelectSide = viewModel::onSelectSide,
                        onCaptureClick = {
                            if (uiState.isBusy) return@ScannerContent
                            viewModel.onCaptureStarted()
                            coroutineScope.launch {
                                val bitmap = cameraController.captureDocumentBitmap()
                                if (bitmap != null) {
                                    viewModel.onPhotoReadyForReview(
                                        bitmap = bitmap,
                                        isFromGallery = false
                                    )
                                } else {
                                    viewModel.onCaptureFailed(
                                        "Espera a que la cámara esté lista para capturar."
                                    )
                                }
                            }
                        },
                        onToggleTorch = viewModel::onToggleTorch,
                        onOpenGallery = openGallery,
                        onOpenTips = { viewModel.onToggleTips(true) },
                        onOpenResults = viewModel::onOpenResults,
                        onCutoutChanged = { cameraController.normalizedCutoutRect = it },
                        cameraContent = { modifier ->
                            CameraPreview(
                                controller = cameraController,
                                isTorchEnabled = uiState.isTorchEnabled,
                                onCameraError = viewModel::onCaptureFailed,
                                modifier = modifier
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (uiState.isAnalyzing) {
                LoadingOverlay(text = "Extrayendo datos…")
            }
        }
    }

    if (uiState.showTipsDialog) {
        ScanningTipsDialog(onDismiss = { viewModel.onToggleTips(false) })
    }

    uiState.scannerError?.let { error ->
        OcrErrorDialog(
            error = error,
            onRetry = {
                viewModel.onDismissError()
                viewModel.onConfirmAnalyzePhoto()
            },
            onPickFromGallery = {
                viewModel.onDismissError()
                openGallery()
            },
            onRetake = {
                viewModel.onDismissError()
                viewModel.onRetakePhoto()
            },
            onDismiss = viewModel::onDismissError
        )
    }

    if (uiState.showResultDialog && uiState.hasAnyResult) {
        ScannedResultDialog(
            initialSide = uiState.currentSide,
            frontResult = uiState.frontResult,
            backResult = uiState.backResult,
            onScanOtherSide = viewModel::onScanOtherSide,
            onStartNewScan = viewModel::onStartNewScan,
            onDismiss = viewModel::onDismissResultDialog
        )
    }
}

@Composable
private fun ScannerContent(
    uiState: ScannerUiState,
    onSelectSide: (DocumentSide) -> Unit,
    onCaptureClick: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenTips: () -> Unit,
    onOpenResults: () -> Unit,
    onCutoutChanged: (RectF) -> Unit,
    cameraContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Full-bleed live camera feed
        cameraContent(Modifier.fillMaxSize())

        // 2. Adaptive scrim + ID-1 cutout + Vision Cyan brackets
        if (isLandscape) {
            DocumentFrameOverlay(
                startInset = 208.dp,
                endInset = 160.dp,
                topInset = 62.dp,
                bottomInset = 62.dp,
                onCutoutChanged = onCutoutChanged
            )
        } else {
            DocumentFrameOverlay(
                startInset = 24.dp,
                endInset = 24.dp,
                topInset = 160.dp,
                bottomInset = 200.dp,
                onCutoutChanged = onCutoutChanged
            )
        }

        // 3. Subtle top gradient for crisp readability over camera feed (Portrait only)
        if (!isLandscape) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(184.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.84f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        if (isLandscape) {
            LandscapeScannerOverlay(
                uiState = uiState,
                onSelectSide = onSelectSide,
                onCaptureClick = onCaptureClick,
                onToggleTorch = onToggleTorch,
                onOpenGallery = onOpenGallery,
                onOpenTips = onOpenTips,
                onOpenResults = onOpenResults
            )
        } else {
            PortraitScannerOverlay(
                uiState = uiState,
                onSelectSide = onSelectSide,
                onCaptureClick = onCaptureClick,
                onToggleTorch = onToggleTorch,
                onOpenGallery = onOpenGallery,
                onOpenTips = onOpenTips,
                onOpenResults = onOpenResults
            )
        }
    }
}

@Composable
private fun PortraitScannerOverlay(
    uiState: ScannerUiState,
    onSelectSide: (DocumentSide) -> Unit,
    onCaptureClick: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenTips: () -> Unit,
    onOpenResults: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Minimalist floating header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (uiState.hasAnyResult) {
                    ResultsChip(onClick = onOpenResults)
                } else {
                    Spacer(modifier = Modifier.size(40.dp))
                }

                BrandTitle()

                IconButton(
                    onClick = onOpenTips,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "Consejos de escaneo",
                        tint = TextPrimaryDark
                    )
                }
            }

            Text(
                text = "Alinea tu documento dentro del marco con buena luz y enfoque.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryDark,
                textAlign = TextAlign.Center
            )
        }

        // Bottom side selector + floating 3-button glass dock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DocumentSideSelector(
                selectedSide = uiState.currentSide,
                hasFrontResult = uiState.frontResult != null,
                hasBackResult = uiState.backResult != null,
                onSelectSide = onSelectSide
            )

            Surface(
                shape = RoundedCornerShape(32.dp),
                color = SlateSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TorchButton(
                        isTorchEnabled = uiState.isTorchEnabled,
                        enabled = !uiState.isBusy,
                        onClick = onToggleTorch
                    )
                    ShutterButton(
                        enabled = !uiState.isBusy,
                        onClick = onCaptureClick
                    )
                    GalleryButton(
                        enabled = !uiState.isBusy,
                        onClick = onOpenGallery
                    )
                }
            }
        }
    }
}

@Composable
private fun LandscapeScannerOverlay(
    uiState: ScannerUiState,
    onSelectSide: (DocumentSide) -> Unit,
    onCaptureClick: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenTips: () -> Unit,
    onOpenResults: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        // Left panel: brand, side selector, results chip & tips — completely clear of the center cutout
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(156.dp)
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            BrandTitle()

            // Vertical segmented selector for Frontal / Reverso
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SidePillItem(
                        label = "Frontal",
                        selected = uiState.currentSide == DocumentSide.FRONT,
                        completed = uiState.frontResult != null,
                        onClick = { onSelectSide(DocumentSide.FRONT) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    SidePillItem(
                        label = "Reverso",
                        selected = uiState.currentSide == DocumentSide.BACK,
                        completed = uiState.backResult != null,
                        onClick = { onSelectSide(DocumentSide.BACK) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (uiState.hasAnyResult) {
                    ResultsChip(onClick = onOpenResults)
                }
                Surface(
                    onClick = onOpenTips,
                    shape = CircleShape,
                    color = SlateSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.45f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "Consejos de escaneo",
                            tint = TextPrimaryDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Right rail: compact vertical 3-button glassmorphic capture dock
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SlateSurface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.45f)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp, top = 12.dp, bottom = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TorchButton(
                    isTorchEnabled = uiState.isTorchEnabled,
                    enabled = !uiState.isBusy,
                    onClick = onToggleTorch
                )
                ShutterButton(
                    enabled = !uiState.isBusy,
                    onClick = onCaptureClick,
                    size = 64.dp
                )
                GalleryButton(
                    enabled = !uiState.isBusy,
                    onClick = onOpenGallery
                )
            }
        }
    }
}

@Composable
private fun DocumentSideSelector(
    selectedSide: DocumentSide,
    hasFrontResult: Boolean,
    hasBackResult: Boolean,
    onSelectSide: (DocumentSide) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = SlateSurface.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SidePillItem(
                label = "Frontal",
                selected = selectedSide == DocumentSide.FRONT,
                completed = hasFrontResult,
                onClick = { onSelectSide(DocumentSide.FRONT) }
            )
            SidePillItem(
                label = "Reverso",
                selected = selectedSide == DocumentSide.BACK,
                completed = hasBackResult,
                onClick = { onSelectSide(DocumentSide.BACK) }
            )
        }
    }
}

@Composable
private fun SidePillItem(
    label: String,
    selected: Boolean,
    completed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) VisionCyan.copy(alpha = 0.18f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, VisionCyan.copy(alpha = 0.45f)) else null,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (completed) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = VisionCyan,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) VisionCyan else TextSecondaryDark
            )
        }
    }
}

@Composable
private fun ResultsChip(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = VisionCyan.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, VisionCyan.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = "Ver datos extraídos",
                tint = VisionCyan,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Datos",
                style = MaterialTheme.typography.labelMedium,
                color = VisionCyan
            )
        }
    }
}

@Composable
private fun BrandTitle() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.DocumentScanner,
            contentDescription = null,
            tint = VisionCyan,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = "IDVision",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryDark
        )
    }
}

@Composable
private fun TorchButton(
    isTorchEnabled: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (isTorchEnabled) {
                VisionCyan.copy(alpha = 0.2f)
            } else {
                SlateSurfaceVariant
            },
            contentColor = if (isTorchEnabled) VisionCyan else TextPrimaryDark
        ),
        modifier = Modifier.size(48.dp)
    ) {
        Icon(
            imageVector = if (isTorchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
            contentDescription = "Linterna"
        )
    }
}

@Composable
private fun GalleryButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = SlateSurfaceVariant,
            contentColor = TextPrimaryDark
        ),
        modifier = Modifier.size(48.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.PhotoLibrary,
            contentDescription = "Elegir de galería"
        )
    }
}

@Composable
private fun ShutterButton(
    enabled: Boolean,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 72.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .border(
                width = 3.dp,
                color = if (enabled) VisionCyan else SlateBorder,
                shape = CircleShape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(if (enabled) TextPrimaryDark else SlateSurfaceVariant)
        )
    }
}

@Composable
private fun LoadingOverlay(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun CameraPermissionPlaceholder(
    isPermanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val iconBadge: @Composable () -> Unit = {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            modifier = Modifier.size(84.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPermanentlyDenied) {
                        Icons.Rounded.Settings
                    } else {
                        Icons.Rounded.CameraAlt
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
    }

    val textAndAction: @Composable (Alignment.Horizontal, TextAlign) -> Unit = { alignment, align ->
        Column(
            horizontalAlignment = alignment,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isPermanentlyDenied) {
                    "Permiso de cámara bloqueado"
                } else {
                    "Permiso de cámara requerido"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = align
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isPermanentlyDenied) {
                    "Rechazaste el acceso a la cámara. Este permiso es indispensable para que IDVision pueda escanear documentos; actívalo manualmente en los ajustes de la app."
                } else {
                    "IDVision necesita acceso a la cámara sí o sí para leer y extraer los datos de tu identificación."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = align
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = if (isPermanentlyDenied) onOpenSettings else onRequestPermission,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = if (isPermanentlyDenied) "Abrir ajustes" else "Conceder permiso"
                )
            }
        }
    }

    if (isLandscape) {
        Row(
            modifier = modifier
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 48.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            iconBadge()
            Spacer(modifier = Modifier.width(32.dp))
            Box(modifier = Modifier.weight(1f, fill = false)) {
                textAndAction(Alignment.Start, TextAlign.Start)
            }
        }
    } else {
        Column(
            modifier = modifier
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            iconBadge()
            Spacer(modifier = Modifier.height(20.dp))
            textAndAction(Alignment.CenterHorizontally, TextAlign.Center)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    startActivity(intent)
}

@Preview(name = "Portrait", showBackground = true, showSystemUi = true)
@Composable
private fun ScannerContentPortraitPreview() {
    IDVisionTheme {
        ScannerContent(
            uiState = ScannerUiState(),
            onSelectSide = {},
            onCaptureClick = {},
            onToggleTorch = {},
            onOpenGallery = {},
            onOpenTips = {},
            onOpenResults = {},
            onCutoutChanged = {},
            cameraContent = { modifier ->
                Box(modifier = modifier.background(Color(0xFF334155)))
            }
        )
    }
}

@Preview(
    name = "Landscape",
    showBackground = true,
    showSystemUi = true,
    device = "spec:width=891dp,height=411dp,orientation=landscape"
)
@Composable
private fun ScannerContentLandscapePreview() {
    IDVisionTheme {
        ScannerContent(
            uiState = ScannerUiState(currentSide = DocumentSide.BACK, isTorchEnabled = true),
            onSelectSide = {},
            onCaptureClick = {},
            onToggleTorch = {},
            onOpenGallery = {},
            onOpenTips = {},
            onOpenResults = {},
            onCutoutChanged = {},
            cameraContent = { modifier ->
                Box(modifier = modifier.background(Color(0xFF334155)))
            }
        )
    }
}

@Preview(name = "Permission - Dark", showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Permission - Light", showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun CameraPermissionPlaceholderPreview() {
    IDVisionTheme {
        CameraPermissionPlaceholder(
            isPermanentlyDenied = false,
            onRequestPermission = {},
            onOpenSettings = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}
