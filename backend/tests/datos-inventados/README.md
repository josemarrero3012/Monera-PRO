# Datos inventados para probar las apps en local

Todo funciona contra los emuladores de Firebase (proyecto `demo-monera`). Nada de esto toca el proyecto real.

1. Emuladores de Auth (9099) y Firestore (8080), con `firestore.rules` del repositorio.
2. `node sembrar.mjs`: crea las cuentas `cien@`, `tres@`, `vacia@`, `roja@` y `falta@ejemplo.test`, y dos amigos. Clave: `prueba1234`.
3. `node precios.mjs 8124`: precios inventados con las rutas de CoinGecko (`/cg`), Frankfurter (`/fx`), DefiLlama (`/llama`) y Opentensor (`/tao`).

Las apps nativas no traen un interruptor para usarlos: hay que cambiar las direcciones en una copia de trabajo que no se suba.
