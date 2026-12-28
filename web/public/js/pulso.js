/*
 * El punto del logotipo se escapa y recorre el titular a saltos. Se mueve como en los dibujos animados: se agacha antes de
 * saltar, se estira en el aire, se aplasta al caer y las letras ceden con su peso. Se mete en el hueco de la «y», le cuesta
 * salir y vuelve al logotipo cayendo desde arriba. Pasa una vez al entrar y otra cada vez que se pulsa el logotipo.
 * Medidas en tamaños de letra del titular (em) y segundos.
 */
import { quieto } from "./movimiento.js";

const titular = document.querySelector(".entrada h1");
const logo = document.querySelector(".marca svg");
const circulos = [...logo.querySelectorAll("circle")];

// De la fuente: altura de cada letra y dónde se pisa, en unidades de 2000 por em
const ALTAS = { L: [1350, 190], l: [1570, 238], t: [1451, 330] };
const CORRIENTE = 1202;
const RADIO = 0.1;
const GRAVEDAD = 62;
const APOYO = 0.11;       // lo que dura cada pisada
const MUELLE = Math.PI / APOYO; // la letra vuelve a su sitio justo al despegar
// Letra de «Loqueaportasyloqueganas» y cuánto sube el salto que llega a ella. Sobre lo aportado pasa a pasitos; sobre lo ganado, cada vez más alto
const PISADAS = [[0, 0.5], [3, 0.55], [5, 0.42], [9, 0.42], [11, 0.36], [12, 0.75], [13, 1.15], [16, 0.5], [18, 0.6], [20, 0.8], [22, 1.05]];
const HUECO = 12;         // la «y»
const ATASCO = 0.85;
const HONDO = 0.16;       // lo que llega a hundirse en ella
const IMPULSO = 0.34;     // lo que se agacha antes del salto final
const FUERA = 0.4;
const ESPERA = 0.24;      // arriba, donde no se ve
const VUELTA = 0.24;
const REMATE = 0.7;

const entre = (a, b, x) => Math.min(1, Math.max(0, (x - a) / (b - a)));
const mezcla = (a, b, t) => a + (b - a) * t;
const suave = (t) => t * t * (3 - 2 * t);

/** Cada letra en su caja, para poder pisarla. Quien usa un lector de pantalla sigue oyendo la frase entera. */
function separarLetras() {
  const frase = titular.textContent;
  titular.setAttribute("aria-label", frase);
  for (const mitad of titular.children) {
    mitad.setAttribute("aria-hidden", "true");
    const palabras = mitad.textContent.split(" ").map((palabra) => {
      const caja = document.createElement("span");
      caja.className = "palabra";
      for (const l of palabra) { const letra = document.createElement("i"); letra.textContent = l; caja.append(letra); }
      return caja;
    });
    mitad.replaceChildren(...palabras.flatMap((caja, i) => (i ? [" ", caja] : [caja])));
  }
  return [...titular.querySelectorAll("i")];
}

const letras = separarLetras();
const punto = document.createElement("div");
punto.className = "pulso";
punto.setAttribute("aria-hidden", "true");
punto.append(document.createElement("i"), document.createElement("i"));
const halo = punto.firstElementChild;

let em = 0;
let sitios = [];
let guion = [];
let fin = 0;
let reloj = 0;
let ultimo = 0;
let pedido = 0;

/** Dónde se pisa cada letra, en la página. */
function medir() {
  em = parseFloat(getComputedStyle(titular).fontSize);
  const regla = document.createElement("b");
  sitios = letras.map((letra) => {
    letra.style.transform = "";
    letra.append(regla);
    const base = regla.getBoundingClientRect().bottom + scrollY;
    regla.remove();
    const caja = letra.getBoundingClientRect();
    const [alto, x] = ALTAS[letra.textContent] ?? [CORRIENTE, (caja.width / em) * 1000];
    letra.style.transformOrigin = `50% ${base - scrollY - caja.top}px`;
    return { x: caja.left + scrollX + (x / 2000) * em, base, alto: (alto / 2000) * em };
  });
}

/** El centro del punto dentro del logotipo, que va fijo con la cabecera, y su radio. */
function casa() {
  const caja = circulos[1].getBoundingClientRect();
  return { x: caja.left + caja.width / 2 + scrollX, y: caja.top + caja.height / 2 + scrollY, r: caja.width / 2 };
}

const cima = (i) => sitios[i].base - sitios[i].alto - RADIO * em;

/** Cuándo pasa cada cosa. Lo que dura un salto sale de lo que sube y lo que baja. */
function escribir() {
  guion = [];
  let t = 0.5; // antes se hincha y se agacha en su sitio
  let y = casa().y;
  PISADAS.forEach(([i, sube], n) => {
    const llega = cima(i);
    const alto = Math.min(y, llega) - sube * em;
    const [subir, bajar] = [y, llega].map((de) => Math.sqrt((2 * (de - alto)) / em / GRAVEDAD));
    const posa = t + subir + bajar;
    const dura = i === HUECO ? ATASCO : n === PISADAS.length - 1 ? IMPULSO : APOYO;
    guion.push({ i, n, sale: t, posa, deja: posa + dura, alto, subir, velocidad: Math.sqrt(2 * GRAVEDAD * ((llega - alto) / em)) });
    t = posa + dura;
    y = llega;
  });
  fin = t + FUERA + ESPERA + VUELTA + REMATE;
}

function poner(x, y, r, { sx = 1, sy = 1, rumbo = 0, onda = 0 } = {}) {
  punto.style.transform = `translate(${x}px, ${y}px) rotate(${rumbo}rad) scale(${r * sx}, ${r * sy}) rotate(${-rumbo}rad)`;
  halo.style.transform = `scale(${2 + 1.5 * onda})`;
  halo.style.opacity = 0.22 * (1 - 0.6 * onda);
}
/** Se estira en la dirección en la que va, poco a poco desde que despega (`suelto`, de 0 a 1). */
function volar(x, y, r, vx, vy, suelto = 1) {
  const k = suelto * Math.min(0.42, Math.hypot(vx, vy) / em / 34);
  poner(x, y, r, { sx: 1 + k, sy: 1 - k * 0.62, rumbo: Math.atan2(vy, vx) });
}

/** La letra pisada se hunde y rebota un par de veces, cada vez menos. */
function ceder(t) {
  const formas = letras.map(() => [1, 1, 0, 0]);
  for (const { i, n, posa, deja, velocidad } of guion) {
    if (t < posa) break;
    const forma = formas[i];
    if (i === HUECO) {
      const u = t - posa;
      if (t < deja) {
        // Forcejea: cada tirón es más fuerte que el anterior
        const lucha = entre(0.25, ATASCO - 0.16, u) * (t < deja - 0.16 ? 1 : 0);
        forma[0] += 0.1 * suave(entre(0, 0.12, u)) + 0.05 * lucha;
        forma[1] -= 0.05 * suave(entre(0, 0.12, u)) + 0.14 * suave(entre(ATASCO - 0.16, ATASCO, u));
        forma[2] = 0.09 * lucha * Math.sin(u * 34);
      } else {
        const v = t - deja;
        forma[1] += 0.24 * Math.exp(-7 * v) * Math.cos(26 * v + 2.4);
        forma[0] += 0.12 * Math.exp(-7 * v) * Math.cos(26 * v);
      }
      continue;
    }
    if (n === PISADAS.length - 1) {
      const agachado = 0.34 * Math.sin((entre(0, IMPULSO, t - posa) * Math.PI) / 2);
      const v = t - deja;
      const s = v < 0 ? agachado : 0.34 * Math.exp(-6 * v) * Math.cos(24 * v);
      forma[1] -= s;
      forma[0] += s * 0.4;
      // Al despegar, la palabra entera pega un bote, de la última letra a la primera
      if (v > 0) for (let k = 18; k < 22; k++) {
        const w = v - (22 - k) * 0.045;
        if (w > 0) formas[k][3] -= 0.17 * Math.exp(-5 * w) * Math.abs(Math.sin(13 * w));
      }
      continue;
    }
    const u = t - posa;
    const s = Math.min(0.26, velocidad / 38) * Math.exp(-5.5 * u) * Math.sin(MUELLE * u);
    forma[1] -= s;
    forma[0] += s * 0.45;
  }
  letras.forEach((letra, i) => {
    const [sx, sy, giro, y] = formas[i];
    const quieta = Math.abs(sx - 1) + Math.abs(sy - 1) + Math.abs(giro) + Math.abs(y) < 0.0015;
    const nueva = quieta ? "" : `translateY(${y}em) rotate(${giro}rad) scale(${sx}, ${sy})`;
    if (letra.style.transform !== nueva) letra.style.transform = nueva;
  });
  return formas;
}

function cuadro(t) {
  const hogar = casa();
  const grande = RADIO * em;
  const formas = ceder(t);
  const primero = guion[0];
  const ultimoPaso = guion.at(-1);

  if (t < primero.sale) {
    // Un latido, y se agacha para coger impulso
    const late = Math.sin(Math.PI * entre(0, 0.24, t));
    const agacha = suave(entre(0.26, 0.48, t));
    const r = hogar.r * (1 + 0.35 * late);
    return poner(hogar.x, hogar.y + hogar.r * 0.4 * agacha, r, { sx: 1 + 0.35 * agacha, sy: 1 - 0.4 * agacha, onda: late });
  }

  const paso = guion.find((p) => t < p.deja);
  if (paso) {
    const { i, n, sale, posa, alto, subir, deja } = paso;
    const suelo = cima(i);
    if (t < posa) {
      const de = n ? { x: sitios[guion[n - 1].i].x, y: cima(guion[n - 1].i) } : hogar;
      const q = (t - sale) / (posa - sale);
      const v = t - sale - subir;
      const vy = GRAVEDAD * em * v;
      const y = alto + (GRAVEDAD * em * v * v) / 2;
      const r = n ? grande : mezcla(hogar.r, grande, suave(q));
      const suelto = entre(0, 0.06, t - sale);
      const desdeElHueco = n && guion[n - 1].i === HUECO ? HONDO * em * (1 - suelto) : 0;
      return volar(mezcla(de.x, sitios[i].x, q), y + desdeElHueco, r, (sitios[i].x - de.x) / (posa - sale), vy, suelto);
    }
    const u = t - posa;
    if (i === HUECO) {
      const cae = suave(entre(0, 0.14, u));
      const tira = entre(0.25, ATASCO - 0.16, u) * (t < deja - 0.16 ? 1 : 0);
      const carga = suave(entre(ATASCO - 0.16, ATASCO, u));
      const hondo = 0.11 * cae + (HONDO - 0.11) * carga - 0.035 * tira * Math.abs(Math.sin(u * 17));
      return poner(sitios[i].x + 0.02 * em * tira * Math.sin(u * 34), suelo + hondo * em, grande, { sx: 1 - 0.24 * cae + 0.12 * carga, sy: 1 + 0.2 * cae - 0.3 * carga });
    }
    const final = n === guion.length - 1;
    const aplasta = final ? 0.95 * Math.sin((entre(0, IMPULSO, u) * Math.PI) / 2) : Math.sin((Math.PI * u) / APOYO) * Math.min(1, paso.velocidad / 9);
    const sy = 1 - 0.42 * aplasta;
    const top = sitios[i].base - sitios[i].alto * formas[i][1];
    return poner(sitios[i].x, top - grande * sy, grande, { sx: 1 + 0.42 * aplasta, sy, onda: final ? 0 : entre(0, APOYO, u) * 0.5 });
  }

  // Sale disparado hacia arriba, tarda un momento y cae sobre el logotipo
  const u = t - ultimoPaso.deja;
  if (u < FUERA + ESPERA) {
    const de = cima(ultimoPaso.i);
    const sube = de - (scrollY - 4 * grande);
    const q = entre(0, FUERA, u);
    const suelto = entre(0, 0.06, u);
    const agachado = (0.34 * sitios[ultimoPaso.i].alto + 0.4 * grande) * (1 - suelto);
    return volar(sitios[ultimoPaso.i].x, de + agachado - sube * q * (1.6 - 0.6 * q), grande, 0, u < FUERA ? -30 * em : 0, suelto);
  }
  const baja = u - FUERA - ESPERA;
  if (baja < VUELTA) {
    const q = baja / VUELTA;
    const arriba = scrollY - 4 * grande;
    return volar(hogar.x, mezcla(arriba, hogar.y, q * (0.5 + 0.5 * q)), mezcla(grande, hogar.r, q), 0, 22 * em);
  }
  const v = baja - VUELTA;
  const golpe = Math.exp(-7 * v) * Math.sin(24 * v);
  logo.style.transform = `scale(${1 + 0.16 * golpe}, ${1 - 0.3 * golpe})`;
  const dentro = casa();
  poner(dentro.x, dentro.y, hogar.r, { sx: 1 + 0.4 * golpe, sy: 1 - 0.4 * golpe, onda: Math.sin(Math.PI * entre(0, 0.45, v)) });
}

function acabar() {
  cancelAnimationFrame(pedido);
  pedido = 0;
  punto.remove();
  circulos.forEach((c) => { c.style.visibility = ""; });
  logo.style.transform = "";
  letras.forEach((l) => { l.style.transform = ""; });
}

function seguir(ms) {
  reloj += ultimo ? Math.min(1 / 30, (ms - ultimo) / 1000) : 0;
  ultimo = ms;
  // Quien ya ha pasado del titular no necesita que termine
  if (reloj >= fin || scrollY > innerHeight * 0.7) return acabar();
  cuadro(reloj);
  pedido = requestAnimationFrame(seguir);
}

function empezar() {
  if (pedido || quieto.matches || scrollY > innerHeight * 0.3) return;
  medir();
  escribir();
  reloj = 0;
  ultimo = 0;
  circulos.forEach((c) => { c.style.visibility = "hidden"; });
  document.body.append(punto);
  cuadro(0);
  pedido = requestAnimationFrame(seguir);
}

addEventListener("resize", () => { if (pedido) acabar(); });
document.fonts.ready.then(() => setTimeout(() => {
  if (!document.hidden) return empezar();
  document.addEventListener("visibilitychange", empezar, { once: true });
}, 900));
document.querySelector(".marca").addEventListener("click", () => { if (scrollY < 4) empezar(); else addEventListener("scrollend", empezar, { once: true }); });

/** Para mirarla cuadro a cuadro en las pruebas. */
export const verEn = (t) => { cancelAnimationFrame(pedido); if (!pedido) { medir(); escribir(); document.body.append(punto); circulos.forEach((c) => { c.style.visibility = "hidden"; }); } pedido = -1; cuadro(t); return fin; };
