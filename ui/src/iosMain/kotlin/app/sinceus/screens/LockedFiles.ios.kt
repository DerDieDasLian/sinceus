package app.sinceus.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.sinceus.data.FileSource
import app.sinceus.data.ZipReader
import app.sinceus.data.locked.LockedFileReader
import app.sinceus.data.now
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.backup_restored
import app.sinceus.ui.res.cancel
import app.sinceus.ui.res.locked_hide_password
import app.sinceus.ui.res.locked_not_locked
import app.sinceus.ui.res.locked_open_failed
import app.sinceus.ui.res.locked_password
import app.sinceus.ui.res.locked_show_password
import app.sinceus.ui.res.locked_title_backup
import app.sinceus.ui.res.locked_title_photobook
import app.sinceus.ui.res.locked_unlock
import app.sinceus.ui.res.locked_unlock_backup_text
import app.sinceus.ui.res.locked_unlock_photobook_text
import app.sinceus.ui.res.locked_unlock_restore
import app.sinceus.ui.res.locked_unlocking
import app.sinceus.ui.res.locked_wrong_password
import app.sinceus.ui.res.photobook_file
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import okio.FileSystem
import okio.Path.Companion.toPath
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.create
import platform.Foundation.precomposedStringWithCanonicalMapping

/**
 * Mit Passwort geschützte Fotobücher und Sicherungen (`.sinceuslock`) auf dem iPhone öffnen.
 * Eine Sicherung wird eingespielt, ein Fotobuch als normales PDF zum Speichern oder Teilen
 * angeboten. Schützen lassen sich Dateien vorerst nur auf Android.
 */
internal object LockedFiles {
    /** Geöffnete geschützte Datei im Zwischenspeicher, null = kein Dialog */
    class Request(val path: String, val kind: LockedFileReader.Kind, val busy: Boolean = false, val wrong: Boolean = false)

    val request = mutableStateOf<Request?>(null)

    /** Kurzer Hinweis oben (z. B. „Sicherung eingespielt“) */
    val note = mutableStateOf<StringResource?>(null)

    private val scope = MainScope()
    private val fs = FileSystem.SYSTEM

    /** Ist die Datei unter [path] geschützt, fragt die App nach dem Passwort. false = keine geschützte Datei */
    fun offer(path: String): Boolean {
        val kind = runCatching {
            FileSource(path).use { source ->
                if (LockedFileReader.isLocked(source)) LockedFileReader.readHeader(source).kind else null
            }
        }.getOrNull()
        if (kind == null) {
            // Beginnt wie eine geschützte Datei, lässt sich aber nicht lesen (neuere Version, beschädigt)
            val marked = runCatching { FileSource(path).use(LockedFileReader::isLocked) }.getOrDefault(false)
            if (!marked) return false
            delete(path)
            show(Res.string.locked_open_failed)
            return true
        }
        request.value = Request(path, kind)
        return true
    }

    /** Hinweis, dass die gewählte Datei nicht geschützt ist */
    fun notLocked(path: String) {
        delete(path)
        show(Res.string.locked_not_locked)
    }

    fun dismiss() {
        val r = request.value ?: return
        if (r.busy) return
        delete(r.path)
        request.value = null
    }

    /**
     * Entsperrt mit [password]: Sicherung in [data] einspielen oder das Fotobuch als PDF an
     * [onShareFile] geben.
     */
    @OptIn(BetaInteropApi::class)
    fun unlock(password: String, data: AppData, onShareFile: (String) -> Unit) {
        val r = request.value ?: return
        if (r.busy) return
        request.value = Request(r.path, r.kind, busy = true)
        scope.launch {
            val plain = NSTemporaryDirectory().trimEnd('/') + "/unlocked-" + LocalDate.now() + "-" + r.path.hashCode().toUInt()
            try {
                withContext(Dispatchers.Default) {
                    FileSource(r.path).use { source ->
                        val header = LockedFileReader.readHeader(source)
                        // Wie auf Android: Unicode NFC, damit Umlaute auf jedem Gerät dieselben Bytes ergeben
                        val bytes = NSString.create(string = password).precomposedStringWithCanonicalMapping.encodeToByteArray()
                        val key = LockedFileReader.deriveKey(header, bytes)
                        bytes.fill(0)
                        try {
                            fs.write(plain.toPath()) {
                                LockedFileReader.decrypt(source, header, key) { block -> write(block) }
                            }
                        } finally {
                            key.fill(0)
                        }
                    }
                }
                when (r.kind) {
                    LockedFileReader.Kind.BACKUP -> {
                        FileSource(plain).use { data.importBackup(ZipReader(it)) }
                        delete(plain)
                        show(Res.string.backup_restored)
                    }
                    LockedFileReader.Kind.PHOTOBOOK -> {
                        val pdf = NSTemporaryDirectory().trimEnd('/') + "/" + getString(Res.string.photobook_file) + " " + LocalDate.now() + ".pdf"
                        delete(pdf)
                        fs.atomicMove(plain.toPath(), pdf.toPath())
                        onShareFile(pdf)
                    }
                }
                delete(r.path)
                request.value = null
            } catch (_: LockedFileReader.WrongPasswordException) {
                delete(plain)
                request.value = Request(r.path, r.kind, wrong = true)
            } catch (_: Exception) {
                // Nie eine halb entschlüsselte Datei liegen lassen
                delete(plain)
                delete(r.path)
                request.value = null
                show(Res.string.locked_open_failed)
            }
        }
    }

    private fun show(text: StringResource) {
        note.value = text
        scope.launch {
            delay(5_000)
            if (note.value == text) note.value = null
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun delete(path: String) {
        NSFileManager.defaultManager.removeItemAtPath(path, error = null)
    }
}

/** Passwort-Dialog und Hinweise für geschützte Dateien, über der App */
@Composable
internal fun BoxScope.LockedFilesLayer(colors: String, font: String, data: AppData, onShareFile: (String) -> Unit) {
    val r = LockedFiles.request.value
    if (r != null) {
        SinceUsTheme(colors, font) {
            UnlockDialog(r, onDismiss = LockedFiles::dismiss, onUnlock = { LockedFiles.unlock(it, data, onShareFile) })
        }
    }
    val note = LockedFiles.note.value
    if (note != null) {
        SinceUsTheme(colors, font) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp),
            ) {
                Text(stringResource(note), Modifier.padding(12.dp), textAlign = TextAlign.Center)
            }
        }
    }
}

/** Wie UnlockDialog in der Android-App */
@Composable
private fun UnlockDialog(request: LockedFiles.Request, onDismiss: () -> Unit, onUnlock: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val backup = request.kind == LockedFileReader.Kind.BACKUP
    val unlock = {
        if (password.isNotEmpty() && !request.busy) onUnlock(password)
    }
    AlertDialog(
        onDismissRequest = { if (!request.busy) onDismiss() },
        icon = { Icon(Icons.Rounded.LockOpen, null) },
        title = { Text(stringResource(if (backup) Res.string.locked_title_backup else Res.string.locked_title_photobook)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(if (backup) Res.string.locked_unlock_backup_text else Res.string.locked_unlock_photobook_text))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(Res.string.locked_password)) },
                    singleLine = true,
                    enabled = !request.busy,
                    isError = request.wrong,
                    supportingText = if (request.wrong) {
                        { Text(stringResource(Res.string.locked_wrong_password)) }
                    } else {
                        null
                    },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { unlock() }),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                stringResource(if (visible) Res.string.locked_hide_password else Res.string.locked_show_password),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (request.busy) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(Res.string.locked_unlocking), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = unlock, enabled = password.isNotEmpty() && !request.busy) {
                Text(stringResource(if (backup) Res.string.locked_unlock_restore else Res.string.locked_unlock))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !request.busy) { Text(stringResource(Res.string.cancel)) }
        },
    )
}
