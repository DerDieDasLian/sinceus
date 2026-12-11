package app.sinceus.data

import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle

actual fun formatNumber(n: Long): String {
    val f = NSNumberFormatter()
    f.numberStyle = NSNumberFormatterDecimalStyle
    return f.stringFromNumber(NSNumber(longLong = n)) ?: n.toString()
}
