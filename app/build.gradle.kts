import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    // AGP 9 compila Kotlin por sí mismo; solo hace falta el plugin del compilador de Compose.
    alias(libs.plugins.kotlin.compose)
}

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
        versionName = "0.11.0"   // súbelo en cada entrega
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
        }
        release {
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
    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
}
