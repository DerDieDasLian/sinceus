package app.sinceus.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.sinceus.data.FileSource
import app.sinceus.data.ZipReader
import app.sinceus.data.locked.LockedFileReader
import app.sinceus.data.locked.LockedFileWriter
import app.sinceus.data.now
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.backup_export
import app.sinceus.ui.res.backup_restored
import app.sinceus.ui.res.cancel
import app.sinceus.ui.res.locked_hide_password
import app.sinceus.ui.res.locked_no_recovery
import app.sinceus.ui.res.locked_not_locked
import app.sinceus.ui.res.locked_only_in_app
import app.sinceus.ui.res.locked_open_failed
import app.sinceus.ui.res.locked_password
import app.sinceus.ui.res.locked_password_min
import app.sinceus.ui.res.locked_password_mismatch
import app.sinceus.ui.res.locked_password_repeat
import app.sinceus.ui.res.locked_plain_backup
import app.sinceus.ui.res.locked_plain_backup_summary
import app.sinceus.ui.res.locked_plain_pdf
import app.sinceus.ui.res.locked_plain_pdf_summary
import app.sinceus.ui.res.locked_protect
import app.sinceus.ui.res.locked_protect_summary
import app.sinceus.ui.res.locked_save
import app.sinceus.ui.res.locked_show_password
import app.sinceus.ui.res.locked_title_backup
import app.sinceus.ui.res.locked_title_photobook
import app.sinceus.ui.res.locked_title_save_photobook
import app.sinceus.ui.res.locked_unlock
import app.sinceus.ui.res.locked_unlock_backup_text
import app.sinceus.ui.res.locked_unlock_photobook_text
import app.sinceus.ui.res.locked_unlock_restore
import app.sinceus.ui.res.locked_unlocking
import app.sinceus.ui.res.locked_wrong_password
import app.sinceus.ui.res.photobook_failed
import app.sinceus.ui.res.photobook_file
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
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
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault

/**
 * Mit Passwort geschützte Fotobücher und Sicherungen (`.sinceuslock`) auf dem iPhone öffnen.
 * Eine Sicherung wird eingespielt, ein Fotobuch als normales PDF zum Speichern oder Teilen
 * angeboten. Beim Speichern fragt [protect] wie auf Android, ob die Datei ein Passwort bekommt.
 */
internal object LockedFiles {
    /** Geöffnete geschützte Datei im Zwischenspeicher, null = kein Dialog */
    class Request(val path: String, val kind: LockedFileReader.Kind, val busy: Boolean = false, val wrong: Boolean = false)

    val request = mutableStateOf<Request?>(null)

    /** Kurzer Hinweis oben (z. B. „Sicherung eingespielt“) */
    val note = mutableStateOf<StringResource?>(null)

    private val scope = MainScope()
    private val fs = FileSystem.SYSTEM

    /** Fotobuch oder Sicherung, die gleich gespeichert wird; null = kein Dialog */
    class Saving internal constructor(
        val kind: LockedFileReader.Kind,
        internal val name: String,
        internal val onShareFile: (String) -> Unit,
        internal val make: suspend () -> String?,
        val busy: Boolean = false,
    )

    val saving = mutableStateOf<Saving?>(null)

    /**
     * Fragt vor dem Speichern: normal oder mit Passwort geschützt. [make] legt die normale Datei
     * im Zwischenspeicher an und liefert ihren Pfad (null = fehlgeschlagen). Mit Passwort wird
     * daraus `[name].sinceuslock`, die ungeschützte Datei wird gleich wieder gelöscht.
     */
    fun protect(kind: LockedFileReader.Kind, name: String, onShareFile: (String) -> Unit, make: suspend () -> String?) {
        if (saving.value?.busy == true) return
        saving.value = Saving(kind, name, onShareFile, make)
    }

    fun cancelSaving() {
        if (saving.value?.busy == true) return
        saving.value = null
    }

    /** Speichert mit [password] geschützt oder ohne (null) und bietet die Datei zum Speichern an */
    @OptIn(BetaInteropApi::class)
    fun save(password: String?) {
        val s = saving.value ?: return
        if (s.busy) return
        saving.value = Saving(s.kind, s.name, s.onShareFile, s.make, busy = true)
        scope.launch {
            var plain: String? = null
            val locked = NSTemporaryDirectory().trimEnd('/') + "/" + s.name + "." + LockedFileWriter.EXTENSION
            try {
                plain = s.make() ?: throw IllegalStateException("not written")
                if (password == null) {
                    s.onShareFile(plain)
                } else {
                    withContext(Dispatchers.Default) {
                        val header = LockedFileWriter.newHeader(s.kind) { randomBytes(it) }
                        // Wie auf Android: Unicode NFC, damit Umlaute auf jedem Gerät dieselben Bytes ergeben
                        val bytes = NSString.create(string = password).precomposedStringWithCanonicalMapping.encodeToByteArray()
                        val key = LockedFileReader.deriveKey(header, bytes)
                        bytes.fill(0)
                        try {
                            delete(locked)
                            FileSource(plain).use { source ->
                                fs.write(locked.toPath()) {
                                    LockedFileWriter.encrypt(source, header, key) { block -> write(block) }
                                }
                            }
                        } finally {
                            key.fill(0)
                        }
                    }
                    // Die ungeschützte Fassung nicht im Zwischenspeicher liegen lassen
                    delete(plain)
                    s.onShareFile(locked)
                }
            } catch (_: Exception) {
                plain?.let(::delete)
                delete(locked)
                if (s.kind == LockedFileReader.Kind.PHOTOBOOK) show(Res.string.photobook_failed)
            } finally {
                saving.value = null
            }
        }
    }

    /** Sichere Zufallsbytes vom System für Salt und Nonce */
    @OptIn(ExperimentalForeignApi::class)
    private fun randomBytes(count: Int): ByteArray {
        val bytes = ByteArray(count)
        val ok = bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, count.toULong(), it.addressOf(0)) }
        check(ok == errSecSuccess) { "no random bytes" }
        return bytes
    }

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
    LockedFiles.saving.value?.let { saving ->
        SinceUsTheme(colors, font) {
            ProtectDialog(saving, onDismiss = LockedFiles::cancelSaving, onConfirm = LockedFiles::save)
        }
    }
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

/** Wie ProtectDialog in der Android-App: normal oder mit Passwort speichern */
@Composable
private fun ProtectDialog(saving: LockedFiles.Saving, onDismiss: () -> Unit, onConfirm: (String?) -> Unit) {
    var protect by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val longEnough = password.length >= LockedFileWriter.MIN_PASSWORD
    val same = password == repeat
    val ready = (!protect || (longEnough && same)) && !saving.busy
    val photobook = saving.kind == LockedFileReader.Kind.PHOTOBOOK
    val confirm = {
        if (ready) onConfirm(if (protect) password else null)
    }
    AlertDialog(
        onDismissRequest = { if (!saving.busy) onDismiss() },
        icon = { Icon(Icons.Rounded.Lock, null) },
        title = { Text(stringResource(if (photobook) Res.string.locked_title_save_photobook else Res.string.backup_export)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.selectableGroup()) {
                    Choice(
                        selected = !protect,
                        enabled = !saving.busy,
                        title = stringResource(if (photobook) Res.string.locked_plain_pdf else Res.string.locked_plain_backup),
                        summary = stringResource(if (photobook) Res.string.locked_plain_pdf_summary else Res.string.locked_plain_backup_summary),
                    ) { protect = false }
                    Choice(
                        selected = protect,
                        enabled = !saving.busy,
                        title = stringResource(Res.string.locked_protect),
                        summary = stringResource(Res.string.locked_protect_summary),
                    ) { protect = true }
                }
                if (protect) {
                    PasswordField(
                        value = password,
                        onValue = { password = it },
                        label = stringResource(Res.string.locked_password),
                        visible = visible,
                        onVisible = { visible = it },
                        error = password.isNotEmpty() && !longEnough,
                        support = stringResource(Res.string.locked_password_min, LockedFileWriter.MIN_PASSWORD),
                        imeAction = ImeAction.Next,
                        enabled = !saving.busy,
                    )
                    PasswordField(
                        value = repeat,
                        onValue = { repeat = it },
                        label = stringResource(Res.string.locked_password_repeat),
                        visible = visible,
                        onVisible = { visible = it },
                        error = repeat.isNotEmpty() && !same,
                        support = if (repeat.isNotEmpty() && !same) stringResource(Res.string.locked_password_mismatch) else null,
                        imeAction = ImeAction.Done,
                        onDone = confirm,
                        enabled = !saving.busy,
                    )
                    if (photobook) Text(stringResource(Res.string.locked_only_in_app), style = MaterialTheme.typography.bodySmall)
                    Text(
                        stringResource(Res.string.locked_no_recovery),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (saving.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = confirm, enabled = ready) { Text(stringResource(Res.string.locked_save)) } },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving.busy) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun Choice(selected: Boolean, enabled: Boolean, title: String, summary: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValue: (String) -> Unit,
    label: String,
    visible: Boolean,
    onVisible: (Boolean) -> Unit,
    error: Boolean,
    support: String?,
    imeAction: ImeAction,
    onDone: () -> Unit = {},
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        isError = error,
        supportingText = if (support != null) {
            { Text(support) }
        } else {
            null
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        trailingIcon = {
            IconButton(onClick = { onVisible(!visible) }) {
                Icon(
                    if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    stringResource(if (visible) Res.string.locked_hide_password else Res.string.locked_show_password),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}
