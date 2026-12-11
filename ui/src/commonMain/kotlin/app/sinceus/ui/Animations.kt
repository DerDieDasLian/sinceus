package app.sinceus.ui

import androidx.compose.runtime.Composable

/**
 * false, wenn am Gerät "Animationen entfernen" (Android) oder "Bewegung reduzieren" (iPhone)
 * eingeschaltet ist. Dann bleiben Herzen still und es gibt kein Konfetti.
 */
@Composable
expect fun animationsEnabled(): Boolean

/**
 * true, solange die App sichtbar ist. Zähler, Diashow und Uhren laufen nur dann weiter,
 * im Hintergrund würden sie nur Akku kosten.
 */
@Composable
expect fun appVisible(): Boolean
