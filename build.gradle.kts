// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // Módulo compartido (Kotlin Multiplatform) para Android e iOS
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false

    // Firebase: lee el archivo google-services.json de la carpeta app
    id("com.google.gms.google-services") version "4.6.0" apply false
}