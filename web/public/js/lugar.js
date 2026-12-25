/*
 * «Toda tu cartera cripto, en un solo lugar»: la moneda cae en el hueco de la frase y guiña el punto de la M. Al pulsarla
 * da la vuelta y enseña la otra cara. Después suben tres tarjetas en un montón, que en ordenador se abren en abanico y en
 * el móvil se reparten de una en una. Las mueve el desplazamiento de la página; con «reducir movimiento» se ven ya puestas.
 */
import { alVer, quieto, tramo } from "./movimiento.js";
import { crearPilas } from "./pilas.js";
import { coloresDePilas } from "./tonos.js";

const seccion = document.querySelector("#que-es");
const $ = (s) => seccion.querySelector(s);
const boton = $(".moneda-ojo");
const lienzo = boton.querySelector("canvas");
const tarjetas = [...$(".tarjetas").children];
const deUnaEnUna = matchMedia("(max-width: 940px)");
const raiz = document.documentElement;

/* ── La moneda ── */
const pilas = crearPilas(lienzo, { ojo: true });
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
  await esperar(150);
  pilas.guinar();
  ocupada = false;
}

boton.addEventListener("click", async () => {
  if (ocupada || !pilas) return;
  ocupada = true;
  await girar(1 - cara);
  $(".cara-vista").textContent = cara ? "Se ve la cara naranja, la de las ganancias." : "Se ve la cara de las aportaciones.";
  if (!quieto.matches) pilas.guinar();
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

/* ── Las tarjetas ── */
const poner = (n, valor) => seccion.style.setProperty(n, valor.toFixed(4));

function colocar() {
  if (seccion.hidden || !seccion.clientHeight) return;
  const { top, height } = seccion.getBoundingClientRect();
  const recorrido = height - $(".tablado").clientHeight;
  // El suelo de la página es el de la sección mientras ocupa la mitad de la pantalla
  if (["inicio", "que-es"].includes(raiz.dataset.vista)) {
    raiz.dataset.piso = top < innerHeight / 2 && top + height > innerHeight / 2 ? seccion.dataset.suelo : "papel";
  }
  if (recorrido < 1) return;
  const p = Math.min(1, Math.max(0, -top / recorrido));
  poner("--sube", tramo(0.1, deUnaEnUna.matches ? 0.36 : 0.52, p));
  poner("--abre", tramo(0.5, 0.86, p));
  tarjetas.forEach((t, i) => {
    const [desde, hasta] = [[0.44, 0.64], [0.72, 0.92], [2, 3]][i];
    t.style.setProperty("--fuera", tramo(desde, hasta, p).toFixed(4));
  });
  seccion.classList.toggle("repartida", p > 0.8);
}
let pedido = 0;
const pedir = () => { pedido ||= requestAnimationFrame(() => { pedido = 0; colocar(); }); };
addEventListener("scroll", pedir, { passive: true });
addEventListener("resize", pedir);
document.addEventListener("monera:vista", pedir);
colocar();
