# Web de Monera

La página de presentación de Monera. Es HTML, CSS y JavaScript sin dependencias ni compilación: lo que hay en
`public/` es lo que se publica. No usa cookies ni analítica y no pide nada a otros servidores.

## Verla en local

```sh
python3 -m http.server 8000 --directory web/public
```

## El recorrido

Cada parte dice una cosa y ninguna repite la anterior. Si añades una, busca primero si ya está dicha.

1. Portada: qué es Monera. 2. Vídeo: cómo es. 3. Tu año: lo puesto y lo ganado, mes a mes. 4. Rentabilidad: por qué
cuenta el día. 5. Las pantallas, para usarlas: cartera, avisos, cripto, semana, staking y amigos. 6. Privacidad.
7. Criptomonedas y temas. 8. Cómo está hecha. 9. Cierre: en qué punto está y dónde ver el código.

Los titulares tienen dos tamaños: el de los capítulos (`h2`) y el de lo que va dentro (`.bloque h2`, `.lema h2`…).

### Mostrar antes que explicar

Cada parte enseña su idea con algo que se mueve o se toca, y el texto se queda en una frase. Ninguna repite el recurso de otra:

| Parte | Lo que se ve |
| --- | --- |
| Tu año | Pilas de monedas que caen |
| Rentabilidad | Un bloque de dinero que se arrastra por el mes (`porcentaje.js`) |
| Cartera | Fichas que se dan la vuelta, de cripto a euros |
| Avisos | Un trazo que cruza líneas y las hace sonar (`marcha.js`) |
| Cripto | Tus compras sobre la curva y lo que hay entre el coste y el precio |
| Semana | Una frase que se escribe con los datos de la semana elegida |
| Staking | Un bloque que cae encima de la cartera y suma |
| Amigos | Una persiana y una lista que se tacha |
| Privacidad | Un ojo, un filtro y una caja (`privacidad.js`) |
| Criptomonedas | Monedas que se dan la vuelta mientras el titular las cuenta |
| Proyecto | Una línea que pasa las pruebas y llega a tres pantallas (`proyecto.js`) |

Cada demostración sale una vez al llegar, se corta al tocarla y no sale con «reducir movimiento», donde se ve ya terminada.

## Qué hay dentro

- `public/js/cartera.js`: la pantalla Cartera de la app, funcionando con datos de ejemplo (`datos.js`).
- `public/js/anio.js`: «Tu año, moneda a moneda», una pila por mes (seis en el móvil) con lo puesto y lo ganado. Usa las
  operaciones de esa misma cartera. La escena se queda fija un momento y las monedas esperan a que se vea entera
  (`alVerEntero`, en `movimiento.js`). Tiene que caber en una pantalla: si añades algo, míralo a 320×568 y 390×664.
- `public/js/pilas.js`: las monedas en 3D, con WebGL2. Decide cuándo y dónde se mueve cada una y solo pinta mientras
  algo se mueve. Si el navegador no puede, la página se queda con las cifras.
- `public/js/fisica.js`: cómo se mueven. Son fórmulas cerradas (parábolas, vuelcos y botes), no una simulación.
- `public/js/materiales.js`: cómo se ven. La malla, la luz y el metal.
- `public/js/caras.js`: el cierre, una moneda de dos caras que se lanza.
- `public/js/cabecera.js`: el suelo de la página y la cabecera. Cada parte dice su color con `data-suelo` (papel, campo, suelo o
  noche); al pasar del centro de la pantalla, `<html>` lo toma en `data-piso` y se tiñe todo a la vez. La cabecera no tiene
  fondo: son piezas sueltas sobre ese suelo. Una parte con `data-suelo` no debe llevar fondo propio, o se vería el borde.
- `public/js/ventanas.js`: el buscador y la ventana de descargar, que se abren desde la cabecera.
- `public/js/video.js` y `public/video/`: el vídeo del inicio, que asoma bajo el titular y en ordenador crece al bajar hasta caber justo en la pantalla, apaisado y vertical para el móvil. Se hace con `video/`: el guion y cómo volver a
  rodarlo están en `video/guion.md`. No sigue al tema de la página, porque sus colores van grabados.
- `public/js/pulso.js`: el punto del logotipo, que recorre el titular a saltos al entrar y al pulsar el logotipo. Si cambia
  el titular, revisa `PISADAS` y `HUECO`: dicen qué letras pisa y en cuál se atasca.
- `public/img/vuelo/`: las monedas de los lados del vídeo, a tres distancias. Salen de `node video/sueltas.cjs`.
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
3. Caen cuando la escena se ve entera y sigue así un instante, no cuando asoma. Pasar de largo no las gasta.

## La app web, en `/app/`

La web de presentación y la app se publican juntas en el mismo sitio. La web enlaza a tres direcciones:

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

Google da 10 GB de visitas gratis al mes y cobra lo que pase de ahí.

Si se usa otro dominio, cambia las direcciones absolutas de `<head>` en `public/index.html`.
