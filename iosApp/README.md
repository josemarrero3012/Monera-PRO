# Monera para iPhone

La app de iPhone usa el mismo código Kotlin que Android: el módulo `:shared` hace los cálculos y
`:composeApp` dibuja la interfaz con Compose Multiplatform. Esta carpeta solo tiene el arranque en
Swift (`Monera/MoneraApp.swift`) y la descripción del proyecto de Xcode (`project.yml`).

## Generar el proyecto de Xcode

Hace falta Xcode 26.2 o posterior y [XcodeGen](https://github.com/yonaskolb/XcodeGen). Desde la raíz
del repositorio:

```sh
mkdir -p iosApp/KotlinMultiplatformLinkedPackage
(cd iosApp && xcodegen generate)
XCODEPROJ_PATH="$PWD/iosApp/Monera.xcodeproj" GRADLE_PROJECT_PATH=:composeApp \
  ./gradlew :composeApp:integrateLinkagePackage
(cd iosApp && xcodegen generate)
```

La primera generación crea el proyecto. Gradle rellena después `KotlinMultiplatformLinkedPackage`
con el SDK de Firebase para iOS, y la segunda generación lo deja enlazado. Al compilar, Xcode
ejecuta la fase «Compilar Kotlin» (`embedAndSignAppleFrameworkForXcode`).

## Claves de Firebase

Copia `GoogleService-Info.plist` (Consola de Firebase › Configuración del proyecto › app de iOS
`com.josemanuel.monera`) en `iosApp/Monera/`. No se sube al repositorio. El CI usa uno ficticio.
Tiene que ser posterior a la activación de Google en Authentication: el botón «Continuar con Google» usa su `CLIENT_ID`.

## Instalar en tu iPhone con un Apple ID gratuito

1. Abre `iosApp/Monera.xcodeproj`. En Monera › Signing & Capabilities, elige tu equipo personal.
2. Conecta el iPhone y activa el Modo desarrollador (Ajustes › Privacidad y seguridad).
3. Pulsa ▶ con el iPhone como destino. La primera vez, confía en el desarrollador en Ajustes ›
   General › VPN y gestión de dispositivos.

Con un Apple ID gratuito la firma dura 7 días: después vuelve a pulsar ▶. Tampoco hay avisos push.
