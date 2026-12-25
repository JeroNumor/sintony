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

android {
    namespace = "app.sintonia"
    // GeckoView 162 exige compilar contra la API 37.2.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "app.sintonia"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Prototipo: solo arm64. Las demás arquitecturas llegan en la fase 5.
    implementation("org.mozilla.geckoview:geckoview-arm64-v8a:$geckoViewVersion")
    implementation("androidx.activity:activity:1.10.1")
    testImplementation("junit:junit:4.13.2")
}
