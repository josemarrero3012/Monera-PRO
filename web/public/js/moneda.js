/*
 * El final de la portada: la moneda llega rodando a su hueco dentro del titular, enseña las dos caras, se inclina hacia
 * el cursor y, al pulsarla, pasa de lo aportado (azul) a lo ganado (naranja). Sin WebGL queda una imagen fija.
 */
import { alVer, quieto } from "./movimiento.js";
import { crearPilas } from "./pilas.js";
import { coloresDePilas } from "./tonos.js";

const seccion = document.querySelector("#gestiona");
const ranura = seccion.querySelector(".ranura");
const boton = seccion.querySelector(".girar-moneda");
const pilas = crearPilas(seccion.querySelector("canvas"));
const DE_FRENTE = 1.34; // la cámara, casi encima: la moneda se ve de cara, con un poco de canto
let cara = 0;
let ocupada = false;
let sitio = null;

// Esta sección es siempre oscura, también con la página en claro
const colorear = () => pilas?.colores({ ...coloresDePilas(), sombra: "#000000", fuerzaSombra: 0, fondo: "#2a241f", noche: false });

function encuadrar() {
  if (!seccion.clientWidth) return;
  const [caja, r] = [seccion, ranura].map((e) => e.getBoundingClientRect());
  sitio = { x: r.left - caja.left + r.width / 2, y: r.top - caja.top + r.height / 2, radio: r.width / 2 };
  boton.style.cssText = `left:${sitio.x - sitio.radio}px;top:${sitio.y - sitio.radio}px;width:${r.width}px`;
  pilas?.encuadrar({ cuantas: 1, radio: sitio.radio * 0.96, giro: 0, inclinacion: DE_FRENTE, suelo: sitio.y + sitio.radio * 0.05, x0: sitio.x, x1: sitio.x });
}

async function girar() {
  if (!pilas || ocupada) return;
  ocupada = true;
  cara = 1 - cara;
  pilas.inclinar(0, 0);
  await Promise.race([pilas.lanzar(cara, quieto.matches), new Promise((sigue) => setTimeout(sigue, 3500))]);
  ocupada = false;
}

encuadrar();
colorear();
const puede = await (pilas?.lista ?? false);
seccion.classList.toggle("sin-pilas", !puede);
if (puede) {
  await document.fonts?.ready;
  encuadrar();
  new ResizeObserver(encuadrar).observe(seccion);
  document.addEventListener("monera:tema", colorear);
  boton.addEventListener("click", girar);
  seccion.addEventListener("pointermove", (e) => {
    if (e.pointerType !== "mouse" || ocupada || quieto.matches) return;
    const caja = seccion.getBoundingClientRect();
    const [x, y] = [e.clientX - caja.left - sitio.x, e.clientY - caja.top - sitio.y];
    const lejos = Math.hypot(x, y) || 1;
    const fuerza = 0.5 * Math.min(1, lejos / (sitio.radio * 5));
    pilas.inclinar((x / lejos) * fuerza, (y / lejos) * fuerza);
  });
  seccion.addEventListener("pointerleave", () => pilas.inclinar(0, 0));
  if (quieto.matches) { cara = 1; pilas.lanzar(1, true); }
  else alVer(ranura, async () => {
    ocupada = true;
    await pilas.entrar(0, sitio.x / sitio.radio + 1.5);
    ocupada = false;
    girar();
  });
}
