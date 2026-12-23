// La cabecera se recoge en una píldora al bajar, se aparta para dejar ver la página y vuelve en cuanto se sube.
const cabecera = document.querySelector(".cabecera");
const boton = cabecera.querySelector(".abrir-menu");
const menu = cabecera.querySelector("nav");
const escena = document.querySelector("#separar");
const estrecha = matchMedia("(max-width: 940px)");
const enlaces = [...menu.querySelectorAll('a[href^="#"]')].map((a) => [a, document.querySelector(a.hash)]);
let antes = scrollY;

/** Marca en qué parte de la página se está. */
function situar() {
  const aqui = enlaces.filter(([, seccion]) => seccion.getBoundingClientRect().top < innerHeight / 2).at(-1);
  enlaces.forEach(([a]) => { if (a === aqui?.[0]) a.setAttribute("aria-current", "true"); else a.removeAttribute("aria-current"); });
}

function colocar() {
  situar();
  const y = Math.max(0, scrollY);
  cabecera.classList.toggle("recogida", y > 24);
  // Unos píxeles de margen, para que no parpadee con el temblor del dedo
  if (Math.abs(y - antes) < 6) return;
  // En el móvil, la escena que se queda fija lleva su titular arriba del todo: ahí la cabecera no asoma
  const caja = escena.getBoundingClientRect();
  const tapa = estrecha.matches && caja.top < 60 && caja.bottom > innerHeight;
  cabecera.classList.toggle("apartada", (tapa || (y > antes && y > 260)) && !cabecera.classList.contains("abierta"));
  antes = y;
}
addEventListener("scroll", colocar, { passive: true });
colocar();

function abrir(si) {
  cabecera.classList.toggle("abierta", si);
  boton.setAttribute("aria-expanded", si);
  boton.textContent = si ? "Cerrar" : "Menú";
}
boton.addEventListener("click", () => abrir(!cabecera.classList.contains("abierta")));
menu.addEventListener("click", (e) => { if (e.target.closest("a")) abrir(false); });
document.addEventListener("click", (e) => { if (!cabecera.contains(e.target)) abrir(false); });
cabecera.addEventListener("keydown", (e) => { if (e.key === "Escape" && boton.getAttribute("aria-expanded") === "true") { abrir(false); boton.focus(); } });
cabecera.addEventListener("focusin", () => cabecera.classList.remove("apartada"));
