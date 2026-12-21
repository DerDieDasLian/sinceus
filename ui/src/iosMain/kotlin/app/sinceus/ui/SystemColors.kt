package app.sinceus.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

internal actual fun systemColorsAvailable(): Boolean = false

@Composable
internal actual fun systemColorScheme(dark: Boolean): ColorScheme? = null
