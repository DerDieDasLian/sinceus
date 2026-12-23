package app.sinceus.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Senkrechte Spalte für Uhrzeit und Kamera am Rand, wie beim aufklappbaren iPhone (iPhone Duo):
 * zugeklappt und aufgeklappt im Querformat stehen Uhrzeit, Akku und Kamera dort in einer
 * Spalte an der Seite statt oben. Apps legen ihre Leiste dann senkrecht darunter.
 *
 * [width] ist die Breite der Spalte, [end] sagt, ob sie am Ende der Zeile liegt (rechts bei
 * Deutsch und Englisch) oder am Anfang.
 */
data class SideColumn(val width: Dp, val end: Boolean)

/**
 * Gibt es gerade eine [SideColumn]? Nur das iPhone setzt den Wert (in SinceUsApp), auf Android
 * bleibt er leer: Dort liegt im Querformat die Navigationsleiste an der Seite, nicht die Uhr.
 */
val LocalSideColumn = staticCompositionLocalOf<SideColumn?> { null }

/** Schmalere Abstände an der Seite sind nur Rundungen oder die Kamera, keine Spalte */
private val MinColumn = 40.dp

/** Liest aus dem sicheren Bereich des Systems, ob es eine Spalte an der Seite gibt */
@Composable
fun sideColumnFromInsets(): SideColumn? {
    val dir = LocalLayoutDirection.current
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val start = safe.calculateStartPadding(dir)
    val end = safe.calculateEndPadding(dir)
    return when {
        end >= MinColumn && end >= start -> SideColumn(end, end = true)
        start >= MinColumn -> SideColumn(start, end = false)
        else -> null
    }
}

/**
 * Dürfen Karten und Momente auf breiten Bildschirmen in zwei Spalten stehen? Bisher nur auf
 * dem iPhone (iPhone Duo aufgeklappt, iPad, Mac), Android bleibt einspaltig.
 */
val LocalTwoColumns = staticCompositionLocalOf { false }

/** Ab dieser Breite stehen Karten und Momente in zwei Spalten */
val TwoColumnWidth = 600.dp

/**
 * Hält Inhalt aus der [SideColumn] heraus. Ohne Spalte nur so weit, wie das System an den
 * Seiten Platz braucht (z. B. Rundungen oder Kamera).
 */
@Composable
fun Modifier.besideColumn(): Modifier {
    val side = LocalSideColumn.current ?: return windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    return if (side.end) padding(end = side.width) else padding(start = side.width)
}
