# El viaje de una moneda

Vídeo de 51 segundos, con sonido y en bucle, para la portada de Monera, a 60 imágenes por segundo. Se rueda a 2560 × 1440 y,
para el móvil, en un montaje vertical de 1440 × 1800. Es la segunda versión; la primera, con todo lo necesario para rodarla o
volver a ponerla, está en `v1/`.

**Idea.** Una sola moneda, con lo puesto por una cara y lo ganado por la otra, lleva de una función a la siguiente. No hay
cortes: cada sección sale de la anterior y el último cuadro es otra vez el primero.

| Tiempo | Titular | Qué pasa | Cómo enlaza |
|---|---|---|---|
| 0,0 a 3,2 | Lo que aportas / Lo que ganas | La moneda llena el cuadro entre las palabras. Da media vuelta y, con la cara, cambia la palabra. | La moneda sale volando hacia atrás. |
| 3,2 a 7,3 | Monera lo separa | Llueven monedas y crecen siete pilas, azules abajo y naranjas arriba. La protagonista corona la más alta. | Una línea une lo más alto de cada pila. |
| 7,3 a 13,0 | Alertas de precio | La moneda rueda por la gráfica, cruza el límite y salta un aviso. | El aviso crece hasta ser el móvil. |
| 13,0 a 17,4 | Toda tu cartera en una pantalla. Con tus ganancias siempre a la vista | Las monedas de la app caen en su pila, la cámara se acerca y se toca «1 mes». | De «Nueva operación» sale la onda amarilla. |
| 17,4 a 23,0 | Registra tus operaciones. Con el precio de mercado ya incluido | «500 €», «Revisar compra», «Confirmar y guardar». La moneda entra por arriba, cae en el total y el total sube. | Se toca «Semana» y vuelve el azul. |
| 23,0 a 27,3 | Resumen semanal. Cuánto ha variado tu cartera y por qué | Las barras de la semana crecen y la app la resume en una frase. | La moneda sale del móvil con la noche detrás. |
| 27,3 a 32,0 | Sigue el mercado. Precio y evolución de cada criptomoneda | Los 43 logos salen de la moneda y giran a su alrededor. | Los logos vuelven a la moneda y ella trae el azul oscuro. |
| 32,0 a 36,8 | Comparte tu cartera sin mostrar importes | El perfil de una amiga. La moneda rueda sobre los euros y a su paso queda un porcentaje. | Del móvil sale la primera onda. |
| 36,8 a 41,1 | Personaliza la apariencia | Diez ondas: cada una viste a la vez la pantalla y el fondo. La última es el amarillo. | El móvil se estira. |
| 41,1 a 46,3 | También en el ordenador. Con la misma cuenta | El móvil se ensancha hasta ser la ventana del ordenador y la app se recoloca. El puntero recorre el año y ella dice cuánto había y cuánto se había ganado cada día. | La ventana cae y baja la moneda. |
| 46,3 a 49,0 | Monera. Lo que aportas y lo que ganas | La firma. | |
| 49,0 a 51,0 | Lo que aportas | La moneda crece girando y se para por la cara azul. | El último cuadro es el primero. |

## Qué cambia respecto a la primera

- Las pantallas son grabaciones de la app de hoy, con sus propias animaciones, y no fotos de la web. El móvil se dibuja en la
  escena, con su marco y su barra de estado, y la cámara se acerca a lo que importa.
- La compra dura más y enseña los cuatro toques de verdad. El resumen semanal y el ordenador son nuevos.
- Un tercio más de definición en cada lado, con diez bits de color en los navegadores que pueden.
- El principio, las pilas, la gráfica, los logos, el cierre y el bucle son los mismos.

## Reglas

- Azul es lo puesto y naranja lo ganado, como en toda la web. En el plano de los temas los colores son los de la app.
- Las pantallas salen de la app con datos inventados. Si la app cambia, hay que volver a grabarlas con `pantallas.cjs`.
- Los titulares siguen «La voz» de `web/README.md` y no dicen nada que caduque, como cuántas criptomonedas hay.
- Un titular por sección, quieto al menos un segundo y medio, y como mucho una línea de apoyo.
- Las monedas son las de la web: misma malla, mismos materiales y mismas fórmulas de caída (`public/js`).
- Cada cuadro sale de una fórmula del tiempo. Nada depende del cuadro anterior, así que el bucle es exacto.

## Sonido

`sonido.mjs` lo hace entero con fórmulas, música y efectos: no hay muestras ni licencias que respetar. Los segundos de cada
sección los lee de `escena.js`; los de los tres primeros planos, que llevan otro reloj, están escritos al principio del
fichero y hay que cambiarlos a mano si se mueven.

- Los efectos están en re mayor pentatónica y la música en si menor, que comparten notas: nada desafina caiga donde caiga.
- La música son 75 pulsos justos, y lo que suena al final sigue en el principio. Gana fuerza cuando aparece la app y se calma
  en «Comparte tu cartera» y en el cierre.
- `node video/sonido.mjs <carpeta>` deja `sonido.wav` y `efectos.wav`, sin música. `rodar.cjs montar` lo llama y lo añade.
- En la web el vídeo empieza en silencio, porque los navegadores suelen bloquear el sonido hasta que alguien pulsa algo.

## Volver a hacerlo

Hacen falta Playwright, ffmpeg con x264 y x265, la app web compilada con un `firebase-config.json` que lleve
`"emulador": true` y los emuladores de Auth y Firestore en marcha con el proyecto `demo-monera` (ver `docs/app-web.md`).
Desde `web/`:

```
APP=<carpeta compilada> node video/pantallas.cjs   # graba la app en video/pantallas
node video/rodar.cjs cuadros 0 3060                # deja los cuadros en video/cuadros/horizontal-2
node video/rodar.cjs montar                        # crea los dos vídeos y la imagen fija en public/video
```

Con `vertical` delante de la orden se hace el montaje del móvil: `node video/rodar.cjs vertical cuadros 0 3060`. Se puede
repartir en varios procesos dando a cada uno un trozo.

`node video/rodar.cjs prueba 1.5 6.2` saca solo esos segundos, para mirar un cambio.

| Fichero en `public/video` | Para quién |
|---|---|
| `monera-sonido-2k.mp4`, `monera-vertical-sonido-2k.mp4` | HEVC de 10 bits: iPhone, Mac y casi cualquier equipo reciente |
| `monera-sonido.mp4`, `monera-vertical-sonido.mp4` | H.264 a 1080: los demás |

El navegador coge el primero que entiende y solo baja ese. El servidor deja guardar los vídeos una semana, así que un vídeo
nuevo necesita un nombre nuevo.
