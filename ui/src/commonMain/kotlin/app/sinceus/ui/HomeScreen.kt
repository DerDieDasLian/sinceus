package app.sinceus.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.material3.ripple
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sinceus.data.BirthdayMath
import app.sinceus.data.CounterMath
import app.sinceus.data.FunFacts
import app.sinceus.data.LoveMath
import app.sinceus.data.LoveSettings
import app.sinceus.data.Milestone
import app.sinceus.data.MilestoneKind
import app.sinceus.data.MomentMath
import app.sinceus.data.RelationKind
import app.sinceus.data.YearRecapMath
import app.sinceus.data.YearReview
import app.sinceus.data.YearReviewMath
import app.sinceus.data.daysBetween
import app.sinceus.data.formatNumber
import app.sinceus.data.isAfter
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.settings
import app.sinceus.ui.res.starts_in
import app.sinceus.ui.res.tab_live
import app.sinceus.ui.res.tab_moments
import app.sinceus.ui.res.tab_overview
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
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
    /** Teilen als Bild, das macht jede Plattform selbst */
    sharing: HomeSharing = HomeSharing(),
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
        // Steht die Uhrzeit in einer Spalte an der Seite (iPhone Duo), bleibt der Inhalt daneben
        val side = LocalSideColumn.current
        val beside = if (side == null) Modifier else Modifier.besideColumn()
        HorizontalPager(pager, Modifier.fillMaxSize().then(beside)) { page ->
            when (pages[page]) {
                HomePage.Overview -> if (settings.showAll) {
                    PolyOverview(settings, today, onSelect)
                } else {
                    Overview(
                        settings,
                        today,
                        onSelect,
                        onSaveRelationship,
                        onOpenRecap = { recapYear = it },
                        onShare = { sharing.card(settings, today) },
                        onShareYear = { sharing.year(settings, it) },
                    )
                }
                HomePage.Live -> LiveScreen(
                    settings,
                    active = pager.currentPage == page,
                    onShare = sharing.live,
                )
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
        // Mit Spalte an der Seite (iPhone Duo) steht die Leiste senkrecht darin.
        if (side != null) {
            SideBar(side, pager.currentPage, pages, onOpenSettings) { scope.launch { pager.animateScrollToPage(it) } }
        } else {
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
                        contentDescription = stringResource(Res.string.settings),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        if (settings.showRecap && recapYear > 0) {
            val start = settings.startDate
            val review = remember(settings, recapYear) {
                YearReviewMath.reviewOf(start, recapYear, if (settings.showMoments) settings.visibleMoments else emptyList())
            }
            val recap = remember(review, today) { YearRecapMath.of(start, review, today) }
            YearRecapScreen(
                settings,
                recap,
                today,
                onShare = { sharing.year(settings, review) },
                onClose = { recapYear = 0 },
            )
        }
    }
}

/** Was die Startseite zum Teilen braucht: Karte, Live-Werte und Jahresrückblick */
class HomeSharing(
    val card: (LoveSettings, LocalDate) -> Unit = { _, _ -> },
    val live: (LoveSettings, LocalDate, String) -> Unit = { _, _, _ -> },
    val year: (LoveSettings, YearReview) -> Unit = { _, _ -> },
)

/** Gefeiert wird am Jahrestag, an runden Tagen wie dem 100., an Jahrestagen eurer Momente und runden Tagen ihrer Zähler */
private fun celebrateOn(settings: LoveSettings, today: LocalDate): Boolean {
    val own = LoveMath.milestonesOn(settings.startDate, today).any { it.kind == MilestoneKind.YEARS || it.kind == MilestoneKind.DAYS }
    val moments = settings.showMoments && (
        MomentMath.milestonesOn(settings.visibleMoments, today).isNotEmpty() ||
            CounterMath.milestonesOn(settings.visibleMoments, today).any { it.kind == MilestoneKind.YEARS || it.kind == MilestoneKind.DAYS }
        )
    return own || moments
}

/** Die Seiten der Startseite; das Symbol zeigt die senkrechte Leiste an der Seite */
private enum class HomePage(val label: StringResource, val icon: ImageVector) {
    Overview(Res.string.tab_overview, Icons.Rounded.Favorite),
    Live(Res.string.tab_live, Icons.Rounded.Timer),
    Moments(Res.string.tab_moments, Icons.Rounded.PhotoLibrary),
}

/** Mindestens 48 dp, damit jeder Knopf gut zu treffen ist */
private val BarItemHeight = 48.dp
private val BarPadding = 4.dp

/**
 * Die Leiste senkrecht in der Spalte an der Seite, unter Uhrzeit und Kamera, wie Apple es
 * beim iPhone Duo vorsieht: oben die Seiten als Symbole, darunter das Zahnrad.
 */
@Composable
private fun BoxScope.SideBar(side: SideColumn, selected: Int, pages: List<HomePage>, onOpenSettings: () -> Unit, onSelect: (Int) -> Unit) {
    Column(
        Modifier
            .align(if (side.end) Alignment.TopEnd else Alignment.TopStart)
            .width(side.width)
            .padding(top = SideBarTop),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (pages.size > 1) {
            Column(
                Modifier
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(LocalAccent.current.bar)
                    .padding(BarPadding),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                pages.forEachIndexed { i, page ->
                    val active = i == selected
                    Box(
                        Modifier
                            .size(BarItemHeight)
                            .clip(CircleShape)
                            .background(if (active) Color.White else Color.Transparent)
                            .selectable(selected = active, role = Role.Tab) { onSelect(i) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            page.icon,
                            contentDescription = stringResource(page.label),
                            tint = if (active) LocalAccent.current.strong else Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(LocalAccent.current.bar)
                .padding(BarPadding)
                .size(BarItemHeight)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenSettings),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Settings,
                contentDescription = stringResource(Res.string.settings),
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** Abstand von oben, damit die senkrechte Leiste unter Kamera, Uhrzeit und Akku beginnt */
private val SideBarTop = 156.dp

@Composable
private fun ModeSwitch(selected: Int, pages: List<HomePage>, onSelect: (Int) -> Unit) {
    val expressive = LocalExpressive.current
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        pages.forEachIndexed { i, page ->
            val label = stringResource(page.label)
            val active = i == selected
            val source = remember { MutableInteractionSource() }
            // Als Reiter vorgelesen, mit "ausgewählt"; bei großer Schrift wächst der Knopf mit.
            // Im verspielten Design zeigt der gewählte Knopf ein Symbol und federt beim Antippen.
            Row(
                Modifier
                    .heightIn(min = BarItemHeight)
                    .springPress(source)
                    .clip(CircleShape)
                    .background(if (active) Color.White else Color.Transparent)
                    .selectable(selected = active, interactionSource = source, indication = ripple(), role = Role.Tab) { onSelect(i) }
                    .then(if (expressive) Modifier.animateContentSize(bouncy()) else Modifier)
                    .padding(horizontal = if (expressive && active) 16.dp else 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (expressive && active) {
                    Icon(page.icon, null, tint = LocalAccent.current.strong, modifier = Modifier.padding(end = 6.dp).size(18.dp))
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (expressive && active) FontWeight.Bold else null,
                    color = if (active) LocalAccent.current.strong else Color.White,
                )
            }
        }
    }
}

