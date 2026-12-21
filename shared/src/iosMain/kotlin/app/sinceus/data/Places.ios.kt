package app.sinceus.data

import platform.Foundation.NSDiacriticInsensitiveSearch
import platform.Foundation.NSLocale
import platform.Foundation.NSString
import platform.Foundation.localizedStringForCountryCode
import platform.Foundation.stringByFoldingWithOptions

@Suppress("CAST_NEVER_SUCCEEDS")
actual fun withoutAccents(text: String): String =
    (text as NSString).stringByFoldingWithOptions(NSDiacriticInsensitiveSearch, locale = null)

actual fun displayCountry(code: String, language: String): String =
    NSLocale(localeIdentifier = language).localizedStringForCountryCode(code) ?: code
