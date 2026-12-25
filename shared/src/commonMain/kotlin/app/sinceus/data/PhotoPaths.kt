package app.sinceus.data

/**
 * Fotos liegen im App-Ordner unter photos/, slides/ und moments/, gespeichert wird der volle Pfad.
 * Auf dem iPhone kann sich dieser App-Ordner ändern (nach Updates oder beim Umzug auf ein neues
 * iPhone). Die Dateien ziehen mit um, die gespeicherten Pfade zeigen dann aber noch auf den alten
 * Ordner. Hier werden solche Pfade auf den neuen Ordner umgestellt.
 *
 * Umgestellt wird nur, wenn die Datei am alten Ort fehlt und am neuen Ort da ist. Alles andere
 * bleibt genau so, wie es war, damit nie ein Eintrag verloren geht.
 */
object PhotoPaths {
    private val FOLDERS = setOf(BackupReader.PHOTOS, BackupReader.SLIDES, BackupReader.MOMENTS)

    /** Gespeicherte Werte mit Fotopfaden, so wie sie im Speicher stehen (JSON bzw. Pfad) */
    data class Stored(
        val photo: String? = null,
        val slides: String? = null,
        val relationPhotos: String? = null,
        val moments: String? = null,
    )

    /** [path] unterhalb von [root], wenn das Foto dorthin umgezogen ist; sonst [path] unverändert */
    fun rebase(path: String, root: String, exists: (String) -> Boolean): String {
        val base = root.trimEnd('/')
        if (path.startsWith("$base/")) return path
        val parts = path.split('/')
        if (parts.size < 2) return path
        val folder = parts[parts.size - 2]
        val name = parts.last()
        if (folder !in FOLDERS || !BackupReader.isSafeName(name)) return path
        val moved = "$base/$folder/$name"
        return if (!exists(path) && exists(moved)) moved else path
    }

    /**
     * Stellt alle Fotopfade in [stored] auf [root] um. null = nichts zu tun. Sonst kommen alle
     * Werte zurück; unveränderte genau wie vorher, damit nur wirklich Geändertes neu geschrieben wird.
     */
    fun rebaseAll(stored: Stored, root: String, exists: (String) -> Boolean): Stored? {
        val move = { p: String -> rebase(p, root, exists) }
        val photo = stored.photo?.let(move)
        val slides = stored.slides?.let { json ->
            val old = PathListCodec.decode(json)
            val new = old.map(move)
            if (new == old) json else PathListCodec.encode(new)
        }
        val relationPhotos = stored.relationPhotos?.let { json ->
            val old = RelationPhotoCodec.decode(json) { it }
            val new = old.mapValues { (_, r) -> r.copy(path = move(r.path), slides = r.slides.map(move)) }
            if (new == old) json else RelationPhotoCodec.encode(new)
        }
        val moments = stored.moments?.let { json ->
            val old = MomentCodec.decode(json)
            val new = old.map { m -> m.mapPhotos(move) }
            if (new == old) json else MomentCodec.encode(new)
        }
        val result = Stored(photo, slides, relationPhotos, moments)
        return result.takeIf { it != stored }
    }
}
