package app.sinceus.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSFileManager
import platform.Foundation.NSLock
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
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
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

/** Längste Seite eines Fotos in der App, wie auf Android (PhotoShrink.MAX_SIDE) */
private const val MAX_SIDE = 2048.0

/** Die Auswahl liefert Fotos parallel; nacheinander umwandeln, damit nie mehrere große Bilder zugleich im Speicher sind */
private val convertLock = NSLock()

@OptIn(ExperimentalForeignApi::class)
private fun toJpeg(source: String): String? {
    convertLock.lock()
    try {
        return autoreleasepool { shrinkToJpeg(source) }
    } finally {
        convertLock.unlock()
    }
}

/**
 * Verkleinert das Foto auf höchstens [MAX_SIDE] Bildpunkte an der längsten Seite und legt es als
 * JPEG ab. Fotos vom iPhone haben sonst oft 12 bis 48 Megapixel und damit viele MB pro Foto.
 * Das Zeichnen dreht das Bild zugleich richtig herum.
 */
@OptIn(ExperimentalForeignApi::class)
private fun shrinkToJpeg(source: String): String? {
    val image = UIImage.imageWithContentsOfFile(source) ?: return null
    val (width, height) = image.size.useContents { width to height }
    if (width <= 0.0 || height <= 0.0) return null
    val scale = min(1.0, MAX_SIDE / max(width, height))
    val target = if (scale < 1.0) {
        val w = floor(width * scale)
        val h = floor(height * scale)
        val format = UIGraphicsImageRendererFormat().apply {
            // Bildpunkte statt Punkte: sonst wäre das Ergebnis auf dem iPhone zwei- bis dreimal so groß
            this.scale = 1.0
            opaque = true
        }
        UIGraphicsImageRenderer(size = CGSizeMake(w, h), format = format).imageWithActions { _ ->
            image.drawInRect(CGRectMake(0.0, 0.0, w, h))
        }
    } else {
        image
    }
    val data = UIImageJPEGRepresentation(target, 0.9) ?: return null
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
