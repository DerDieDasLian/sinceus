package app.sinceus.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import app.sinceus.BuildConfig
import app.sinceus.R

/**
 * Fehler melden und Ideen teilen, ohne dass die App selbst ins Internet muss:
 * Es wird nur ein Link oder eine Mail-App geöffnet. Mitgeschickt werden nur
 * Version, Bezugsquelle und Handymodell, nie Namen, Daten oder Fotos.
 */
object Feedback {
    private const val REPO = Links.REPO
    private const val MAIL = Links.MAIL
    const val WEBLATE = Links.WEBLATE
    const val SCOPE = Links.SCOPE

    /** Freiwillige Unterstützung, nur in der GitHub- und F-Droid-Version sichtbar */
    const val SUPPORT = Links.SUPPORT

    /** Bezugsquelle genau wie in der Auswahl der GitHub-Vorlage */
    private val source: String
        get() = when (BuildConfig.FLAVOR) {
            "fdroid" -> "F-Droid"
            "play" -> "Google Play"
            "github" -> "GitHub"
            else -> "Other"
        }

    private val device: String
        get() = "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}"

    /** Neue Fehlermeldung auf GitHub, Version, Quelle und Handy sind schon ausgefüllt */
    fun bugUrl(): String = "$REPO/issues/new?template=bug_report.yml" +
        "&version=" + Uri.encode(BuildConfig.VERSION_NAME) +
        "&source=" + Uri.encode(source) +
        "&device=" + Uri.encode(device)

    fun ideaUrl(): String = Links.IDEA

    /** Öffnet einen Link im Browser (gemeinsamer Teil, siehe ui/OpenWeb.android.kt) */
    fun openWeb(context: Context, url: String) = app.sinceus.ui.openWeb(context, url)

    /**
     * Öffnet die Mail-App mit einer vorbereiteten Fehlermeldung. Empfänger, Betreff und Text stehen
     * im mailto-Link selbst, denn viele Mail-Apps (z. B. Tuta, Proton, K-9) lesen die Zusatzangaben
     * im Intent nicht und öffneten bisher nur eine leere Mail oder gar nichts.
     */
    fun mailBug(context: Context) {
        val info = "Since Us ${BuildConfig.VERSION_NAME} ($source)\n$device"
        val subject = context.getString(R.string.bug_mail_subject)
        val body = context.getString(R.string.bug_mail_body, info)
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(mailto(subject, body))).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(MAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        if (start(context, intent)) return
        Toast.makeText(context, context.getString(R.string.no_mail_app, MAIL), Toast.LENGTH_LONG).show()
    }

    /** mailto-Link mit Empfänger, Betreff und Text */
    fun mailto(subject: String, body: String): String =
        "mailto:$MAIL?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body)

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
