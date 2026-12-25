package app.sinceus.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sinceus.data.LoveSettings
import app.sinceus.data.Milestone
import app.sinceus.data.MilestoneKind
import app.sinceus.data.Names
import app.sinceus.data.RelationKind
import app.sinceus.data.daysBetween
import app.sinceus.data.formatNumber
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.day_after_tomorrow
import app.sinceus.ui.res.in_days
import app.sinceus.ui.res.share
import app.sinceus.ui.res.tomorrow
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Bausteine der Startseite im verspielten Design (Vorschau)

/** Sticker-Farbe wie das „New“ im Pixel-Video, gut lesbar mit dunkler Schrift */
private val StickerColor = Color(0xFFFFE08A)
private val StickerInk = Color(0xFF3A0712)

/** Titel im verspielten Design: Foto in Keksform, darunter die Namen. Antippen lässt die Form kurz zur Blüte werden. */
@Composable
fun ExpressiveHero(settings: LoveSettings, onSelect: (String) -> Unit, special: Boolean) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (settings.relationships.size > 1) {
            RelationshipSwitch(settings, onSelect)
        } else {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Spacer(Modifier.height(20.dp))
        }
        var tapped by rememberSaveable { mutableStateOf(false) }
        val morph by animateFloatAsState(if (tapped) 1f else 0f, bouncy(), label = "photo")
        Box(
            Modifier
                .padding(top = 8.dp)
                .fillMaxWidth(0.74f)
                .widthIn(max = 340.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(BlobShape(Blob.Cookie, Blob.Flower, morph.coerceIn(-0.2f, 1.2f), morph * 30f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tapped = !tapped },
            ) {
                HeroPhoto(settings, Modifier.fillMaxSize())
            }
            // An besonderen Tagen klebt ein Sticker am Foto
            if (special) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 14.dp, y = (-6).dp)
                        .size(84.dp)
                        .graphicsLayer { rotationZ = 12f }
                        .clip(BlobShape(Blob.Burst))
                        .background(StickerColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Celebration, contentDescription = null, tint = StickerInk, modifier = Modifier.size(36.dp))
                }
            }
        }
        val all = if (settings.showAll) settings.people.map { it.name } else settings.memberNames()
        val (names, _) = Names.shorten(all)
        NamesRow(
            names,
            if (names.size > 2) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
            heart = 26.dp,
            kind = if (settings.showAll) RelationKind.LOVE else settings.relationship.kind,
            tint = settings.heartTint(),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 18.dp, start = 24.dp, end = 24.dp),
        )
    }
}

/** Die Tage riesig und fett, ohne Karte drumherum */
@Composable
fun BigCounter(label: String, big: String, unit: String, sub: String, onShare: () -> Unit) {
    val size = when {
        big.length <= 3 -> 128.sp
        big.length <= 5 -> 100.sp
        else -> 76.sp
    }
    Box(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label.uppercase(), style = LabelCaps, color = MaterialTheme.colorScheme.primary)
            Text(
                big,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = size,
                    lineHeight = size,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.04f * size.value).sp,
                ),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(
                listOf(unit, sub).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        IconButton(onClick = onShare, modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(Icons.Rounded.IosShare, contentDescription = stringResource(Res.string.share), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Wie viele Tage ein Abschnitt bis zu diesem besonderen Tag ungefähr dauert, für die Welle */
private fun Milestone.span(): Long = when (kind) {
    MilestoneKind.WEEKS -> 7
    MilestoneKind.MONTHS -> 30
    MilestoneKind.DAYS -> 100
    else -> 365
}

/** Nächster besonderer Tag mit Welle, die sich bis dahin füllt */
@Composable
fun NextWaveCard(m: Milestone, today: LocalDate) {
    val inDays = daysBetween(today, m.date)
    val progress = 1f - (inDays.toFloat() / m.span().coerceAtLeast(inDays + 1))
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    milestoneTitleText(m),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    when (inDays) {
                        0L -> ""
                        1L -> stringResource(Res.string.tomorrow)
                        2L -> stringResource(Res.string.day_after_tomorrow)
                        else -> pluralStringResource(Res.plurals.in_days, inDays.toInt(), formatNumber(inDays))
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            WavyProgress(
                progress,
                color = MaterialTheme.colorScheme.primary,
                track = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .height(20.dp),
            )
        }
    }
}

/** Monate, Wochen und Stunden in drei bunten Kacheln mit verschiedenen Ecken */
@Composable
fun ExpressiveStats(values: List<Pair<String, String>>) {
    val c = MaterialTheme.colorScheme
    val looks = listOf(
        Triple(RoundedCornerShape(50), c.primaryContainer, c.onPrimaryContainer),
        Triple(RoundedCornerShape(14.dp), c.tertiaryContainer, c.onTertiaryContainer),
        Triple(RoundedCornerShape(topStart = 28.dp, topEnd = 8.dp, bottomEnd = 28.dp, bottomStart = 8.dp), c.secondaryContainer, c.onSecondaryContainer),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        values.forEachIndexed { i, (value, label) ->
            val (shape, bg, fg) = looks[i % looks.size]
            Column(
                Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(bg)
                    .semantics(mergeDescendants = true) {}
                    .padding(vertical = 14.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
                Text(label, style = MaterialTheme.typography.labelMedium, color = fg)
            }
        }
    }
}

/** Umschalter als Pille wie die Leiste unten, z. B. Liste und Kalender bei den Momenten */
@Composable
fun PillToggle(options: List<Pair<ImageVector, String>>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .selectableGroup()
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, (icon, label) ->
            val active = i == selected
            val source = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .springPress(source)
                    .clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .selectable(selected = active, interactionSource = source, indication = ripple(), role = Role.Tab) { onSelect(i) }
                    .animateContentSize(bouncy())
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                val tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = tint,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}
