package app.sinceus.screens

import app.sinceus.data.sync.SyncPrimitives
import app.sinceus.data.toByteArray
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault

/**
 * Was die Swift-App in iosApp für Kotlin erledigt, weil Apple es dort einfacher oder sicherer
 * anbietet: Verschlüsselung (CryptoKit), QR-Codes (Core Image, VisionKit), Schlüsselbund und Teilen.
 */
interface IosServices {
    /** AES-256-GCM aus CryptoKit; Ergebnis = verschlüsselter Inhalt plus 16 Bytes Prüfsiegel */
    fun aesGcmSeal(key: NSData, nonce: NSData, aad: NSData, plain: NSData): NSData?

    /** Gegenstück zu [aesGcmSeal]; null, wenn Schlüssel oder Inhalt nicht passen */
    fun aesGcmOpen(key: NSData, nonce: NSData, aad: NSData, sealed: NSData): NSData?

    /** QR-Code für [text] als PNG, ein Bildpunkt pro Feld */
    fun qrCode(text: String): NSData?

    /** Ob dieses Gerät QR-Codes mit der Kamera lesen kann */
    fun canScanQr(): Boolean

    /** Öffnet die Kamera mit [prompt] als Titel; [onResult] bekommt den Inhalt des QR-Codes oder null (abgebrochen) */
    fun scanQr(prompt: String, onResult: (String?) -> Unit)

    /** Bietet [text] zum Teilen an, zum Beispiel per Messenger */
    fun shareText(text: String)

    /** Geheimnis aus dem Schlüsselbund, null = nicht vorhanden */
    fun loadSecret(name: String): NSData?

    /** Legt ein Geheimnis im Schlüsselbund ab, null löscht es */
    fun saveSecret(name: String, value: NSData?)

    /** Ordner für den Abgleich wählen; danach meldet Swift syncFolderChosen() */
    fun chooseSyncFolder()

    /** Name des gewählten Abgleich-Ordners, null = keiner gewählt */
    fun syncFolderName(): String?

    /** Abgleich-Ordner vergessen; die Dateien darin bleiben */
    fun forgetSyncFolder()

    /**
     * Dateien im Abgleich-Ordner als "Name<Tab>Stand" (Änderungszeit und Größe), null = Ordner
     * nicht erreichbar. Läuft nicht auf dem Hauptthread.
     */
    fun syncFolderList(): List<String>?

    /** Kopiert die Datei [name] aus dem Ordner nach [target]; nicht auf dem Hauptthread */
    fun syncFolderRead(name: String, target: String): Boolean

    /** Legt [source] unter [name] im Ordner ab (ersetzt die alte Datei); nicht auf dem Hauptthread */
    fun syncFolderWrite(source: String, name: String): Boolean

    /**
     * Neue Daten für die Widgets: [json] kommt in den Ordner der App-Gruppe, [photos] sind
     * "Pfad<Tab>Name" der Fotos, die verkleinert dazukommen. Danach zeichnet iOS die Widgets neu.
     */
    fun updateWidgets(json: String, photos: List<String>)

    /**
     * Zeichnet ein Bild zum Teilen (1080 x 1350, wie auf Android) und öffnet das Teilen-Menü.
     * [photos] = Hintergrund (keins: Weinrot, mehrere: Raster), [lines] von unten nach oben als
     * "Art<Tab>Abstand<Tab>Text", [names] für die Namenszeile mit [symbol] dazwischen, [text] als Begleittext.
     */
    fun shareCard(photos: List<String>, lines: List<String>, names: List<String>, symbol: String, text: String)

    /** Zeichnet das Fotobuch aus [json] (Share.ios.kt) als PDF namens [fileName] in den Zwischenspeicher; null = fehlgeschlagen */
    fun writePhotobook(json: String, fileName: String): String?
}

@OptIn(ExperimentalForeignApi::class)
internal fun ByteArray.toNSData(): NSData =
    if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.convert()) }

/** Verschlüsselung über CryptoKit (Swift), SHA-256 und Zufall direkt vom System */
@OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)
internal class IosSyncPrimitives(private val services: IosServices) : SyncPrimitives {
    override fun seal(key: ByteArray, nonce: ByteArray, aad: ByteArray, plain: ByteArray): ByteArray =
        services.aesGcmSeal(key.toNSData(), nonce.toNSData(), aad.toNSData(), plain.toNSData())?.toByteArray()
            ?: throw IllegalStateException("encryption failed")

    override fun open(key: ByteArray, nonce: ByteArray, aad: ByteArray, sealed: ByteArray): ByteArray? =
        services.aesGcmOpen(key.toNSData(), nonce.toNSData(), aad.toNSData(), sealed.toNSData())?.toByteArray()

    override fun sha256(data: ByteArray): ByteArray {
        val out = UByteArray(CC_SHA256_DIGEST_LENGTH)
        out.usePinned { o ->
            if (data.isEmpty()) {
                CC_SHA256(null, 0u, o.addressOf(0))
            } else {
                data.usePinned { d -> CC_SHA256(d.addressOf(0), data.size.convert(), o.addressOf(0)) }
            }
        }
        return out.asByteArray()
    }

    override fun random(size: Int): ByteArray {
        val out = ByteArray(size)
        if (size == 0) return out
        val status = out.usePinned { SecRandomCopyBytes(kSecRandomDefault, size.convert(), it.addressOf(0)) }
        check(status == errSecSuccess) { "no random bytes" }
        return out
    }
}
