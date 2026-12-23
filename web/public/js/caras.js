/*
 * El cierre: una sola moneda con lo puesto por una cara y lo ganado por la otra. Se lanza una vez al verla y luego,
 * cada vez que se pulsa el botón. Las cifras son las de la cartera de la portada.
 */
import { ahora, operaciones } from "./cartera.js";
import { valorEn } from "./datos.js";
import { euros, eurosConSigno } from "./formato.js";
import { alVer, escala, quieto } from "./movimiento.js";
import { crearPilas } from "./pilas.js";
import { coloresDePilas } from "./tonos.js";

const bloque = document.querySelector("#caras");
const $ = (s) => bloque.querySelector(s);
const lienzo = $("canvas");
let pilas = null;
let cara = 0;
let enElAire = false;

function decir() {
  const puesto = operaciones.reduce((s, op) => s + op.importe, 0);
  $(".salio span").textContent = cara ? "Lo que has ganado" : "Lo que has puesto";
  $(".salio strong").textContent = cara ? eurosConSigno(valorEn(operaciones, ahora, ahora) - puesto) : euros(puesto);
}

function encuadrar() {
  const caja = bloque.getBoundingClientRect();
  const texto = $(".b-texto").getBoundingClientRect();
  const alLado = texto.width < caja.width * 0.7;
  const izquierda = alLado ? texto.right - caja.left + 20 : 0;
  const ancho = caja.width - izquierda - (alLado ? 40 : 0);
  // El hueco de alto tiene que dar para la moneda y para verla subir
  const alto = alLado ? caja.height : caja.bottom - texto.bottom;
  const radio = Math.min(ancho * 0.4, alto * 0.235, 230) * escala();
  const x = izquierda + ancho / 2;
  pilas?.encuadrar({ cuantas: 1, radio, giro: 0, inclinacion: 0.74, suelo: caja.height - radio * 0.95 - (alLado ? caja.height * 0.06 : 12), x0: x, x1: x });
}

async function lanzar(sale) {
  if (!pilas || enElAire) return;
  enElAire = true;
  cara = sale;
  // Con la página en segundo plano no se dibuja: que el botón no se quede esperando
  await Promise.race([pilas.lanzar(cara, quieto.matches, decir), new Promise((sigue) => setTimeout(sigue, 3500))]);
  decir();
  enElAire = false;
}

const colorear = () => pilas?.colores(coloresDePilas());

new IntersectionObserver(async (avisos, observador) => {
  if (!avisos.at(-1).isIntersecting) return;
  observador.disconnect();
  pilas = crearPilas(lienzo);
  colorear();
  encuadrar();
  pilas?.lanzar(cara, true);
  const puede = await (pilas?.lista ?? false);
  bloque.classList.toggle("sin-pilas", !puede);
  if (!puede) { pilas = null; return; }
  new ResizeObserver(encuadrar).observe(bloque);
  alVer(bloque, () => lanzar(1));
}, { rootMargin: "100% 0px" }).observe(bloque);

decir();
$("#lanzar").addEventListener("click", () => lanzar(Math.random() < 0.5 ? 0 : 1));
document.addEventListener("monera:tema", colorear);
document.addEventListener("monera:cartera", decir);
