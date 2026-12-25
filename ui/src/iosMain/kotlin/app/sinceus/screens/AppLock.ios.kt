package app.sinceus.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.lock_no_screen_lock
import app.sinceus.ui.res.lock_prompt
import app.sinceus.ui.res.lock_title
import app.sinceus.ui.res.lock_unlock
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSDate
import platform.Foundation.NSUserDefaults
import platform.Foundation.timeIntervalSince1970
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationState
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * App-Sperre auf dem iPhone: Beim Öffnen fragt die App nach Face ID, Touch ID oder dem Code
 * des iPhones, wie auf Android. Die Einstellung gehört zu diesem Gerät und wird deshalb
 * nicht gesichert oder abgeglichen.
 */
internal object AppLock {
    private const val KEY = "app_lock"

    /** So lange darf die App im Hintergrund sein (z. B. für die Dateien-App), ohne neu zu sperren */
    private const val GRACE_SECONDS = 60.0

    private val defaults get() = NSUserDefaults.standardUserDefaults
    private val scope = MainScope()

    /** Ob die Sperre eingeschaltet ist */
    val enabled = mutableStateOf(defaults.boolForKey(KEY))

    /** Ob die App gerade abgedeckt ist */
    val locked = mutableStateOf(enabled.value)

    /** Hinweis, dass am iPhone erst ein Code eingerichtet werden muss */
    val noPasscode = mutableStateOf(false)

    // Zeitpunkt (Sekunden seit 1970), zu dem die App in den Hintergrund ging; 0 = noch nie
    private var leftAt = 0.0
    private var asking = false
    private var autoPrompted = false

    // Echte Uhrzeit statt Zeit seit Gerätestart: Die bleibt stehen, solange das iPhone schläft,
    // dann käme die App nach Stunden im gesperrten iPhone noch ohne Face ID auf
    private val clock get() = NSDate().timeIntervalSince1970

    /** Ohne Code am iPhone gibt es nichts, womit man entsperren könnte */
    @OptIn(ExperimentalForeignApi::class)
    private fun canLock(): Boolean = LAContext().canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, null)

    /** Die App geht in den Hintergrund */
    fun left() {
        leftAt = clock
    }

    /** Die App ist wieder vorne: nach mehr als einer Minute neu sperren und einmal von selbst fragen */
    fun returned() {
        // Wurde die Uhr zurückgestellt, lieber sperren
        val away = clock - leftAt
        if (enabled.value && leftAt != 0.0 && (away >= GRACE_SECONDS || away < 0)) {
            locked.value = true
            autoPrompted = false
        }
        // Wer abbricht, kann über den Knopf erneut entsperren, ohne dass sofort wieder gefragt wird.
        // Noch nicht ganz vorne (Start): dann fragt erst der nächste Aufruf, sonst lehnt das System ab
        val active = UIApplication.sharedApplication.applicationState == UIApplicationState.UIApplicationStateActive
        if (locked.value && !autoPrompted && active) {
            autoPrompted = true
            unlock()
        }
    }

    /** Fragt nach Face ID, Touch ID oder Code */
    fun unlock() {
        if (!canLock()) {
            // Code am iPhone entfernt: dann kann auch die App nicht gesperrt bleiben
            set(false)
            return
        }
        ask { ok -> if (ok) locked.value = false }
    }

    /**
     * Sperre ein- oder ausschalten. Beim Einschalten fragt das iPhone einmal nach Face ID oder
     * Touch ID; erst wenn das klappt, ist die Sperre an. So erlaubt man Face ID gleich mit.
     */
    fun setEnabled(on: Boolean) {
        if (!on) {
            set(false)
            return
        }
        if (!canLock()) {
            showNoPasscode()
            return
        }
        ask { ok -> if (ok) set(true) }
    }

    private fun set(on: Boolean) {
        defaults.setBool(on, KEY)
        enabled.value = on
        if (!on) locked.value = false
    }

    private fun showNoPasscode() {
        noPasscode.value = true
        scope.launch {
            delay(5_000)
            noPasscode.value = false
        }
    }

    private fun ask(onResult: (Boolean) -> Unit) {
        if (asking) return
        asking = true
        scope.launch {
            val reason = getString(Res.string.lock_prompt)
            LAContext().evaluatePolicy(LAPolicyDeviceOwnerAuthentication, reason) { ok, _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    asking = false
                    onResult(ok)
                }
            }
        }
    }
}

/** Deckt die App ab, solange sie gesperrt ist, und zeigt den Hinweis ohne Code am iPhone */
@Composable
internal fun BoxScope.AppLockLayer(colors: String, font: String) {
    if (AppLock.locked.value) {
        SinceUsTheme(colors, font) { LockScreen(onUnlock = AppLock::unlock) }
    }
    if (AppLock.noPasscode.value) {
        SinceUsTheme(colors, font) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp),
            ) {
                Text(stringResource(Res.string.lock_no_screen_lock), Modifier.padding(12.dp), textAlign = TextAlign.Center)
            }
        }
    }
}

/** Wie der Sperrbildschirm auf Android: ganzflächig, Tipps gehen nicht zur App darunter durch */
@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Rounded.Lock, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(Res.string.lock_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onUnlock) { Text(stringResource(Res.string.lock_unlock)) }
        }
    }
}
