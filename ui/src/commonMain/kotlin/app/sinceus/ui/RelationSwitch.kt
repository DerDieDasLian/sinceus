package app.sinceus.ui

import app.sinceus.data.ALL_RELATIONSHIPS
import app.sinceus.data.BirthdayMath
import app.sinceus.data.LoveMath
import app.sinceus.data.LoveSettings
import app.sinceus.data.Milestone
import app.sinceus.data.MilestoneKind
import app.sinceus.data.MomentMath
import app.sinceus.data.Names
import app.sinceus.data.Relationship
import app.sinceus.data.isAfter
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.poly_all
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

// Umschalter zwischen den Beziehungen (Poly-Modus), auf jeder Plattform gleich

/** Name einer Beziehung für Auswahl und Listen: die eigene Bezeichnung oder die Namen */
fun LoveSettings.titleOf(r: Relationship): String = r.label.ifBlank { namesOf(r) }

/** Auswahl oben im Titelbild, wenn es mehrere Beziehungen gibt */
@Composable
fun RelationshipSwitch(settings: LoveSettings, onSelect: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SwitchChip(stringResource(Res.string.poly_all), settings.showAll, showIcon = true) { onSelect(ALL_RELATIONSHIPS) }
        settings.relationships.forEach { r ->
            SwitchChip(settings.titleOf(r), !settings.showAll && settings.relationship.id == r.id, dot = settings.colorOf(r)) { onSelect(r.id) }
        }
    }
}

@Composable
private fun SwitchChip(label: String, active: Boolean, showIcon: Boolean = false, dot: Color? = null, onClick: () -> Unit) {
    Row(
        Modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(if (active) Color.White else Color.Black.copy(alpha = 0.35f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) {
            Box(
                Modifier
                    .padding(end = 8.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dot)
                    .border(1.dp, Color.Black.copy(alpha = 0.15f), CircleShape),
            )
        }
        if (showIcon) {
            Icon(
                Icons.Rounded.Groups,
                contentDescription = null,
                tint = if (active) LocalAccent.current.strong else Color.White,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(18.dp),
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) LocalAccent.current.strong else Color.White,
            maxLines = 1,
        )
    }
}
