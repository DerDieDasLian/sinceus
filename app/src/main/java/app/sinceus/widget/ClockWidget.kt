package app.sinceus.widget

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.text.format.DateFormat
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import app.sinceus.MainActivity
import app.sinceus.R
import app.sinceus.data.Distance
import app.sinceus.data.LoveRepository
import app.sinceus.data.LoveSettings
import app.sinceus.data.Relationship
import app.sinceus.data.formatNumber
import app.sinceus.data.offsetMinutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.time.Clock

/**
 * Uhrzeit am anderen Ort einer Fernbeziehung (Issue #185), im Stil der Liebeskarte.
 *
 * Die Uhr selbst ist ein TextClock des Systems: Er läuft von allein weiter, ohne dass die App
 * jede Minute geweckt wird, kostet also keinen Akku. Dafür nutzt er die Systemschrift,
 * eigene Schriften kann ein TextClock im Widget nicht. Ort und Zeitunterschied kommen wie bei
 * den anderen Widgets als Bild in der App-Schrift.
 */
class ClockWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = LoveRepository(context).current().forWidget()
        provideContent { ClockContent(settings) }
    }

    companion object {
        /**
         * Die Beziehung, deren Ort das Widget zeigt: zuerst die fürs Widget gewählte, sonst die erste
         * mit eingeschalteter Fernbeziehung und Ort, zuletzt irgendeine mit Ort. null = nirgends ein Ort.
         */
        fun place(settings: LoveSettings): Relationship? {
            val all = (listOf(settings.widget) + settings.relationships).filter { Distance.isZone(it.farZone) }
            return all.firstOrNull { it.distance } ?: all.firstOrNull()
        }
    }
}

@androidx.compose.runtime.Composable
private fun ClockContent(settings: LoveSettings) {
    val context = LocalContext.current
    val size = LocalSize.current
    val wide = size.width >= 200.dp
    val flat = size.height < 110.dp
    val tall = size.height >= WidgetLayout.TALL
    val k = WidgetLayout.scale(size)
    val heading = WidgetText.typeface(context, settings.font, heading = true)
    val body = WidgetText.typeface(context, settings.font, heading = false)
    val room = size.width.value - 36f
    val r = ClockWidget.place(settings)

    fun line(text: String, typeface: Typeface, sizeSp: Float, color: Int, weight: Int = 400) =
        WidgetText.fit(context, text, typeface, sizeSp * k, color, room, weight)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .widgetCorners()
            .background(ImageProvider(R.drawable.widget_card_bg))
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
            Image(
                ImageProvider((r ?: settings.widget).kind.widgetDeco),
                contentDescription = null,
                modifier = GlanceModifier.size(WidgetLayout.decoSize(size, flat, wide)),
            )
        }
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 18.dp, vertical = if (flat) 10.dp else 16.dp),
            verticalAlignment = if (tall && r != null) Alignment.Top else Alignment.CenterVertically,
        ) {
            val zoneId = r?.farZone
            if (r == null || zoneId == null) {
                val title = context.getString(R.string.widget_clock_empty)
                val hint = context.getString(R.string.widget_clock_empty_hint)
                TextImage(line(title, heading, 16f, WHITE, weight = 600), title)
                Spacer(GlanceModifier.height(4.dp))
                TextImage(line(hint, body, 12f, SOFT), hint)
                return@Column
            }
            val name = r.farPlaceName ?: Distance.cityName(zoneId)
            TextImage(line(name, heading, 13f, SOFT), name)
            if (tall) {
                Spacer(GlanceModifier.defaultWeight())
            } else {
                Spacer(GlanceModifier.height(if (flat) 2.dp else 4.dp))
            }
            val clockSp = WidgetClock.fitSize(context, if (flat) 30f else if (wide) 44f else 36f, k, room)
            AndroidRemoteViews(WidgetClock.views(context, zoneId, clockSp, date = !flat))
            Spacer(GlanceModifier.height(if (flat) 2.dp else 6.dp))
            val diff = WidgetClock.difference(context, zoneId)
            TextImage(line(diff, body, 11f, SOFT), diff)
        }
    }
}

/** Uhr und Datum als TextClock und der Text für den Zeitunterschied */
internal object WidgetClock {
    /** Layout mit TextClock für Uhrzeit (und Datum) in [zone], läuft von allein weiter */
    fun views(context: Context, zone: String, clockSp: Float, date: Boolean): RemoteViews {
        val locale = locale(context)
        return RemoteViews(context.packageName, R.layout.widget_clock_time).apply {
            setString(R.id.widget_clock_time, "setTimeZone", zone)
            setCharSequence(R.id.widget_clock_time, "setFormat12Hour", DateFormat.getBestDateTimePattern(locale, "hmma"))
            setCharSequence(R.id.widget_clock_time, "setFormat24Hour", DateFormat.getBestDateTimePattern(locale, "Hmm"))
            setTextViewTextSize(R.id.widget_clock_time, TypedValue.COMPLEX_UNIT_SP, clockSp)
            if (date) {
                val pattern = DateFormat.getBestDateTimePattern(locale, "EEEdMMM")
                setString(R.id.widget_clock_date, "setTimeZone", zone)
                setCharSequence(R.id.widget_clock_date, "setFormat12Hour", pattern)
                setCharSequence(R.id.widget_clock_date, "setFormat24Hour", pattern)
                setViewVisibility(R.id.widget_clock_date, android.view.View.VISIBLE)
            } else {
                setViewVisibility(R.id.widget_clock_date, android.view.View.GONE)
            }
        }
    }

    /**
     * Schriftgröße der Uhr: [wantSp] mal [scale], aber höchstens so groß, dass die breiteste
     * Uhrzeit (z. B. „12:58 PM“) in [roomDp] passt. Der TextClock kann sich nicht selbst verkleinern.
     */
    fun fitSize(context: Context, wantSp: Float, scale: Float, roomDp: Float): Float {
        val res = context.resources
        val target = wantSp * scale
        val paint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = target * res.displayMetrics.density * res.configuration.fontScale
        }
        val pattern = if (DateFormat.is24HourFormat(context)) {
            DateFormat.getBestDateTimePattern(locale(context), "Hmm")
        } else {
            DateFormat.getBestDateTimePattern(locale(context), "hmma")
        }
        // Breiteste Uhrzeit: zweistellige Stunde, bei 12 Stunden mit „PM“
        val hour = if (DateFormat.is24HourFormat(context)) 20 else 12
        val widest = Calendar.getInstance().apply { set(2000, Calendar.JANUARY, 1, hour, 58) }
        val sample = DateFormat.format(pattern, widest).toString()
        val width = paint.measureText(sample) / res.displayMetrics.density
        return if (width <= roomDp) target else (target * roomDp / width * 0.97f).coerceAtLeast(wantSp * 0.5f)
    }

    /** „7 Stunden später als hier“ oder „Gleiche Uhrzeit wie hier“ */
    fun difference(context: Context, zone: String): String {
        val offset = Distance.offsetMinutes(TimeZone.of(zone), TimeZone.currentSystemDefault(), Clock.System.now())
        if (offset == 0) return context.getString(R.string.distance_same_time)
        val res = context.resources
        val h = abs(offset) / 60
        val m = abs(offset) % 60
        val amount = listOfNotNull(
            h.takeIf { it > 0 }?.let { res.getQuantityString(R.plurals.hours, it, formatNumber(it.toLong())) },
            m.takeIf { it > 0 }?.let { res.getQuantityString(R.plurals.minutes, it, formatNumber(it.toLong())) },
        ).joinToString(" ")
        return context.getString(if (offset > 0) R.string.distance_later else R.string.distance_earlier, amount)
    }

    private fun locale(context: Context): Locale = context.resources.configuration.locales[0]
}

class ClockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockWidget()

    /**
     * Reist man selbst in eine andere Zeitzone oder stellt die Uhr um, stimmt der Zeitunterschied
     * nicht mehr. Die Uhrzeit dort läuft von allein richtig weiter, nur der Text wird neu gezeichnet.
     */
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_TIMEZONE_CHANGED || intent.action == Intent.ACTION_TIME_CHANGED) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    LoveWidget.refreshClock(context.applicationContext)
                } finally {
                    pending.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }
}
