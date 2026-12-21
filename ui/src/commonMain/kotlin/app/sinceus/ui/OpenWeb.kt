package app.sinceus.ui

import androidx.compose.runtime.Composable

/**
 * Öffnet Links im Browser. Die App selbst geht nie ins Internet, es wird nur der Browser geöffnet.
 * Auf Android bevorzugt ein Browser, damit z. B. die GitHub-App ausgefüllte Vorlagen nicht abfängt.
 */
@Composable
expect fun rememberOpenWeb(): (String) -> Unit

/** Feste Adressen für Hilfe, Feedback und die Website */
object Links {
    const val REPO = "https://github.com/DerDieDasLian/sinceus"
    const val MAIL = "contact@sinceus.de"
    const val WEBLATE = "https://hosted.weblate.org/engage/since-us/"
    const val SCOPE = "$REPO/blob/main/SCOPE.md"

    /** Freiwillige Unterstützung, nur in der GitHub- und F-Droid-Version sichtbar */
    const val SUPPORT = "https://opencollective.com/sinceus"

    const val IDEA = "$REPO/issues/new?template=feature_request.yml"

    private const val WEB = "https://sinceus.de/"

    /** Seite der Website auf Deutsch oder Englisch, passend zur Sprache [language] */
    fun page(name: String, language: String): String {
        val de = language == "de"
        return WEB + when (name) {
            "privacy" -> if (de) "privacy-de.html" else "privacy-en.html"
            "imprint" -> if (de) "impressum.html" else "legal-notice.html"
            else -> if (de) "index-de.html" else ""
        }
    }
}
