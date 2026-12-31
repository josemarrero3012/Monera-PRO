# Monera

[![Verificación](https://github.com/josemarrero3012/Monera-PRO/actions/workflows/verificacion.yml/badge.svg)](https://github.com/josemarrero3012/Monera-PRO/actions/workflows/verificacion.yml)

[A0 · Verificación reproducible](docs/A0-verificacion.md)

[App web · Cómo está hecha y cómo probarla](docs/app-web.md)

[Guía técnica de la fase 2 · Motor financiero y precisión decimal](docs/fase-2/README.md)

[Guía técnica de la fase 1 · Caché local de precios y gráficas](docs/fase-1/README.md)

Estoy desarrollando **Monera**, una aplicación Android de criptomonedas, para PGL. Sirve para registrar las compras y ventas de criptomonedas que hace el usuario, ver su resumen en el perfil y consultar los precios del mercado.

Está hecha en Kotlin con Jetpack Compose y Material 3, siguiendo la arquitectura MVVM, con las operaciones guardadas en Cloud Firestore para que vayan con la cuenta del usuario.

<p>
  <img src="capturas/despues/05_perfil_con_datos.png" alt="Perfil con el resumen de las criptomonedas" width="240">
  <img src="capturas/despues/04_lista_con_datos.png" alt="Lista de operaciones agrupadas por mes" width="240">
  <img src="capturas/despues/03_formulario.png" alt="Formulario de nueva operación" width="240">
</p>

## Qué hace

- **Cartera:** lo que tienes, lo que has puesto y lo que has ganado. En la gráfica se elige cualquier tramo (arrastrando, con dos fechas o por su nombre) y se ve su cuenta, en total y por criptomoneda.
- **Mi perfil:** tarjeta de resumen con el reparto de las criptomonedas y estadísticas de las operaciones.
- **Mercado y detalle de cada cripto:** precios y gráficas de la API pública de CoinGecko, tu cuenta con esa criptomoneda y lo que ha dado cada operación.
- **Operaciones:** lista de compras y ventas agrupada por mes, con filtros para ver todas, solo compras o solo ventas.
- **Nueva operación:** formulario para elegir la criptomoneda, el importe en euros, el precio por unidad y la fecha. La app calcula las unidades.
- **Detalle:** cada operación se puede consultar y eliminar, con confirmación antes de borrar.
- **Staking:** lo que tienes en staking, también en subnets de Bittensor.
- **Amigos:** solicitudes, perfiles de amigos con los porcentajes que comparten y «¿Y si…?».
- **Alertas** de precio, cartera y staking con aviso aunque la app esté cerrada, **ajustes**, **privacidad** y **contacto**.

Admite 43 criptomonedas, entre ellas Bitcoin, Ethereum, Solana, XRP, Cardano, Monero y Bittensor (TAO), cada una con su icono oficial. Funciona en móvil y en tablet.

## Con qué está hecha

- **Kotlin** y **Jetpack Compose** con **Material 3**.
- **MVVM:** ViewModels con `StateFlow` y sus Factory.
- **Firebase Authentication** para la cuenta y **Cloud Firestore** para guardar las operaciones de cada cuenta (usuarios/{uid}/operaciones), con copia local para usarlas sin conexión.
- **Room** para la caché local de precios y gráficas.
- **Firebase Cloud Messaging** para los avisos.
- **Backend en Python** con Cloud Functions para revisar las alertas: ver [backend/README.md](backend/README.md).
- **Retrofit** y **Gson** para leer los precios de CoinGecko.
- **Navigation Compose** para moverse entre pantallas.

## Organización

```text
app/src/main/java/com/josemanuel/monera/
  data/          Modelo y repositorio de operaciones (Firestore)
  data/remote/   Servicio de CoinGecko, repositorio y caché del mercado
  data/{amigos,earn,alertas,contacto}/ Datos de cada función
  ui/navigation/ Rutas de la app
  ui/screens/    Inicio, Buscar, detalle de cripto, operaciones, Earn, Amigos, Alertas y Ajustes
  ui/theme/      Colores, tema y tipografía
  viewmodel/     ViewModels y sus Factory
web/             Página de presentación de Monera (ver web/README.md)
capturas/        Capturas de la app antes y después del rediseño
docs/            Diario del desarrollo y del uso de la IA
propuesta_ui/    Propuesta del rediseño visual
```

## Probarla

1. Clona el repositorio y ábrelo con Android Studio.
2. Pon tu `app/google-services.json` de Firebase, que no está en Git. Para solo compilar, sirve el ficticio de `.github/ci/google-services-ficticio.json`.
3. Deja que Gradle sincronice el proyecto.
4. Ejecútala en un emulador o en un dispositivo con Android 7.0 (API 24) o superior.

Los precios de mercado necesitan conexión a internet la primera vez; después se usan los guardados en caché y el resto funciona sin red.

Para pasar las mismas comprobaciones que el CI (pruebas de Android, del backend y de las reglas de Firestore), consulta [docs/A0-verificacion.md](docs/A0-verificacion.md).

## Desarrollo y uso de la IA

En [docs/Desarrollo_y_uso_de_IA_Monera.pdf](docs/Desarrollo_y_uso_de_IA_Monera.pdf) explico cómo construí la app, qué partes hice yo y en cuáles me apoyé en la IA. El prompt del rediseño visual está en [docs/prompt-rediseno.md](docs/prompt-rediseno.md).

## Autor

José Manuel López Marrero · [@josemarrero3012](https://github.com/josemarrero3012)
