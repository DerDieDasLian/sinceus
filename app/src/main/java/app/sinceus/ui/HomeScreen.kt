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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sinceus.R
import app.sinceus.data.BirthdayMath
import app.sinceus.data.FunFacts
import app.sinceus.data.LoveMath
import app.sinceus.data.LoveSettings
import app.sinceus.data.Milestone
import app.sinceus.data.MilestoneKind
import app.sinceus.data.MomentMath
import app.sinceus.data.RelationKind
import app.sinceus.data.Texts
import app.sinceus.data.YearRecapMath
import app.sinceus.data.YearReview
import app.sinceus.data.YearReviewMath
import app.sinceus.data.daysBetween
import app.sinceus.data.formatNumber
import app.sinceus.data.isAfter
import app.sinceus.share.ShareCard
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.starts_in
import java.io.File
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource


@Composable
fun HomeScreen(
    settings: LoveSettings,
    today: LocalDate,
    onOpenSettings: () -> Unit,
    onPageChange: (Int) -> Unit,
    onAddMoment: (String?) -> Unit = {},
    /** Neuen Moment an einem bestimmten Tag anlegen (aus dem Kalender) */
    onAddMomentOn: (LocalDate) -> Unit = {},
    onOpenMoment: (app.sinceus.data.Moment) -> Unit = {},
    /** Reihenfolge der Momente umdrehen (neueste oben) */
    onNewestFirst: (Boolean) -> Unit = {},
    /** Die gezeigten Momente als Fotobuch (PDF) speichern */
    onPhotobook: (List<app.sinceus.data.Moment>) -> Unit = {},
    /** Andere Beziehung zeigen (Poly-Modus), [app.sinceus.data.ALL_RELATIONSHIPS] = alle */
    onSelect: (String) -> Unit = {},
    /** Schlagwort bearbeiten (alter Name, neuer Name, Symbol) und löschen */
    onEditTag: (String, String, String?) -> Unit = { _, _, _ -> },
    onDeleteTag: (String) -> Unit = {},
    /** Beziehung speichern, z. B. das nächste Treffen aus der Fernbeziehungs-Karte */
    onSaveRelationship: (app.sinceus.data.Relationship) -> Unit = {},
    /** Von einer App-Abkürzung: "live" springt zum Live-Zähler */
    jumpTo: String? = null,
    onJumped: () -> Unit = {},
) {
    // Live und Momente lassen sich in den Einstellungen ausblenden
    val pages = listOfNotNull(
        HomePage.Overview,
        HomePage.Live.takeIf { settings.showLive },
        HomePage.Moments.takeIf { settings.showMoments },
    )
    val pageCount = pages.size
    val pager = rememberPagerState(initialPage = settings.homePage.coerceIn(0, pageCount - 1)) { pageCount }
    val scope = rememberCoroutineScope()
    // Gerade geöffneter Jahresrückblick (Nummer des Jahres), 0 = keiner
    var recapYear by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.drop(1).collect(onPageChange)
    }
    LaunchedEffect(jumpTo) {
        if (jumpTo == null) return@LaunchedEffect
        val index = if (jumpTo == "live") pages.indexOf(HomePage.Live) else -1
        if (index >= 0) pager.scrollToPage(index)
        onJumped()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
            when (pages[page]) {
                HomePage.Overview -> if (settings.showAll) {
                    PolyOverview(settings, today, onSelect)
                } else {
                    Overview(settings, today, onSelect, onSaveRelationship, onOpenRecap = { recapYear = it })
                }
                HomePage.Live -> LiveScreen(settings, active = pager.currentPage == page)
                HomePage.Moments -> CompositionLocalProvider(LocalTagIcons provides settings.tagIcons) {
                    MomentsScreen(
                        settings,
                        today,
                        onAdd = onAddMoment,
                        onAddOn = onAddMomentOn,
                        onOpen = onOpenMoment,
                        onNewestFirst = onNewestFirst,
                        onPhotobook = onPhotobook,
                        onOpenRecap = { recapYear = it },
                        onEditTag = onEditTag,
                        onDeleteTag = onDeleteTag,
                    )
                }
            }
        }
        // Kleine Feier an Jahrestagen und runden Tagen
        if (settings.celebrate && remember(settings, today) { celebrateOn(settings, today) }) Confetti()
        // Schwebende Leiste unten, damit oben nichts das Foto verdeckt.
        // Alle Elemente sind gleich hoch und haben rundherum denselben Abstand,
        // so laufen die Rundungen von Leiste und Knöpfen parallel.
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 16.dp)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(LocalAccent.current.bar)
                .padding(BarPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (pages.size > 1) {
                ModeSwitch(pager.currentPage, pages) { scope.launch { pager.animateScrollToPage(it) } }
            }
            Box(
                Modifier
                    .size(BarItemHeight)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.settings),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        if (settings.showRecap && recapYear > 0) {
            val context = LocalContext.current
            val start = settings.startDate
            val review = remember(settings, recapYear) {
                YearReviewMath.reviewOf(start, recapYear, if (settings.showMoments) settings.visibleMoments else emptyList())
            }
            val recap = remember(review, today) { YearRecapMath.of(start, review, today) }
            YearRecapScreen(
                settings,
                recap,
                today,
                onShare = { ShareCard.shareYear(context, settings, review) },
                onClose = { recapYear = 0 },
            )
        }
    }
}

/** Gefeiert wird am Jahrestag, an runden Tagen wie dem 100. und an Jahrestagen eurer Momente */
private fun celebrateOn(settings: LoveSettings, today: LocalDate): Boolean {
    val own = LoveMath.milestonesOn(settings.startDate, today).any { it.kind == MilestoneKind.YEARS || it.kind == MilestoneKind.DAYS }
    val moments = settings.showMoments && MomentMath.milestonesOn(settings.visibleMoments, today).isNotEmpty()
    return own || moments
}

private enum class HomePage(@androidx.annotation.StringRes val label: Int) {
    Overview(R.string.tab_overview),
    Live(R.string.tab_live),
    Moments(R.string.tab_moments),
}

/** Mindestens 48 dp, damit jeder Knopf gut zu treffen ist */
private val BarItemHeight = 48.dp
private val BarPadding = 4.dp

@Composable
private fun ModeSwitch(selected: Int, pages: List<HomePage>, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        pages.map { stringResource(it.label) }.forEachIndexed { i, label ->
            val active = i == selected
            // Als Reiter vorgelesen, mit "ausgewählt"; bei großer Schrift wächst der Knopf mit
            Box(
                Modifier
                    .heightIn(min = BarItemHeight)
                    .clip(CircleShape)
                    .background(if (active) Color.White else Color.Transparent)
                    .selectable(selected = active, role = Role.Tab) { onSelect(i) }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) LocalAccent.current.strong else Color.White,
                )
            }
        }
    }
}

@Composable
private fun Overview(
    settings: LoveSettings,
    today: LocalDate,
    onSelect: (String) -> Unit,
    onSaveRelationship: (app.sinceus.data.Relationship) -> Unit,
    onOpenRecap: (Int) -> Unit,
) {
    val start = settings.startDate
    val kind = settings.relationship.kind
    val together = LoveMath.together(start, today)
    val future = start.isAfter(today)
    // Jahrestage der Momente erscheinen mit, solange die Momente nicht ausgeblendet sind
    val moments = if (settings.showMoments) settings.visibleMoments else emptyList()
    val members = settings.members()
    val todays = LoveMath.milestonesOn(start, today) + MomentMath.milestonesOn(moments, today) +
        BirthdayMath.milestonesOn(members, today) + BirthdayMath.halfLifeOn(members, start, today) +
        MomentMath.plannedOn(moments, today).map { Milestone(MilestoneKind.PLANNED, 0, today, it.title) }
    val upcoming = (
        LoveMath.upcoming(start, today, 4) + MomentMath.upcoming(moments, today, 4) + BirthdayMath.upcoming(members, today, 4) +
            BirthdayMath.halfLifeUpcoming(members, start, today).take(4) + MomentMath.planned(moments, today, 4)
        )
        .sortedBy { it.date }
        .take(4)
        .map { it to (null as String?) }
    val context = LocalContext.current
    val share = { ShareCard.share(context, settings, today, ShareCard.defaultText(context, settings, today)) }
    // Rückblick am Jahrestag und in der Woche danach, lässt sich in den Einstellungen abschalten
    val review = if (settings.showRecap) YearReviewMath.reviewFor(start, today, moments) else null

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Hero(settings, onSelect)

        Column(
            Modifier
                .offset(y = (-28).dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (together.totalDays == 0L) {
                CounterCard(
                    stringResource(kind.forLabel),
                    stringResource(R.string.today_word),
                    "",
                    stringResource(R.string.beginning),
                    onShare = share,
                )
            } else {
                CounterCard(
                    label = stringResource(if (future) Res.string.starts_in else kind.forLabel),
                    big = formatNumber(together.totalDays),
                    unit = pluralStringResource(R.plurals.unit_days_dative, together.totalDays.toInt()),
                    sub = Texts.period(context, together.period, dative = true),
                    onShare = share,
                )
            }

            if (todays.isNotEmpty()) TodayBanner(todays.map { Texts.milestoneMessage(context, it) })

            if (settings.relationship.distance) DistanceCard(settings.relationship, today, onSaveRelationship)

            review?.let {
                YearReviewCard(it, withMoments = settings.showMoments, onOpen = { onOpenRecap(it.year) }) {
                    ShareCard.shareYear(context, settings, it)
                }
            }

            if (LocalPrideMonth.current) RainbowCard(stringResource(R.string.pride_title), stringResource(R.string.all_couples_text))

            if (!future) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(Modifier.weight(1f), formatNumber(together.totalMonths), stringResource(R.string.stat_months))
                    StatTile(Modifier.weight(1f), formatNumber(together.totalWeeks), stringResource(R.string.stat_weeks))
                    StatTile(Modifier.weight(1f), formatNumber(together.totalDays * 24), stringResource(R.string.stat_hours))
                }
                if (settings.showFacts) {
                    FunFactsCard(
                        remember(start, today, kind, settings.hiddenFacts, members) {
                            FunFacts.all(start, today, love = kind == RelationKind.LOVE, hidden = settings.hiddenFacts, people = members)
                        },
                    )
                }
            }

            if (upcoming.isNotEmpty()) UpcomingCard(upcoming, today)

            val earlier = settings.relationship.earlier.takeUnless { settings.showAll }
            Text(
                listOfNotNull(
                    stringResource(kind.sinceLong, Texts.longDate(start)),
                    earlier?.let { (k, d) -> stringResource(k.beforeLong, Texts.longDate(d)) },
                ).joinToString("\n"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
        }
        Spacer(Modifier.height(72.dp))
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
internal fun Hero(settings: LoveSettings, onSelect: (String) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(heroHeight()),
    ) {
        HeroPhoto(settings, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .background(PhotoScrim),
        )
        NamesOverlay(settings, Modifier.align(Alignment.BottomStart))
        if (settings.relationships.size > 1) RelationshipSwitch(settings, onSelect)
    }
}

/** Herzfarbe der gezeigten Beziehung, wenn sie eine eigene Farbe hat; sonst die des Farbthemas */
internal fun LoveSettings.heartTint(): Color? =
    if (showAll) null else relationship.color?.let { RelationshipColors.getOrNull(it) }

@Composable
fun NamesOverlay(settings: LoveSettings, modifier: Modifier = Modifier) {
    val names = if (settings.showAll) settings.people.map { it.name } else settings.memberNames()
    NamesRow(
        names,
        if (names.size > 2) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayMedium,
        heart = if (names.size > 2) 24.dp else 30.dp,
        kind = if (settings.showAll) RelationKind.LOVE else settings.relationship.kind,
        tint = settings.heartTint(),
        modifier = modifier.padding(start = 24.dp, end = 24.dp, bottom = 48.dp),
    )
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
) {
    FlowRow(modifier, itemVerticalAlignment = Alignment.CenterVertically) {
        names.forEachIndexed { i, name ->
            if (i > 0) BeatingHeart(Modifier.padding(horizontal = heart * 0.4f), size = heart, icon = kind.icon, tint = tint)
            Text(name, style = style, color = Color.White, maxLines = 1)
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
internal fun RainbowCard(title: String, text: String) {
    Card(
        shape = RoundedCornerShape(24.dp),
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
private fun CounterCard(label: String, big: String, unit: String, sub: String, onShare: () -> Unit) {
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
                    contentDescription = stringResource(R.string.share),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun StatTile(modifier: Modifier, value: String, label: String) {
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
internal fun TodayBanner(lines: List<String>) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Celebration, contentDescription = null, modifier = Modifier.size(36.dp))
            Spacer(Modifier.width(16.dp))
            Column {
                Text(stringResource(R.string.special_today), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

/** Rückblick auf das vergangene Jahr mit ein paar Fotos, dem großen Rückblick und dem Knopf zum Teilen */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YearReviewCard(review: YearReview, withMoments: Boolean, onOpen: () -> Unit, onShare: () -> Unit) {
    val photos = review.moments.mapNotNull { m -> m.photoPath?.let { it to m.frameOf(it) } }.take(3)
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                stringResource(R.string.year_review_title, review.year.toString()),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                if (withMoments) {
                    pluralStringResource(R.plurals.year_review_moments, review.moments.size, formatNumber(review.moments.size.toLong()))
                } else {
                    stringResource(R.string.year_review_range, Texts.longDate(review.from), Texts.longDate(review.to))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (photos.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    photos.forEach { (path, frame) ->
                        FramedPhoto(
                            model = File(path),
                            frame = frame,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                }
            }
            review.moments.takeLast(3).forEach {
                Text(
                    it.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            FlowRow(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onOpen) {
                    Icon(Icons.Rounded.History, null)
                    Text(stringResource(R.string.recap_open), Modifier.padding(start = 8.dp))
                }
                FilledTonalButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, null)
                    Text(stringResource(R.string.year_review_share), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/** Die nächsten besonderen Tage, jeweils mit den Namen der Beziehung, wenn es mehrere gibt */
@Composable
internal fun UpcomingCard(upcoming: List<Pair<Milestone, String?>>, today: LocalDate) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 16.dp)) {
            Text(
                stringResource(R.string.upcoming).uppercase(),
                style = LabelCaps,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            upcoming.forEach { (m, who) ->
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
                            .size(40.dp)
                            .clip(CircleShape)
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
                        Text(Texts.milestoneTitle(context, m), style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull(who, Texts.dateWithWeekday(m.date)).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        when (inDays) {
                            1L -> stringResource(R.string.tomorrow)
                            2L -> stringResource(R.string.day_after_tomorrow)
                            else -> pluralStringResource(R.plurals.in_days, inDays.toInt(), formatNumber(inDays))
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
