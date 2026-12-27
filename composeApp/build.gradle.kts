plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

/*
 * La app de iPhone y la app web (WebAssembly), con Compose Multiplatform. Usa la misma lógica que Android (módulo :shared),
 * Firebase con el SDK multiplataforma de GitLive y Ktor para los precios de CoinGecko.
 * La interfaz (tema, componentes, logos) viene del módulo :ui, el mismo que usa Android.
 */
kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { objetivo ->
        objetivo.binaries.framework {
            baseName = "ComposeApp"
            // Estático: Firebase para iOS (Swift Package Manager) se enlaza al compilar la app en Xcode
            isStatic = true
        }
    }

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("monera")
        browser {
            commonWebpackConfig { outputFileName = "monera.js" }
            testTask { enabled = false }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            // Tema, componentes y formatos comunes con Android (trae :shared y Compose Multiplatform)
            implementation(project(":ui"))
            implementation(libs.gitlive.firebase.auth)
            implementation(libs.gitlive.firebase.firestore)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.kotlinx.serialization.json)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
