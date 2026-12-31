// Bildschirme mit Compose Multiplatform für Android, iPhone und später Mac und Linux.
// Die Texte bleiben in app/src/main/res (dort pflegt sie Weblate) und werden beim Bauen
// hierher kopiert. So gibt es jeden Text nur an einer Stelle.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    androidLibrary {
        namespace = "app.sinceus.screens"
        compileSdk = 36
        minSdk = 26
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        // Texte und Schriften als Android-Ressourcen mitliefern
        androidResources { enable = true }
    }

    // Für Mac und Linux; auf GitHub prüft das, dass die Bildschirme ohne Mac übersetzen
    jvm {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    // iPhone nur beim Bauen auf einem Mac, wie im Modul shared
    if (System.getProperty("os.name").startsWith("Mac")) {
        listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
            target.binaries.framework {
                // So heißt der Teil, den die Swift-App in iosApp einbindet
                baseName = "SinceUsKit"
                isStatic = true
            }
        }
    }

    sourceSets {
        androidMain.dependencies {
            // Zurück-Geste und Lebenszyklus, gleiche Versionen wie die App (Apache 2.0)
            implementation("androidx.activity:activity-compose:1.13.0")
            implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
        }
        commonMain.dependencies {
            implementation(project(":shared"))
            // Compose Multiplatform (Apache 2.0)
            // Gleiche Compose-Version wie die Android-App (compose-bom), sonst braucht
            // Android ein neueres compileSdk, als das Android-Gradle-Plugin kann.
            implementation("org.jetbrains.compose.runtime:runtime:1.11.1")
            implementation("org.jetbrains.compose.foundation:foundation:1.11.1")
            implementation("org.jetbrains.compose.ui:ui:1.11.1")
            implementation("org.jetbrains.compose.material3:material3:1.9.0")
            // Symbole wie in der Android-App (Apache 2.0)
            implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
            // Fotos laden, gleiche Version wie in der Android-App (Apache 2.0)
            implementation("io.coil-kt.coil3:coil-compose:3.4.0")
            // Texte, Schriften und das Umwandeln von Fotos in Bilder (Apache 2.0)
            api("org.jetbrains.compose.components:components-resources:1.11.1")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            // Dateien auf allen Plattformen, wie im Speicher von DataStore (Apache 2.0)
            implementation("com.squareup.okio:okio:3.10.2")
        }
    }
}

/*
 * Kopiert die Texte der Android-App in die gemeinsamen Ressourcen.
 * Ordner wie values-b+be+Latn kennt Compose Multiplatform nicht, die fehlen dort vorerst
 * (Android nutzt dafür weiter die eigenen Ressourcen der App).
 */
val appRes = rootProject.file("app/src/main/res")
val sharedRes = layout.buildDirectory.dir("generated/sharedRes")
// Nur die Sprachen aus appLanguages (build.gradle.kts im Hauptordner). Unfertige Übersetzungen
// aus Weblate blieben sonst drin, und ein Handy auf Französisch zeigte hier halb Französisch, halb
// Englisch, während der Rest der App Englisch ist.
@Suppress("UNCHECKED_CAST")
val appLanguages = rootProject.extra["appLanguages"] as List<String>
val stringFolders = listOf("values") + appLanguages.filter { it != "en" }.map { "values-" + it.replace("-", "-r") }
// Inhalt von <string> und <item>, jeweils auf einer Zeile
val androidTextTag = Regex("(<(string|item)\\b[^>]*>)(.*?)(</\\2>)")

/** Löst einen Text so auf, wie Android ihn anzeigt: \' \" \@ \? werden zum Zeichen, " ohne Backslash fällt weg. */
fun androidText(text: String): String {
    val out = StringBuilder()
    var i = 0
    while (i < text.length) {
        val c = text[i]
        if (c == '\\' && i + 1 < text.length && text[i + 1] in "'\"@?") {
            out.append(text[i + 1])
            i += 2
            continue
        }
        if (c != '"') out.append(c)
        i++
    }
    return out.toString().replace("%%", "%")
}

val copyAppResources by tasks.registering(Sync::class) {
    from(appRes) {
        include(stringFolders.map { "$it/strings.xml" })
        // Compose Multiplatform ersetzt nur nummerierte Platzhalter (%1$s), Android auch %s und %d
        filter { line -> Regex("(?<!%)%([sd])").replace(line) { "%1\$" + it.groupValues[1] } }
        // Android schreibt ' " @ ? mit Backslash und ein festes Prozentzeichen als %%.
        // Anführungszeichen ohne Backslash umschließen bei Android nur den Text (so bleiben Leerzeichen
        // am Rand erhalten, Weblate schreibt z. B. " y "), Android zeigt sie nie an.
        // Compose Multiplatform zeigt all das wörtlich an ("Alex\'s", "6%%", "4 años \" y \" 8 días"),
        // daher hier wie Android auflösen.
        filter { line -> androidTextTag.replace(line) { it.groupValues[1] + androidText(it.groupValues[3]) + it.groupValues[4] } }
    }
    filteringCharset = "UTF-8"
    // Ändert sich die Umwandlung, muss Gradle neu kopieren (sonst bleibt eine alte Kopie liegen)
    inputs.property("placeholders", 5)
    inputs.property("languages", stringFolders)
    // Zeichen von whirlybyte für den Hinweis ganz unten in den Einstellungen
    from(appRes) {
        include("drawable-nodpi/whirlybyte_mascot.png")
        eachFile { path = "drawable/$name" }
    }
    // Die Wortmarke nutzt auf Android eine Farbe aus values/values-night, hier steht sie direkt drin
    from(appRes) {
        include("drawable/whirlybyte_wordmark.xml")
        filter { line -> line.replace("@color/whirlybyte_ink", "#0D1117") }
    }
    from(appRes) {
        include("drawable/whirlybyte_wordmark.xml")
        eachFile { path = "drawable-dark/$name" }
        filter { line -> line.replace("@color/whirlybyte_ink", "#FFFFFF") }
    }
    includeEmptyDirs = false
    // Städteliste für die Fernbeziehung (gebaut von .github/scripts/cities.py), auf allen Plattformen
    from(rootProject.file("ui/data")) {
        include("cities.txt")
        into("files")
    }
    into(sharedRes)
}

/*
 * Schriften nur für das iPhone: Android hat sie schon in app/src/main/res/font,
 * so landen sie dort nicht doppelt in der App.
 */
val copyIosFonts by tasks.registering(Sync::class) {
    from(rootProject.file("app/src/main/res/font")) {
        include("*.ttf")
        into("font")
    }
    into(layout.buildDirectory.dir("generated/iosRes"))
}

compose.resources {
    publicResClass = true
    packageOfResClass = "app.sinceus.ui.res"
    customDirectory("commonMain", copyAppResources.map { objects.directoryProperty().fileValue(it.destinationDir).get() })
    if (System.getProperty("os.name").startsWith("Mac")) {
        customDirectory("iosMain", copyIosFonts.map { objects.directoryProperty().fileValue(it.destinationDir).get() })
    }
}
