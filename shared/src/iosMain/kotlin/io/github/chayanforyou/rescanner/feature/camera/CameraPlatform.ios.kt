package io.github.chayanforyou.rescanner.feature.camera

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.chayanforyou.rescanner.core.ui.topController
import io.github.chayanforyou.rescanner.domain.engine.CameraFrame
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusDenied
import platform.AVFoundation.AVAuthorizationStatusRestricted
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIViewController
import platform.UIKit.attemptRotationToDeviceOrientation
import platform.UIKit.setNeedsUpdateOfSupportedInterfaceOrientations
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun CameraPreview(
    flash: FlashMode,
    onFrame: (read: () -> CameraFrame) -> Unit,
    onCamera: (PhotoCamera?) -> Unit,
    modifier: Modifier,
) {
    val currentOnFrame by rememberUpdatedState(onFrame)
    val currentOnCamera by rememberUpdatedState(onCamera)
    val camera = remember { IosCamera.open { currentOnFrame(it) } }
    DisposableEffect(camera) {
        currentOnCamera(camera)
        camera?.start()
        onDispose { camera?.stop() }
    }
    if (camera == null) return
    LaunchedEffect(flash) { camera.flash = flash }
    UIKitView(factory = { camera.view }, modifier = modifier, properties = UIKitInteropProperties(interactionMode = null))
}

@Composable
actual fun rememberCameraAccess(): CameraAccess {
    var status by remember { mutableStateOf(AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) }
    fun refresh() {
        status = AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)
    }
    LifecycleResumeEffect(Unit) {
        refresh()
        onPauseOrDispose {}
    }
    return CameraAccess(
        granted = status == AVAuthorizationStatusAuthorized,
        refused = status == AVAuthorizationStatusDenied || status == AVAuthorizationStatusRestricted,
        request = { AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { dispatch_async(dispatch_get_main_queue()) { refresh() } } },
        openSettings = {
            NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
                UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null)
            }
        },
    )
}

/** Read by the app delegate, which is where iOS asks which orientations are allowed. */
@OptIn(ExperimentalForeignApi::class)
object CaptureOrientation {
    var portraitOnly = false
        internal set(value) {
            field = value
            if (NSProcessInfo.processInfo.operatingSystemVersion.useContents { majorVersion } >= 16) {
                topController()?.setNeedsUpdateOfSupportedInterfaceOrientations()
            } else {
                UIViewController.attemptRotationToDeviceOrientation()
            }
        }
}

@Composable
actual fun CaptureWindow() {
    DisposableEffect(Unit) {
        CaptureOrientation.portraitOnly = true
        onDispose { CaptureOrientation.portraitOnly = false }
    }
}
