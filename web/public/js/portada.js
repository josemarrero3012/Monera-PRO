/*
 * La gráfica de la portada: abajo, en escalones, el dinero puesto; encima, lo que han hecho las monedas.
 * Usa las operaciones de la cartera de ejemplo, así que una compra nueva añade aquí su escalón.
 */
import { ahora, operaciones } from "./cartera.js";
import { serie } from "./datos.js";
import { linea } from "./curva.js";
import { euros, eurosConSigno } from "./formato.js";

const portada = document.querySelector(".portada");
const dibujo = portada.querySelector(".paisaje");
const telefono = document.querySelector("#cartera");
const MUESTRAS = 260;
let primera = true;

function pintar() {
  const ancho = dibujo.clientWidth;
  const alto = dibujo.clientHeight;
  if (!ancho) return;

  // Las compras hechas en la demo son de ahora mismo: se les deja un tramo al final para que su escalón se vea
  const historial = operaciones.filter((op) => op.t < ahora);
  const hayNuevas = historial.length < operaciones.length;
  const puntos = serie(historial, historial[0].t, ahora, MUESTRAS);
  let puesto = 0;
  let siguiente = 0;
  const aportado = puntos.map(({ t }) => {
    while (siguiente < historial.length && historial[siguiente].t <= t) puesto += historial[siguiente++].importe;
    return puesto;
  });
  if (hayNuevas) {
    const nuevo = operaciones.reduce((s, op) => (op.t === ahora ? s + op.importe : s), 0);
    puesto += nuevo;
    const total = puntos[puntos.length - 1].valor + nuevo;
    puntos.push({ t: ahora, valor: total }, { t: ahora, valor: total });
    aportado.push(puesto, puesto);
  }

  // La línea acaba justo antes del móvil; en pantallas estrechas el móvil va debajo y llega casi al borde
  const caja = telefono.getBoundingClientRect();
  const alLado = caja.top < dibujo.getBoundingClientRect().top;
  const fin = alLado ? caja.left - dibujo.getBoundingClientRect().left - 34 : ancho - 40;
  const maximo = Math.max(...puntos.map((p) => p.valor), puesto);
  const suelo = alLado ? alto * 0.2 : 0;
  const finHistorial = hayNuevas ? fin * 0.87 : fin;
  const x = (i) => (i < MUESTRAS ? (i / (MUESTRAS - 1)) * finHistorial : i === MUESTRAS ? finHistorial : fin);
  const y = (v) => alto - suelo - (v / maximo) * (alto - suelo - 24);

  const valor = puntos.map((p, i) => [x(i), y(p.valor)]);
  const escalon = aportado.flatMap((v, i) => (i && v !== aportado[i - 1] ? [[x(i), y(aportado[i - 1])], [x(i), y(v)]] : [[x(i), y(v)]]));
  const vuelta = linea([...escalon].reverse()).replace("M", "L");
  const [xf, yf] = valor[valor.length - 1];
  const yp = y(puesto);

  dibujo.innerHTML = `
    <defs>
      <clipPath id="encima"><path d="${linea(escalon)}L${fin} 0L0 0Z"/></clipPath>
      <clipPath id="descubre"><rect class="cortina" width="${ancho}" height="${alto}"/></clipPath>
    </defs>
    <path class="puesto" d="${linea(escalon)}L${ancho} ${yp}L${ancho} ${alto + 1}L0 ${alto + 1}Z"/>
    <g clip-path="url(#descubre)">
      <path class="perdido" d="${linea(valor)}${vuelta}Z"/>
      <path class="ganado" clip-path="url(#encima)" d="${linea(valor)}${vuelta}Z"/>
      <path class="linea" d="${linea(valor)}"/>
    </g>
    <circle class="halo" cx="${xf}" cy="${yf}" r="17"/><circle class="punto" cx="${xf}" cy="${yf}" r="8.5"/>`;
  dibujo.classList.toggle("entrada", primera);
  primera = false;

  const total = puntos[puntos.length - 1].valor;
  portada.querySelector("#puesto").textContent = euros(puesto);
  portada.querySelector("#ganado").textContent = eurosConSigno(total - puesto);
}

pintar();
document.addEventListener("monera:cartera", pintar);
const observadorPortada = new ResizeObserver(pintar);
observadorPortada.observe(dibujo);
document.fonts?.ready.then(pintar);
