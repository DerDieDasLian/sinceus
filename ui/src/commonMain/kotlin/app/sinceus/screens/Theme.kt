package app.sinceus.screens

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import app.sinceus.ui.AppColorThemes
import app.sinceus.ui.LocalAccent
import app.sinceus.ui.LocalExpressive
import app.sinceus.ui.fontTypography

/**
 * Farbthema der App auf iPhone und Desktop, wie LoveTheme auf Android. Systemfarben (Material You)
 * gibt es dort nicht, [colors] fällt dann auf das Weinrot zurück.
 */
@Composable
fun SinceUsTheme(colors: String = "", font: String = "", expressive: Boolean = false, content: @Composable () -> Unit) {
    val theme = AppColorThemes.find(colors)
    val scheme = if (isSystemInDarkTheme()) theme.dark else theme.light
    MaterialTheme(colorScheme = scheme, typography = fontTypography(font) ?: Typography()) {
        // Standard-Textfarbe passend zum Hintergrund, sonst ist Text ohne eigene Farbe im Dunkelmodus schwarz
        CompositionLocalProvider(
            LocalContentColor provides scheme.onBackground,
            LocalAccent provides theme.accent,
            LocalExpressive provides expressive,
            content = content,
        )
    }
}
