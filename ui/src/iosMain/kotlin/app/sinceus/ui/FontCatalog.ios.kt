@file:OptIn(ExperimentalTextApi::class)

package app.sinceus.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.abril_fatface
import app.sinceus.ui.res.baloo2
import app.sinceus.ui.res.bricolage_grotesque
import app.sinceus.ui.res.caveat
import app.sinceus.ui.res.comfortaa
import app.sinceus.ui.res.cormorant_garamond
import app.sinceus.ui.res.dancing_script
import app.sinceus.ui.res.fraunces
import app.sinceus.ui.res.fredoka
import app.sinceus.ui.res.funnel_display
import app.sinceus.ui.res.funnel_sans
import app.sinceus.ui.res.great_vibes
import app.sinceus.ui.res.italiana
import app.sinceus.ui.res.josefin_sans
import app.sinceus.ui.res.lora
import app.sinceus.ui.res.montserrat
import app.sinceus.ui.res.nunito
import app.sinceus.ui.res.nunito_sans
import app.sinceus.ui.res.pacifico
import app.sinceus.ui.res.patrick_hand
import app.sinceus.ui.res.playfair
import app.sinceus.ui.res.quicksand
import app.sinceus.ui.res.raleway
import app.sinceus.ui.res.space_grotesk
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

// Die Schriftdateien kopiert ui/build.gradle.kts aus app/src/main/res/font nur für das iPhone
internal actual val fontsBundled: Boolean = true

private val weights = listOf(400, 500, 600, 700)

@Composable
internal actual fun fontFamily(file: FontFile): FontFamily? {
    val res = resourceOf(file.file) ?: return null
    // Variable Schrift: eine Datei, alle Stärken über die Achse "wght"
    return if (file.variable) {
        FontFamily(weights.map { w -> Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w))) })
    } else {
        FontFamily(Font(res))
    }
}

private fun resourceOf(name: String): FontResource? = when (name) {
    "abril_fatface" -> Res.font.abril_fatface
    "baloo2" -> Res.font.baloo2
    "bricolage_grotesque" -> Res.font.bricolage_grotesque
    "caveat" -> Res.font.caveat
    "comfortaa" -> Res.font.comfortaa
    "cormorant_garamond" -> Res.font.cormorant_garamond
    "dancing_script" -> Res.font.dancing_script
    "fraunces" -> Res.font.fraunces
    "fredoka" -> Res.font.fredoka
    "funnel_display" -> Res.font.funnel_display
    "funnel_sans" -> Res.font.funnel_sans
    "great_vibes" -> Res.font.great_vibes
    "italiana" -> Res.font.italiana
    "josefin_sans" -> Res.font.josefin_sans
    "lora" -> Res.font.lora
    "montserrat" -> Res.font.montserrat
    "nunito" -> Res.font.nunito
    "nunito_sans" -> Res.font.nunito_sans
    "pacifico" -> Res.font.pacifico
    "patrick_hand" -> Res.font.patrick_hand
    "playfair" -> Res.font.playfair
    "quicksand" -> Res.font.quicksand
    "raleway" -> Res.font.raleway
    "space_grotesk" -> Res.font.space_grotesk
    else -> null
}
