package app.sinceus.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sinceus.data.LiveSpan
import app.sinceus.data.LoveSettings
import app.sinceus.data.RelationKind
import app.sinceus.data.formatNumber
import app.sinceus.data.isAfter
import app.sinceus.data.liveSpan
import app.sinceus.data.now
import app.sinceus.data.nowMillis
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.days
import app.sinceus.ui.res.hours
import app.sinceus.ui.res.live_hint
import app.sinceus.ui.res.live_show_total
import app.sinceus.ui.res.live_together
import app.sinceus.ui.res.live_until
import app.sinceus.ui.res.minutes
import app.sinceus.ui.res.months
import app.sinceus.ui.res.seconds
import app.sinceus.ui.res.share
import app.sinceus.ui.res.share_text
import app.sinceus.ui.res.years
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.stringResource

/** So lange bleibt eine angetippte Gesamtzahl stehen */
private const val FOCUS_MS = 4000L

private data class LiveRow(val key: String, val value: Long, val unit: PluralStringResource, val total: Long)

private fun LiveSpan.rows(): List<LiveRow> = buildList {
    if (years > 0) add(LiveRow("y", years.toLong(), Res.plurals.years, years.toLong()))
    add(LiveRow("mo", months.toLong(), Res.plurals.months, totalMonths))
    add(LiveRow("d", days.toLong(), Res.plurals.days, totalDays))
    add(LiveRow("h", hours.toLong(), Res.plurals.hours, totalHours))
    add(LiveRow("mi", minutes.toLong(), Res.plurals.minutes, totalMinutes))
    add(LiveRow("s", seconds.toLong(), Res.plurals.seconds, totalSeconds))
}

/** Sekundengenauer Live-Zähler auf eurem (weichgezeichneten) Foto. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiveScreen(
    all: LoveSettings,
    active: Boolean,
    now: LocalDateTime? = null,
    onShare: (LoveSettings, LocalDate, String) -> Unit = { _, _, _ -> },
) {
    // Bei „Alle“ lässt sich oben wählen, welche Beziehung live gezählt wird
    var shownId by rememberSaveable { mutableStateOf(all.relationships.first().id) }
    val settings = if (all.showAll) {
        all.copy(selected = all.relationships.firstOrNull { it.id == shownId }?.id ?: all.relationships.first().id)
    } else {
        all
    }
    var current by remember { mutableStateOf(now ?: LocalDateTime.now()) }
    // Nur zählen, solange die Seite gezeigt wird und die App sichtbar ist
    val visible = appVisible()
    LaunchedEffect(active, visible, now) {
        while (active && visible && now == null) {
            current = LocalDateTime.now()
            delay(1000 - nowMillis() % 1000)
        }
    }
    val start = settings.startDateTime
    val future = start > current
    val span = liveSpan(start, current)
    // Angetippte Zeile zeigt kurz die Gesamtzahl, die anderen werden solange weichgezeichnet
    var focused by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(focused) {
        if (focused != null) {
            delay(FOCUS_MS)
            focused = null
        }
    }
    // Teilen als Bild, mit den aktuellen Live-Werten als Begleittext
    val parts = span.rows().filter { it.value > 0 }.map { countText(it.unit, it.value) }
    val shareText = stringResource(Res.string.share_text, settings.names, parts.joinToString(", "))
    val shareLive = { onShare(settings, current.date, shareText) }

    Box(
        Modifier
            .fillMaxSize()
            .background(LocalAccent.current.night),
    ) {
        CouplePhoto(
            settings,
            Modifier
                .fillMaxSize()
                .blur(28.dp)
                .alpha(0.55f),
        )
        Box(
            Modifier
                .fillMaxSize()
                // Dunkel genug, damit weiße Schrift auch auf sehr hellen Fotos lesbar bleibt
                .background(Color.Black.copy(alpha = 0.6f)),
        )
        FloatingHearts()

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (all.showAll) {
                RelationshipPicker(all, settings.relationship.id, onPick = { shownId = it })
            }
            NamesRow(settings.memberNames(), MaterialTheme.typography.headlineSmall, heart = 22.dp, kind = settings.relationship.kind, tint = settings.heartTint())
            Text(
                stringResource(
                    when {
                        future -> Res.string.live_until
                        settings.relationship.kind == RelationKind.LOVE -> Res.string.live_together
                        else -> settings.relationship.kind.forLabel
                    },
                ).uppercase(),
                style = LabelCaps,
                color = LocalAccent.current.soft,
                modifier = Modifier.padding(top = 32.dp, bottom = 16.dp),
            )
            val showTotal = stringResource(Res.string.live_show_total)
            val shareLabel = stringResource(Res.string.share)
            if (LocalExpressive.current) {
                ExpressiveLive(span.rows(), focused, onFocus = { focused = it }, onShare = shareLive)
            } else {
                span.rows().forEach { row ->
                    val total = focused == row.key
                    val dimmed = focused != null && !total
                    // Weichzeichnen: die Schrift wird unsichtbar, nur ihr weicher Schatten bleibt stehen.
                    // Funktioniert auf allen Android-Versionen (Modifier.blur erst ab Android 12).
                    val soft by animateFloatAsState(if (dimmed) 1f else 0f, tween(350), label = "soft")
                    val text = countText(row.unit, if (total) row.total else row.value)
                    AnimatedContent(
                        targetState = text,
                        transitionSpec = {
                            (slideInVertically { it / 2 } + fadeIn()) togetherWith
                                (slideOutVertically { -it / 2 } + fadeOut())
                        },
                        label = row.key,
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClickLabel = showTotal,
                                onClick = { focused = if (total) null else row.key },
                                onLongClickLabel = shareLabel,
                                onLongClick = shareLive,
                            ),
                    ) { t ->
                        val base = if (total) LocalAccent.current.soft else Color.White
                        Text(
                            t,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 40.sp,
                                shadow = if (soft > 0f) {
                                    Shadow(base.copy(alpha = 0.85f * soft), Offset.Zero, blurRadius = 42f * soft)
                                } else {
                                    null
                                },
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = base.copy(alpha = 1f - soft),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = shareLive,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                modifier = Modifier.padding(top = 32.dp),
            ) {
                Icon(Icons.Rounded.IosShare, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(stringResource(Res.string.share), color = Color.White, modifier = Modifier.padding(start = 8.dp))
            }
            Text(
                stringResource(Res.string.live_hint),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

/** Langsam aufsteigende, halbtransparente Herzen im Hintergrund (auch im Momente-Tab, Issue #122). */
@Composable
fun FloatingHearts(tint: Color = LocalAccent.current.glow.copy(alpha = 0.16f)) {
    // Reine Dekoration: mit "Animationen entfernen" am Handy fällt sie weg
    if (!animationsEnabled()) return
    val transition = rememberInfiniteTransition(label = "hearts")
    // x-Position (Anteil der Breite), Größe, Dauer, Versatz
    val hearts = remember {
        listOf(
            listOf(0.08f, 34f, 14000f, 0.0f), listOf(0.26f, 22f, 11000f, 0.5f),
            listOf(0.45f, 44f, 17000f, 0.2f), listOf(0.63f, 26f, 12500f, 0.75f),
            listOf(0.82f, 38f, 15500f, 0.35f), listOf(0.92f, 20f, 10000f, 0.9f),
            listOf(0.35f, 18f, 9000f, 0.65f), listOf(0.72f, 30f, 13000f, 0.1f),
        )
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight
        hearts.forEachIndexed { i, (x, size, duration, phase) ->
            val progress = transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(duration.toInt(), easing = LinearEasing), RepeatMode.Restart),
                label = "heart$i",
            )
            // Position und Deckkraft werden erst beim Zeichnen gelesen: so bewegt sich nur das Herz,
            // statt dass jedes Bild den ganzen Live-Zähler neu aufbaut
            Icon(
                Icons.Rounded.Favorite,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .offset(x = w * x, y = h - size.dp)
                    .size(size.dp)
                    .graphicsLayer {
                        val p = (progress.value + phase) % 1f
                        translationY = -h.toPx() * p
                        alpha = 1f - p
                    },
            )
        }
    }
}

/** Auswahl der Beziehung im Live-Zähler, wenn auf der Startseite „Alle“ gewählt ist. */
@Composable
private fun RelationshipPicker(all: LoveSettings, current: String, onPick: (String) -> Unit) {
    // Passen alle Namen nebeneinander, stehen sie in der Mitte, sonst lässt sich die Reihe wischen
    Box(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            all.relationships.forEach { r ->
                val on = r.id == current
                Text(
                    all.namesOf(r),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) LocalAccent.current.night else Color.White,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (on) LocalAccent.current.soft else Color.White.copy(alpha = 0.15f))
                        .clickable { onPick(r.id) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/**
 * Live-Zähler im verspielten Design: jede Zahl in einer eigenen Form, die Sekunden als Wellenring.
 * Antippen zeigt wie gewohnt kurz die Gesamtzahl.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveLive(rows: List<LiveRow>, focused: String?, onFocus: (String?) -> Unit, onShare: () -> Unit) {
    val accent = LocalAccent.current
    val tiles = rows.filter { it.key != "s" }
    val seconds = rows.firstOrNull { it.key == "s" }
    val showTotal = stringResource(Res.string.live_show_total)
    val shareLabel = stringResource(Res.string.share)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (tiles.size >= 5) 3 else 2
        val gap = 12.dp
        val tile = minOf(if (columns == 3) 108.dp else 140.dp, (maxWidth - gap * (columns - 1)) / columns)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap)) {
            tiles.chunked(columns).forEachIndexed { r, line ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    line.forEachIndexed { c, row ->
                        val i = r * columns + c
                        val total = focused == row.key
                        val value = if (total) row.total else row.value
                        val text = countText(row.unit, value)
                        val number = formatNumber(value)
                        val word = if (text.startsWith(number)) text.removePrefix(number).trim() else ""
                        val strong = i % 3 == 0 || total
                        BlobBox(
                            blobFor(i),
                            color = if (strong) accent.soft else Color.White.copy(alpha = 0.14f),
                            active = total,
                            modifier = Modifier
                                .size(tile)
                                .combinedClickable(
                                    onClickLabel = showTotal,
                                    onClick = { onFocus(if (total) null else row.key) },
                                    onLongClickLabel = shareLabel,
                                    onLongClick = onShare,
                                ),
                        ) {
                            val ink = if (strong) accent.night else Color.White
                            val big = if (word.isEmpty()) text else number
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    big,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = (tile.value * if (big.length > 4) 0.2f else 0.36f).sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = ink,
                                    maxLines = 1,
                                )
                                if (word.isNotEmpty()) {
                                    Text(word, style = MaterialTheme.typography.labelLarge, color = ink.copy(alpha = 0.85f), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
            if (seconds != null) {
                val text = countText(seconds.unit, seconds.value)
                val number = formatNumber(seconds.value)
                Box(Modifier.padding(top = 8.dp).size(150.dp), contentAlignment = Alignment.Center) {
                    WavyRing(
                        seconds.value / 60f,
                        color = accent.soft,
                        track = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier.fillMaxSize(),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(number, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = accent.soft)
                        Text(text.removePrefix(number).trim(), style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }
    }
}
