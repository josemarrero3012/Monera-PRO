# El viaje de una moneda (primera versión)

> Copia del vídeo publicado hasta el 24 de diciembre de 2026 y de todo lo que hace falta para rodarlo otra vez. El actual está
> en `web/video`. Para volver a poner este en la portada: copia `moneda*.mp4` y `moneda*.jpg` a `public/video/` y, en
> `index.html` y en `.viaje` de `estilo.css`, cambia `monera` por `moneda` y quita las dos fuentes en HEVC.
>
> `pantallas.cjs` sacaba las pantallas de la web de entonces (commit `84dface`). No hace falta repetirlo: están en `pantallas/`.

Vídeo de 40 segundos, sin sonido y en bucle, para la web de Monera. 1920 × 1080 a 60 imágenes por segundo, y un montaje
vertical de 1080 × 1350 para el móvil.

**Idea.** Una sola moneda, con lo puesto por una cara y lo ganado por la otra, lleva de una función a la siguiente. No hay
cortes: cada sección sale de la anterior y el último cuadro es otra vez el primero.

| Tiempo | Titular | Qué pasa | Cómo enlaza |
|---|---|---|---|
| 0,0 a 3,2 | Lo que aportas / Lo que ganas | La moneda llena el cuadro entre las palabras. Da media vuelta y, con la cara, cambia la palabra. | La moneda sale volando hacia atrás. |
| 3,2 a 7,3 | Monera lo separa | Llueven monedas y crecen siete pilas, azules abajo y naranjas arriba. La protagonista corona la más alta. | Una línea une lo más alto de cada pila. |
| 7,3 a 13,0 | Te avisa aunque no estés mirando | La moneda rueda por la gráfica, cruza el límite y salta un aviso. | El aviso crece hasta ser el móvil. |
| 13,0 a 17,2 | Toda tu cartera, de un vistazo | La Cartera, con un toque en «1 mes» y otro en «7 días». | Del botón «Nueva operación» sale la onda amarilla. |
| 17,2 a 21,6 | Apunta una compra en segundos | Sube la hoja, se guarda una compra de 500 €, la moneda cae en el total y el total sube. | La moneda vuelve a salir del total, con la noche detrás. |
| 21,6 a 26,6 | 43 criptos | Los 43 logos salen de la moneda y giran a su alrededor. | Los logos vuelven a la moneda y ella trae el azul. |
| 26,6 a 31,4 | Compara ideas sin enseñar tu dinero | El perfil de un amigo. La moneda rueda sobre los euros y a su paso queda un porcentaje. | Del móvil sale la primera onda. |
| 31,4 a 35,7 | 18 temas para vestirla | Nueve ondas: cada una viste a la vez la pantalla y el fondo. La última es el amarillo. | El móvil cae y baja la moneda. |
| 35,7 a 38,4 | Monera. Lo que aportas y lo que ganas | La firma. | |
| 38,4 a 40,4 | Lo que aportas | La moneda crece girando y se para por la cara azul. | El último cuadro es el primero. |

## Reglas

- Azul es lo puesto y naranja lo ganado, como en toda la web. En el plano de los temas los colores son los de la app.
- Las pantallas son las de la web, con sus datos inventados. Si cambian, hay que volver a sacarlas con `pantallas.cjs`.
- Un titular por sección, quieto al menos dos segundos, y como mucho una línea de apoyo.
- Las monedas son las de la web: misma malla, mismos materiales y mismas fórmulas de caída (`public/js`).
- Cada cuadro sale de una fórmula del tiempo. Nada depende del cuadro anterior, así que el bucle es exacto.

## Volver a hacerlo

Con Playwright y ffmpeg instalados, desde `web/`:

```
node video/v1/pantallas.cjs             # saca de la web las pantallas del móvil
node video/v1/rodar.cjs cuadros 0 2424  # deja los cuadros en video/v1/cuadros/horizontal
node video/v1/rodar.cjs montar          # crea el vídeo y la imagen fija en video/v1
```

Con `vertical` delante de la orden se hace el montaje del móvil: `node video/v1/rodar.cjs vertical cuadros 0 2424`. Se puede
repartir en varios procesos dando a cada uno un trozo.

`node video/v1/rodar.cjs prueba 1.5 6.2` saca solo esos segundos, para mirar un cambio.
