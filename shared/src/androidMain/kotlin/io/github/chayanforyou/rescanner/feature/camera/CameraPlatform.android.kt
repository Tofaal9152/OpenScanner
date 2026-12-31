package io.github.chayanforyou.rescanner.feature.camera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.media.MediaActionSound
import android.net.Uri
import android.provider.Settings
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.Camera2Config
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraXConfig
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ExperimentalCameraProviderConfiguration
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.chayanforyou.rescanner.core.ui.activity
import io.github.chayanforyou.rescanner.domain.engine.CameraFrame
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private val FRAME_SIZE = android.util.Size(640, 480)

@Composable
actual fun CameraPreview(
    flash: FlashMode,
    onFrame: (read: () -> CameraFrame) -> Unit,
    onCamera: (PhotoCamera?) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnFrame by rememberUpdatedState(onFrame)
    val currentOnCamera by rememberUpdatedState(onCamera)
    val controller = remember(context) { scanController(context) }
    val preview = remember(context) {
        PreviewView(context).apply {
            // A SurfaceView would not follow the screen's enter and exit animations.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FIT_CENTER
            this.controller = controller
        }
    }
    var ready by remember { mutableStateOf(false) }

    DisposableEffect(controller, lifecycleOwner) {
        val frames = Executors.newSingleThreadExecutor()
        val main = ContextCompat.getMainExecutor(context)
        var disposed = false
        controller.initializationFuture.addListener({
            if (disposed) return@addListener
            val cameraInfo = try {
                if (controller.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) controller.bindToLifecycle(lifecycleOwner)
                controller.cameraInfo
            } catch (_: RuntimeException) {
                null
            }
            ready = cameraInfo != null
            if (cameraInfo != null) {
                controller.setImageAnalysisAnalyzer(frames) { image ->
                    image.use {
                        val degrees = cameraInfo.getSensorRotationDegrees(preview.display?.rotation ?: Surface.ROTATION_0)
                        currentOnFrame { it.toFrame(degrees / 90) }
                    }
                }
            }
            currentOnCamera(if (ready) ControllerCamera(controller, context) else null)
        }, main)
        onDispose {
            disposed = true
            controller.clearImageAnalysisAnalyzer()
            controller.unbind()
            frames.shutdown()
        }
    }
    LaunchedEffect(flash, ready) {
        if (!ready) return@LaunchedEffect
        controller.imageCaptureFlashMode = when (flash) {
            FlashMode.On -> ImageCapture.FLASH_MODE_ON
            FlashMode.Auto -> ImageCapture.FLASH_MODE_AUTO
            FlashMode.Off, FlashMode.Torch -> ImageCapture.FLASH_MODE_OFF
        }
        controller.enableTorch(flash == FlashMode.Torch)
    }
    AndroidView({ preview }, modifier)
}

// Only the rear camera is used. Looking for the others too makes the start slower, by seconds when one of them is broken.
@OptIn(ExperimentalCameraProviderConfiguration::class)
private val useRearCameraOnly by lazy {
    ProcessCameraProvider.configureInstance(
        CameraXConfig.Builder.fromConfig(Camera2Config.defaultConfig())
            .setAvailableCamerasLimiter(CameraSelector.DEFAULT_BACK_CAMERA).build(),
    )
}

private fun scanController(context: Context) = useRearCameraOnly.let { LifecycleCameraController(context) }.apply {
    setEnabledUseCases(CameraController.IMAGE_CAPTURE or CameraController.IMAGE_ANALYSIS)
    val fourByThree = AspectRatioStrategy(AspectRatio.RATIO_4_3, AspectRatioStrategy.FALLBACK_RULE_AUTO)
    previewResolutionSelector = ResolutionSelector.Builder().setAspectRatioStrategy(fourByThree).build()
    imageCaptureResolutionSelector = ResolutionSelector.Builder().setAspectRatioStrategy(fourByThree)
        .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY).build()
    imageAnalysisResolutionSelector = ResolutionSelector.Builder().setAspectRatioStrategy(fourByThree)
        .setResolutionStrategy(ResolutionStrategy(FRAME_SIZE, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)).build()
    imageAnalysisOutputImageFormat = ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888
    imageCaptureMode = ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
}

private fun ImageProxy.toFrame(quarterTurns: Int): CameraFrame {
    val plane = planes[0]
    val bytes = ByteArray(plane.buffer.remaining()).also(plane.buffer::get)
    return CameraFrame(bytes, width, height, plane.rowStride, quarterTurns, blueFirst = false)
}

private class ControllerCamera(private val controller: CameraController, private val context: Context) : PhotoCamera {
    private val sound = MediaActionSound()

    override suspend fun takePhoto(targetPath: String) = suspendCancellableCoroutine { result ->
        val callback = object : ImageCapture.OnImageSavedCallback {
            override fun onCaptureStarted() = sound.play(MediaActionSound.SHUTTER_CLICK)
            override fun onImageSaved(output: ImageCapture.OutputFileResults) = result.resume(Unit)
            override fun onError(exception: ImageCaptureException) =
                result.resumeWithException(PhotoException(exception.message ?: "Capture failed"))
        }
        try {
            controller.takePicture(
                ImageCapture.OutputFileOptions.Builder(File(targetPath)).build(), ContextCompat.getMainExecutor(context), callback,
            )
        } catch (e: IllegalStateException) {
            result.resumeWithException(PhotoException(e.message ?: "Camera is not ready"))
        }
    }
}

@Composable
actual fun rememberCameraAccess(): CameraAccess {
    val context = LocalContext.current
    fun isGranted() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(isGranted()) }
    var refused by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        refused = !it
    }
    LifecycleResumeEffect(Unit) {
        granted = isGranted()
        onPauseOrDispose {}
    }
    return CameraAccess(
        granted, refused,
        request = { launcher.launch(Manifest.permission.CAMERA) },
        openSettings = {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
        },
    )
}

@Composable
actual fun CaptureWindow() {
    val view = LocalView.current
    DisposableEffect(view) {
        val activity = view.context.activity() ?: return@DisposableEffect onDispose {}
        val bars = WindowCompat.getInsetsController(activity.window, view)
        val orientation = activity.requestedOrientation
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        bars.hide(WindowInsetsCompat.Type.statusBars())
        onDispose {
            activity.requestedOrientation = orientation
            bars.show(WindowInsetsCompat.Type.statusBars())
        }
    }
}
