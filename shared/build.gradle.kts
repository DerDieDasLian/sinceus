// Gemeinsamer Code für alle Plattformen: Daten, Speicherformat und Rechnen.
// Hier darf nichts von Android stehen, damit dieselben Dateien später auch auf dem iPhone,
// dem Mac und unter Linux laufen. Die Android-App bindet das Modul ganz normal ein.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

kotlin {
    androidLibrary {
        namespace = "app.sinceus.shared"
        compileSdk = 36
        minSdk = 26
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    // Für Mac und Linux und für schnelle Tests ohne Android
    jvm {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    // iPhone nur beim Bauen auf einem Mac. So brauchen Linux-Builds (GitHub, F-Droid) keine
    // zusätzlichen Werkzeuge, und die Android-App bleibt genau wie bisher.
    if (System.getProperty("os.name").startsWith("Mac")) {
        iosArm64()
        iosSimulatorArm64()
    }

    sourceSets {
        commonMain.dependencies {
            // Datum und Uhrzeit auf allen Plattformen (Apache 2.0)
            api("org.jetbrains.kotlinx:kotlinx-datetime:0.8.0")
            // JSON für das Speicherformat, gleiche Felder wie bisher (Apache 2.0)
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
            // Speichern der Einstellungen, dieselbe Datei wie bisher auf Android (Apache 2.0)
            api("androidx.datastore:datastore-preferences-core:1.3.0")
            api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        jvmTest.dependencies {
            implementation("junit:junit:4.13.2")
        }
    }
}
