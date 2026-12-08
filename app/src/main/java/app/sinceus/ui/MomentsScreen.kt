package app.sinceus.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material.icons.rounded.History
import app.sinceus.data.YearReviewMath
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.sinceus.data.MomentFilter
import app.sinceus.data.MomentTags
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.OutlinedButton
import app.sinceus.data.MomentCalendar
import androidx.compose.foundation.border
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.platform.LocalConfiguration
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.sinceus.R
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.sinceus.data.LoveSettings
import app.sinceus.data.Moment
import app.sinceus.data.MomentMath
import app.sinceus.data.Texts
import app.sinceus.data.atDay
import app.sinceus.data.daysBetween
import app.sinceus.data.formatNumber
import app.sinceus.data.from
import app.sinceus.data.isAfter
import app.sinceus.data.isBefore
import app.sinceus.data.monthValue
import app.sinceus.data.of
import app.sinceus.data.ofEpochDay
import app.sinceus.data.toEpochDay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toKotlinDayOfWeek
import java.io.File

/** Vorschläge im leeren Zustand, in der Reihenfolge einer typischen Beziehung */
val MomentSuggestions = listOf(
    R.string.suggest_met,
    R.string.suggest_first_date,
    R.string.suggest_first_kiss,
    R.string.suggest_i_love_you,
    R.string.suggest_first_trip,
    R.string.suggest_moved_in,
)

/** Eintrag der Zeitleiste: ein gespeicherter Moment oder euer Starttag */
private sealed interface TimelineEntry {
    val date: LocalDate

    /** Namen der Beziehung, wenn es mehrere gibt, sonst null */
    val who: String?

    /** Farbe der Beziehung bei „Alle“ (Issue #124), null = keine Markierung */
    val color: Color?

    /** Karte leicht in [color] einfärben */
    val tinted: Boolean

    data class Saved(
        val moment: Moment,
        override val who: String? = null,
        override val color: Color? = null,
        override val tinted: Boolean = false,
    ) : TimelineEntry {
        override val date get() = moment.date
    }

    /** [title] ist der eigene Titel des Starttags, null = Standardtext */
    data class Start(
        override val date: LocalDate,
        override val who: String? = null,
        val title: String? = null,
        override val color: Color? = null,
        override val tinted: Boolean = false,
    ) : TimelineEntry
}

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun MomentsScreen(
    settings: LoveSettings,
    today: LocalDate,
    onAdd: (String?) -> Unit,
    onOpen: (Moment) -> Unit,
    /** Neuen Moment an einem Tag aus dem Kalender anlegen */
    onAddOn: (LocalDate) -> Unit = {},
    onNewestFirst: (Boolean) -> Unit = {},
    onPhotobook: (List<Moment>) -> Unit = {},
    /** Großen Jahresrückblick für dieses Jahr der Beziehung öffnen (ab 1) */
    onOpenRecap: (Int) -> Unit = {},
    /** Schlagwort umbenennen und/oder sein Symbol setzen (alter Name, neuer Name, Symbol) */
    onEditTag: (String, String, String?) -> Unit = { _, _, _ -> },
    /** Schlagwort aus allen Momenten nehmen */
    onDeleteTag: (String) -> Unit = {},
) {
    val context = LocalContext.current
    // Lange gedrücktes Schlagwort, das gerade bearbeitet wird
    var editingTag by rememberSaveable { mutableStateOf<String?>(null) }
    // Mit mehreren Beziehungen steht an jedem Eintrag, zu wem er gehört
    val multi = settings.relationships.size > 1
    fun who(id: String?) = settings.relationships.firstOrNull { it.id == id }?.takeIf { multi }?.let(settings::namesOf)
    // Bei „Alle“ zeigt eine Farbe, zu welcher Beziehung ein Eintrag gehört (Issue #124); Momente für alle bleiben ohne
    fun colorFor(id: String?) = settings.relationships.firstOrNull { it.id == id }?.takeIf { settings.showAll }?.let(settings::colorOf)
    val moments = settings.visibleMoments
    // Suche und Filter erst, wenn sich genug Momente angesammelt haben
    val searchable = moments.size >= MomentFilter.MIN_MOMENTS
    var query by rememberSaveable { mutableStateOf("") }
    var year by rememberSaveable { mutableStateOf<Int?>(null) }
    var relationship by rememberSaveable { mutableStateOf<String?>(null) }
    val filterRelationships = multi && settings.showAll
    // Schlagwörter zum Filtern, sobald es welche gibt, auch bei wenigen Momenten
    val tags = MomentTags.all(moments)
    var tag by rememberSaveable { mutableStateOf<String?>(null) }
    val activeTag = tag?.takeIf { t -> tags.any { it.equals(t, ignoreCase = true) } }
    // Ansicht: Zeitleiste oder Kalender
    var calendar by rememberSaveable { mutableStateOf(false) }
    var monthIndex by rememberSaveable { mutableStateOf(today.year * 12 + today.monthValue - 1) }
    // Im Kalender angetippter Tag (Epochentag), null = ganzer Monat
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val searching = searchable && (query.isNotBlank() || year != null || (filterRelationships && relationship != null))
    val filtering = searching || activeTag != null
    val shown = if (filtering) {
        moments.filter {
            MomentFilter.matches(
                it,
                query.takeIf { searching }.orEmpty(),
                year.takeIf { searching },
                relationship.takeIf { searching && filterRelationships },
                activeTag,
            )
        }
    } else {
        moments
    }
    val starts = when {
        filtering -> emptyList()
        settings.showAll -> settings.relationships
        else -> listOf(settings.relationship)
    }
    val entries = (
        shown.map { m ->
            // Nach einem Abgleich steht dabei, wer den Moment angelegt hat
            val by = m.addedBy?.let(settings::person)?.name?.let { context.getString(R.string.moment_added_by, it) }
            TimelineEntry.Saved(
                m,
                listOfNotNull(who(m.relationshipId), by).joinToString(" · ").ifBlank { null },
                colorFor(m.relationshipId),
                settings.relationCards,
            )
        } +
            starts.map { TimelineEntry.Start(it.startDate, who(it.id), it.startTitle.ifBlank { null }, colorFor(it.id), settings.relationCards) }
        )
        // Am selben Tag steht der erste gemeinsame Tag vor den Momenten (#119)
        .sortedWith(compareBy<TimelineEntry>({ it.date }, { if (it is TimelineEntry.Start) 0 else 1 }))
    // Die Zeitleiste lässt sich umdrehen, der Kalender bleibt immer gleich
    val timeline = if (settings.newestFirst) entries.asReversed() else entries

    // Als Liste, die nur lädt, was gerade zu sehen ist: Bei vielen Momenten werden so nicht alle
    // Fotos auf einmal geladen. Kopf und Fuß sind je ein Eintrag, dazwischen die Zeitleiste.
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val showTimeline = !(calendar && moments.isNotEmpty())
    // Hintergrund (Issue #122): einfarbig wie bisher oder euer Foto verschwommen, dazu wahlweise Herzen
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (settings.momentsPhoto) {
            CouplePhoto(
                settings,
                Modifier
                    .fillMaxSize()
                    .blur(28.dp)
                    .alpha(settings.momentsPhotoStrength),
            )
        }
        if (settings.momentsHearts) FloatingHearts(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top),
        ) {
            item(contentType = "header") {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.moments_title),
                        style = MaterialTheme.typography.displaySmall,
                        modifier = Modifier.padding(top = 28.dp),
                    )
                    Text(
                        if (moments.isEmpty()) {
                            ""
                        } else {
                            pluralStringResource(R.plurals.moments_count, moments.size, formatNumber(moments.size.toLong()))
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
                    )

                    if (moments.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(Presets[0].brush),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BeatingHeart(size = 34.dp)
                                }
                                Text(
                                    stringResource(R.string.moments_empty_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 16.dp),
                                )
                                Text(
                                    stringResource(R.string.moments_empty_sub),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    MomentSuggestions.forEach { id ->
                                        val label = stringResource(id)
                                        SuggestionChip(onClick = { onAdd(label) }, label = { Text(label) })
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }

                    FilledTonalButton(
                        onClick = { onAdd(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp),
                    ) {
                        Icon(Icons.Rounded.Add, null)
                        Text(stringResource(R.string.moment_add), Modifier.padding(start = 8.dp))
                    }

                    if (moments.isNotEmpty()) {
                        SingleChoiceSegmentedButtonRow(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                        ) {
                            listOf(false to R.string.moments_view_list, true to R.string.moments_view_calendar).forEachIndexed { i, (value, label) ->
                                SegmentedButton(
                                    selected = calendar == value,
                                    onClick = { calendar = value },
                                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                                    icon = {
                                        SegmentedButtonDefaults.Icon(calendar == value) {
                                            Icon(
                                                if (value) Icons.Rounded.CalendarMonth else Icons.AutoMirrored.Rounded.ViewList,
                                                null,
                                                modifier = Modifier.size(SegmentedButtonDefaults.IconSize),
                                            )
                                        }
                                    },
                                ) { Text(stringResource(label)) }
                            }
                        }
                    }

                    if (searchable) {
                        OutlinedTextField(
                            query,
                            { query = it },
                            placeholder = { Text(stringResource(R.string.moments_search)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, null) },
                            trailingIcon = if (query.isNotEmpty()) {
                                {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.moments_search_clear))
                                    }
                                }
                            } else {
                                null
                            },
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(top = 8.dp, bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (filterRelationships) {
                                settings.relationships.forEach { r ->
                                    FilterChip(
                                        selected = relationship == r.id,
                                        onClick = { relationship = if (relationship == r.id) null else r.id },
                                        label = { Text(settings.namesOf(r)) },
                                    )
                                }
                            }
                            MomentFilter.years(moments).forEach { y ->
                                FilterChip(
                                    selected = year == y,
                                    onClick = { year = if (year == y) null else y },
                                    label = { Text(y.toString()) },
                                )
                            }
                        }
                        if (filtering && shown.isEmpty()) {
                            Text(
                                stringResource(R.string.moments_no_results),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                            )
                        }
                    }

                    if (tags.isNotEmpty()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            tags.forEach { t ->
                                val on = activeTag.equals(t, ignoreCase = true)
                                TagChip(
                                    tag = t,
                                    icon = settings.tagIcons[MomentTags.key(t)],
                                    selected = on,
                                    onClick = { tag = if (on) null else t },
                                    onLongClick = { editingTag = t },
                                )
                            }
                        }
                    }

                    // Hinweis, wenn nur der Schlagwort-Filter nichts findet (die Suche zeigt ihren eigenen)
                    if (!searchable && filtering && shown.isEmpty()) {
                        Text(
                            stringResource(R.string.moments_no_results),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                        )
                    }

                    if (calendar && moments.isNotEmpty()) {
                        val month = YearMonth.of(monthIndex / 12, monthIndex % 12 + 1)
                        CalendarView(
                            month = month,
                            today = today,
                            entries = entries,
                            anniversaries = MomentCalendar.anniversaries(shown, month),
                            selected = selectedDay?.let { LocalDate.ofEpochDay(it) }?.takeIf { YearMonth.from(it) == month },
                            onSelect = { selectedDay = it?.toEpochDay() },
                            onMonth = {
                                monthIndex += it
                                selectedDay = null
                            },
                            onToday = {
                                monthIndex = today.year * 12 + today.monthValue - 1
                                selectedDay = null
                            },
                            onOpen = onOpen,
                            onAddOn = onAddOn,
                        )
                    } else {
                        if (timeline.size > 1) {
                            TextButton(
                                onClick = { onNewestFirst(!settings.newestFirst) },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .padding(bottom = 8.dp),
                            ) {
                                Icon(Icons.Rounded.SwapVert, null, modifier = Modifier.size(18.dp))
                                Text(
                                    stringResource(if (settings.newestFirst) R.string.moments_newest_first else R.string.moments_oldest_first),
                                    Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (showTimeline) {
                itemsIndexed(timeline, contentType = { _, entry -> entry::class }) { index, entry ->
                    TimelineItem(
                        entry = entry,
                        today = today,
                        isFirst = index == 0,
                        isLast = index == timeline.lastIndex,
                        onClick = (entry as? TimelineEntry.Saved)?.let { { onOpen(it.moment) } },
                        relative = relativeText(context, entry, today),
                    )
                }
            }

            item(contentType = "footer") {
                Column(Modifier.fillMaxWidth()) {
                    if (shown.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onPhotobook(shown.sortedBy { it.date }) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null)
                            Text(stringResource(R.string.photobook_save), Modifier.padding(start = 8.dp))
                        }
                        RecapYearsButton(settings, today, onOpenRecap)
                        Text(
                            stringResource(R.string.photobook_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                        )
                    }

                    // Platz für die schwebende Leiste
                    Spacer(Modifier.height(96.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    }
    editingTag?.let { t ->
        TagEditDialog(
            tag = t,
            icon = settings.tagIcons[MomentTags.key(t)],
            onSave = { name, icon ->
                onEditTag(t, name, icon)
                // Ist das umbenannte Schlagwort gerade als Filter gewählt, bleibt es das
                if (activeTag.equals(t, ignoreCase = true)) tag = name
                editingTag = null
            },
            onDelete = {
                onDeleteTag(t)
                if (activeTag.equals(t, ignoreCase = true)) tag = null
                editingTag = null
            },
            onDismiss = { editingTag = null },
        )
    }
}

/**
 * Monatskalender: Tage mit Momenten sind gefüllt, Jahrestage haben einen Punkt, darunter die Einträge des Monats.
 * Ein angetippter Tag wird ausgewählt: Dann stehen darunter nur seine Einträge und ein Knopf, um dort einen Moment anzulegen.
 */
@Composable
private fun CalendarView(
    month: YearMonth,
    today: LocalDate,
    entries: List<TimelineEntry>,
    anniversaries: List<MomentCalendar.Anniversary>,
    selected: LocalDate?,
    onSelect: (LocalDate?) -> Unit,
    onMonth: (Int) -> Unit,
    onToday: () -> Unit,
    onOpen: (Moment) -> Unit,
    onAddOn: (LocalDate) -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    // Momente über mehrere Tage stehen an jedem ihrer Tage (Issue #77)
    fun daysOf(e: TimelineEntry) = when (e) {
        is TimelineEntry.Saved -> MomentCalendar.daysIn(e.moment, month)
        is TimelineEntry.Start -> listOf(e.date).filter { YearMonth.from(it) == month }
    }
    val inMonth = entries.filter { daysOf(it).isNotEmpty() }
    val byDay = inMonth.flatMap { e -> daysOf(e).map { it to e } }.groupBy({ it.first }, { it.second })
    val anniversaryDays = anniversaries.map { it.date }.toSet()
    // Mit ausgewähltem Tag zeigt die Liste nur diesen Tag
    val listed = if (selected != null) byDay[selected].orEmpty() else inMonth
    val listedAnniversaries = if (selected != null) anniversaries.filter { it.date == selected } else anniversaries
    val selectLabel = stringResource(R.string.calendar_select_day)
    val colors = MaterialTheme.colorScheme

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onMonth(-1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.calendar_previous))
                }
                val title = month.atDay(1).toJavaLocalDate().format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
                    .replaceFirstChar { it.titlecase(locale) }
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable(onClick = onToday)
                        .padding(vertical = 8.dp),
                )
                IconButton(onClick = { onMonth(1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.calendar_next))
                }
            }
            val firstDay = WeekFields.of(locale).firstDayOfWeek
            Row(Modifier.padding(top = 4.dp)) {
                (0L until 7L).forEach { i ->
                    Text(
                        firstDay.plus(i).getDisplayName(java.time.format.TextStyle.NARROW, locale),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            MomentCalendar.cells(month, firstDay.toKotlinDayOfWeek()).chunked(7).forEach { week ->
                Row(Modifier.padding(top = 4.dp)) {
                    week.forEach { day ->
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (day != null) {
                                val saved = byDay[day].orEmpty()
                                val filled = saved.isNotEmpty()
                                val isSelected = day == selected
                                Box(
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                saved.any { it is TimelineEntry.Start } -> colors.primary
                                                filled -> colors.primaryContainer
                                                else -> androidx.compose.ui.graphics.Color.Transparent
                                            },
                                        )
                                        .then(
                                            when {
                                                isSelected -> Modifier.border(3.dp, colors.onSurface, CircleShape)
                                                day == today -> Modifier.border(2.dp, colors.primary, CircleShape)
                                                else -> Modifier
                                            },
                                        )
                                        .clickable(onClickLabel = selectLabel) { onSelect(if (isSelected) null else day) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        day.day.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (filled || day == today || isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            saved.any { it is TimelineEntry.Start } -> colors.onPrimary
                                            filled -> colors.onPrimaryContainer
                                            else -> colors.onSurface
                                        },
                                    )
                                    if (day in anniversaryDays) {
                                        Box(
                                            Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 4.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(colors.primary),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selected != null) {
        val dayText = selected.toJavaLocalDate().format(
            DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMMM"), locale),
        )
        FilledTonalButton(
            onClick = { onAddOn(selected) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Add, null)
            Text(stringResource(R.string.calendar_add_on, dayText), Modifier.padding(start = 8.dp))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            TextButton(onClick = { onSelect(null) }) {
                Text(stringResource(R.string.calendar_whole_month))
            }
        }
    }

    if (listedAnniversaries.isNotEmpty()) {
        Text(
            stringResource(R.string.calendar_anniversaries).uppercase(),
            style = LabelCaps,
            color = colors.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        listedAnniversaries.forEach { a ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceContainerLow)
                    .clickable { onOpen(a.moment) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Icon(Icons.Rounded.NotificationsActive, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                Column(Modifier.padding(start = 12.dp)) {
                    Text(
                        stringResource(
                            R.string.moment_anniversary_title,
                            a.moment.title,
                            context.resources.getQuantityString(R.plurals.years, a.years, formatNumber(a.years.toLong())),
                        ),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(Texts.dateWithWeekday(a.date), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (listed.isEmpty() && listedAnniversaries.isEmpty()) {
        Text(
            stringResource(if (selected != null) R.string.calendar_empty_day else R.string.calendar_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
        )
    }
    listed.forEachIndexed { index, entry ->
        TimelineItem(
            entry = entry,
            today = today,
            isFirst = index == 0,
            isLast = index == listed.lastIndex,
            onClick = (entry as? TimelineEntry.Saved)?.let { { onOpen(it.moment) } },
            relative = relativeText(context, entry, today),
        )
    }
}

private fun relativeText(context: android.content.Context, entry: TimelineEntry, today: LocalDate): String {
    // Ein Zeitraum, der schon begonnen hat und noch läuft (Issue #77)
    val moment = (entry as? TimelineEntry.Saved)?.moment
    if (moment != null && moment.isRange && moment.date.isBefore(today) && moment.covers(today)) {
        return context.getString(R.string.moment_ongoing)
    }
    val days = daysBetween(entry.date, today)
    return when {
        days == 0L -> context.getString(R.string.today_word)
        days > 0 -> context.resources.getQuantityString(R.plurals.days_ago, days.toInt(), formatNumber(days))
        else -> context.resources.getQuantityString(R.plurals.in_days, (-days).toInt(), formatNumber(-days))
    }
}

@Composable
private fun TimelineItem(
    entry: TimelineEntry,
    today: LocalDate,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: (() -> Unit)?,
    relative: String,
) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        // Linie mit Punkt links
        Box(
            Modifier
                .width(28.dp)
                .fillMaxHeight(),
        ) {
            // Linie verbindet die Punkte: beim ersten Eintrag ab dem Punkt, beim letzten bis zum Punkt
            if (!(isFirst && isLast)) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (isFirst) 22.dp else 0.dp)
                        .width(2.dp)
                        .then(if (isLast) Modifier.height(22.dp) else Modifier.fillMaxHeight())
                        .background(line),
                )
            }
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(
                        entry.color ?: if (entry is TimelineEntry.Start) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    ),
            )
        }
        val base = if (entry is TimelineEntry.Start) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
        // Bei „Alle“ wahlweise leicht in der Farbe der Beziehung, die Schrift bleibt gut lesbar (Issue #124)
        val tint = entry.color?.takeIf { entry.tinted }
        val cardColor = tint?.copy(alpha = 0.18f)?.compositeOver(base) ?: base
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, bottom = 14.dp)
                .clip(RoundedCornerShape(24.dp))
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        ) {
            val moment = (entry as? TimelineEntry.Saved)?.moment
            if (moment != null && moment.photos.isNotEmpty()) MomentPhotos(moment)
            // Bei mehreren Tagen steht der ganze Zeitraum da (Issue #77)
            val dateText = moment?.let { Texts.momentDate(LocalContext.current, it) } ?: Texts.longDate(entry.date)
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text(
                    "$dateText · $relative".uppercase(),
                    style = LabelCaps,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    moment?.title ?: (entry as? TimelineEntry.Start)?.title ?: stringResource(R.string.moment_together_start),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp),
                )
                entry.who?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                if (!moment?.note.isNullOrBlank()) {
                    Text(
                        moment!!.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                if (moment != null && moment.place.isNotBlank()) PlaceLink(moment.place)
                if (moment != null && moment.tags.isNotEmpty()) {
                    TagLine(moment.tags, LocalTagIcons.current, Modifier.padding(top = 6.dp))
                }
                if (moment != null && moment.yearlyReminder && !moment.date.isAfter(today)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            stringResource(
                                R.string.moment_next_anniversary,
                                Texts.dateWithWeekday(MomentMath.nextAnniversary(moment, today)),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Ort eines Moments, Antippen öffnet ihn in der Karten-App (Since Us selbst braucht dafür kein Internet) */
@Composable
private fun PlaceLink(place: String) {
    val context = LocalContext.current
    val label = stringResource(R.string.moment_open_place, place)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClickLabel = label) { openPlace(context, place) }
            .padding(vertical = 4.dp),
    ) {
        Icon(Icons.Rounded.Place, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(
            place,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

/** Sucht den Ort in der Karten-App, die auf dem Handy eingestellt ist */
fun openPlace(context: android.content.Context, place: String) {
    val uri = android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(place))
    try {
        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri))
    } catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, R.string.moment_no_maps, android.widget.Toast.LENGTH_SHORT).show()
    }
}

/**
 * Fotos eines Moments mit gewähltem Ausschnitt: eins als Bild, mehrere zum Wischen mit Punkten
 * oder Zähler unten. Antippen zeigt die Fotos in voller Größe (Issue #49), der Text darunter
 * öffnet weiter die Bearbeitung.
 */
@Composable
private fun MomentPhotos(moment: Moment) {
    val photos = moment.photos
    var viewing by rememberSaveable(moment.id) { mutableStateOf<Int?>(null) }
    viewing?.let { start ->
        PhotoViewer(photos.map { File(it) }, start, onClose = { viewing = null })
    }
    val showFull = stringResource(R.string.photo_show_full)
    val imageModifier = Modifier
        .fillMaxWidth()
        .aspectRatio(MOMENT_PHOTO_RATIO)
    if (photos.size == 1) {
        FramedPhoto(
            model = File(photos.first()),
            frame = moment.frameOf(photos.first()),
            modifier = imageModifier.clickable(onClickLabel = showFull) { viewing = 0 },
        )
        return
    }
    val pager = rememberPagerState { photos.size }
    // Feste Größe außen: Die Zeitleiste fragt die Höhe vorab ab (IntrinsicSize.Min),
    // das darf den Pager nie erreichen, sonst stürzt die App ab (Issue #9)
    Box(imageModifier) {
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { photos[it] }) { page ->
            FramedPhoto(
                model = File(photos[page]),
                frame = moment.frameOf(photos[page]),
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClickLabel = showFull) { viewing = page },
            )
        }
        val position = stringResource(R.string.moment_photo_position, pager.currentPage + 1, photos.size)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.4f))
                .padding(horizontal = 8.dp, vertical = 5.dp)
                .semantics { contentDescription = position },
        ) {
            if (photos.size <= MAX_DOTS) {
                repeat(photos.size) { i ->
                    Box(
                        Modifier
                            .size(if (i == pager.currentPage) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (i == pager.currentPage) 1f else 0.55f)),
                    )
                }
            } else {
                Text(
                    "${pager.currentPage + 1} / ${photos.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }
    }
}

/** Ab so vielen Fotos zeigt die Galerie einen Zähler statt Punkten */
private const val MAX_DOTS = 6

/** Frühere Jahresrückblicke, sobald das erste Jahr vorbei ist; bei mehreren Jahren mit Auswahl */
@Composable
private fun RecapYearsButton(settings: LoveSettings, today: LocalDate, onOpen: (Int) -> Unit) {
    if (!settings.showRecap) return
    val years = YearReviewMath.fullYears(settings.startDate, today)
    if (years < 1) return
    var picking by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { if (years == 1) onOpen(1) else picking = true },
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        Icon(Icons.Rounded.History, null)
        Text(stringResource(R.string.recap_years), Modifier.padding(start = 8.dp))
    }
    if (picking) {
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text(stringResource(R.string.recap_pick_year)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    // Das neueste Jahr zuerst
                    (years downTo 1).forEach { year ->
                        val review = YearReviewMath.reviewOf(settings.startDate, year, emptyList())
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.year_review_title, year.toString())) },
                            supportingContent = {
                                Text(stringResource(R.string.year_review_range, Texts.longDate(review.from), Texts.longDate(review.to)))
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable {
                                picking = false
                                onOpen(year)
                            },
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.recap_close)) } },
        )
    }
}
