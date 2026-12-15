// Archivo de nivel superior. La app está en app/ y la lógica pura en core/.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    // Firebase: solo se aplican en app/ cuando existe app/google-services.json.
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
}
