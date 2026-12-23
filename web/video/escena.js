/*
 * El vídeo de la web, cuadro a cuadro: `dibujar(t)` pinta el segundo `t` del guion (guion.md). Las monedas usan la malla,
 * los materiales y la física de la web; el resto son formas planas. Medidas en radios de moneda: 100 píxeles cada uno, si la cámara no se aleja.
 */
import { GROSOR, alturaDe, caida, tiempoDeCaida } from "../public/js/fisica.js";
import { DATOS_POR_MONEDA, FRAGMENTO, FRAGMENTO_SUELO, MAX_PILAS, VERTICE, VERTICE_SUELO, malla } from "../public/js/materiales.js";

export const DURA = 12;
// Con «?vertical» sale el montaje para el móvil: el mismo guion, con la cámara más lejos donde no cabría
const VERTICAL = new URLSearchParams(location.search).has("vertical");
const [ANCHO, ALTO] = VERTICAL ? [1080, 1350] : [1920, 1080];
const U = 100;
const DISTANCIA = 30;
const VUELTA = Math.PI * 2;

const AMARILLO = "#FFDC6E";
const PALIDO = "#FFEBAA";
const CIELO = "#A9CBF6";
const CIELO_CLARO = "#CFE1FA";
const AZUL = "#659FED";
const NARANJA = "#F07A12";
const LINEA = "#F58A24";
const TINTA = "#17130E";
// Fondo y moneda de cada tema, en el orden en que salen las ondas
const TEMAS = [
  ["#FFB6A8", "#F0654F"], ["#C6BBFF", "#7B68EE"], ["#9FDEC4", "#2BAE7A"], ["#FFC3A0", "#F2763A"], ["#97DDDD", "#22A6A6"],
  ["#FFBFD0", "#E5577E"], ["#B5C1FF", "#5B6EE8"], ["#B9D3AF", "#6E9A5E"], ["#A9CBF6", "#3C86E8"]
];

const limitar = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
const pasar = (a, b, x) => limitar((x - a) / (b - a));
const mezcla = (a, b, t) => a + (b - a) * t;
const suave = (x) => x * x * x * (x * (6 * x - 15) + 10);
const tramo = (a, b, x) => suave(pasar(a, b, x));
const frenar = (x) => 1 - (1 - x) ** 3;
const azar = (n) => { const x = Math.sin(n * 127.1 + 311.7) * 43758.5453; return x - Math.floor(x); };
const lineal = (hex) => [1, 3, 5].map((i) => (parseInt(hex.slice(i, i + 2), 16) / 255) ** 2.2);

/* ── El mundo: siete pilas y la curva que las une y sigue hacia la derecha ── */

const PILAS = [[2, 0], [3, 1], [4, 1], [5, 1], [6, 2], [8, 3], [9, 4]].map(([puesto, ganado], i) => ({ x: (i - 3) * 2.4, puesto, ganado }));
const ULTIMA = PILAS[6];
const CIMA = (ULTIMA.puesto + ULTIMA.ganado) * GROSOR; // la última naranja es la protagonista
const FRONTERA = 10.6;
const LIMITE = 8.3;
const FINAL = 21.5;
const NUDOS = [[-14, 0.2], [-10, 0.35], ...PILAS.map((p) => [p.x, (p.puesto + p.ganado) * GROSOR]), [10.2, 3.15], [13.2, 4.9], [15.8, 4.35], [19.6, 8.0], [22.6, 9.3], [26, 8.9], [31, 11], [40, 12.5]];

/** La curva pasa por los nudos sin inventarse subidas entre ellos (Fritsch y Carlson). */
const pendientes = (() => {
  const d = NUDOS.slice(1).map(([x, y], i) => (y - NUDOS[i][1]) / (x - NUDOS[i][0]));
  return NUDOS.map((_, i) => {
    if (!i) return d[0];
    if (i === d.length) return d[i - 1];
    return d[i - 1] * d[i] <= 0 ? 0 : (2 * d[i - 1] * d[i]) / (d[i - 1] + d[i]);
  });
})();
function curva(x) {
  const i = Math.max(0, NUDOS.findIndex(([nx]) => nx > x) - 1);
  const [[x0, y0], [x1, y1]] = [NUDOS[i], NUDOS[i + 1]];
  const h = x1 - x0;
  const s = (x - x0) / h;
  return y0 * (1 + 2 * s) * (1 - s) ** 2 + h * pendientes[i] * s * (1 - s) ** 2 + y1 * s * s * (3 - 2 * s) + h * pendientes[i + 1] * s * s * (s - 1);
}
const RODANDO = (() => {
  let largo = 0;
  const tabla = [];
  for (let x = ULTIMA.x; x <= FINAL + 0.001; x += 0.02) { tabla.push(largo); largo += Math.hypot(0.02, curva(x + 0.02) - curva(x)); }
  return { en: (x) => tabla[Math.round(limitar((x - ULTIMA.x) / 0.02, 0, tabla.length - 1))] };
})();
const RUEDA = RODANDO.en(FINAL) / (2 * VUELTA); // el radio con el que da dos vueltas justas y acaba con la M derecha
const GRANDE = 3.9;

/* ── La cámara ── */

function camara(t) {
  const baja = tramo(1.5, 2.75, t);
  const sigue = tramo(4.6, 6.1, t);
  const inclinacion = 0.36 * (baja - tramo(4.35, 5.05, t));
  const x = recorrido(t);
  const pilas = VERTICAL ? 4.4 : 3.35;
  return {
    zoom: VERTICAL ? 1 - 0.39 * tramo(1.5, 2.75, t) + 0.17 * tramo(4.9, 6.1, t) + 0.22 * tramo(8.7, 9.9, t) : 1,
    x: mezcla(0, x + (VERTICAL ? 0 : 1.2), sigue) + (VERTICAL ? 0 : 1.1) * tramo(6.2, 7.3, t),
    alto: mezcla(mezcla(13, pilas, baja), mezcla(pilas + 0.25, curva(x) + 1.1, tramo(4.8, 6.2, t)), tramo(4.4, 5.4, t)),
    inclinacion
  };
}
const recorrido = (t) => mezcla(ULTIMA.x, FINAL, (() => { const s = pasar(4.95, 7.75, t); return s < 0.5 ? 2 * s * s : 1 - 2 * (1 - s) ** 2; })());

const CAM = {};
const radio = () => U * CAM.zoom;
function proyectar(x, y, z = 0) {
  const [c, s] = [Math.cos(CAM.inclinacion), Math.sin(CAM.inclinacion)];
  const w = (DISTANCIA - (s * y + c * z)) / DISTANCIA;
  return [ANCHO / 2 + ((x - CAM.x) * radio()) / w, ALTO / 2 - ((c * y - s * z - CAM.alto) / w) * radio()];
}

/* ── Las monedas ── */

/** La protagonista. `angulo` solo crece: media vuelta más es la otra cara. */
function protagonista(t) {
  const DE_CARA = Math.PI / 2;
  const lugar = alturaDe(ULTIMA.puesto + ULTIMA.ganado - 1);
  // Las dos caras
  let angulo = DE_CARA + Math.PI * tramo(0.45, 1.75, t);
  let tamano = GRANDE * (1 + 0.05 * Math.sin(Math.PI * pasar(0.45, 1.75, t)));
  let [x, y, z, giro] = [0, CAM.alto, 0, 0];
  // Hacia la pila más alta: un arco, ya sin freno al llegar
  const v = pasar(2.05, 4.0, t);
  if (v > 0) {
    const e = v * v * (1.7 - 0.7 * v);
    angulo += 1.5 * Math.PI * (0.35 * suave(v) + 0.65 * v * v);
    tamano = mezcla(GRANDE, 1, 1 - (1 - v) ** 2.2);
    x = ULTIMA.x * mezcla(v, suave(v), 0.6);
    y = mezcla(CAM.alto, lugar, e) + 11 * v * (1 - v);
    z = 2 * Math.sin(Math.PI * v);
  }
  // Posada: un vaivén corto y se acaba
  if (t > 4) { const u = t - 4; y = lugar + Math.max(0, 1.6 * u * (1 - u / 0.16)) * (u < 0.16); }
  // Salta, se pone de pie sobre la línea y rueda
  const pie = pasar(4.45, 5.0, t);
  if (pie > 0) {
    angulo = 3 * Math.PI + DE_CARA * suave(pie);
    tamano = mezcla(1, RUEDA, suave(pie));
    const q = recorrido(t);
    const inclina = Math.atan((curva(q + 0.05) - curva(q - 0.05)) / 0.1) * tramo(4.95, 5.3, t);
    x = q - Math.sin(inclina) * RUEDA;
    y = mezcla(lugar, curva(q) + Math.cos(inclina) * (RUEDA + 0.13), suave(pie)) + 4.4 * pie * (1 - pie);
    giro = RODANDO.en(q) / RUEDA;
    // Al cruzar el límite, un latido
    const p = pasar(CRUCE, CRUCE + 0.5, t);
    tamano *= 1 + 0.13 * Math.sin(Math.PI * p) * (1 - p);
  }
  // Los temas: vuelve al centro girando y crece hasta llenar el cuadro
  const c = pasar(8.7, 11.75, t);
  if (c > 0) {
    const centro = tramo(8.7, 9.7, t);
    x = mezcla(x, CAM.x, centro);
    y = mezcla(y, CAM.alto, centro);
    angulo = 3.5 * Math.PI + 3 * Math.PI * (1 - (1 - c) ** 2.6) * suave(limitar(c * 4));
    tamano = mezcla(RUEDA, GRANDE, 0.22 * centro + 0.78 * tramo(10.1, 11.75, t));
  }
  // De cara va siempre un poco recostada: se le ve el canto y recoge la luz de arriba
  angulo -= 0.2 * (1 - tramo(2.05, 2.6, t) + tramo(4.6, 5.1, t));
  return { x, y, z, giro, angulo, rumbo: 0, tamano, tipo: 2, puesto: AZUL, ganado: NARANJA };
}
let CRUCE = 0;
for (let t = 5; t < 8 && !CRUCE; t += 1 / 240) if (curva(recorrido(t)) + RUEDA > LIMITE) CRUCE = t;

function monedasDePilas(t) {
  if (t < 1.4 || t > 6.6) return [];
  return PILAS.flatMap((p, i) => {
    const total = p.puesto + p.ganado - (i === 6 ? 1 : 0);
    const mias = Array.from({ length: total }, (_, j) => {
      const s = i * 31 + j * 7;
      // Cada una tiene su instante de llegada, y sale de por encima del cuadro esté donde esté la cámara
      const llega = 2.35 + i * 0.065 + j * 0.066;
      const alto = camara(llega - 0.7).alto + (VERTICAL ? 12.5 : 7) - alturaDe(j);
      const angulo = 0.1 + 0.14 * azar(s + 2);
      const camino = caida({ alto, velocidad: 7, angulo, giro: 0.6 + 1.2 * azar(s + 3), rebote: 0.12 });
      const u = t - llega + tiempoDeCaida(alto - Math.sin(angulo), 7);
      if (u < 0) return null;
      const q = camino.en(u);
      return { pila: i, x: p.x + (azar(s) - 0.5) * 0.08, y: alturaDe(j) + q.y, z: (azar(s + 1) - 0.5) * 0.08, falta: q.y, giro: (azar(s + 4) - 0.5) * 0.9, angulo: q.angulo, rumbo: azar(s + 5) * VUELTA, tamano: 1, tipo: j < p.puesto ? 0 : 1, puesto: AZUL, ganado: NARANJA };
    }).filter(Boolean);
    // Ninguna atraviesa a la de debajo
    mias.forEach((k, j) => { if (j) k.y = Math.max(k.y, mias[j - 1].y + GROSOR); });
    return mias;
  });
}

const ondaDe = (i) => 8.75 + i * 0.2;
function monedasDeTemas(t, centro) {
  return TEMAS.flatMap(([, color], i) => [0, 1].map((j) => {
    const u = (t - ondaDe(i) - 0.12 - j * 0.1) / 1.25;
    if (u <= 0 || u >= 1) return null;
    const s = i * 2 + j;
    const a = s * 2.399 + 0.4; // el ángulo de oro reparte las salidas sin que se repitan
    const lejos = 1.2 + 14 * (0.45 * u + 0.55 * u * u);
    return {
      x: centro.x + Math.cos(a) * lejos, y: centro.y + Math.sin(a) * lejos * 0.8, z: -4, giro: a, rumbo: azar(s) * VUELTA,
      angulo: Math.PI / 2 + (azar(s + 9) > 0.5 ? 1 : -1) * (0.5 + 4.2 * u), tamano: 0.25 + 1.55 * frenar(limitar(u * 1.6)), tipo: 0, puesto: color, ganado: color
    };
  }).filter(Boolean));
}

/* ── La gráfica ── */

const lienzo = document.querySelector("canvas");
[lienzo.width, lienzo.height] = [ANCHO, ALTO];
const c = lienzo.getContext("2d");
const capa = document.createElement("canvas");
[capa.width, capa.height] = [ANCHO, ALTO];
const gl = capa.getContext("webgl2", { antialias: true, alpha: true, premultipliedAlpha: true, preserveDrawingBuffer: true });

function programa(vertice, fragmento) {
  const p = gl.createProgram();
  for (const [tipo, texto] of [[gl.VERTEX_SHADER, vertice], [gl.FRAGMENT_SHADER, fragmento]]) {
    const s = gl.createShader(tipo);
    gl.shaderSource(s, texto);
    gl.compileShader(s);
    gl.attachShader(p, s);
  }
  gl.linkProgram(p);
  if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(p));
  return { usar: () => gl.useProgram(p), de: (nombre) => gl.getUniformLocation(p, nombre) };
}
const monedaGl = programa(VERTICE, FRAGMENTO);
const sueloGl = programa(VERTICE_SUELO, FRAGMENTO_SUELO);
const forma = malla(224);
const vaoMoneda = gl.createVertexArray();
gl.bindVertexArray(vaoMoneda);
gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
gl.bufferData(gl.ARRAY_BUFFER, forma.vertices, gl.STATIC_DRAW);
for (const [i, desde] of [[0, 0], [1, 12]]) { gl.enableVertexAttribArray(i); gl.vertexAttribPointer(i, 3, gl.FLOAT, false, 24, desde); }
gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, gl.createBuffer());
gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, forma.indices, gl.STATIC_DRAW);
const copias = gl.createBuffer();
gl.bindBuffer(gl.ARRAY_BUFFER, copias);
for (const [i, n, desde] of [[2, 4, 0], [3, 4, 16], [4, 3, 32]]) {
  gl.enableVertexAttribArray(i);
  gl.vertexAttribPointer(i, n, gl.FLOAT, false, DATOS_POR_MONEDA * 4, desde);
  gl.vertexAttribDivisor(i, 1);
}
const vaoSuelo = gl.createVertexArray();
gl.bindVertexArray(vaoSuelo);
gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([0, 0, 1, 0, 0, 1, 1, 1]), gl.STATIC_DRAW);
gl.enableVertexAttribArray(0);
gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);

const LUZ = [-0.62, 0.95, 0.5].map((v, _, l) => v / Math.hypot(...l));

/** Pinta un grupo de monedas encima de lo que ya hay en el cuadro. */
function monedas(grupo, { suelo = false } = {}) {
  if (!grupo.length) return;
  const [s, k] = [Math.sin(CAM.inclinacion), Math.cos(CAM.inclinacion)];
  const pilas = new Float32Array(MAX_PILAS * 4);
  if (suelo) PILAS.forEach((p, i) => {
    const mias = grupo.filter((m) => m.pila === i);
    const llegadas = mias.filter((m) => m.falta < 0.6);
    const cerca = Math.max(0, ...mias.map((m) => 1 - m.falta / 3.2));
    pilas.set([p.x - CAM.x, 0, llegadas.length ? Math.max(...llegadas.map((m) => m.y)) + GROSOR / 2 : 0, limitar(cerca)], i * 4);
  });
  const comunes = (p) => {
    p.usar();
    gl.uniformMatrix3fv(p.de("uGiro"), false, [1, 0, 0, 0, k, s, 0, -s, k]);
    gl.uniform1f(p.de("uDistancia"), DISTANCIA);
    gl.uniform4f(p.de("uCamara"), (2 * radio()) / ANCHO, (2 * radio()) / ALTO, 0, 0);
    gl.uniform1f(p.de("uAlto"), CAM.alto);
    gl.uniform4fv(p.de("uPilas"), pilas);
    gl.uniform1i(p.de("uCuantas"), suelo ? PILAS.length : 0);
    gl.uniform3fv(p.de("uLuz"), LUZ);
  };
  gl.viewport(0, 0, ANCHO, ALTO);
  gl.clearColor(0, 0, 0, 0);
  gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
  if (suelo) {
    comunes(sueloGl);
    gl.uniform4f(sueloGl.de("uCaja"), -14 - CAM.x, 18 - CAM.x, -12, 5);
    gl.uniform4f(sueloGl.de("uSombra"), 0.48, 0.33, 0.02, 0.46);
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    gl.disable(gl.DEPTH_TEST);
    gl.disable(gl.CULL_FACE);
    gl.bindVertexArray(vaoSuelo);
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
    gl.disable(gl.BLEND);
  }
  gl.enable(gl.DEPTH_TEST);
  gl.enable(gl.CULL_FACE);
  comunes(monedaGl);
  gl.uniform3fv(monedaGl.de("uAmbiente"), lineal("#F3F1EE"));
  gl.uniform1f(monedaGl.de("uNoche"), 0);
  gl.bindVertexArray(vaoMoneda);
  gl.bindBuffer(gl.ARRAY_BUFFER, copias);
  const roza = (hueco) => Math.max(0, 1 - Math.max(0, hueco) / 0.9) ** 1.5;
  const colores = Map.groupBy(grupo, (m) => m.puesto + m.ganado);
  for (const mias of colores.values()) {
    const datos = mias.flatMap((m, i) => {
      const [abajo, arriba] = [mias[i - 1], mias[i + 1]];
      const encima = suelo && arriba?.pila === m.pila ? arriba.y - m.y - GROSOR : 9;
      const debajo = suelo ? (abajo?.pila === m.pila ? m.y - abajo.y - GROSOR : m.y - GROSOR / 2) : 9;
      return [m.x - CAM.x, m.y, m.z, m.giro, m.rumbo, m.angulo, m.tipo, roza(encima), m.pila ?? 7, roza(debajo), m.tamano];
    });
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(datos), gl.DYNAMIC_DRAW);
    gl.uniform3fv(monedaGl.de("uColores"), [...lineal(mias[0].puesto), ...lineal(mias[0].ganado)]);
    gl.drawElementsInstanced(gl.TRIANGLES, forma.indices.length, gl.UNSIGNED_SHORT, 0, mias.length);
  }
  c.drawImage(capa, 0, 0);
}

/* ── Las formas planas ── */

function circulo(x, y, r, color) { if (r <= 0) return; c.fillStyle = color; c.beginPath(); c.arc(x, y, r, 0, VUELTA); c.fill(); }

/** Sombra blanda en la pared del fondo, detrás de la moneda grande. */
function sombraGrande(m) {
  const fuerza = 0.3 * tramo(1.6, GRANDE, m.tamano);
  if (!fuerza) return;
  const [x, y] = proyectar(m.x, m.y, m.z);
  const r = m.tamano * radio();
  c.save();
  c.translate(x + r * 0.13, y + r * 0.2);
  c.scale(1, mezcla(0.3, 1, Math.abs(Math.sin(m.angulo))));
  const g = c.createRadialGradient(0, 0, r * 0.6, 0, 0, r * 1.16);
  g.addColorStop(0, `rgba(122,84,4,${fuerza})`);
  g.addColorStop(0.55, `rgba(122,84,4,${fuerza * 0.62})`);
  g.addColorStop(1, "rgba(122,84,4,0)");
  c.fillStyle = g;
  c.beginPath(); c.arc(0, 0, r * 1.2, 0, VUELTA); c.fill();
  c.restore();
}

function trazarCurva(hasta) {
  c.beginPath();
  for (let x = -13; x < hasta; x += 0.06) c.lineTo(...proyectar(x, curva(x)));
  c.lineTo(...proyectar(hasta, curva(hasta)));
}

/** El fondo cambia de color en una frontera del mundo, y la zona bajo la curva va un tono más clara. */
function graficaDeFondo(t) {
  const [frontera] = proyectar(FRONTERA, 0);
  if (frontera < ANCHO) { c.fillStyle = CIELO; c.fillRect(frontera, 0, ANCHO - frontera, ALTO); }
  const lleno = tramo(4.6, 5.3, t);
  if (!lleno) return;
  c.save();
  trazarCurva(39);
  c.lineTo(ANCHO * 3, ALTO * 3); c.lineTo(-ANCHO * 3, ALTO * 3); c.closePath();
  c.clip();
  c.globalAlpha = lleno;
  c.fillStyle = PALIDO; c.fillRect(0, 0, Math.min(ANCHO, frontera), ALTO);
  if (frontera < ANCHO) { c.fillStyle = CIELO_CLARO; c.fillRect(Math.max(0, frontera), 0, ANCHO, ALTO); }
  c.restore();
}

function lineaDeCurva(t) {
  const dibujada = t < 5 ? mezcla(-12, ULTIMA.x, tramo(4.3, 4.98, t)) : recorrido(t);
  if (t < 4.3) return;
  c.strokeStyle = LINEA; c.lineWidth = 26; c.lineJoin = c.lineCap = "round";
  trazarCurva(dibujada);
  c.stroke();
}

function limite(t) {
  const ver = tramo(5.9, 6.5, t);
  if (!ver) return;
  const [x0, y] = proyectar(FRONTERA, LIMITE);
  c.strokeStyle = TINTA; c.lineWidth = 6; c.lineCap = "round"; c.setLineDash([2, 22]);
  c.beginPath(); c.moveTo(Math.max(x0 + 20, -40), y); c.lineTo(mezcla(Math.max(x0, 0), ANCHO + 60, ver), y); c.stroke();
  c.setLineDash([]);
}

function ondasDelAviso(t, [x, y]) {
  for (const i of [0, 1]) {
    const u = pasar(CRUCE + i * 0.17, CRUCE + 0.95 + i * 0.17, t);
    if (!u || u === 1) continue;
    c.strokeStyle = "#fff"; c.globalAlpha = (1 - u) ** 0.8; c.lineWidth = 34 * (1 - u) + 2;
    c.beginPath(); c.arc(x, y, RUEDA * radio() + 330 * frenar(u), 0, VUELTA); c.stroke();
    c.globalAlpha = 1;
  }
}

const CAMPANA = new Path2D("M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.73 21a2 2 0 0 1-3.46 0");
function aviso(t, [mx, my]) {
  const sale = pasar(CRUCE + 0.06, CRUCE + 0.56, t);
  if (!sale || t > 9.6) return;
  // Un muelle: se pasa un poco y vuelve
  const muelle = 1 - Math.exp(-6.5 * sale) * Math.cos(9 * sale) * (1 - sale);
  const [w, h] = [840, 178];
  c.save();
  if (VERTICAL) c.translate(ANCHO / 2, my - 290); else c.translate(mx + 210 + w / 2, my - 40);
  c.scale(muelle, muelle);
  c.translate(-w / 2, -h / 2);
  c.fillStyle = "rgba(20,40,80,.16)"; c.beginPath(); c.roundRect(8, 22, w - 16, h, 60); c.fill();
  c.fillStyle = TINTA; c.beginPath(); c.roundRect(0, 0, w, h, 60); c.fill();
  circulo(94, h / 2, 54, AMARILLO);
  c.save();
  const u = t - CRUCE - 0.3;
  c.translate(94, h / 2 - 26);
  c.rotate(u > 0 ? 0.42 * Math.exp(-3.4 * u) * Math.sin(21 * u) : 0);
  c.scale(2.5, 2.5); c.translate(-12, -3);
  c.strokeStyle = TINTA; c.lineWidth = 2.3; c.lineCap = c.lineJoin = "round"; c.stroke(CAMPANA);
  c.restore();
  c.fillStyle = "#fff"; c.textBaseline = "alphabetic";
  c.font = "600 41px Outfit"; c.fillText("Bitcoin ha superado los 80.000 €", 178, 82);
  c.globalAlpha = 0.78; c.font = "400 33px Outfit"; c.fillText("Ahora está a 80.120 €", 178, 128);
  c.restore();
}

function ondasDeTemas(t, [x, y]) {
  const fondos = [...TEMAS.map(([f]) => f), AMARILLO];
  fondos.forEach((color, i) => circulo(x, y, radioDeOnda(i, t), color));
}
function radioDeOnda(i, t) { const u = pasar(ondaDe(i), ondaDe(i) + 1.15, t); return 1500 * (0.3 * u + 0.7 * u * u); }

const DISCO = VERTICAL ? 500 : 640;
const disco = (t) => DISCO * (t < 6 ? 1 - tramo(1.9, 2.7, t) : frenar(pasar(11.0, 11.95, t)));

export function dibujar(segundo) {
  const t = ((segundo % DURA) + DURA) % DURA;
  Object.assign(CAM, camara(t));
  const m = protagonista(t);
  const donde = proyectar(m.x, m.y, m.z);
  c.globalAlpha = 1;
  c.fillStyle = AMARILLO; c.fillRect(0, 0, ANCHO, ALTO);
  if (t > 4.3 && t < 10.2) graficaDeFondo(t);
  monedas(monedasDePilas(t), { suelo: true });
  if (t < 10.2) { limite(t); lineaDeCurva(t); ondasDelAviso(t, donde); }
  if (t < 8.75) aviso(t, donde);
  else if (t < 9.6) { aviso(t, proyectar(...puntoDelAviso)); }
  ondasDeTemas(t, donde);
  circulo(ANCHO / 2, ALTO / 2, disco(t), PALIDO);
  // Las de colores salen de dentro de las ondas: no se ven fuera de la primera
  c.save();
  c.beginPath(); c.arc(...donde, radioDeOnda(0, t), 0, VUELTA); c.clip();
  monedas(monedasDeTemas(t, m));
  c.restore();
  sombraGrande(m);
  monedas([m]);
}
// Cuando la moneda se va al centro, el aviso se queda donde estaba y las ondas lo tapan
Object.assign(CAM, camara(8.7));
const alAvisar = protagonista(8.7);
const puntoDelAviso = [alAvisar.x, alAvisar.y];

await Promise.all([document.fonts.load("600 41px Outfit"), document.fonts.load("400 33px Outfit")]);
window.dibujar = dibujar;
window.cuadro = (t) => { dibujar(t); return lienzo.toDataURL("image/jpeg", 0.95); };
