package app.sinceus.data

import java.util.Locale

actual fun formatNumber(n: Long): String = "%,d".format(Locale.getDefault(), n)
