import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    // AGP 9 compila Kotlin por sí mismo; solo hace falta el plugin del compilador de Compose.
    alias(libs.plugins.kotlin.compose)
}

// Firebase (Analytics + Crashlytics): se enciende solo cuando está app/google-services.json
// (se descarga de la consola de Firebase). Sin ese archivo el juego compila y funciona
// igual, solo que no manda estadísticas ni informes de cierres.
val firebaseConfigured = file("google-services.json").exists()
if (firebaseConfigured) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

// IDs de AdMob. Los APK de prueba (debug) SIEMPRE usan los IDs de prueba de Google,
// para no tocar nunca los anuncios reales. La versión de Play (release) usa los
// reales de gradle.properties (admob.*) cuando ya están puestos.
val testAdmob = mapOf(
    "appId" to "ca-app-pub-3940256099942544~3347511713",
    "rewarded" to "ca-app-pub-3940256099942544/5224354917",
)
fun realAdmob(key: String): String =
    (project.findProperty("admob.$key") as String?)?.trim()?.takeIf { it.isNotEmpty() } ?: testAdmob.getValue(key)

android {
    namespace = "com.quintanillasoftware.anil"
    // Compose 1.13 exige compilar con la API 37.1 (igual que Constelia).
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        // Definitivo: una vez publicado en Play no se puede cambiar.
        applicationId = "com.quintanillasoftware.anil"
        minSdk = 24          // Android 7.0: teléfonos de gama baja
        targetSdk = 36       // exigido por Google Play
        // En GitHub cada compilación sube el número solo, para instalar ENCIMA del anterior.
        versionCode = System.getenv("VERSION_CODE")?.toIntOrNull()
            ?: System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()?.plus(100) ?: 2
        versionName = "0.13.2"   // súbelo en cada entrega
    }

    // Llave de DEPURACIÓN fija (app/debug.keystore): todos los APK de prueba se
    // actualizan sin desinstalar. NO es la llave para Google Play.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
            manifestPlaceholders["admobAppId"] = testAdmob.getValue("appId")
            buildConfigField("String", "ADMOB_APP_ID", "\"${testAdmob.getValue("appId")}\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"${testAdmob.getValue("rewarded")}\"")
        }
        release {
            manifestPlaceholders["admobAppId"] = realAdmob("appId")
            buildConfigField("String", "ADMOB_APP_ID", "\"${realAdmob("appId")}\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"${realAdmob("rewarded")}\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // Videos con recompensa (AdMob Next-Gen, igual que Constelia) y aviso de consentimiento.
    implementation(libs.ads.mobile.sdk)
    implementation(libs.ump)
    implementation(libs.androidx.core)
    implementation(libs.play.review)
    // Estadísticas de juego y cierres inesperados (ver Telemetry.kt).
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    // Google Play Juegos: inicio de sesión automático (ver PlayGames.kt).
    implementation(libs.play.games)
    constraints {
        // Los SDK de Google (play-services) piden fragment 1.1.0, que Play Console marca como
        // obsoleta. Nosotros no la usamos: solo se sube a la última estable.
        implementation(libs.androidx.fragment)
    }
    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
}
