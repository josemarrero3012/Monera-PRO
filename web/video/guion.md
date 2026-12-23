# El viaje de una moneda

Vídeo de 12 segundos, sin sonido y en bucle, para la web de Monera. 1920 × 1080 a 60 imágenes por segundo,
y un montaje vertical de 1080 × 1350 para el móvil.

**Idea.** Una sola moneda, con lo puesto por una cara y lo ganado por la otra, recorre todo lo que hace la app. No hay
cortes: cada plano se convierte en el siguiente y el último es otra vez el primero.

| Tiempo | Plano | Qué pasa | Qué cuenta | Cómo enlaza |
|---|---|---|---|---|
| 0,0 a 2,0 | Las dos caras | La moneda llena el cuadro. Está quieta medio segundo y da media vuelta: la cara azul pasa a ser naranja. | Lo que pones y lo que ganas son cosas distintas. | La moneda sale volando hacia atrás y la cámara baja. |
| 2,0 a 4,4 | Las pilas | Llueven monedas y crecen siete pilas, azules abajo y naranjas arriba. La protagonista cae la última y corona la más alta. | Un año de compras. | Una línea une lo más alto de cada pila. |
| 4,4 a 7,0 | La curva | La línea es la gráfica de la cartera. La moneda se pone de canto y rueda por ella mientras la cámara la sigue y el fondo pasa de amarillo a azul. | La evolución de la cartera. | La curva sube hacia una línea de puntos. |
| 7,0 a 8,7 | El aviso | Al cruzar el límite salta un aviso, con dos ondas. | Monera avisa aunque no estés mirando. | Las ondas crecen hasta llenar el cuadro. |
| 8,7 a 10,8 | Los temas | Cada onda trae el color de un tema, y con cada una sale despedida una moneda de ese color. | La app se viste como quieras. | La última onda es el amarillo del principio. |
| 10,8 a 12,0 | Vuelta al principio | La moneda crece girando y se para por la cara azul. | | El último cuadro es el primero. |

## Reglas

- Azul es lo puesto y naranja lo ganado, como en toda la web. En el plano de los temas los colores son los de la app.
- El único texto es el del aviso, que está quieto más de un segundo.
- Las monedas son las de la web: misma malla, mismos materiales y mismas fórmulas de caída (`public/js`).
- Cada cuadro sale de una fórmula del tiempo. Nada depende del cuadro anterior, así que el bucle es exacto.

## Volver a hacerlo

Con Playwright y ffmpeg instalados, desde `web/`:

```
node video/rodar.cjs cuadros 0 720   # deja los cuadros en video/cuadros/horizontal
node video/rodar.cjs montar          # crea el vídeo y la imagen fija en public/video
```

Con `vertical` delante de la orden se hace el montaje del móvil: `node video/rodar.cjs vertical cuadros 0 720`.

`node video/rodar.cjs prueba 1.5 6.2` saca solo esos segundos, para mirar un cambio.
