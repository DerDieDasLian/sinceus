package app.sinceus.data

import java.text.Normalizer
import java.util.Locale

private val MARKS = Regex("\\p{Mn}+")

actual fun withoutAccents(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD).replace(MARKS, "")

actual fun displayCountry(code: String, language: String): String =
    Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.forLanguageTag(language))
