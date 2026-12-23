plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
}

/*
 * Código común de Monera para Android, iOS y web.
 * Solo lógica pura: modelos de operaciones, el motor financiero y la valoración de la cartera.
 * Nada de Android, Firebase ni Compose aquí, para que compile igual en el iPhone.
 */
kotlin {
    android {
        namespace = "com.josemanuel.monera.shared"
        compileSdk = 37
        minSdk = 24

        withHostTestBuilder {}

        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { objetivo ->
        objetivo.binaries.framework {
            baseName = "MoneraShared"
            isStatic = true
        }
    }

    // App web (WebAssembly)
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser { testTask { enabled = false } }
        nodejs()
    }

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
