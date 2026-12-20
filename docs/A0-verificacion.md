# A0 · Verificación reproducible

Línea base del paquete A0 del [plan maestro](PLAN_MAESTRO_MONERA.md), tomada el 20/12/2026 sobre `main` en `05e53bd`. Todo se ejecuta sin producción: ni claves reales ni cuentas reales ni el proyecto `monera-pro-ac77c`.

## Qué se comprueba y dónde

El workflow [`.github/workflows/verificacion.yml`](../.github/workflows/verificacion.yml) se lanza con cada `push` y a mano desde la pestaña *Actions*. Tiene tres trabajos independientes.

| Trabajo | Qué hace | Cómo reproducirlo en local |
|---|---|---|
| Android | `testDebugUnitTest`, después `assembleDebug` y `assembleRelease` con R8. JDK 25, el que pide `gradle/gradle-daemon-jvm.properties` | Copia `.github/ci/google-services-ficticio.json` a `app/google-services.json` solo si no tienes el real, y ejecuta `./gradlew testDebugUnitTest assembleDebug assembleRelease` |
| Backend | `pytest` con Python 3.12, el mismo runtime que `backend/firebase.json` | `python3.12 -m venv .venv`, `pip install -r backend/functions/requirements.txt -r backend/tests/requirements.txt` y, desde `backend/`, `python -m pytest -q` |
| Reglas | 32 pruebas de `firestore.rules` en el emulador de Firestore, proyecto `demo-monera` | Necesita Node 22 y JDK 25. Desde `backend/tests/rules/`, `npm ci` y `npm test` |

El `google-services.json` ficticio solo sirve para que el plugin de Google Services compile. Con él la app no se conecta a ningún proyecto. El real sigue fuera de Git, en `.gitignore`.

## Resultado de la línea base

Primera ejecución: [Actions #50610281610](https://github.com/josemarrero3012/Monera-PRO/actions/runs/50610281610). Los tres trabajos pasan.

| Área | Resultado |
|---|---|
| Android, pruebas unitarias | Pasan los 35 `@Test` de `app/src/test` (motor financiero, cálculos, alertas, gráficas y errores de mercado), en 2 min 16 s |
| Android, compilación | Debug y release compilan en 3 min 22 s. El compilador da 17 avisos de API obsoleta: `BasicTextField` con `value`, `rememberModalBottomSheetState`, `PasswordVisualTransformation`, `FirebaseMessaging.token` y la anotación de `Criptomoneda.icono`. Ninguno bloquea |
| Backend | Pasan 28 pruebas con Python 3.12 |
| Reglas | Pasan 32 pruebas. Si se abre la lectura de `usuarios/{uid}/operaciones` a cualquier cuenta con sesión, fallan 2, así que detectan una regresión real |

### Qué cubren las pruebas de reglas

Usan cuatro perfiles ficticios: **ana** (la dueña), **berto** (su amigo), **carla** (otra cuenta) y alguien sin sesión.

- Las operaciones, el staking, las alertas y los dispositivos solo los lee y borra su dueña. Se rechazan los tipos incorrectos y la app no puede marcar una alerta como `AVISADA`.
- Perfil, foto (bytes de menos de 100 KB) y reserva del nombre de usuario.
- Amigos: las estadísticas solo las ven la dueña y sus amigos. `configAmigos` es privada. Las solicitudes van con el id `{de}_{para}` y solo quien recibe la solicitud crea la amistad en los dos lados.
- Contacto: cada cuenta lee solo sus mensajes y la app no puede escribir la respuesta.
- Backend: `mercado/` e `historicos/` son de solo lectura, y `sistema/` y `avisosDiarios/` son inaccesibles desde la app.

La prueba marcada **«Comportamiento actual (A2)»** confirma que cualquier cuenta con sesión lee el documento `usuarios/{uid}` completo, con todos sus campos. Es el punto que el paquete A2 tiene que cerrar. Cuando cambien las reglas, esa prueba se actualiza a la nueva política.

## Qué no cubre todavía

- **Pruebas instrumentadas** (`app/src/androidTest`: capturas del rediseño y caché de mercado). Necesitan un emulador Android y quedan para cuando A1 añada `SesionTest`.
- **Lint de Android.** No se activa en la línea base para no mezclar la verificación con arreglos de estilo.
- **Reglas desplegadas.** `backend/firebase.json` no apunta a `firestore.rules` y las reglas se pegan a mano en la consola. Las pruebas validan el archivo del repositorio, no lo que hay publicado.
- **Cloud Functions de verdad**, FCM, Gemini y CoinGecko. Las pruebas del backend usan los dobles de `backend/tests/fakes.py`.

## Diferencias encontradas con el README

| El README decía | Lo que hay en el código | Cambio |
|---|---|---|
| 25 criptomonedas | `Criptomoneda.kt` tiene 43 | Corregido |
| Una pantalla «Mercado» | Los precios están en Buscar y en el detalle de cada cripto | Corregido |
| Pantallas: perfil, mercado, lista, formulario y detalle | También Inicio (Cartera), Buscar, Earn y staking, Amigos, «¿Y si…?», Resumen semanal, Alertas, Ajustes, Privacidad y Contacto | Ampliado |
| Firestore y Retrofit | Además Firebase Auth, Cloud Messaging, AI Logic (Gemini), Room para la caché de mercado y un backend en Python | Ampliado |
| «Ejecútala en un emulador» | Hace falta `app/google-services.json`, que no está en Git | Explicado |
| Navegación «con la barra inferior» | No hay `NavigationBar`. Se navega desde Inicio | Corregido |
