package app.sinceus.ui

import androidx.compose.runtime.Composable
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.time_value
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun timeText(t: LocalTime): String =
    stringResource(Res.string.time_value, t.hour.toString().padStart(2, '0') + ":" + t.minute.toString().padStart(2, '0'))

@Composable
actual fun is24Hour(): Boolean = true
