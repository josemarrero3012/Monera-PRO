import { resolver, rutas } from "./rutas.js";
import { situar } from "./cabecera.js";
import { quieto } from "./movimiento.js";
import { coloresDePilas } from "./tonos.js";
import "./ventanas.js";
import "./secciones.js";

const $ = s => document.querySelector(s);
const raiz = document.documentElement;
const portada = $("#portada");
const viajes = $("#viajes");
const explorar = $("#explorar");
const historia = $("#que-es");
const gestiona = $("#gestiona");
const titulo = document.title;
const secciones = [...viajes.querySelectorAll(":scope > section")];
const barra = $(".barra-app");
const principal = ["cartera", "mercado-demo", "resumen", "perfil-demo"];
const indice = $(".baraja");
let actual, revision = 0;
history.scrollRestoration = "manual";

const tinte = () => raiz.style.setProperty("--puesto", coloresDePilas().puesto);
document.addEventListener("monera:tema", tinte);
tinte();

// El vídeo se inserta una sola vez. Un enlace directo a otra parte no descarga ningún MP4.
function inicio() {
  const plantilla = $("#pelicula");
  if (plantilla) {
    plantilla.replaceWith(plantilla.content);
    import("./video.js");
    import("./pulso.js");
  } else dispatchEvent(new Event("resize"));
}

function guardarPosicion() {
  history.replaceState({ ...history.state, y: scrollY }, "");
}
export function ir(hash, sustituir = false) {
  if (hash === location.hash) return;
  guardarPosicion();
  if (sustituir) history.replaceState(history.state, "", hash);
  else history.pushState({ anterior: location.hash || "#inicio" }, "", hash);
  mostrar();
}
export function volver() {
  if (history.state?.anterior) return history.back();
  const destino = actual.hoja ? actual.vista : "inicio";
  history.replaceState({}, "", "#" + destino);
  mostrar(true);
}

function enfocar(elemento) {
  if (!elemento) return;
  if (!elemento.matches("button,a,input")) elemento.tabIndex = -1;
  elemento.focus({ preventScroll: true });
}

// Dejar fuera del árbol de accesibilidad lo que no se ve. Atrás restaura también
// las hojas de la demo, la posición de la portada y los enlaces del catálogo.
async function mostrar(atras = false) {
  const turno = ++revision;
  const anterior = actual;
  actual = resolver(location.hash);
  const { vista, hoja, moneda, foco } = actual;
  const [nombre, proxima, menu] = rutas[vista];
  const casa = vista === "inicio";
  const fuera = casa || vista === "explorar" || vista === "que-es";
  const seccion = document.getElementById(vista === "cartera" ? "dentro" : vista);
  const cambio = anterior?.vista !== vista;
  const movil = seccion.querySelector(".movil");
  document.querySelectorAll("dialog[open]").forEach(d => d.close());
  raiz.dataset.vista = vista;
  raiz.classList.toggle("en-visita", !fuera);
  if (cambio && !atras && movil) movil.querySelector(".deslizable").scrollTop = 0;
  portada.hidden = !casa;
  historia.hidden = !casa && vista !== "que-es";
  explorar.hidden = !fuera;
  gestiona.hidden = !casa;
  viajes.hidden = fuera;
  $("footer").hidden = !fuera && vista !== "caras";
  for (const nodo of secciones) nodo.hidden = nodo !== seccion;
  if (principal.includes(vista)) {
    const pantalla = movil.querySelector(".pantalla");
    if (!pantalla.contains(barra)) pantalla.append(barra);
    for (const a of barra.querySelectorAll("a")) {
      if (a.hash === "#" + vista) a.setAttribute("aria-current", "page");
      else a.removeAttribute("aria-current");
    }
  }
  situar(seccion.dataset.suelo || "papel", menu || vista);
  document.title = casa ? titulo : nombre + " · Monera";
  $("#siguiente").href = "#" + proxima;
  $("#siguiente span").textContent = rutas[proxima][0];
  if (casa) inicio();
  else $(".viaje video")?.pause();
  window.scrollTo({ top: atras ? history.state?.y || 0 : 0, behavior: "instant" });
  if (cambio && anterior && !casa && !quieto.matches) {
    const x = atras ? "-6%" : "6%";
    seccion.animate([{ transform: "translateX(" + x + ")", opacity: 0 }, { transform: "none", opacity: 1 }],
      { duration: 410, easing: "cubic-bezier(.22,1,.36,1)" });
  }
  if (cambio && (!casa || anterior)) {
    const destino = casa && scrollY > innerHeight / 2 ? $("#t-explorar") :
      (movil && matchMedia("(max-width: 940px)").matches ? movil : seccion).querySelector("h1,h2,h3");
    enfocar(destino);
  }

  document.dispatchEvent(new CustomEvent("monera:vista", { detail: actual }));
  if (foco) {
    const ficha = document.getElementById(foco);
    $(".busca-catalogo input").value = "";
    $(".busca-catalogo input").dispatchEvent(new Event("input"));
    ficha.scrollIntoView({ block: "nearest", inline: "center", behavior: "instant" });
    enfocar(ficha);
  }
  if (fuera) return;
  if (movil || ["anio", "earn"].includes(vista)) {
    const demo = await import("./demo.js");
    if (turno !== revision) return;
    demo.mostrarVista({ vista, moneda, hoja }, anterior, atras);
  }
  if (vista === "anio") import("./anio.js");
  if (vista === "rentabilidad") import("./porcentaje.js");
  if (vista === "caras") import("./caras.js");
  if (vista === "ordenador") import("./ordenador.js");
  if (vista === "privacidad") import("./privacidad.js");
  if (vista === "proyecto") import("./proyecto.js");
}

document.addEventListener("click", e => {
  if (e.defaultPrevented || e.button || e.metaKey || e.ctrlKey || e.altKey || e.shiftKey) return;
  const a = e.target.closest('a[href^="#"]');
  if (!a) return;
  e.preventDefault();
  if (a.hash === "#contenido") return enfocar($("#contenido"));
  if (a.hash === location.hash || (a.hash === "#inicio" && actual.vista === "inicio")) {
    window.scrollTo({ top: 0, behavior: "instant" });
    return;
  }
  ir(a.hash);
});
$("#volver").addEventListener("click", volver);
addEventListener("popstate", () => mostrar(true));
document.addEventListener("keydown", e => {
  if (e.defaultPrevented || $("dialog[open]") || $(".cabecera.abierta")) return;
  if (e.key === "Escape" && actual.vista !== "inicio") { e.preventDefault(); volver(); }
});

// La historia y sus monedas en 3D se cargan poco antes de llegar a ella.
new IntersectionObserver((avisos, observador) => {
  if (!avisos.at(-1).isIntersecting) return;
  observador.disconnect();
  import("./historia.js");
}, { rootMargin: "25% 0px" }).observe(historia);

// La moneda del final de la portada: se carga al acercarse y, cuando la sección ocupa el centro, oscurece toda la página.
new IntersectionObserver((avisos, observador) => {
  if (!avisos.at(-1).isIntersecting) return;
  observador.disconnect();
  import("./moneda.js");
}, { rootMargin: "60% 0px" }).observe(gestiona);
new IntersectionObserver((avisos) => {
  if (actual.vista === "inicio") situar(avisos.at(-1).isIntersecting ? "noche" : "papel", "inicio");
}, { rootMargin: "-50% 0px -49.9%" }).observe(gestiona);

// Las tarjetas se mueven solo mientras se ven.
const enVista = new IntersectionObserver((avisos) => avisos.forEach((a) => a.target.classList.toggle("a-la-vista", a.isIntersecting)), { threshold: 0.35 });
[...indice.children].forEach((carta) => enVista.observe(carta));

// El carrusel usa el desplazamiento nativo, también con VoiceOver y trackpad.
const [prev, next] = document.querySelectorAll(".pasar button");
function limites() {
  prev.disabled = indice.scrollLeft < 2;
  next.disabled = indice.scrollWidth - indice.clientWidth - indice.scrollLeft < 2;
}
function pasar(sentido) {
  const paso = indice.children[1].offsetLeft - indice.children[0].offsetLeft;
  indice.scrollBy({ left: sentido * paso, behavior: quieto.matches ? "instant" : "smooth" });
}
prev.onclick = () => pasar(-1);
next.onclick = () => pasar(1);
indice.addEventListener("scroll", limites, { passive: true });
new ResizeObserver(limites).observe(indice);
mostrar();
