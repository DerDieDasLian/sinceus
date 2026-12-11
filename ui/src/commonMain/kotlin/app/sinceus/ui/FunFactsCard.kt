package app.sinceus.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.sinceus.data.FunFacts
import app.sinceus.data.formatNumber
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.fact_breaths
import app.sinceus.ui.res.fact_breaths_sub
import app.sinceus.ui.res.fact_christmas
import app.sinceus.ui.res.fact_christmas_sub
import app.sinceus.ui.res.fact_earth_km
import app.sinceus.ui.res.fact_earth_km_sub
import app.sinceus.ui.res.fact_friday_13th
import app.sinceus.ui.res.fact_friday_13th_sub
import app.sinceus.ui.res.fact_full_moons
import app.sinceus.ui.res.fact_full_moons_sub
import app.sinceus.ui.res.fact_halloweens
import app.sinceus.ui.res.fact_halloweens_sub
import app.sinceus.ui.res.fact_heartbeats
import app.sinceus.ui.res.fact_heartbeats_sub
import app.sinceus.ui.res.fact_life_share
import app.sinceus.ui.res.fact_life_share_sub
import app.sinceus.ui.res.fact_new_years
import app.sinceus.ui.res.fact_new_years_sub
import app.sinceus.ui.res.fact_pride_months
import app.sinceus.ui.res.fact_pride_months_sub
import app.sinceus.ui.res.fact_seasons
import app.sinceus.ui.res.fact_seasons_sub
import app.sinceus.ui.res.fact_valentines
import app.sinceus.ui.res.fact_valentines_sub
import app.sinceus.ui.res.fact_weekends
import app.sinceus.ui.res.fact_weekends_sub
import app.sinceus.ui.res.facts_next
import app.sinceus.ui.res.facts_previous
import app.sinceus.ui.res.facts_title
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Karte mit einer lustigen Zahl; Wischen nach links/rechts oder Antippen blättert weiter */
@Composable
internal fun FunFactsCard(facts: List<FunFacts.Fact>) {
    if (facts.isEmpty()) return
    var index by rememberSaveable { mutableIntStateOf(0) }
    // Richtung der letzten Bewegung: 1 = weiter, -1 = zurück (für die Schiebe-Animation)
    var direction by rememberSaveable { mutableIntStateOf(1) }
    val count = facts.size
    val current = index % count
    val next = { direction = 1; index = (index % count + 1) % count }
    val previous = { direction = -1; index = (index % count - 1 + count) % count }
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }
    val previousLabel = stringResource(Res.string.facts_previous)
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .pointerInput(count) {
                if (count < 2) return@pointerInput
                var dragged = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        when {
                            dragged <= -threshold -> next()
                            dragged >= threshold -> previous()
                        }
                    },
                ) { change, amount ->
                    change.consume()
                    dragged += amount
                }
            }
            .semantics {
                if (count > 1) {
                    customActions = listOf(CustomAccessibilityAction(previousLabel) { previous(); true })
                }
            }
            .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.facts_next)) { next() },
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(
                stringResource(Res.string.facts_title).uppercase(),
                style = LabelCaps,
                color = MaterialTheme.colorScheme.primary,
            )
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    val d = direction
                    (slideInHorizontally { it * d / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it * d / 3 } + fadeOut())
                },
                label = "fact",
            ) { i ->
                val f = facts[i % facts.size]
                Column(Modifier.padding(top = 6.dp)) {
                    Text(
                        f.kind.text()?.let { pluralStringResource(it, f.value.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), formatNumber(f.value)) }
                            ?: stringResource(Res.string.fact_life_share, formatNumber(f.value), f.name.orEmpty()),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        stringResource(f.kind.sub()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (facts.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    facts.indices.forEach { i ->
                        val active = i == current
                        Box(
                            Modifier
                                .size(if (active) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                }
            }
        }
    }
}

/** Text mit der Zahl, null = eigener Text mit Namen ([FunFacts.Kind.LIFE_SHARE]) */
private fun FunFacts.Kind.text(): PluralStringResource? = when (this) {
    FunFacts.Kind.WEEKENDS -> Res.plurals.fact_weekends
    FunFacts.Kind.FULL_MOONS -> Res.plurals.fact_full_moons
    FunFacts.Kind.VALENTINES -> Res.plurals.fact_valentines
    FunFacts.Kind.PRIDE_MONTHS -> Res.plurals.fact_pride_months
    FunFacts.Kind.HALLOWEENS -> Res.plurals.fact_halloweens
    FunFacts.Kind.CHRISTMAS -> Res.plurals.fact_christmas
    FunFacts.Kind.NEW_YEARS -> Res.plurals.fact_new_years
    FunFacts.Kind.FRIDAY_13TH -> Res.plurals.fact_friday_13th
    FunFacts.Kind.SEASONS -> Res.plurals.fact_seasons
    FunFacts.Kind.EARTH_KM -> Res.plurals.fact_earth_km
    FunFacts.Kind.HEARTBEATS -> Res.plurals.fact_heartbeats
    FunFacts.Kind.BREATHS -> Res.plurals.fact_breaths
    FunFacts.Kind.LIFE_SHARE -> null
}

private fun FunFacts.Kind.sub(): StringResource = when (this) {
    FunFacts.Kind.WEEKENDS -> Res.string.fact_weekends_sub
    FunFacts.Kind.FULL_MOONS -> Res.string.fact_full_moons_sub
    FunFacts.Kind.VALENTINES -> Res.string.fact_valentines_sub
    FunFacts.Kind.PRIDE_MONTHS -> Res.string.fact_pride_months_sub
    FunFacts.Kind.HALLOWEENS -> Res.string.fact_halloweens_sub
    FunFacts.Kind.CHRISTMAS -> Res.string.fact_christmas_sub
    FunFacts.Kind.NEW_YEARS -> Res.string.fact_new_years_sub
    FunFacts.Kind.FRIDAY_13TH -> Res.string.fact_friday_13th_sub
    FunFacts.Kind.SEASONS -> Res.string.fact_seasons_sub
    FunFacts.Kind.EARTH_KM -> Res.string.fact_earth_km_sub
    FunFacts.Kind.HEARTBEATS -> Res.string.fact_heartbeats_sub
    FunFacts.Kind.BREATHS -> Res.string.fact_breaths_sub
    FunFacts.Kind.LIFE_SHARE -> Res.string.fact_life_share_sub
}
