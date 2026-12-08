// Bildschirme mit Compose Multiplatform für das iPhone und später für Mac und Linux.
// Die Android-App nutzt dieses Modul noch nicht, sie bleibt genau wie bisher.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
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
        commonMain.dependencies {
            implementation(project(":shared"))
            // Compose Multiplatform (Apache 2.0)
            implementation("org.jetbrains.compose.runtime:runtime:1.13.0")
            implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
            implementation("org.jetbrains.compose.ui:ui:1.13.0")
            implementation("org.jetbrains.compose.material3:material3:1.13.0")
            // Nur zum Umwandeln von Fotos in Bilder (Apache 2.0)
            implementation("org.jetbrains.compose.components:components-resources:1.13.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
        }
    }
}
