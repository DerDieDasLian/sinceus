package app.sinceus

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Sprache der App unabhängig vom Handy. Ab Android 13 übernimmt das System die Einstellung
 * (sie steht dann auch in den App-Infos), davor merkt sich die App die Wahl selbst.
 */
object AppLanguage {
    /** "" = wie das Handy, danach die Sprachen aus appLanguages in build.gradle.kts (Hauptordner) */
    val OPTIONS = listOf("") + BuildConfig.APP_LANGUAGES.split(",")

    /** Englisch und Deutsch werden direkt geschrieben, nicht übersetzt: In der Sprachauswahl steht bei ihnen keine Zahl */
    val SOURCE = setOf("en", "de")

    /** Wie weit eine Sprache übersetzt ist (0 bis 100), berechnet beim Bauen. */
    val PROGRESS: Map<String, Int> = BuildConfig.APP_LANGUAGE_PROGRESS.split(",")
        .mapNotNull { entry -> entry.split("=").takeIf { it.size == 2 }?.let { (tag, pct) -> pct.toIntOrNull()?.let { tag to it } } }
        .toMap()

    private const val PREFS = "language"
    private const val KEY = "tag"

    fun current(context: Context): String =
        if (Build.VERSION.SDK_INT >= 33) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) "" else match(locales[0])
        } else {
            stored(context)
        }.takeIf { it in OPTIONS }.orEmpty()

    /** Passender Eintrag aus [OPTIONS]: erst genau (z. B. „zh-CN“), sonst nur nach Sprache (z. B. „de-AT“ → „de“) */
    private fun match(locale: Locale): String =
        OPTIONS.firstOrNull { it.isNotEmpty() && it == locale.toLanguageTag() }
            ?: OPTIONS.firstOrNull { it.isNotEmpty() && Locale.forLanguageTag(it).language == locale.language }
            ?: ""

    fun set(activity: Activity, tag: String) {
        if (Build.VERSION.SDK_INT >= 33) {
            // Das System startet die Activity danach selbst neu
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
            if (tag.isEmpty()) Locale.setDefault(Resources.getSystem().configuration.locales[0])
            activity.recreate()
        }
    }

    /** Vor Android 13: Kontext mit der gewählten Sprache, sonst unverändert */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = stored(base).takeIf { it in OPTIONS && it.isNotEmpty() } ?: return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    private fun stored(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "").orEmpty()
}
