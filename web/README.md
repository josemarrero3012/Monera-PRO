# Web de Monera

La página de presentación de Monera. Es HTML, CSS y JavaScript sin dependencias ni compilación: lo que hay en
`public/` es lo que se publica. No usa cookies ni analítica y no pide nada a otros servidores.

## Verla en local

```sh
python3 -m http.server 8000 --directory web/public
```

## Qué hay dentro

- `public/js/cartera.js`: la pantalla Cartera de la app, funcionando con datos de ejemplo (`datos.js`).
- `public/js/portada.js`: las cuentas de la portada, cinco pilas con el dinero puesto y lo ganado. Usa las operaciones
  de esa misma cartera, así que una compra nueva sale del botón y cae en la última pila.
- `public/js/pilas.js`: las monedas en 3D, con WebGL2. Decide cuándo y dónde se mueve cada una y solo pinta mientras
  algo se mueve. Si el navegador no puede, la página se queda con las cifras.
- `public/js/fisica.js`: cómo se mueven. Son fórmulas cerradas (parábolas, vuelcos y botes), no una simulación.
- `public/js/materiales.js`: cómo se ven. La malla, la luz y el metal.
- `public/js/separar.js`: la escena fija que separa lo ganado de lo puesto al bajar por la página.
- `public/js/caras.js`: el cierre, una moneda de dos caras que se lanza.
- `public/js/cabecera.js`: el suelo de la página y la cabecera. Cada parte dice su color con `data-suelo` (papel, campo, suelo o
  noche); al pasar del centro de la pantalla, `<html>` lo toma en `data-piso` y se tiñe todo a la vez. La cabecera no tiene
  fondo: son piezas sueltas sobre ese suelo. Una parte con `data-suelo` no debe llevar fondo propio, o se vería el borde.
- `public/js/ventanas.js`: el buscador y la ventana de descargar, que se abren desde la cabecera.
- `public/js/video.js` y `public/video/`: el vídeo del inicio, que asoma bajo el titular y en ordenador crece al bajar, apaisado y vertical para el móvil. Se hace con `video/`: el guion y cómo volver a
  rodarlo están en `video/guion.md`. No sigue al tema de la página, porque sus colores van grabados.
- `public/js/movimiento.js`: las demostraciones que se ven solas una vez (alertas y resumen). Se cortan al tocarlas y no
  salen con «reducir movimiento».
- `public/js/avisos.js`, `cripto.js` y `resumen.js`: las pantallas de alertas, detalle de una cripto y resumen semanal,
  con los textos de la app y las mismas operaciones de ejemplo. Si cambian esas pantallas, hay que cambiarlas aquí.
- `public/js/calculos.js`: la posición, las semanas de lunes a lunes y cuándo salta un aviso.
- `public/js/motor.js`: la misma cuenta que `MotorFinanciero.variacion`, de `:shared`.
- `public/js/temas.js`: los 18 temas de `Temas.kt`. Todos los colores de la página salen del tema elegido.
  La web arranca siempre en Verano y en claro; el modo oscuro se enciende con un botón.
- El tamaño de toda la web en ordenador está en una línea de `public/css/estilo.css`: `--escala` y el `font-size` de
  `:root`, que tienen que ser la misma cifra. Por eso las medidas van en `rem`.
- `herramientas/preparar_recursos.py`: saca de la app las letras, los logos y el catálogo, y descarga Anybody, la de los titulares.

`npm test` (dentro de `web/`) prueba los cálculos y el movimiento de las monedas, y comprueba que los temas y el catálogo siguen siendo los de la app.
Si falla porque cambió el catálogo, vuelve a ejecutar `preparar_recursos.py`.

### Si tocas las monedas

Tres reglas evitan que la entrada se vea a tirones:

1. Una moneda no se dibuja hasta que le toca salir. Nada espera flotando a la vista.
2. El reloj de la animación empieza después del primer dibujo, cuando la gráfica ya ha compilado todo (`lista`), y
   nunca avanza más de 1/30 s por cuadro.
3. Mientras caen las de la portada, ninguna otra parte de la página prepara dibujos en 3D
   (`monera:portada-quieta`).

## Publicarla

Va a Firebase Hosting, en el proyecto `monera-pro-ac77c`:

```sh
cd web
firebase hosting:channel:deploy prueba --expires 7d   # dirección temporal para revisarla
firebase deploy --only hosting                        # https://monera-pro-ac77c.web.app
```

Si se usa otro dominio, cambia las direcciones absolutas de `<head>` en `public/index.html`.

## La app web

La versión web de la app irá en `/app/`, en este mismo sitio: `:composeApp` con destino `wasmJs`, reutilizando
`:shared` y `:ui`. Cuando llegue habrá que:

1. Añadir el destino `wasmJs` a los tres módulos, con su `Decimal` y sus formatos.
2. Copiar la compilación en `public/app/`.
3. Dar a `/app/**` su propia política de seguridad en `firebase.json` (WebAssembly y las conexiones a Firebase y a
   los precios). La actual no deja conectar con nadie.
