package app.sinceus.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.sinceus.data.FileSource
import app.sinceus.data.LoveSettings
import app.sinceus.data.ZipReader
import app.sinceus.data.dateOfMillis
import app.sinceus.data.mediumDate
import app.sinceus.data.now
import app.sinceus.data.nowMillis
import app.sinceus.data.sync.MergeResult
import app.sinceus.data.sync.PairingCode
import app.sinceus.data.sync.SyncCodec
import app.sinceus.data.sync.SyncCrypto
import app.sinceus.data.sync.SyncLock
import app.sinceus.data.toByteArray
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.cancel
import app.sinceus.ui.res.done
import app.sinceus.ui.res.sync_bad_qr
import app.sinceus.ui.res.sync_code_message
import app.sinceus.ui.res.sync_done
import app.sinceus.ui.res.sync_failed
import app.sinceus.ui.res.sync_folder
import app.sinceus.ui.res.sync_folder_done
import app.sinceus.ui.res.sync_folder_error
import app.sinceus.ui.res.sync_folder_failed
import app.sinceus.ui.res.sync_folder_hint
import app.sinceus.ui.res.sync_folder_last
import app.sinceus.ui.res.sync_folder_never
import app.sinceus.ui.res.sync_folder_nothing_new
import app.sinceus.ui.res.sync_folder_now
import app.sinceus.ui.res.sync_folder_now_summary
import app.sinceus.ui.res.sync_folder_off
import app.sinceus.ui.res.sync_folder_off_summary
import app.sinceus.ui.res.sync_folder_on
import app.sinceus.ui.res.sync_folder_summary
import app.sinceus.ui.res.sync_intro
import app.sinceus.ui.res.sync_intro_paired
import app.sinceus.ui.res.sync_last
import app.sinceus.ui.res.sync_not_paired
import app.sinceus.ui.res.sync_open
import app.sinceus.ui.res.sync_open_summary
import app.sinceus.ui.res.sync_pair
import app.sinceus.ui.res.sync_paired
import app.sinceus.ui.res.sync_paired_now
import app.sinceus.ui.res.sync_paired_since
import app.sinceus.ui.res.sync_paste_code
import app.sinceus.ui.res.sync_paste_code_field
import app.sinceus.ui.res.sync_paste_code_summary
import app.sinceus.ui.res.sync_paste_code_text
import app.sinceus.ui.res.sync_qr_text
import app.sinceus.ui.res.sync_scan
import app.sinceus.ui.res.sync_scan_prompt
import app.sinceus.ui.res.sync_scan_summary
import app.sinceus.ui.res.sync_send
import app.sinceus.ui.res.sync_send_failed
import app.sinceus.ui.res.sync_send_summary
import app.sinceus.ui.res.sync_share_code
import app.sinceus.ui.res.sync_share_code_hint
import app.sinceus.ui.res.sync_show_qr
import app.sinceus.ui.res.sync_show_qr_again
import app.sinceus.ui.res.sync_show_qr_again_summary
import app.sinceus.ui.res.sync_show_qr_summary
import app.sinceus.ui.res.sync_unpair
import app.sinceus.ui.res.sync_unpair_question
import app.sinceus.ui.res.sync_unpair_text
import app.sinceus.ui.res.sync_who
import app.sinceus.ui.res.widget_manual_hint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import okio.FileSystem
import okio.Path.Companion.toPath
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.NSUserDefaults
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Kopplung dieses iPhones mit anderen Handys; der Schlüssel liegt im Schlüsselbund */
internal class IosPairing(val key: ByteArray, val me: String?, val since: Long, val lastSync: Long)

/** Hinweis oben in der App nach einer Aktion des Abgleichs */
internal sealed interface SyncNote {
    data class Done(val added: Int, val changed: Int, val removed: Int) : SyncNote
    data object PairedNow : SyncNote
    data object NotPaired : SyncNote
    data object Failed : SyncNote
    data object BadCode : SyncNote
    data object SendFailed : SyncNote
    data object FolderNothingNew : SyncNote
    data class FolderDone(val changes: Int) : SyncNote
    data object FolderFailed : SyncNote
    data object WidgetHint : SyncNote
}

/**
 * Abgleich auf dem iPhone, wie auf Android: einmal koppeln (QR-Code oder geteilter Code), dann
 * verschlüsselte Abgleich-Dateien austauschen. Format und Zusammenführen kommen aus shared
 * (app.sinceus.data.sync), sodass iPhone und Android Dateien miteinander tauschen können.
 */
internal object IosSync {
    // Der Schlüssel liegt im Schlüsselbund, der Rest ist nicht geheim
    private const val SECRET = "sync_key"
    private const val ME = "sync_me"
    private const val SINCE = "sync_since"
    private const val LAST = "sync_last"

    private val scope = MainScope()
    var services: IosServices? = null
        private set
    private var primitives: IosSyncPrimitives? = null
    private var crypto: SyncCrypto? = null

    val pairing = mutableStateOf<IosPairing?>(null)
    val note = mutableStateOf<SyncNote?>(null)
    val canScan = mutableStateOf(false)

    private val defaults get() = NSUserDefaults.standardUserDefaults

    fun start(services: IosServices) {
        this.services = services
        primitives = IosSyncPrimitives(services).also { crypto = SyncCrypto(it) }
        canScan.value = services.canScanQr()
        pairing.value = load()
    }

    private fun load(): IosPairing? {
        val key = services?.loadSecret(SECRET)?.toByteArray()?.takeIf { it.size == 32 } ?: return null
        // Der Schlüsselbund überlebt das Löschen der App, die Einstellungen nicht: dann neu koppeln
        if (defaults.objectForKey(SINCE) == null) {
            services?.saveSecret(SECRET, null)
            return null
        }
        return IosPairing(
            key,
            defaults.stringForKey(ME),
            defaults.doubleForKey(SINCE).toLong(),
            defaults.doubleForKey(LAST).toLong(),
        )
    }

    private fun save(p: IosPairing?) {
        services?.saveSecret(SECRET, p?.key?.toNSData())
        if (p == null) {
            listOf(ME, SINCE, LAST).forEach { defaults.removeObjectForKey(it) }
        } else {
            if (p.me != null) defaults.setObject(p.me, ME) else defaults.removeObjectForKey(ME)
            defaults.setDouble(p.since.toDouble(), SINCE)
            defaults.setDouble(p.lastSync.toDouble(), LAST)
        }
        pairing.value = p
    }

    /** Neue Kopplung für den QR-Code anlegen (nur, wenn noch keine besteht) */
    fun create(me: String?) {
        val p = primitives ?: return
        if (pairing.value == null) save(IosPairing(p.random(32), me, nowMillis(), 0))
    }

    private fun pair(key: ByteArray, me: String?) {
        save(IosPairing(key, me, nowMillis(), 0))
        note.value = SyncNote.PairedNow
    }

    /** Kopplungscode aus einer eingefügten Nachricht übernehmen; false = kein Code von Since Us */
    fun paste(text: String, me: String?): Boolean {
        val key = PairingCode.key(text) ?: return false
        pair(key, me)
        return true
    }

    /** QR-Code des anderen Handys mit der Kamera lesen */
    fun scan(me: String?, prompt: String) {
        services?.scanQr(prompt) { text ->
            dispatch_async(dispatch_get_main_queue()) {
                if (text == null) return@dispatch_async
                val key = PairingCode.key(text)
                if (key == null) note.value = SyncNote.BadCode else pair(key, me)
            }
        }
    }

    fun setMe(me: String?) {
        pairing.value?.let { save(IosPairing(it.key, me, it.since, it.lastSync)) }
    }

    fun unpair() = save(null)

    /** Kopplungscode als Nachricht teilen; [message] enthält den Code schon */
    fun shareCode(message: String) {
        services?.shareText(message)
    }

    fun code(): String? = pairing.value?.let { PairingCode.text(it.key) }

    /** QR-Code als PNG von Core Image (Swift) */
    fun qrPng(text: String): ByteArray? = services?.qrCode(text)?.toByteArray()

    /** Abgleich-Datei schreiben, verschlüsseln und zum Teilen an Swift geben */
    fun send(data: AppData, onShareFile: (String) -> Unit) {
        val p = pairing.value ?: return
        scope.launch {
            val target = NSTemporaryDirectory().trimEnd('/') + "/" + SyncCodec.fileName(LocalDate.now())
            val ok = runCatching { writeFile(data, p, target) }.isSuccess
            if (ok) onShareFile(target) else note.value = SyncNote.SendFailed
        }
    }

    /** Schreibt die verschlüsselte Abgleich-Datei für [p] nach [target] */
    suspend fun writeFile(data: AppData, p: IosPairing, target: String) = SyncLock.mutex.withLock {
        val c = crypto ?: throw IllegalStateException("not started")
        val zip = NSTemporaryDirectory().trimEnd('/') + "/sync-out-" + nowMillis() + ".zip"
        try {
            data.exportSync(zip, p.me)
            withContext(Dispatchers.IO) {
                FileSource(zip).use { source ->
                    FileSystem.SYSTEM.write(target.toPath()) { c.encrypt(source, p.key) { write(it) } }
                }
            }
        } finally {
            runCatching { FileSystem.SYSTEM.delete(zip.toPath(), mustExist = false) }
        }
    }

    /** true, wenn die Datei unter [path] zur Kopplung [p] gehört */
    fun belongsTo(path: String, p: IosPairing): Boolean {
        val c = crypto ?: return false
        return runCatching { FileSource(path).use { c.belongsTo(it, p.key) } }.getOrDefault(false)
    }

    /**
     * Entschlüsselt die Abgleich-Datei unter [path] und führt sie mit den eigenen Daten zusammen.
     * Wirft eine Exception, wenn sie nicht passt oder beschädigt ist; dann bleibt alles, wie es war.
     */
    suspend fun merge(data: AppData, path: String, p: IosPairing): MergeResult = SyncLock.mutex.withLock {
        val c = crypto ?: throw IllegalStateException("not started")
        val zip = NSTemporaryDirectory().trimEnd('/') + "/sync-in-" + nowMillis() + ".zip"
        try {
            withContext(Dispatchers.IO) {
                FileSource(path).use { source ->
                    FileSystem.SYSTEM.write(zip.toPath()) { c.decrypt(source, p.key) { write(it) } }
                }
            }
            val result = FileSource(zip).use { data.mergeSync(ZipReader(it)) }
            pairing.value?.let { save(IosPairing(it.key, it.me, it.since, nowMillis())) }
            result
        } finally {
            // Auch nach einem Fehler nichts Entschlüsseltes liegen lassen
            runCatching { FileSystem.SYSTEM.delete(zip.toPath(), mustExist = false) }
        }
    }

    /** true, wenn die Datei unter [path] eine Abgleich-Datei ist (egal von welcher Kopplung) */
    fun isSyncFile(path: String): Boolean {
        val c = crypto ?: return false
        return runCatching { FileSource(path).use { c.isSyncFile(it) } }.getOrDefault(false)
    }

    /** Abgleich-Datei unter [path] entschlüsseln und mit den eigenen Daten zusammenführen */
    suspend fun import(data: AppData, path: String) {
        val p = pairing.value
        if (p == null || crypto == null) {
            note.value = SyncNote.NotPaired
            return
        }
        val merged = runCatching { merge(data, path, p) }.getOrNull()
        note.value = if (merged == null) SyncNote.Failed else SyncNote.Done(merged.added, merged.changed, merged.removed)
    }

    /** Hex-Prüfsumme der Daten, die in die Abgleich-Datei kämen (für den Ordner-Abgleich) */
    suspend fun fingerprint(data: AppData, p: IosPairing): String? {
        val prim = primitives ?: return null
        return prim.sha256(data.syncJson(p.me).encodeToByteArray()).joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
    }
}

/** Seite „Abgleich“ in den Einstellungen, aufgebaut wie auf Android */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SyncPage(
    settings: LoveSettings,
    onSend: () -> Unit,
    onOpen: () -> Unit,
    onChooseFolder: () -> Unit,
    onSyncNow: () -> Unit,
) {
    val pairing = IosSync.pairing.value
    var me by remember(pairing) { mutableStateOf(pairing?.me) }
    var showQr by remember { mutableStateOf(false) }
    var confirmUnpair by remember { mutableStateOf(false) }
    var pasting by remember { mutableStateOf(false) }

    Text(
        stringResource(if (pairing == null) Res.string.sync_intro else Res.string.sync_intro_paired),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )

    SyncCard {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(Res.string.sync_who), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                settings.people.forEach { p ->
                    FilterChip(
                        selected = me == p.id,
                        onClick = {
                            me = p.id
                            if (pairing != null) IosSync.setMe(p.id)
                        },
                        label = { Text(p.name) },
                    )
                }
            }
        }
    }

    if (pairing == null) {
        SyncCard {
            SyncRow(Icons.Rounded.QrCode2, stringResource(Res.string.sync_show_qr), stringResource(Res.string.sync_show_qr_summary)) {
                IosSync.create(me)
                showQr = true
            }
            if (IosSync.canScan.value) {
                val prompt = stringResource(Res.string.sync_scan_prompt)
                Line()
                SyncRow(Icons.Rounded.QrCodeScanner, stringResource(Res.string.sync_scan), stringResource(Res.string.sync_scan_summary)) {
                    IosSync.scan(me, prompt)
                }
            }
            Line()
            SyncRow(Icons.Rounded.ContentPaste, stringResource(Res.string.sync_paste_code), stringResource(Res.string.sync_paste_code_summary)) {
                pasting = true
            }
        }
    } else {
        SyncCard {
            SyncRow(
                Icons.Rounded.Sync,
                stringResource(Res.string.sync_paired),
                if (pairing.lastSync > 0) {
                    stringResource(Res.string.sync_last, mediumDate(dateOfMillis(pairing.lastSync)))
                } else {
                    stringResource(Res.string.sync_paired_since, mediumDate(dateOfMillis(pairing.since)))
                },
                onClick = null,
            )
            Line()
            SyncRow(Icons.Rounded.Send, stringResource(Res.string.sync_send), stringResource(Res.string.sync_send_summary), onClick = onSend)
            Line()
            SyncRow(Icons.Rounded.FileOpen, stringResource(Res.string.sync_open), stringResource(Res.string.sync_open_summary), onClick = onOpen)
        }
        val folder = IosFolderSync.state.value
        SyncCard {
            if (folder == null) {
                SyncRow(Icons.Rounded.FolderOpen, stringResource(Res.string.sync_folder), stringResource(Res.string.sync_folder_summary), onClick = onChooseFolder)
            } else {
                SyncRow(
                    Icons.Rounded.FolderOpen,
                    stringResource(Res.string.sync_folder_on, folder.name.ifBlank { "?" }),
                    when {
                        folder.failed -> stringResource(Res.string.sync_folder_error)
                        folder.last > 0 -> stringResource(
                            Res.string.sync_folder_last,
                            mediumDate(dateOfMillis(folder.last)),
                            shortTime(folder.last),
                        )
                        else -> stringResource(Res.string.sync_folder_never)
                    },
                    onClick = onChooseFolder,
                )
                Line()
                SyncRow(Icons.Rounded.Sync, stringResource(Res.string.sync_folder_now), stringResource(Res.string.sync_folder_now_summary), onClick = onSyncNow)
                Line()
                SyncRow(Icons.Rounded.FolderOff, stringResource(Res.string.sync_folder_off), stringResource(Res.string.sync_folder_off_summary)) {
                    IosFolderSync.disable()
                }
            }
        }
        Text(
            stringResource(Res.string.sync_folder_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        SyncCard {
            SyncRow(Icons.Rounded.QrCode2, stringResource(Res.string.sync_show_qr_again), stringResource(Res.string.sync_show_qr_again_summary)) {
                showQr = true
            }
            Line()
            ListItem(
                headlineContent = { Text(stringResource(Res.string.sync_unpair), color = MaterialTheme.colorScheme.error) },
                leadingContent = { Icon(Icons.Rounded.LinkOff, null, tint = MaterialTheme.colorScheme.error) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable(role = Role.Button) { confirmUnpair = true },
            )
        }
    }

    val code = IosSync.code()
    if (showQr && code != null) {
        val message = stringResource(Res.string.sync_code_message, code)
        AlertDialog(
            onDismissRequest = { showQr = false },
            title = { Text(stringResource(Res.string.sync_show_qr)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(Res.string.sync_qr_text))
                    QrCode(code)
                    Text(
                        stringResource(Res.string.sync_share_code_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showQr = false }) { Text(stringResource(Res.string.done)) } },
            dismissButton = {
                TextButton(onClick = { IosSync.shareCode(message) }) {
                    Icon(Icons.Rounded.Share, null, Modifier.padding(end = 8.dp))
                    Text(stringResource(Res.string.sync_share_code))
                }
            },
        )
    }
    if (pasting) {
        var text by remember { mutableStateOf("") }
        var wrong by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { pasting = false },
            icon = { Icon(Icons.Rounded.ContentPaste, null) },
            title = { Text(stringResource(Res.string.sync_paste_code)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(Res.string.sync_paste_code_text))
                    OutlinedTextField(
                        value = text,
                        onValueChange = {
                            text = it
                            wrong = false
                        },
                        label = { Text(stringResource(Res.string.sync_paste_code_field)) },
                        isError = wrong,
                        supportingText = if (wrong) {
                            { Text(stringResource(Res.string.sync_bad_qr)) }
                        } else {
                            null
                        },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = text.isNotBlank(),
                    onClick = { if (IosSync.paste(text, me)) pasting = false else wrong = true },
                ) { Text(stringResource(Res.string.sync_pair)) }
            },
            dismissButton = { TextButton(onClick = { pasting = false }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
    if (confirmUnpair) {
        AlertDialog(
            onDismissRequest = { confirmUnpair = false },
            icon = { Icon(Icons.Rounded.LinkOff, null) },
            title = { Text(stringResource(Res.string.sync_unpair_question)) },
            text = { Text(stringResource(Res.string.sync_unpair_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmUnpair = false
                        IosSync.unpair()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(Res.string.sync_unpair)) }
            },
            dismissButton = { TextButton(onClick = { confirmUnpair = false }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}

/** Hinweis oben in der App, verschwindet nach ein paar Sekunden oder beim Antippen */
@Composable
internal fun BoxScope.SyncNoteLayer(colors: String, font: String) {
    val note = IosSync.note.value ?: return
    LaunchedEffect(note) {
        delay(5_000)
        if (IosSync.note.value == note) IosSync.note.value = null
    }
    val text = when (note) {
        is SyncNote.Done -> stringResource(Res.string.sync_done, note.added, note.changed, note.removed)
        SyncNote.PairedNow -> stringResource(Res.string.sync_paired_now)
        SyncNote.NotPaired -> stringResource(Res.string.sync_not_paired)
        SyncNote.Failed -> stringResource(Res.string.sync_failed)
        SyncNote.BadCode -> stringResource(Res.string.sync_bad_qr)
        SyncNote.SendFailed -> stringResource(Res.string.sync_send_failed)
        SyncNote.FolderNothingNew -> stringResource(Res.string.sync_folder_nothing_new)
        is SyncNote.FolderDone -> stringResource(Res.string.sync_folder_done, note.changes)
        SyncNote.FolderFailed -> stringResource(Res.string.sync_folder_failed)
        SyncNote.WidgetHint -> stringResource(Res.string.widget_manual_hint)
    }
    SinceUsTheme(colors, font) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .clickable { IosSync.note.value = null },
        ) {
            Text(text, Modifier.padding(12.dp), textAlign = TextAlign.Center)
        }
    }
}

/** QR-Code von Core Image, scharf vergrößert, schwarz auf Weiß */
@Composable
private fun QrCode(text: String) {
    val bitmap = remember(text) {
        IosSync.qrPng(text)?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() }
    } ?: return
    Image(
        bitmap,
        contentDescription = null,
        filterQuality = FilterQuality.None,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(12.dp),
    )
}

@Composable
private fun SyncCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) { Column { content() } }
}

@Composable
private fun Line() = HorizontalDivider(
    Modifier.padding(horizontal = 16.dp),
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
)

@Composable
private fun SyncRow(icon: ImageVector, title: String, summary: String, onClick: (() -> Unit)?) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(summary) },
        leadingContent = { Icon(icon, null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier,
    )
}

/** Uhrzeit wie in den Einstellungen des iPhones (12 oder 24 Stunden) */
private fun shortTime(millis: Long): String = NSDateFormatter().apply {
    dateStyle = NSDateFormatterNoStyle
    timeStyle = NSDateFormatterShortStyle
}.stringFromDate(NSDate.dateWithTimeIntervalSince1970(millis / 1000.0))
