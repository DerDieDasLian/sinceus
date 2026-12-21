package app.sinceus.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
actual fun animationsEnabled(): Boolean = remember { !UIAccessibilityIsReduceMotionEnabled() }

// Fürs Erste immer sichtbar; auf dem iPhone kommt später der Lebenszyklus der App dazu
@Composable
actual fun appVisible(): Boolean = true
