# App web

La misma app que en Android y iPhone, en el navegador. Está compilada a WebAssembly con Compose Multiplatform:
comparte la lógica (`:shared`), las pantallas (`:ui`) y la app (`:composeApp`), que también es la del iPhone.
Lo propio de la web está en las carpetas `wasmJsMain` de cada módulo.

## Qué cambia respecto al móvil

- **Interfaz de ordenador** (desde 900 × 560, en `ui/.../ui/escritorio`): menú lateral fijo y una versión propia de cada
  sección, a todo el ancho y con tablas ordenables. El detalle de una cripto compara el precio con tu precio medio de
  compra, y perfil, ajustes y temas están en una sola página. Los formularios y las fichas se abren en un diálogo.
  Resumen y el perfil de un amigo son la pantalla común repartida en dos columnas; Privacidad y «¿Y si…?», la común en
  una columna. `LocalMarco` dice a las piezas comunes dónde están. Por debajo de ese tamaño se ve la app del móvil.
- **Precios**: CoinGecko, Frankfurter, llama y el nodo de Bittensor aceptan peticiones desde un navegador (comprobado el
  22/12/2026). Si CoinGecko corta sin decir el código, el histórico se pide a la fuente alternativa.
- **Botón Atrás del navegador:** cierra la última pantalla abierta.
- **Decimales exactos** con el `BigInt` de JavaScript (`DecimalWeb.kt`), con el mismo redondeo que `BigDecimal`.
- **Sin copia local de tus datos:** Firestore trabaja en memoria, para no dejar tu cartera guardada en un ordenador
  que quizá no sea tuyo. Lo que se guarda sin conexión se sube al volver la red, pero solo mientras la pestaña siga
  abierta: si se intenta cerrar antes, el navegador avisa. El tema, el modo oscuro, el ojo de los importes y los
  resúmenes semanales sí se guardan en el navegador (`localStorage`).
- **Entrar con Google:** abre una ventana del navegador (`Google.web.kt`). El dominio donde se publique tiene que estar en
  los dominios autorizados de Authentication.
- **Enlaces de entrada:** `#registro` abre «Crea tu cuenta» y `#entrar` abre «Inicia sesión». Con la sesión abierta, los dos llevan a la Cartera.
- **Foto de perfil:** se elige un archivo, se recorta al centro en un cuadrado de 384 px y se guarda como JPEG de menos de 100 KB.
- **Aún no tiene:** resumen con IA ni avisos con la app cerrada.
- **Límite conocido:** los campos son de Compose, no del navegador, y el gestor de contraseñas no los rellena solo.
  Si las teclas llegan a menos de unos 25 ms una de otra, Compose 1.13 puede desordenarlas.

## Probarla en local

La configuración de Firebase no está en el repositorio. La app la busca, por orden, en:

1. `firebase-config.json`, junto a `index.html`. Se crea en `composeApp/src/wasmJsMain/resources/` y git lo ignora.
2. `/__/firebase/init.json`, que Firebase Hosting sirve solo cuando la app está publicada.

Para usar los emuladores de Firebase en vez del servidor, con datos inventados:

```json
{ "apiKey": "demo", "appId": "1:1:web:1", "projectId": "demo-monera", "emulador": true }
```

El emulador de Auth va en el puerto 9099 y el de Firestore en el 8080. Después:

```bash
./gradlew :composeApp:wasmJsBrowserDevelopmentRun   # la abre en el navegador
./gradlew :composeApp:wasmJsBrowserDistribution     # versión final, en composeApp/build/dist/wasmJs/productionExecutable
```
