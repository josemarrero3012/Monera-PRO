/*
 * «Mis alertas» y «Nueva alerta» de la app, con un mando que mueve el mercado para ver saltar los avisos.
 * El detalle de la moneda enlaza a #alerta/moneda.
 */
import { ir, volver } from "./recorrido.js";
import { MONEDAS, precio } from "./datos.js";
import { cumplida, posicion, revisar } from "./calculos.js";
import { euros, eurosEnteros, leerNumero, porcentaje } from "./formato.js";
import { operaciones } from "./cartera.js";
import { crearMarcha } from "./marcha.js";
import { alVer, demostrar, tramo } from "./movimiento.js";

const movil = document.querySelector("#movil-avisos");
const $ = (s) => movil.querySelector(s);
const lista = $(".mis-alertas");
const nueva = $(".nueva-alerta");
const formulario = $("form");
const mercado = document.querySelector("#mercado");
const buzon = $(".buzon");
const marcha = crearMarcha(document.querySelector(".marcha"), mercado);

const TIPOS = [["precio", "Precio"], ["variacion", "Subida o caída %"], ["medio", "Mi precio medio"], ["cartera", "Mi cartera"], ["staking", "Staking"]];
const ETIQUETA = { precio: "Precio en euros", variacion: "Porcentaje", cartera: "Valor total de tu cartera", staking: "Valor objetivo" };

const factor = () => 1 + Number(mercado.value) / 100;
const cotizacion = (id) => precio(id, 0) * factor();
const sumar = (ops) => ops.reduce((s, op) => s + op.unidades * cotizacion(op.id), 0);
const umbral = (n) => (Number.isInteger(n) ? eurosEnteros(n) : euros(n));
const pct = (n) => `${String(n).replace(".", ",")}\u00A0%`;

function valorDe({ tipo, moneda }) {
  if (tipo === "cartera") return sumar(operaciones);
  if (tipo === "staking") return sumar(operaciones.filter((op) => op.earn));
  return cotizacion(moneda);
}

function crear(datos) {
  const alerta = { estado: "activa", unaVez: true, ...datos };
  alerta.dentro = cumplida(alerta, valorDe(alerta));
  return alerta;
}

const alertas = [
  crear({ tipo: "precio", moneda: "bitcoin", arriba: false, umbral: 70_000 }),
  crear({ tipo: "variacion", moneda: "solana", arriba: true, cuanto: 5, umbral: precio("solana", 0) * 1.05 }),
  crear({ tipo: "medio", moneda: "ethereum", arriba: false, umbral: posicion(operaciones, "ethereum").medio }),
  crear({ tipo: "cartera", arriba: true, umbral: 4_000 })
];

/* ── Textos de la app ── */

const nombre = (a) => MONEDAS[a.moneda]?.nombre;

const titulo = (a) => ({
  precio: () => `${nombre(a)} ${a.arriba ? "supera" : "baja de"} ${umbral(a.umbral)}`,
  variacion: () => `${nombre(a)} ${a.arriba ? "sube" : "cae"} un ${pct(a.cuanto)}`,
  medio: () => `${nombre(a)} llega a mi precio medio`,
  staking: () => `Staking ${nombre(a)} vale ${umbral(a.umbral)}`,
  cartera: () => `Mi cartera ${a.arriba ? "alcanza" : "baja de"} ${umbral(a.umbral)}`
})[a.tipo]();

function detalle(a) {
  if (a.estado === "avisada") return `Avisada hoy a las ${a.hora} · enviado · en pausa`;
  if (a.estado === "pausada") return "Pausada";
  const v = valorDe(a);
  return {
    precio: () => (a.dentro ? `Ahora ${euros(v)}` : `Ahora ${euros(v)} · faltan ${porcentaje((a.umbral / v - 1) * 100).slice(1)}`),
    variacion: () => `Avisa a ${umbral(a.umbral)} · ahora ${euros(v)}`,
    medio: () => `Precio medio ${umbral(a.umbral)} · ahora ${euros(v)}`,
    staking: () => `Ahora ${euros(v)}`,
    cartera: () => `Ahora ${euros(v)} · se revisa cada 15 min`
  }[a.tipo]();
}

const notificacion = (a) => ({
  precio: () => [`${nombre(a)} ha ${a.arriba ? "superado los" : "bajado de"} ${umbral(a.umbral)}`, `Ahora está a ${euros(valorDe(a))}.`],
  variacion: () => [`${nombre(a)} ha ${a.arriba ? "subido" : "caído"} un ${pct(a.cuanto)}`, `Ahora está a ${euros(valorDe(a))}.`],
  medio: () => [`${nombre(a)} ha llegado a tu precio medio`, `Tu precio medio es ${umbral(a.umbral)}. Ahora está a ${euros(valorDe(a))}.`],
  staking: () => [`Tu staking en ${nombre(a)} ${a.arriba ? "ya vale" : "ha bajado de"} ${umbral(a.umbral)}`, `Ahora vale ${euros(valorDe(a))}.`],
  cartera: () => [`Tu cartera ha ${a.arriba ? "alcanzado los" : "bajado de"} ${umbral(a.umbral)}`, `Ahora vale ${euros(valorDe(a))}.`]
})[a.tipo]();

const logo = (a) => (a.tipo === "cartera" ? `<span class="letra" aria-hidden="true">€</span>`
  : `<img src="img/cripto/${a.moneda}.webp" alt="" width="40" height="40">`);

/* ── Mis alertas ── */

function pintar() {
  const vivas = alertas.filter((a) => a.estado === "activa").length;
  $(".cuantas").textContent = vivas;
  $(".cuantas-texto").textContent = vivas === 1 ? "precio vigilado" : "precios vigilados";
  document.querySelector(".insignia").textContent = vivas || "";
  const fila = (a) => `<li>${logo(a)}<span><strong>${titulo(a)}</strong><small>${detalle(a)}</small></span>
    <button class="interruptor" type="button" role="switch" aria-checked="${a.estado === "activa"}" aria-label="${titulo(a)}" data-i="${alertas.indexOf(a)}"></button></li>`;
  const bloque = (texto, filas) => (filas.length ? `<h3>${texto}</h3><ul class="t-panel">${filas.map(fila).join("")}</ul>` : "");
  $(".listas").innerHTML = bloque("Activas", alertas.filter((a) => a.estado !== "avisada")) + bloque("Ya avisadas", alertas.filter((a) => a.estado === "avisada"));

  const v = Number(mercado.value);
  document.querySelector("#mercado-texto").textContent = v ? porcentaje(v).replace(/,00/, "") : "0\u00A0%";
  mercado.setAttribute("aria-valuetext", `${porcentaje(v)}, Bitcoin a ${euros(cotizacion("bitcoin"))}`);
  // En el ejemplo todo se mueve a la vez, así que cada alerta está a un tanto por ciento de aquí
  marcha.pintar(v, alertas.map((a) => ({
    logo: logo(a), estado: a.estado, texto: a.tipo === "variacion" ? `${a.arriba ? "+" : "−"}${pct(a.cuanto)}` : umbral(Math.round(a.umbral)),
    a: (a.umbral / (valorDe(a) / factor()) - 1) * 100
  })));
}

$(".listas").addEventListener("click", (e) => {
  const boton = e.target.closest(".interruptor");
  if (!boton) return;
  const a = alertas[boton.dataset.i];
  a.estado = a.estado === "activa" ? "pausada" : "activa";
  pintar();
  $(`[data-i="${boton.dataset.i}"]`).focus({ preventScroll: true });
});

let recogida = 0;
function mover() {
  const saltan = alertas.filter((a) => revisar(a, valorDe(a)));
  if (saltan.length) {
    const hora = new Date().toLocaleTimeString("es-ES", { hour: "2-digit", minute: "2-digit" });
    saltan.forEach((a) => { a.hora = hora; });
    buzon.innerHTML = saltan.slice(-2).map((a) => {
      const [t, cuerpo] = notificacion(a);
      return `<li><img src="img/logo.svg" alt="" width="34" height="34"><span><small>Monera · ahora</small><strong>${t}</strong><span>${cuerpo}</span></span></li>`;
    }).join("");
    clearTimeout(recogida);
    recogida = setTimeout(() => { buzon.innerHTML = ""; }, 7000);
  }
  pintar();
}
mercado.addEventListener("input", mover);
buzon.addEventListener("click", () => { buzon.innerHTML = ""; });

/* ── Nueva alerta ── */

const campo = $("#umbral");
const leer = () => ({
  tipo: formulario.elements.tipo.value,
  moneda: formulario.elements.tipo.value === "staking" ? "bittensor" : formulario.elements.cripto.value,
  arriba: formulario.elements.sentido.value === "arriba",
  numero: leerNumero(campo.value)
});

/** Un umbral de partida con sentido: un 5 % más allá del valor de ahora, en números redondos. */
function proponer() {
  const { tipo, moneda, arriba } = leer();
  if (tipo === "variacion") { campo.value = "5"; return; }
  const v = valorDe({ tipo, moneda }) * (arriba ? 1.05 : 0.95);
  const paso = 10 ** Math.floor(Math.log10(v) - 1);
  const redondo = (arriba ? Math.ceil(v / paso) : Math.floor(v / paso)) * paso;
  campo.value = redondo.toLocaleString("es-ES", { useGrouping: "always", maximumFractionDigits: 2 });
}

function preparada() {
  const { tipo, moneda, arriba, numero } = leer();
  const ahora = valorDe({ tipo, moneda });
  if (tipo === "medio") {
    const { medio } = posicion(operaciones, moneda);
    return { tipo, moneda, arriba: ahora < medio, umbral: medio };
  }
  if (!Number.isFinite(numero) || numero <= 0 || numero > (tipo === "variacion" ? 90 : 100_000_000)) return null;
  if (tipo === "variacion") return { tipo, moneda, arriba, cuanto: numero, umbral: ahora * (1 + (arriba ? numero : -numero) / 100) };
  return { tipo, moneda, arriba, umbral: numero };
}

function pintarFormulario() {
  const { tipo, moneda, arriba } = leer();
  const ahora = valorDe({ tipo, moneda });
  const a = preparada();
  const n = MONEDAS[moneda].nombre;
  $(".elegir-cripto").hidden = tipo === "cartera" || tipo === "staking";
  $(".elegir-cripto img").src = `img/cripto/${moneda}.webp`;
  $(".elegir-cripto small").textContent = `Ahora ${euros(cotizacion(moneda))}`;
  $(".sentido").hidden = tipo === "medio";
  $(".s-arriba").textContent = tipo === "variacion" ? "Suba" : "Supere";
  $(".s-abajo").textContent = tipo === "variacion" ? "Caiga" : "Baje de";
  $(".umbral").hidden = tipo === "medio";
  $(".umbral label").textContent = ETIQUETA[tipo] ?? "";
  $(".umbral i").textContent = tipo === "variacion" ? "%" : "€";
  campo.setAttribute("aria-invalid", !a);

  const lejos = a && (a.umbral / ahora - 1) * 100;
  $(".pista").textContent = !a ? (tipo === "variacion" ? "Escribe un porcentaje entre 0 y 90." : "Escribe un importe en euros.")
    : tipo === "medio" ? `Se actualiza solo si compras o vendes más ${MONEDAS[moneda].simbolo}`
    : tipo === "variacion" ? `Desde el precio de ahora: avisará a ${umbral(a.umbral)}`
    : cumplida(a, ahora) ? `Ya está por ${arriba ? "encima" : "debajo"}: elige un valor más ${arriba ? "alto" : "bajo"}`
    : tipo === "precio" ? `Un ${porcentaje(lejos).slice(1)} por ${lejos > 0 ? "encima" : "debajo"} del precio actual`
    : `Ahora vale ${euros(ahora)}${tipo === "cartera" ? " · incluye Earn" : ""}`;

  $(".resumen-aviso").textContent = !a ? "Falta decir cuándo quieres el aviso." : {
    precio: () => `Te avisaremos cuando ${n} ${arriba ? "supere los" : "baje de"} ${umbral(a.umbral)}.`,
    variacion: () => `Te avisaremos cuando ${n} ${arriba ? "suba" : "caiga"} un ${pct(a.cuanto)} desde ahora (${euros(ahora)}).`,
    medio: () => `Te avisaremos cuando ${n} vuelva a tu precio medio de compra (${umbral(a.umbral)}). Ahora está a ${euros(ahora)}.`,
    cartera: () => `Te avisaremos cuando tu cartera, con Earn incluido, ${arriba ? "alcance los" : "baje de"} ${umbral(a.umbral)}.`,
    staking: () => `Te avisaremos cuando tu staking en Bittensor ${arriba ? "valga" : "baje de"} ${umbral(a.umbral)}.`
  }[tipo]();
}

export function abrirFormulario(moneda) {
  if (moneda) {
    formulario.elements.tipo.value = "precio";
    formulario.elements.cripto.value = moneda;
  }
  proponer();
  pintarFormulario();
  buzon.innerHTML = "";
  lista.hidden = true;
  nueva.hidden = false;
  document.querySelector("#avisos").classList.add("escribiendo");
  nueva.querySelector("h3").focus({ preventScroll: true });
}

export function cerrarFormulario(foco) {
  nueva.hidden = true;
  document.querySelector("#avisos").classList.remove("escribiendo");
  lista.hidden = false;
  if (foco) $(".abrir-alerta").focus({ preventScroll: true });
}

$(".tipos").innerHTML = TIPOS.map(([id, texto], i) =>
  `<label><input type="radio" name="tipo" value="${id}" ${i ? "" : "checked"}><span>${texto}</span></label>`).join("");
formulario.elements.cripto.innerHTML = Object.entries(MONEDAS).map(([id, m]) => `<option value="${id}">${m.nombre}</option>`).join("");

formulario.addEventListener("input", (e) => {
  if (["tipo", "cripto", "sentido"].includes(e.target.name)) proponer();
  pintarFormulario();
});
formulario.addEventListener("submit", (e) => {
  e.preventDefault();
  const datos = preparada();
  if (!datos) { campo.focus(); return; }
  alertas.unshift(crear({ ...datos, unaVez: $("#una-vez").getAttribute("aria-checked") === "true" }));
  pintar();
  if (history.state?.anterior === "#avisos") volver();
  else ir("#avisos", true);
  $(".mis-alertas .deslizable").scrollTop = 0;
});
$("#una-vez").addEventListener("click", (e) => {
  const b = e.currentTarget;
  b.setAttribute("aria-checked", b.getAttribute("aria-checked") !== "true");
});
$(".abrir-alerta").addEventListener("click", () => ir("#alerta"));
$(".volver").addEventListener("click", volver);
document.addEventListener("monera:cartera", mover);

pintar();

/* ── Al llegar al bloque, el mercado cae solo hasta que salta el primer aviso y vuelve a su sitio ── */

const bloque = document.querySelector("#avisos");
alVer(movil, () => {
  if (Number(mercado.value) || !nueva.hidden || alertas.some(a => a.estado !== "activa")) return;
  const antes = alertas.map((a) => ({ ...a }));
  let tocado = true;
  buzon.ariaLive = "off";
  demostrar(bloque, {
    ms: 4600,
    paso(t) {
      const valor = Math.round(-11 * (tramo(0, 0.36, t) - tramo(0.84, 1, t)));
      if (valor !== Number(mercado.value) && t < 1) { mercado.value = valor; t < 0.8 ? mover() : pintar(); }
      if (t === 1) tocado = false;
    },
    acabar() {
      buzon.ariaLive = null;
      if (tocado && !bloque.hidden) return; // quien lo toca sigue desde donde está
      mercado.value = 0;
      alertas.forEach((a, i) => Object.assign(a, antes[i]));
      buzon.innerHTML = "";
      pintar();
    }
  });
});
