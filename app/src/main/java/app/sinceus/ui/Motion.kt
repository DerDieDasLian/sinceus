package app.sinceus.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

// animationsEnabled() liegt im gemeinsamen Modul ui (Animations.kt). Dateinamen dort nie
// gleich wie hier wählen: gleiches Paket, sonst überdecken sich die Klassen beim Bauen.

/**
 * true, solange die App sichtbar ist. Zähler, Diashow und Uhren laufen nur dann weiter,
 * im Hintergrund würden sie nur Akku kosten.
 */
@Composable
internal fun appVisible(): Boolean {
    val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    return state.isAtLeast(Lifecycle.State.STARTED)
}
