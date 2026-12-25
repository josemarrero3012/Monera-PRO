/*
 * «Tu año, moneda a moneda»: una pila por mes con la cartera de ejemplo. Las monedas del color del tema son el dinero
 * puesto y las naranjas, lo que han hecho las criptomonedas. Las monedas
 * no caen hasta que se ve entera. Una compra nueva cae en la última pila, por debajo de lo ganado.
 */
import { ahora, aportar, operaciones, reiniciar } from "./cartera.js";
import { valorEn } from "./datos.js";
import { GROSOR, crearPilas } from "./pilas.js";
import { euros, eurosConSigno, eurosEnteros } from "./formato.js";
import { alVerEntero, demostrar, escala, quieto, rodar, tramo } from "./movimiento.js";
import { coloresDePilas } from "./tonos.js";

const seccion = document.querySelector(".anio");
const $ = (s) => seccion.querySelector(s);
const escena = $(".escena");
const lienzo = $("canvas");
const meses = $(".meses");
const estrecha = matchMedia("(max-width: 700px)");
const VALORES = [125, 250, 500, 1000, 2500, 5000, 10_000, 25_000, 50_000, 100_000, 250_000, 500_000, 1_000_000];
const HOLGURA = 1000; // euros que se pueden añadir sin que cambie lo que vale cada moneda

const pilas = crearPilas(lienzo);
lienzo.addEventListener("webglcontextlost", () => { seccion.classList.add("sin-pilas"); lista = true; decir(); });
seccion.classList.toggle("sin-pilas", !pilas);
let momentos = [];
let elegido = 0;
let maximo = 1;    // monedas que caben en una pila
let lista = !pilas; // hasta que caen las monedas, las cifras esperan a cero

function resumen(t) {
  const puesto = operaciones.reduce((s, op) => (op.t <= t ? s + op.importe : s), 0);
  return { puesto, ganado: valorEn(operaciones, t, ahora) - puesto };
}

/** El final de cada mes del último año y hoy. En pantallas estrechas, uno de cada dos, para que las monedas se vean. */
function repartirMeses() {
  const cuantos = estrecha.matches ? 6 : 12;
  const hoy = new Date(ahora);
  momentos = Array.from({ length: cuantos }, (_, i) => {
    const atras = (cuantos - 1 - i) * (12 / cuantos);
    return atras ? new Date(hoy.getFullYear(), hoy.getMonth() - atras + 1, 0, 23, 59).getTime() : ahora;
  });
  elegido = cuantos - 1;
  meses.style.setProperty("--cuantos", cuantos);
  meses.innerHTML = momentos.map((t) => {
    const nombre = (month) => new Date(t).toLocaleDateString("es-ES", month === "long" ? { month, year: "numeric" } : { month });
    return t === ahora ? "<button type=\"button\">Hoy</button>" : `<button type="button" aria-label="Final de ${nombre("long")}">${nombre("short")}</button>`;
  }).join("");
}

function encuadrar() {
  if (!escena.clientWidth) return;
  const caja = escena.getBoundingClientRect();
  const fila = meses.getBoundingClientRect();
  const nombres = meses.firstElementChild.getBoundingClientRect();
  const e = escala();
  const hueco = fila.width / momentos.length;
  const radio = Math.min(64 * e, hueco * 0.42);
  const inclinacion = 0.4;
  const suelo = nombres.top - caja.top - 10 * e - radio * Math.sin(inclinacion);
  const texto = $(".lema").getBoundingClientRect().bottom - caja.top;
  const techo = texto + 10 * e + radio * Math.sin(inclinacion);
  lienzo.style.setProperty("--alto-texto", `${texto}px`);
  lienzo.style.height = `${Math.ceil(fila.bottom - caja.top)}px`;
  maximo = Math.max(6, Math.floor((suelo - techo) / (radio * GROSOR * Math.cos(inclinacion))));
  const izquierda = fila.left - caja.left;
  pilas?.encuadrar({ cuantas: momentos.length, radio, giro: 0, inclinacion, suelo, x0: izquierda + hueco / 2, x1: izquierda + fila.width - hueco / 2 });
}

function contar() {
  const hoy = resumen(ahora);
  const valor = VALORES.find((v) => (hoy.puesto + Math.max(0, hoy.ganado) + HOLGURA) / v <= maximo) ?? VALORES.at(-1);
  return {
    valor,
    alturas: momentos.map((t) => {
      const { puesto, ganado } = resumen(t);
      return { puesto: Math.max(puesto ? 1 : 0, Math.round(puesto / valor)), ganado: Math.max(0, Math.round(ganado / valor)) };
    })
  };
}

const colorear = () => pilas?.colores(coloresDePilas());

/** El punto del lienzo del que salen las monedas de una compra: el botón que la ha hecho. */
function origen(boton) {
  const [caja, r] = [lienzo, boton].map((e) => e.getBoundingClientRect());
  return [r.left + r.width / 2 - caja.left, r.top + r.height / 2 - caja.top];
}

function decir(importe, ms) {
  const { puesto, ganado } = lista ? resumen(momentos[elegido]) : { puesto: 0, ganado: 0 };
  rodar($("#puesto"), puesto, euros, ms);
  rodar($("#ganado"), ganado, eurosConSigno, ms);
  [...meses.children].forEach((b, i) => b.setAttribute("aria-pressed", i === elegido));
  $("#lectura").textContent = importe
    ? `Aportación de ${(Number.isInteger(importe) ? eurosEnteros : euros)(importe)} añadida. La ganancia no cambia.`
    : pilas ? `Cada moneda equivale a unos ${eurosEnteros(contar().valor)}.` : "Selecciona un mes.";
}

function pintar(importe, boton) {
  if (!escena.clientWidth) return;
  if (lista && pilas) pilas.colocar(contar().alturas, boton && !quieto.matches ? { origen: origen(boton) } : { quieto: true });
  decir(importe);
  $("#reiniciar").hidden = !operaciones.some((op) => op.t === ahora);
}

repartirMeses();
encuadrar();
colorear();
pintar();

let desdeBoton = null;
let anchoAnterior = escena.clientWidth;
let altoAnterior = escena.clientHeight;
new ResizeObserver(() => {
  encuadrar();
  if (anchoAnterior !== escena.clientWidth || altoAnterior !== escena.clientHeight) pintar();
  altoAnterior = escena.clientHeight;
  anchoAnterior = escena.clientWidth;
}).observe(escena);
estrecha.addEventListener("change", () => { repartirMeses(); encuadrar(); pintar(); });
document.addEventListener("monera:cartera", (e) => { elegido = momentos.length - 1; pintar(e.detail.importe, desdeBoton); });
document.addEventListener("monera:tema", colorear);
meses.addEventListener("click", (e) => {
  const i = [...meses.children].indexOf(e.target.closest("button"));
  if (i < 0) return;
  elegido = i;
  decir();
});
$("#aportar").addEventListener("click", (e) => { desdeBoton = e.currentTarget; aportar("bitcoin", 500); desdeBoton = null; });
$("#reiniciar").addEventListener("click", () => { reiniciar(); $("#aportar").focus({ preventScroll: true }); });

/** Con las monedas ya posadas, las cifras recorren el año mes a mes. */
function repasar() {
  if (seccion.hidden || elegido !== momentos.length - 1) return;
  const ultimo = elegido;
  demostrar(seccion, {
    ms: 5600,
    paso(t) {
      const i = Math.round(ultimo * tramo(0.08, 0.92, t));
      if (i !== elegido) { elegido = i; decir(0, 380); }
    },
    acabar() { if (elegido !== ultimo && operaciones.some((op) => op.t === ahora)) elegido = ultimo; }
  });
}

async function entrar() {
  const letras = Promise.race([document.fonts?.ready, new Promise((sigue) => setTimeout(sigue, 700))]);
  const [puede] = await Promise.all([pilas?.lista ?? false, letras]);
  seccion.classList.toggle("sin-pilas", !puede);
  if (puede && !quieto.matches) await alVerEntero($(".contenido"));
  lista = true;
  if (!escena.clientWidth) return;
  if (!puede || quieto.matches) { encuadrar(); pintar(); return; }
  encuadrar();
  pilas.colocar(contar().alturas, { entrada: true });
  decir(0, 2600); // las cifras suben mientras se llenan los meses
  await pilas.reposo();
  repasar();
}
entrar();
