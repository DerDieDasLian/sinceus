package app.sinceus.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

// Farbthemen, Standardmotive und Pride-Farben liegen im gemeinsamen Modul ui (Colors.kt)

@Composable
fun LoveTheme(font: String = "", colors: String = "", expressive: Boolean = false, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val (scheme, accent) = remember(colors, dark) {
        // Hier direkt prüfen, damit Lint die Android-Version sieht
        if (colors == AppColorThemes.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val light = dynamicLightColorScheme(context)
            val night = dynamicDarkColorScheme(context)
            (if (dark) night else light) to Accent(
                strong = light.primary,
                heart = lerp(light.primary, night.primary, 0.5f),
                soft = night.primary,
                glow = night.primary,
                night = night.surfaceContainerLowest,
                bar = night.surfaceContainerHigh,
            )
        } else {
            val theme = AppColorThemes.find(colors)
            (if (dark) theme.dark else theme.light) to theme.accent
        }
    }
    val typography = remember(font) { AppFonts.typography(AppFonts.find(font)) }
    MaterialTheme(colorScheme = scheme, typography = typography) {
        // Standard-Textfarbe passend zum Hintergrund, sonst ist Text ohne eigene Farbe im Dunkelmodus schwarz
        CompositionLocalProvider(
            LocalContentColor provides scheme.onBackground,
            LocalAccent provides accent,
        ) { ExpressiveTheme(expressive, content) }
    }
}

