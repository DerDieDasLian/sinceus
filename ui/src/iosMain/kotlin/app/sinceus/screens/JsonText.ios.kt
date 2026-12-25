package app.sinceus.screens

/** JSON-Text mit Anführungszeichen, Sonderzeichen maskiert */
internal fun jsonText(v: String): String = buildString {
    append('"')
    for (c in v) {
        when {
            c == '"' -> append("\\\"")
            c == '\\' -> append("\\\\")
            c == '\n' -> append("\\n")
            c == '\r' -> append("\\r")
            c == '\t' -> append("\\t")
            c < ' ' -> append("\\u").append(c.code.toString(16).padStart(4, '0'))
            else -> append(c)
        }
    }
    append('"')
}
