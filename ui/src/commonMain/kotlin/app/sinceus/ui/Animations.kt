package app.sinceus.ui

import androidx.compose.runtime.Composable

/**
 * false, wenn am Gerät "Animationen entfernen" (Android) oder "Bewegung reduzieren" (iPhone)
 * eingeschaltet ist. Dann bleiben Herzen still und es gibt kein Konfetti.
 */
@Composable
expect fun animationsEnabled(): Boolean
