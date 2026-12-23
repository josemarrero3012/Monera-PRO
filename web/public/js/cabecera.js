/*
 * La cabecera se queda siempre arriba y toma el color del bloque que tiene debajo: cada bloque dice cuál es el suyo con
 * data-tono. Sobre el vídeo, el color se lee de la propia imagen, así que cambia con ella.
 */
const cabecera = document.querySelector(".cabecera");
const tira = cabecera.querySelector(".tira");
const boton = cabecera.querySelector(".abrir-menu");
const menu = cabecera.querySelector("nav");
const video = document.querySelector(".viaje video");
const bloques = [...document.querySelectorAll("[data-tono]")].filter((b) => b !== tira);
const enlaces = [...menu.querySelectorAll("a")].map((a) => [a, document.querySelector(a.hash)]);

/** Marca en qué parte de la página se está. */
function situar() {
  const aqui = enlaces.filter(([, seccion]) => seccion.getBoundingClientRect().top < innerHeight / 2).at(-1);
  enlaces.forEach(([a]) => { if (a === aqui?.[0]) a.setAttribute("aria-current", "true"); else a.removeAttribute("aria-current"); });
}

const muestra = document.createElement("canvas");
[muestra.width, muestra.height] = [48, 1];
const pincel = muestra.getContext("2d", { willReadFrequently: true });

/** El color que más se repite en la fila del vídeo que asoma justo bajo la cabecera. Así no lo cambia una moneda al pasar. */
function colorDelVideo() {
  if (video.readyState < 2) return;
  const caja = video.getBoundingClientRect();
  // El vídeo se recorta para llenar su caja: hay que deshacer ese encaje para saber qué fila se ve
  const escala = Math.max(caja.width / video.videoWidth, caja.height / video.videoHeight);
  const fila = video.videoHeight / 2 + (tira.offsetHeight + 4 - caja.top - caja.height / 2) / escala;
  if (fila < 0 || fila >= video.videoHeight) return;
  pincel.drawImage(video, 0, fila, video.videoWidth, 1, 0, 0, 48, 1);
  const { data } = pincel.getImageData(0, 0, 48, 1);
  const veces = new Map();
  for (let i = 0; i < data.length; i += 4) {
    const clave = `${data[i] >> 4},${data[i + 1] >> 4},${data[i + 2] >> 4}`;
    const grupo = veces.get(clave) ?? { n: 0, color: `rgb(${data[i]} ${data[i + 1]} ${data[i + 2]})` };
    grupo.n++;
    veces.set(clave, grupo);
  }
  tira.style.setProperty("--vivo", [...veces.values()].reduce((a, b) => (b.n > a.n ? b : a)).color);
}

let mirando = 0;
function tenir() {
  // Cuenta lo que toca el borde de abajo. Entre dos bloques seguidos hay una rendija: ahí se adelanta el color del siguiente
  const linea = tira.offsetHeight - 1;
  const cajas = bloques.map((b) => [b, b.getBoundingClientRect()]);
  const [debajo, caja] = cajas.find(([, r]) => r.top <= linea && r.bottom > linea)
    ?? (tira.dataset.tono ? cajas.find(([, r]) => r.top > linea && r.top < linea + 24) : null) ?? [];
  const tono = debajo?.dataset.tono ?? "";
  if (tono === "video") {
    colorDelVideo();
    mirando ||= setInterval(colorDelVideo, 120);
  } else {
    clearInterval(mirando);
    mirando = 0;
  }
  if (tira.dataset.tono !== tono) tira.dataset.tono = tono;
  tira.classList.toggle("unida", Boolean(caja) && caja.top <= linea && caja.top > linea - 70);
}

let pedido = 0;
const colocar = () => { pedido ||= requestAnimationFrame(() => { pedido = 0; tenir(); situar(); }); };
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
