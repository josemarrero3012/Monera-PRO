# Monera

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

- **Mi perfil:** tarjeta de resumen con el reparto de las criptomonedas y estadísticas de las operaciones.
- **Mercado:** precios en euros de 25 criptomonedas, obtenidos de la API pública de CoinGecko.
- **Mis operaciones:** lista de compras y ventas agrupada por mes, con filtros para ver todas, solo compras o solo ventas.
- **Nueva operación:** formulario para elegir la criptomoneda, el importe en euros, el precio por unidad y la fecha. La app calcula las unidades.
- **Detalle:** cada operación se puede consultar y eliminar, con confirmación antes de borrar.

Admite 25 criptomonedas, entre ellas Bitcoin, Ethereum, Solana, XRP, Cardano, Monero y Bittensor (TAO), cada una con su icono oficial. Funciona en móvil y en tablet.

## Con qué está hecha

- **Kotlin** y **Jetpack Compose** con **Material 3**.
- **MVVM:** ViewModels con `StateFlow` y sus Factory.
- **Cloud Firestore** para guardar las operaciones de cada cuenta (usuarios/{uid}/operaciones), con copia local para usarlas sin conexión.
- **Retrofit** y **Gson** para leer los precios de CoinGecko.
- **Navigation Compose** para moverse entre pantallas con la barra inferior.

## Organización

```text
app/src/main/java/com/josemanuel/monera/
  data/          Modelo y repositorio de operaciones (Firestore)
  data/remote/   Servicio de CoinGecko y repositorio del mercado
  ui/navigation/ Rutas de la app
  ui/screens/    Perfil, Mercado, lista, formulario y detalle
  ui/theme/      Colores, tema y tipografía
  viewmodel/     ViewModels y sus Factory
capturas/        Capturas de la app antes y después del rediseño
docs/            Diario del desarrollo y del uso de la IA
propuesta_ui/    Propuesta del rediseño visual
```

## Probarla

1. Clona el repositorio y ábrelo con Android Studio.
2. Deja que Gradle sincronice el proyecto.
3. Ejecútala en un emulador o en un dispositivo con Android 7.0 (API 24) o superior.

La pantalla de Mercado necesita conexión a internet; el resto funciona sin ella.

## Desarrollo y uso de la IA

En [docs/Desarrollo_y_uso_de_IA_Monera.pdf](docs/Desarrollo_y_uso_de_IA_Monera.pdf) explico cómo construí la app, qué partes hice yo y en cuáles me apoyé en la IA. El prompt del rediseño visual está en [docs/prompt-rediseno.md](docs/prompt-rediseno.md).

## Autor

José Manuel López Marrero · [@josemarrero3012](https://github.com/josemarrero3012)
