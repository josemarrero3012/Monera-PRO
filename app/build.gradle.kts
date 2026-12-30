plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp") version "2.3.16"

    //Firebase (necesita app/google-services.json)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.josemanuel.monera"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.josemanuel.monera"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                // Sin "kotlin.**": R8 separa clases internas de kotlin.text y la app se cierra al abrirse
                packageScope = setOf("androidx.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Lógica financiera común con iOS (cálculos, valoración de la cartera)
    implementation(project(":shared"))
    // Interfaz común con el iPhone (tema, componentes, formatos y logos de las criptos)
    implementation(project(":ui"))

    implementation("androidx.room:room-runtime:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    // Firebase Authentication para el inicio de sesión y el registro con correo y contraseña
    // (BoM 34.x: la 35 está compilada con Kotlin 2.4 y el proyecto usa Kotlin 2.2)
    implementation(platform("com.google.firebase:firebase-bom:34.19.0"))
    implementation("com.google.firebase:firebase-auth")
    // Entrar con Google: la hoja de cuentas de Android (Credential Manager)
    implementation("androidx.credentials:credentials:1.6.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.6.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.2.1")
    // Cloud Firestore para el perfil (nombre, usuario, avatar, preferencias y la foto)
    implementation("com.google.firebase:firebase-firestore")
    // Firebase AI Logic (Gemini) para escribir el resumen semanal
    implementation("com.google.firebase:firebase-ai")
    // Firebase Cloud Messaging: avisos de las alertas con la app cerrada (gratis)
    implementation("com.google.firebase:firebase-messaging")

    // Lee la orientación de las fotos de la cámara para que el avatar no salga girado
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    //Núcleo del cliente HTTP Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.9.0")

    //Convertidor automático JSON <-> Data Classes (Gson)
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    implementation("androidx.compose.material:material-icons-core")
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.compose.foundation.layout)

    implementation(libs.androidx.material3)
    // Lifecycle y ViewModel para Compose
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Navegación en Jetpack Compose
    implementation("androidx.navigation:navigation-compose:2.8.7")

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
