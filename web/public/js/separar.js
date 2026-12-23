/*
 * La escena que explica el titular: el saldo es una sola pila con todo mezclado y, al bajar por la página, las monedas
 * ganadas salen de ella y forman la suya. El avance es el del desplazamiento, así que también se puede deshacer.
 */
import { ahora, operaciones } from "./cartera.js";
import { valorEn } from "./datos.js";
import { crearPilas } from "./pilas.js";
import { euros, eurosConSigno } from "./formato.js";
import { quieto, tramo } from "./movimiento.js";
import { coloresDePilas } from "./tonos.js";

const escena = document.querySelector("#separar");
const $ = (s) => escena.querySelector(s);
const VALORES = [250, 500, 1000, 2500, 5000, 10_000, 25_000, 50_000, 100_000, 250_000, 500_000, 1_000_000];
const TOPE = 18; // monedas que caben en la pila sin que dejen de verse enormes

let pilas = null;
let cuentas = null;
let avance = 0;
let pedido = 0;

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
  const techo = getComputedStyle(escena).getPropertyValue("--apilado").trim() ? $(".b-texto").getBoundingClientRect().bottom - caja.top : 40;
  const inclinacion = 0.34;
  const radio = Math.min((centro(dos) - centro(uno)) / 2.35, (hueco - techo - 30) / ((cuentas.monedas[0] + cuentas.monedas[1] + 0.5) * 0.27 * Math.cos(inclinacion) + 1.1));
  pilas.pintar({ cuantas: 2, radio, giro: 0, inclinacion, suelo: hueco - 26 - radio * Math.sin(inclinacion), x0: centro(uno), x1: centro(dos) });
}

function pintar() {
  const p = tramo(0.12, 0.8, avance);
  const separado = cuentas.ganado * p;
  $(".monton-puesto dt").textContent = p < 0.5 ? "Tu saldo" : "Lo que has puesto";
  $(".monton-puesto dd").textContent = euros(cuentas.total - separado);
  $(".monton-ganado dd").textContent = eurosConSigno(separado);
  $(".monton-ganado").style.opacity = tramo(0.1, 0.3, avance);
  pilas?.repartir(...cuentas.monedas, avance);
}

/** Cuánto se ha bajado dentro de la escena, de 0 a 1. */
function objetivo() {
  if (quieto.matches || !pilas) return 1;
  const caja = escena.getBoundingClientRect();
  const recorrido = caja.height - $(".escenario").offsetHeight;
  return recorrido > 0 ? Math.min(1, Math.max(0, -caja.top / recorrido)) : 1;
}

// La rueda del ratón baja a saltos: la escena los sigue con un poco de inercia
function seguir() {
  pedido = 0;
  const falta = objetivo() - avance;
  avance = Math.abs(falta) < 0.002 ? avance + falta : avance + falta * 0.16;
  pintar();
  if (Math.abs(falta) >= 0.002) mover();
}
const mover = () => { pedido ||= requestAnimationFrame(seguir); };

const colorear = () => pilas?.colores(coloresDePilas());

contar();
escena.classList.toggle("quieta", quieto.matches);
avance = 1;
pintar();

// Se prepara al acercarse, para no cargar la portada
new IntersectionObserver(([e], observador) => {
  if (!e.isIntersecting) return;
  observador.disconnect();
  pilas = crearPilas($("canvas"));
  escena.classList.toggle("sin-pilas", !pilas);
  colorear();
  encuadrar();
  avance = objetivo();
  pintar();
  new ResizeObserver(() => { encuadrar(); mover(); }).observe($(".escenario"));
  document.fonts?.ready.then(encuadrar);
  addEventListener("scroll", mover, { passive: true });
}, { rootMargin: "80% 0px" }).observe(escena);

quieto.addEventListener("change", () => { escena.classList.toggle("quieta", quieto.matches); encuadrar(); mover(); });
document.addEventListener("monera:tema", colorear);
document.addEventListener("monera:cartera", () => { contar(); encuadrar(); pintar(); });
