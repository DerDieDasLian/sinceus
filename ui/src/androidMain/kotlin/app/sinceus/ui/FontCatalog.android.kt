package app.sinceus.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily

// Android nutzt die Schriften der App selbst (AppFonts.kt), hier sind keine dabei
internal actual val fontsBundled: Boolean = false

@Composable
internal actual fun fontFamily(file: FontFile): FontFamily? = null
