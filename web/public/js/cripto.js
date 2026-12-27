// El detalle de una cripto: precio, periodos, tu posición y el rango del día. La curva se repite a todo el ancho del bloque.
import { DIA, MONEDAS, precio } from "./datos.js";
import { posicion } from "./calculos.js";
import { escala, evolucion, linea } from "./curva.js";
import { euros, eurosConSigno, porcentaje, unidades } from "./formato.js";
import { ahora, operaciones } from "./cartera.js";
import { ir } from "./recorrido.js";
import { rodar } from "./movimiento.js";

const bloque = document.querySelector("#cripto");
const $ = (s) => bloque.querySelector(s);
const PERIODOS = [["24 h", 1], ["7 días", 7], ["1 mes", 30], ["1 año", 365], ["5 años", 5 * 365]];
const MUESTRAS = 140;
const sinMovimiento = matchMedia("(prefers-reduced-motion: reduce)");

export const seguidas = new Set();
let moneda = "bitcoin";
let dias = 365;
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
  const perdida = p.latente < 0;
  // Las mismas filas que la app en el móvil: valor, unidades, lo puesto, lo ganado y, debajo, el coste medio
  $(".posicion").innerHTML = `<div class="vale-ahora"><dt class="solo-lector">Valor actual</dt><dd>${euros(p.valor)}<small>${unidades(p.unidades)} ${m.simbolo}</small></dd></div>`
    + fila("Pusiste", euros(p.coste))
    + fila(`${perdida ? "Pierdes" : "Ganas"} · ${porcentaje(p.porcentaje)}`, euros(Math.abs(p.latente)), signo(p.latente))
    + fila("Coste medio", euros(p.medio))
    + (p.enEarn ? fila("En Earn", `${unidades(p.enEarn)} ${m.simbolo}`) : "");
  rodar($(".ganancia"), p.latente, eurosConSigno);
  $(".aportado").textContent = euros(p.coste);
  $(".medio").textContent = euros(p.medio);
}

function pintarCurva() {
  const pocos = Array.from({ length: 60 }, (_, i) => precio(moneda, dias * (1 - i / 59)));
  const { medio, latente } = posicion(operaciones, moneda);
  const [min, max] = [Math.min(...pocos), Math.max(...pocos)];
  const cabe = dias === 365 || (medio > min && medio < max); // en un periodo corto, lo que costó puede quedar lejísimos
  const y = escala(dias === 365 ? [...pocos, medio] : pocos, 100, 12, 14);
  const d = linea(pocos.map((v, i) => [(i / 59) * 1000, y(v)]));
  const curva = $(".curva-grande");
  curva.innerHTML = `<path class="bajo" d="${d}L1000 100L0 100Z"/><path class="trazo" d="${d}" vector-effect="non-scaling-stroke"/>`;
  const actual = MONEDAS[moneda].hoy;
  const compras = operaciones.filter((op) => op.id === moneda && ahora - op.t <= dias * DIA && op.t < ahora);
  $(".marcas").innerHTML = (cabe ? `<i class="costo" style="top:${y(medio)}%"></i><b class="costo${y(medio) > 75 ? " arriba" : ""}" style="top:${y(medio)}%">Te costó ${euros(medio)}</b>
    <i class="tramo ${signo(latente)}" style="top:${Math.min(y(medio), y(actual))}%;height:${Math.abs(y(medio) - y(actual))}%"></i>` : "")
    + compras.map((op) => {
      const x = 1 - (ahora - op.t) / DIA / dias;
      const k = x * 59; // la altura de la curva dibujada en ese punto, no la del precio exacto
      const v = pocos[Math.floor(k)] + (pocos[Math.min(59, Math.ceil(k))] - pocos[Math.floor(k)]) * (k % 1);
      return `<i class="compra" style="left:${x * 100}%;top:${y(v)}%;--x:${x}"></i>`;
    }).join("");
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
  ir("#cripto/" + e.target.value);
});
export function elegirMoneda(id = "bitcoin") {
  moneda = id;
  $(".nombres input[value=" + moneda + "]").checked = true;
  $(".deslizable").scrollTop = 0;
  pintar();
}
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
$(".avisarme").addEventListener("click", () => ir("#alerta/" + moneda));
$("#operar").addEventListener("click", () => ir("#compra/" + moneda));

const grafica = $(".evolucion");
function leerPunto(e) {
  const caja = grafica.getBoundingClientRect();
  const i = Math.min(MUESTRAS - 1, Math.max(0, Math.round(((e.clientX - caja.left) / (caja.width - (22 * caja.height) / 104)) * (MUESTRAS - 1))));
  const p = $(".cambio");
  p.className = "cambio";
  p.textContent = `${instante(dias * (1 - i / (MUESTRAS - 1)))}: ${euros(valores[i])}`;
}
grafica.addEventListener("pointermove", e => { if (grafica.hasPointerCapture(e.pointerId)) leerPunto(e); });
grafica.addEventListener("pointerdown", e => { grafica.setPointerCapture(e.pointerId); leerPunto(e); });
grafica.addEventListener("lostpointercapture", pintarCambio);

document.addEventListener("monera:cartera", () => { pintarPosicion(); pintarCurva(); });
pintar();
new ResizeObserver(() => evolucion(grafica, valores)).observe(grafica);
