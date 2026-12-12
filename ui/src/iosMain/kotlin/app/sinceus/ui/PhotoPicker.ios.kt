package app.sinceus.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.writeToFile
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@Composable
actual fun rememberPhotoPicker(onPicked: (List<String>) -> Unit): () -> Unit {
    val current by rememberUpdatedState(onPicked)
    val delegate = remember { PickerDelegate { current(it) } }
    return remember(delegate) { { delegate.present() } }
}

/**
 * Zeigt die Fotoauswahl von iOS. Jedes Foto wird als JPEG in den Zwischenspeicher kopiert,
 * weil HEIC-Dateien nicht überall gelesen werden können; gespeichert wird später eine eigene Kopie.
 */
private class PickerDelegate(private val done: (List<String>) -> Unit) : NSObject(), PHPickerViewControllerDelegateProtocol {
    fun present() {
        val config = PHPickerConfiguration().apply {
            selectionLimit = 0
            filter = PHPickerFilter.imagesFilter
        }
        val picker = PHPickerViewController(configuration = config)
        picker.delegate = this
        topController()?.presentViewController(picker, animated = true, completion = null)
    }

    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val results = didFinishPicking.filterIsInstance<PHPickerResult>()
        if (results.isEmpty()) {
            done(emptyList())
            return
        }
        val paths = arrayOfNulls<String>(results.size)
        var left = results.size
        results.forEachIndexed { i, result ->
            result.itemProvider.loadFileRepresentationForTypeIdentifier("public.image") { url: NSURL?, _ ->
                // Die Datei gilt nur innerhalb dieses Aufrufs, daher sofort umwandeln und ablegen
                paths[i] = url?.path?.let(::toJpeg)
                dispatch_async(dispatch_get_main_queue()) {
                    left--
                    if (left == 0) done(paths.filterNotNull())
                }
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun toJpeg(source: String): String? {
    val image = UIImage.imageWithContentsOfFile(source) ?: return null
    val data = UIImageJPEGRepresentation(image, 0.9) ?: return null
    val dir = NSTemporaryDirectory().trimEnd('/') + "/picked"
    NSFileManager.defaultManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
    val path = "$dir/${NSUUID().UUIDString}.jpg"
    return if (data.writeToFile(path, atomically = true)) path else null
}

private fun topController(): UIViewController? {
    var top = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
}
