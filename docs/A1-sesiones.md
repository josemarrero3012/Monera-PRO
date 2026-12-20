# A1 · Qué guarda el móvil y de quién es

Inventario de lo que Monera guarda en el dispositivo o en memoria, y de qué ocurre cuando una cuenta cierra sesión y entra otra en el mismo móvil. Se revisó el 20/12/2026.

| Dato | Dónde | Ámbito | Al cambiar de cuenta | Copia de seguridad |
|---|---|---|---|---|
| Resúmenes semanales | SharedPreferences `resumenes_monera`, clave `resumenes_{uid}` | Por cuenta | Cada cuenta lee solo su clave. Una respuesta que llega tarde se descarta. La lista común antigua se borra | Excluida |
| Operaciones, staking, alertas, perfil, amigos y contacto | Copia local de Firestore (base de datos `firestore.*`) y flujos en memoria de cada repositorio | Por cuenta | Cada repositorio quita sus escuchas y vacía su estado al cambiar el uid | Excluida (dominio `database` completo) |
| Perfiles y fotos de amigos y solicitudes | Mapas en memoria de `AmigosRepository` | Por cuenta | Se vacían. Las cargas que terminan después del cambio se ignoran | No aplica |
| Foto de la cámara para el avatar | `cacheDir/fotos/avatar_camara.jpg` | De quien la hizo | Se borra al cerrar sesión desde Perfil | La caché nunca se copia |
| Precios, gráficas y subnets | Room `mercado.db` | Del dispositivo (datos públicos) | Se conserva: no hay nada personal | Excluida |
| Modo oscuro, tema, ocultar importes, ver peso | SharedPreferences `preferencias_monera` | Del dispositivo | Se conserva | Incluida |
| Uso de datos móviles para el mercado | SharedPreferences `red_mercado` | Del dispositivo | Se conserva | Incluida |
| Ya se preguntó por el permiso de avisos | SharedPreferences `avisos` | Del dispositivo | Se conserva | Incluida |
| Token de avisos (FCM) | Firestore `usuarios/{uid}/dispositivos` | Por cuenta | Se borra al cerrar sesión (`DispositivosRepository.olvidar`) | No aplica |

## Pruebas

- `SesionResumenesTest` (JVM): dos cuentas ficticias, respuesta tardía, historial sin dueño y modo sin red.
- Lo que depende de Firestore (vaciado de `AmigosRepository` y repositorios con escucha) no tiene prueba automática todavía. Necesita el emulador de Firestore desde una prueba instrumentada.

## Pendiente

- **Prueba instrumentada** de cambio de cuenta, reinicio del proceso y restauración, en un emulador Android y con el emulador de Firestore.
- **Vaciar la copia local de Firestore al cerrar sesión** (`clearPersistence`). Hoy la siguiente cuenta no puede leerla porque cada repositorio consulta solo su propio uid, pero los datos siguen en el disco hasta que Firestore los sustituye.
- La preferencia «ocultar importes» es del dispositivo. Si se quiere que cada cuenta tenga la suya, se decide en A3, el modo discreto.
