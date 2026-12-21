package app.sinceus.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.Volatile

/**
 * Eingebaute Städteliste für die Fernbeziehung: alle Orte ab 15.000 Einwohnern aus GeoNames
 * (geonames.org, CC BY 4.0) mit Land und Zeitzone. Die Liste steckt in der App
 * (app/src/main/assets/cities.txt, gebaut von .github/scripts/cities.py), es wird nichts geladen.
 * Jede Plattform liest die Datei selbst und reicht ihren Text an [load].
 */
object Places {
    /** Ein Ort: Name, Land (ISO-Code wie „RU“), Zeitzone und andere Namen, z. B. „München“ zu „Munich“ */
    class Place(val name: String, val country: String, val zone: String, val alternates: List<String>) {
        /** Alle Namen klein und ohne Akzente, für die Suche; der erste ist [name] */
        internal val keys: List<String> = (listOf(name) + alternates).map(::fold)
    }

    /** Ein Treffer der Suche: der Ort und der Name, unter dem er gefunden wurde */
    data class Hit(val place: Place, val shown: String)

    /** Eine Zeitzone eines Landes mit der größten Stadt darin, z. B. „Asia/Yekaterinburg“ mit „Yekaterinburg“ */
    data class Zone(val zone: String, val city: String)

    @Volatile
    private var cache: List<Place>? = null
    private val lock = Mutex()

    /** Lädt die Liste beim ersten Aufruf über [read] (Inhalt von cities.txt), danach aus dem Speicher */
    suspend fun load(read: suspend () -> String): List<Place> = cache ?: lock.withLock {
        cache ?: parse(read().lineSequence()).also { cache = it }
    }

    /** Liest das Format von cities.py: Kommentar, Zeile „Z“ mit allen Zeitzonen, dann ein Ort pro Zeile */
    fun parse(lines: Sequence<String>): List<Place> {
        var zones = emptyList<String>()
        val out = ArrayList<Place>(40_000)
        for (line in lines) {
            if (line.isEmpty() || line.startsWith("#")) continue
            val cols = line.split('\t')
            if (cols[0] == "Z") {
                zones = cols.drop(1)
                continue
            }
            if (cols.size < 3) continue
            val zone = cols[2].toIntOrNull()?.let(zones::getOrNull) ?: continue
            val alts = cols.getOrNull(3)?.takeIf { it.isNotEmpty() }?.split('|') ?: emptyList()
            out += Place(cols[0], cols[1], zone, alts)
        }
        return out
    }

    /** Klein und ohne Akzente: „München“ wird „munchen“ */
    fun fold(text: String): String = withoutAccents(text.trim().lowercase())

    /**
     * Sucht Orte nach Namen. Orte, deren Name mit der Suche beginnt, kommen zuerst, sonst die größten.
     * Gefunden über einen anderen Namen, zeigt der Treffer diesen Namen („München“ statt „Munich“).
     */
    fun search(places: List<Place>, query: String, limit: Int = 60): List<Hit> {
        val q = fold(query)
        if (q.isEmpty()) return emptyList()
        val starts = ArrayList<Hit>()
        val contains = ArrayList<Hit>()
        for (place in places) {
            val i = place.keys.indexOfFirst { it.startsWith(q) }
            if (i >= 0) {
                starts += Hit(place, if (i == 0) place.name else place.alternates[i - 1])
                if (starts.size >= limit) break
                continue
            }
            if (contains.size < limit) {
                val j = place.keys.indexOfFirst { it.contains(q) }
                if (j >= 0) contains += Hit(place, if (j == 0) place.name else place.alternates[j - 1])
            }
        }
        return (starts + contains).take(limit)
    }

    /** Alle Länder der Liste als ISO-Codes, nach dem Namen in der Sprache [language] sortiert */
    fun countries(places: List<Place>, language: String): List<String> =
        places.mapTo(HashSet()) { it.country }.sortedBy { countryName(it, language).lowercase() }

    /** Name eines Landes in der Sprache [language] (z. B. „de“), „RU“ wird „Russland“ */
    fun countryName(code: String, language: String): String =
        runCatching { displayCountry(code, language) }.getOrNull()?.takeIf { it.isNotBlank() } ?: code

    /** Die Zeitzonen eines Landes, die mit der größten Stadt zuerst */
    fun zonesOf(places: List<Place>, country: String): List<Zone> =
        places.asSequence()
            .filter { it.country == country && Distance.isZone(it.zone) }
            .distinctBy { it.zone }
            .map { Zone(it.zone, it.name) }
            .toList()
}

/** Text ohne Akzente und andere Zeichen darüber: „München“ wird „Munchen“ */
expect fun withoutAccents(text: String): String

/** Name des Landes [code] (ISO, z. B. „RU“) in der Sprache [language] (z. B. „de“) */
expect fun displayCountry(code: String, language: String): String
