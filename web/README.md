# Web de Monera

La página de presentación de Monera. Es HTML, CSS y JavaScript sin dependencias ni compilación: lo que hay en
`public/` es lo que se publica. No usa cookies ni analítica y no pide nada a otros servidores.

## Verla en local

```sh
python3 -m http.server 8000 --directory web/public
```

## Qué hay dentro

- `public/js/cartera.js`: la pantalla Cartera de la app, funcionando con datos de ejemplo (`datos.js`).
- `public/js/portada.js`: las cuentas de la portada, siete pilas con el dinero puesto y lo ganado. Usa las operaciones
  de esa misma cartera, así que una compra nueva cae en la última pila.
- `public/js/pilas.js`: dibuja esas monedas en 3D con WebGL2. Solo pinta mientras algo se mueve. Si el navegador no
  puede, la portada se queda con las cifras.
- `public/js/separar.js`: la escena fija que separa lo ganado de lo puesto al bajar por la página.
- `public/js/movimiento.js`: las demostraciones que se ven solas una vez (alertas y resumen). Se cortan al tocarlas y no
  salen con «reducir movimiento».
- `public/js/avisos.js`, `cripto.js` y `resumen.js`: las pantallas de alertas, detalle de una cripto y resumen semanal,
  con los textos de la app y las mismas operaciones de ejemplo. Si cambian esas pantallas, hay que cambiarlas aquí.
- `public/js/calculos.js`: la posición, las semanas de lunes a lunes y cuándo salta un aviso.
- `public/js/motor.js`: la misma cuenta que `MotorFinanciero.variacion`, de `:shared`.
- `public/js/temas.js`: los 18 temas de `Temas.kt`. Todos los colores de la página salen del tema elegido.
  La web arranca siempre en Verano y en claro; el modo oscuro se enciende con un botón.
- `herramientas/preparar_recursos.py`: saca de la app las letras, los logos y el catálogo, y descarga Anybody, la de los titulares.

`npm test` (dentro de `web/`) prueba los cálculos y comprueba que los temas y el catálogo siguen siendo los de la app.
Si falla porque cambió el catálogo, vuelve a ejecutar `preparar_recursos.py`.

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
