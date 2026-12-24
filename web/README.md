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

Quien no conoce Monera tiene que entenderla sin tocar nada. Cada capítulo se cuenta solo al llegar, con movimiento, y quien
quiera puede tomar el mando en cualquier momento.

Debajo de la portada está la historia, `#que-es`: cinco planos que pasan solos y explican la idea entera con las mismas
monedas. Compras sueltas, un saldo que las mezcla, lo puesto separado de lo ganado, una compra más y quién toca el dinero.
Se puede parar, ir y volver, y en el móvil se pasa como cualquier historia.

Después vienen trece capítulos, en este orden. La barra de abajo (arriba en el móvil) enseña por dónde se va. En el móvil
también se pasa de uno a otro con el dedo.

| Capítulo | Lo que se entiende al salir | Cómo se cuenta |
| --- | --- | --- |
| `#apuntar` | Se compra donde siempre y aquí se apunta | Una compra de 500 € se hace sola en la pantalla de la app |
| `#anio` | Lo puesto y lo ganado son dos cosas | Un año de monedas azules y naranjas que caen mes a mes |
| `#rentabilidad` | Meter dinero no es ganar | El +56 % del saldo se tacha y queda el +5,29 % |
| `#cartera` | Todo está en una pantalla | Un recuadro recorre la pantalla mientras la frase dice qué es |
| `#avisos` | No hace falta mirar el precio | El mercado baja, cruza un límite y llega el aviso |
| `#resumen` | Cada semana tiene explicación | La semana en una frase y las doce últimas en barras |
| `#amigos` | Se compara sin enseñar euros | El perfil de una amiga pasa por sus tres niveles |
| `#privacidad` | Los números son de quien los apunta | Tres gestos: el ojo, la IA y el candado |
| `#ordenador` | Es la misma cuenta, con más sitio | La cámara recorre la app de verdad, día a día, y al final llega el móvil |
| `#monedas` | Están las 43 | El catálogo entero |
| `#temas` | No parece una app de banco | Tres temas visten la página y vuelve el de antes |
| `#caras` | Se empieza con una compra | La moneda se lanza |
| `#proyecto` | Un código para Android, iPhone y web | Cambia una línea y llega a los tres |

`#explorar` es el índice: ocho tarjetas, cada una con su función en pequeño. Desde las pantallas de la app se abren además
`#mercado-demo`, `#cripto/bitcoin`, `#historial`, `#earn` y `#perfil-demo`. `#compra/ethereum` abre el formulario con esa
moneda y `#alerta/ethereum`, la hoja de una alerta.

El fragmento identifica la vista, no comparte la cartera ni el tema. Recargar restaura Verano en claro.
Siguen funcionando `#dentro`, `#perfil` y `#movil-avisos`. Los fragmentos desconocidos abren la portada.

### La voz

- Se habla de tú, en frases cortas y con palabras de la calle. Primero lo que pasa, luego cómo se llama.
- Cada texto hace algo que el dibujo no puede hacer. Si el dibujo ya lo dice, sobra.
- El humor es seco y va en los detalles («Ethereum te ha alegrado la semana. Solana ha hecho lo que ha podido»), nunca en
  un dato ni en un error.
- Nada de promesas: Monera no hace ganar dinero, dice cuánto se ha ganado.

## Implementación y mantenimiento

- `public/js/rutas.js` resuelve los enlaces y define el destino siguiente. `recorrido.js` gestiona el historial,
  el foco, el desplazamiento y la carga por vista. Las demás secciones quedan ocultas con `hidden`. La vista nueva se abre
  en redondo desde lo que se ha pulsado (View Transitions) y, si el navegador no sabe, entra deslizándose.
- `escenas.js` narra: `narrar(seccion, { al, momentos })` recorre los momentos de una sección y marca su frase en `.pasos`.
  Se corta al tocar la pantalla, cada frase vuelve a su momento al pulsarla y con «reducir movimiento» se ve el final.
  La usan `apuntar.js`, `porcentaje.js`, `visita.js` (la Cartera), `ordenador.js` y, sin frases, amigos y temas en `secciones.js`.
- `historia.js` cuenta `#que-es` con las pilas en WebGL2 de `pilas.js`, y saca las cifras de `relato.js`. Sus estilos y los
  de `#ordenador` están en `css/relato.css`.
- `ordenador.js` mueve la cámara sobre `img/app/ordenador-*.webp`, capturas de la app de verdad que hace
  `video/pantallas.cjs ordenador`. El globo de la gráfica se calcula con las mismas operaciones de ejemplo, así que dice lo
  mismo que el de la app. Si se repiten las capturas otro día, cambia `AHORA`.
- `css/escenas.css` dentro de `public/` lleva las escenas y las tarjetas del índice, y `css/recorrido.css` separa la demo a pantalla completa de la presentación de escritorio.
  `demo.js` comparte una barra entre Cartera, Mercado, Semana y Perfil. Las referencias son `ui/screens/`,
  `ui/components/BarraMonera.kt`, `Monedas.kt` y los temas de la app común.
- `cartera.js`, `datos.js`, `calculos.js`, `motor.js` y `resumen.js` comparten las operaciones y el cálculo de
  la rentabilidad. `avisos.js` y `marcha.js` simulan los avisos localmente, sin permisos del sistema.
- `pila.js` reutiliza las dos imágenes de la app. Para el año, `anio.js`, `pilas.js`, `fisica.js` y
  `materiales.js` dibujan doce pilas en WebGL2 o seis en móvil. Las cifras se pueden consultar sin WebGL.
- `herramientas/personajes.cjs` saca de la app los doce personajes del perfil (`img/personajes`).
- `herramientas/preparar_recursos.py` actualiza fuentes, catálogo, logos y piezas desde los recursos de la app.
  `npm test` comprueba también la correspondencia de pestañas, temas, imágenes, rutas y cálculos.

### Vídeo y tráfico

Una entrada directa a otra sección deja el vídeo en una plantilla inerte. Solo al abrir la portada se monta el
reproductor, y el navegador se queda con el primer fichero que sabe leer:

| Pantalla | HEVC de 10 bits | H.264 | Imagen de espera |
| --- | --- | --- | --- |
| Apaisada | `monera-2k.mp4`, 2560 × 1440, 8,7 MB | `monera.mp4`, 1920 × 1080, 11,1 MB | `monera.jpg` |
| Vertical | `monera-vertical-2k.mp4`, 1440 × 1800, 7,3 MB | `monera-vertical.mp4`, 1080 × 1350, 8,0 MB | `monera-vertical.jpg` |

El vídeo es el coste principal de una visita sin caché. Con 10 GB mensuales en Hosting conviene comprobar en la pestaña
Red una visita nueva y otra con caché antes de publicar. Los vídeos se guardan una semana en la caché del navegador:
**un vídeo distinto necesita un nombre distinto**, o quien ya haya venido seguirá viendo el anterior.

Las pantallas del vídeo son grabaciones de la app web real, cuadro a cuadro y con datos inventados. Si la app cambia,
[`video/guion.md`](video/guion.md) explica cómo volver a grabarlas y rodar. La versión anterior del vídeo está entera
en `video/v1/`: ficheros finales, pantallas y código. Para volver a ella basta con copiar sus cuatro ficheros a
`public/video/` y cambiar los nombres en `index.html`.

### Comprobación manual

- Entrar por la portada sin tocar nada: la historia «Qué es Monera» se cuenta sola al llegar a ella y se para al pulsar.
- Abrir directamente cada sección por su dirección. Usar Atrás, Adelante y Escape, también dentro de las hojas.
- Dejar que cada escena se cuente entera, interrumpirla a la mitad y volver a verla desde sus frases.
- Recorrer el menú, el buscador y los controles con teclado. Revisar el foco y los anuncios con lector de pantalla.
- Comprobar 320 × 568, 390 × 664, 390 × 844, 844 × 390, 820 × 1180, 1512 × 723 y 1920 × 1080.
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
