package app.sinceus.widget

import android.os.Build
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.cornerRadius

/**
 * Gemeinsame Maße der Widgets, damit sie auf jedem Startbildschirm passen (Pixel, Samsung, Xiaomi ...).
 * Die Hersteller haben unterschiedlich große Felder und runden die Ecken unterschiedlich stark ab.
 */
object WidgetLayout {
    /** Ab dieser Höhe stehen die Namen oben und die Zahl unten, statt alles klein in der Mitte */
    val TALL = 140.dp

    /**
     * Wie stark Schrift mit dem Widget wächst: 1 bei normaler Größe, höchstens 1,5.
     * Die Breite zählt mit, damit Zahl und Beschriftung nebeneinander Platz haben.
     */
    fun scale(size: DpSize): Float =
        minOf(size.width.value / 220f, size.height.value / 140f).coerceIn(1f, 1.5f)

    /** Größe des blassen Symbols unten rechts, wächst mit der Höhe und ragt etwas über den Rand */
    fun decoSize(size: DpSize, flat: Boolean, wide: Boolean) = when {
        flat -> 70.dp
        size.height >= TALL -> (size.height.value * 0.72f).coerceIn(110f, 170f).dp
        wide -> 110.dp
        else -> 84.dp
    }
}

/**
 * Ecken wie bei den anderen Widgets auf dem Startbildschirm: ab Android 12 gibt das System
 * (z. B. Samsung One UI) den Radius vor, davor bleiben es 28 dp.
 */
fun GlanceModifier.widgetCorners(): GlanceModifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        cornerRadius(28.dp)
    }
