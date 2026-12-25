# El viaje de una moneda

Vídeo de 45 segundos, sin sonido y en bucle, para la web de Monera. 1920 × 1080 a 60 imágenes por segundo, y un montaje
vertical de 1080 × 1350 para el móvil.

**Idea.** Una sola moneda, con lo puesto por una cara y lo ganado por la otra, lleva de una función a la siguiente. No hay
cortes: cada sección sale de la anterior y el último cuadro es otra vez el primero.

| Tiempo | Titular | Qué pasa | Cómo enlaza |
|---|---|---|---|
| 0,0 a 3,2 | Lo que aportas / Lo que ganas | La moneda llena el cuadro entre las palabras. Da media vuelta y, con la cara, cambia la palabra. | La moneda sale volando hacia atrás. |
| 3,2 a 7,3 | Aportaciones y ganancias | Llueven monedas y crecen siete pilas, azules abajo y naranjas arriba. La protagonista corona la más alta. | Una línea une lo más alto de cada pila. |
| 7,3 a 13,0 | Alertas de precio | La moneda rueda por la gráfica, cruza el límite y salta un aviso. | El aviso crece hasta ser el móvil. |
| 13,0 a 17,7 | El valor de tu cartera | La Cartera en «7 días», con pérdidas. Un toque en «1 mes» y otro en «1 año»: aparece lo ganado, en naranja. | Del botón «+» sale la onda amarilla. |
| 17,7 a 22,8 | Registra tus operaciones | El formulario de verdad: 500 €, «Revisar», «Confirmar y guardar». La moneda cae en el total y el total sube. | La moneda vuelve a salir del total, con la noche detrás. |
| 22,8 a 27,5 | Sigue tus criptomonedas | Los 43 logos salen de la moneda y giran a su alrededor. | Los logos vuelven a la moneda y ella trae el azul. |
| 27,5 a 32,3 | Comparte tu cartera sin mostrar importes | El perfil de una amiga. La moneda rueda sobre los euros y a su paso queda un porcentaje. | Del móvil sale la primera onda. |
| 32,3 a 36,2 | Personaliza la apariencia | Nueve ondas: cada una viste a la vez la pantalla y el fondo. La última es el amarillo. | El móvil se ensancha. |
| 36,2 a 40,1 | Disponible en móvil y web | El móvil se convierte en la ventana del navegador y la gráfica pasa del mes al año. | La ventana cae y baja la moneda. |
| 40,1 a 42,8 | Monera. Lo que aportas y lo que ganas | La firma. | |
| 42,8 a 44,8 | Lo que aportas | La moneda crece girando y se para por la cara azul. | El último cuadro es el primero. |

El vídeo anterior, de 40 segundos y con la interfaz de antes, está entero en `original/`.

## Reglas

- Azul es lo puesto y naranja lo ganado, como en toda la web. En el plano de los temas los colores son los de la app.
- Las pantallas son las de la app: su interfaz (`:ui`) compilada para el navegador, con la cartera inventada de la web. Si la
  app cambia, se compila otra vez el plató (`estudio/`) y se sacan de nuevo con `pantallas.cjs`.
- Un titular por sección, quieto al menos dos segundos, y como mucho una línea de apoyo. El titular nombra la función: sin
  juegos de palabras ni recuentos de criptos o temas, que cambian.
- Las monedas son las de la web: misma malla, mismos materiales y mismas fórmulas de caída (`public/js`).
- Cada cuadro sale de una fórmula del tiempo. Nada depende del cuadro anterior, así que el bucle es exacto.

## Volver a hacerlo

En un Mac con Xcode y Playwright, desde `web/`. Si Playwright no está en el proyecto, `PLAYWRIGHT` dice dónde.

```
sh video/estudio/preparar.sh /ruta/a/una/carpeta/vacía   # compila la app con datos inventados, en una copia
node video/pantallas.cjs /ruta/…/productionExecutable    # saca las pantallas a video/pantallas
node video/rodar.cjs cuadros 0 2688                      # deja los cuadros en video/cuadros/horizontal
node video/rodar.cjs montar                              # crea los dos vídeos y la imagen fija en public/video
```

Con `vertical` delante de la orden se hace el montaje del móvil: `node video/rodar.cjs vertical cuadros 0 2688`. Se puede
repartir en varios procesos dando a cada uno un trozo.

Salen dos archivos por formato: HEVC, que ven casi todos los navegadores de hoy y con el mismo peso es más nítido, y H.264
para los demás.

`node video/rodar.cjs prueba 1.5 6.2` saca solo esos segundos, para mirar un cambio.
