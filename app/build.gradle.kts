import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Signier-Schlüssel für Releases, liegt NICHT im Repo (keystore.properties, siehe README)
val releaseKeystore = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use { load(it) } }
}

// Sprachen, die in die App kommen: Liste steht in build.gradle.kts im Hauptordner
@Suppress("UNCHECKED_CAST")
val appLanguages = rootProject.extra["appLanguages"] as List<String>

// Wie weit jede Sprache übersetzt ist, in ganzen Prozent (abgerundet, 100 nur wenn wirklich alles da ist).
// Gezählt werden alle übersetzbaren Texte aus main und github, die Sprachauswahl zeigt den Wert an.
val stringNames = { file: File ->
    if (!file.exists()) emptySet<String>() else {
        val doc = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.documentElement.childNodes
        (0 until nodes.length).map { nodes.item(it) }
            .filterIsInstance<org.w3c.dom.Element>()
            .filter { it.tagName in setOf("string", "plurals", "string-array") && it.getAttribute("translatable") != "false" }
            .map { it.getAttribute("name") }
            .toSet()
    }
}

val translatedTexts = { folder: String ->
    listOf("main", "github").flatMap { stringNames(project.file("src/$it/res/$folder/strings.xml")) }.toSet()
}

val languageProgress: String = translatedTexts("values").let { source ->
    appLanguages.joinToString(",") { tag ->
        val done = if (tag == "en") source.size else (translatedTexts("values-" + tag.replace("-", "-r")) intersect source).size
        "$tag=${done * 100 / source.size}"
    }
}

android {
    namespace = "app.sinceus"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.sinceus"
        minSdk = 26
        targetSdk = 36
        versionCode = 67
        versionName = "3.10.2"
        // Repository, in dem die GitHub-Version nach neuen Releases sucht
        val githubRepo = providers.gradleProperty("githubRepo").getOrElse("DerDieDasLian/sinceus")
        buildConfigField("String", "GITHUB_REPO", "\"$githubRepo\"")
        buildConfigField("String", "APP_LANGUAGES", "\"${appLanguages.joinToString(",")}\"")
        buildConfigField("String", "APP_LANGUAGE_PROGRESS", "\"$languageProgress\"")
    }

    // play:   Google Play, Updates über den Play Store
    // github: Releases auf GitHub, sucht selbst nach Updates (einzige Variante mit Internet)
    // fdroid: F-Droid, Updates über F-Droid
    flavorDimensions += "distribution"
    productFlavors {
        create("play") {
            dimension = "distribution"
            buildConfigField("boolean", "UPDATE_CHECK", "false")
            // Google Play erlaubt keine Links zu Zahlungen außerhalb von Play
            buildConfigField("boolean", "SUPPORT_LINK", "false")
        }
        create("github") {
            dimension = "distribution"
            buildConfigField("boolean", "UPDATE_CHECK", "true")
            buildConfigField("boolean", "SUPPORT_LINK", "true")
        }
        create("fdroid") {
            dimension = "distribution"
            buildConfigField("boolean", "UPDATE_CHECK", "false")
            buildConfigField("boolean", "SUPPORT_LINK", "true")
        }
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = rootProject.file(releaseKeystore.getProperty("storeFile"))
                storePassword = releaseKeystore.getProperty("storePassword")
                keyAlias = releaseKeystore.getProperty("keyAlias")
                keyPassword = releaseKeystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Ohne keystore.properties bleibt die APK unsigniert (so erwartet es F-Droid, das selbst signiert)
            signingConfig = signingConfigs.findByName("release")
        }
        // Testversion vor einem Release: eigene App "Since Us Test" mit eigenem Symbol und eigenen Daten,
        // die neben der richtigen App installiert wird. Gebaut wie ein Release (inkl. R8), damit Fehler
        // durch das Verkleinern beim Testen auffallen. Ohne Schlüssel mit dem Debug-Schlüssel signiert.
        create("beta") {
            initWith(getByName("release"))
            applicationIdSuffix = ".test"
            versionNameSuffix = "-test"
            matchingFallbacks += "release"
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    // Dateien aus Bibliotheken, die die App nicht braucht (macht die APK etwas kleiner)
    packaging {
        resources {
            // Fehlermeldungen der Zertifikatsprüfung von Bouncy Castle, die App nutzt nur Argon2id
            excludes += "org/bouncycastle/x509/CertPathReviewerMessages*.properties"
            // Die gleiche Apache-Lizenz von jeder AndroidX-Bibliothek. Der Text steht einmal in
            // res/raw/apache_license_2_0.txt und in der App unter Lizenzen.
            excludes += "META-INF/androidx/**/LICENSE.txt"
            // Nur für den Debugger von Kotlin-Coroutines
            excludes += "DebugProbesKt.bin"
        }
    }

    // Keine verschlüsselten Abhängigkeits-Infos in der APK (F-Droid kann sie nicht prüfen); im Play-Bundle bleiben sie
    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Sprachauswahl pro App in den Android-Einstellungen, nur mit den Sprachen aus appLanguages
    androidResources {
        generateLocaleConfig = true
        // Ressourcen-Ordner schreiben die Region als "-r", z. B. values-zh-rCN
        localeFilters += appLanguages.map { it.replace("-", "-r") }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Fehler in Tests mit vollständiger Meldung im Log, damit sie auf GitHub lesbar sind
        unitTests.all {
            it.testLogging {
                events("failed")
                exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            }
        }
        // Optional: Robolectric-Laufzeit aus lokalem Ordner statt Download
        System.getenv("ROBOLECTRIC_DEPS_DIR")?.let { dir ->
            unitTests.all {
                it.systemProperty("robolectric.offline", "true")
                it.systemProperty("robolectric.dependency.dir", dir)
            }
        }
    }
}

/**
 * Kopiert die Änderungslisten aus fastlane/metadata in die App (assets/changelogs/de|en/<versionCode>.txt),
 * damit sie nach einem Update als „Neu in dieser Version“ erscheinen. Eine Quelle für Stores und App.
 */
abstract class CopyChangelogs : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val metadata: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun copy() {
        val out = output.get().asFile
        out.deleteRecursively()
        mapOf("de-DE" to "de", "en-US" to "en").forEach { (folder, lang) ->
            val target = out.resolve("changelogs/$lang").apply { mkdirs() }
            metadata.get().asFile.resolve("$folder/changelogs").listFiles { f -> f.extension == "txt" }
                ?.forEach { it.copyTo(target.resolve(it.name), overwrite = true) }
        }
    }
}

androidComponents {
    onVariants { variant ->
        val copy = tasks.register<CopyChangelogs>("copy${variant.name.replaceFirstChar { it.uppercase() }}Changelogs") {
            metadata.set(rootProject.layout.projectDirectory.dir("fastlane/metadata/android"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(copy, CopyChangelogs::output)
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Daten und Rechnen, gemeinsam mit den anderen Plattformen (Ordner shared)
    implementation(project(":shared"))
    // Gemeinsame Bildschirme, Farben und Texte (auch fürs iPhone)
    implementation(project(":ui"))

    val composeBom = platform("androidx.compose:compose-bom:2026.06.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    // Die Icon-Bibliothek wird nicht mehr weiterentwickelt, 1.7.8 ist die letzte Version
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.glance:glance-material3:1.1.1")
    implementation("io.coil-kt.coil3:coil-compose:3.4.0")
    // QR-Code für die Kopplung zum Abgleich (erzeugen und scannen, Apache 2.0)
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("com.google.zxing:core:3.5.4")
    // Argon2id für mit Passwort geschützte Fotobücher und Sicherungen (MIT-Lizenz)
    implementation("org.bouncycastle:bcprov-jdk18on:1.87")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.17")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
