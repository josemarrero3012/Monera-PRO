# Web de Monera

La página de presentación de Monera. Es HTML, CSS y JavaScript sin dependencias ni compilación: lo que hay en
`public/` es lo que se publica. No usa cookies ni analítica y no pide nada a otros servidores.

## Verla en local

Desde la raíz del repositorio, con Python 3 y Node 22 o posterior para las pruebas.

```sh
python3 -m http.server 8765 --bind 127.0.0.1 --directory web/public
# En otra terminal
cd web
npm test
```

Abre [la portada](http://127.0.0.1:8765/) o entra directamente en [la cartera](http://127.0.0.1:8765/#cartera).
La demo funciona sin cuenta. Los importes, precios y operaciones son inventados y solo viven en memoria.
La compra se limita a cinco criptomonedas de ejemplo. No ejecuta operaciones reales ni ofrece consejos de inversión.

## El recorrido

La portada conserva su vídeo y termina en seis tarjetas. En móvil se pasan con el dedo y en ordenador con el
trackpad o las flechas. Cada destino sustituye la vista anterior. «Explorar» vuelve al selector desde cualquier
pantalla. En móvil la barra superior deja espacio para manejar la demo con el pulgar. En escritorio los controles
externos actúan sobre la misma cartera del teléfono.

| Enlace | Qué probar |
| --- | --- |
| `#explorar` | Pasar las tarjetas, abrir una y volver con Atrás |
| `#cartera`, `#desglose`, `#compra`, `#historial` | Añadir una compra y comparar el saldo con la ganancia |
| `#anio`, `#rentabilidad` | Elegir un mes, aportar 500 € o cambiar el día de una aportación |
| `#mercado-demo`, `#cripto/bitcoin`, `#earn` | Filtrar, seguir una moneda o ver la parte en Earn |
| `#avisos`, `#alerta/ethereum` | Crear una alerta simulada y cruzar el umbral con el deslizador |
| `#resumen`, `#perfil-demo`, `#amigos`, `#privacidad` | Cambiar de semana o decidir qué compartir |
| `#monedas`, `#cripto-bitcoin`, `#temas` | Buscar en el catálogo, cambiar de tema y probar el modo oscuro |
| `#proyecto`, `#caras` | Ver cómo se hizo y lanzar la moneda |

El fragmento identifica la vista, no comparte la cartera ni el tema. Recargar restaura Verano en claro.
Siguen funcionando `#dentro`, `#perfil` y `#movil-avisos`. Los fragmentos desconocidos abren la portada.

## Implementación y mantenimiento

- `public/js/rutas.js` resuelve los enlaces y define el destino siguiente. `recorrido.js` gestiona el historial,
  el foco, el desplazamiento y la carga por vista. Las demás secciones quedan ocultas con `hidden`.
- `css/recorrido.css` dentro de `public/` separa la demo a pantalla completa de la presentación de escritorio.
  `demo.js` comparte una barra entre Cartera, Mercado, Semana y Perfil. Las referencias son `ui/screens/`,
  `ui/components/BarraMonera.kt`, `Monedas.kt` y los temas de la app común.
- `cartera.js`, `datos.js`, `calculos.js`, `motor.js` y `resumen.js` comparten las operaciones y el cálculo de
  la rentabilidad. `avisos.js` y `marcha.js` simulan los avisos localmente, sin permisos del sistema.
- `pila.js` reutiliza las dos imágenes de la app. Para el año, `anio.js`, `pilas.js`, `fisica.js` y
  `materiales.js` dibujan doce pilas en WebGL2 o seis en móvil. Las cifras se pueden consultar sin WebGL.
- `herramientas/preparar_recursos.py` actualiza fuentes, catálogo, logos y piezas desde los recursos de la app.
  `npm test` comprueba también la correspondencia de pestañas, temas, imágenes, rutas y cálculos.

### Vídeo y tráfico

Una entrada directa a la demo deja el vídeo en una plantilla inerte. Solo al abrir la portada se monta el
reproductor original con la fuente que corresponda. Los MP4 pesan aproximadamente 5,65 MB en vertical y 8,60 MB
en horizontal. Son el coste principal de una visita sin caché. Los dos WebP de la pila suman unos 20 kB.
Con 10 GB mensuales en Hosting conviene comprobar en la pestaña Red una visita nueva y otra con caché antes de publicar.

El vídeo conserva tomas de la interfaz anterior. Para una futura grabación hay que adaptar `video/pantallas.cjs`
a las rutas de la demo antes de seguir `video/guion.md`. El vídeo y las monedas laterales se mantienen en
`public/video/` y `public/img/vuelo/`. `video.js` y `pulso.js` controlan la portada.

### Comprobación manual

- Abrir directamente Semana, Mercado y Perfil y pulsar «+». Usar Atrás, Adelante y Escape, también dentro de las hojas.
- Recorrer el menú, el buscador y los controles con teclado. Revisar el foco y los anuncios con lector de pantalla.
- Comprobar 320 × 568, 390 × 664, 390 × 844, paisaje y 1512 × 850. Rotar con el año visible y oculto.
- Repetir en Safari y Chrome, con movimiento reducido y con el modo oscuro del selector de temas.

### Si tocas las monedas

Tres reglas evitan que la entrada se vea a tirones:

1. Una moneda no se dibuja hasta que le toca salir. Nada espera flotando a la vista.
2. El reloj de la animación empieza después del primer dibujo, cuando la gráfica ya ha compilado todo (`lista`), y
   nunca avanza más de 1/30 s por cuadro.
3. Caen cuando la escena se ve entera y sigue así un instante, no cuando asoma. Pasar de largo no las gasta.

## La app web, en `/app/`

La web de presentación y la app se publican juntas en el mismo sitio. Para probar los accesos en local hay que tener la app compilada en `public/app/`. Consulta [la guía de la app web](../docs/app-web.md).

- `app/#registro`: «Comienza ya» y «Regístrate».
- `app/#entrar`: «Inicia sesión».
- `app/`: la app sin más. Con la sesión iniciada, las tres abren la Cartera.

`sh web/herramientas/juntar.sh` compila la app y la copia en `public/app/`, que git ignora. En `firebase.json`, `/app/**`
tiene su propia política de seguridad: deja ejecutar WebAssembly y conectar solo con Firebase, Google y las fuentes de
precios. Si la app consulta un sitio nuevo, añádelo ahí o el navegador lo cortará.

## Publicarla

Está en https://tumonera.web.app, un sitio de Firebase Hosting dentro del proyecto `monera-pro-ac77c`:

```sh
sh web/herramientas/juntar.sh
cd web
firebase apps:sdkconfig WEB <id de la app web>        # guarda el JSON en public/app/firebase-config.json
firebase hosting:channel:deploy prueba --expires 7d   # dirección temporal para revisarla
firebase deploy --only hosting
```

`firebase-config.json` lleva los identificadores públicos de la app web, que no son secretos, y git lo ignora.

Después, prueba a entrar con correo y con Google. Google abre una ventana de `monera-pro-ac77c.firebaseapp.com`, y el
dominio desde el que se entra tiene que estar en los autorizados de Authentication. Los que no son del sitio principal,
como este o el de una dirección temporal, hay que añadirlos a mano.

Si se usa otro dominio, cambia las direcciones absolutas de `<head>` en `public/index.html`.
