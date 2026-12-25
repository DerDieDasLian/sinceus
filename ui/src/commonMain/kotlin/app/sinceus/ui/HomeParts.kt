package app.sinceus.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sinceus.data.BirthdayMath
import app.sinceus.data.FunFacts
import app.sinceus.data.LoveMath
import app.sinceus.data.LoveSettings
import app.sinceus.data.Milestone
import app.sinceus.data.MilestoneKind
import app.sinceus.data.MomentMath
import app.sinceus.data.Names
import app.sinceus.data.RelationKind
import app.sinceus.data.YearRecapMath
import app.sinceus.data.YearReview
import app.sinceus.data.YearReviewMath
import app.sinceus.data.dateWithWeekday
import app.sinceus.data.daysBetween
import app.sinceus.data.formatNumber
import app.sinceus.data.isAfter
import app.sinceus.data.longDate
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.day_after_tomorrow
import app.sinceus.ui.res.in_days
import app.sinceus.ui.res.names_more
import app.sinceus.ui.res.ok
import app.sinceus.ui.res.share
import app.sinceus.ui.res.special_today
import app.sinceus.ui.res.tomorrow
import app.sinceus.ui.res.upcoming
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Bausteine der Startseite, auf jeder Plattform gleich. Die Startseite selbst steht noch in der App.

/** Herzfarbe der gezeigten Beziehung, wenn sie eine eigene Farbe hat; sonst die des Farbthemas */
fun LoveSettings.heartTint(): Color? =
    if (showAll) null else relationship.color?.let { RelationshipColors.getOrNull(it) }

@Composable
fun NamesOverlay(settings: LoveSettings, modifier: Modifier = Modifier) {
    val all = if (settings.showAll) settings.people.map { it.name } else settings.memberNames()
    // Viele Namen: die ersten drei und „und 11 weitere“, antippen zeigt alle (Issue #180)
    val (names, more) = Names.shorten(all)
    var showAll by rememberSaveable { mutableStateOf(false) }
    Column(modifier.padding(start = 24.dp, end = 24.dp, bottom = 48.dp)) {
        NamesRow(
            names,
            if (all.size > 2) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayMedium,
            heart = if (all.size > 2) 24.dp else 30.dp,
            kind = if (settings.showAll) RelationKind.LOVE else settings.relationship.kind,
            tint = settings.heartTint(),
        )
        if (more > 0) {
            Text(
                stringResource(Res.string.names_more, more),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White.copy(alpha = 0.85f),
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clickable(role = Role.Button) { showAll = true },
            )
        }
    }
    if (showAll) {
        AlertDialog(
            onDismissRequest = { showAll = false },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    all.forEach { Text(it, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 6.dp)) }
                }
            },
            confirmButton = { TextButton(onClick = { showAll = false }) { Text(stringResource(Res.string.ok)) } },
        )
    }
}

/** Namen mit schlagendem Herz dazwischen (bei Freundschaft und Familie ein anderes Symbol); bei mehr als zwei Menschen mit Zeilenumbruch */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NamesRow(
    names: List<String>,
    style: TextStyle,
    heart: Dp,
    modifier: Modifier = Modifier,
    kind: RelationKind = RelationKind.LOVE,
    tint: Color? = null,
    color: Color = Color.White,
) {
    FlowRow(modifier, itemVerticalAlignment = Alignment.CenterVertically) {
        names.forEachIndexed { i, name ->
            if (i > 0) BeatingHeart(Modifier.padding(horizontal = heart * 0.4f), size = heart, icon = kind.icon, tint = tint)
            Text(name, style = style, color = color, maxLines = 1)
        }
    }
}

@Composable
fun BeatingHeart(modifier: Modifier = Modifier, size: Dp = 30.dp, icon: ImageVector = Icons.Rounded.Favorite, tint: Color? = null) {
    // Mit "Animationen entfernen" am Handy bleibt das Herz still
    val beat = if (animationsEnabled()) {
        rememberInfiniteTransition(label = "heart").animateFloat(
            initialValue = 1f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
            label = "beat",
        )
    } else {
        null
    }
    val pride = LocalPrideMonth.current
    Icon(
        icon,
        contentDescription = null,
        tint = if (pride) Color.White else tint ?: LocalAccent.current.heart,
        modifier = modifier
            .size(size)
            // Der Schlag wird erst beim Zeichnen gelesen, so baut nicht jedes Bild den Bildschirm neu auf
            .graphicsLayer {
                val scale = beat?.value ?: 1f
                scaleX = scale
                scaleY = scale
            }
            .then(if (pride) Modifier.rainbow() else Modifier),
    )
}

/** Karte mit Regenbogenstreifen: Pride-Gruß auf der Startseite, "Für jede Liebe" in den Einstellungen */
@Composable
fun RainbowCard(title: String, text: String) {
    Card(
        shape = cardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(Brush.horizontalGradient(PrideColors)),
        )
        Column(Modifier.padding(20.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
fun CounterCard(label: String, big: String, unit: String, sub: String, onShare: () -> Unit) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(label.uppercase(), style = LabelCaps, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        big,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        unit,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, bottom = 12.dp),
                    )
                }
                Text(sub, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(
                onClick = onShare,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            ) {
                Icon(
                    Icons.Rounded.IosShare,
                    contentDescription = stringResource(Res.string.share),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun StatTile(modifier: Modifier, value: String, label: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun TodayBanner(lines: List<String>) {
    Card(
        shape = cardShape(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            if (LocalExpressive.current) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(BlobShape(Blob.Burst))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Celebration, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(26.dp))
                }
            } else {
                Icon(Icons.Rounded.Celebration, contentDescription = null, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(stringResource(Res.string.special_today), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

/** Die nächsten besonderen Tage, jeweils mit den Namen der Beziehung, wenn es mehrere gibt */
@Composable
fun UpcomingCard(upcoming: List<Pair<Milestone, String?>>, today: LocalDate) {
    Card(
        shape = cardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 16.dp)) {
            Text(
                stringResource(Res.string.upcoming).uppercase(),
                style = LabelCaps,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            val expressive = LocalExpressive.current
            upcoming.forEachIndexed { index, (m, who) ->
                val inDays = daysBetween(today, m.date)
                // Bildschirmleser lesen Anlass, Datum und Abstand als eine Zeile vor
                Row(
                    Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(if (expressive) 44.dp else 40.dp)
                            .clip(if (expressive) BlobShape(blobFor(index)) else CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            m.kind.icon(),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                    ) {
                        Text(milestoneTitleText(m), style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull(who, dateWithWeekday(m.date)).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        when (inDays) {
                            1L -> stringResource(Res.string.tomorrow)
                            2L -> stringResource(Res.string.day_after_tomorrow)
                            else -> pluralStringResource(Res.plurals.in_days, inDays.toInt(), formatNumber(inDays))
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

private fun MilestoneKind.icon(): ImageVector = when (this) {
    MilestoneKind.YEARS -> Icons.Rounded.Cake
    MilestoneKind.MONTHS -> Icons.Rounded.Favorite
    MilestoneKind.DAYS -> Icons.Rounded.Star
    MilestoneKind.WEEKS -> Icons.Rounded.CalendarMonth
    MilestoneKind.MOMENT -> Icons.Rounded.AutoAwesome
    MilestoneKind.BIRTHDAY -> Icons.Rounded.CardGiftcard
    MilestoneKind.PLANNED -> Icons.Rounded.Event
    MilestoneKind.HALF_LIFE -> Icons.Rounded.HourglassBottom
}
