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

Debajo de la portada va `#que-es`: «Toda tu cartera cripto, en un solo lugar», donde las criptomonedas sueltas se reúnen en la moneda de Monera.
Después, `#contado`: cuatro partes seguidas (registrar, valor y ganancias, rentabilidad y alertas) que se leen al bajar, cada una con un
enlace opcional a su demostración. Sigue el vídeo (`#cine`), que da paso a lo demás: `#explorar`, `#confianza` (Monera no toca tus
criptomonedas), `#sobre-mi` (quién la hace; foto en `img/jose-manuel-*.webp`) y `#cierre`. Todo lo que lleva `data-casa` solo sale en la portada. «Cómo funciona» (`#que-es`) baja a `#contado`.

Después vienen trece capítulos, en este orden. La barra de abajo (arriba en el móvil) enseña por dónde se va. En el móvil
también se pasa de uno a otro con el dedo.

| Capítulo | Lo que se entiende al salir | Cómo se cuenta |
| --- | --- | --- |
| `#apuntar` | Cómo se registra una operación | Una compra de 500 € se hace sola en la pantalla de la app |
| `#anio` | Lo puesto y lo ganado son dos cosas | Un año de monedas azules y naranjas que caen mes a mes |
| `#rentabilidad` | La rentabilidad no cuenta lo que se aporta | El +56 % del saldo se tacha y queda el +5,29 % |
| `#cartera` | Todo está en una pantalla | Un recuadro recorre la pantalla mientras la frase dice qué es |
| `#avisos` | Se elige un precio y Monera avisa | El mercado baja, cruza un límite y llega el aviso |
| `#resumen` | Cuánto ha variado la cartera y por qué | La semana en una frase y las doce últimas en barras |
| `#amigos` | Se comparte sin mostrar importes | El perfil de una amiga pasa por sus tres niveles |
| `#privacidad` | Los datos están bajo control de su dueño | Tres gestos: el ojo, la IA y el candado |
| `#ordenador` | Es la misma cuenta, con más sitio | La cámara recorre la app de verdad, día a día, y al final llega el móvil |
| `#monedas` | Qué criptomonedas hay disponibles | El catálogo entero |
| `#temas` | La apariencia se puede personalizar | Tres temas visten la página y vuelve el de antes |
| `#caras` | Se empieza con una compra | La moneda se lanza |
| `#proyecto` | Un código para Android, iPhone y web | Cambia una línea y llega a los tres |

`#explorar` cierra la página: seis tarjetas con lo que no se ha contado antes, cada una con su función en pequeño. Desde las pantallas de la app se abren además
`#mercado-demo`, `#cripto/bitcoin`, `#historial`, `#earn` y `#perfil-demo`. `#compra/ethereum` abre el formulario con esa
moneda y `#alerta/ethereum`, la hoja de una alerta.

El fragmento identifica la vista, no comparte la cartera ni el tema. Recargar restaura Verano en claro.
Siguen funcionando `#dentro`, `#perfil` y `#movil-avisos`. Los fragmentos desconocidos abren la portada.

### La voz

Monera es una app para gestionar criptomonedas, no un juego. Los textos dicen qué se puede hacer con ella:

- Se habla de tú, en frases directas y completas. El titular dice qué ofrece la sección y el apoyo añade un dato.
- Sin bromas, sin tono infantil y sin eslóganes de fórmula («Una compra, cuatro toques»).
- Sin nada que caduque: ni cuántas criptomonedas hay, porque se añadirán más, ni la moneda en la que se ve la cartera, que se podrá elegir.
- Nada de promesas: Monera no hace ganar dinero, dice cuánto se ha ganado.

## Implementación y mantenimiento

- `public/js/rutas.js` resuelve los enlaces y define el destino siguiente. `recorrido.js` gestiona el historial,
  el foco, el desplazamiento y la carga por vista. Las demás secciones quedan ocultas con `hidden`. La vista nueva se abre
  en redondo desde lo que se ha pulsado (View Transitions) y, si el navegador no sabe, entra deslizándose.
- `escenas.js` narra: `narrar(seccion, { al, momentos })` recorre los momentos de una sección y marca su frase en `.pasos`.
  Se corta al tocar la pantalla, cada frase vuelve a su momento al pulsarla y con «reducir movimiento» se ve el final.
  La usan `apuntar.js`, `porcentaje.js`, `visita.js` (la Cartera), `ordenador.js` y, sin frases, amigos y temas en `secciones.js`.
- `portada.js` mueve la portada con el ratón y `criptos.js` dibuja las criptomonedas en 3D (WebGL2) en dos lienzos, uno detrás del
  teléfono y otro delante. Su sitio está en `GRANDE` y `CHICO`, en altos de teléfono, y los símbolos en `img/criptos.webp`, que
  hace `herramientas/criptos.cjs`. Solo se dibujan mientras se ven; con «reducir movimiento» quedan quietas y sin WebGL, no salen.
- `lugar.js` lleva `#que-es` y `#contado`: las criptomonedas entran una a una en el hueco de la frase (`crearReunion`, en
  `criptos.js`) y sale la de Monera (`crearPilas(lienzo, { deFrente: true })`). Al pulsarla se repite y cambia de cara.
  Después van cuatro partes seguidas (`.parte`), sin nada que abrir: registrar, valor y
  ganancias, rentabilidad y alertas. Cada una lleva su suelo en `data-suelo` y un gráfico (`.lamina` con trozos ampliados
  de la app, o `.suma`) que se monta una vez al llegar. Los estilos están en `css/contado.css`; los de `#ordenador`, en `css/lugar.css`.
- `#explorar`, al final, solo lleva accesos a lo que las cuatro partes no han contado. En su propia vista, «Más funciones», enseña además los accesos `.solo-indice` a las principales.
- `iconos.js` tiene el dibujo de cada tema, el mismo que `ui/components/IconosTema.kt` en la app. Si cambia uno, cambia el otro.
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
| Apaisada | `monera-sonido-2k.mp4`, 2560 × 1440, 9,9 MB | `monera-sonido.mp4`, 1920 × 1080, 12,3 MB | `monera.jpg` |
| Vertical | `monera-vertical-sonido-2k.mp4`, 1440 × 1800, 8,3 MB | `monera-vertical-sonido.mp4`, 1080 × 1350, 9,1 MB | `monera-vertical.jpg` |

El vídeo es el coste principal de una visita sin caché. Con 10 GB mensuales en Hosting conviene comprobar en la pestaña
Red una visita nueva y otra con caché antes de publicar. Los vídeos se guardan una semana en la caché del navegador:
**un vídeo distinto necesita un nombre distinto**, o quien ya haya venido seguirá viendo el anterior.

El vídeo empieza en silencio. «Activar sonido» lo lleva al principio la primera vez; al salir de la portada o cambiar de
pestaña, se para. El sonido se hace con `video/sonido.mjs`.

Las pantallas del vídeo son grabaciones de la app web real, cuadro a cuadro y con datos inventados. Si la app cambia,
[`video/guion.md`](video/guion.md) explica cómo volver a grabarlas y rodar. La versión anterior del vídeo está entera
en `video/v1/`: ficheros finales, pantallas y código. Para volver a ella basta con copiar sus cuatro ficheros a
`public/video/` y cambiar los nombres en `index.html`.

### Comprobación manual

- Entrar por la portada sin tocar nada: las criptomonedas se reúnen en la frase y se repite al pulsar la moneda; al bajar, cada parte monta su gráfico y tiñe el suelo.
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
