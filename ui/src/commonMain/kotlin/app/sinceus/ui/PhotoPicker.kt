package app.sinceus.ui

import androidx.compose.runtime.Composable

/**
 * Fotoauswahl des Geräts für mehrere Bilder. Der zurückgegebene Aufruf öffnet sie, [onPicked]
 * bekommt die gewählten Fotos als Pfad oder Link (leer, wenn nichts gewählt wurde).
 */
@Composable
expect fun rememberPhotoPicker(onPicked: (List<String>) -> Unit): () -> Unit
