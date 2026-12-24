/*
 * «En el ordenador, a lo grande»: una captura de la app de verdad (video/pantallas.cjs) y una cámara que se acerca a lo que se
 * cuenta. El globo de la gráfica se rehace aquí, con las mismas cuentas de la app, para que el año se pueda recorrer.
 */
import { operacionesDeEjemplo, valorEn } from "./datos.js";
import { euros, eurosConSigno } from "./formato.js";
import { narrar } from "./escenas.js";
import { quieto } from "./movimiento.js";

const seccion = document.querySelector("#ordenador");
const $ = (s) => seccion.querySelector(s);
const ventana = $(".ventana-app");
const camara = $(".camara");
const guia = $(".guia-dia");
const globo = $(".globo");
const fila = $(".fila-tabla");

// La captura mide 1440 × 900 puntos y es de este momento. En la gráfica, de la primera compra a hoy
const [ANCHO, ALTO] = [1440, 900];
const AHORA = Date.parse("2026-12-26T09:41:00+01:00");
const [X0, X1] = [261, 1355.5];
const alturaDe = (valor) => 489.2 - valor * 0.06767;
const compras = operacionesDeEjemplo(AHORA);
const PRIMERA = compras[0].t;

const fecha = new Intl.DateTimeFormat("es-ES", { day: "numeric", month: "short", year: "numeric" });

// En el ordenador se mueve lo de dentro de la ventana. En el móvil se acerca la ventana entera, que si no no se leería nada
const estrecha = matchMedia("(max-width: 940px)");
const TODA = [0, 0, ANCHO, ALTO];
// Los puntos que caben a lo ancho en una pantalla estrecha: en un teléfono, pocos; en una tableta, el doble
const aLoAncho = () => Math.max(430, ventana.parentNode.clientWidth * 1.05);

let puesta = TODA;
let arriba = false; // en el móvil, la ventana entera sube para dejar sitio al teléfono

/** Acerca la cámara a un trozo de la captura, sin enseñar nunca lo que hay fuera de ella. */
function mirar([x, y, w, h], ms = 1100) {
  puesta = [x, y, w, h];
  const [capa, hueco] = estrecha.matches ? [ventana, ventana.parentNode] : [camara, ventana];
  const [W, H] = [hueco.clientWidth, hueco.clientHeight];
  if (!W) return;
  let k = Math.max(Math.min(W / w, H / h), W / ANCHO, H / ALTO);
  const lado = (sitio, centro, total) => Math.min(0, Math.max(sitio - total * k, sitio / 2 - centro * k));
  let [dx, dy] = [lado(W, x + w / 2, ANCHO), lado(H, y + h / 2, ALTO)];
  if (estrecha.matches && w === ANCHO) {
    k = (W * 0.94) / ANCHO;
    [dx, dy] = [W * 0.03, arriba ? W * 0.03 : (H - ALTO * k) / 2.6];
  }
  capa.style.transitionDuration = `${quieto.matches ? 0 : ms}ms`;
  capa.style.setProperty("--zoom", (k * ANCHO) / W); // para que la línea del día no engorde al acercarse
  capa.style.transform = `translate(${dx}px, ${dy}px) scale(${(k * ANCHO) / W})`;
}
new ResizeObserver(() => mirar(puesta, 0)).observe(ventana.parentNode);
estrecha.addEventListener("change", () => { ventana.style.transform = camara.style.transform = ""; mirar(puesta, 0); });

const suave = (u) => u * u * (3 - 2 * u);
/** La cámara sigue al día; en el móvil deja sitio al globo, que se pone al otro lado pasado el verano. */
function seguir(u) {
  const x = ponerDia(u);
  const globo = 135 - 270 * suave(Math.min(1, Math.max(0, (u - 0.5) / 0.24)));
  const ancho = aLoAncho();
  return estrecha.matches ? [x + globo - ancho / 2, 20, ancho, 480] : [x - 420, 0, 840, 520];
}

/** Un día de la gráfica, de 0 (la primera compra) a 1 (hoy). */
function ponerDia(u) {
  const t = PRIMERA + u * (AHORA - PRIMERA);
  const puesto = compras.reduce((suma, op) => suma + (op.t <= t ? op.importe : 0), 0);
  const valor = valorEn(compras, t, AHORA);
  const x = X0 + u * (X1 - X0);
  guia.style.left = `${(x / ANCHO) * 100}%`;
  guia.style.setProperty("--valor", `${(alturaDe(valor) / ALTO) * 100}%`);
  guia.style.setProperty("--puesto-en", `${(alturaDe(puesto) / ALTO) * 100}%`);
  const gana = valor >= puesto;
  globo.classList.toggle("a-la-izquierda", u > 0.62);
  globo.innerHTML = `<b>${fecha.format(t)}</b><span>Tenías<i>${euros(valor)}</i></span><span>Al empezar + aportado<i>${euros(puesto)}</i></span><span>${gana ? "Ganado" : "Perdido"}<i>${eurosConSigno(valor - puesto)}</i></span>`;
  return x;
}

let cuadro = 0;
/** Recorre el año con la cámara detrás. Se corta si la escena se para. */
function recorrer(ms) {
  cancelAnimationFrame(cuadro);
  const empieza = performance.now();
  const paso = (ahora) => {
    const v = Math.min(1, (ahora - empieza) / ms);
    mirar(seguir(0.06 + 0.86 * suave(v)), 0);
    if (v < 1) cuadro = requestAnimationFrame(paso);
  };
  cuadro = requestAnimationFrame(paso);
}

function limpiar() {
  cancelAnimationFrame(cuadro);
  seccion.classList.remove("un-dia", "en-la-tabla", "en-las-dos");
}
function entera(conMovil) {
  limpiar();
  arriba = conMovil;
  mirar(TODA);
}

narrar(seccion, {
  al: ventana,
  antes: () => entera(false),
  momentos: [
    async (espera) => {
      await espera(700);
      mirar(seguir(0.06));
      await espera(1000);
      seccion.classList.add("un-dia");
      await espera(350);
      if (quieto.matches) mirar(seguir(0.92));
      else recorrer(4600);
      await espera(5300);
    },
    async (espera) => {
      limpiar();
      seccion.classList.add("en-la-tabla");
      fila.style.setProperty("--fila", 0);
      const ancho = aLoAncho() + 40;
      mirar(estrecha.matches ? [240, 520, ancho, 290] : [240, 505, 850, 300]);
      await espera(1500);
      for (let i = 1; i < 4; i++) {
        fila.style.setProperty("--fila", i);
        // En el móvil no cabe la fila entera: la cámara va del nombre a lo ganado
        if (estrecha.matches && i === 1) mirar([1090 - ancho, 520, ancho, 290], 1700);
        await espera(850);
      }
      await espera(700);
    },
    async (espera) => {
      entera(true);
      await espera(900);
      seccion.classList.add("en-las-dos");
      await espera(3200);
    }
  ],
  // Al parar se queda entera, con el móvil al lado
  acabar() { entera(true); seccion.classList.add("en-las-dos"); }
});
if (quieto.matches) { entera(true); seccion.classList.add("en-las-dos"); }
else mirar(TODA, 0);
