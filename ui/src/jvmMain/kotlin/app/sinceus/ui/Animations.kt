package app.sinceus.ui

import androidx.compose.runtime.Composable

@Composable
actual fun animationsEnabled(): Boolean = true

// Fürs Erste immer sichtbar; auf dem iPhone kommt später der Lebenszyklus der App dazu
@Composable
actual fun appVisible(): Boolean = true
