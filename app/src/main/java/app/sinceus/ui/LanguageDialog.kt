package app.sinceus.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.sinceus.AppLanguage
import app.sinceus.R
import java.text.NumberFormat
import java.util.Locale
import org.jetbrains.compose.resources.stringResource

/** Auswahl der App-Sprache */
@Composable
internal fun LanguageDialog(current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val openWeb = rememberOpenWeb()
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Language, null) },
        title = { Text(stringResource(R.string.language)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                // "Wie das Handy" oben, dann die Sprachen von Lian, dann die von Freiwilligen übersetzten
                val (own, community) = AppLanguage.OPTIONS.filter { it.isNotEmpty() }.partition { it in AppLanguage.SOURCE }
                LanguageRow("", current, onPick)
                if (own.isNotEmpty()) {
                    GroupTitle(stringResource(R.string.language_group_own))
                    own.forEach { LanguageRow(it, current, onPick) }
                }
                if (community.isNotEmpty()) {
                    GroupTitle(stringResource(R.string.language_group_community))
                    community.forEach { LanguageRow(it, current, onPick) }
                    Text(
                        stringResource(R.string.language_community_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp),
                    )
                    TextButton(onClick = { openWeb(Links.WEBLATE) }) {
                        Text(stringResource(R.string.help_translate))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Überschrift einer Sprachgruppe in der Auswahl */
@Composable
private fun GroupTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 12.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
}

/** Eine Sprache zum Antippen, bei übersetzten Sprachen mit dem Übersetzungsstand dahinter */
@Composable
private fun LanguageRow(tag: String, current: String, onPick: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = tag == current, role = Role.RadioButton) { onPick(tag) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = tag == current, onClick = null, modifier = Modifier.padding(14.dp))
        Text(languageLabel(tag), Modifier.weight(1f))
        // Wie weit die Übersetzung ist, damit man sieht, wenn eine Sprache hinterherhinkt
        AppLanguage.PROGRESS[tag]?.takeIf { tag !in AppLanguage.SOURCE }?.let { pct ->
            Text(
                NumberFormat.getPercentInstance(LocalConfiguration.current.locales[0]).format(pct / 100.0),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp),
            )
        }
    }
}

/** Sprachen stehen immer in ihrer eigenen Sprache da, damit man sie auch in der falschen Sprache findet */
@Composable
internal fun languageLabel(tag: String) =
    if (tag.isEmpty()) {
        stringResource(R.string.language_system)
    } else {
        Locale.forLanguageTag(tag).let { locale -> locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) } }
    }
