package io.github.chayanforyou.rescanner.feature.camera

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.chayanforyou.rescanner.domain.engine.CameraFrame

class PhotoException(message: String) : Exception(message)

interface PhotoCamera {
    /** Writes one full-size photo to [targetPath], or throws [PhotoException]. */
    suspend fun takePhoto(targetPath: String)
}

/**
 * The live picture of the rear camera, fitted inside [modifier].
 * [onCamera] gets the camera once it runs, or null when this device has none.
 */
@Composable
expect fun CameraPreview(
    flash: FlashMode,
    onFrame: (read: () -> CameraFrame) -> Unit,
    onCamera: (PhotoCamera?) -> Unit,
    modifier: Modifier = Modifier,
)

class CameraAccess(val granted: Boolean, val refused: Boolean, val request: () -> Unit, val openSettings: () -> Unit)

@Composable
expect fun rememberCameraAccess(): CameraAccess

/** Holds the phone upright and hides the status bar while the camera is open. */
@Composable
expect fun CaptureWindow()
