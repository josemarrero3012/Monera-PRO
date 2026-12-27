/*
 * «Toda tu cartera cripto, en un solo lugar»: la moneda cae en el hueco de la frase y da la vuelta al pulsarla. Debajo se
 * cuenta lo principal en cinco partes, seguidas y sin tener que abrir nada. Lo que se ve de la app son trozos ampliados.
 */
import { evolucion } from "./curva.js";
import { operacionesDeEjemplo, serie } from "./datos.js";
import { alVer, quieto } from "./movimiento.js";
import { crearPilas } from "./pilas.js";
import { coloresDePilas } from "./tonos.js";

const seccion = document.querySelector("#que-es");
const $ = (s) => seccion.querySelector(s);
const boton = $(".moneda-frase");
const lienzo = boton.querySelector("canvas");
const raiz = document.documentElement;

/* ── La moneda ── */
const pilas = crearPilas(lienzo, { deFrente: true });
let cara = 0;
let ocupada = true;

function encuadrar() {
  const [ancho, alto] = [lienzo.clientWidth, lienzo.clientHeight];
  if (!ancho) return;
  // Vista casi desde arriba, apoyada en la página: se le ve la cara entera y una rendija del canto
  const [inclinacion, radio] = [1.2, boton.clientWidth * 0.49];
  pilas?.encuadrar({ cuantas: 1, radio, giro: 0, inclinacion, suelo: alto / 2 + radio * 0.15 * Math.cos(inclinacion), x0: ancho / 2, x1: ancho / 2 });
}
const colorear = () => pilas?.colores(coloresDePilas());
const esperar = (ms) => new Promise((sigue) => setTimeout(sigue, ms));

/** Con la página en segundo plano no se dibuja: que no se quede esperando. */
async function girar(sale) {
  cara = sale;
  await Promise.race([pilas.lanzar(cara, quieto.matches), esperar(3500)]);
}

async function caer() {
  // Cae por la frase como por un tobogán y rebota al encajar; las vueltas las da la moneda
  const cae = [0, 0.36, 0.52, 0.66, 0.78, 0.88, 1].map((offset, i) => ({ offset, translate: `0 ${[-95, 0, -9, 0, -2.4, 0, 0][i]}svh`, easing: i % 2 ? "cubic-bezier(.2,.7,.6,1)" : "cubic-bezier(.45,0,.85,.45)" }));
  lienzo.animate(cae, { duration: 1500 });
  boton.classList.add("puesta");
  await girar(cara);
  ocupada = false;
}

boton.addEventListener("click", async () => {
  if (ocupada || !pilas) return;
  ocupada = true;
  await girar(1 - cara);
  $(".cara-vista").textContent = cara ? "Se ve la cara naranja, la de las ganancias." : "Se ve la cara de las aportaciones.";
  ocupada = false;
});

(async () => {
  colorear();
  encuadrar();
  pilas?.lanzar(0, true);
  const puede = await (pilas?.lista ?? false);
  seccion.classList.toggle("sin-pilas", !puede);
  if (!puede) return;
  encuadrar();
  new ResizeObserver(encuadrar).observe(lienzo);
  document.addEventListener("monera:tema", colorear);
  if (quieto.matches) { boton.classList.add("puesta"); ocupada = false; }
  else alVer($("h2"), caer);
})();
lienzo.addEventListener("webglcontextlost", () => seccion.classList.add("sin-pilas"));

/* ── Lo que se cuenta al bajar ── */
const partes = [...seccion.querySelectorAll(".parte")];
// El suelo de la página es el de la parte que cruza el centro de la pantalla
const inicio = document.querySelector("#inicio");
const suelos = [[inicio, inicio.dataset.suelo], [$(".tablado"), seccion.dataset.suelo], ...partes.map((p) => [p, p.dataset.suelo])];
function colocar() {
  if (seccion.hidden || !["inicio", "que-es"].includes(raiz.dataset.vista)) return;
  const medio = innerHeight / 2;
  const aqui = suelos.find(([parte]) => { const r = parte.getBoundingClientRect(); return r.top <= medio && r.bottom > medio; });
  raiz.dataset.piso = aqui?.[1] ?? "papel";
}
let pedido = 0;
const pedir = () => { pedido ||= requestAnimationFrame(() => { pedido = 0; colocar(); }); };
addEventListener("scroll", pedir, { passive: true });
addEventListener("resize", pedir);
document.addEventListener("monera:vista", pedir);
colocar();

// Cada gráfico se monta una vez, al llegar a él
const vigia = new IntersectionObserver((avisos) => avisos.forEach(({ target, isIntersecting }) => {
  if (!isIntersecting) return;
  target.classList.add("a-la-vista");
  vigia.unobserve(target);
}), { rootMargin: "0px 0px -28%" });
partes.forEach((p) => vigia.observe(p.querySelector(".lamina, .suma")));

const grafica = $("#evolucion-contado");
const ahora = Date.now();
const operaciones = operacionesDeEjemplo(ahora);
const valores = serie(operaciones, operaciones[0].t, ahora, 160).map((p) => p.valor);
new ResizeObserver(() => evolucion(grafica, valores)).observe(grafica);
