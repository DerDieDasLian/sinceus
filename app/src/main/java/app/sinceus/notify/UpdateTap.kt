package app.sinceus.notify

import android.content.Context
import android.content.Intent
import java.security.SecureRandom

/**
 * Merkt sich, welche Update-Mitteilung zuletzt gezeigt wurde. Die Mitteilung trägt ein zufälliges
 * Zeichen mit, und nur ein Tipp mit genau diesem Zeichen startet den Download in der App.
 * Das Zeichen gilt einmal und wird danach verworfen.
 */
object UpdateTap {
    const val EXTRA_TOKEN = "app.sinceus.extra.UPDATE_TOKEN"

    private const val PREFS = "update_tap"
    private const val KEY_TOKEN = "token"

    /** Neues Zeichen für die nächste Update-Mitteilung, ersetzt das alte. */
    fun issue(context: Context): String {
        val token = newToken()
        prefs(context).edit().putString(KEY_TOKEN, token).apply()
        return token
    }

    /** true, wenn [intent] von der zuletzt gezeigten Update-Mitteilung kommt. Danach gilt das Zeichen nicht mehr. */
    fun consume(context: Context, intent: Intent): Boolean {
        val prefs = prefs(context)
        val expected = prefs.getString(KEY_TOKEN, null)
        if (!matches(expected, intent.getStringExtra(EXTRA_TOKEN))) return false
        prefs.edit().remove(KEY_TOKEN).apply()
        return true
    }

    internal fun newToken(): String {
        val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return bytes.joinToString("") { "%02x".format(it) }
    }

    internal fun matches(expected: String?, given: String?): Boolean =
        !expected.isNullOrEmpty() && given != null &&
            java.security.MessageDigest.isEqual(expected.toByteArray(), given.toByteArray())

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
