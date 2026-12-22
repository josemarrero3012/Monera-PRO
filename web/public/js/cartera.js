/*
 * La pantalla Cartera de la app, funcionando con datos de ejemplo: periodos, importes ocultos, desglose
 * y una compra nueva. Avisa con el evento «monera:cartera» cada vez que cambian las operaciones.
 */
import { DIA, MONEDAS, operacion, operacionesDeEjemplo, precio, serie } from "./datos.js";
import { variacion } from "./motor.js";
import { escala, linea, minigrafica } from "./curva.js";
import { euros, eurosConSigno, porcentaje, unidades } from "./formato.js";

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

function pintarTotal(valor) {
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
    const p = Math.min(1, Math.max(0, (t - inicio) / 700));
    destino.textContent = euros(desde + (valor - desde) * (1 - (1 - p) ** 3));
    if (p < 1) animacion = requestAnimationFrame(paso);
  };
  animacion = requestAnimationFrame(paso);
}

function pintarGrafica() {
  const ancho = grafica.clientWidth;
  const alto = grafica.clientHeight;
  if (!ancho) return;
  const y = escala(puntos.map((p) => p.valor), alto, 12, 22);
  const x = (i) => (i / (puntos.length - 1)) * (ancho - 22);
  const xy = puntos.map((p, i) => [x(i), y(p.valor)]);
  const [xf, yf] = xy[xy.length - 1];
  const d = linea(xy);
  grafica.innerHTML = `
    <defs><linearGradient id="relleno" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="var(--t-acento)" stop-opacity=".28"/><stop offset="1" stop-color="var(--t-acento)" stop-opacity="0"/>
    </linearGradient></defs>
    <path d="${d}L${xf} ${alto}L0 ${alto}Z" fill="url(#relleno)"/>
    <path class="trazo" d="${d}"/>
    <circle class="halo" cx="${xf}" cy="${yf}" r="8"/><circle class="punto" cx="${xf}" cy="${yf}" r="4"/>`;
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

  const ojo = $(".ojo");
  ojo.setAttribute("aria-pressed", ocultos);
  ojo.querySelector("use").setAttribute("href", ocultos ? "#i-ojo-tachado" : "#i-ojo");
  movil.querySelectorAll(".periodos button").forEach((b, i) => b.setAttribute("aria-pressed", PERIODOS[i] === periodo));
}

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
const leerImporte = () => Number(importe.value.trim().replace(/\./g, "").replace(",", "."));

function calcularCompra() {
  const id = formulario.elements.moneda.value;
  const n = leerImporte();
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
  const i = Math.round(((evento.clientX - caja.left) / (caja.width - 22)) * (puntos.length - 1));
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
