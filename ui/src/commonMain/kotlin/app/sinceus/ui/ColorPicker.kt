package app.sinceus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.colors_custom
import app.sinceus.ui.res.colors_custom_hue
import app.sinceus.ui.res.colors_custom_summary
import app.sinceus.ui.res.colors_system
import app.sinceus.ui.res.colors_system_summary
import app.sinceus.ui.res.colors_title
import app.sinceus.ui.res.done
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/** Name des gewählten Farbthemas für die Zeile in den Einstellungen */
@Composable
fun colorsLabel(id: String): String =
    if (id == AppColorThemes.SYSTEM && AppColorThemes.systemAvailable) {
        stringResource(Res.string.colors_system)
    } else {
        stringResource(AppColorThemes.find(id).name)
    }

/**
 * Auswahl des Farbthemas. Ein Tipp färbt die ganze App sofort um, so sieht man direkt, wie es wirkt.
 * "Eigene Farbe" dreht das Wein-Thema auf einen frei gewählten Farbton, so bleibt alles gut lesbar.
 * Die Systemfarben (Material You) gibt es erst ab Android 12.
 */
@Composable
fun ColorsDialog(selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    val dark = isSystemInDarkTheme()
    val customHue = AppColorThemes.customHue(selected)
    val current = when {
        selected == AppColorThemes.SYSTEM && AppColorThemes.systemAvailable -> AppColorThemes.SYSTEM
        customHue != null -> CUSTOM
        else -> AppColorThemes.find(selected).id
    }
    // Letzter eigener Farbton, damit er beim Hin- und Herwechseln erhalten bleibt
    var hue by rememberSaveable { mutableFloatStateOf((customHue ?: DEFAULT_CUSTOM_HUE).toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Palette, null) },
        title = { Text(stringResource(Res.string.colors_title)) },
        text = {
            val hueLabel = stringResource(Res.string.colors_custom_hue)
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                AppColorThemes.all.forEach { theme ->
                    val scheme = if (dark) theme.dark else theme.light
                    ColorsOption(
                        name = stringResource(theme.name),
                        summary = null,
                        background = scheme.primaryContainer,
                        heart = theme.accent.heart,
                        selected = theme.id == current,
                        onClick = { onSelect(theme.id) },
                    )
                }
                val custom = AppColorThemes.custom(hue.roundToInt())
                ColorsOption(
                    name = stringResource(Res.string.colors_custom),
                    summary = stringResource(Res.string.colors_custom_summary),
                    background = (if (dark) custom.dark else custom.light).primaryContainer,
                    heart = custom.accent.heart,
                    selected = current == CUSTOM,
                    onClick = { onSelect(AppColorThemes.customId(hue.roundToInt())) },
                )
                if (current == CUSTOM) {
                    Slider(
                        value = hue,
                        onValueChange = { hue = it },
                        onValueChangeFinished = { onSelect(AppColorThemes.customId(hue.roundToInt())) },
                        valueRange = 0f..359f,
                        colors = SliderDefaults.colors(
                            thumbColor = custom.accent.heart,
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .padding(start = 8.dp, end = 8.dp)
                            .background(Brush.horizontalGradient(rainbow(dark)), CircleShape)
                            .semantics { contentDescription = hueLabel },
                    )
                }
                systemColorScheme(dark)?.let { scheme ->
                    ColorsOption(
                        name = stringResource(Res.string.colors_system),
                        summary = stringResource(Res.string.colors_system_summary),
                        background = scheme.primaryContainer,
                        heart = scheme.primary,
                        selected = current == AppColorThemes.SYSTEM,
                        onClick = { onSelect(AppColorThemes.SYSTEM) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.done)) } },
    )
}

private const val CUSTOM = "custom"

/** Startfarbton für die eigene Farbe: ein Türkis */
private const val DEFAULT_CUSTOM_HUE = 190

/** Leiste hinter dem Regler: alle Farbtöne in der Helligkeit der Herzen */
private fun rainbow(dark: Boolean): List<Color> = (0..12).map { i ->
    val theme = AppColorThemes.custom(i * 30)
    if (dark) theme.dark.primary else theme.accent.heart
}

@Composable
private fun ColorsOption(
    name: String,
    summary: String?,
    background: Color,
    heart: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Box(
            Modifier
                .padding(start = 12.dp)
                .size(36.dp)
                .clip(CircleShape)
                .background(background)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Favorite, null, tint = heart, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.padding(start = 12.dp)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            if (summary != null) {
                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
