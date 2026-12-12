package app.sinceus.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import java.net.URLEncoder

@Composable
actual fun rememberPlaceOpener(): (String) -> Unit {
    val uris = LocalUriHandler.current
    return { place -> runCatching { uris.openUri("https://www.openstreetmap.org/search?query=" + URLEncoder.encode(place, "UTF-8")) } }
}
