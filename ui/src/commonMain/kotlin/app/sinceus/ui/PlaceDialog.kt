package app.sinceus.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import app.sinceus.data.Distance
import app.sinceus.data.Places
import app.sinceus.data.utcLabel
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.cancel
import app.sinceus.ui.res.distance_place_country
import app.sinceus.ui.res.distance_place_country_pick
import app.sinceus.ui.res.distance_place_country_search
import app.sinceus.ui.res.distance_place_map
import app.sinceus.ui.res.distance_place_missing
import app.sinceus.ui.res.distance_place_name
import app.sinceus.ui.res.distance_place_own
import app.sinceus.ui.res.distance_place_zone
import app.sinceus.ui.res.distance_place_zone_other
import app.sinceus.ui.res.distance_place_zone_search
import app.sinceus.ui.res.distance_zone
import app.sinceus.ui.res.distance_zone_none
import app.sinceus.ui.res.distance_zone_search
import app.sinceus.ui.res.save
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.stringResource

/** Karte mit allen Zeitzonen auf sinceus.de, für alle, die ihre Zeitzone nicht kennen */
private fun mapUrl(language: String) =
    if (language == "de") "https://sinceus.de/timezones-de.html" else "https://sinceus.de/timezones.html"

/**
 * Auswahl des Orts der anderen Seite: Suche in der eingebauten Städteliste. Wer seinen Ort nicht
 * findet, legt ihn selbst an (Name, Land und Zeitzone). [onPick] bekommt Zeitzone und Ortsnamen,
 * null = gleiche Zeit wie hier.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
fun ZoneDialog(current: String?, currentPlace: String?, onDismiss: () -> Unit, onPick: (String?, String) -> Unit) {
    val language = Locale.current.language
    var places by remember { mutableStateOf<List<Places.Place>?>(null) }
    LaunchedEffect(Unit) { places = Places.load { Res.readBytes("files/cities.txt").decodeToString() } }
    var query by remember { mutableStateOf("") }
    var own by remember { mutableStateOf(false) }
    val now = remember { Clock.System.now() }
    val hits by produceState(emptyList<Places.Hit>(), query, places) {
        val list = places ?: return@produceState
        delay(120) // erst suchen, wenn kurz nicht getippt wird
        value = withContext(Dispatchers.Default) { Places.search(list, query) }
    }
    val clear = ListItemDefaults.colors(containerColor = Color.Transparent)

    if (own && places != null) {
        OwnPlaceDialog(
            initialName = query.trim(),
            places = places!!,
            onDismiss = { own = false },
            onSave = { zone, name -> onPick(zone, name) },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.distance_zone)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    query,
                    { query = it },
                    placeholder = { Text(stringResource(Res.string.distance_zone_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (places == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    if (query.isBlank()) {
                        item {
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.distance_zone_none)) },
                                trailingContent = { RadioButton(selected = current == null, onClick = { onPick(null, "") }) },
                                colors = clear,
                                modifier = Modifier.clickable { onPick(null, "") },
                            )
                        }
                        if (current != null) {
                            item {
                                ListItem(
                                    headlineContent = { Text(currentPlace ?: Distance.cityName(current)) },
                                    supportingContent = { Text(Distance.utcLabel(TimeZone.of(current), now)) },
                                    trailingContent = { RadioButton(selected = true, onClick = onDismiss) },
                                    colors = clear,
                                    modifier = Modifier.clickable(onClick = onDismiss),
                                )
                            }
                        }
                    }
                    items(hits) { hit ->
                        val p = hit.place
                        ListItem(
                            headlineContent = { Text(hit.shown) },
                            supportingContent = {
                                Text(Places.countryName(p.country, language) + " · " + Distance.utcLabel(TimeZone.of(p.zone), now))
                            },
                            colors = clear,
                            modifier = Modifier.clickable { onPick(p.zone, hit.shown) },
                        )
                    }
                    if (places != null) {
                        item {
                            ListItem(
                                headlineContent = {
                                    Text(
                                        stringResource(if (query.isBlank()) Res.string.distance_place_own else Res.string.distance_place_missing),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                leadingContent = { Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary) },
                                colors = clear,
                                modifier = Modifier.clickable { own = true },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Eigener Ort: Name eingeben, Land wählen, und bei Ländern mit mehreren Zeitzonen die passende */
@Composable
private fun OwnPlaceDialog(initialName: String, places: List<Places.Place>, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    val language = Locale.current.language
    val uriHandler = LocalUriHandler.current
    var name by remember { mutableStateOf(initialName) }
    var country by remember { mutableStateOf<String?>(null) }
    var zone by remember { mutableStateOf<String?>(null) }
    var pickCountry by remember { mutableStateOf(false) }
    var pickAnyZone by remember { mutableStateOf(false) }
    val now = remember { Clock.System.now() }
    val zones = remember(country) {
        country?.let { c ->
            Places.zonesOf(places, c).sortedBy { TimeZone.of(it.zone).offsetAt(now).totalSeconds }
        }.orEmpty()
    }
    // Neues Land: dessen einzige Zeitzone vorschlagen, sonst eine aus der Liste wählen lassen
    LaunchedEffect(zones) { zone = zones.singleOrNull()?.zone }
    val clear = ListItemDefaults.colors(containerColor = Color.Transparent)

    if (pickCountry) {
        CountryDialog(places, onDismiss = { pickCountry = false }) {
            country = it
            pickCountry = false
        }
        return
    }
    if (pickAnyZone) {
        AnyZoneDialog(places, current = zone, onDismiss = { pickAnyZone = false }) {
            zone = it
            pickAnyZone = false
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.distance_place_own)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name,
                    { name = it.take(40) },
                    label = { Text(stringResource(Res.string.distance_place_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.distance_place_country)) },
                    supportingContent = {
                        Text(
                            country?.let { Places.countryName(it, language) } ?: stringResource(Res.string.distance_place_country_pick),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    colors = clear,
                    modifier = Modifier.clickable { pickCountry = true },
                )
                val chosen = zone
                if (chosen != null && zones.none { it.zone == chosen }) {
                    // Frei gewählte Zeitzone, die nicht zum Land gehört
                    Text(
                        stringResource(Res.string.distance_place_zone) + ": " + Distance.utcLabel(TimeZone.of(chosen), now) +
                            " (" + Distance.cityName(chosen) + ")",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                } else if (zones.size > 1) {
                    Text(stringResource(Res.string.distance_place_zone), style = MaterialTheme.typography.titleSmall)
                    LazyColumn(Modifier.heightIn(max = 220.dp)) {
                        items(zones, key = { it.zone }) { z ->
                            ListItem(
                                headlineContent = { Text(Distance.utcLabel(TimeZone.of(z.zone), now)) },
                                supportingContent = { Text(z.city) },
                                trailingContent = { RadioButton(selected = zone == z.zone, onClick = { zone = z.zone }) },
                                colors = clear,
                                modifier = Modifier.clickable { zone = z.zone },
                            )
                        }
                    }
                } else if (zones.size == 1) {
                    Text(
                        stringResource(Res.string.distance_place_zone) + ": " + Distance.utcLabel(TimeZone.of(zones[0].zone), now),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                if (country != null) {
                    TextButton(onClick = { pickAnyZone = true }) {
                        Text(stringResource(Res.string.distance_place_zone_other))
                    }
                }
                Box(Modifier.fillMaxWidth()) {
                    TextButton(onClick = { uriHandler.openUri(mapUrl(language)) }) {
                        Icon(Icons.Rounded.Map, null)
                        Text(stringResource(Res.string.distance_place_map), Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            val z = zone
            TextButton(
                enabled = name.isNotBlank() && z != null,
                onClick = { if (z != null) onSave(z, name.trim()) },
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Alle Zeitzonen zur freien Wahl, nach Abstand zur Weltzeit sortiert, mit Suche nach Stadt oder „UTC+5“ */
@Composable
private fun AnyZoneDialog(places: List<Places.Place>, current: String?, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val now = remember { Clock.System.now() }
    val all = remember {
        places.asSequence()
            .filter { Distance.isZone(it.zone) }
            .distinctBy { it.zone }
            .map { Places.Zone(it.zone, it.name) }
            .sortedWith(compareBy({ TimeZone.of(it.zone).offsetAt(now).totalSeconds }, { it.city }))
            .toList()
    }
    var query by remember { mutableStateOf("") }
    val shown = remember(query, all) {
        val q = Places.fold(query).replace(" ", "")
        all.filter { z ->
            q.isEmpty() || Places.fold(z.city).contains(q) || Places.fold(z.zone).contains(q) ||
                Places.fold(Distance.utcLabel(TimeZone.of(z.zone), now)).startsWith(q)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.distance_place_zone_other)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    query,
                    { query = it },
                    placeholder = { Text(stringResource(Res.string.distance_place_zone_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(shown, key = { it.zone }) { z ->
                        ListItem(
                            headlineContent = { Text(Distance.utcLabel(TimeZone.of(z.zone), now)) },
                            supportingContent = { Text(z.city) },
                            trailingContent = { RadioButton(selected = current == z.zone, onClick = { onPick(z.zone) }) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onPick(z.zone) },
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Länderauswahl mit Suchfeld, Namen in der Sprache der App */
@Composable
private fun CountryDialog(places: List<Places.Place>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val language = Locale.current.language
    val countries = remember(language) { Places.countries(places, language).map { it to Places.countryName(it, language) } }
    var query by remember { mutableStateOf("") }
    val shown = remember(query, countries) {
        val q = Places.fold(query)
        countries.filter { (code, name) -> q.isEmpty() || Places.fold(name).contains(q) || code.equals(q, ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.distance_place_country_pick)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    query,
                    { query = it },
                    placeholder = { Text(stringResource(Res.string.distance_place_country_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(shown, key = { it.first }) { (code, name) ->
                        ListItem(
                            headlineContent = { Text(name) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onPick(code) },
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
