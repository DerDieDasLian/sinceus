package app.sinceus.ui

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.font_classic
import app.sinceus.ui.res.font_group_modern
import app.sinceus.ui.res.font_group_round
import app.sinceus.ui.res.font_group_script
import app.sinceus.ui.res.font_group_serif
import app.sinceus.ui.res.font_group_standard
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/*
 * Die Schriften der App für iPhone und Desktop. Android hat dieselbe Liste in AppFonts.kt der App
 * (dort brauchen auch die Widgets die Schriftdateien). Neue Schriften in beiden Listen eintragen.
 */

/** Eine Schriftdatei aus app/src/main/res/font, [variable] = alle Stärken in einer Datei */
class FontFile(val file: String, val variable: Boolean)

private typealias F = FontFile

/**
 * Eine Schrift zur Auswahl: [heading] für Überschriften und die großen Zahlen, [body] für den
 * übrigen Text (null = Systemschrift). Schreibschriften werden um [scale] vergrößert.
 */
class FontChoice(
    val id: String,
    val name: String,
    val group: StringResource,
    val heading: FontFile?,
    val body: FontFile? = null,
    val scale: Float = 1f,
    /** Übersetzter Name statt [name], z. B. für die klassische Schrift */
    val nameRes: StringResource? = null,
)

/** Anzeigename der Schrift in der gewählten Sprache */
@Composable
fun FontChoice.label(): String = nameRes?.let { stringResource(it) } ?: name

/** Ob die Schriftdateien auf dieser Plattform dabei sind (Android nutzt seine eigenen) */
internal expect val fontsBundled: Boolean

/** Die Schrift aus einer Datei, null = nicht dabei */
@Composable
internal expect fun fontFamily(file: FontFile): FontFamily?

object FontCatalog {
    /** Schrift für alle, die noch keine eigene gewählt haben */
    const val DEFAULT_ID = "space_grotesk"

    /** Die frühere Schrift der App (Systemschrift mit Serifen-Überschriften) */
    const val CLASSIC_ID = "standard"

    val all: List<FontChoice> = listOf(
        FontChoice(CLASSIC_ID, "", Res.string.font_group_standard, null, null, nameRes = Res.string.font_classic),
        // Rund und weich
        FontChoice("quicksand", "Quicksand", Res.string.font_group_round, F("quicksand", true), F("quicksand", true)),
        FontChoice("comfortaa", "Comfortaa", Res.string.font_group_round, F("comfortaa", true), F("comfortaa", true)),
        FontChoice("fredoka", "Fredoka", Res.string.font_group_round, F("fredoka", true), F("fredoka", true)),
        FontChoice("baloo2", "Baloo 2", Res.string.font_group_round, F("baloo2", true), F("baloo2", true)),
        // Modern und klar
        FontChoice("funnel", "Funnel", Res.string.font_group_modern, F("funnel_display", true), F("funnel_sans", true)),
        FontChoice("montserrat", "Montserrat", Res.string.font_group_modern, F("montserrat", true), F("montserrat", true)),
        FontChoice("josefin_sans", "Josefin Sans", Res.string.font_group_modern, F("josefin_sans", true), F("josefin_sans", true)),
        FontChoice("space_grotesk", "Space Grotesk", Res.string.font_group_modern, F("space_grotesk", true), F("space_grotesk", true)),
        FontChoice("bricolage_grotesque", "Bricolage Grotesque", Res.string.font_group_modern, F("bricolage_grotesque", true), F("bricolage_grotesque", true)),
        // Edel, mit Serifen
        FontChoice("fraunces", "Fraunces", Res.string.font_group_serif, F("fraunces", true), F("nunito", true)),
        FontChoice("playfair", "Playfair Display", Res.string.font_group_serif, F("playfair", true), F("nunito_sans", true)),
        FontChoice("lora", "Lora", Res.string.font_group_serif, F("lora", true), F("nunito", true)),
        FontChoice("cormorant", "Cormorant Garamond", Res.string.font_group_serif, F("cormorant_garamond", true), F("nunito", true), 1.1f),
        FontChoice("abril_fatface", "Abril Fatface", Res.string.font_group_serif, F("abril_fatface", false), F("nunito", true)),
        FontChoice("italiana", "Italiana", Res.string.font_group_serif, F("italiana", false), F("raleway", true), 1.05f),
        // Schreibschrift und Handschrift
        FontChoice("caveat", "Caveat", Res.string.font_group_script, F("caveat", true), F("quicksand", true), 1.2f),
        FontChoice("pacifico", "Pacifico", Res.string.font_group_script, F("pacifico", false), F("nunito", true)),
        FontChoice("dancing_script", "Dancing Script", Res.string.font_group_script, F("dancing_script", true), F("nunito", true), 1.1f),
        FontChoice("great_vibes", "Great Vibes", Res.string.font_group_script, F("great_vibes", false), F("quicksand", true), 1.2f),
        FontChoice("patrick_hand", "Patrick Hand", Res.string.font_group_script, F("patrick_hand", false), F("patrick_hand", false), 1.05f),
    )

    /**
     * Schriften, die es nicht mehr gibt, weil sie anderen zu ähnlich sahen (Issue #43),
     * und die ähnlichste verbliebene Schrift.
     */
    private val replaced = mapOf(
        "nunito" to "quicksand",
        "varela_round" to "quicksand",
        "rubik" to "fredoka",
        "outfit" to "space_grotesk",
        "poppins" to "montserrat",
        "lexend" to "space_grotesk",
        "raleway" to "montserrat",
        "urbanist" to "montserrat",
        "plus_jakarta_sans" to "space_grotesk",
        "sora" to "space_grotesk",
        "familjen_grotesk" to "space_grotesk",
        "schibsted_grotesk" to "space_grotesk",
        "host_grotesk" to "space_grotesk",
        "young_serif" to "fraunces",
        "gloock" to "abril_fatface",
        "sacramento" to "great_vibes",
        "kalam" to "patrick_hand",
    )

    /** Die Schrift zur gespeicherten ID; leer oder unbekannt = Standard */
    fun find(id: String): FontChoice {
        val wanted = replaced[id] ?: id.ifEmpty { DEFAULT_ID }
        return all.firstOrNull { it.id == wanted } ?: all.first { it.id == DEFAULT_ID }
    }
}

/** Material-Schriftstile mit der Schrift [id], null = Schriften sind hier nicht dabei */
@Composable
fun fontTypography(id: String): Typography? {
    if (!fontsBundled) return null
    val font = FontCatalog.find(id)
    val heading = font.heading?.let { fontFamily(it) } ?: FontFamily.Serif
    val body = font.body?.let { fontFamily(it) }
    val base = Typography()
    fun TextStyle.head(weight: FontWeight? = null) = copy(
        fontFamily = heading,
        fontWeight = weight ?: fontWeight,
        fontSize = fontSize * font.scale,
        lineHeight = lineHeight * font.scale,
    )
    fun TextStyle.text() = if (body == null) this else copy(fontFamily = body)
    return base.copy(
        displayLarge = base.displayLarge.head(FontWeight.SemiBold),
        displayMedium = base.displayMedium.head(FontWeight.SemiBold),
        displaySmall = base.displaySmall.head(),
        headlineLarge = base.headlineLarge.head(),
        headlineMedium = base.headlineMedium.head(),
        headlineSmall = base.headlineSmall.head(),
        titleLarge = base.titleLarge.head(),
        titleMedium = base.titleMedium.text(),
        titleSmall = base.titleSmall.text(),
        bodyLarge = base.bodyLarge.text(),
        bodyMedium = base.bodyMedium.text(),
        bodySmall = base.bodySmall.text(),
        labelLarge = base.labelLarge.text(),
        labelMedium = base.labelMedium.text(),
        labelSmall = base.labelSmall.text(),
    )
}
