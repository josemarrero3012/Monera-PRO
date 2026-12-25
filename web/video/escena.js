/*
 * El vídeo de la web, cuadro a cuadro: `dibujar(t)` pinta el segundo `t` del guion (guion.md). Los tres primeros planos son un
 * mundo con su cámara y su propio reloj; los demás, secciones con titular en las que la moneda va de una a otra. Las monedas usan la malla,
 * los materiales y la física de la web; el resto son formas planas. Medidas en radios de moneda: 100 píxeles cada uno, si la cámara no se aleja.
 */
import { GROSOR, alturaDe, caida, tiempoDeCaida } from "../public/js/fisica.js";
import { DATOS_POR_MONEDA, FRAGMENTO, FRAGMENTO_SUELO, MAX_PILAS, VERTICE, VERTICE_SUELO, malla } from "../public/js/materiales.js";

export const DURA = 44.8;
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
const MARINO = "#123F7D";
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
    zoom: VERTICAL ? 1 - 0.39 * tramo(1.5, 2.75, t) + 0.17 * tramo(4.9, 6.1, t) : 1,
    x: mezcla(0, x + (VERTICAL ? 0 : 1.2), sigue) + (VERTICAL ? 0 : 1.1) * tramo(6.2, 7.3, t),
    alto: mezcla(mezcla(13, pilas, baja), mezcla(pilas + 0.25, curva(x) + 1.1, tramo(4.8, 6.2, t)), tramo(4.4, 5.4, t)) + (VERTICAL ? 1.3 * tramo(5.6, 7.2, t) : 0),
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

/* ── La gráfica ── */

const lienzo = document.querySelector("canvas");
[lienzo.width, lienzo.height] = [ANCHO, ALTO];
const c = lienzo.getContext("2d");
c.imageSmoothingQuality = "high"; // las pantallas se reducen a la tercera parte: sin esto, la letra pequeña hace dientes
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
function sombraGrande(m, tono = "122,84,4") {
  const fuerza = 0.3 * tramo(1.6, GRANDE, m.tamano);
  if (!fuerza) return;
  const [x, y] = proyectar(m.x, m.y, m.z);
  const r = m.tamano * radio();
  c.save();
  c.translate(x + r * 0.13, y + r * 0.2);
  c.scale(1, mezcla(0.3, 1, Math.abs(Math.sin(m.angulo))));
  const g = c.createRadialGradient(0, 0, r * 0.6, 0, 0, r * 1.16);
  g.addColorStop(0, `rgba(${tono},${fuerza})`);
  g.addColorStop(0.55, `rgba(${tono},${fuerza * 0.62})`);
  g.addColorStop(1, `rgba(${tono},0)`);
  c.fillStyle = g;
  c.beginPath(); c.arc(0, 0, r * 1.2, 0, VUELTA); c.fill();
  c.restore();
}

function trazarCurva(hasta) {
  c.beginPath();
  for (let x = -13; x < hasta; x += 0.06) c.lineTo(...proyectar(x, curva(x)));
  c.lineTo(...proyectar(hasta, curva(hasta)));
}

/** El fondo cambia de color en una frontera del mundo y la zona bajo la curva va un tono más clara. */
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

const AVISO = [840, 178];
const centroDelAviso = ([mx, my]) => (VERTICAL ? [ANCHO / 2, my - 225] : [mx + 210 + AVISO[0] / 2, my - 40]);
const CAMPANA = new Path2D("M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.73 21a2 2 0 0 1-3.46 0");
function aviso(t, [mx, my]) {
  const sale = pasar(CRUCE + 0.06, CRUCE + 0.56, t);
  if (!sale) return;
  // Un muelle: se pasa un poco y vuelve
  const muelle = 1 - Math.exp(-6.5 * sale) * Math.cos(9 * sale) * (1 - sale);
  const [w, h] = AVISO;
  c.save();
  c.translate(...centroDelAviso([mx, my]));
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

/* ── Titulares: cada línea sube desde detrás de un borde y se va por arriba ── */

/** El cuerpo con el que un titular cabe en su ancho. */
function cuerpoDe({ lineas, cuerpo, letra = CARTEL, espacio = -0.02, ancho = 9999 }) {
  c.save();
  c.font = letra.replace("CUERPO", cuerpo); c.letterSpacing = `${espacio * cuerpo}px`;
  const n = cuerpo * Math.min(1, ancho / Math.max(...lineas.map((l) => c.measureText(l).width)));
  c.restore();
  return n;
}
const CARTEL = "800 condensed CUERPOpx Anybody";
const llegar = (x) => 1 - (1 - x) ** 4;
function titular(T, texto) {
  const { lineas, x, y, color, entra, sale, letra = CARTEL, espacio = -0.02, alto = 0.93, alinear = "left" } = texto;
  if (T < entra || T > sale + 0.45) return;
  c.save();
  c.textBaseline = "alphabetic"; c.textAlign = alinear; c.fillStyle = color;
  const n = cuerpoDe(texto);
  c.font = letra.replace("CUERPO", n); c.letterSpacing = `${espacio * n}px`;
  lineas.forEach((linea, i) => {
    const e = llegar(pasar(entra + i * 0.09, entra + 0.75 + i * 0.09, T));
    const s = pasar(sale + i * 0.04, sale + 0.36 + i * 0.04, T) ** 2.4;
    if (!e || s === 1) return;
    const base = y + n * (0.76 + i * alto);
    c.save();
    c.beginPath(); c.rect(-ANCHO, base - n * 0.98, ANCHO * 3, n * 1.24); c.clip();
    c.fillText(linea, x, base + n * 1.25 * (1 - e - s));
    c.restore();
  });
  c.restore();
}
const APOYO = "400 CUERPOpx Outfit";
// Dónde va el titular de cada sección: junto al móvil o, en vertical, encima
const TEXTO = VERTICAL ? { x: 72, y: 84, cuerpo: 150, ancho: 936 } : { x: 130, y: 330, cuerpo: 168, ancho: 900 };

/* ── El móvil: las pantallas de la app, sacadas con pantallas.cjs ── */

const { sitios, temas } = await (await fetch("pantallas/pantallas.json")).json();
const cargar = async (url) => { const i = new Image(); i.src = url; await i.decode(); return i; };
const NOMBRES = ["cartera-7d", "cartera-mes", "cartera-ano", "cartera-comprada", "nueva", "nueva-500", "revisa", "amigo", ...["mes", "ano"].map((n) => `ordenador${VERTICAL ? "-vertical" : ""}-${n}`), ...temas.map((n) => `tema-${n}`)];
const PANTALLA = Object.fromEntries(await Promise.all(NOMBRES.map(async (n) => [n, await cargar(`pantallas/${n}.png`)])));
const FORMA = PANTALLA.amigo.width / PANTALLA.amigo.height;
const DERECHA = VERTICAL ? { x: 540, y: 905, h: 830 } : { x: 1420, y: 540, h: 968 };
const IZQUIERDA = VERTICAL ? { x: 540, y: 1175, h: 830 } : { x: 500, y: 540, h: 968 };

/** Pinta dentro del móvil con medidas de 0 a su ancho y de 0 a su alto. */
function enMovil({ x, y, h, giro = 0 }, pintar) {
  const w = h * FORMA;
  c.save();
  c.translate(x, y); c.rotate(giro); c.translate(-w / 2, -h / 2);
  pintar(w, h);
  c.restore();
}
function movil(donde, imagen, tono = "90,62,4") {
  enMovil(donde, (w, h) => {
    c.save();
    c.shadowColor = `rgba(${tono},.42)`; c.shadowBlur = 70; c.shadowOffsetY = 34;
    c.fillStyle = "#15120f"; c.beginPath(); c.roundRect(3, 3, w - 6, h - 6, w * 0.138); c.fill();
    c.restore();
    c.drawImage(imagen, 0, 0, w, h);
  });
}
const HOJA = 0.3885; // dónde empieza la hoja de revisión, de 0 a 1
const enPantalla = (w, h) => { const m = w * 0.0281; c.beginPath(); c.roundRect(m, m, w - 2 * m, h - 2 * m, w * 0.112); c.clip(); };
/** El punto del cuadro donde cae el centro de un botón. */
const puntoDe = ({ x, y, h }, [a, b, w, k]) => [x + (a + w / 2 - 0.5) * h * FORMA, y + (b + k / 2 - 0.5) * h];

/** Un toque del dedo: el círculo llega, aprieta y suelta. */
function toque(T, cuando, [x, y]) {
  const u = pasar(cuando - 0.38, cuando + 0.34, T);
  if (!u || u === 1) return;
  const ver = Math.min(1, u * 4, (1 - u) * 3.4);
  const aprieta = 1 - 0.32 * Math.exp(-(((T - cuando) / 0.09) ** 2));
  c.globalAlpha = 0.34 * ver;
  circulo(x, y, 36 * aprieta * (1.5 - 0.5 * ver), TINTA);
  c.globalAlpha = 0.8 * ver;
  c.strokeStyle = "#fff"; c.lineWidth = 4; c.beginPath(); c.arc(x, y, 36 * aprieta * (1.5 - 0.5 * ver), 0, VUELTA); c.stroke();
  c.globalAlpha = 1;
}
function anillo(T, cuando, [x, y], r, color, lejos = 260) {
  const u = pasar(cuando, cuando + 0.7, T);
  if (!u || u === 1) return;
  c.globalAlpha = (1 - u) ** 0.8; c.strokeStyle = color; c.lineWidth = 26 * (1 - u) + 2;
  c.beginPath(); c.arc(x, y, r + lejos * frenar(u), 0, VUELTA); c.stroke();
  c.globalAlpha = 1;
}

/* ── El orden de las secciones ── */

const RELOJ = [[0, 0], [1.2, 0.45], [2.5, 1.75], [3.2, 2.05], [5.35, 4.2], [7, 4.38], [7.5, 4.65], [10.9, 8], [13, 8.65]];
const AVISADO = 13;   // el aviso se abre
const MES = 15;
const ANO = 16.2;
const COMPRA = 17.7;  // se pulsa el «+»
const EUROS = 18.65;  // 500 €
const REVISAR = 19.4;
const GUARDA = 20.4;
const SUMA = 21.35;   // la moneda llega al total
const CRIPTOS = 22.8;
const AMIGOS = 27.5;
const VESTIR = 32.3;
const CADA = 0.34;
const ORDENADOR = 36.2; // el móvil se abre en la ventana del ordenador
const CIERRE = 40.1;
const VOLVER = 42.8;

const NUBE = VERTICAL ? [540, 890] : [1400, 540];
const PILDORA = VERTICAL ? { x: 540, y: 640, w: 700, h: 150 } : { x: 1330, y: 850, w: 720, h: 164 };
const FIRMA = VERTICAL ? { x: 540, y: 470, r: 2.5 } : { x: 560, y: 540, r: 2.35 };
const TOTAL = puntoDe(DERECHA, sitios.total);

const radioDeOnda = (u) => 2300 * (0.3 * u + 0.7 * u * u);
const ONDAS = [
  { t: COMPRA + 0.05, de: puntoDe(DERECHA, sitios.nueva), color: AMARILLO },
  { t: CRIPTOS - 0.15, de: TOTAL, color: TINTA },
  { t: AMIGOS, de: NUBE, color: MARINO },
  ...[...TEMAS.map(([f]) => f), AMARILLO].map((color, i) => ({ t: VESTIR + i * CADA, de: [IZQUIERDA.x, IZQUIERDA.y], color }))
];
const ondaEn = (o, T) => radioDeOnda(pasar(o.t, o.t + 1.15, T));

/* ── La moneda, de sección en sección. Aquí se mide en píxeles del cuadro ── */

const DE_CARA = Math.PI / 2 - 0.2;
const enCuadro = (x, y, r, angulo, giro = 0, colores = {}) => ({ x: (x - ANCHO / 2) / U, y: FIJA.alto + (ALTO / 2 - y) / U, z: 0, giro, rumbo: 0, angulo, tamano: r, tipo: 2, puesto: AZUL, ganado: NARANJA, ...colores });
// La misma altura que al principio: el material oscurece lo que está cerca del suelo
const FIJA = { zoom: 1, x: 0, alto: 13, inclinacion: 0 };

// Cómo está todo al acabar el mundo: de ahí sale el móvil y se va la moneda
const reloj = (T) => suaveEntre(RELOJ, T);
function suaveEntre(nudos, x) {
  const d = nudos.slice(1).map(([a, b], i) => (b - nudos[i][1]) / (a - nudos[i][0]));
  const m = nudos.map((_, i) => (!i ? d[0] : i === d.length ? d[i - 1] : (2 * d[i - 1] * d[i]) / (d[i - 1] + d[i])));
  const i = Math.max(0, Math.min(d.length - 1, nudos.findIndex(([a]) => a > x) - 1));
  if (x >= nudos.at(-1)[0]) return nudos.at(-1)[1];
  const [[x0, y0], [x1, y1]] = [nudos[i], nudos[i + 1]];
  const h = x1 - x0;
  const s = (x - x0) / h;
  return y0 * (1 + 2 * s) * (1 - s) ** 2 + h * m[i] * s * (1 - s) ** 2 + y1 * s * s * (3 - 2 * s) + h * m[i + 1] * s * s * (s - 1);
}
const PARADO = RELOJ.at(-1)[1];
Object.assign(CAM, camara(PARADO));
const alParar = (() => { const m = protagonista(PARADO); const [px, py] = proyectar(m.x, m.y); return { ...m, px, py, r: (m.tamano * radio()) / U }; })();

function monedaDeSeccion(T) {
  // Sale por arriba cuando el aviso se abre
  if (T < AVISADO + 0.9) {
    const u = Math.max(0, T - AVISADO);
    return enCuadro(alParar.px - 60 * u, alParar.py - 900 * u - 1500 * u * u, alParar.r, alParar.angulo + 7 * u * u, alParar.giro);
  }
  // La compra: cae girando sobre el total y se funde con él
  if (T > GUARDA + 0.15 && T < SUMA) {
    const u = pasar(GUARDA + 0.15, SUMA, T);
    const v = u * u * (1.5 - 0.5 * u);
    return enCuadro(mezcla(VERTICAL ? 120 : 760, TOTAL[0], u), mezcla(-260, TOTAL[1], v) + (VERTICAL ? 0 : 180 * Math.sin(Math.PI * u) * (1 - u)), mezcla(2.3, 0.3, u ** 1.6), DE_CARA + 4 * Math.PI * (u - 1), 0.5 * (1 - u));
  }
  // Sale del total y se queda en el centro de las criptomonedas, girando despacio
  const nube = CRIPTOS - 0.3;
  if (T > nube && T < AMIGOS + 0.1) {
    const u = pasar(nube, nube + 1.05, T);
    const e = suave(u);
    const r = mezcla(0.3, VERTICAL ? 1.5 : 1.75, e) * (1 + 0.12 * Math.exp(-(((T - AMIGOS + 0.1) / 0.16) ** 2)));
    return enCuadro(mezcla(TOTAL[0], NUBE[0], e), mezcla(TOTAL[1], NUBE[1], e) - 200 * Math.sin(Math.PI * e), r, DE_CARA + 3 * Math.PI * e + 2 * Math.PI * tramo(CRIPTOS + 1.7, CRIPTOS + 3.3, T));
  }
  // Baja a la píldora, rueda por encima y tapa los euros a su paso
  if (T >= AMIGOS + 0.1 && T < VESTIR + 0.7) {
    const { x, y, w, h } = PILDORA;
    const r = h * 0.0072;
    const [x0, x1] = [x - w / 2 - r * 40, x + w / 2 + r * 40];
    const baja = pasar(AMIGOS + 0.1, AMIGOS + 1.35, T);
    const rueda = tramo(RUEDA0, RUEDA1, T);
    const giro = ((x1 - x0) * rueda) / (r * U);
    if (baja < 1) return enCuadro(mezcla(NUBE[0], x0, suave(baja)), mezcla(NUBE[1], y, baja * baja) - 260 * Math.sin(Math.PI * baja) * (1 - baja), mezcla(VERTICAL ? 1.5 : 1.75, r, suave(baja)), DE_CARA + 5 * Math.PI + 2 * Math.PI * suave(baja));
    const u = Math.max(0, T - VESTIR + 0.25);
    return enCuadro(mezcla(x0, x1, rueda) + 500 * u * u, y - 700 * u - 2200 * u * u, r, DE_CARA + 5 * Math.PI, giro + 3 * u);
  }
  // El cierre: cae, firma y vuelve a ser la moneda del principio
  if (T > CIERRE - 0.2) {
    const cae = pasar(CIERRE - 0.2, CIERRE + 0.75, T);
    const v = suave(pasar(VOLVER, VOLVER + 1.1, T));
    const bote = T > CIERRE + 0.75 ? 46 * Math.exp(-5 * (T - CIERRE - 0.75)) * Math.sin(13 * (T - CIERRE - 0.75)) : 0;
    const y = mezcla(mezcla(-420, FIRMA.y, cae * cae) + bote * (1 - v), ALTO / 2, v);
    return enCuadro(mezcla(FIRMA.x, ANCHO / 2, v), y, mezcla(FIRMA.r, GRANDE, v), DE_CARA - 5 * Math.PI + 2 * Math.PI * frenar(cae) + 3 * Math.PI * v);
  }
  return null;
}
const RUEDA0 = AMIGOS + 1.9;
const RUEDA1 = AMIGOS + 3.1;

/* ── Las secciones ── */

const enTema = (T) => T > VESTIR && T < ORDENADOR + 0.3;

function cartera(T) {
  if (T > CRIPTOS + 0.6) return;
  const abre = suave(pasar(AVISADO, AVISADO + 0.62, T));
  const cae = pasar(CRIPTOS - 0.35, CRIPTOS + 0.45, T) ** 2;
  const donde = { ...DERECHA, y: DERECHA.y + 1300 * cae, giro: 0.12 * cae };
  if (abre < 1) {
    // El aviso crece hasta ser el móvil
    const [ax, ay] = centroDelAviso([alParar.px, alParar.py]);
    const W = DERECHA.h * FORMA;
    const [x, y, w, h] = [mezcla(ax, DERECHA.x, abre), mezcla(ay, DERECHA.y, abre), mezcla(AVISO[0], W, abre), mezcla(AVISO[1], DERECHA.h, abre)];
    c.save();
    c.fillStyle = "#15120f"; c.beginPath(); c.roundRect(x - w / 2, y - h / 2, w, h, mezcla(60, W * 0.14, abre)); c.fill();
    c.clip();
    c.globalAlpha = tramo(0.08, 0.7, abre);
    c.drawImage(PANTALLA["cartera-7d"], x - w / 2, y - w / FORMA / 2, w, w / FORMA); // siempre a lo ancho, sin franjas a los lados
    c.globalAlpha = 1;
    c.strokeStyle = "#15120f"; c.lineWidth = w * 0.058; c.beginPath(); c.roundRect(x - w / 2, y - h / 2, w, h, mezcla(60, W * 0.14, abre)); c.stroke();
    c.restore();
    return;
  }
  const comprada = T > SUMA;
  movil(donde, PANTALLA[comprada ? "cartera-comprada" : "cartera-7d"], T < COMPRA + 0.4 ? "18,50,104" : "90,62,4");
  enMovil(donde, (w, h) => {
    const ver = (nombre, desde) => {
      const a = pasar(desde, desde + 0.16, T);
      if (a) { c.globalAlpha = a; c.drawImage(PANTALLA[nombre], 0, 0, w, h); c.globalAlpha = 1; }
    };
    if (!comprada) {
      ver("cartera-mes", MES);
      ver("cartera-ano", ANO);
    }
    // «Nueva operación» entra por la derecha, como en la app, y al guardar se va por donde vino
    const entra = llegar(pasar(COMPRA + 0.1, COMPRA + 0.62, T)) * (1 - pasar(GUARDA + 0.1, GUARDA + 0.45, T) ** 2);
    if (!entra) return;
    c.save(); enPantalla(w, h);
    c.fillStyle = `rgba(23,19,14,${0.2 * entra})`; c.fillRect(0, 0, w, h);
    c.translate(w * (1 - entra), 0);
    c.drawImage(PANTALLA[T < EUROS ? "nueva" : "nueva-500"], 0, 0, w, h);
    // La revisión sube desde abajo: el velo y la hoja vienen en la misma captura
    const sube = llegar(pasar(REVISAR + 0.05, REVISAR + 0.55, T));
    if (sube) {
      const corte = h * HOJA;
      c.save(); c.beginPath(); c.rect(0, 0, w, corte + (h - corte) * (1 - sube) + w * 0.09); c.clip();
      c.globalAlpha = sube; c.fillStyle = "rgba(0,0,0,.32)"; c.fillRect(0, 0, w, h); c.restore();
      c.translate(0, (h - corte) * (1 - sube));
      const m = w * 0.029;
      c.beginPath(); c.roundRect(m, corte, w - 2 * m, h - corte + 60, w * 0.072); c.clip();
      c.drawImage(PANTALLA.revisa, 0, 0, w, h);
    }
    c.restore();
  });
  toque(T, MES, puntoDe(DERECHA, sitios.mes));
  toque(T, ANO, puntoDe(DERECHA, sitios.ano));
  toque(T, COMPRA, puntoDe(DERECHA, sitios.nueva));
  toque(T, EUROS, puntoDe(DERECHA, sitios.importe));
  toque(T, REVISAR, puntoDe(DERECHA, sitios.revisar));
  toque(T, GUARDA, puntoDe(DERECHA, sitios.guardar));
  anillo(T, SUMA, TOTAL, 20, "#fff", 210);
  // Lo que se acaba de sumar
  const sube = llegar(pasar(SUMA, SUMA + 0.5, T)) * (1 - pasar(CRIPTOS - 0.45, CRIPTOS - 0.2, T));
  if (sube) {
    const [x, y] = VERTICAL ? [TOTAL[0] + 290, TOTAL[1] - 110] : [DERECHA.x - DERECHA.h * FORMA / 2 - 105, TOTAL[1]];
    c.save(); c.translate(x, y); c.scale(sube, sube);
    c.fillStyle = TINTA; c.beginPath(); c.roundRect(-140, -52, 280, 104, 52); c.fill();
    c.fillStyle = "#fff"; c.font = "600 56px Outfit"; c.textAlign = "center"; c.textBaseline = "alphabetic"; c.fillText("+500 €", 0, 20);
    c.restore();
  }
}

/** Las 43, repartidas en tres vueltas que giran en sentidos contrarios. */
const LOGOS = await Promise.all((await import("../public/js/catalogo.js")).CATALOGO.map(({ logo }) => cargar(`../public/img/cripto/${logo}.webp`)));
function criptos(T, centro) {
  if (T < CRIPTOS || T > AMIGOS + 0.2) return;
  let n = 0;
  [[9, 0.33], [14, -0.24], [20, 0.18]].forEach(([cuantas, ritmo], vuelta) => {
    for (let i = 0; i < cuantas; i++, n++) {
      const e = llegar(pasar(CRIPTOS + 0.35 + n * 0.022, CRIPTOS + 1.25 + n * 0.022, T)) * (1 - pasar(AMIGOS - 0.6 + (2 - vuelta) * 0.05, AMIGOS - 0.12 + (2 - vuelta) * 0.05, T) ** 2);
      if (!e) continue;
      const a = (i / cuantas) * VUELTA + ritmo * (T - CRIPTOS) - 1.3 * (1 - e) * Math.sign(ritmo);
      const lejos = (VERTICAL ? 252 : 292) + vuelta * (VERTICAL ? 118 : 128);
      const [x, y, r] = [centro[0] + Math.cos(a) * lejos * e, centro[1] + Math.sin(a) * lejos * e, (VERTICAL ? 42 : 45) * e];
      c.save();
      circulo(x, y, r, "#fff");
      c.beginPath(); c.arc(x, y, r, 0, VUELTA); c.clip();
      c.drawImage(LOGOS[n], x - r, y - r, 2 * r, 2 * r);
      c.restore();
    }
  });
}

function amigos(T, moneda) {
  if (T < AMIGOS || T >= ORDENADOR) return;
  const sube = llegar(pasar(AMIGOS + 0.25, AMIGOS + 1.05, T));
  const donde = { ...IZQUIERDA, y: IZQUIERDA.y + 1250 * (1 - sube), giro: -0.1 * (1 - sube) };
  movil(donde, PANTALLA.amigo, enTema(T) ? "60,40,40" : "2,14,36");
  // Cada onda viste la pantalla a la vez que el fondo
  ONDAS.slice(3).forEach((o, i) => {
    const r = ondaEn(o, T);
    if (!r) return;
    c.save();
    c.beginPath(); c.arc(...o.de, r, 0, VUELTA); c.clip();
    enMovil(donde, (w, h) => c.drawImage(PANTALLA[i < temas.length ? `tema-${temas[i]}` : "cartera-comprada"], 0, 0, w, h));
    c.restore();
  });
  // La píldora: a la izquierda de la moneda, lo que ven los demás
  const ver = llegar(pasar(AMIGOS + 0.95, AMIGOS + 1.5, T)) * (1 - pasar(VESTIR - 0.15, VESTIR + 0.1, T));
  if (!ver) return;
  const { x, y, w, h } = PILDORA;
  const corte = T < RUEDA0 ? x - w : T > RUEDA1 ? x + w : ANCHO / 2 + moneda.x * U;
  const cifra = (texto, color, fondo, a, b) => {
    c.save();
    c.beginPath(); c.rect(a, y - h, b - a, 2 * h); c.clip();
    c.fillStyle = fondo; c.beginPath(); c.roundRect(x - w / 2, y - h / 2, w, h, h / 2); c.fill();
    c.fillStyle = color; c.font = `500 ${h * 0.6}px Outfit`; c.letterSpacing = `${-h * 0.018}px`; c.textAlign = "center"; c.textBaseline = "alphabetic"; c.fillText(texto, x, y + h * 0.21);
    c.restore();
  };
  c.save();
  c.translate(x, y); c.scale(ver, ver); c.translate(-x, -y);
  cifra("3.724,38 €", "#fff", "#2C5A9C", corte, x + w);
  cifra("+23,96 %", TINTA, AMARILLO, x - w, corte);
  c.restore();
}

/** El móvil se abre hasta ser la ventana del ordenador, igual que antes el aviso se abrió hasta ser el móvil. */
const VENTANA = VERTICAL
  ? { x: 540, y: 960, w: 960, puntos: 1000, alto: 1, mes: PANTALLA["ordenador-vertical-mes"], ano: PANTALLA["ordenador-vertical-ano"] }
  : { x: 960, y: 800, w: 1480, puntos: 1440, alto: 0.625, mes: PANTALLA["ordenador-mes"], ano: PANTALLA["ordenador-ano"] };
function ordenador(T) {
  if (T < ORDENADOR || T > CIERRE + 0.5) return;
  const abre = suave(pasar(ORDENADOR, ORDENADOR + 0.8, T));
  const cae = pasar(CIERRE - 0.35, CIERRE + 0.4, T) ** 2;
  const W = IZQUIERDA.h * FORMA;
  const H = VENTANA.w * VENTANA.alto;
  const [x, y, w, h] = [mezcla(IZQUIERDA.x, VENTANA.x, abre), mezcla(IZQUIERDA.y, VENTANA.y, abre) + 1300 * cae, mezcla(W, VENTANA.w, abre), mezcla(IZQUIERDA.h, H, abre)];
  const borde = mezcla(W * 0.028, 14, abre);
  c.save();
  c.translate(x, y); c.rotate(0.05 * cae);
  c.save();
  c.shadowColor = "rgba(90,62,4,.42)"; c.shadowBlur = 80; c.shadowOffsetY = 36;
  c.fillStyle = "#15120f"; c.beginPath(); c.roundRect(-w / 2, -h / 2, w, h, mezcla(W * 0.138, 34, abre)); c.fill();
  c.restore();
  c.beginPath(); c.roundRect(-w / 2 + borde, -h / 2 + borde, w - 2 * borde, h - 2 * borde, mezcla(W * 0.112, 22, abre)); c.clip();
  const pantalla = (imagen) => c.drawImage(imagen, -w / 2 + borde, -h / 2 + borde, w - 2 * borde, (w - 2 * borde) * VENTANA.alto);
  if (abre < 1) { c.fillStyle = "#FBFAF8"; c.fillRect(-w / 2, -h / 2, w, h); }
  c.globalAlpha = tramo(0, 0.35, abre);
  pantalla(VENTANA.mes);
  // El año entra dibujándose de izquierda a derecha
  const anio = tramo(ORDENADOR + 1.75, ORDENADOR + 2.75, T);
  if (anio) { c.beginPath(); c.rect(-w / 2, -h / 2, w * anio, h); c.clip(); pantalla(VENTANA.ano); }
  c.globalAlpha = 1 - tramo(0.05, 0.5, abre);
  if (c.globalAlpha) c.drawImage(PANTALLA["cartera-comprada"], -W / 2, -IZQUIERDA.h / 2, W, IZQUIERDA.h);
  c.restore();
  toque(T, ORDENADOR + 1.7, [VENTANA.x + VENTANA.w * (0.5 - 130 / VENTANA.puntos), VENTANA.y + VENTANA.w * (183 / VENTANA.puntos) - H / 2]);
}

function monedasDeTemas(T) {
  return TEMAS.flatMap(([, color], i) => [0, 1].map((j) => {
    const u = (T - VESTIR - i * CADA - 0.1 - j * 0.15) / 1.3;
    if (u <= 0 || u >= 1) return null;
    const s = i * 2 + j;
    const a = s * 2.399 + 0.4; // el ángulo de oro reparte las salidas sin que se repitan
    const lejos = 120 + 1900 * (0.45 * u + 0.55 * u * u);
    const m = enCuadro(IZQUIERDA.x + Math.cos(a) * lejos, IZQUIERDA.y - Math.sin(a) * lejos * 0.8, 0.4 + 1.1 * frenar(limitar(u * 1.6)), Math.PI / 2 + (azar(s + 9) > 0.5 ? 1 : -1) * (0.5 + 4.2 * u), a, { tipo: 0, puesto: color, ganado: color });
    return { ...m, z: -4, rumbo: azar(s) * VUELTA };
  }).filter(Boolean));
}

function titulares(T) {
  const seccion = (lineas, color, entra, sale, mas = {}) => titular(T, { ...TEXTO, lineas, color, entra, sale, ...mas });
  const apoyo = (linea, color, entra, sale, mas = {}) => titular(T, { ...TEXTO, lineas: [linea], color, entra, sale, cuerpo: 54, letra: APOYO, espacio: -0.012, ...mas });
  // El apoyo va siempre a la misma distancia del titular, mida lo que mida
  const conApoyo = (lineas, linea, color, entra, sale, mas = {}) => {
    const texto = { ...TEXTO, lineas, ...mas };
    seccion(lineas, color, entra, sale, mas);
    apoyo(linea, color, entra + 0.3, sale, { y: texto.y + cuerpoDe(texto) * (0.76 + 0.93 * (lineas.length - 1)) + 52 });
  };
  // Las dos caras. Al final del vídeo vuelven a entrar: por eso en el segundo 0 ya están
  const cara = VERTICAL ? { cuerpo: 190, alinear: "center", x: 540 } : { cuerpo: 142 };
  const [antes, despues] = VERTICAL ? [{ y: 78 }, { y: 1120 }] : [{ y: 486, x: 536, alinear: "right" }, { y: 486, x: 1384 }];
  for (const [entra, sale] of [[-2, 2.95], [VOLVER + 0.75, 99]]) seccion(["Lo que"], TINTA, entra, sale, { ...cara, ...antes });
  for (const [entra, sale] of [[-2, 1.55], [VOLVER + 0.85, 99]]) seccion(["aportas"], TINTA, entra, sale, { ...cara, ...despues });
  seccion(["ganas"], TINTA, 1.9, 3.0, { ...cara, ...despues });
  seccion(["Aportaciones", "y ganancias"], TINTA, 4.95, 7.05, VERTICAL ? { cuerpo: 220 } : { y: 120, cuerpo: 220 });
  seccion(["Alertas", "de precio"], TINTA, 9.55, 12.85, VERTICAL ? { cuerpo: 134 } : { y: 92, cuerpo: 150 });
  conApoyo(["El valor de", "tu cartera"], "Evolución de 24 horas a 5 años", TINTA, AVISADO + 0.55, COMPRA + 0.05);
  conApoyo(["Registra tus", "operaciones"], "Compras, ventas y saldos iniciales", TINTA, COMPRA + 0.65, CRIPTOS - 0.3);
  // En vertical los logos llegan hasta el titular: ahí va sin apoyo
  if (VERTICAL) seccion(["Sigue tus", "criptomonedas"], "#fff", CRIPTOS + 0.65, AMIGOS - 0.2, { cuerpo: 144 });
  else conApoyo(["Sigue tus", "criptomonedas"], "Precios de mercado", "#fff", CRIPTOS + 0.65, AMIGOS - 0.2, { y: 360, ancho: 610 });
  const alLado = VERTICAL ? {} : { x: 900, y: 150, ancho: 900 };
  seccion(["Comparte", "tu cartera sin", "mostrar importes"], "#fff", AMIGOS + 0.65, VESTIR - 0.1, VERTICAL ? { cuerpo: 132 } : alLado);
  const sobre = { ...alLado, y: PILDORA.y - PILDORA.h / 2 - 70, x: PILDORA.x, alinear: "center", cuerpo: 46 };
  apoyo("Lo que ves tú", "#fff", AMIGOS + 1.1, RUEDA0 + 0.35, sobre);
  apoyo("Lo que ven tus amigos", "#fff", RUEDA0 + 0.75, VESTIR - 0.1, sobre);
  seccion(["Personaliza", "la apariencia"], TINTA, VESTIR + 0.75, ORDENADOR - 0.15, VERTICAL ? { cuerpo: 200 } : { ...alLado, y: 340, cuerpo: 210 });
  if (VERTICAL) conApoyo(["Disponible en", "móvil y web"], "Accede con la misma cuenta", TINTA, ORDENADOR + 0.35, CIERRE - 0.4);
  else {
    seccion(["Disponible en móvil y web"], TINTA, ORDENADOR + 0.35, CIERRE - 0.4, { x: 960, alinear: "center", y: 62, cuerpo: 138, ancho: 1700 });
    apoyo("Accede con la misma cuenta", TINTA, ORDENADOR + 0.65, CIERRE - 0.4, { x: 960, alinear: "center", y: 212, cuerpo: 50 });
  }
  const firma = VERTICAL ? { x: 540, alinear: "center" } : { x: 850 };
  titular(T, { lineas: ["Monera"], color: TINTA, entra: CIERRE + 0.75, sale: VOLVER, y: VERTICAL ? 800 : 372, cuerpo: VERTICAL ? 230 : 270, letra: "500 CUERPOpx Outfit", espacio: -0.045, ...firma });
  titular(T, { lineas: ["Lo que aportas", "y lo que ganas"], color: TINTA, entra: CIERRE + 1.05, sale: VOLVER, y: VERTICAL ? 1040 : 630, cuerpo: VERTICAL ? 112 : 110, ...firma });
}

const DISCO = VERTICAL ? 500 : 640;

function mundo(T) {
  const t = reloj(T);
  Object.assign(CAM, camara(t));
  const m = protagonista(t);
  const donde = proyectar(m.x, m.y, m.z);
  c.fillStyle = AMARILLO; c.fillRect(0, 0, ANCHO, ALTO);
  if (t > 4.3) graficaDeFondo(t);
  monedas(monedasDePilas(t), { suelo: true });
  limite(t); lineaDeCurva(t); ondasDelAviso(t, donde);
  aviso(t, donde);
  circulo(ANCHO / 2, ALTO / 2, DISCO * (1 - tramo(1.9, 2.7, t)), PALIDO);
  titulares(T);
  sombraGrande(m);
  monedas([m]);
}

function secciones(T) {
  c.fillStyle = CIELO; c.fillRect(0, 0, ANCHO, ALTO);
  if (T < AVISADO + 0.8) {
    // La gráfica se retira hacia abajo
    Object.assign(CAM, camara(PARADO));
    c.save(); c.translate(0, ALTO * 1.1 * pasar(AVISADO, AVISADO + 0.8, T) ** 2);
    graficaDeFondo(PARADO); limite(PARADO); lineaDeCurva(PARADO);
    c.restore();
  }
  Object.assign(CAM, FIJA);
  ONDAS.forEach((o) => circulo(...o.de, ondaEn(o, T), o.color));
  if (enTema(T)) {
    c.save();
    c.beginPath(); c.arc(...ONDAS[3].de, ondaEn(ONDAS[3], T), 0, VUELTA); c.clip();
    monedas(monedasDeTemas(T));
    c.restore();
  }
  circulo(ANCHO / 2, ALTO / 2, DISCO * frenar(pasar(VOLVER + 0.35, VOLVER + 1.25, T)), PALIDO);
  const m = monedaDeSeccion(T);
  if (m) criptos(T, [ANCHO / 2 + m.x * U, ALTO / 2 - (m.y - FIJA.alto) * U]);
  titulares(T);
  cartera(T);
  amigos(T, m);
  ordenador(T);
  if (!m) return;
  sombraGrande(m, T > CRIPTOS && T < VESTIR ? "0,0,0" : undefined);
  monedas([m]);
}

export function dibujar(segundo) {
  const T = ((segundo % DURA) + DURA) % DURA;
  c.globalAlpha = 1;
  if (T < AVISADO) mundo(T); else secciones(T);
}

await Promise.all(["600 41px Outfit", "400 33px Outfit", "500 90px Outfit", "800 condensed 90px Anybody"].map((l) => document.fonts.load(l)));
window.dibujar = dibujar;
window.cuadro = (t) => { dibujar(t); return lienzo.toDataURL("image/jpeg", 0.98); };
/** Una moneda suelta con el fondo transparente, para los lados de la portada (sueltas.cjs). `desenfoque`, en partes de su radio. */
window.suelta = ({ angulo, giro, color, lado, desenfoque = 0 }) => {
  Object.assign(CAM, FIJA);
  monedas([{ ...enCuadro(ANCHO / 2, ALTO / 2, 4, angulo, giro), puesto: color, ganado: color }]);
  const salida = Object.assign(document.createElement("canvas"), { width: lado, height: lado });
  const d = salida.getContext("2d");
  const escala = lado / (2 * 400 * (1.06 + desenfoque * 2.6));
  if (desenfoque) d.filter = `blur(${desenfoque * 400 * escala}px)`;
  d.imageSmoothingQuality = "high";
  d.drawImage(capa, lado / 2 - (ANCHO / 2) * escala, lado / 2 - (ALTO / 2) * escala, ANCHO * escala, ALTO * escala);
  return salida.toDataURL("image/webp", 0.9);
};
