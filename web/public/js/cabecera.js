/*
 * El suelo de la página y la cabecera, que cambian de color a la vez. Cada parte dice el suyo con data-suelo; cuando una
 * pasa del centro de la pantalla, <html> toma su color y el CSS lo tiñe todo poco a poco.
 */
const raiz = document.documentElement;
const cabecera = document.querySelector(".cabecera");
const boton = cabecera.querySelector(".abrir-menu");
const menu = cabecera.querySelector("nav");
const partes = [...document.querySelectorAll("[data-suelo]")];
const enlaces = [...menu.querySelectorAll('a[href^="#"]')].map((a) => [a, document.querySelector(a.hash)]);

/** Marca en qué parte de la página se está. */
function situar() {
  const aqui = enlaces.filter(([, seccion]) => seccion.getBoundingClientRect().top < innerHeight / 2).at(-1);
  enlaces.forEach(([a]) => { if (a === aqui?.[0]) a.setAttribute("aria-current", "true"); else a.removeAttribute("aria-current"); });
}

function tenir() {
  const { suelo } = (partes.filter((p) => p.getBoundingClientRect().top < innerHeight * 0.55).at(-1) ?? partes[0]).dataset;
  if (raiz.dataset.piso !== suelo) raiz.dataset.piso = suelo;
}

// Lo que se ve encima del suelo. Si algo de esto pasa por debajo del logo, el logo se apoya en su píldora, y el botón de
// empezar cambia a blanco
const COSAS = ".viaje, .dentro > *, .movil, h1, h2, h3, p, dl, ul, button, a, .ejemplo > *, .fabrica > *, #temas-lista, footer";
function tapar() {
  for (const pieza of [cabecera.querySelector(".marca"), cabecera.querySelector(".bajar")]) {
    const r = pieza.getBoundingClientRect();
    pieza.classList.toggle("tapa", [r.top, r.bottom].some((y) => [r.left, r.left + r.width / 2, r.right - 1].some((x) =>
      document.elementsFromPoint(x, y).some((e) => !cabecera.contains(e) && e.closest(COSAS)))));
  }
}

/** La barra del navegador del móvil, del color del suelo. */
const barra = document.querySelector('meta[name="theme-color"]');
const pintarBarra = () => { barra.content = getComputedStyle(raiz).backgroundColor; };
raiz.addEventListener("transitionend", (e) => { if (e.target === raiz) pintarBarra(); });

// Al cambiar de tema ya hay una animación que abre el nuevo en redondo: el suelo no se funde también
document.addEventListener("monera:tema", () => {
  raiz.classList.add("de-golpe");
  pintarBarra();
  raiz.classList.remove("de-golpe");
});

let pedido = 0;
const colocar = () => { pedido ||= requestAnimationFrame(() => { pedido = 0; tenir(); tapar(); situar(); }); };
addEventListener("scroll", colocar, { passive: true });
addEventListener("resize", colocar);
colocar();

function abrir(si) {
  cabecera.classList.toggle("abierta", si);
  boton.setAttribute("aria-expanded", si);
  boton.setAttribute("aria-label", si ? "Cerrar el menú" : "Menú");
}
boton.addEventListener("click", () => abrir(!cabecera.classList.contains("abierta")));
menu.addEventListener("click", (e) => { if (e.target.closest("a")) abrir(false); });
document.addEventListener("click", (e) => { if (!e.target.closest("nav, .abrir-menu")) abrir(false); });
cabecera.addEventListener("keydown", (e) => { if (e.key === "Escape" && boton.getAttribute("aria-expanded") === "true") { abrir(false); boton.focus(); } });
