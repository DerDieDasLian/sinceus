package app.sinceus.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import app.sinceus.AppLanguage
import app.sinceus.R
import app.sinceus.data.LoveRepository
import app.sinceus.data.LoveSettings
import app.sinceus.data.MemoryPick
import app.sinceus.ui.LoveTheme
import kotlinx.coroutines.launch

/**
 * Einstellungen des Erinnerungs-Widgets: wie oft es den Moment wechselt (Issue #112).
 * Ab Android 12 über langes Drücken auf das Widget erreichbar, auf älteren Handys erscheint
 * die Seite beim Hinzufügen. Wer sie einfach schließt, behält „einmal am Tag“.
 */
class MemoryWidgetConfig : ComponentActivity() {

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        // Gleich zusagen: Auf älteren Handys würde das Widget sonst beim Schließen nicht angelegt
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_OK, result)

        setContent {
            val settings by produceState<LoveSettings?>(null) { value = LoveRepository(applicationContext).current() }
            LoveTheme(font = settings?.font.orEmpty(), colors = settings?.colors.orEmpty()) {
                MemoryWidgetPage(
                    initial = MemoryRotation.everyHours(this, appWidgetId),
                    onDone = { hours ->
                        MemoryRotation.setEveryHours(this, appWidgetId, hours)
                        lifecycleScope.launch {
                            LoveWidget.refreshMemory(applicationContext)
                            finish()
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun MemoryWidgetPage(initial: Int, onDone: (Int) -> Unit) {
    var chosen by rememberSaveable { mutableIntStateOf(initial) }
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            Text(stringResource(R.string.widget_memory_config_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.widget_memory_config_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MemoryPick.EVERY_HOURS.forEach { hours ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = chosen == hours, role = Role.RadioButton) { chosen = hours }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Der ganze Eintrag ist antippbar, der Knopf selbst nimmt keine eigenen Tipps an
                        RadioButton(selected = chosen == hours, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(intervalLabel(hours), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.widget_memory_config_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = { onDone(chosen) }, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.widget_memory_config_done))
            }
        }
    }
}

@Composable
private fun intervalLabel(hours: Int): String = when (hours) {
    24 -> stringResource(R.string.widget_memory_every_day)
    1 -> stringResource(R.string.widget_memory_every_hour)
    else -> pluralStringResource(R.plurals.widget_memory_every_hours, hours, hours)
}
