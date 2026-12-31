import { capitulos, resolver, rutas } from "./rutas.js";
import { situar } from "./cabecera.js";
import { quieto } from "./movimiento.js";
import { coloresDePilas } from "./tonos.js";
import "./ventanas.js";
import "./secciones.js";
import "./portada.js";
import { alPasar } from "./gestos.js";

const $ = s => document.querySelector(s);
const raiz = document.documentElement;
const deCasa = document.querySelectorAll("[data-casa]");
const viajes = $("#viajes");
const lugar = $("#frase");
const explorar = $("#explorar");
const titulo = document.title;
const secciones = [...viajes.querySelectorAll(":scope > section")];
const barra = $(".barra-app");
const principal = ["cartera", "historial", "mercado-demo", "perfil-demo"];
const indice = $(".baraja");
const avance = $(".avance");
let actual, revision = 0;
let pulsado = null; // de dónde sale la onda de la próxima vista
avance.insertAdjacentHTML("beforeend", capitulos.map(() => "<i></i>").join(""));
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

/** Por dónde va la visita: una rayita por capítulo. En las pantallas que se abren desde la app no hay. */
function contarCapitulos(vista) {
  const n = capitulos.indexOf(vista) + 1;
  avance.hidden = !n;
  avance.querySelector("span").textContent = `Parte ${n} de ${capitulos.length}`;
  avance.querySelectorAll("i").forEach((raya, i) => raya.classList.toggle("vista", i < n));
}

// Dejar fuera del árbol de accesibilidad lo que no se ve. Atrás restaura también
// las hojas de la demo, la posición de la portada y los enlaces del catálogo.
async function mostrar(atras = false) {
  const turno = ++revision;
  const anterior = actual;
  actual = resolver(location.hash);
  const cambio = anterior?.vista !== actual.vista;
  const desde = pulsado;
  pulsado = null;
  // Como en el vídeo: el color de la parte siguiente se abre en redondo desde lo que se ha pulsado
  if (cambio && anterior && desde && !atras && !quieto.matches && document.startViewTransition) {
    raiz.style.setProperty("--desde", `${desde.x}px ${desde.y}px`);
    const paso = document.startViewTransition(() => {
      raiz.classList.add("de-golpe");
      colocar(anterior, atras, false);
      void getComputedStyle(raiz).backgroundColor; // el suelo nuevo, ya, y no poco a poco
      raiz.classList.remove("de-golpe");
    });
    paso.ready.catch(() => {}); // ir a otra parte antes de que acabe la salta, y no pasa nada
    await paso.updateCallbackDone;
  } else colocar(anterior, atras, cambio && anterior && actual.vista !== "inicio" && !quieto.matches);
  if (turno === revision) preparar(turno, anterior, atras);
}

/** Pone en la página la vista a la que se ha ido. `desliza` dice si entra desde el lado. */
function colocar(anterior, atras, desliza) {
  const { vista, foco, parte } = actual;
  const [nombre, proxima, menu] = rutas[vista];
  const casa = vista === "inicio";
  const fuera = casa || vista === "explorar";
  const seccion = document.getElementById(vista === "cartera" ? "dentro" : vista);
  const cambio = anterior?.vista !== vista;
  const movil = seccion.querySelector(".movil");
  document.querySelectorAll("dialog[open]").forEach(d => d.close());
  raiz.dataset.vista = vista;
  raiz.classList.toggle("en-visita", !fuera);
  if (cambio && !atras && movil) movil.querySelector(".deslizable").scrollTop = 0;
  deCasa.forEach((parte) => { parte.hidden = !casa; });
  explorar.hidden = !fuera;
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
  contarCapitulos(vista);
  document.title = casa ? titulo : nombre + " · Monera";
  $("#siguiente").href = "#" + proxima;
  $("#siguiente span").textContent = proxima === "inicio" ? "Volver al inicio" : rutas[proxima][0];
  if (casa) inicio();
  else $(".viaje video")?.pause();
  const destino = parte && document.getElementById(parte);
  if (destino && !(atras && history.state?.y !== undefined)) destino.scrollIntoView({ behavior: cambio || quieto.matches ? "instant" : "smooth" });
  else window.scrollTo({ top: atras ? history.state?.y || 0 : 0, behavior: "instant" });
  // Al abrir la página en una parte, la letra y las imágenes que llegan después pueden moverla de sitio
  if (destino && !anterior) {
    const y = scrollY;
    document.fonts.ready.then(() => { if (Math.abs(scrollY - y) < 2) destino.scrollIntoView({ behavior: "instant" }); });
  }
  if (desliza) {
    const x = atras ? "-6%" : "6%";
    seccion.animate([{ transform: "translateX(" + x + ")", opacity: 0 }, { transform: "none", opacity: 1 }],
      { duration: 410, easing: "cubic-bezier(.22,1,.36,1)" });
  }
  if (destino && !atras) enfocar(destino.querySelector("h2"));
  else if (cambio && (!casa || anterior)) enfocar(casa && scrollY > innerHeight / 2 ? $("#t-explorar") : seccion.querySelector("h1,h2,h3"));
  if (foco) {
    const ficha = document.getElementById(foco);
    $(".busca-catalogo input").value = "";
    $(".busca-catalogo input").dispatchEvent(new Event("input"));
    ficha.scrollIntoView({ block: "nearest", inline: "center", behavior: "instant" });
    enfocar(ficha);
  }
}

/** Avisa a las escenas y trae el código de la vista, que solo se descarga al llegar a ella. */
async function preparar(turno, anterior, atras) {
  const { vista, hoja, moneda } = actual;
  document.dispatchEvent(new CustomEvent("monera:vista", { detail: actual }));
  if (["inicio", "explorar"].includes(vista)) return;
  const movil = document.getElementById(vista === "cartera" ? "dentro" : vista).querySelector(".movil");
  if (movil || ["anio", "earn"].includes(vista)) {
    const demo = await import("./demo.js");
    if (turno !== revision) return;
    demo.mostrarVista({ vista, moneda, hoja }, anterior, atras);
  }
  if (vista === "anio") import("./anio.js");
  if (vista === "rentabilidad") import("./porcentaje.js");
  if (vista === "caras") import("./caras.js");
  if (vista === "privacidad") import("./privacidad.js");
  if (vista === "ordenador") import("./ordenador.js");
  if (vista === "proyecto") import("./proyecto.js");
}

document.addEventListener("click", e => {
  if (e.defaultPrevented || e.button || e.metaKey || e.ctrlKey || e.altKey || e.shiftKey) return;
  const a = e.target.closest('a[href^="#"]');
  if (!a) return;
  e.preventDefault();
  if (a.hash === "#contenido") return enfocar($("#contenido"));
  if (a.hash === location.hash || (a.hash === "#inicio" && actual.vista === "inicio")) {
    if (actual.parte && a.hash === location.hash) document.getElementById(actual.parte).scrollIntoView({ behavior: quieto.matches ? "instant" : "smooth" });
    else window.scrollTo({ top: 0, behavior: "instant" });
    return;
  }
  const r = a.getBoundingClientRect();
  pulsado = { x: e.clientX || r.left + r.width / 2, y: e.clientY || r.top + r.height / 2 };
  ir(a.hash);
});
// En el móvil, los capítulos se pasan de lado
alPasar(viajes, {
  puede: sentido => capitulos.includes(actual.vista) && !actual.hoja && (sentido > 0 || capitulos[0] !== actual.vista),
  pasar(sentido) {
    if (sentido > 0) return ir("#" + rutas[actual.vista][1]);
    if (history.state?.anterior) return history.back();
    ir("#" + capitulos[capitulos.indexOf(actual.vista) - 1]);
  }
});
$("#volver").addEventListener("click", volver);
addEventListener("popstate", () => mostrar(true));
document.addEventListener("keydown", e => {
  if (e.defaultPrevented || $("dialog[open]") || $(".cabecera.abierta")) return;
  if (e.key === "Escape" && actual.vista !== "inicio") { e.preventDefault(); volver(); }
});

// La sección de la moneda y su 3D se cargan poco antes de llegar a ella, y también si se entra más abajo.
new IntersectionObserver((avisos, vigia) => {
  if (!avisos.at(-1).isIntersecting) return;
  vigia.disconnect();
  import("./lugar.js");
}, { rootMargin: "99999px 0px 25%" }).observe(lugar);

// Las monedas del cierre, también al acercarse
const cierre = $("#cierre");
new IntersectionObserver((avisos, vigia) => {
  if (!avisos.at(-1).isIntersecting) return;
  vigia.disconnect();
  import("./criptos.js").then((m) => m.crearReunion(cierre.querySelector("canvas"), cierre.querySelector(".boton"))).catch(() => {});
}, { rootMargin: "50% 0px" }).observe(cierre);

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
