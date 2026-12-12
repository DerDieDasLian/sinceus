package app.sinceus.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.sinceus.data.Distance
import app.sinceus.data.Relationship
import app.sinceus.data.formatNumber
import app.sinceus.data.isBefore
import app.sinceus.data.offsetMinutes
import app.sinceus.data.plusDays
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.distance_days
import app.sinceus.ui.res.distance_earlier
import app.sinceus.ui.res.distance_hint_hide
import app.sinceus.ui.res.distance_later
import app.sinceus.ui.res.distance_meeting
import app.sinceus.ui.res.distance_mode
import app.sinceus.ui.res.distance_no_meeting
import app.sinceus.ui.res.distance_same_time
import app.sinceus.ui.res.distance_time
import app.sinceus.ui.res.distance_today
import app.sinceus.ui.res.hours
import app.sinceus.ui.res.minutes
import kotlin.math.abs
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Fernbeziehung: Tage bis zum nächsten Treffen und die Uhrzeit am anderen Ort.
 * Antippen öffnet die Datumsauswahl für das nächste Treffen. Der Hinweis ohne Treffen lässt sich wegklicken,
 * danach zeigt die Karte nur noch die Uhrzeit dort (oder verschwindet, wenn keine Zeitzone eingetragen ist).
 */
@Composable
fun DistanceCard(r: Relationship, today: LocalDate, onSave: (Relationship) -> Unit) {
    var now by remember { mutableStateOf(Clock.System.now()) }
    // Uhr am anderen Ort: läuft nur, solange die App sichtbar ist, und stimmt beim Zurückkommen sofort
    val visible = appVisible()
    LaunchedEffect(visible) {
        while (visible) {
            now = Clock.System.now()
            delay(20_000)
        }
    }
    val days = Distance.daysUntil(r.nextMeeting, today)
    val far = r.farZone?.takeIf(Distance::isZone)?.let { TimeZone.of(it) }
    val hint = days == null && r.meetingHint
    var picking by remember { mutableStateOf(false) }
    if (picking) {
        DateDialog(
            r.nextMeeting?.takeIf { !it.isBefore(today) } ?: today.plusDays(7),
            onDismiss = { picking = false },
            title = Res.string.distance_meeting,
        ) {
            onSave(r.copy(nextMeeting = it))
            picking = false
        }
    }
    // Ohne Treffen, ohne Hinweis und ohne Uhrzeit dort gibt es nichts zu zeigen
    if (days == null && !hint && far == null) return
    Card(
        onClick = { picking = true },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 20.dp, end = if (hint) 8.dp else 20.dp, top = if (hint) 6.dp else 16.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(r.travel.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    stringResource(Res.string.distance_mode).uppercase(),
                    style = LabelCaps,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp),
                )
                if (hint) {
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { onSave(r.copy(meetingHint = false)) }) {
                        Icon(
                            Icons.Rounded.Close,
                            stringResource(Res.string.distance_hint_hide),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            if (days != null || hint) {
                Text(
                    when (days) {
                        null -> stringResource(Res.string.distance_no_meeting)
                        0L -> stringResource(Res.string.distance_today)
                        else -> pluralStringResource(Res.plurals.distance_days, days.toInt(), formatNumber(days))
                    },
                    style = if (days == null) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall,
                    fontWeight = if (days == null) FontWeight.Normal else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(top = if (hint) 0.dp else 6.dp, end = if (hint) 12.dp else 0.dp),
                )
            }
            if (far != null) {
                val here = TimeZone.currentSystemDefault()
                val time = timeText(now.toLocalDateTime(far).time)
                val offset = Distance.offsetMinutes(far, here, now)
                val diff = when {
                    offset == 0 -> stringResource(Res.string.distance_same_time)
                    else -> {
                        val h = abs(offset) / 60
                        val m = abs(offset) % 60
                        val amount = listOfNotNull(
                            h.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.hours, it, formatNumber(it.toLong())) },
                            m.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.minutes, it, formatNumber(it.toLong())) },
                        ).joinToString(" ")
                        stringResource(if (offset > 0) Res.string.distance_later else Res.string.distance_earlier, amount)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                    Icon(Icons.Rounded.Public, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(
                            stringResource(Res.string.distance_time, r.farPlaceName ?: Distance.cityName(far.id), time),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(diff, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
        }
    }
}
