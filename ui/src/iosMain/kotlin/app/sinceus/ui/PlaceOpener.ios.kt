package app.sinceus.ui

import androidx.compose.runtime.Composable
import platform.Foundation.NSCharacterSet
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.URLQueryAllowedCharacterSet
import platform.Foundation.stringByAddingPercentEncodingWithAllowedCharacters
import platform.UIKit.UIApplication

@Composable
actual fun rememberPlaceOpener(): (String) -> Unit = { place ->
    @Suppress("CAST_NEVER_SUCCEEDS")
    val query = (place as NSString).stringByAddingPercentEncodingWithAllowedCharacters(NSCharacterSet.URLQueryAllowedCharacterSet)
    NSURL.URLWithString("maps://?q=" + (query ?: ""))?.let {
        UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null)
    }
}
