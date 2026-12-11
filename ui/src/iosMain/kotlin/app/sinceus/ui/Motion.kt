package app.sinceus.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
actual fun animationsEnabled(): Boolean = remember { !UIAccessibilityIsReduceMotionEnabled() }
