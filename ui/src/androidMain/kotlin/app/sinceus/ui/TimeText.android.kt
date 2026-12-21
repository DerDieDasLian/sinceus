package app.sinceus.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.time_value
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toJavaLocalTime
import org.jetbrains.compose.resources.stringResource
import java.time.ZoneId
import java.util.Date

@Composable
actual fun timeText(t: LocalTime): String {
    val context = LocalContext.current
    val date = Date.from(java.time.LocalDate.now().atTime(t.toJavaLocalTime()).atZone(ZoneId.systemDefault()).toInstant())
    return stringResource(Res.string.time_value, DateFormat.getTimeFormat(context).format(date))
}

@Composable
actual fun is24Hour(): Boolean = DateFormat.is24HourFormat(LocalContext.current)
