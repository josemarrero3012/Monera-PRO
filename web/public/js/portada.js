/*
 * La portada: cinco pilas de monedas cuentan el año de la cartera de ejemplo. Las del color del tema son el dinero
 * puesto y las naranjas, lo que han hecho las criptomonedas. Una compra nueva cae en la última pila, por debajo de lo ganado.
 */
import { ahora, aportar, operaciones, reiniciar } from "./cartera.js";
import { valorEn } from "./datos.js";
import { GROSOR, crearPilas } from "./pilas.js";
import { euros, eurosConSigno, eurosEnteros } from "./formato.js";
import { escala, rodar } from "./movimiento.js";
import { coloresDePilas } from "./tonos.js";

const portada = document.querySelector(".portada");
const $ = (s) => portada.querySelector(s);
const lienzo = $(".pilas");
const terreno = $(".terreno");
const telefono = $("#cartera");
const sinMovimiento = matchMedia("(prefers-reduced-motion: reduce)");
const VALORES = [250, 500, 1000, 2500, 5000, 10_000, 25_000, 50_000, 100_000, 250_000, 500_000, 1_000_000];

const pilas = crearPilas(lienzo);
portada.classList.toggle("sin-pilas", !pilas);
const CUANTAS = 5;
let maximo = 1;   // monedas que caben en una pila
let lista = false;

function resumen(t) {
  const puesto = operaciones.reduce((s, op) => (op.t <= t ? s + op.importe : s), 0);
  return { puesto, ganado: valorEn(operaciones, t, ahora) - puesto };
}

function encuadrar() {
  const caja = portada.getBoundingClientRect();
  const suelo = terreno.getBoundingClientRect();
  const movil = telefono.getBoundingClientRect();
  const alLado = movil.left > suelo.left + 200;
  const izquierda = suelo.left - caja.left;
  const e = escala();
  const derecha = (alLado ? movil.left - 38 * e : suelo.right) - caja.left;
  // Las pilas se reparten el ancho; el radio sale del hueco que toca a cada una
  const radio = Math.min(92 * e, (derecha - izquierda) / (CUANTAS * 2 + (CUANTAS - 1) * 0.36));
  const giro = -0.16;
  const inclinacion = 0.38;
  // La fila va algo girada: la primera pila queda más arriba que la última
  const desnivel = ((derecha - izquierda) / 2 - radio) * Math.tan(-giro) * Math.sin(inclinacion);
  const base = suelo.bottom - caja.top - 32 * e - desnivel - radio * Math.sin(inclinacion);
  const techo = alLado ? 100 * e : suelo.top - caja.top;
  terreno.children[0].style.translate = `0 ${-2 * desnivel}px`;
  lienzo.style.height = `${Math.ceil(suelo.bottom - caja.top + 30 * e)}px`;
  maximo = Math.floor((base - techo) / (radio * GROSOR * Math.cos(inclinacion)) - 1);
  pilas?.encuadrar({ cuantas: CUANTAS, radio, giro, inclinacion, suelo: base, x0: izquierda + radio, x1: derecha - radio });
}

function contar() {
  const primeraCompra = operaciones[0].t;
  const momentos = Array.from({ length: CUANTAS }, (_, i) => resumen(i === CUANTAS - 1 ? ahora : primeraCompra + ((ahora - primeraCompra) * i) / (CUANTAS - 1)));
  const { puesto, ganado } = momentos[CUANTAS - 1];
  const valor = VALORES.find((v) => (puesto + Math.max(0, ganado)) / v <= maximo) ?? VALORES[VALORES.length - 1];
  return {
    puesto, ganado, valor,
    alturas: momentos.map((m) => ({
      puesto: Math.max(1, Math.round(m.puesto / valor)),
      ganado: m.ganado > 0 ? Math.max(m === momentos[CUANTAS - 1] ? 1 : 0, Math.round(m.ganado / valor)) : 0
    }))
  };
}

const colorear = () => pilas?.colores(coloresDePilas());

/** El punto del lienzo del que salen las monedas de una compra: el botón o, si se apunta en el móvil, su borde. */
function origen(boton) {
  const caja = lienzo.getBoundingClientRect();
  const r = (boton ?? telefono).getBoundingClientRect();
  return [(boton ? r.left + r.width / 2 : r.left + 40) - caja.left, (boton ? r.top + r.height / 2 : Math.max(r.top + 60, 0)) - caja.top];
}

function pintar(importe, boton) {
  const { puesto, ganado, valor, alturas } = contar();
  if (lista) pilas.colocar(alturas, { quieto: sinMovimiento.matches, origen: origen(boton) });
  rodar($("#puesto"), puesto, euros);
  rodar($("#ganado"), ganado, eurosConSigno);
  $("#lectura").textContent = importe
    ? `Has puesto ${(Number.isInteger(importe) ? eurosEnteros : euros)(importe)} más y lo ganado sigue igual.`
    : pilas ? `Un año de compras. Cada moneda son unos ${eurosEnteros(valor)}.` : "Un año de compras.";
  $("#reiniciar").hidden = !operaciones.some((op) => op.t === ahora);
}

const fecha = (t) => new Date(t).toLocaleDateString("es-ES", { month: "long", year: "numeric" });
terreno.children[0].textContent = fecha(operaciones[0].t);
terreno.children[1].textContent = "Hoy";

encuadrar();
colorear();
pintar();

let desdeBoton = null;
let anchoAnterior = portada.clientWidth;
new ResizeObserver(() => {
  encuadrar();
  if (anchoAnterior !== portada.clientWidth) pintar();
  anchoAnterior = portada.clientWidth;
}).observe(portada);
document.addEventListener("monera:cartera", (e) => pintar(e.detail.importe, desdeBoton));
document.addEventListener("monera:tema", colorear);
$("#aportar").addEventListener("click", (e) => { desdeBoton = e.currentTarget; aportar("bitcoin", 500); desdeBoton = null; });
$("#reiniciar").addEventListener("click", () => { reiniciar(); $("#aportar").focus({ preventScroll: true }); });

/** Se cumple cuando la portada asoma: arriba del todo está el vídeo, y si cayeran antes no las vería nadie. */
const alAsomar = () => new Promise((asoma) => {
  new IntersectionObserver((avisos, observador) => {
    if (!avisos.at(-1).isIntersecting) return;
    observador.disconnect();
    asoma();
  }, { rootMargin: "0px 0px -45% 0px" }).observe(portada);
});

// Las monedas entran cuando la gráfica está lista y el texto ya no va a cambiar de sitio. Hasta que se posan, nada
// más de la página prepara dibujos en 3D
async function entrar() {
  const letras = Promise.race([document.fonts?.ready, new Promise((sigue) => setTimeout(sigue, 700))]);
  const [puede] = await Promise.all([pilas?.lista ?? false, letras]);
  portada.classList.toggle("sin-pilas", !puede);
  if (puede) {
    if (!sinMovimiento.matches) await alAsomar();
    encuadrar();
    lista = true;
    pilas.colocar(contar().alturas, { entrada: true, quieto: sinMovimiento.matches });
    await Promise.race([pilas.reposo(), new Promise((sigue) => setTimeout(sigue, 4000))]);
  }
  document.documentElement.dataset.portada = "quieta";
  document.dispatchEvent(new CustomEvent("monera:portada-quieta"));
}
entrar();
