package app.sinceus.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sinceus.data.formatNumber
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.live_next
import app.sinceus.ui.res.live_show_total
import app.sinceus.ui.res.live_style_clock
import app.sinceus.ui.res.live_style_cookie
import app.sinceus.ui.res.live_style_waves
import app.sinceus.ui.res.share
import org.jetbrains.compose.resources.stringResource

/*
 * Live-Zähler im verspielten Design, in drei Varianten zum Ausprobieren:
 * Keks (Tage groß in einer Form, Sekunden als Wellenring), Uhr (Ziffern-Kacheln) und Wellen (Liste mit Fortschritt).
 * Überall gilt: Antippen zeigt kurz die Gesamtzahl, langes Drücken teilt.
 */

/** Wie viele Einheiten bis zur nächsten größeren: 12 Monate, ca. 30,44 Tage, 24 Stunden, 60 Minuten, 60 Sekunden */
private fun capOf(key: String): Float = when (key) {
    "mo" -> 12f
    "d" -> 30.44f
    "h" -> 24f
    else -> 60f
}

/** Teile einer Zeile: große Zahl und das Wort dazu („153“ und „Tage“) */
@Composable
private fun LiveRow.parts(total: Boolean): Pair<String, String> {
    val n = if (total) this.total else value
    val text = countText(unit, n)
    val number = formatNumber(n)
    return if (text.startsWith(number)) number to text.removePrefix(number).trim() else text to ""
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.liveTap(row: LiveRow, focused: String?, onFocus: (String?) -> Unit, onShare: () -> Unit): Modifier {
    val total = focused == row.key
    return combinedClickable(
        onClickLabel = stringResource(Res.string.live_show_total),
        onClick = { onFocus(if (total) null else row.key) },
        onLongClickLabel = stringResource(Res.string.share),
        onLongClick = onShare,
    )
}

/** Zahl, die beim Wechsel von unten hereinrollt */
@Composable
private fun RollingText(text: String, size: Float, color: Color, key: String, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = text,
        transitionSpec = { (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut()) },
        label = key,
        modifier = modifier,
    ) { t ->
        Text(
            t,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = size.sp, lineHeight = (size * 1.02f).sp, fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** Kleinere Schrift für lange Zahlen, damit nichts umbricht */
private fun fit(text: String, base: Float, longAt: Int = 4): Float =
    if (text.length <= longAt) base else base * longAt / text.length.toFloat() * 1.15f

@Composable
internal fun ExpressiveLive(rows: List<LiveRow>, focused: String?, onFocus: (String?) -> Unit, onShare: () -> Unit) {
    var style by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        StylePicker(style) { style = it }
        Box(Modifier.padding(top = 20.dp)) {
            when (style) {
                0 -> CookieLive(rows, focused, onFocus, onShare)
                1 -> ClockLive(rows, focused, onFocus, onShare)
                else -> WavesLive(rows, focused, onFocus, onShare)
            }
        }
    }
}

/** Nur in der Testversion: Umschalter zwischen den drei Varianten */
@Composable
private fun StylePicker(selected: Int, onSelect: (Int) -> Unit) {
    val accent = LocalAccent.current
    val labels = listOf(Res.string.live_style_cookie, Res.string.live_style_clock, Res.string.live_style_waves)
    Row(
        Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { i, res ->
            val on = i == selected
            Text(
                stringResource(res),
                style = MaterialTheme.typography.labelLarge,
                color = if (on) accent.night else Color.White,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (on) accent.soft else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

/** Variante Keks: Tage groß in einer Keksform, darum die Sekunden als Wellenring, darunter Stunden und Minuten */
@Composable
private fun CookieLive(rows: List<LiveRow>, focused: String?, onFocus: (String?) -> Unit, onShare: () -> Unit) {
    val accent = LocalAccent.current
    val top = rows.filter { it.key == "y" || it.key == "mo" }
    val days = rows.first { it.key == "d" }
    val seconds = rows.first { it.key == "s" }
    val small = rows.filter { it.key == "h" || it.key == "mi" || it.key == "s" }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            top.forEach { row -> Chip(row, focused, onFocus, onShare, strong = false) }
        }
        val total = focused == days.key
        Box(Modifier.padding(top = 16.dp).size(250.dp), contentAlignment = Alignment.Center) {
            WavyRing(seconds.value / 60f, color = accent.soft, track = Color.White.copy(alpha = 0.15f), modifier = Modifier.fillMaxSize())
            BlobBox(
                Blob.Cookie,
                color = accent.soft,
                active = total,
                modifier = Modifier.size(196.dp).liveTap(days, focused, onFocus, onShare),
            ) {
                val (number, word) = days.parts(total)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RollingText(number, fit(number, 72f), accent.night, "d")
                    Text(word, style = MaterialTheme.typography.titleMedium, color = accent.night)
                }
            }
        }
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            small.forEach { row -> Chip(row, focused, onFocus, onShare, strong = row.key == "s") }
        }
    }
}

@Composable
private fun Chip(row: LiveRow, focused: String?, onFocus: (String?) -> Unit, onShare: () -> Unit, strong: Boolean) {
    val accent = LocalAccent.current
    val total = focused == row.key
    val on = total || strong
    val corner by animateFloatAsState(if (total) 12f else 50f, bouncy(), label = "chip")
    Text(
        countText(row.unit, if (total) row.total else row.value),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = if (on) accent.night else Color.White,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(corner.coerceIn(0f, 50f).toInt()))
            .background(if (on) accent.soft else Color.White.copy(alpha = 0.14f))
            .liveTap(row, focused, onFocus, onShare)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

/** Variante Uhr: Tage riesig, Jahre und Monate darüber, darunter Stunden, Minuten und Sekunden als Ziffern-Kacheln */
@Composable
private fun ClockLive(rows: List<LiveRow>, focused: String?, onFocus: (String?) -> Unit, onShare: () -> Unit) {
    val accent = LocalAccent.current
    val top = rows.filter { it.key == "y" || it.key == "mo" }
    val days = rows.first { it.key == "d" }
    val clock = rows.filter { it.key == "h" || it.key == "mi" || it.key == "s" }
    val seconds = rows.first { it.key == "s" }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            top.forEach { row -> Chip(row, focused, onFocus, onShare, strong = false) }
        }
        val total = focused == days.key
        val (number, word) = days.parts(total)
        Column(
            Modifier
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(28.dp))
                .liveTap(days, focused, onFocus, onShare)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RollingText(number, fit(number, 120f, 3), if (total) Color.White else accent.soft, "d")
            Text(word, style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
        BoxWithConstraints(Modifier.padding(top = 20.dp).fillMaxWidth()) {
            val gap = 10.dp
            val tile = minOf(104.dp, (maxWidth - gap * 2) / 3)
            Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(gap)) {
                clock.forEach { row -> ClockTile(row, tile, focused, onFocus, onShare) }
            }
        }
        WavyProgress(
            seconds.value / 60f,
            color = accent.soft,
            track = Color.White.copy(alpha = 0.15f),
            modifier = Modifier.padding(top = 18.dp).width(240.dp).height(18.dp),
        )
    }
}

@Composable
private fun ClockTile(row: LiveRow, size: Dp, focused: String?, onFocus: (String?) -> Unit, onShare: () -> Unit) {
    val accent = LocalAccent.current
    val total = focused == row.key
    val secs = row.key == "s"
    val strong = secs || total
    // Sekunden-Kachel mit schräger Ecke wie bei der Android-Uhr, angetippt wird jede Kachel weicher
    val big by animateFloatAsState(if (total) 48f else if (secs) 40f else 24f, bouncy(), label = "tile")
    val small = if (secs && !total) 10f else 24f
    val shape = RoundedCornerShape(big.dp, small.dp, big.dp, small.dp)
    val number = if (total) formatNumber(row.total) else row.value.toString().padStart(2, '0')
    val word = row.parts(total).second
    Column(
        Modifier
            .size(size, size * 1.18f)
            .clip(shape)
            .background(if (strong) accent.soft else Color.White.copy(alpha = 0.14f))
            .liveTap(row, focused, onFocus, onShare),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        RollingText(number, fit(number, size.value * 0.46f, 2), if (strong) accent.night else Color.White, row.key)
        Text(word, style = MaterialTheme.typography.labelLarge, color = (if (strong) accent.night else Color.White).copy(alpha = 0.85f), maxLines = 1)
    }
}

/** Variante Wellen: jede Einheit eine Zeile mit großer Zahl und einer Welle bis zur nächsten Stufe */
@Composable
private fun WavesLive(rows: List<LiveRow>, focused: String?, onFocus: (String?) -> Unit, onShare: () -> Unit) {
    val accent = LocalAccent.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEachIndexed { i, row ->
            val total = focused == row.key
            val next = rows.getOrNull(i + 1)
            // Fortschritt: wie weit die nächstkleinere Einheit schon ist, bei Sekunden die Sekunde selbst
            val progress = if (next != null) next.value / capOf(next.key) else row.value / 60f
            val (number, word) = row.parts(total)
            val strong = row.key == "d"
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (total) 32.dp else 20.dp))
                    .background(if (total) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                    .liveTap(row, focused, onFocus, onShare)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    RollingText(number, if (strong) 52f else 40f, if (strong || total) accent.soft else Color.White, row.key)
                    Text(
                        word,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                    )
                    if (next != null && !total) {
                        Text(
                            stringResource(Res.string.live_next, countText(row.unit, row.value + 1)),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.7f),
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.weight(1f).padding(bottom = 10.dp),
                        )
                    }
                }
                if (!total) {
                    WavyProgress(
                        progress,
                        color = if (strong) accent.soft else Color.White.copy(alpha = 0.85f),
                        track = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier.fillMaxWidth().height(14.dp),
                        stroke = 5.dp,
                    )
                }
            }
        }
    }
}
