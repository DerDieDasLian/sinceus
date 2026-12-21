package app.sinceus.ui

import androidx.compose.runtime.Composable

/** Sucht einen Ort in der Karten-App des Geräts (Since Us selbst braucht dafür kein Internet) */
@Composable
expect fun rememberPlaceOpener(): (String) -> Unit
