package app.sinceus.ui

import androidx.compose.runtime.Composable
import java.awt.FileDialog
import java.awt.Frame

@Composable
actual fun rememberPhotoPicker(onPicked: (List<String>) -> Unit): () -> Unit = {
    val dialog = FileDialog(null as Frame?).apply {
        isMultipleMode = true
        setFilenameFilter { _, name -> name.substringAfterLast('.').lowercase() in setOf("jpg", "jpeg", "png", "webp") }
        isVisible = true
    }
    onPicked(dialog.files.map { it.absolutePath })
}
