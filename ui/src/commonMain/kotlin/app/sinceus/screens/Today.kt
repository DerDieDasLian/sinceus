package app.sinceus.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import app.sinceus.data.now
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate

/**
 * Der heutige Tag für iPhone und Desktop. Das iPhone lässt Apps oft tagelang im Hintergrund
 * offen; ohne Nachsehen stünden Zähler und geplante Mitteilungen dann noch auf einem alten Tag.
 * Darum schaut die App jede halbe Minute nach und immer, wenn sie wieder nach vorne kommt.
 */
object Today {
    private val state = mutableStateOf(LocalDate.now())

    val value: LocalDate get() = state.value

    /** Neu nachsehen, z. B. wenn die App wieder vorne ist */
    fun refresh() {
        val now = LocalDate.now()
        if (now != state.value) state.value = now
    }
}

/** Hält [Today] aktuell, solange die App läuft (auch über Mitternacht) */
@Composable
fun TodayTicker() {
    LaunchedEffect(Unit) {
        while (true) {
            Today.refresh()
            delay(CHECK_MS)
        }
    }
}

private const val CHECK_MS = 30_000L
