# Fase 1 · Caché de mercado en Monera

## Qué cambia para el usuario

Al volver a abrir Monera se recuperan los precios ya consultados. Si han caducado se muestran con su hora de descarga mientras llega la respuesta. Sin conexión se conserva esa fecha. Una primera apertura sin datos no inventa cotizaciones. Las gráficas largas solo están disponibles si se han pedido antes.

En **Ajustes → Datos de mercado** se puede consultar el volumen de los datos guardados y la fecha del último listado de monedas. El tamaño suma los bytes de los JSON y excluye índices y espacio libre de SQLite. Al confirmar el borrado se vacía Room. Las pantallas pueden conservar valores en memoria hasta su siguiente consulta. Las consultas nuevas vuelven a llenar la caché.

El interruptor permite datos móviles por defecto. Desactivarlo limita las consultas nuevas de CoinGecko, Bittensor, Frankfurter y DefiLlama a redes sin medición y sin transporte móvil. Puede bloquear también una wifi marcada como medida. Firebase, imágenes y otras conexiones mantienen sus políticas. Mientras la aplicación está visible, Android notifica los cambios de red. Monera vuelve a consultar el mercado, Earn y la gráfica visible al recuperar la conexión, sin esperar al siguiente intervalo de sondeo.

## Recuperación de conexión

- `RedMercado.cambios()` registra un observador de la red predeterminada. Se comparan la red activa, su validación por Android y las restricciones del usuario. Los cambios de intensidad de señal se ignoran. Al salir del primer plano se libera el observador. Si Android impide el registro queda activo el sondeo periódico mientras la aplicación está visible.
- `MainActivity` reinicia los trabajos al cambiar la red, la preferencia móvil o al pulsar **Reintentar**. La caché sigue respetando su vigencia. Si la copia es reciente, recuperar la conexión puede quitar el aviso sin descargar precios nuevos. El botón respeta el bloqueo de redes de uso medido.
- `mensajeMercado` distingue el bloqueo local de los errores DNS, esperas agotadas, respuestas HTTP y datos inválidos. Con copia, el aviso conserva la fecha de los precios. Sin copia, Cartera indica que el importe se calcula con las operaciones. El buscador conserva su propio botón si está vacío.
- `LocalRecarga` comunica el cambio a las gráficas. Sus consultas se cancelan al cambiar de periodo o abandonar la pantalla. Si solo falla el histórico, se puede reintentar desde la gráfica. El reintento general también actualiza el histórico visible.
- Para probar la recuperación, dejar Cartera en primer plano, activar el modo avión con la wifi apagada y comprobar que aparece un único aviso. Desactivar el modo avión sin tocar el botón y verificar que el aviso se retira al recuperar una red permitida.

## Guía de mantenimiento

- `MoneraApplication` comparte una instancia de Room 2.8.5 con KSP, base `mercado.db` versión 1. Se excluye de las copias de seguridad. Las claves y los precios públicos son comunes a las cuentas del dispositivo. No almacenar aquí perfiles, credenciales, carteras ni operaciones.
- `data/remote/CacheMercado.kt` contiene la entidad, el DAO, la política de red y la lectura en segundo plano. Cada fila guarda clave, fecha de descarga en milisegundos y JSON. Si cambia un formato incompatible, versionar su clave o migrar la base. No aplicar migraciones destructivas a las bases de Firebase.
- `MercadoRepository` y `SubnetRepository` validan respuestas antes de sustituir la copia. Las consultas concurrentes se serializan por grupos de claves y reutilizan el resultado válido. Las gráficas se descargan de una en una. Un fallo de E/S o HTTP 5xx admite un reintento tras 1,5 segundos. Un HTTP 429 no provoca reintento inmediato.
- `MercadoViewModel` y `EarnViewModel` exponen los datos a Compose. `MainActivity` limita el sondeo periódico al estado STARTED o superior. Con posiciones en cartera, la publicación automática de estadísticas en Amigos espera a tener precios sin aviso. Firestore sigue gestionando los datos de las cuentas.
- `AjustesScreen` observa el tamaño con un flujo de Room. El borrado invalida las escrituras de consultas iniciadas antes de vaciar la base. La preferencia de red se guarda aparte en `red_mercado`.

| Datos | Vigencia antes de volver a consultar |
| --- | --- |
| Mercado en euros y serie de siete días | 1 minuto |
| Subnets y precio alpha en TAO | 3 minutos |
| Gráfica de 30 días | 30 minutos |
| Gráficas de 1 y 5 años, tipos de cambio | 6 horas |
| Precio diario en UTC | 1 minuto para hoy y hasta 365 días para fechas pasadas |

La vigencia se comprueba al solicitar el dato. Las entradas de 365 días o más dejan de usarse. La primera escritura de cada proceso y las siguientes separadas por al menos 24 horas purgan los registros antiguos. No hay un servicio de mantenimiento en segundo plano.

## Divisa e históricos largos

El precio puntual de CoinGecko y su histórico market_chart ya se piden en EUR. En las comprobaciones del listado, sparkline_in_7d contenía los mismos importes en USD al solicitar EUR y USD. Las filas mercado y subnets de Room conservan la serie original en USD. Ambos repositorios la convierten **una sola vez al leer**, también para instalaciones anteriores. No volver a convertir las gráficas largas.

- `HistoricosEur.kt` consulta los cambios diarios USD/EUR de [Frankfurter](https://frankfurter.dev/v1/). Aplica la última publicación de cada fecha UTC con un margen máximo de siete días. La serie semanal usa horas aproximadas porque el listado no entrega marcas de tiempo. Sin cambio utilizable se omite la serie corta y se conserva la cotización puntual.
- Para cinco años se solicitan 262 muestras semanales por identificador CoinGecko a [DefiLlama](https://coins.llama.fi/chart/coingecko:bitcoin?span=262&period=7d). También se usa esta fuente para 30 y 365 días ante HTTP 401, 403 o 429 de CoinGecko. El proveedor recibe el identificador público del activo y el intervalo. Las cantidades y operaciones se calculan localmente.
- La ventana de cinco años se calcula restando cinco años de calendario en UTC. El valor 1827 identifica la consulta en caché. Los gráficos sitúan cada muestra por fecha. La cartera se acota por primera operación y cobertura disponible. Desde la [fase 2](../fase-2/README.md) las subnets limitan el intervalo disponible cuando falta el histórico. El precio actual ya no sustituye al pasado.
- Para ejecutar también la prueba opcional con Bitcoin real, añadir `-Pandroid.testInstrumentationRunnerArguments.redReal=true` al comando de Gradle. Requiere Internet y disponibilidad de los tres servicios.

## Verificación

Con el SDK de Android, el proyecto Firebase configurado y un emulador de pruebas conectado, ejecutar desde PowerShell en la raíz del proyecto.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:connectedDebugAndroidTest
```

`ErroresMercadoTest` comprueba la clasificación de errores. `CapturasRedisenoTest` comprueba que Cartera solo anuncia una vez la desconexión y responde al reintento. `CacheMercadoTest` usa bases temporales y, por defecto, una red simulada. Cubre reapertura sin red, vigencia de gráficas, concurrencia, purga, restricciones de red, reintento y borrado durante una descarga.

Para verificar el recorrido completo en un dispositivo, abrir Cartera y una gráfica mensual con conexión. Cerrar el proceso, activar el modo avión y volver a abrir la app con la sesión iniciada. Comprobar la fecha de la copia, recuperar la conexión y regresar a la aplicación. En Ajustes, cancelar primero el borrado y después confirmarlo. Verificar que se conserva la cartera. Repetir en una red medida con el interruptor desactivado.
