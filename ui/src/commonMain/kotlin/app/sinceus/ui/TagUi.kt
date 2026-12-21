package app.sinceus.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Hiking
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sinceus.data.MomentTags
import app.sinceus.data.TagIcons
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.cancel
import app.sinceus.ui.res.delete
import app.sinceus.ui.res.save
import app.sinceus.ui.res.tag_delete
import app.sinceus.ui.res.tag_delete_question
import app.sinceus.ui.res.tag_delete_text
import app.sinceus.ui.res.tag_edit
import app.sinceus.ui.res.tag_icon
import app.sinceus.ui.res.tag_icon_custom
import app.sinceus.ui.res.tag_icon_custom_hint
import app.sinceus.ui.res.tag_icon_none
import app.sinceus.ui.res.tag_name
import org.jetbrains.compose.resources.stringResource

/**
 * Gezeichnete Symbole für Schlagwörter (Issue #121). Die IDs landen in den Einstellungen und
 * Sicherungen, also nie umbenennen. Neue Symbole nur hinten anhängen.
 */
val TagIconSet: List<Pair<String, ImageVector>> = listOf(
    "heart" to Icons.Rounded.Favorite,
    "star" to Icons.Rounded.Star,
    "cake" to Icons.Rounded.Cake,
    "party" to Icons.Rounded.Celebration,
    "gift" to Icons.Rounded.CardGiftcard,
    "plane" to Icons.Rounded.Flight,
    "train" to Icons.Rounded.Train,
    "car" to Icons.Rounded.DirectionsCar,
    "beach" to Icons.Rounded.BeachAccess,
    "hiking" to Icons.Rounded.Hiking,
    "nature" to Icons.Rounded.Park,
    "home" to Icons.Rounded.Home,
    "food" to Icons.Rounded.Restaurant,
    "coffee" to Icons.Rounded.LocalCafe,
    "drinks" to Icons.Rounded.LocalBar,
    "camera" to Icons.Rounded.PhotoCamera,
    "movie" to Icons.Rounded.Movie,
    "music" to Icons.Rounded.MusicNote,
    "games" to Icons.Rounded.SportsEsports,
    "pets" to Icons.Rounded.Pets,
    "relax" to Icons.Rounded.Spa,
    "night" to Icons.Rounded.NightsStay,
    "school" to Icons.Rounded.School,
    "work" to Icons.Rounded.Work,
)

/** Symbole der Schlagwörter für die Zeitleiste, damit sie nicht durch jede Ebene gereicht werden müssen */
val LocalTagIcons = compositionLocalOf { emptyMap<String, String>() }

private fun iconFor(id: String?): ImageVector? = TagIconSet.firstOrNull { it.first == id }?.second

/**
 * Symbol eines Schlagworts: gezeichnetes Symbol, eigener Text (z. B. Emoji) oder,
 * wenn keins gewählt ist, [fallback] (null = nichts zeigen).
 */
@Composable
fun TagSymbol(value: String?, size: Dp, tint: Color, fallback: ImageVector? = null) {
    val custom = TagIcons.custom(value)
    val icon = iconFor(TagIcons.iconId(value)) ?: fallback
    when {
        custom != null -> Text(custom, fontSize = (size.value * 0.9f).sp, maxLines = 1)
        icon != null -> Icon(icon, null, tint = tint, modifier = Modifier.size(size))
    }
}

/** Ein Schlagwort als Chip: antippen zum Filtern bzw. Auswählen, lange drücken zum Bearbeiten. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TagChip(
    tag: String,
    icon: String?,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    selectedFallback: ImageVector? = null,
    fallback: ImageVector? = Icons.Rounded.Sell,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    val content = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
    Surface(
        shape = shape,
        color = if (selected) colors.secondaryContainer else Color.Transparent,
        // outline statt outlineVariant: der Rand muss sich mit 3:1 vom Hintergrund abheben
        border = if (selected) null else BorderStroke(1.dp, colors.outline),
        modifier = Modifier
            .clip(shape)
            // TalkBack sagt sonst nur "Kontrollkästchen", ohne "aktiviert" oder "nicht aktiviert"
            .semantics { toggleableState = ToggleableState(selected) }
            .combinedClickable(
                role = Role.Checkbox,
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = stringResource(Res.string.tag_edit),
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            TagSymbol(icon, 16.dp, content, if (selected) selectedFallback ?: fallback else fallback)
            Text(tag, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
        }
    }
}

/** Schlagwörter eines Moments mit ihren Symbolen, z. B. in der Zeitleiste. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagLine(tags: List<String>, icons: Map<String, String>, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.secondary
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier,
    ) {
        tags.forEach { t ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TagSymbol(icons[MomentTags.key(t)], 14.dp, color)
                Text(t, style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
    }
}

/**
 * Schlagwort bearbeiten (Issues #120 und #121): umbenennen, Symbol wählen oder ein eigenes
 * eintippen (z. B. ein Emoji von der Handy-Tastatur) und löschen. Änderungen gelten für alle Momente.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagEditDialog(
    tag: String,
    icon: String?,
    onSave: (name: String, icon: String?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable(tag) { mutableStateOf(tag) }
    var iconId by rememberSaveable(tag) { mutableStateOf(TagIcons.iconId(icon)) }
    var custom by rememberSaveable(tag) { mutableStateOf(TagIcons.custom(icon).orEmpty()) }
    var confirmDelete by rememberSaveable(tag) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(Res.string.tag_delete_question, tag)) },
            text = { Text(stringResource(Res.string.tag_delete_text)) },
            confirmButton = {
                TextButton(onClick = onDelete) { Text(stringResource(Res.string.delete), color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(Res.string.cancel)) }
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.tag_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= MomentTags.MAX_LENGTH) name = it },
                    label = { Text(stringResource(Res.string.tag_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(Res.string.tag_icon), style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Erstes Feld: kein Symbol
                    IconChoice(
                        selected = iconId == null && custom.isBlank(),
                        label = stringResource(Res.string.tag_icon_none),
                        onClick = {
                            iconId = null
                            custom = ""
                        },
                    ) { Icon(Icons.Rounded.Sell, null, modifier = Modifier.size(20.dp)) }
                    TagIconSet.forEach { (id, vector) ->
                        IconChoice(
                            selected = iconId == id && custom.isBlank(),
                            label = id,
                            onClick = {
                                iconId = id
                                custom = ""
                            },
                        ) { Icon(vector, null, modifier = Modifier.size(20.dp)) }
                    }
                }
                OutlinedTextField(
                    value = custom,
                    onValueChange = {
                        if (it.length <= TagIcons.MAX_CUSTOM) {
                            custom = it
                            if (it.isNotBlank()) iconId = null
                        }
                    },
                    label = { Text(stringResource(Res.string.tag_icon_custom)) },
                    supportingText = { Text(stringResource(Res.string.tag_icon_custom_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { confirmDelete = true }) {
                    Text(stringResource(Res.string.tag_delete), color = colors.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val value = TagIcons.cleanCustom(custom) ?: iconId?.let(TagIcons::icon)
                    onSave(name.trim(), value)
                },
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
    )
}

/** Ein Feld in der Symbol-Auswahl */
@Composable
private fun IconChoice(selected: Boolean, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (selected) colors.secondaryContainer else Color.Transparent)
            .border(1.dp, if (selected) colors.secondary else colors.outline, CircleShape)
            .semantics {
                this.selected = selected
                contentDescription = label
            }
            .clickable(onClickLabel = label, role = Role.RadioButton, onClick = onClick),
    ) {
        content()
    }
}
