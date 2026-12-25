/*
 * La pantalla Cartera de la app, funcionando con datos de ejemplo: periodos, importes ocultos, desglose
 * y una compra nueva. Avisa con el evento «monera:cartera» cada vez que cambian las operaciones.
 */
import { DIA, MONEDAS, operacion, operacionesDeEjemplo, precio, serie } from "./datos.js";
import { variacion } from "./motor.js";
import { evolucion, minigrafica } from "./curva.js";
import { euros, eurosConSigno, eurosEnteros, leerNumero, porcentaje, unidades } from "./formato.js";
import { alVer, demostrar, rodar } from "./movimiento.js";
import { pila } from "./pila.js";
import { ir, volver } from "./recorrido.js";

const PERIODOS = [
  { texto: "24 h", nombre: "24 horas", dias: 1 },
  { texto: "7 días", nombre: "7 días", dias: 7 },
  { texto: "1 mes", nombre: "1 mes", dias: 30 },
  { texto: "1 año", nombre: "1 año", dias: 365 }
];
const COMPRABLES = Object.keys(MONEDAS);
const OCULTO = "••••";

const movil = document.querySelector("#cartera");
const $ = (s) => movil.querySelector(s);
const pantalla = $(".pantalla");
// La barra también puede estar en Mercado, Semana o Perfil al abrir un enlace.
const nueva = document.querySelector(".barra-app .nueva");
const grafica = $(".evolucion");
const sinMovimiento = matchMedia("(prefers-reduced-motion: reduce)");

export const ahora = Date.now();
export const operaciones = operacionesDeEjemplo(ahora);

let periodo = PERIODOS[3];
let peso = false;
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
  destino.classList.toggle("largo", valor >= 100000);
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
  const { inicial, aportacion, resultado, rentabilidad } = desglose;
  const fila = (texto, cantidad, clase) =>
    `<span class="${clase}"><span>${texto}</span><b>${privado(euros(Math.abs(cantidad)))}</b></span>`;
  $(".partes").innerHTML = `<strong>${resultado < 0 ? "↘" : "↗"} ${porcentaje(rentabilidad ?? 0)}</strong>`
    + fila("Tenías", inicial, "puesto")
    + (aportacion ? fila("Pusiste", aportacion, "puesto") : "")
    + fila(resultado < 0 ? "Perdiste" : "Ganaste", resultado, resultado < 0 ? "menos" : "ganado");
  pila($(".pila"), inicial + aportacion, resultado);
  $(".origen").setAttribute("aria-label", "Ver el desglose. " + [...$(".partes").children].map(n => [...n.childNodes].map(h => h.textContent).join(" ")).join(". "));
  $(".lectura-grafica").hidden = true;
}

function pintarComparacion() {
  const puesto = operaciones.reduce((suma, op) => suma + op.importe, 0);
  const nuevas = operaciones.filter(op => op.t === ahora);
  const [a, b] = document.querySelectorAll(".comparar dd");
  for (const [nodo, valor] of [[a, puesto], [b, desglose.final - puesto]]) {
    rodar(nodo, valor, v => privado(euros(v)));
    nodo.classList.toggle("largo", valor >= 100000);
  }
  document.querySelector("#deshacer").hidden = !nuevas.length;
  document.querySelector("#respuesta").textContent = nuevas.length
    ? "Las aportaciones aumentan 500 €. La ganancia no cambia."
    : "Una aportación nueva no modifica la ganancia.";
  $(".actualizado").textContent = new Date(ahora).toLocaleTimeString("es-ES", { hour: "2-digit", minute: "2-digit" });
}

function pintar() {
  const primera = operaciones[0].t;
  const desde = Math.max(ahora - periodo.dias * DIA, primera);
  puntos = serie(operaciones, desde, ahora, 110);
  desglose = variacion(puntos, operaciones);

  pintarTotal(desglose.final);
  pintarCambio();
  pintarComparacion();
  pintarGrafica();

  const earn = operaciones.reduce((s, op) => op.earn ? s + op.unidades * precio(op.id, 0) : s, 0);
  $(".earn b").textContent = privado(euros(earn));
  $(".earn small").textContent = Math.round(100 * earn / desglose.final) + " % de tu cartera";
  $(".activos").innerHTML = posiciones().map(({ id, u, valor }) => {
    const m = MONEDAS[id];
    const cambio = (precio(id, 0) / precio(id, 1) - 1) * 100;
    const mini = Array.from({ length: 16 }, (_, i) => precio(id, (15 - i) / 15));
    return `<li class="${signo(cambio)}"><a href="#cripto/${id}">
      <img src="img/cripto/${id}.webp" alt="" width="36" height="36">
      <span><strong>${m.nombre}</strong><small>${ocultos ? OCULTO : unidades(u)} ${m.simbolo}</small></span>
      ${minigrafica(mini, 46, 26)}
      <span class="valor"><b>${privado(euros(valor))}</b><small>${peso ? porcentaje(valor / desglose.final * 100).slice(1) : porcentaje(cambio)}</small></span></a></li>`;
  }).join("");

  pintarPanel();
  document.querySelector("#n-operaciones").textContent = operaciones.filter(op => !op.earn).length;
  document.querySelector("#historial ul").innerHTML = operaciones.filter(op => !op.earn).reverse().map(op =>
    `<li><img width="34" height="34" src="img/cripto/${op.id}.webp" alt="">
    <span><strong>Compra de ${MONEDAS[op.id].nombre}</strong><small>${new Date(op.t).toLocaleDateString("es-ES")}</small></span>
    <b>${privado(euros(op.importe))}</b></li>`).join("");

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
  girar.textContent = si ? "Ver importes" : "Ver cantidades";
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

export function cerrarHoja(foco = false) {
  movil.querySelectorAll(".hoja").forEach((h) => { h.hidden = true; });
  pantalla.inert = false;
  movil.classList.remove("con-hoja");
  if (foco) origenHoja?.focus({ preventScroll: true });
}

function abrirDesglose() {
  const d = desglose;
  $("#desglose h3").textContent = `Cambio en ${periodo.nombre}`;
  $("#desglose dl").innerHTML = `
    <div><dt>Saldo inicial</dt><dd>${privado(euros(d.inicial))}</dd></div>
    <div><dt>Aportación neta</dt><dd>${privado(eurosConSigno(d.aportacion))}</dd></div>
    <div><dt>Resultado (${porcentaje(d.rentabilidad ?? 0)})</dt><dd class="${signo(d.resultado)}">${privado(eurosConSigno(d.resultado))}</dd></div>
    <div><dt>Saldo actual</dt><dd>${privado(euros(d.final))}</dd></div>`;
  abrirHoja($("#desglose"), $(".origen"));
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
  aportar(compra.id, compra.n);
  if (history.state?.anterior === "#cartera" || history.state?.anterior === "#dentro") volver();
  else ir("#cartera", true);
});

/** Apunta una compra hecha ahora mismo. */
export function aportar(id, importe) {
  $(".deslizable").scrollTop = 0;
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
  const lectura = $(".lectura-grafica");
  lectura.hidden = false;
  lectura.textContent = `${fecha(punto.t)}: ${euros(punto.valor)}`;
}

/* ── Arranque ── */

$(".periodos").innerHTML = PERIODOS.map((p) => `<button type="button">${p.texto}</button>`).join("");
$(".periodos").addEventListener("click", (e) => {
  const i = [...e.currentTarget.children].indexOf(e.target.closest("button"));
  if (i < 0) return;
  periodo = PERIODOS[i];
  $(".deslizable").scrollTop = 0;
  pintar();
});
$(".ojo").addEventListener("click", () => { ocultos = !ocultos; pintar(); });
$("#peso").addEventListener("click", e => {
  peso = !peso;
  e.currentTarget.textContent = peso ? "Peso en cartera ⇄" : "Cambio 24 h ⇄";
  pintar();
});
$(".origen").addEventListener("click", () => ir("#desglose"));
nueva.addEventListener("click", () => ir("#compra"));
movil.querySelectorAll(".cerrar").forEach(b => b.addEventListener("click", volver));
export function abrir(hoja, moneda) {
  if (hoja === "desglose") return abrirDesglose();
  formulario.elements.moneda.value = COMPRABLES.includes(moneda) ? moneda : COMPRABLES[0];
  calcularCompra();
  abrirHoja($("#compra"), nueva);
}
document.querySelector("#sumar").addEventListener("click", () => aportar("bitcoin", 500));
document.querySelector("#deshacer").addEventListener("click", () => {
  reiniciar();
  document.querySelector("#sumar").focus();
});
grafica.addEventListener("pointermove", e => { if (grafica.hasPointerCapture(e.pointerId)) leerPunto(e); });
grafica.addEventListener("pointerdown", e => { grafica.setPointerCapture(e.pointerId); leerPunto(e); });
grafica.addEventListener("lostpointercapture", () => { $(".lectura-grafica").hidden = true; });

pintar();
const observadorGrafica = new ResizeObserver(pintarGrafica);
observadorGrafica.observe(grafica);

// En el mercado, cada posición gira de unidades a euros una sola vez.
let tocado = false;
girar.addEventListener("click", () => { tocado = true; });
if (!sinMovimiento.matches) enCripto(true);
alVer(panel, () => setTimeout(() => { if (!tocado) enCripto(false); }, 450));

/* ── Al llegar, la cartera pasa sola por los periodos: se ve cómo cambia de dónde sale el total ── */

alVer(movil, () => {
  if (operaciones.some((op) => op.t === ahora) || desplegada()) return;
  const botones = [...$(".periodos").children];
  const pasos = [[2, 0.22], [1, 0.48], [3, 0.76]];
  demostrar(document.querySelector("#dentro"), {
    ms: 6800,
    paso(t) {
      if (pasos.length && t >= pasos[0][1]) botones[pasos.shift()[0]].click();
    }
  });
});
function desplegada() { return Boolean(movil.querySelector(".hoja:not([hidden])")); }
