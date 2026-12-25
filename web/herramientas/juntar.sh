#!/bin/sh
# Compila la app web y la deja dentro de la web de presentación, en public/app/, lista para publicar las dos juntas.
# Con una carpeta como argumento, usa esa compilación en vez de hacer otra.
set -e
raiz=$(cd "$(dirname "$0")/../.." && pwd)
origen=${1:-$raiz/composeApp/build/dist/wasmJs/productionExecutable}
destino=$raiz/web/public/app

[ -n "$1" ] || "$raiz/gradlew" -p "$raiz" :composeApp:wasmJsBrowserDistribution
[ -f "$origen/index.html" ] || { echo "No hay ninguna app compilada en $origen" >&2; exit 1; }
rm -rf "$destino"
mkdir -p "$destino"
cp -R "$origen/." "$destino/"
# En Firebase Hosting la configuración la da el propio sitio; la de probar en local no debe publicarse
rm -f "$destino/firebase-config.json"
find "$destino" -name "*.map" -delete
du -sh "$destino"
