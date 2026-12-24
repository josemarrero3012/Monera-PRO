/*
 * El mercado en marcha: un trazo que se va dibujando con cada cambio y las alertas como líneas que puede cruzar. El punto
 * se puede coger y llevar arriba o abajo; por debajo manda el mismo control que la barra, así que con el teclado es igual.
 */
import { precio } from "./datos.js";
import { quieto } from "./movimiento.js";

const MUESTRAS = 130;
const TOPE = 17;     // tanto por ciento que se ve por encima y por debajo
const AHORA = 0.66;  // en qué parte del ancho está el presente: a la derecha quedan los nombres de las líneas

export function crearMarcha(caja, control) {
  const svg = caja.querySelector("svg");
  const lista = caja.querySelector("ul");
  const tirador = caja.querySelector(".tirador");
  // Empieza con lo que ha hecho Bitcoin en los dos últimos días, para que haya un pasado que mirar
  const base = precio("bitcoin", 0);
  const trazo = Array.from({ length: MUESTRAS }, (_, i) => (precio("bitcoin", (1 - i / (MUESTRAS - 1)) * 2) / base - 1) * 100);
  let destino = 0;
  let pedido = 0;
  let antes = [];
  let lineasActuales = [];

  const y = (v) => 50 - (Math.max(-TOPE, Math.min(TOPE, v)) / TOPE) * 50;

  function dibujar() {
    const ancho = caja.clientWidth * AHORA;
    const alto = caja.clientHeight;
    const puntos = trazo.map((v, i) => `${((i / (MUESTRAS - 1)) * ancho).toFixed(1)} ${((y(v) / 100) * alto).toFixed(1)}`);
    svg.innerHTML = `<path class="bajo" d="M${puntos.join("L")}L${ancho} ${alto}L0 ${alto}Z"/><path d="M${puntos.join("L")}"/>`;
    tirador.style.top = `${y(trazo.at(-1))}%`;
  }

  function andar() {
    const ultimo = trazo.at(-1);
    const sigue = Math.abs(destino - ultimo) > 0.03;
    trazo.shift();
    trazo.push(sigue ? ultimo + (destino - ultimo) * 0.2 : destino);
    dibujar();
    pedido = sigue ? requestAnimationFrame(andar) : 0;
  }

  /** @param {number} valor @param {{a: number, logo: string, texto: string, estado: string}[]} lineas */
  function pintar(valor, lineas) {
    lineasActuales = lineas;
    destino = valor;
    if (quieto.matches) { trazo.push(destino); trazo.shift(); dibujar(); } else pedido ||= requestAnimationFrame(andar);

    const firma = JSON.stringify(lineas);
    if (firma === lista.firma) return;
    lista.firma = firma;
    const visibles = lineas.filter((l) => Math.abs(l.a) < TOPE).sort((a, b) => b.a - a.a);
    // Dos alertas casi a la misma altura separan sus nombres, sin mover las líneas
    const alto = caja.clientHeight || 260;
    const hueco = (parseFloat(getComputedStyle(document.documentElement).fontSize) * 1.95 / alto) * 100;
    // Reserva el espacio de las que quedan. Si hay muchas se conservan
    // todas las líneas y solo se rotulan las que caben. La lista muestra todas.
    const caben = Math.floor(100 / hueco);
    let libre = hueco / 2;
    lista.innerHTML = visibles.map((l) => {
      const i = visibles.indexOf(l);
      if (i >= caben) return `<li class="${l.estado}" style="--y:${y(l.a)}%"><i></i></li>`;
      const tope = 100 - (Math.min(visibles.length, caben) - i - .5) * hueco;
      const sitio = Math.min(tope, Math.max(y(l.a), libre));
      libre = sitio + hueco;
      const suena = l.estado === "avisada" && antes.includes(l.texto);
      return `<li class="${l.estado}${suena ? " suena" : ""}" style="--y:${y(l.a)}%;--sitio:${sitio}%"><i></i><span>${l.logo}${l.texto}</span></li>`;
    }).join("");
    antes = visibles.filter((l) => l.estado === "activa").map((l) => l.texto);
  }

  let cogido = false;
  tirador.addEventListener("pointerdown", (e) => {
    if (e.button) return;
    cogido = true;
    tirador.setPointerCapture(e.pointerId);
    e.preventDefault();
  });
  tirador.addEventListener("pointermove", (e) => {
    if (!cogido) return;
    const r = caja.getBoundingClientRect();
    control.value = Math.round((0.5 - (e.clientY - r.top) / r.height) * 2 * TOPE);
    control.dispatchEvent(new Event("input", { bubbles: true }));
  });
  ["pointerup", "pointercancel"].forEach((t) => tirador.addEventListener(t, () => { cogido = false; }));
  new ResizeObserver(() => {
    if (!caja.clientWidth) return;
    lista.firma = null;
    pintar(destino, lineasActuales);
    dibujar();
  }).observe(caja);
  return { pintar };
}
