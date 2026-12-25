/*
 * El sonido del vídeo, hecho con fórmulas como la imagen: ni muestras, ni bibliotecas, ni licencias. Cada efecto sale en el
 * segundo en que ocurre lo que se ve (los de escena.js y guion.md) y la música cierra el bucle en los mismos 51 segundos.
 *
 *   node video/sonido.mjs <carpeta>    deja efectos.wav y una mezcla con cada variante de la música
 *
 * El montaje horizontal y el vertical comparten reloj, así que el sonido vale para los dos.
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const aqui = path.dirname(fileURLToPath(import.meta.url));
const HZ = 48000;
const escena = fs.readFileSync(path.join(aqui, "escena.js"), "utf8");
/** Los segundos que manda la escena se leen de ella: si se mueve una sección, el sonido va detrás. */
const de = (nombre) => {
  const hallado = escena.match(new RegExp(`^(?:export )?const ${nombre} = ([\\d.]+);`, "m"));
  if (!hallado) throw new Error(`escena.js ya no tiene ${nombre}`);
  return Number(hallado[1]);
};
const [DURA, AVISADO, MES, COMPRA, IMPORTE, REVISA, GUARDA, SUMA, SEMANA, CRIPTOS, AMIGOS, VESTIR, CADA, ORDENADOR, AL_ANIO, CIERRE, VOLVER] =
  ["DURA", "AVISADO", "MES", "COMPRA", "IMPORTE", "REVISA", "GUARDA", "SUMA", "SEMANA", "CRIPTOS", "AMIGOS", "VESTIR", "CADA", "ORDENADOR", "AL_ANIO", "CIERRE", "VOLVER"].map(de);
const RUEDA = [AMIGOS + 1.9, AMIGOS + 3.1];
// Los tres primeros planos llevan otro reloj (`RELOJ`). Estos son sus momentos, ya en segundos del vídeo
const GIRA = 1.2;
const VUELA = 3.2;
const LLUEVE = 3.56;
const CORONA = 4.96;
const TRAZA = [6.27, 7.9];
const RODANDO = [7.93, 10.5];
const CRUCE = 9.57;

const N = DURA * HZ;
const TAU = Math.PI * 2;
const hz = (nota) => 440 * 2 ** ((nota - 69) / 12);
const mezcla = (a, b, u) => a + (b - a) * u;
const limitar = (x) => Math.min(1, Math.max(0, x));
let semilla = 7;
const ruido = () => { semilla = (semilla * 1664525 + 1013904223) >>> 0; return semilla / 2 ** 31 - 1; };

const pista = () => [new Float32Array(N), new Float32Array(N)];
/** Suma un sonido a una pista. Lo que pasa del final sigue en el principio, y así el bucle no tiene costura. */
function poner([izq, der], T, dura, onda, { nivel = 1, lado = 0 } = {}) {
  const desde = Math.round(T * HZ);
  const [gi, gd] = [Math.cos(((lado + 1) * Math.PI) / 4) * nivel, Math.sin(((lado + 1) * Math.PI) / 4) * nivel];
  for (let i = 0, n = Math.round(dura * HZ); i < n; i++) {
    const v = onda(i / HZ, i / n);
    const j = (((desde + i) % N) + N) % N;
    izq[j] += v * gi;
    der[j] += v * gd;
  }
}

/* ── Los instrumentos ── */

const golpe = (t, sube, baja) => (1 - Math.exp(-t / sube)) * Math.exp(-t / baja);

/** Metal: los modos de un disco pequeño, que no son armónicos. Los agudos se apagan antes. */
function moneda(p, T, nota, { nivel = 0.2, lado = 0, largo = 0.5 } = {}) {
  const f = hz(nota);
  const modos = [[1, 1, 1], [2.32, 0.55, 0.62], [3.87, 0.3, 0.4], [5.21, 0.16, 0.24]].filter(([r]) => f * r < 15000);
  poner(p, T, largo * 5, (t) => modos.reduce((s, [r, a, d]) => s + a * Math.sin(TAU * f * r * t) * golpe(t, 0.0012, largo * d), 0) + 0.5 * ruido() * Math.exp(-t / 0.0025), { nivel, lado });
}
/** Una lámina de madera o de metal blando, para la melodía. */
function lamina(p, T, nota, { nivel = 0.1, lado = 0, largo = 0.55 } = {}) {
  const f = hz(nota);
  poner(p, T, largo * 5, (t) => Math.sin(TAU * f * t) * golpe(t, 0.003, largo) + 0.28 * Math.sin(TAU * f * 3.98 * t) * golpe(t, 0.001, largo * 0.16) + 0.16 * Math.sin(TAU * f * 2 * t) * golpe(t, 0.003, largo * 0.5), { nivel, lado });
}
/** Aire: ruido por un filtro que se mueve de `f0` a `f1`. `cima` es cuándo suena más fuerte, de 0 a 1. */
function aire(p, T, dura, f0, f1, { nivel = 0.2, cima = 0.5, de = 0, a = 0, ancho = 0.7 } = {}) {
  for (const [canal, signo] of [[0, -1], [1, 1]]) {
    let [baja, banda] = [0, 0];
    const solo = [p[0], p[1]].map((x, i) => (i === canal ? x : new Float32Array(0)));
    poner(solo, T, dura, (t, u) => {
      const f = 2 * Math.sin((Math.PI * f0 * (f1 / f0) ** u) / HZ);
      baja += f * banda;
      banda += f * (ruido() - baja - ancho * banda);
      const forma = u < cima ? Math.sin((Math.PI / 2) * (u / cima)) ** 2 : Math.cos((Math.PI / 2) * ((u - cima) / (1 - cima))) ** 2;
      return banda * forma * Math.SQRT1_2 * (1 + signo * mezcla(de, a, u));
    }, { nivel: nivel * Math.SQRT2 });
  }
}
/** Un golpe grave y blando. */
const peso = (p, T, { nivel = 0.4, f = 52, largo = 0.16 } = {}) => {
  let fase = 0;
  poner(p, T, largo * 6, (t) => { fase += (TAU * (f + 70 * Math.exp(-t / 0.022))) / HZ; return Math.sin(fase) * golpe(t, 0.002, largo); }, { nivel });
};
/** El dedo en el cristal. */
const toque = (p, T, lado = 0.2) => {
  poner(p, T, 0.12, (t) => Math.sin(TAU * (900 + 900 * Math.exp(-t / 0.006)) * t) * golpe(t, 0.0008, 0.014) + 0.35 * ruido() * Math.exp(-t / 0.003), { nivel: 0.3, lado });
  peso(p, T, { nivel: 0.13, f: 130, largo: 0.03 });
};
/** Una moneda que rueda: un roce grave con el traqueteo del canto, más rápido cuanto más corre. */
function rodar(p, [desde, hasta], { nivel = 0.1, de = 0, a = 0, vueltas = 24 } = {}) {
  const dura = hasta - desde;
  let [fase, g1, g2] = [0, 0, 0];
  const canal = [new Float32Array(N), new Float32Array(N)];
  poner(canal, desde, dura, (t, u) => {
    const v = Math.sin(Math.PI * u) ** 0.8;
    fase += (vueltas * 1.6 * v) / dura / HZ;
    const r = ruido();
    g1 += (r - g1) * (0.03 + 0.05 * v);
    g2 += (r - g2) * 0.3;
    return v * (1.6 * g1 + 0.25 * (g2 - g1)) * (0.55 + 0.45 * Math.cos(TAU * fase) ** 6);
  }, { nivel });
  for (let i = Math.round(desde * HZ); i < hasta * HZ; i++) {
    const lado = mezcla(de, a, (i / HZ - desde) / dura);
    p[0][i] += canal[0][i] * (1 - Math.max(0, lado));
    p[1][i] += canal[1][i] * (1 + Math.min(0, lado));
  }
}

/* ── Los efectos, en el orden del guion ── */

// Re mayor pentatónica: cualquier nota de los efectos cabe en cualquier acorde de la música
const ESCALA = [62, 64, 66, 69, 71];
const grado = (i) => ESCALA[((i % 5) + 5) % 5] + 12 * Math.floor(i / 5);

function efectos() {
  const p = pista();
  // La media vuelta y el vuelo hasta las pilas
  aire(p, GIRA, 1.35, 320, 900, { nivel: 0.22, cima: 0.55 });
  moneda(p, 2.42, 81, { nivel: 0.055, largo: 0.7 });
  aire(p, VUELA, 1.7, 1100, 260, { nivel: 0.2, cima: 0.35, a: 0.55 });
  // Cada moneda de las siete pilas, cuando toca la de debajo: más aguda cuanto más alta
  const PILAS = [2, 4, 5, 6, 8, 11, 12];
  PILAS.forEach((cuantas, i) => {
    for (let j = 0; j < cuantas; j++) moneda(p, LLUEVE + (i * 0.065 + j * 0.066) * 0.81, grado(8 + i + (j % 4)), { nivel: 0.045 + 0.012 * (j === cuantas - 1), lado: (i - 3) * 0.2, largo: 0.13 });
  });
  moneda(p, CORONA, 78, { nivel: 0.12, lado: 0.4, largo: 0.6 });
  peso(p, CORONA, { nivel: 0.3 });
  moneda(p, CORONA + 0.26, 78, { nivel: 0.05, lado: 0.4, largo: 0.2 });
  // La línea une lo más alto de cada pila y la moneda rueda por ella
  PILAS.forEach((_, i) => lamina(p, mezcla(...TRAZA, 0.36 + 0.09 * i), grado(5 + i), { nivel: 0.05, lado: (i - 3) * 0.2, largo: 0.25 }));
  rodar(p, RODANDO, { nivel: 0.3, de: -0.3, a: 0.15 });
  // Cruza el límite y salta el aviso
  for (const [cuando, nota, nivel] of [[0.05, 81, 0.16], [0.19, 86, 0.19]]) {
    lamina(p, CRUCE + cuando, nota, { nivel, largo: 0.55 });
    moneda(p, CRUCE + cuando, nota, { nivel: nivel * 0.25, largo: 0.4 });
  }
  peso(p, CRUCE + 0.05, { nivel: 0.22, f: 70 });
  // El aviso se abre hasta ser el móvil y las monedas de la app caen en su pila
  aire(p, AVISADO - 0.05, 0.95, 300, 1500, { nivel: 0.26, cima: 0.6, a: 0.35 });
  for (let i = 0; i < 5; i++) moneda(p, AVISADO + 0.72 + i * 0.09, grado(10 + i), { nivel: 0.035, lado: 0.4, largo: 0.12 });
  // Los toques, y la onda que sale de cada botón
  for (const T of [MES, COMPRA, IMPORTE, REVISA, GUARDA, SEMANA]) toque(p, T);
  lamina(p, MES + 0.08, grado(9), { nivel: 0.04, lado: 0.2 });
  for (const T of [COMPRA, SEMANA]) aire(p, T + 0.05, 1.15, 220, 1300, { nivel: 0.2, cima: 0.62, de: 0.35, a: -0.1 });
  // La compra: la moneda cae en el total y el total sube
  aire(p, GUARDA + 0.05, SUMA - GUARDA, 500, 1700, { nivel: 0.13, cima: 0.85, a: 0.3 });
  moneda(p, SUMA, 74, { nivel: 0.13, lado: 0.25, largo: 0.5 });
  peso(p, SUMA, { nivel: 0.3 });
  [10, 12, 14].forEach((g, i) => lamina(p, SUMA + 0.09 + i * 0.085, grado(g), { nivel: 0.1, lado: 0.25, largo: 0.5 }));
  // Las cuatro barras de la semana
  for (let i = 0; i < 4; i++) lamina(p, SEMANA + 0.08 + i * 0.15, grado(5 + i * 2), { nivel: 0.06, lado: 0.15 + i * 0.1, largo: 0.3 });
  // Se hace de noche y salen los logos; al final vuelven a la moneda
  aire(p, CRIPTOS - 0.2, 1.3, 700, 180, { nivel: 0.26, cima: 0.3, de: 0.3 });
  for (let n = 0; n < 43; n++) lamina(p, CRIPTOS + 0.42 + n * 0.022, grado(10 + ((n * 7) % 11)), { nivel: 0.016 + 0.008 * (n % 3 === 0), lado: Math.sin(n * 2.4) * 0.75, largo: 0.12 });
  aire(p, AMIGOS - 0.65, 0.72, 400, 2200, { nivel: 0.17, cima: 0.88 });
  peso(p, AMIGOS + 0.02, { nivel: 0.24 });
  // Se abre el perfil y la moneda tapa los importes
  toque(p, AMIGOS + 1.2, -0.3);
  rodar(p, RUEDA, { nivel: 0.32, de: -0.3, a: 0.4, vueltas: 14 });
  [7, 10].forEach((g, i) => lamina(p, RUEDA[1] - 0.12 + i * 0.1, grado(g), { nivel: 0.085, lado: 0.3 }));
  // Diez temas, diez notas hacia arriba
  for (let i = 0; i < 10; i++) {
    lamina(p, VESTIR + i * CADA + 0.02, grado(5 + i), { nivel: 0.12, lado: i % 2 ? 0.25 : -0.25, largo: 0.45 });
    aire(p, VESTIR + i * CADA, 0.62, 350 + i * 40, 1300 + i * 90, { nivel: 0.085, cima: 0.5, de: -0.3, a: i % 2 ? 0.4 : -0.4 });
  }
  // El móvil se ensancha hasta ser la ventana, y el puntero recorre el año
  aire(p, ORDENADOR - 0.05, 1.05, 260, 1100, { nivel: 0.26, cima: 0.6, de: -0.4, a: 0.2 });
  peso(p, ORDENADOR + 0.8, { nivel: 0.2 });
  for (let i = 0; i < 12; i++) lamina(p, AL_ANIO + 0.45 + 2 * Math.acos(1 - (2 * (i + 0.5)) / 12) / Math.PI, 86, { nivel: 0.018, lado: -0.5 + i / 11, largo: 0.05 });
  // La ventana cae, baja la moneda y firma
  aire(p, CIERRE - 0.3, 1.0, 900, 220, { nivel: 0.2, cima: 0.5 });
  const FIRMA = CIERRE + 0.75;
  moneda(p, FIRMA, 74, { nivel: 0.13, lado: -0.2, largo: 0.9 });
  peso(p, FIRMA, { nivel: 0.34, largo: 0.22 });
  [10, 12, 15].forEach((g, i) => lamina(p, FIRMA + 0.17 * i, grado(g), { nivel: 0.13, largo: 0.8, lado: -0.1 + 0.1 * i }));
  aire(p, VOLVER, 1.25, 300, 850, { nivel: 0.18, cima: 0.5, de: -0.3 });
  return p;
}

/* ── La música: 75 pulsos justos, con los cambios de acorde donde cambia la sección ── */

const PULSO = DURA / 75;
const en = (pulso) => 0.07 + pulso * PULSO;
// Si menor, con las mismas notas que los efectos. Pulso en que entra, bajo y acorde, abierto y sin terceras dulces arriba
const ACORDES = [
  [0, 35, [54, 57, 62, 64]], [5, 31, [55, 59, 62, 66]], [11, 35, [54, 59, 61, 66]], [15, 40, [55, 59, 62, 66]],
  [19, 35, [54, 57, 61, 66]], [22, 31, [54, 59, 62, 66]], [26, 42, [52, 57, 61, 64]], [30, 31, [55, 59, 62, 69]],
  [34, 35, [54, 57, 62, 64]], [37, 40, [55, 59, 62, 66]], [40, 42, [54, 57, 61, 64]], [44, 31, [54, 59, 62, 66]],
  [47, 35, [54, 59, 61, 66]], [51, 42, [54, 57, 61, 64]], [54, 31, [55, 59, 62, 66]], [57, 33, [57, 61, 64, 71]],
  [60, 35, [54, 57, 62, 66]], [64, 31, [55, 59, 62, 69]], [68, 38, [57, 62, 64, 69]], [72, 42, [54, 57, 61, 64]]
];
const SECCIONES = [0, 11, 19, 26, 34, 40, 47, 54, 60, 68];
const acordeEn = (pulso) => ACORDES.findLast(([p]) => p <= pulso);
/** Cuánta fuerza lleva cada tramo, de 0 a 1: abre y cierra casi vacío y respira en «Comparte tu cartera». */
const FUERZA = [[0, 0.15], [5, 0.35], [11, 0.55], [19, 0.8], [26, 0.9], [34, 0.8], [40, 0.7], [47, 0.25], [54, 1], [60, 0.95], [68, 0.15]];
const fuerza = (pulso) => FUERZA.findLast(([p]) => p <= pulso)[1];

/** Onda de sierra por un filtro que se cierra: la nota corta y opaca de un sintetizador. */
function pulsada(p, T, nota, { nivel = 0.1, lado = 0, abre = 900, largo = 0.16 } = {}) {
  const f = hz(nota);
  let [a, b, x, y] = [0, 0, 0.13, 0.61];
  poner(p, T, largo * 6, (t) => {
    x = (x + f / HZ) % 1; y = (y + (f * 1.004) / HZ) % 1;
    const k = 1 - Math.exp((-TAU * (180 + abre * Math.exp(-t / (largo * 0.7)))) / HZ);
    a += (x + y - 1 - a) * k; b += (a - b) * k;
    return b * golpe(t, 0.003, largo) * limitar((largo * 6 - t) / 0.03);
  }, { nivel, lado });
}
/** Una tecla con fieltro: grave, redonda y sin brillo. */
function tecla(p, T, nota, { nivel = 0.1, lado = 0, largo = 1.3 } = {}) {
  const f = hz(nota);
  poner(p, T, largo * 4, (t) => [1, 0.5, 0.2, 0.1, 0.04].reduce((s, a, i) => s + a * Math.sin(TAU * f * (i + 1) * (1 + 0.0004 * i * i) * t) * golpe(t, 0.006, largo / (1 + 0.8 * i)), 0) * limitar((largo * 4 - t) / 0.1), { nivel, lado });
}
/** Ruido corto y agudo: el plato, o la caja si es más larga. */
function seco(p, T, { nivel, lado = 0, largo = 0.014, cuerpo = 0 }) {
  let antes = 0;
  poner(p, T, largo * 7, (t) => { const x = ruido(); const agudo = x - antes; antes = x; return (agudo + cuerpo * x) * golpe(t, 0.001, largo); }, { nivel, lado });
}
function colchon(p, nivel, corte) {
  ACORDES.forEach(([pulso, , notas], i) => {
    const dura = ((ACORDES[i + 1]?.[0] ?? 75) - pulso) * PULSO + 0.9;
    for (const [k, nota] of notas.entries()) for (const lado of [-0.8, 0.8]) {
      const f = hz(nota) * (1 + 0.0022 * lado * (k % 2 ? 1 : -1));
      let [x, a, b] = [(k * 0.37 + lado) % 1, 0, 0];
      poner(p, en(pulso) - 0.25, dura, (t) => {
        x = (x + f / HZ) % 1;
        const c = 1 - Math.exp((-TAU * corte * (0.8 + 0.35 * fuerza(pulso) + 0.2 * Math.sin(TAU * 0.09 * t + k))) / HZ);
        a += (2 * x - 1 - a) * c; b += (a - b) * c;
        return b * (limitar(t / 0.8) * limitar((dura - t) / 0.9)) ** 2;
      }, { nivel, lado });
    }
  });
}
const bajo = (p, T, dura, nota, nivel) => {
  const f = hz(nota);
  // Los armónicos dejan que se siga la línea en los altavoces de un portátil
  poner(p, T, dura, (t) => limitar(t / 0.008) * limitar((dura - t) / 0.06) * (Math.sin(TAU * f * t) + 0.5 * Math.sin(TAU * 2 * f * t) + 0.22 * Math.sin(TAU * 3 * f * t) + 0.08 * Math.sin(TAU * 5 * f * t)), { nivel });
};

// Cuánto suena cada una debajo de los efectos, que son los que mandan
const DEBAJO = { electronica: 0.72, minimalista: 0.58 };
const VARIANTES = {
  /** Electrónica sobria: sintetizador grave en semicorcheas, bajo sincopado y una caja que cae cada cuatro pulsos. */
  electronica() {
    const [notas, golpes] = [pista(), pista()];
    colchon(notas, 0.042, 900);
    const bombos = [];
    for (let s = 0; s < 300; s++) {
      const pulso = s / 4;
      const v = fuerza(pulso);
      const [, raiz, acorde] = acordeEn(pulso);
      const paso = Math.round((pulso - SECCIONES.findLast((x) => x <= pulso)) * 4) % 16;
      // 3 + 3 + 2, el acento que empuja sin melodía
      const acento = [0, 3, 6, 8, 11, 14].includes(paso);
      if (acento || v > 0.5) pulsada(notas, en(pulso), acento ? acorde[(paso * 5) % 4] : acorde[0] - 12, { nivel: (acento ? 0.14 : 0.07) * (0.5 + 0.5 * v), abre: 900 + 2300 * v, lado: acento ? 0.35 * Math.sin(s) : 0 });
      if (v > 0.3 && [0, 6, 10].includes(paso)) bajo(notas, en(pulso), PULSO * (paso === 0 ? 1.3 : 0.8), raiz < 35 ? raiz + 12 : raiz, 0.12);
      if (v > 0.5 && [0, 10].includes(paso)) { peso(golpes, en(pulso), { nivel: 0.3 * v, f: 46, largo: 0.12 }); bombos.push(en(pulso)); }
      if (v > 0.5 && paso === 8) { seco(golpes, en(pulso), { nivel: 0.1 * v, largo: 0.045, cuerpo: 0.7 }); seco(golpes, en(pulso) + 0.012, { nivel: 0.06 * v, largo: 0.03, lado: 0.4 }); }
      if (v > 0.5 && paso % 2 === 0) seco(golpes, en(pulso), { nivel: paso % 4 ? 0.05 * v : 0.025 * v, lado: 0.3 });
    }
    // Con cada bombo, el resto se encoge un instante
    for (const T of bombos) for (let i = 0, n = 0.3 * HZ; i < n; i++) for (const x of notas) x[(Math.round(T * HZ) + i) % N] *= 1 - 0.45 * Math.exp(-i / HZ / 0.09) * limitar((n - i) / 2000);
    return notas.map((x, k) => x.map((v, i) => v + golpes[k][i]));
  },
  /** Minimalista: teclas graves muy espaciadas sobre un latido continuo. Sin batería. */
  minimalista() {
    const p = pista();
    colchon(p, 0.045, 700);
    ACORDES.forEach(([pulso, raiz, acorde], i) => {
      const v = fuerza(pulso);
      const fin = ACORDES[i + 1]?.[0] ?? 75;
      tecla(p, en(pulso), raiz + 12, { nivel: 0.15, largo: 1.6 });
      acorde.forEach((nota, k) => tecla(p, en(pulso) + k * 0.018, nota, { nivel: 0.065, lado: (k - 1.5) * 0.3 }));
      if (fin - pulso > 2) tecla(p, en(pulso + 1.5), acorde[3], { nivel: 0.075, lado: 0.3 });
      if (fin - pulso > 3 && v > 0.3) tecla(p, en(pulso + 2.5), acorde[1], { nivel: 0.07, lado: -0.3 });
    });
    for (let c = 0; c < 150; c++) {
      const pulso = c / 2;
      const v = fuerza(pulso);
      const [, raiz] = acordeEn(pulso);
      if (v > 0.2) pulsada(p, en(pulso), raiz + 12, { nivel: (c % 2 ? 0.13 : 0.2) * (0.4 + 0.6 * v), abre: 260 + 500 * v, largo: 0.13 });
      if (v > 0.5 && c % 4 === 0) peso(p, en(pulso), { nivel: 0.2 * v, f: 44, largo: 0.14 });
    }
    return p;
  }
};

/* ── La sala y la mezcla ── */

/** Eco de una sala pequeña. Da dos vueltas al bucle y se queda con la segunda, que ya trae la cola de la primera. */
function sala(p, cuanto) {
  return p.map((x, canal) => {
    const y = new Float32Array(N);
    for (const ms of [29.7, 37.1, 41.1, 43.7]) {
      const n = Math.round(((ms + canal * 0.9) / 1000) * HZ);
      const cola = new Float32Array(n);
      const vuelve = 10 ** ((-3 * n) / HZ / 1.5);
      let blando = 0;
      for (let i = 0; i < 2 * N; i++) {
        const sale = cola[i % n];
        blando += (sale - blando) * 0.45;
        cola[i % n] = x[i % N] + blando * vuelve;
        if (i >= N) y[i - N] += sale * 0.25;
      }
    }
    for (const ms of [5, 1.7]) {
      const n = Math.round((ms / 1000) * HZ);
      const cola = new Float32Array(n);
      for (let i = 0; i < 2 * N; i++) {
        const [entra, sale] = [y[i % N], cola[i % n]];
        cola[i % n] = entra + sale * 0.6;
        if (i >= N) y[i - N] = sale - 0.6 * cola[i % n];
      }
    }
    return x.map((v, i) => v + cuanto * y[i]);
  });
}
/** La música se aparta un poco en los tres momentos que tienen que oírse. */
const apartar = (T) => 1 - [CRUCE, SUMA, CIERRE + 0.75].reduce((s, a) => s + 0.45 * limitar((T - a + 0.12) / 0.12) * Math.exp(-Math.max(0, T - a) / 0.5), 0);

function guardar(fichero, [izq, der]) {
  const datos = Buffer.alloc(44 + N * 4);
  datos.write("RIFF", 0); datos.writeUInt32LE(36 + N * 4, 4); datos.write("WAVEfmt ", 8); datos.writeUInt32LE(16, 16);
  datos.writeUInt16LE(1, 20); datos.writeUInt16LE(2, 22); datos.writeUInt32LE(HZ, 24); datos.writeUInt32LE(HZ * 4, 28);
  datos.writeUInt16LE(4, 32); datos.writeUInt16LE(16, 34); datos.write("data", 36); datos.writeUInt32LE(N * 4, 40);
  let tope = 0;
  // Los picos se redondean en vez de cortarse
  const blando = (x) => { tope = Math.max(tope, Math.abs(x)); return Math.tanh(x * 0.9) / 0.9; };
  for (let i = 0; i < N; i++) [izq, der].forEach((x, k) => datos.writeInt16LE(Math.round(32767 * Math.max(-1, Math.min(1, blando(x[i])))), 44 + i * 4 + k * 2));
  fs.writeFileSync(fichero, datos);
  console.log(path.basename(fichero), "pico antes de redondear:", tope.toFixed(2));
}

const salida = process.argv[2];
if (!salida) throw new Error("Falta la carpeta de salida");
fs.mkdirSync(salida, { recursive: true });
const NIVEL = 1.75;
const fx = sala(efectos(), 0.22);
const sumar = (a, b, debajo) => a.map((x, k) => x.map((v, i) => NIVEL * (v + (b ? debajo * b[k][i] * apartar(i / HZ) : 0))));
guardar(path.join(salida, "efectos.wav"), sumar(fx));
for (const [nombre, tocar] of Object.entries(VARIANTES)) guardar(path.join(salida, `${nombre}.wav`), sumar(fx, sala(tocar(), 0.22), DEBAJO[nombre]));
