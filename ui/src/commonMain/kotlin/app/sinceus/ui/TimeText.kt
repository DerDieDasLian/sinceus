package app.sinceus.ui

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalTime

/** Uhrzeit im Format des Geräts (12/24 Stunden), z. B. „09:00 Uhr“ oder „9:00 AM“ */
@Composable
expect fun timeText(t: LocalTime): String
