package io.github.chayanforyou.rescanner.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerConfigurationSelectionOrdered
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.popoverPresentationController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_group_create
import platform.darwin.dispatch_group_enter
import platform.darwin.dispatch_group_leave
import platform.darwin.dispatch_group_notify

private const val MAX_IMAGES = 50L

internal fun topController(): UIViewController? {
    val windows = UIApplication.sharedApplication.windows.filterIsInstance<UIWindow>()
    var top = (windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull())?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
}

// UIKit derives the icon colour from what lies behind the status bar.
@Composable
actual fun LightStatusBarIcons(light: Boolean) = Unit

@Composable
actual fun rememberImagePicker(onPicked: (List<String>) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onPicked)
    // The picker holds its delegate weakly, so it has to be remembered here.
    val delegate = remember { PickerDelegate { callback(it) } }
    return {
        val configuration = PHPickerConfiguration().apply {
            selectionLimit = MAX_IMAGES
            selection = PHPickerConfigurationSelectionOrdered
            filter = PHPickerFilter.imagesFilter
        }
        val picker = PHPickerViewController(configuration)
        picker.delegate = delegate
        topController()?.presentViewController(picker, animated = true, completion = null)
    }
}

@OptIn(ExperimentalForeignApi::class)
private class PickerDelegate(private val onPicked: (List<String>) -> Unit) :
    NSObject(), PHPickerViewControllerDelegateProtocol {

    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val results = didFinishPicking.filterIsInstance<PHPickerResult>()
        if (results.isEmpty()) return
        val copies = arrayOfNulls<String>(results.size)
        val group = dispatch_group_create()
        results.forEachIndexed { i, result ->
            dispatch_group_enter(group)
            result.itemProvider.loadFileRepresentationForTypeIdentifier("public.image") { url, _ ->
                // The provided file disappears when this block returns.
                val target = NSURL.fileURLWithPath(NSTemporaryDirectory() + NSUUID().UUIDString)
                val copied = url != null && NSFileManager.defaultManager.copyItemAtURL(url, target, null)
                dispatch_async(dispatch_get_main_queue()) {
                    if (copied) copies[i] = target.absoluteString
                    dispatch_group_leave(group)
                }
            }
        }
        dispatch_group_notify(group, dispatch_get_main_queue()) {
            copies.filterNotNull().takeIf { it.isNotEmpty() }?.let(onPicked)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberFileSharer(): (paths: List<String>, mimeType: String) -> Unit = remember {
    { paths, _ ->
        val host = topController()
        val sheet = UIActivityViewController(paths.map { NSURL.fileURLWithPath(it) }, null)
        // iPad shows the sheet as a popover and crashes without an anchor.
        host?.view?.let { view ->
            sheet.popoverPresentationController?.sourceView = view
            sheet.popoverPresentationController?.sourceRect = CGRectMake(0.0, 0.0, 1.0, 1.0)
        }
        host?.presentViewController(sheet, animated = true, completion = null)
    }
}

@Composable
actual fun rememberFileSaver(onResult: (saved: Boolean?) -> Unit): (paths: List<String>, mimeType: String) -> Unit {
    val callback by rememberUpdatedState(onResult)
    val delegate = remember { SaveDelegate { callback(it) } }
    return { paths, _ ->
        val picker = UIDocumentPickerViewController(forExportingURLs = paths.map { NSURL.fileURLWithPath(it) }, asCopy = true)
        picker.delegate = delegate
        topController()?.presentViewController(picker, animated = true, completion = null)
    }
}

private class SaveDelegate(private val onResult: (Boolean?) -> Unit) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) = onResult(true)

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = onResult(null)
}
