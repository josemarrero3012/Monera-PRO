# Datos inventados para probar las apps en local

Todo funciona contra los emuladores de Firebase (proyecto `demo-monera`). Nada de esto toca el proyecto real ni ninguna cuenta de verdad.

## Abrir una Monera de prueba en el ordenador

`node abrir.mjs` (o doble clic en `abrir.command` en el Mac). Abre los emuladores, los precios inventados y la app web, crea las personas y enseña una página para elegir con quién entrar. Hacen falta Node, Java (vale el de Android Studio) y la CLI de Firebase. Si la app web no está compilada, la compila; con `--compilar` la compila de nuevo. Al cerrarla se borra todo, y al abrirla se crea otra vez.

La persona principal es Marcos Ferrer (`cien@ejemplo.test`): más de 100 operaciones, doce amigos muy distintos y dos solicitudes. Las personas de su red están en `amigos.mjs`, cada una con su cuenta. La contraseña de todas es `prueba1234`.

## Por partes

1. Emuladores de Auth (9099) y Firestore (8080), con `firestore.rules` del repositorio.
2. `node sembrar.mjs`: crea las cuentas `cien@`, `tres@`, `vacia@`, `roja@` y `falta@ejemplo.test`, los amigos y las solicitudes.
3. `node precios.mjs 8124`: precios inventados con las rutas de CoinGecko (`/cg`), Frankfurter (`/fx`), DefiLlama (`/llama`) y Opentensor (`/tao`).

Las apps nativas no traen un interruptor para usarlos: hay que cambiar las direcciones en una copia de trabajo que no se suba.
