plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

/*
 * Interfaz común de Monera para Android, iPhone y web (Compose Multiplatform): tema, tipografía,
 * componentes, formatos y logos de las criptos. La usan la app de Android (:app) y las de iPhone
 * y web (:composeApp), para que todas se vean igual. Sin Firebase ni red: eso va en cada app.
 */
kotlin {
    android {
        namespace = "com.josemanuel.monera.ui"
        // Compose 1.13 (androidx) exige compilar contra Android 37.1 o posterior, como :app
        compileSdk {
            version = release(37) {
                minorApiLevel = 2
            }
        }
        minSdk = 24

        // Fuente y logos de las criptos (composeResources) también en Android
        androidResources { enable = true }

        withHostTestBuilder {}

        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }

    iosArm64()
    iosSimulatorArm64()

    // App web (WebAssembly)
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser { testTask { enabled = false } } }

    sourceSets {
        commonMain.dependencies {
            api(project(":shared"))
            api(libs.cmp.runtime)
            api(libs.cmp.foundation)
            api(libs.cmp.ui)
            api(libs.cmp.material3)
            api(libs.cmp.material.icons.core)
            api(libs.cmp.components.resources)
            // Resúmenes semanales guardados en el móvil (JSON)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.josemanuel.monera.ui.recursos"
    generateResClass = always
}
