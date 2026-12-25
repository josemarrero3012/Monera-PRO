/*
 * «Qué es Monera», contado en cinco planos con las mismas monedas: las operaciones de un año, el valor de la cartera,
 * lo aportado y lo ganado por separado, la rentabilidad con una compra más y quién controla las criptos. Pasa solo mientras se ve; se puede parar,
 * ir y volver. Con «reducir movimiento» no avanza y cada plano se ve ya terminado.
 */
import { ahora, DATOS } from "./relato.js";
import { GROSOR, crearPilas } from "./pilas.js";
import { eurosEnteros, porcentaje } from "./formato.js";
import { quieto, rodar } from "./movimiento.js";
import { coloresDePilas } from "./tonos.js";
import { pila } from "./pila.js";

const caja = document.querySelector(".relato");
const $ = (s) => caja.querySelector(s);
const lienzo = $("canvas");
const planos = [...$(".planos").children];
const barras = [...$(".avance").children];
const seguir = $(".parar-relato");
const { compras, puesto, ganado, rentabilidad, mas, moneda, suelta } = DATOS;
const AZULES = puesto / moneda;
const NARANJAS = Math.round(ganado / moneda);
const NUEVAS = mas / moneda;
const INCLINACION = 0.4;
const GRIS = "#b9b0a4";

const pilas = crearPilas(lienzo);
const sinPilas = () => {
  caja.classList.add("sin-pilas");
  pila($(".pila-fija"), puesto, ganado, 9);
};
if (!pilas) sinPilas();
pilas?.lista.then((puede) => { if (!puede) sinPilas(); });
lienzo.addEventListener("webglcontextlost", sinPilas);

$(".fechas").innerHTML = compras.map(({ t, importe }) =>
  `<li><b>${eurosEnteros(importe).replace(/\s€/, "<i>$&</i>")}</b><span>${new Date(t).toLocaleDateString("es-ES", { month: "short" })}</span></li>`).join("");
$(".papeleta time").textContent = new Date(ahora).toLocaleDateString("es-ES", { day: "numeric", month: "long" });

let plano = 0;
let quiere = !quieto.matches;
let seVe = false;
let geometria = null;
let valorSuelta = suelta;
let turno = 0;

/** Dónde se apoyan las monedas: a la derecha del texto o, en vertical, debajo de él. */
function encuadrar() {
  if (!caja.clientWidth) return;
  const [ancho, alto] = [caja.clientWidth, caja.clientHeight];
  const vertical = matchMedia("(max-width: 940px)").matches;
  const rem = parseFloat(getComputedStyle(document.documentElement).fontSize);
  const pie = $(".proximo").offsetHeight + (vertical ? 1.4 : 2.6) * rem;
  const muchas = plano === 0;
  const suelo = alto - pie - (muchas ? 3.4 : 1.4) * rem;
  const fin = (p) => p.offsetTop + p.lastElementChild.offsetTop + p.lastElementChild.offsetHeight;
  const techo = vertical ? Math.max(...planos.slice(muchas ? 0 : 1, muchas ? 1 : 5).map(fin)) + rem : muchas ? fin(planos[0]) + rem : 3 * rem;
  const util = suelo - techo;
  if (muchas) {
    const x0 = vertical ? 0.06 * ancho : planos[0].offsetLeft;
    const x1 = vertical ? 0.94 * ancho : ancho - planos[0].offsetLeft;
    const hueco = (x1 - x0) / compras.length;
    const mayor = Math.max(...compras.map((c) => c.importe));
    const cabe = (valor) => util / ((mayor / valor) * GROSOR * Math.cos(INCLINACION) + 1.1);
    // En vertical las pilas son estrechas: si hay sitio, cada moneda vale la mitad y suben el doble
    valorSuelta = cabe(suelta / 2) >= hueco * 0.44 ? suelta / 2 : suelta;
    const radio = Math.min(hueco * 0.44, cabe(valorSuelta));
    geometria = { cuantas: compras.length, radio, suelo: suelo - radio * Math.sin(INCLINACION), x0: x0 + hueco / 2, x1: x1 - hueco / 2 };
    $(".fechas").style.cssText = `left:${x0}px;width:${x1 - x0}px;top:${suelo + 0.5 * rem}px`;
  } else {
    const cuantas = AZULES + NUEVAS + NARANJAS;
    const radio = Math.min(util / (cuantas * GROSOR * Math.cos(INCLINACION) + 1.1), ancho * (vertical ? 0.2 : 0.13));
    const x = vertical ? Math.max(radio + 1.6 * rem, ancho * 0.3) : ancho * 0.66;
    geometria = { cuantas: 1, radio, suelo: suelo - radio * Math.sin(INCLINACION), x0: x, x1: x };
    caja.style.setProperty("--llave-x", `${x + radio * 1.12}px`);
  }
  pilas?.encuadrar({ ...geometria, giro: 0, inclinacion: INCLINACION });
  llaves();
}

/** Las llaves miden de verdad las monedas que abrazan. */
function llaves() {
  if (!geometria || plano === 0) return;
  const paso = GROSOR * geometria.radio * Math.cos(INCLINACION);
  const azules = AZULES + (plano >= 3 ? NUEVAS : 0);
  const mezcla = plano === 1;
  const poner = (nodo, abajo, cuantas) => {
    nodo.style.top = `${geometria.suelo - (abajo + cuantas) * paso}px`;
    nodo.style.height = `${cuantas * paso - 3}px`;
  };
  poner($(".llave.azul"), 0, mezcla ? azules + NARANJAS : azules);
  poner($(".llave.naranja"), azules, NARANJAS);
  $(".llave.azul span").textContent = mezcla ? "valor total" : "aportado";
  $(".llave.naranja span").textContent = plano === 3 ? `${porcentaje(rentabilidad)} en un año` : "ganado";
  const ms = quieto.matches ? 0 : 900;
  rodar($(".llave.azul b"), mezcla ? Math.floor(puesto + ganado) : puesto + (plano >= 3 ? mas : 0), eurosEnteros, ms);
}

function tenir() {
  const c = coloresDePilas();
  const mezcla = plano === 1;
  pilas?.colores(mezcla ? { ...c, puesto: GRIS, ganado: GRIS, sombra: "#000000", fuerzaSombra: 0.8 } : c);
}

function monedas(entrada) {
  if (!pilas) return;
  const como = quieto.matches ? { quieto: true } : null;
  if (plano === 0) return pilas.colocar(compras.map(({ importe }) => ({ puesto: Math.round(importe / valorSuelta), ganado: 0 })), como ?? { entrada: true });
  const alturas = [{ puesto: AZULES + (plano >= 3 ? NUEVAS : 0), ganado: NARANJAS }];
  if (como || entrada) return pilas.colocar(alturas, como ?? { entrada: true });
  const [a, b] = [lienzo, $(".papeleta")].map((e) => e.getBoundingClientRect());
  pilas.colocar(alturas, { origen: [b.left + b.width / 2 - a.left, b.top + b.height / 2 - a.top] });
}

const espera = (ms) => new Promise((sigue) => setTimeout(sigue, ms));

async function ir(n, primera) {
  const mio = ++turno;
  const antes = plano;
  plano = Math.min(planos.length - 1, Math.max(0, n));
  caja.dataset.plano = plano;
  planos.forEach((p, i) => p.classList.toggle("activo", i === plano));
  barras.forEach((b, i) => {
    b.classList.toggle("hecha", i < plano);
    b.classList.toggle("ahora", i === plano);
    if (i === plano) b.setAttribute("aria-current", "step"); else b.removeAttribute("aria-current");
  });
  $(".previo").disabled = !plano;
  $(".proximo").disabled = plano === planos.length - 1;
  tenir();
  const cambia = primera || (antes === 0) !== (plano === 0);
  if (cambia && !primera && pilas && !quieto.matches) {
    // Las de antes se recogen y las siguientes caen en su sitio nuevo
    pilas.colocar(Array.from({ length: geometria.cuantas }, () => ({ puesto: 0, ganado: 0 })));
    await espera(240);
    if (mio !== turno) return;
  }
  encuadrar();
  if (plano === 3 && antes !== 3 && !quieto.matches) {
    await espera(850); // primero se lee lo que se ha comprado
    if (mio !== turno) return;
  }
  monedas(cambia);
}

function marcha() {
  const anda = quiere && seVe && !quieto.matches;
  caja.classList.toggle("en-marcha", anda);
  caja.classList.toggle("parado", !quiere);
  seguir.setAttribute("aria-label", quiere ? "Parar" : "Seguir");
}

// La barra que se llena es el reloj: pararla es parar la historia
$(".avance").addEventListener("animationend", (e) => {
  if (!e.target.closest(".ahora")) return;
  if (plano < planos.length - 1) ir(plano + 1);
  else { quiere = false; marcha(); }
});
barras.forEach((b, i) => b.addEventListener("click", () => ir(i)));
$(".previo").addEventListener("click", () => ir(plano - 1));
$(".proximo").addEventListener("click", () => ir(plano + 1));
seguir.addEventListener("click", () => {
  const final = plano === planos.length - 1;
  quiere = !quiere;
  if (quiere && final) ir(0);
  marcha();
});
// Quien llega con el teclado a un botón de un plano que no se ve, lo ve
planos.forEach((p, i) => p.addEventListener("focusin", () => { if (plano !== i) ir(i); quiere = false; marcha(); }));

// En el móvil se pasa con el dedo, como cualquier historia
let dedo = null;
caja.addEventListener("pointerdown", (e) => { dedo = e.target.closest("button, a") ? null : { x: e.clientX, y: e.clientY }; });
caja.addEventListener("pointerup", (e) => {
  if (!dedo) return;
  const [dx, dy] = [e.clientX - dedo.x, e.clientY - dedo.y];
  dedo = null;
  if (Math.abs(dx) > 40 && Math.abs(dx) > Math.abs(dy)) return ir(plano + (dx < 0 ? 1 : -1));
  if (Math.hypot(dx, dy) > 8 || String(getSelection())) return;
  ir(plano + (e.clientX < caja.getBoundingClientRect().left + caja.clientWidth * 0.3 ? -1 : 1));
});
caja.addEventListener("pointercancel", () => { dedo = null; });

document.addEventListener("monera:tema", tenir);
quieto.addEventListener("change", () => { quiere = !quieto.matches; marcha(); });
let medida = "";
new ResizeObserver(() => {
  const m = `${caja.clientWidth}x${caja.clientHeight}`;
  if (m === medida || !caja.clientWidth) return;
  const primera = !medida;
  medida = m;
  if (!primera) encuadrar();
}).observe(caja);

let empezada = false;
new IntersectionObserver(async (avisos) => {
  seVe = avisos.at(-1).isIntersecting;
  if (seVe && !empezada) {
    empezada = true;
    await Promise.race([Promise.all([pilas?.lista, document.fonts?.ready]), espera(1200)]);
    await ir(0, true);
  }
  marcha();
}, { threshold: 0.45 }).observe(caja);
marcha();
