package app.sinceus.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.compose
import androidx.test.core.app.ApplicationProvider
import app.sinceus.data.LoveRepository
import app.sinceus.data.minusDays
import app.sinceus.data.minusMonths
import app.sinceus.data.minusYears
import app.sinceus.data.now
import app.sinceus.data.plusDays
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Rendert die Widgets als PNG nach app/build/screenshots/widgets. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "de-night-xxhdpi")
class WidgetRenderTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun setUp(): Unit = runBlocking {
        java.util.Locale.setDefault(
            if (context.resources.configuration.locales[0].language == "de") java.util.Locale.GERMANY else java.util.Locale.US,
        )
        val repo = LoveRepository(context)
        repo.setNames(listOf("Alex", "Sam"))
        // Gut 5 Monate vor heute: Der Balken zum nächsten Monatstag ist dann etwa halb voll
        repo.setStartDate(LocalDate.now().minusMonths(5).minusDays(15))
    }

    @Test
    fun days() = render(LoveWidget(), "days_2x2", DpSize(160.dp, 150.dp))

    @Test
    @Config(qualifiers = "en-night-xxhdpi")
    fun daysEnglish() = render(LoveWidget(), "days_2x2_en", DpSize(160.dp, 150.dp))

    @Test
    fun card() = render(CardWidget(), "card_3x2", DpSize(250.dp, 150.dp))

    @Test
    @Config(qualifiers = "en-night-xxhdpi")
    fun cardEnglish() = render(CardWidget(), "card_3x2_en", DpSize(250.dp, 150.dp))

    @Test
    fun cardSmall() = render(CardWidget(), "card_2x2", DpSize(160.dp, 150.dp))

    @Test
    fun cardLarge() = render(CardWidget(), "card_4x2", DpSize(330.dp, 180.dp))

    @Test
    fun cardFlat() = render(CardWidget(), "card_4x1", DpSize(330.dp, 90.dp))

    @Test
    fun countdown(): Unit = runBlocking {
        LoveRepository(context).saveMoment(app.sinceus.data.Moment("trip", "Urlaub am Meer", LocalDate.now().plusDays(12)), emptyList())
        render(CountdownWidget(), "countdown_3x2", DpSize(250.dp, 150.dp))
    }

    @Test
    @Config(qualifiers = "en-night-xxhdpi")
    fun countdownEnglish(): Unit = runBlocking {
        LoveRepository(context).saveMoment(app.sinceus.data.Moment("trip", "Holiday by the sea", LocalDate.now().plusDays(12)), emptyList())
        render(CountdownWidget(), "countdown_3x2_en", DpSize(250.dp, 150.dp))
    }

    @Test
    fun countdownSmall(): Unit = runBlocking {
        LoveRepository(context).saveMoment(app.sinceus.data.Moment("trip", "Urlaub am Meer", LocalDate.now().plusDays(1)), emptyList())
        render(CountdownWidget(), "countdown_2x2", DpSize(160.dp, 150.dp))
    }

    @Test
    fun clockEmpty() = render(ClockWidget(), "clock_empty_2x2", DpSize(160.dp, 150.dp))

    @Test
    fun clock(): Unit = runBlocking {
        farPlace()
        render(ClockWidget(), "clock_3x2", DpSize(250.dp, 150.dp))
    }

    @Test
    @Config(qualifiers = "en-night-xxhdpi")
    fun clockEnglish(): Unit = runBlocking {
        farPlace()
        render(ClockWidget(), "clock_2x2_en", DpSize(160.dp, 150.dp))
    }

    @Test
    fun clockFlat(): Unit = runBlocking {
        farPlace()
        render(ClockWidget(), "clock_4x1", DpSize(330.dp, 90.dp))
    }

    private suspend fun farPlace() {
        val repo = LoveRepository(context)
        repo.saveRelationship(repo.current().relationships.first().copy(distance = true, farZone = "Asia/Manila"))
    }

    @Test
    fun memoryEmpty() = render(MemoryWidget(), "memory_empty_3x2", DpSize(250.dp, 150.dp))

    @Test
    fun memory(): Unit = runBlocking {
        LoveRepository(context).saveMoment(app.sinceus.data.Moment("date", "Erstes Date", LocalDate.now().minusYears(2)), emptyList())
        render(MemoryWidget(), "memory_3x2", DpSize(250.dp, 150.dp))
    }

    @Test
    fun memoryPhotoStaysSmall() {
        // Großes Testfoto: das Widget muss es trotzdem klein genug übertragen
        val file = File(context.filesDir, "memory_test.jpg")
        val photo = Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888)
        Canvas(photo).drawColor(0xFF6A4C93.toInt())
        file.outputStream().use { photo.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        val bytes = MemoryWidget.jpeg(context, file.path, 330f, 180f)
        org.junit.Assert.assertNotNull(bytes)
        org.junit.Assert.assertTrue("Foto zu groß: ${bytes!!.size / 1024} KB", bytes.size < 400 * 1024)
    }

    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    private fun render(widget: GlanceAppWidget, name: String, size: DpSize): Unit = runBlocking {
        setUp()
        val views = widget.compose(context, size = size)
        val parcel = android.os.Parcel.obtain()
        views.writeToParcel(parcel, 0)
        val kb = parcel.dataSize() / 1024
        parcel.recycle()
        println("WIDGET $name parcel=$kb KB")
        // Über ca. 1 MB verwirft Android das Update, dann fehlt das Bild im Widget
        org.junit.Assert.assertTrue("Widget-Update zu groß: $kb KB", kb < 400)
        val density = context.resources.displayMetrics.density
        val w = (size.width.value * density).toInt()
        val h = (size.height.value * density).toInt()
        val parent = FrameLayout(context)
        val view = views.apply(context, parent)
        parent.addView(view)
        parent.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        parent.layout(0, 0, w, h)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Durchsichtiger Hintergrund, damit die runden Ecken auch auf der Website und als Vorschau sauber sind
        canvas.drawColor(android.graphics.Color.TRANSPARENT)
        parent.draw(canvas)
        val dir = File("build/screenshots/widgets").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
