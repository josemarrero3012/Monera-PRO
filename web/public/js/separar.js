/*
 * La escena que explica el titular: el saldo es una sola pila con todo mezclado y, al bajar por la página, las monedas
 * ganadas salen de ella y forman la suya. El avance es el del desplazamiento, así que también se puede deshacer.
 */
import { ahora, operaciones } from "./cartera.js";
import { valorEn } from "./datos.js";
import { GROSOR, crearPilas } from "./pilas.js";
import { euros, eurosConSigno } from "./formato.js";
import { escala, quieto, tramo } from "./movimiento.js";
import { coloresDePilas } from "./tonos.js";

const escena = document.querySelector("#separar");
const $ = (s) => escena.querySelector(s);
const VALORES = [250, 500, 1000, 2500, 5000, 10_000, 25_000, 50_000, 100_000, 250_000, 500_000, 1_000_000];
const TOPE = 16; // monedas que caben en la pila sin que dejen de verse enormes

let pilas = null;
let cuentas = null;
let avance = 0;
let pedido = 0;
let anterior = 0;

function contar() {
  const puesto = operaciones.reduce((s, op) => s + op.importe, 0);
  const total = valorEn(operaciones, ahora, ahora);
  const valor = VALORES.find((v) => total / v <= TOPE) ?? VALORES[VALORES.length - 1];
  cuentas = { puesto, total, ganado: total - puesto, monedas: [Math.round(puesto / valor), Math.max(1, Math.round((total - puesto) / valor))] };
}

function encuadrar() {
  if (!pilas) return;
  const caja = $(".escenario").getBoundingClientRect();
  const [uno, dos] = [...escena.querySelectorAll(".montones > div")].map((e) => e.getBoundingClientRect());
  const centro = (r) => r.left + r.width / 2 - caja.left;
  const hueco = $(".montones").getBoundingClientRect().top - caja.top;
  const techo = getComputedStyle(escena).getPropertyValue("--apilado").trim() ? $(".b-texto").getBoundingClientRect().bottom - caja.top : parseFloat(getComputedStyle($(".escenario")).paddingTop);
  const e = escala();
  const inclinacion = 0.34;
  const radio = e * Math.min((centro(dos) - centro(uno)) / 2.35, (hueco - techo - 30) / ((cuentas.monedas[0] + cuentas.monedas[1] + 0.5) * GROSOR * Math.cos(inclinacion) + 1.1));
  pilas.encuadrar({ cuantas: 2, radio, giro: 0, inclinacion, suelo: hueco - 26 * e - radio * Math.sin(inclinacion), x0: centro(uno), x1: centro(dos) });
}

function pintar(enMarcha) {
  const p = tramo(0.12, 0.8, avance);
  const separado = cuentas.ganado * p;
  $(".monton-puesto dt").textContent = p < 0.5 ? "Tu saldo" : "Lo que has puesto";
  $(".monton-puesto dd").textContent = euros(cuentas.total - separado);
  $(".monton-ganado dd").textContent = eurosConSigno(separado);
  $(".monton-ganado").style.opacity = tramo(0.1, 0.3, avance);
  pilas?.repartir(...cuentas.monedas, avance, enMarcha);
}

/** Cuánto se ha bajado dentro de la escena, de 0 a 1. */
function objetivo() {
  if (quieto.matches || !pilas) return 1;
  const caja = escena.getBoundingClientRect();
  const recorrido = caja.height - $(".escenario").offsetHeight;
  return recorrido > 0 ? Math.min(1, Math.max(0, -caja.top / recorrido)) : 1;
}

// La rueda del ratón baja a saltos: la escena los sigue con un poco de inercia, la misma a 60 que a 120 imágenes por segundo
function seguir(ms) {
  pedido = 0;
  const falta = objetivo() - avance;
  const llega = Math.abs(falta) < 0.0015;
  avance += llega ? falta : falta * (1 - Math.exp(-Math.min(50, anterior ? ms - anterior : 16) / 90));
  anterior = llega ? 0 : ms;
  pintar(!llega);
  if (!llega) mover();
}
const mover = () => { pedido ||= requestAnimationFrame(seguir); };

const colorear = () => pilas?.colores(coloresDePilas());

contar();
escena.classList.toggle("quieta", quieto.matches);
avance = 1;
pintar();

// Se prepara antes de llegar a ella, pero nunca mientras caen las monedas de la portada
async function preparar() {
  if (pilas) return;
  pilas = crearPilas($("canvas"));
  escena.classList.toggle("sin-pilas", !pilas);
  if (!pilas) return;
  colorear();
  encuadrar();
  pilas.lista.then((si) => { if (!si) { pilas = null; escena.classList.add("sin-pilas"); avance = 1; } pintar(); });
  avance = objetivo();
  pintar();
  new ResizeObserver(() => { encuadrar(); mover(); }).observe($(".escenario"));
  document.fonts?.ready.then(encuadrar);
  addEventListener("scroll", mover, { passive: true });
}
const alAcercarse = (margen, hacer) => new IntersectionObserver((avisos, observador) => {
  if (!avisos.at(-1).isIntersecting) return;
  observador.disconnect();
  hacer();
}, { rootMargin: margen }).observe(escena);
alAcercarse("0px", preparar);
alAcercarse("150% 0px", () => {
  if (document.documentElement.dataset.portada === "quieta") preparar();
  else document.addEventListener("monera:portada-quieta", preparar, { once: true });
});

quieto.addEventListener("change", () => { escena.classList.toggle("quieta", quieto.matches); encuadrar(); mover(); });
document.addEventListener("monera:tema", colorear);
document.addEventListener("monera:cartera", () => { contar(); encuadrar(); pintar(); });
