package app.sinceus.data.sync

import app.sinceus.data.BackupReader
import app.sinceus.data.ByteSource
import app.sinceus.data.MAX_PEOPLE
import app.sinceus.data.MAX_RELATIONSHIPS
import app.sinceus.data.Moment
import app.sinceus.data.MomentCodec
import app.sinceus.data.PeopleCodec
import app.sinceus.data.Person
import app.sinceus.data.Relationship
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/*
 * Abgleich zwischen zwei Handys für alle Plattformen: Kopplungscode, verschlüsselte Abgleich-Datei
 * und Zusammenführen. Gleiches Format wie Sync.kt in der Android-App, sodass iPhone und Android
 * Dateien austauschen können. Die Android-App nutzt vorerst noch ihre eigene Fassung; nach dem
 * Start im Play Store zieht sie hierher um.
 *
 * Verschlüsselung, SHA-256 und Zufall kommen von der Plattform ([SyncPrimitives]): auf dem iPhone
 * aus CryptoKit und Security, in Tests aus Java.
 */

/** Was die Plattform für den Abgleich mitbringen muss */
interface SyncPrimitives {
    /** AES-256-GCM, 12 Bytes Nonce, Ergebnis = verschlüsselter Inhalt plus 16 Bytes Prüfsiegel */
    fun seal(key: ByteArray, nonce: ByteArray, aad: ByteArray, plain: ByteArray): ByteArray

    /** Gegenstück zu [seal]; null, wenn Schlüssel oder Inhalt nicht passen */
    fun open(key: ByteArray, nonce: ByteArray, aad: ByteArray, sealed: ByteArray): ByteArray?

    fun sha256(data: ByteArray): ByteArray

    /** Kryptografisch sichere Zufallsbytes */
    fun random(size: Int): ByteArray
}

/** Kopplungscode zweier Handys, wie im QR-Code */
@OptIn(ExperimentalEncodingApi::class)
object PairingCode {
    private const val PREFIX = "sinceus:pair:1:"
    private val CODE = Regex(Regex.escape(PREFIX) + "([A-Za-z0-9_-]+)")
    private val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

    /** Inhalt des QR-Codes für [key] */
    fun text(key: ByteArray): String = PREFIX + base64.encode(key).trimEnd('=')

    /**
     * Schlüssel aus einem gescannten QR-Code oder einem eingefügten Text, null = kein Kopplungscode
     * von Since Us. Der Code darf mitten im Text stehen, zum Beispiel in einer weitergeleiteten Nachricht.
     */
    fun key(text: String?): ByteArray? {
        val code = text?.let { CODE.find(it) }?.groupValues?.get(1) ?: return null
        return runCatching { base64.decode(code) }.getOrNull()?.takeIf { it.size == 32 }
    }
}

/**
 * Verschlüsselte Abgleich-Datei: MAGIC, 8 Bytes Fingerabdruck des Schlüssels, 8 Bytes zufälliger
 * Nonce-Anfang, dann Blöcke aus Länge (4 Bytes) und verschlüsseltem Inhalt (höchstens 64 KiB).
 * Die Nonce jedes Blocks ist Nonce-Anfang plus Blocknummer, als geprüfte Zusatzdaten fließt
 * „letzter Block ja (1) oder nein (0)“ ein.
 */
class SyncCrypto(private val p: SyncPrimitives) {
    fun fingerprint(key: ByteArray): ByteArray = p.sha256("sinceus-pair".encodeToByteArray() + key).copyOf(8)

    /** true, wenn [source] eine Abgleich-Datei ist (egal mit welchem Schlüssel) */
    fun isSyncFile(source: ByteSource): Boolean =
        source.size >= MAGIC.size && source.read(0, MAGIC.size).contentEquals(MAGIC)

    /** true, wenn [source] eine Abgleich-Datei für die Kopplung mit [key] ist */
    fun belongsTo(source: ByteSource, key: ByteArray): Boolean =
        source.size >= MAGIC.size + 8 &&
            source.read(0, MAGIC.size).contentEquals(MAGIC) &&
            source.read(MAGIC.size.toLong(), 8).contentEquals(fingerprint(key))

    /** Verschlüsselt den ganzen Inhalt von [input] und gibt die Datei Stück für Stück an [write] */
    fun encrypt(input: ByteSource, key: ByteArray, write: (ByteArray) -> Unit) {
        val prefix = p.random(8)
        write(MAGIC + fingerprint(key) + prefix)
        val blocks = maxOf(1L, (input.size + CHUNK - 1) / CHUNK)
        for (i in 0 until blocks) {
            val offset = i * CHUNK
            val length = minOf(CHUNK.toLong(), input.size - offset).toInt()
            val last = i == blocks - 1
            val sealed = p.seal(key, nonce(prefix, i.toInt()), aad(last), input.read(offset, length))
            write(int(sealed.size) + sealed)
        }
    }

    /** Entschlüsselt nach [write]; wirft [SyncException] bei falschem Schlüssel oder veränderter Datei */
    fun decrypt(source: ByteSource, key: ByteArray, write: (ByteArray) -> Unit) {
        if (!belongsTo(source, key)) throw SyncException("not paired with this key")
        val prefix = source.read(MAGIC.size + 8L, 8)
        var pos = MAGIC.size + 16L
        var counter = 0
        while (true) {
            if (pos + 4 > source.size) throw SyncException("file truncated")
            val length = source.read(pos, 4).fold(0) { acc, b -> (acc shl 8) or (b.toInt() and 0xFF) }
            pos += 4
            if (length !in 16..CHUNK + 16 || pos + length > source.size) throw SyncException("bad block")
            val block = source.read(pos, length)
            pos += length
            // Erst als „nicht letzter Block“ prüfen, sonst als letzter
            val plain = p.open(key, nonce(prefix, counter), aad(false), block)
            if (plain != null) {
                write(plain)
                counter++
                continue
            }
            val final = p.open(key, nonce(prefix, counter), aad(true), block) ?: throw SyncException("damaged block")
            if (pos != source.size) throw SyncException("data after last block")
            write(final)
            return
        }
    }

    private fun nonce(prefix: ByteArray, counter: Int) = prefix + int(counter)

    private fun aad(last: Boolean) = byteArrayOf(if (last) 1 else 0)

    private fun int(v: Int) = byteArrayOf((v ushr 24).toByte(), (v ushr 16).toByte(), (v ushr 8).toByte(), v.toByte())

    companion object {
        private val MAGIC = "SINCEUS-SYNC1".encodeToByteArray()
        private const val CHUNK = 64 * 1024
    }
}

class SyncException(message: String) : Exception(message)

/** Was ein Handy dem anderen schickt: Menschen, Beziehungen und Momente samt gelöschter Momente */
data class SyncData(
    val people: List<Person>,
    val relationships: List<Relationship>,
    val moments: List<Moment>,
    /** ID gelöschter Momente mit Zeitpunkt des Löschens */
    val deleted: Map<String, Long>,
    /** Wer die Datei geschickt hat (ID einer [Person]) */
    val from: String?,
)

/** Inhalt der Abgleich-Datei (sync.json im ZIP), gleiche Felder wie auf Android */
object SyncCodec {
    private const val APP = "app.sinceus"
    const val FORMAT = 1
    const val JSON = "sync.json"
    const val EXTENSION = "sinceus"

    fun fileName(today: kotlinx.datetime.LocalDate) = "since-us-$today.$EXTENSION"

    /** Fotos stehen nur mit Dateinamen drin, sie liegen im ZIP unter moments/ */
    fun encode(d: SyncData): String = buildJsonObject {
        put("app", APP)
        put("format", FORMAT)
        put("from", d.from)
        put("people", Json.parseToJsonElement(PeopleCodec.encodePeople(d.people)))
        put("relationships", Json.parseToJsonElement(PeopleCodec.encodeRelationships(d.relationships)))
        put("moments", Json.parseToJsonElement(MomentCodec.encode(d.moments.map { m -> m.mapPhotos { it.substringAfterLast('/') } })))
        put("deleted", JsonObject(d.deleted.mapValues { JsonPrimitive(it.value) }))
    }.toString()

    fun decode(json: String): SyncData {
        val o = Json.parseToJsonElement(json).jsonObject
        require(o["app"]?.jsonPrimitive?.contentOrNull == APP) { "not a Since Us sync file" }
        require((o["format"]?.jsonPrimitive?.longOrNull ?: 0L) in 1L..FORMAT.toLong()) { "unsupported sync format" }
        fun array(key: String) = (o[key] as? JsonArray)?.toString()
        val deleted = o["deleted"] as? JsonObject
        val from = o["from"].let { if (it == null || it is JsonNull) null else it.jsonPrimitive.contentOrNull?.ifBlank { null } }
        return SyncData(
            people = PeopleCodec.decodePeople(array("people")).orEmpty(),
            relationships = PeopleCodec.decodeRelationships(array("relationships")).orEmpty(),
            moments = MomentCodec.decode(array("moments")).map { m -> m.mapPhotos { it.takeIf(BackupReader::isSafeName) } },
            deleted = deleted?.mapNotNull { (id, v) -> (v as? JsonPrimitive)?.longOrNull?.let { id to it } }?.toMap().orEmpty(),
            from = from,
        )
    }
}

/** Ergebnis des Zusammenführens */
data class MergeResult(
    val people: List<Person>,
    val relationships: List<Relationship>,
    val moments: List<Moment>,
    val deleted: Map<String, Long>,
    /** Neue oder geänderte Momente aus der Datei (ihre Fotos müssen übernommen werden) */
    val taken: List<Moment>,
    val added: Int,
    val changed: Int,
    val removed: Int,
)

/** Zusammenführen wie SyncMerge in der Android-App */
object SyncMerge {
    private const val YEAR_MS = 365L * 24 * 3600 * 1000

    /**
     * Führt die eigenen Daten mit denen des anderen Handys zusammen. Bei Momenten gewinnt die
     * jüngere Änderung, gelöschte Momente bleiben gelöscht. Menschen und Beziehungen, die hier
     * noch fehlen, kommen dazu; bestehende bleiben, wie sie hier eingestellt sind.
     */
    fun merge(
        people: List<Person>,
        relationships: List<Relationship>,
        moments: List<Moment>,
        deleted: Map<String, Long>,
        remote: SyncData,
        now: Long,
    ): MergeResult {
        val allDeleted = (deleted.keys + remote.deleted.keys).associateWith { maxOf(deleted[it] ?: 0, remote.deleted[it] ?: 0) }
        val byId = moments.associateBy { it.id }.toMutableMap()
        val taken = mutableListOf<Moment>()
        var added = 0
        var changed = 0
        remote.moments.forEach { m ->
            val gone = allDeleted[m.id]
            if (gone != null && gone >= m.updatedAt) return@forEach
            val local = byId[m.id]
            if (local == null) {
                added++
            } else if (local.updatedAt >= m.updatedAt) {
                return@forEach
            } else {
                changed++
            }
            byId[m.id] = m
            taken += m
        }
        var removed = 0
        allDeleted.forEach { (id, time) ->
            val local = byId[id]
            if (local != null && local.updatedAt <= time) {
                byId.remove(id)
                removed++
            }
        }
        // Gemeinsame Angaben: die neuere Änderung gewinnt; eigene Einstellungen dieses Geräts bleiben
        val mergedPeople = (
            people.map { p -> mergePerson(p, remote.people.firstOrNull { it.id == p.id }) } +
                // Ob jemand im Poly-Bild steht, entscheidet jedes Gerät selbst
                remote.people.filter { r -> people.none { it.id == r.id } }.map { it.copy(inPicture = true) }
            ).take(MAX_PEOPLE)
        val mergedRelationships = (
            relationships.map { r -> mergeRelationship(r, remote.relationships.firstOrNull { it.id == r.id }) } +
                remote.relationships.filter { r -> relationships.none { it.id == r.id } }
            ).take(MAX_RELATIONSHIPS)
        return MergeResult(
            people = mergedPeople,
            relationships = mergedRelationships,
            moments = byId.values.sortedBy { it.date },
            // Alte Löschmerker nach einem Jahr vergessen, damit die Liste nicht endlos wächst
            deleted = allDeleted.filterValues { it > now - YEAR_MS },
            taken = taken,
            added = added,
            changed = changed,
            removed = removed,
        )
    }

    internal fun mergePerson(local: Person, remote: Person?): Person = when {
        remote == null -> local
        remote.updatedAt > local.updatedAt ->
            local.copy(pronouns = remote.pronouns, birthday = remote.birthday, updatedAt = remote.updatedAt)
        // Ältere Abgleich-Dateien ohne Zeitstempel: nur ein fehlender Geburtstag kommt dazu
        remote.updatedAt == 0L && local.updatedAt == 0L && local.birthday == null -> local.copy(birthday = remote.birthday)
        else -> local
    }

    internal fun mergeRelationship(local: Relationship, remote: Relationship?): Relationship =
        if (remote != null && remote.updatedAt > local.updatedAt) local.withSharedFrom(remote) else local
}
