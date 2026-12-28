// La cabecera conserva el tratamiento de la portada cuando pasa por encima del vídeo.
const raiz = document.documentElement;
const cabecera = document.querySelector(".cabecera");
const boton = cabecera.querySelector(".abrir-menu");
const menu = cabecera.querySelector("nav");
const barra = document.querySelector('meta[name="theme-color"]');

// El titular y el teléfono de la portada no reciben el puntero, así que elementsFromPoint no los ve
const sinPuntero = [...document.querySelectorAll(".entrada h1 > span, .p-telefono")];

function tapar() {
  const portada = raiz.dataset.vista === "inicio";
  for (const pieza of [cabecera.querySelector(".marca"), cabecera.querySelector(".bajar")]) {
    const r = pieza.getBoundingClientRect();
    const encima = sinPuntero.some(e => { const q = e.getBoundingClientRect(); return q.left < r.right && q.right > r.left && q.top < r.bottom && q.bottom > r.top; });
    pieza.classList.toggle("tapa", portada && (encima || [r.top, r.bottom].some(y => [r.left, r.left + r.width / 2, r.right - 1].some(x =>
      document.elementsFromPoint(x, y).some(e => !cabecera.contains(e) && e.closest(".viaje, .movil, .lamina, figure, h1, h2, h3, p, li, a, button, footer"))))));
  }
}

const pintarBarra = () => { barra.content = getComputedStyle(raiz).backgroundColor; };
raiz.addEventListener("transitionend", e => { if (e.target === raiz) pintarBarra(); });
document.addEventListener("monera:tema", () => {
  raiz.classList.add("de-golpe");
  pintarBarra();
  raiz.classList.remove("de-golpe");
});

let pedido = 0;
const colocar = () => { pedido ||= requestAnimationFrame(() => { pedido = 0; tapar(); pintarBarra(); }); };
addEventListener("scroll", colocar, { passive: true });
addEventListener("resize", colocar);

function abrir(si) {
  cabecera.classList.toggle("abierta", si);
  boton.setAttribute("aria-expanded", si);
  boton.setAttribute("aria-label", si ? "Cerrar el menú" : "Menú");
}
boton.addEventListener("click", () => {
  abrir(!cabecera.classList.contains("abierta"));
  if (cabecera.classList.contains("abierta")) menu.querySelector("a").focus({ preventScroll: true });
});
document.addEventListener("click", e => { if (!e.target.closest(".abrir-menu")) abrir(false); });
cabecera.addEventListener("focusout", e => { if (!cabecera.contains(e.relatedTarget)) abrir(false); });
cabecera.addEventListener("keydown", e => {
  if (e.key === "Escape" && cabecera.classList.contains("abierta")) { e.preventDefault(); abrir(false); boton.focus(); }
});

export function situar(suelo, id) {
  abrir(false);
  raiz.dataset.piso = suelo;
  for (const a of menu.querySelectorAll("a")) {
    if (a.hash === "#" + id) a.setAttribute("aria-current", "page");
    else a.removeAttribute("aria-current");
  }
  colocar();
}
