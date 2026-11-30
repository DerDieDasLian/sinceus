package app.sinceus.data

import java.util.Locale

/** Zahl mit Tausenderpunkten in der Sprache des Geräts, z. B. „1.000“ */
fun formatNumber(n: Long): String = "%,d".format(Locale.getDefault(), n)
