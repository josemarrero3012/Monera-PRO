// El detalle de una cripto: precio, periodos, tu posición y el rango del día. La curva se repite a todo el ancho del bloque.
import { DIA, MONEDAS, precio } from "./datos.js";
import { posicion } from "./calculos.js";
import { escala, evolucion, linea } from "./curva.js";
import { euros, eurosConSigno, porcentaje, unidades } from "./formato.js";
import { ahora, operaciones } from "./cartera.js";

const bloque = document.querySelector("#cripto");
const $ = (s) => bloque.querySelector(s);
const PERIODOS = [["24 h", 1], ["7 días", 7], ["1 mes", 30], ["1 año", 365]];
const MUESTRAS = 140;
const sinMovimiento = matchMedia("(prefers-reduced-motion: reduce)");

const seguidas = new Set();
let moneda = "bitcoin";
let dias = 30;
let valores = [];

const fila = (nombre, valor, clase = "") => `<div><dt>${nombre}</dt><dd class="${clase}">${valor}</dd></div>`;
const signo = (n) => (n < 0 ? "baja" : "sube");
const instante = (d) => new Date(ahora - d * DIA).toLocaleDateString("es-ES", dias === 1 ? { hour: "2-digit", minute: "2-digit" }
  : dias === 365 ? { day: "numeric", month: "short", year: "numeric" } : { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" });

function pintarCambio() {
  const cambio = valores[MUESTRAS - 1] - valores[0];
  const p = $(".cambio");
  p.className = `cambio ${signo(cambio)}`;
  p.textContent = `${eurosConSigno(cambio)} (${porcentaje((cambio / valores[0]) * 100)})`;
}

function pintarPosicion() {
  const m = MONEDAS[moneda];
  const p = posicion(operaciones, moneda);
  $(".posicion").innerHTML = fila("Unidades", `${unidades(p.unidades)} ${m.simbolo}`)
    + (p.enEarn ? fila("En Earn", `${unidades(p.enEarn)} ${m.simbolo}`) : "")
    + fila("Valor actual", euros(p.valor))
    + fila("Coste medio", euros(p.medio))
    + fila("Ganancia latente", `${eurosConSigno(p.latente)} (${porcentaje(p.porcentaje)})`, signo(p.latente));
}

function pintarCurva() {
  const pocos = Array.from({ length: 60 }, (_, i) => precio(moneda, dias * (1 - i / 59)));
  const y = escala(pocos, 100, 3, 12);
  const d = linea(pocos.map((v, i) => [(i / 59) * 1000, y(v)]));
  const curva = $(".curva-grande");
  curva.innerHTML = `<path class="bajo" d="${d}L1000 100L0 100Z"/><path class="trazo" d="${d}" vector-effect="non-scaling-stroke"/>`;
  if (!sinMovimiento.matches) curva.animate([{ clipPath: "inset(0 100% 0 0)" }, { clipPath: "inset(0 0 0 0)" }], { duration: 700, easing: "cubic-bezier(.3,.7,.2,1)" });
}

function pintar() {
  const m = MONEDAS[moneda];
  valores = Array.from({ length: MUESTRAS }, (_, i) => precio(moneda, dias * (1 - i / (MUESTRAS - 1))));
  $(".cab img").src = `img/cripto/${moneda}.webp`;
  $(".cab h3").textContent = m.nombre;
  $(".de").textContent = `Precio de ${m.simbolo}`;
  $(".total").textContent = euros(m.hoy);
  pintarCambio();
  evolucion($(".evolucion"), valores);
  $(".evolucion").setAttribute("aria-label", `Precio de ${m.nombre}: de ${euros(valores[0])} a ${euros(m.hoy)}`);
  pintarCurva();
  pintarPosicion();

  const dia = Array.from({ length: 97 }, (_, i) => precio(moneda, i / 96));
  const min = Math.min(...dia);
  const max = Math.max(...dia);
  $(".rango").style.setProperty("--en", (m.hoy - min) / (max - min));
  $(".rango-min").textContent = euros(min);
  $(".rango-max").textContent = euros(max);

  const seguida = seguidas.has(moneda);
  $(".estrella").setAttribute("aria-pressed", seguida);
  $(".estrella").setAttribute("aria-label", `Seguir ${m.nombre}`);
  bloque.querySelectorAll(".periodos button").forEach((b, i) => b.setAttribute("aria-pressed", PERIODOS[i][1] === dias));
}

$(".nombres").innerHTML = Object.entries(MONEDAS).map(([id, m]) =>
  `<label><input type="radio" name="detalle" value="${id}" ${id === moneda ? "checked" : ""}><span>${m.nombre}</span></label>`).join("");
$(".nombres").addEventListener("change", (e) => {
  moneda = e.target.value;
  $(".deslizable").scrollTop = 0;
  pintar();
});
$(".periodos").innerHTML = PERIODOS.map(([texto]) => `<button type="button">${texto}</button>`).join("");
$(".periodos").addEventListener("click", (e) => {
  const i = [...e.currentTarget.children].indexOf(e.target.closest("button"));
  if (i < 0) return;
  dias = PERIODOS[i][1];
  pintar();
});
$(".estrella").addEventListener("click", () => {
  if (!seguidas.delete(moneda)) seguidas.add(moneda);
  $(".estrella").setAttribute("aria-pressed", seguidas.has(moneda));
});
$(".avisarme").addEventListener("click", () => document.dispatchEvent(new CustomEvent("monera:avisar", { detail: { moneda } })));

const grafica = $(".evolucion");
function leerPunto(e) {
  const caja = grafica.getBoundingClientRect();
  const i = Math.min(MUESTRAS - 1, Math.max(0, Math.round(((e.clientX - caja.left) / (caja.width - (22 * caja.height) / 104)) * (MUESTRAS - 1))));
  const p = $(".cambio");
  p.className = "cambio";
  p.textContent = `${instante(dias * (1 - i / (MUESTRAS - 1)))}: ${euros(valores[i])}`;
}
grafica.addEventListener("pointermove", leerPunto);
grafica.addEventListener("pointerdown", leerPunto);
grafica.addEventListener("pointerleave", pintarCambio);

document.addEventListener("monera:cartera", pintarPosicion);
pintar();
new ResizeObserver(() => evolucion(grafica, valores)).observe(grafica);
