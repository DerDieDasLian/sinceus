plugins {
    id("com.android.application") version "8.13.2" apply false
    id("com.android.kotlin.multiplatform.library") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    id("org.jetbrains.compose") version "1.11.1" apply false
}

// Sprachen, die in die App kommen (Android und iPhone). Übersetzungen aus Weblate liegen schon
// vorher im Repo, eine neue Sprache wird hier erst eingetragen, wenn sie fast vollständig ist.
// Die Sprachauswahl in der App und in den Android-Einstellungen richtet sich nach dieser Liste,
// und nur diese Sprachen kommen in die gemeinsamen Texte (ui), sonst mischen sich Sprachen.
// Neue Sprache auch in iosApp/project.yml (CFBundleLocalizations) eintragen, sonst fehlt sie beim iPhone.
extra["appLanguages"] = listOf("be", "de", "en", "es", "it", "ja", "nl", "ru", "zh-CN")
