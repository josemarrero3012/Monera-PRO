#!/bin/sh
# En el Mac, con doble clic: abre la Monera de prueba
cd "$(dirname "$0")" && exec node abrir.mjs "$@"
