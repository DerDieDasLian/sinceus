package app.sinceus.data

/** Ist [remote] eine neuere Version als [current]? Vergleicht Zahl für Zahl, z. B. 3.10.0 > 3.9.1 */
fun isNewerVersion(remote: String, current: String): Boolean {
    val a = remote.split('.', '-').map { it.toIntOrNull() ?: 0 }
    val b = current.split('.', '-').map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}
