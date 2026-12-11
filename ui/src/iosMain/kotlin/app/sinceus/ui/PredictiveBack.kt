package app.sinceus.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

// Ohne Zurück-Geste des Systems: die Seite bleibt einfach stehen
@Composable
actual fun rememberBackPreview(enabled: Boolean, stays: Boolean, onBack: () -> Unit): BackPreview = remember { BackPreview() }
