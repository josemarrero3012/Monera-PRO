/*
 * «Toda tu cartera cripto, en un solo lugar»: las criptomonedas sueltas entran en el hueco de la frase y sale una sola, la de
 * Monera. Al pulsarla se repite y da la vuelta. Después del vídeo se cuenta lo principal en cuatro partes, seguidas y sin tener que abrir nada. Lo que se ve de la app son trozos ampliados.
 */
import { evolucion } from "./curva.js";
import { operacionesDeEjemplo, serie } from "./datos.js";
import { crearReunion } from "./criptos.js";
import { alVer, quieto } from "./movimiento.js";
import { crearPilas } from "./pilas.js";
import { coloresDePilas } from "./tonos.js";

const seccion = document.querySelector("#contado");
const frase = document.querySelector("#frase");
const $ = (s) => seccion.querySelector(s);
const boton = frase.querySelector(".moneda-frase");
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

/* ── Las criptomonedas que se reúnen ── */
const reunion = quieto.matches ? Promise.resolve(null) : crearReunion(frase.querySelector(".sueltas"), boton).catch(() => null);
const latir = () => boton.animate([{ scale: 1 }, { scale: 1.09 }, { scale: 1 }], { duration: 200 });

/** Entran una a una y, con la última, sale la moneda de Monera dando vueltas. */
async function juntar() {
  const sueltas = await reunion;
  await Promise.race([sueltas?.reunir(latir), esperar(4000)]);
  boton.classList.add("puesta");
  lienzo.animate([{ scale: .3 }, { scale: 1.16, offset: .55 }, { scale: .96, offset: .8 }, { scale: 1 }], { duration: 620, easing: "ease-out" });
  await girar(cara);
}
async function llegar() {
  await esperar(500); // lo justo para verlas sueltas
  await juntar();
  ocupada = false;
}

boton.addEventListener("click", async () => {
  if (ocupada || !pilas) return;
  ocupada = true;
  cara = 1 - cara;
  const sueltas = quieto.matches ? null : await reunion;
  if (sueltas) {
    boton.classList.remove("puesta");
    await Promise.race([sueltas.soltar(), esperar(3000)]);
    await esperar(350);
    await juntar();
  } else await girar(cara);
  frase.querySelector(".cara-vista").textContent = cara ? "Se ve la cara naranja, la de las ganancias." : "Se ve la cara de las aportaciones.";
  ocupada = false;
});

(async () => {
  colorear();
  encuadrar();
  pilas?.lanzar(0, true);
  const puede = await (pilas?.lista ?? false);
  frase.classList.toggle("sin-pilas", !puede);
  if (!puede) return;
  encuadrar();
  new ResizeObserver(encuadrar).observe(lienzo);
  document.addEventListener("monera:tema", colorear);
  if (quieto.matches) { boton.classList.add("puesta"); ocupada = false; }
  else alVer(frase.querySelector("h2"), llegar);
})();
lienzo.addEventListener("webglcontextlost", () => frase.classList.add("sin-pilas"));

/* ── Lo que se cuenta al bajar ── */
const partes = [...seccion.querySelectorAll(".parte")];
// El suelo de la página es el de la parte que cruza el centro de la pantalla
const suelos = [...["#portada", "#frase"].map((s) => document.querySelector(s)), ...partes, ...["#cine", "#explorar", "#confianza", "#sobre-mi", "#cierre"].map((s) => document.querySelector(s))];
function colocar() {
  if (seccion.hidden || raiz.dataset.vista !== "inicio") return;
  const medio = innerHeight / 2;
  const aqui = suelos.find((parte) => { const r = parte.getBoundingClientRect(); return r.top <= medio && r.bottom > medio; });
  raiz.dataset.piso = aqui?.dataset.suelo ?? "papel";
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
document.querySelectorAll("#contado .lamina, #contado .ecuacion").forEach((e) => vigia.observe(e));

const grafica = $("#evolucion-contado");
const ahora = Date.now();
const operaciones = operacionesDeEjemplo(ahora);
const valores = serie(operaciones, operaciones[0].t, ahora, 160).map((p) => p.valor);
new ResizeObserver(() => evolucion(grafica, valores)).observe(grafica);
