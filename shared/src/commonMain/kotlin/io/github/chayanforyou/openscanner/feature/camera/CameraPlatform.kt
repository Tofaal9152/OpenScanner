package io.github.chayanforyou.openscanner.feature.camera

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.chayanforyou.openscanner.core.ui.PermissionAccess
import io.github.chayanforyou.openscanner.domain.engine.CameraFrame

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

@Composable
expect fun rememberCameraAccess(): PermissionAccess

/** Holds the phone upright and hides the status bar while the camera is open. */
@Composable
expect fun CaptureWindow()
