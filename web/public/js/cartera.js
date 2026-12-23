/*
 * La pantalla Cartera de la app, funcionando con datos de ejemplo: periodos, importes ocultos, desglose
 * y una compra nueva. Avisa con el evento «monera:cartera» cada vez que cambian las operaciones.
 */
import { DIA, MONEDAS, operacion, operacionesDeEjemplo, precio, serie } from "./datos.js";
import { variacion } from "./motor.js";
import { evolucion, minigrafica } from "./curva.js";
import { euros, eurosConSigno, eurosEnteros, leerNumero, porcentaje, unidades } from "./formato.js";
import { alVer } from "./movimiento.js";

const PERIODOS = [
  { texto: "24 h", nombre: "24 horas", dias: 1 },
  { texto: "7 días", nombre: "7 días", dias: 7 },
  { texto: "1 mes", nombre: "1 mes", dias: 30 },
  { texto: "1 año", nombre: "1 año", dias: 365 }
];
const COMPRABLES = ["bitcoin", "ethereum", "solana", "chainlink"];
const OCULTO = "••••";

const movil = document.querySelector("#cartera");
const $ = (s) => movil.querySelector(s);
const pantalla = $(".pantalla");
const grafica = $(".evolucion");
const sinMovimiento = matchMedia("(prefers-reduced-motion: reduce)");

export const ahora = Date.now();
export const operaciones = operacionesDeEjemplo(ahora);

let periodo = PERIODOS[3];
let ocultos = false;
let puntos = [];
let desglose = null;
let totalPintado = null;
let animacion = 0;

const privado = (texto) => (ocultos ? `${OCULTO} €` : texto);
const signo = (n) => (n < -0.004 ? "baja" : "sube");
const fecha = (t) => new Date(t).toLocaleDateString("es-ES", periodo.dias === 1
  ? { hour: "2-digit", minute: "2-digit" }
  : periodo.dias === 365 ? { day: "numeric", month: "short", year: "numeric" } : { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" });

function posiciones() {
  const porMoneda = new Map();
  for (const op of operaciones) {
    if (op.earn) continue;
    porMoneda.set(op.id, (porMoneda.get(op.id) ?? 0) + op.unidades);
  }
  return [...porMoneda]
    .map(([id, u]) => ({ id, u, valor: u * precio(id, 0) }))
    .sort((a, b) => b.valor - a.valor);
}

function pintarTotal(valor, ms = 700) {
  const destino = $(".total");
  cancelAnimationFrame(animacion);
  const desde = totalPintado ?? valor;
  totalPintado = valor;
  if (ocultos || desde === valor || sinMovimiento.matches) {
    destino.textContent = privado(euros(valor));
    return;
  }
  const inicio = performance.now();
  const paso = (t) => {
    const p = Math.min(1, Math.max(0, (t - inicio) / ms));
    destino.textContent = euros(desde + (valor - desde) * (1 - (1 - p) ** 3));
    if (p < 1) animacion = requestAnimationFrame(paso);
  };
  animacion = requestAnimationFrame(paso);
}

function pintarGrafica() {
  evolucion(grafica, puntos.map((p) => p.valor));
  grafica.setAttribute("aria-label", ocultos ? "Evolución de la cartera, con los importes ocultos"
    : `Evolución en ${periodo.nombre}: de ${euros(puntos[0].valor)} a ${euros(puntos[puntos.length - 1].valor)}`);
}

function pintarCambio() {
  const { aportacion, resultado, rentabilidad } = desglose;
  const cambio = $(".cambio");
  cambio.className = `cambio ${signo(resultado)}`;
  cambio.textContent = `${ocultos ? OCULTO : eurosConSigno(resultado)} (${porcentaje(rentabilidad ?? 0)})`;
  $(".aportacion").textContent = aportacion > 0 ? `Resultado, aparte de ${privado(euros(aportacion))} que aportaste` : "Sin aportaciones en este periodo";
}

function pintar() {
  const primera = operaciones[0].t;
  const desde = Math.max(ahora - periodo.dias * DIA, primera);
  puntos = serie(operaciones, desde, ahora, 110);
  desglose = variacion(puntos, operaciones);

  pintarTotal(desglose.final);
  pintarCambio();
  pintarGrafica();

  $(".earn b").textContent = privado(euros(operaciones.reduce((s, op) => (op.earn ? s + op.unidades * precio(op.id, 0) : s), 0)));
  $(".activos").innerHTML = posiciones().map(({ id, u, valor }) => {
    const m = MONEDAS[id];
    const cambio = (precio(id, 0) / precio(id, 1) - 1) * 100;
    const mini = Array.from({ length: 16 }, (_, i) => precio(id, (15 - i) / 15));
    return `<li class="${signo(cambio)}">
      <img src="img/cripto/${id}.webp" alt="" width="36" height="36">
      <span><strong>${m.nombre}</strong><small>${ocultos ? OCULTO : unidades(u)} ${m.simbolo}</small></span>
      ${minigrafica(mini, 46, 26)}
      <span class="valor"><b>${privado(euros(valor))}</b><small>${porcentaje(cambio)}</small></span></li>`;
  }).join("");

  pintarPanel();

  const ojo = $(".ojo");
  ojo.setAttribute("aria-pressed", ocultos);
  ojo.querySelector("use").setAttribute("href", ocultos ? "#i-ojo-tachado" : "#i-ojo");
  movil.querySelectorAll(".periodos button").forEach((b, i) => b.setAttribute("aria-pressed", PERIODOS[i] === periodo));
}

/* ── El panel de al lado: cada cripto se da la vuelta y enseña lo que vale en euros ── */

const panel = document.querySelector(".panel-cambio");
const girar = document.querySelector("#girar");

function pintarPanel() {
  const earn = operaciones.filter((op) => op.earn).map((op) => ({ id: op.id, u: op.unidades, valor: op.unidades * precio(op.id, 0) }));
  const filas = [...posiciones(), ...earn].sort((a, b) => b.valor - a.valor);
  panel.innerHTML = filas.map(({ id, u, valor }, i) => `<li style="--i:${i}"><img src="img/cripto/${id}.webp" alt="${MONEDAS[id].nombre}" width="56" height="56">
    <span class="ficha"><b>${ocultos ? OCULTO : unidades(u)} ${MONEDAS[id].simbolo}</b><b>${ocultos ? `${OCULTO} €` : eurosEnteros(valor)}</b></span></li>`).join("");
}

function enCripto(si) {
  panel.classList.toggle("en-cripto", si);
  girar.textContent = si ? "Pasarlo a euros" : "Verlo en cripto";
}
girar.addEventListener("click", () => enCripto(!panel.classList.contains("en-cripto")));

/* ── Hojas inferiores ── */

let origenHoja = null;

function abrirHoja(hoja, origen) {
  origenHoja = origen;
  hoja.hidden = false;
  pantalla.inert = true;
  movil.classList.add("con-hoja");
  hoja.querySelector("h3").focus({ preventScroll: true });
}

function cerrarHoja() {
  movil.querySelectorAll(".hoja").forEach((h) => { h.hidden = true; });
  pantalla.inert = false;
  movil.classList.remove("con-hoja");
  origenHoja?.focus({ preventScroll: true });
}

function abrirDesglose(evento) {
  const d = desglose;
  $("#desglose h3").textContent = `Cambio en ${periodo.nombre}`;
  $("#desglose dl").innerHTML = `
    <div><dt>Saldo inicial</dt><dd>${privado(euros(d.inicial))}</dd></div>
    <div><dt>Aportación neta</dt><dd>${privado(eurosConSigno(d.aportacion))}</dd></div>
    <div><dt>Resultado (${porcentaje(d.rentabilidad ?? 0)})</dt><dd class="${signo(d.resultado)}">${privado(eurosConSigno(d.resultado))}</dd></div>
    <div><dt>Saldo actual</dt><dd>${privado(euros(d.final))}</dd></div>`;
  abrirHoja($("#desglose"), evento.currentTarget);
}

/* ── Nueva compra ── */

const formulario = $("#compra form");
const importe = $("#importe");

function calcularCompra() {
  const id = formulario.elements.moneda.value;
  const n = leerNumero(importe.value);
  const valido = Number.isFinite(n) && n > 0 && n <= 1_000_000;
  importe.setAttribute("aria-invalid", !valido);
  $("#calculo").textContent = valido
    ? `Son ${unidades(n / precio(id, 0))} ${MONEDAS[id].simbolo}, a ${euros(precio(id, 0))} la unidad.`
    : "Escribe un importe entre 1 y 1.000.000 €.";
  return valido ? { id, n } : null;
}

$(".monedas").innerHTML = COMPRABLES.map((id, i) => `
  <label><input type="radio" name="moneda" value="${id}" ${i ? "" : "checked"}>
  <span><img src="img/cripto/${id}.webp" alt="" width="28" height="28">${MONEDAS[id].simbolo}<span class="solo-lector"> ${MONEDAS[id].nombre}</span></span></label>`).join("");

formulario.addEventListener("input", calcularCompra);
formulario.addEventListener("submit", (e) => {
  e.preventDefault();
  const compra = calcularCompra();
  if (!compra) { importe.focus(); return; }
  cerrarHoja();
  aportar(compra.id, compra.n);
});

/** Apunta una compra hecha ahora mismo. */
export function aportar(id, importe) {
  operaciones.push(operacion(id, 0, importe, ahora));
  pintar();
  document.dispatchEvent(new CustomEvent("monera:cartera", { detail: { importe } }));
}

/** Quita las compras hechas en la demo y deja la cartera como al principio. */
export function reiniciar() {
  operaciones.splice(0, operaciones.length, ...operaciones.filter((op) => op.t < ahora));
  pintar();
  document.dispatchEvent(new CustomEvent("monera:cartera", { detail: { importe: 0 } }));
}

/* ── Lectura de la gráfica con el dedo o el ratón ── */

function leerPunto(evento) {
  if (ocultos) return;
  const caja = grafica.getBoundingClientRect();
  const i = Math.round(((evento.clientX - caja.left) / (caja.width - (22 * caja.height) / 104)) * (puntos.length - 1));
  const punto = puntos[Math.min(puntos.length - 1, Math.max(0, i))];
  const lectura = $(".aportacion");
  lectura.textContent = `${fecha(punto.t)}: ${euros(punto.valor)}`;
}

/* ── Arranque ── */

$(".periodos").innerHTML = PERIODOS.map((p) => `<button type="button">${p.texto}</button>`).join("");
$(".periodos").addEventListener("click", (e) => {
  const i = [...e.currentTarget.children].indexOf(e.target.closest("button"));
  if (i < 0) return;
  periodo = PERIODOS[i];
  pintar();
});
$(".ojo").addEventListener("click", () => { ocultos = !ocultos; pintar(); });
$(".info").addEventListener("click", abrirDesglose);
$(".nueva").addEventListener("click", (e) => { calcularCompra(); abrirHoja($("#compra"), e.currentTarget); });
movil.querySelectorAll(".cerrar").forEach((b) => b.addEventListener("click", cerrarHoja));
movil.addEventListener("keydown", (e) => { if (e.key === "Escape" && pantalla.inert) cerrarHoja(); });
grafica.addEventListener("pointermove", leerPunto);
grafica.addEventListener("pointerdown", leerPunto);
grafica.addEventListener("pointerleave", pintarCambio);

pintar();
const observadorGrafica = new ResizeObserver(pintarGrafica);
observadorGrafica.observe(grafica);

// Al llegar, lo que hay está en cripto. Se da la vuelta fila a fila mientras el total del móvil sube hasta la suma
if (!sinMovimiento.matches) enCripto(true);
alVer(panel, () => setTimeout(() => {
  enCripto(false);
  if (ocultos) return;
  totalPintado = 0;
  pintarTotal(desglose.final, 1300);
}, 450));
