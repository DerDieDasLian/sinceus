package app.sinceus.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.no_browser
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

@Composable
actual fun rememberOpenWeb(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) { { url -> openWeb(context, url) } }
}

/**
 * Ist die GitHub-App installiert, fängt sie github.com-Links ab und zeigt statt der ausgefüllten
 * Vorlage nur die Startseite. Deshalb zuerst gezielt einen Browser fragen, erst danach jede App.
 */
fun openWeb(context: Context, url: String) {
    val view = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
    val inBrowser = Intent(view).apply {
        // Nur Apps, die jeden https-Link öffnen, also Browser
        selector = Intent(Intent.ACTION_VIEW, Uri.parse("https://")).addCategory(Intent.CATEGORY_BROWSABLE)
    }
    if (start(context, inBrowser) || start(context, view)) return
    Toast.makeText(context, runBlocking { getString(Res.string.no_browser, url) }, Toast.LENGTH_LONG).show()
}

private fun start(context: Context, intent: Intent): Boolean = try {
    context.startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}
