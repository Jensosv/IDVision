package dev.emlabs.idvision.ui.scanner.components

import android.graphics.Bitmap
import android.graphics.RectF
import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.emlabs.idvision.ui.scanner.cropToViewfinderCutout
import dev.emlabs.idvision.ui.scanner.rotateBitmap
import dev.emlabs.idvision.ui.theme.VisionCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class CameraPreviewController {
    internal var previewView: PreviewView? = null
    internal var imageCapture: ImageCapture? = null
    @Volatile
    var normalizedCutoutRect: RectF? = null
    private val captureExecutor = Executors.newSingleThreadExecutor()

    /**
     * Captures a high-resolution frame via CameraX [ImageCapture] in memory,
     * applies sensor rotation, and crops it to the exact cutout box visible
     * inside [DocumentFrameOverlay].
     */
    suspend fun captureDocumentBitmap(): Bitmap? {
        val previewAspectRatio = withContext(Dispatchers.Main.immediate) {
            val view = previewView
            if (view != null && view.width > 0 && view.height > 0) {
                view.width.toFloat() / view.height.toFloat()
            } else {
                null
            }
        }
        val cutout = normalizedCutoutRect

        val capture = imageCapture
        if (capture != null) {
            val imageProxy = takePictureInMemory(capture)
            if (imageProxy != null) {
                return withContext(Dispatchers.Default) {
                    try {
                        val rawBitmap = imageProxy.toBitmap()
                        val rotated = rotateBitmap(rawBitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
                        cropToViewfinderCutout(
                            source = rotated,
                            previewAspectRatio = previewAspectRatio,
                            normalizedCutout = cutout
                        )
                    } finally {
                        imageProxy.close()
                    }
                }
            }
        }

        // Graceful fallback to preview bitmap if ImageCapture is unavailable
        val fallbackBitmap = withContext(Dispatchers.Main.immediate) {
            previewView?.bitmap
        } ?: return null

        return withContext(Dispatchers.Default) {
            cropToViewfinderCutout(
                source = fallbackBitmap,
                previewAspectRatio = previewAspectRatio,
                normalizedCutout = cutout
            )
        }
    }

    private suspend fun takePictureInMemory(capture: ImageCapture): ImageProxy? =
        suspendCancellableCoroutine { continuation ->
            capture.takePicture(
                captureExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        if (continuation.isActive) {
                            continuation.resume(image)
                        } else {
                            image.close()
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        Log.e("CameraPreviewController", "ImageCapture failed", exception)
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
                }
            )
        }

    internal fun shutdown() {
        captureExecutor.shutdown()
    }
}

@Composable
fun rememberCameraPreviewController(): CameraPreviewController {
    val controller = remember { CameraPreviewController() }
    DisposableEffect(controller) {
        onDispose { controller.shutdown() }
    }
    return controller
}

@Composable
fun CameraPreview(
    controller: CameraPreviewController,
    isTorchEnabled: Boolean,
    onCameraError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var camera by remember { mutableStateOf<Camera?>(null) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    val focusRingAlpha = remember { Animatable(0f) }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            focusRingAlpha.snapTo(1f)
            delay(550)
            focusRingAlpha.animateTo(0f, animationSpec = tween(durationMillis = 300))
            focusTapOffset = null
        }
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(controller, previewView) {
        controller.previewView = previewView
        onDispose {
            if (controller.previewView === previewView) {
                controller.previewView = null
            }
        }
    }

    LaunchedEffect(isTorchEnabled, camera) {
        camera?.cameraControl?.enableTorch(isTorchEnabled)
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                boundProvider = cameraProvider

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                controller.imageCapture = imageCapture
                cameraProvider.unbindAll()

                previewView.post {
                    try {
                        val viewPort = previewView.viewPort
                        camera = if (viewPort != null) {
                            val useCaseGroup = UseCaseGroup.Builder()
                                .addUseCase(preview)
                                .addUseCase(imageCapture)
                                .setViewPort(viewPort)
                                .build()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                useCaseGroup
                            )
                        } else {
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture
                            )
                        }
                    } catch (exception: Exception) {
                        Log.e("CameraPreview", "Failed to bind camera use cases", exception)
                        onCameraError("No se pudo iniciar la cámara: ${exception.localizedMessage.orEmpty()}")
                    }
                }
            } catch (exception: Exception) {
                Log.e("CameraPreview", "Failed to get camera provider", exception)
                onCameraError("No se pudo iniciar la cámara: ${exception.localizedMessage.orEmpty()}")
            }
        }

        cameraProviderFuture.addListener(listener, executor)

        onDispose {
            boundProvider?.unbindAll()
            controller.imageCapture = null
            camera = null
        }
    }

    Box(
        modifier = modifier.pointerInput(camera, previewView) {
            detectTapGestures { offset ->
                val activeCamera = camera ?: return@detectTapGestures
                val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                val action = FocusMeteringAction.Builder(
                    point,
                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                )
                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                    .build()
                activeCamera.cameraControl.startFocusAndMetering(action)
                focusTapOffset = offset
            }
        }
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        val tapPoint = focusTapOffset
        if (tapPoint != null && focusRingAlpha.value > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = VisionCyan.copy(alpha = focusRingAlpha.value),
                    radius = 28.dp.toPx(),
                    center = tapPoint,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}
