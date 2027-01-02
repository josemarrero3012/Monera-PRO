#!/bin/sh
# En el Mac, con doble clic: abre la Monera de prueba
cd "$(dirname "$0")" || exit 1
# Si Node no está instalado, sirve el que descarga Gradle para compilar la app web
if ! command -v node >/dev/null 2>&1; then
  for d in /opt/homebrew/bin /usr/local/bin "$HOME"/.gradle/nodejs/*/bin; do
    [ -x "$d/node" ] && PATH="$d:$PATH" && break
  done
fi
command -v node >/dev/null 2>&1 || { echo "Falta Node. Se instala desde https://nodejs.org"; exit 1; }
exec node abrir.mjs "$@"
