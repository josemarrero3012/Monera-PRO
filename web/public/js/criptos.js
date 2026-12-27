/*
 * Las criptomonedas de la portada, en 3D y con su símbolo en relieve (img/criptos.webp, herramientas/criptos.cjs). Rodean al
 * teléfono: unas se dibujan en el lienzo de detrás y otras en el de delante. Flotan despacio, se
 * inclinan hacia el ratón sin moverse de su sitio y, si les pasa deprisa por encima, dan una vuelta. Medidas en altos de
 * teléfono, desde su centro. Más abajo, las mismas monedas se reúnen en la frase «en un solo lugar» (crearReunion).
 */
import { quieto } from "./movimiento.js";

const SIMBOLOS = ["btc", "eth", "sol", "xrp", "bnb", "ada", "doge", "link", "avax", "ltc", "usdt", "trx"]; // el orden de la imagen
const COLORES = {
  btc: ["#f7931a"], eth: ["#627eea"], sol: ["#9945ff", "#14d49a"], xrp: ["#2b3238"], bnb: ["#f0b016"], ada: ["#1f56d8"], doge: ["#c9a42c"],
  link: ["#2a5ada"], avax: ["#e84142"], ltc: ["#8f9aa6"], usdt: ["#26a17b"], trx: ["#e8203c"]
};
// símbolo, x, y, diámetro, cercanía (negativa: detrás del teléfono) y hacia dónde mira de por sí, en radianes
const GRANDE = [
  ["ltc", -.33, -.42, .115, -.9, .5, -.35], ["ada", .37, -.44, .13, -.8, -.45, -.4], ["avax", -.27, -.17, .135, -.55, .5, .1], ["link", .56, .24, .12, -.7, -.55, .1],
  ["eth", .31, -.18, .215, .8, -.5, -.18], ["btc", -.33, .26, .285, 1.25, .42, .16], ["sol", .31, .34, .25, 1.1, -.4, .22],
  ["xrp", -.5, .44, .125, .9, .35, .3], ["doge", -.76, .22, .125, .7, .5, .1], ["bnb", .84, .27, .14, .8, -.45, .15]
];
const CHICO = [
  ["ltc", -.3, -.45, .11, -.9, .5, -.35], ["ada", .33, -.47, .12, -.8, -.45, -.4], ["avax", -.31, .17, .13, -.55, .5, .15],
  ["eth", .29, -.2, .21, .8, -.5, -.18], ["btc", -.265, -.08, .24, 1.1, .42, .16], ["sol", .28, .22, .23, 1.25, -.4, .22], ["xrp", -.27, .38, .15, .9, .35, .3], ["bnb", .33, .43, .12, .8, -.45, .25]
];

const VERTICE = `#version 300 es
layout(location=0) in vec3 aPos;
layout(location=1) in vec3 aNormal;
uniform mat3 uGiro; uniform vec3 uSitio; uniform vec2 uTamano; uniform float uFondo; uniform bool uSombra;
out vec3 vPos; out vec3 vNormal;
void main() {
  vPos = aPos; vNormal = aNormal;
  if (uSombra) { gl_Position = vec4(((uSitio.xy + aPos.xy * uSitio.z * 1.9) / uTamano * 2. - 1.) * vec2(1., -1.), 0., 1.); return; }
  vec3 p = uGiro * aPos;
  float w = 1. - p.z / 7.;
  vec2 q = uSitio.xy + vec2(p.x, -p.y) * uSitio.z / w;
  gl_Position = vec4((q / uTamano * 2. - 1.) * vec2(1., -1.), uFondo - p.z * .01, 1.);
}`;
const FRAGMENTO = `#version 300 es
precision highp float;
in vec3 vPos; in vec3 vNormal;
uniform mat3 uGiro; uniform sampler2D uDibujo; uniform vec2 uCasilla; uniform vec3 uColor; uniform vec3 uColor2; uniform bool uSombra; uniform float uVer;
out vec4 color;
float alto(vec2 u, float nivel) { return textureLod(uDibujo, (uCasilla + clamp(u, .02, .98)) / vec2(4., 3.), nivel).r; }
float caja(vec2 p, vec2 centro, vec2 medio, float borde) { vec2 d = abs(p - centro) - medio; return smoothstep(borde, -borde, max(d.x, d.y)); }
// El estudio: techo claro, suelo cálido, una ventana grande arriba a la izquierda y una tira a la derecha
vec3 estudio(vec3 d) {
  vec3 c = mix(vec3(.5, .4, .24), vec3(.93, .95, 1.), smoothstep(-.7, .8, d.y));
  vec2 p = d.xy / (abs(d.z) + .35);
  float delante = smoothstep(-.1, .3, d.z);
  return c * .62 + delante * (caja(p, vec2(-.75, .85), vec2(.5, .42), .16) * 1.9 + caja(p, vec2(1.15, .1), vec2(.13, .9), .1) * 1.1);
}
void main() {
  if (uSombra) { float r = length(vPos.xy); color = vec4(.2, .13, .02, 1.) * exp(-r * r * 4.5) * smoothstep(.8, .3, r) * .34 * uVer; return; }
  vec3 n = normalize(vNormal);
  float r = length(vPos.xy), marca = 0., hondo = 1.;
  float cara = step(r, .815) * step(.5, abs(n.z));
  vec3 base = mix(uColor2, uColor, smoothstep(-.75, .75, vPos.y - vPos.x * .5));
  if (cara > .5) {
    vec2 u = vec2(vPos.x * sign(vPos.z), -vPos.y) / 1.34 + .5;
    float nivel = max(0., log2(384. * length(fwidth(u)) * .7));
    marca = alto(u, nivel);
    float e = .013, b = max(nivel, 2.6);
    vec2 g = vec2(alto(u + vec2(e, 0.), b) - alto(u - vec2(e, 0.), b), alto(u + vec2(0., e), b) - alto(u - vec2(0., e), b));
    n = normalize(n + vec3(-g.x * sign(vPos.z), g.y, 0.) * .85);
    hondo = mix(1., .72, smoothstep(.72, .815, r)) * mix(1., .8, clamp(alto(u + vec2(.012, -.018), 4.) - marca, 0., 1.));
    // Los surcos del torno
    n = normalize(n + vec3(normalize(vPos.xy + 1e-4) * sin(r * 150.) * .018 * (1. - marca) * smoothstep(3., 1., nivel), 0.));
  } else if (abs(n.z) < .3) {
    float a = atan(vPos.y, vPos.x) * 90., fino = smoothstep(2.4, .8, fwidth(a));
    n = normalize(n + vec3(-vPos.y, vPos.x, 0.) * sin(a) * .55 * fino);
    hondo = 1. - .22 * fino * (.5 - .5 * cos(a));
  }
  n = normalize(uGiro * n);
  vec3 refleja = reflect(vec3(0., 0., -1.), n);
  float luz = max(0., dot(n, normalize(vec3(-.45, .75, .7))));
  float canto = pow(1. - max(0., n.z), 4.);
  vec3 metal = mix(base * base, base, .55) * (.6 + .7 * luz) + estudio(refleja) * mix(base, vec3(1.), .16 + .5 * canto) * .46;
  vec3 blanco = vec3(.99, .98, .96) * (.74 + .3 * luz) + estudio(refleja) * .1;
  vec3 c = mix(metal, blanco, marca * cara) * hondo;
  c = c / (1. + max(vec3(0.), c - .8) * .55);
  color = vec4(pow(clamp(c, 0., 1.), vec3(1. / 1.35)), 1.) * uVer;
}`;

/** La moneda torneada: el perfil, de centro a centro pasando por el canto, girado sobre su eje. */
function tornear() {
  const cuarto = Array.from({ length: 6 }, (_, i) => (i / 5) * (Math.PI / 2));
  const media = [[0, .105, 0, 1], [.815, .105, 0, 1], [.82, .105, -.75, .66], [.85, .15, -.75, .66], [.855, .15, 0, 1], [.94, .15, 0, 1], ...cuarto.map((a) => [.94 + .06 * Math.sin(a), .09 + .06 * Math.cos(a), Math.sin(a), Math.cos(a)])];
  const perfil = [...media, ...media.toReversed().map(([r, z, nr, nz]) => [r, -z, nr, -nz])];
  const VUELTA = 96;
  const puntos = [], indices = [];
  perfil.forEach(([r, z, nr, nz], i) => {
    for (let k = 0; k <= VUELTA; k++) {
      const a = (k / VUELTA) * 2 * Math.PI, c = Math.cos(a), s = Math.sin(a);
      puntos.push(r * c, r * s, z, nr * c, nr * s, nz);
      if (i && k) { const p = i * (VUELTA + 1) + k, q = p - VUELTA - 1; indices.push(q - 1, p - 1, q, q, p - 1, p); }
    }
  });
  return { puntos: new Float32Array(puntos), indices: new Uint16Array(indices) };
}
const lineal = (hex) => [1, 3, 5].map((i) => (parseInt(hex.slice(i, i + 2), 16) / 255) ** 1.35);
const acunar = (s) => ({ casilla: SIMBOLOS.indexOf(s), color: lineal(COLORES[s][0]), color2: lineal(COLORES[s].at(-1)), ver: 1 });
let dibujo;
const traer = async () => { const i = new Image(); i.src = new URL("../img/criptos.webp", import.meta.url); await i.decode(); return i; };
const cargar = () => (dibujo ??= traer());

function preparar(lienzo, dibujo) {
  const gl = lienzo.getContext("webgl2", { antialias: true, premultipliedAlpha: true });
  if (!gl) return null;
  const programa = gl.createProgram();
  for (const [tipo, texto] of [[gl.VERTEX_SHADER, VERTICE], [gl.FRAGMENT_SHADER, FRAGMENTO]]) {
    const pieza = gl.createShader(tipo);
    gl.shaderSource(pieza, texto);
    gl.compileShader(pieza);
    gl.attachShader(programa, pieza);
  }
  gl.linkProgram(programa);
  if (!gl.getProgramParameter(programa, gl.LINK_STATUS)) return null;
  gl.useProgram(programa);
  const en = Object.fromEntries(["uGiro", "uSitio", "uTamano", "uFondo", "uSombra", "uCasilla", "uColor", "uColor2", "uVer"].map((n) => [n, gl.getUniformLocation(programa, n)]));
  const { puntos, indices } = tornear();
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
  gl.bufferData(gl.ARRAY_BUFFER, puntos, gl.STATIC_DRAW);
  gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, gl.createBuffer());
  gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, indices, gl.STATIC_DRAW);
  [0, 1].forEach((i) => { gl.enableVertexAttribArray(i); gl.vertexAttribPointer(i, 3, gl.FLOAT, false, 24, i * 12); });
  gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.R8, gl.RED, gl.UNSIGNED_BYTE, dibujo);
  gl.generateMipmap(gl.TEXTURE_2D);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);
  [gl.TEXTURE_WRAP_S, gl.TEXTURE_WRAP_T].forEach((w) => gl.texParameteri(gl.TEXTURE_2D, w, gl.CLAMP_TO_EDGE));
  gl.enable(gl.BLEND);
  gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);

  return (monedas, ancho, alto, densidad) => {
    const [w, h] = [Math.round(ancho * densidad), Math.round(alto * densidad)];
    if (lienzo.width !== w || lienzo.height !== h) { lienzo.width = w; lienzo.height = h; }
    gl.viewport(0, 0, w, h);
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
    gl.uniform2f(en.uTamano, ancho, alto);
    monedas.forEach((m, i) => {
      gl.uniform1f(en.uVer, m.ver);
      // La sombra va suelta, debajo: la moneda está en el aire
      gl.disable(gl.DEPTH_TEST);
      gl.uniform1i(en.uSombra, 1);
      gl.uniform3f(en.uSitio, m.px - m.radio * .12, m.py + m.radio * .62, m.radio);
      gl.drawElements(gl.TRIANGLES, 2 * 96 * 6, gl.UNSIGNED_SHORT, 0);
      gl.enable(gl.DEPTH_TEST);
      gl.uniform1i(en.uSombra, 0);
      gl.uniform3f(en.uSitio, m.px, m.py, m.radio);
      gl.uniform1f(en.uFondo, .9 - i * .15);
      gl.uniformMatrix3fv(en.uGiro, false, m.giro);
      gl.uniform2f(en.uCasilla, m.casilla % 4, Math.floor(m.casilla / 4));
      gl.uniform3fv(en.uColor, m.color);
      gl.uniform3fv(en.uColor2, m.color2);
      gl.drawElements(gl.TRIANGLES, indices.length, gl.UNSIGNED_SHORT, 0);
    });
  };
}

/** Giro de la moneda: primero la vuelta sobre su vertical, después el cabeceo y al final un poco ladeada. */
function girar(ry, rx, rz) {
  const [a, b, c, d, e, f] = [Math.cos(ry), Math.sin(ry), Math.cos(rx), Math.sin(rx), Math.cos(rz), Math.sin(rz)];
  return [a * e + b * d * f, c * f, -b * e + a * d * f, -a * f + b * d * e, c * e, b * f + a * d * e, b * c, -d, a * c];
}

export async function crearCriptos(mesa, telefono) {
  const dibujo = await cargar();
  const pintores = [...mesa.querySelectorAll("canvas")].map((c) => preparar(c, dibujo));
  if (pintores.includes(null)) return null;
  const chico = matchMedia("(max-width: 940px)");
  let monedas = [], caja = {}, densidad = 1;

  function colocar() {
    if (!mesa.clientWidth) return;
    const alto = telefono.offsetHeight;
    caja = { ancho: mesa.clientWidth, alto: mesa.querySelector("canvas").clientHeight, cx: telefono.offsetLeft + telefono.offsetWidth / 2, cy: telefono.offsetTop + alto / 2, telefono: alto };
    densidad = Math.min(2, devicePixelRatio);
    const lista = chico.matches ? CHICO : GRANDE;
    if (monedas.lista === lista) return;
    monedas = lista.map(([s, x, y, d, z, ry, rx], i) => ({ ...acunar(s), x, y, d, z, ry, rx, i, vuelta: 0, gira: 0 }));
    monedas.lista = lista;
  }

  /** @param t segundos desde que se ven; @param dt los del cuadro; @param raton { x, y } en píxeles o null, y { mx, my } de -1 a 1 */
  function pintar(t, dt, raton) {
    const { ancho, alto, cx, cy, telefono: T } = caja;
    if (!ancho) return;
    for (const m of monedas) {
      const { i, z } = m;
      m.radio = (m.d * T) / 2;
      // Salen de detrás del teléfono, una detrás de otra
      const q = quieto.matches ? 1 : Math.min(1, Math.max(0, (t - .15 - i * .07) / 1.1));
      const sale = 1 - (1 - q) ** 4;
      m.ver = Math.min(1, q * 5);
      const calma = quieto.matches ? 0 : 1;
      const lejos = Math.abs(z);
      // En pantallas estrechas se juntan, para no quedar debajo del texto
      const abre = chico.matches ? 1 : Math.min(1.35, ancho / T / 2.5);
      const sx = cx + m.x * (Math.abs(m.x) > .4 ? abre : 1) * T * sale + calma * Math.sin(t * .31 + i * 1.9) * T * .006;
      const sy = cy + m.y * T * sale + calma * Math.sin(t * (.55 + .06 * (i % 4)) + i * 2.4) * T * .012;
      // El ratón no las mueve de su sitio: si pasa deprisa por encima, giran, y siempre acaban de frente
      if (raton.dentro && Math.hypot(sx - raton.x, sy - raton.y) < m.radio * 1.15) m.gira += Math.max(-34, Math.min(34, (raton.vx / m.radio) * 1.5)) * dt * 5;
      m.gira = Math.max(-14, Math.min(14, m.gira + (-16 * Math.sin(m.vuelta) - 2 * m.gira) * dt));
      m.vuelta += m.gira * dt;
      m.px = sx;
      m.py = sy;
      const ry = m.ry + raton.mx * .5 * (.6 + lejos * .4) + calma * Math.sin(t * .47 + i) * .16 + m.vuelta + (1 - sale) * 5;
      const rx = m.rx + raton.my * .42 * (.6 + lejos * .4) + calma * Math.sin(t * .39 + i * 1.3) * .1;
      m.giro = girar(ry, rx, m.x * -.35 + calma * Math.sin(t * .33 + i * 2.1) * .06);
    }
    pintores.forEach((pintor, delante) => pintor(monedas.filter((m) => (m.z > 0) === !!delante), ancho, alto, densidad));
  }
  const tocar = (x, y) => {
    const m = monedas.findLast((c) => Math.hypot(c.px - x, c.py - y) < c.radio);
    if (m) m.gira = 13;
    return !!m;
  };
  colocar();
  return { colocar, pintar, tocar };
}

// Alrededor de la frase: símbolo, x e y (de 0 a 1), diámetro (del lado corto) y hacia dónde mira
const SUELTAS = [
  ["btc", .05, .4, .2, .5, .2], ["eth", .95, .38, .18, -.5, .15], ["sol", .87, .79, .19, -.45, -.2], ["xrp", .13, .81, .16, .5, -.2], ["bnb", .3, .15, .12, .3, .35],
  ["avax", .71, .14, .13, -.3, .35], ["ada", .25, .9, .12, .3, -.35], ["doge", .72, .9, .12, -.3, -.35], ["link", .04, .64, .11, .6, 0], ["ltc", .965, .61, .11, -.6, 0]
];
const [SALTO, VIAJE] = [.085, .95]; // segundos entre una moneda y la siguiente, y lo que tarda cada una

/** Las monedas flotan sueltas alrededor de la frase y, al reunirse, entran una a una en el hueco. */
export async function crearReunion(lienzo, hueco) {
  const pintor = preparar(lienzo, await cargar());
  if (!pintor) return null;
  const monedas = SUELTAS.map(([s, x, y, d, ry, rx], i) => ({ ...acunar(s), x, y, d, ry, rx, i }));
  const DURA = SALTO * (monedas.length - 1) + VIAJE;
  let [reloj, antes, pedido, seVe, dentro, marcha] = [0, 0, 0, false, false, null];

  function cuadro(ms) {
    const dt = Math.min(.033, (ms - (antes || ms - 16)) / 1000);
    antes = ms;
    reloj += dt;
    const [ancho, alto] = [lienzo.clientWidth, lienzo.parentElement.clientHeight];
    const [marco, r] = [lienzo.getBoundingClientRect(), hueco.getBoundingClientRect()];
    const [hx, hy] = [r.left + r.width / 2 - marco.left, r.top + r.height / 2 - marco.top];
    if (marcha) marcha.t += dt;
    for (const m of monedas) {
      const { i } = m;
      let q = dentro ? 1 : 0;
      if (marcha) {
        const u = Math.min(1, Math.max(0, (marcha.t - i * SALTO) / VIAJE));
        q = marcha.entra ? u * u * (2.2 * u - 1.2) : (1 - u) ** 3; // antes de entrar cogen un poco de carrerilla
        if (marcha.entra && u === 1 && marcha.llegadas === i) { marcha.llegadas++; marcha.alLlegar?.(); }
      }
      const [x, y] = [m.x * ancho + Math.sin(reloj * .4 + i * 1.9) * alto * .008, m.y * alto + Math.sin(reloj * (.6 + .06 * (i % 4)) + i * 2.4) * alto * .014];
      const curva = Math.sin(Math.PI * Math.max(0, q)) * .22;
      m.px = x + (hx - x) * q - (hy - y) * curva;
      m.py = y + (hy - y) * q + (hx - x) * curva;
      m.radio = (Math.min(ancho * 1.25, 300 + ancho * .42, alto) * m.d * (1 - .5 * Math.max(0, q))) / 2;
      m.ver = Math.min(1, (1 - q) * 14);
      m.giro = girar(m.ry * (1 - q) + Math.sin(reloj * .5 + i) * .2 + q * Math.PI * 2, m.rx * (1 - q) + Math.sin(reloj * .43 + i * 1.3) * .14, (m.x - .5) * -.5);
    }
    pintor(monedas.filter((m) => m.ver > 0), ancho, lienzo.clientHeight, Math.min(2, devicePixelRatio));
    if (marcha && marcha.t >= DURA) { dentro = marcha.entra; const { fin } = marcha; marcha = null; fin(); }
    pedido = seVe && (marcha || !dentro) ? requestAnimationFrame(cuadro) : 0;
    if (!pedido) antes = 0;
  }
  const andar = () => { pedido ||= requestAnimationFrame(cuadro); };
  const mover = (entra, alLlegar) => new Promise((fin) => { marcha = { entra, alLlegar, fin, t: 0, llegadas: 0 }; andar(); });
  new IntersectionObserver(([aviso]) => { seVe = aviso.isIntersecting; if (seVe && (marcha || !dentro)) andar(); }).observe(lienzo);
  return { reunir: (alLlegar) => mover(true, alLlegar), soltar: () => mover(false) };
}
