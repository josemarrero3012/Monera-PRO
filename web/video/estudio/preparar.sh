#!/bin/sh
# Compila el plató en una copia del repositorio, para no tocar la app. Uso: sh web/video/estudio/preparar.sh <carpeta vacía>
# Hace falta lo mismo que para compilar la app web (docs/app-web.md): JAVA_HOME y un local.properties en la raíz.
set -eu
RAIZ=$(cd "$(dirname "$0")/../../.." && pwd)
COPIA=${1:?Falta la carpeta de la copia}
mkdir -p "$COPIA"
git -C "$RAIZ" archive HEAD | tar x -C "$COPIA"
[ -f "$COPIA/local.properties" ] || cp "$RAIZ/local.properties" "$COPIA/" 2>/dev/null || echo "Aviso: no hay local.properties"
cp "$RAIZ/web/video/estudio/Main.kt" "$COPIA/composeApp/src/wasmJsMain/kotlin/com/josemanuel/monera/app/Main.kt"
cd "$COPIA" && ./gradlew :composeApp:wasmJsBrowserDistribution
echo "Plató listo: $COPIA/composeApp/build/dist/wasmJs/productionExecutable"
