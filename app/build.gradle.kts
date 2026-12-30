import java.util.Properties

buildscript {
    dependencies {
        // Sube el compilador que trae AGP: GeckoView 162 depende de kotlin-stdlib 2.4.21.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}

plugins {
    // AGP 9 incluye el soporte de Kotlin; no hace falta el plugin aparte.
    id("com.android.application") version "9.5.3"
}

val geckoViewVersion = "162.0.20261218144139"

// La clave de publicación vive fuera del repositorio. Sin ella, `assembleRelease` genera un APK
// sin firmar. Otra ubicación: -Psintony.signing=/ruta/signing.properties
val signingFile = providers.gradleProperty("sintony.signing")
    .orElse(providers.systemProperty("user.home").map { "$it/.config/sintony/signing.properties" })
val signing = providers.fileContents(layout.projectDirectory.file(signingFile)).asText.orNull
    ?.let { text -> Properties().apply { load(text.reader()) } }

android {
    namespace = "app.sintony"
    // GeckoView 162 exige compilar contra la API 37.2.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "app.sintony"
        minSdk = 29
        targetSdk = 37
        versionCode = 11
        versionName = "0.1.10"
        manifestPlaceholders["appName"] = "Sintony"
    }

    if (signing != null) {
        signingConfigs.create("release") {
            storeFile = file(signing.getProperty("storeFile"))
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("storePassword")
        }
    }

    buildFeatures {
        // Para anotar la versión en el registro de fallos.
        buildConfig = true
    }

    buildTypes {
        // Otra app para Android: convive con la publicada, con sus propios datos y su sesión.
        debug {
            applicationIdSuffix = ".dev"
            manifestPlaceholders["appName"] = "Sintony Dev"
        }
        release {
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// El nombre del APK lleva la versión: Sintony-0.1.1.apk, Sintony-0.1.1-debug.apk.
androidComponents {
    onVariants { variant ->
        val suffix = if (variant.name == "release") "" else "-${variant.name}"
        variant.outputs.forEach { output ->
            output.outputFileName.set(output.versionName.map { "Sintony-$it$suffix.apk" })
        }
    }
}

dependencies {
    // Prototipo: solo arm64. Las demás arquitecturas llegan en la fase 5.
    implementation("org.mozilla.geckoview:geckoview-arm64-v8a:$geckoViewVersion")
    implementation("androidx.activity:activity:1.10.1")
    testImplementation("junit:junit:4.13.2")
}
