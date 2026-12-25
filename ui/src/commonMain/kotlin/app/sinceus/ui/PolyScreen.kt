package app.sinceus.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.sinceus.data.ALL_RELATIONSHIPS
import app.sinceus.data.BirthdayMath
import app.sinceus.data.LoveMath
import app.sinceus.data.LoveSettings
import app.sinceus.data.Milestone
import app.sinceus.data.MilestoneKind
import app.sinceus.data.MomentMath
import app.sinceus.data.Names
import app.sinceus.data.Relationship
import app.sinceus.data.formatNumber
import app.sinceus.data.isAfter
import app.sinceus.data.mediumDate
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.all_couples_text
import app.sinceus.ui.res.days
import app.sinceus.ui.res.in_days
import app.sinceus.ui.res.poly_title
import app.sinceus.ui.res.pride_title
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Übersicht über alle Beziehungen: wer mit wem, seit wann und was als Nächstes ansteht */
@Composable
fun PolyOverview(settings: LoveSettings, today: LocalDate, onSelect: (String) -> Unit) {
    val moments = if (settings.showMoments) settings.moments else emptyList()
    val todays = settings.relationships.flatMap { r ->
        (LoveMath.milestonesOn(r.startDate, today) + BirthdayMath.halfLifeOn(settings.members(r), r.startDate, today))
            .map { "${settings.namesOf(r)}: ${milestoneMessageText(it)}" }
    } + (
        MomentMath.milestonesOn(moments, today) + BirthdayMath.milestonesOn(settings.people, today) +
            MomentMath.plannedOn(moments, today).map { Milestone(MilestoneKind.PLANNED, 0, today, it.title) }
        )
        .map { milestoneMessageText(it) }
    val upcoming = (
        settings.relationships.flatMap { r -> LoveMath.upcoming(r.startDate, today, 3).map { it to settings.namesOf(r) } } +
            settings.relationships.flatMap { r ->
                BirthdayMath.halfLifeUpcoming(settings.members(r), r.startDate, today).take(3).map { it to settings.namesOf(r) }
            } +
            MomentMath.upcoming(moments, today, 3).map { it to null } +
            BirthdayMath.upcoming(settings.people, today, 3).map { it to null } +
            MomentMath.planned(moments, today, 3).map { it to null }
        )
        .sortedBy { it.first.date }
        .take(6)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        val expressive = LocalExpressive.current
        if (expressive) ExpressiveHero(settings, onSelect, special = todays.isNotEmpty()) else Hero(settings, onSelect)
        Column(
            Modifier
                .offset(y = if (expressive) 16.dp else (-28).dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Wer ausgeblendet ist, fehlt im Bild; mit weniger als zwei Menschen gibt es nichts zu zeigen
            if (settings.people.count { it.inPicture } >= 2) PolyculeCard(settings)
            if (todays.isNotEmpty()) TodayBanner(todays)
            if (LocalPrideMonth.current) {
                RainbowCard(stringResource(Res.string.pride_title), stringResource(Res.string.all_couples_text))
            }
            settings.relationships.forEach { r ->
                RelationshipCard(settings, r, settings.colorOf(r), today) { onSelect(r.id) }
            }
            if (upcoming.isNotEmpty()) UpcomingCard(upcoming, today)
        }
        Spacer(Modifier.height(72.dp))
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

/** Alle Menschen im Kreis, Linien in der Farbe ihrer Beziehung verbinden sie */
@Composable
private fun PolyculeCard(settings: LoveSettings) {
    val people = settings.people.filter { it.inPicture }
    // Bei vielen Menschen wird das Bild höher, Kreise und Namen kleiner (Issue #180)
    val crowded = people.size > CROWDED
    val nodeSize = if (crowded) NODE_SMALL else NODE
    val labelWidth = if (crowded) LABEL_WIDTH_SMALL else LABEL_WIDTH
    val height = when {
        people.size <= 4 -> 230.dp
        people.size <= CROWDED -> 280.dp
        people.size <= 16 -> 340.dp
        else -> 400.dp
    }
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            stringResource(Res.string.poly_title).uppercase(),
            style = LabelCaps,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
        )
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(height)
                .padding(8.dp),
        ) {
            val density = LocalDensity.current
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val node = with(density) { nodeSize.toPx() }
            val labelSpace = with(density) { 40.dp.toPx() }
            val columnWidth = with(density) { labelWidth.toPx() }
            val cx = w / 2
            val cy = (h - labelSpace) / 2 + node / 4
            val radius = min(w / 2 - columnWidth / 2, (h - labelSpace) / 2 - node / 4).coerceAtLeast(node)
            val positions = people.indices.associate { i ->
                val angle = if (people.size == 2) PI * i else -PI / 2 + 2 * PI * i / people.size
                people[i].id to Offset(cx + radius * cos(angle).toFloat(), cy + radius * sin(angle).toFloat())
            }
            val stroke = with(density) { (if (crowded) 3.5.dp else 5.dp).toPx() }
            Canvas(Modifier.fillMaxSize()) {
                settings.relationships.forEach { r ->
                    val points = r.members.mapNotNull { positions[it] }
                    for (a in points.indices) {
                        for (b in a + 1 until points.size) {
                            drawLine(settings.colorOf(r), points[a], points[b], strokeWidth = stroke, cap = StrokeCap.Round)
                        }
                    }
                }
            }
            val expressive = LocalExpressive.current
            people.forEachIndexed { index, p ->
                val pos = positions.getValue(p.id)
                val c = MaterialTheme.colorScheme
                val (nodeBg, nodeFg) = if (expressive) {
                    listOf(c.primaryContainer to c.onPrimaryContainer, c.tertiaryContainer to c.onTertiaryContainer, c.secondaryContainer to c.onSecondaryContainer)[index % 3]
                } else {
                    c.primaryContainer to c.onPrimaryContainer
                }
                Column(
                    Modifier
                        .offset { IntOffset((pos.x - columnWidth / 2).roundToInt(), (pos.y - node / 2).roundToInt()) }
                        .width(labelWidth),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(nodeSize)
                            .clip(if (expressive) BlobShape(blobFor(index)) else CircleShape)
                            .background(nodeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            Names.initial(p.name).dropLast(1),
                            style = if (crowded) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = nodeFg,
                        )
                    }
                    Text(
                        p.name,
                        style = if (crowded) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    // Pronomen nur, solange Platz ist; sie stehen weiter in den Einstellungen
                    if (p.pronouns.isNotBlank() && !crowded) {
                        Text(
                            p.pronouns,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private val NODE = 48.dp
private val LABEL_WIDTH = 88.dp
private val NODE_SMALL = 34.dp
private val LABEL_WIDTH_SMALL = 64.dp

/** Ab so vielen Menschen im Bild wird es enger gezeichnet */
private const val CROWDED = 8

@Composable
private fun RelationshipCard(settings: LoveSettings, r: Relationship, color: Color, today: LocalDate, onClick: () -> Unit) {
    val days = LoveMath.together(r.startDate, today).totalDays
    Card(
        shape = cardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            val expressive = LocalExpressive.current
            Box(
                Modifier
                    .size(if (expressive) 22.dp else 14.dp)
                    .clip(if (expressive) BlobShape(Blob.Cookie) else CircleShape)
                    .background(color),
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
            ) {
                Text(settings.namesOf(r), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    listOfNotNull(
                        r.label.ifBlank { null },
                        stringResource(r.kind.sinceLong, mediumDate(r.startDate)),
                        r.earlier?.let { (k, d) -> stringResource(k.beforeLong, mediumDate(d)) },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                if (r.startDate.isAfter(today)) {
                    pluralStringResource(Res.plurals.in_days, days.toInt(), formatNumber(days))
                } else {
                    countText(Res.plurals.days, days)
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
