/*
 * La portada: siete pilas de monedas cuentan el año de la cartera de ejemplo. Las del color del tema son el dinero
 * puesto y las naranjas, lo que han hecho las criptomonedas. Una compra nueva cae en la última pila, por debajo de lo ganado.
 */
import { ahora, aportar, operaciones, reiniciar } from "./cartera.js";
import { valorEn } from "./datos.js";
import { crearPilas } from "./pilas.js";
import { euros, eurosConSigno, eurosEnteros } from "./formato.js";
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
let encuadre = null;
let primera = true;

function resumen(t) {
  const puesto = operaciones.reduce((s, op) => (op.t <= t ? s + op.importe : s), 0);
  return { puesto, ganado: valorEn(operaciones, t, ahora) - puesto };
}

function encuadrar() {
  const caja = portada.getBoundingClientRect();
  const suelo = terreno.getBoundingClientRect();
  const movil = telefono.getBoundingClientRect();
  const alLado = movil.left > suelo.left + 200;
  const cuantas = alLado ? 7 : 5;
  const izquierda = suelo.left - caja.left;
  const derecha = (alLado ? movil.left - 34 : suelo.right) - caja.left;
  // Las pilas se reparten el ancho; el radio sale del hueco que toca a cada una
  const radio = Math.min(80, (derecha - izquierda) / (cuantas * 2 + (cuantas - 1) * 0.36));
  const giro = -0.16;
  const inclinacion = 0.38;
  // La fila va algo girada: la primera pila queda más arriba que la última
  const desnivel = ((derecha - izquierda) / 2 - radio) * Math.tan(-giro) * Math.sin(inclinacion);
  const base = suelo.bottom - caja.top - 32 - desnivel - radio * Math.sin(inclinacion);
  const techo = alLado ? 100 : suelo.top - caja.top;
  terreno.children[0].style.translate = `0 ${-2 * desnivel}px`;
  encuadre = {
    cuantas, radio, giro, inclinacion, suelo: base, x0: izquierda + radio, x1: derecha - radio,
    maximo: Math.floor((base - techo) / (radio * 0.252))
  };
  pilas?.pintar(encuadre);
}

function contar() {
  const primeraCompra = operaciones[0].t;
  const { cuantas, maximo } = encuadre;
  const momentos = Array.from({ length: cuantas }, (_, i) => resumen(i === cuantas - 1 ? ahora : primeraCompra + ((ahora - primeraCompra) * i) / (cuantas - 1)));
  const { puesto, ganado } = momentos[cuantas - 1];
  const valor = VALORES.find((v) => (puesto + Math.max(0, ganado)) / v <= maximo) ?? VALORES[VALORES.length - 1];
  return {
    puesto, ganado, valor,
    alturas: momentos.map((m) => ({
      puesto: Math.max(1, Math.round(m.puesto / valor)),
      ganado: m.ganado > 0 ? Math.max(m === momentos[cuantas - 1] ? 1 : 0, Math.round(m.ganado / valor)) : 0
    }))
  };
}

const colorear = () => pilas?.colores(coloresDePilas());

function pintar(importe) {
  const { puesto, ganado, valor, alturas } = contar();
  pilas?.colocar(alturas, primera, sinMovimiento.matches);
  $("#puesto").textContent = euros(puesto);
  $("#ganado").textContent = eurosConSigno(ganado);
  $("#lectura").textContent = importe
    ? `Has puesto ${(Number.isInteger(importe) ? eurosEnteros : euros)(importe)} más y lo ganado sigue igual.`
    : pilas ? `Un año de compras. Cada moneda son unos ${eurosEnteros(valor)}.` : "Un año de compras.";
  $("#reiniciar").hidden = !operaciones.some((op) => op.t === ahora);
  primera = false;
}

const fecha = (t) => new Date(t).toLocaleDateString("es-ES", { month: "long", year: "numeric" });
terreno.children[0].textContent = fecha(operaciones[0].t);
terreno.children[1].textContent = "Hoy";

encuadrar();
colorear();
pintar();

let anchoAnterior = portada.clientWidth;
new ResizeObserver(() => {
  const cuantas = encuadre.cuantas;
  encuadrar();
  if (cuantas !== encuadre.cuantas || anchoAnterior !== portada.clientWidth) pintar();
  anchoAnterior = portada.clientWidth;
}).observe(portada);
document.fonts?.ready.then(encuadrar);
document.addEventListener("monera:cartera", (e) => pintar(e.detail.importe));
document.addEventListener("monera:tema", colorear);
$("#aportar").addEventListener("click", () => aportar("bitcoin", 500));
$("#reiniciar").addEventListener("click", () => { reiniciar(); $("#aportar").focus({ preventScroll: true }); });
