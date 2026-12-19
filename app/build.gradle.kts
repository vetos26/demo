import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.android.application")
}

kotlin {
    jvmToolchain(17)

    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    sourceSets {
        commonMain.dependencies {
            // Compose Multiplatform
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.ui)

            // БД SQLite через Exposed
            implementation("org.jetbrains.exposed:exposed-core:0.53.0")
            implementation("org.jetbrains.exposed:exposed-dao:0.53.0")
            implementation("org.jetbrains.exposed:exposed-jdbc:0.53.0")
            implementation("org.xerial:sqlite-jdbc:3.45.3.0")

            // Сериализация конфигов в JSON
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
            }
        }
        val androidMain by getting {
            dependencies {
                implementation("androidx.activity:activity-compose:1.9.3")
            }
        }
    }
}

android {
    namespace = "ru.dairydelivery"
    compileSdk = 34

    defaultConfig {
        applicationId = "ru.dairydelivery"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

compose.desktop {
    application {
        mainClass = "MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "DairyDelivery"
            packageVersion = "1.0.0"
            // jpackage/WiX на Windows не переживают не-ASCII в метаданных — только латиница
            description = "Dairy products delivery: orders, clients, deliveries and stock management"
        }
    }
}
