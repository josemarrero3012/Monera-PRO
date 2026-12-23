/*
 * Las pilas de monedas de la portada, dibujadas con WebGL2 y sin librerías. Cada moneda es una copia de la misma
 * malla: las de abajo son el dinero puesto y las de arriba, lo ganado. Solo dibuja mientras algo se mueve.
 */
const GROSOR = 0.27;
const GRAVEDAD = 34;
const MAX_PILAS = 10;
const DATOS_POR_MONEDA = 11;

const VERTICE = `#version 300 es
precision highp float;
layout(location=0) in vec3 aPos;
layout(location=1) in vec3 aNormal;
layout(location=2) in vec4 aSitio;   // x, y, z, giro
layout(location=3) in vec4 aGesto;   // inclinación x, inclinación z, tipo, tapada por encima
layout(location=4) in vec3 aPila;    // índice de pila, tapada por debajo, aparición
uniform mat3 uGiro;
uniform vec4 uCamara;  // escala x, escala y, desplazamiento x, desplazamiento y
uniform float uDistancia;
out vec3 vMundo; out vec3 vNormal; out vec3 vLocal; out vec3 vTangente; out vec3 vGesto; out vec3 vCentro; flat out int vPila;
vec4 proyectar(vec3 p) {
  vec3 v = uGiro * p;
  float w = (uDistancia - v.z) / uDistancia;
  return vec4(v.xy * uCamara.xy + uCamara.zw * w, 1.35 * w - .55, w);
}
void main() {
  float c = cos(aSitio.w), s = sin(aSitio.w);
  mat3 giro = mat3(c, 0., -s, 0., 1., 0., s, 0., c);
  float cx = cos(aGesto.x), sx = sin(aGesto.x), cz = cos(aGesto.y), sz = sin(aGesto.y);
  mat3 inclina = mat3(cz, sz, 0., -sz, cz, 0., 0., 0., 1.) * mat3(1., 0., 0., 0., cx, sx, 0., -sx, cx);
  mat3 m = inclina * giro;
  vLocal = aPos;
  vNormal = m * aNormal;
  vTangente = m * vec3(-aPos.z, 0., aPos.x);
  vMundo = m * aPos * aPila.z + aSitio.xyz;
  vGesto = vec3(aGesto.zw, aPila.y);
  vCentro = aSitio.xyz;
  vPila = int(aPila.x + .5);
  gl_Position = proyectar(vMundo);
}`;

const COMUN = `
uniform vec4 uPilas[${MAX_PILAS}];  // x, z, altura
uniform int uCuantas;
uniform vec3 uLuz;
// Como smoothstep, pero también definido cuando el tramo va de mayor a menor
float tramo(float a, float b, float x) { float t = clamp((x - a) / (b - a), 0., 1.); return t * t * (3. - 2. * t); }
// Sombra suave de las demás pilas: recta hacia la luz y distancia al eje de cada cilindro
float sombra(vec3 p, int propia) {
  float luz = 1.;
  vec2 dir = normalize(uLuz.xz);
  float subida = uLuz.y / length(uLuz.xz);
  for (int i = 0; i < uCuantas; i++) {
    if (i == propia || uPilas[i].z <= 0.) continue;
    vec2 a = uPilas[i].xy - p.xz;
    float t = max(dot(a, dir), 0.);
    float lado = length(a - dir * t);
    float blando = .10 + .16 * t;
    float cubre = 1. - tramo(1. - blando, 1. + blando, lado);
    float alto = p.y + max(t - .6, 0.) * subida;
    cubre *= 1. - tramo(uPilas[i].z - blando, uPilas[i].z + blando, alto);
    luz *= 1. - cubre * (propia < 0 ? tramo(9., 1., t) : tramo(6., 1., t));
  }
  return luz;
}`;

const FRAGMENTO = `#version 300 es
precision highp float;
in vec3 vMundo; in vec3 vNormal; in vec3 vLocal; in vec3 vTangente; in vec3 vGesto; in vec3 vCentro; flat in int vPila;
uniform vec3 uColores[2];
uniform vec3 uAmbiente;
uniform mat3 uGiro;
uniform float uDistancia;
uniform float uNoche;
uniform sampler2D uCara;
out vec4 color;
${COMUN}
// Un plató inventado: cielo claro, suelo que rebota, un panel de luz arriba y dos tiras a los lados
vec3 plato(vec3 d, float r) {
  float cielo = tramo(-.75, .8, d.y);
  vec3 c = mix(uAmbiente * .42, vec3(.92, .95, 1.) * mix(1., .34, uNoche), cielo);
  c *= 1. - .62 * tramo(.62 + r, .1, abs(d.x + .12)) * tramo(.75, .0, abs(d.y - .12));
  c += 2.3 * tramo(.80 - r * .5, .93 + r * .2, dot(d, normalize(vec3(-.42, .80, .42))));
  float az = atan(d.x, d.z);
  float alto = tramo(-.75, .15, d.y) * tramo(1.02, .5, d.y);
  c += 1.9 * tramo(.17 + r, .02, abs(az + .92)) * alto;
  c += .9 * tramo(.10 + r, .01, abs(az - 1.12)) * alto;
  return c;
}
void main() {
  vec3 n = normalize(vNormal);
  float r = length(vLocal.xz);
  float canto = tramo(.965, .995, r);
  // Canto estriado, que se alisa cuando las estrías no caben en un píxel
  float a = atan(vLocal.z, vLocal.x) * 60.;
  float ancho = fwidth(a);
  float estria = canto * (1. - tramo(.9, 2.4, ancho));
  n = normalize(n + normalize(vTangente) * cos(a) * .55 * estria);
  // La cara es plana, pero refleja como si fuera algo abombada: así recoge un degradado del plató
  float plana = smoothstep(.9, 1., abs(vNormal.y));
  n = normalize(n + (vMundo - vCentro) * plana * .20);
  // Relieve de la cara
  float hundido = 1.;
  if (abs(vLocal.y) > ${(GROSOR / 2 - 0.05).toFixed(3)} && r < .8 && vNormal.y > .0) {
    vec2 uv = vLocal.xz / 1.6 + .5;
    vec2 e = vec2(1.5 / 256., 0.);
    float h = texture(uCara, uv).r;
    vec2 g = vec2(texture(uCara, uv + e.xy).r - texture(uCara, uv - e.xy).r, texture(uCara, uv + e.yx).r - texture(uCara, uv - e.yx).r);
    vec3 t = normalize(vTangente * -vLocal.z + vec3(vNormal.y, 0., 0.) * 1e-4);
    vec3 ejeX = normalize(dFdx(vMundo) * dFdy(uv.y) - dFdy(vMundo) * dFdx(uv.y));
    vec3 ejeZ = normalize(dFdy(vMundo) * dFdx(uv.x) - dFdx(vMundo) * dFdy(uv.x));
    float signo = sign(dFdx(uv.x) * dFdy(uv.y) - dFdy(uv.x) * dFdx(uv.y));
    n = normalize(n - signo * (ejeX * g.x + ejeZ * g.y) * 2.6);
    hundido = mix(.86, 1.08, h);
  }
  vec3 ojo = transpose(uGiro) * vec3(0., 0., uDistancia) - vMundo;
  vec3 v = normalize(ojo);
  vec3 base = uColores[int(vGesto.x + .5)];
  float nv = clamp(dot(n, v), 0., 1.);
  float roce = pow(1. - nv, 5.);
  // Hueco entre monedas y cara tapada por la de encima
  float borde = tramo(0., .075, ${(GROSOR / 2).toFixed(3)} - vLocal.y);
  float bordeBajo = tramo(0., .075, ${(GROSOR / 2).toFixed(3)} + vLocal.y);
  float hueco = mix(1., mix(.42, 1., borde), vGesto.y) * mix(1., mix(.42, 1., bordeBajo), vGesto.z);
  float luz = sombra(vMundo + n * .02, vPila);
  float suelo = mix(.78, 1., tramo(0., 1.1, vMundo.y));
  float directa = max(dot(n, normalize(uLuz)), 0.) * luz;
  vec3 difusa = base * (plato(n, .9) * .32 + directa * .85 + .12);
  vec3 tono = mix(base * 1.12, vec3(1.), roce * .5 + .03);
  vec3 espejo = plato(reflect(-v, n), .05) * tono * mix(.55, 1., luz);
  vec3 c = (difusa * .55 + espejo * .82) * hueco * suelo * hundido;
  // En las ranuras la luz rebota entre monedas del mismo color y no llega a negro
  c += base * base * .16 * (1. - hueco);
  c = c / (1. + max(max(c.r, c.g), c.b) * .14);
  color = vec4(pow(clamp(c, 0., 1.), vec3(1. / 2.2)), 1.);
}`;

const VERTICE_SUELO = `#version 300 es
precision highp float;
layout(location=0) in vec2 aEsquina;
uniform mat3 uGiro; uniform vec4 uCamara; uniform float uDistancia; uniform vec4 uCaja;
out vec3 vMundo;
void main() {
  vMundo = vec3(mix(uCaja.x, uCaja.y, aEsquina.x), 0., mix(uCaja.z, uCaja.w, aEsquina.y));
  vec3 v = uGiro * vMundo;
  float w = (uDistancia - v.z) / uDistancia;
  gl_Position = vec4(v.xy * uCamara.xy + uCamara.zw * w, 1.35 * w - .55, w);
}`;

const FRAGMENTO_SUELO = `#version 300 es
precision highp float;
in vec3 vMundo;
uniform vec4 uSombra;
out vec4 color;
${COMUN}
void main() {
  float luz = mix(1., sombra(vMundo, -1), .62);
  for (int i = 0; i < uCuantas; i++) {
    if (uPilas[i].z <= 0.) continue;
    float d = length(uPilas[i].xy - vMundo.xz);
    luz *= 1. - .5 * tramo(1.75, .92, d) * min(1., uPilas[i].z);
  }
  float a = (1. - luz) * uSombra.a;
  color = vec4(uSombra.rgb * a, a);
}`;

/* ── Malla: perfil de moneda girado alrededor del eje ── */

function malla(vueltas) {
  const h = GROSOR / 2;
  // Radio y altura del perfil, de la cara de arriba a la de abajo, con el borde levantado
  const arriba = [[0, h - 0.035], [0.79, h - 0.035], [0.825, h - 0.02], [0.845, h - 0.003], [0.87, h], [0.94, h], [0.972, h - 0.008], [0.992, h - 0.028], [1, h - 0.055]];
  const perfil = [...arriba, ...arriba.map(([r, y]) => [r, -y]).reverse()];
  const normales = perfil.map((_, i) => {
    const [r0, y0] = perfil[Math.max(0, i - 1)];
    const [r1, y1] = perfil[Math.min(perfil.length - 1, i + 1)];
    const largo = Math.hypot(r1 - r0, y1 - y0) || 1;
    return [(y0 - y1) / largo, (r1 - r0) / largo];
  });
  const vertices = [];
  const indices = [];
  perfil.forEach(([r, y], i) => {
    for (let j = 0; j <= vueltas; j++) {
      const a = (j / vueltas) * Math.PI * 2;
      vertices.push(r * Math.cos(a), y, r * Math.sin(a), normales[i][0] * Math.cos(a), normales[i][1], normales[i][0] * Math.sin(a));
      if (i && j) {
        const b = i * (vueltas + 1) + j;
        const c = b - vueltas - 1;
        indices.push(c - 1, c, b, c - 1, b, b - 1);
      }
    }
  });
  return { vertices: new Float32Array(vertices), indices: new Uint16Array(indices) };
}

/** La M del logo en relieve, desenfocada para que las paredes tengan pendiente. */
function relieve() {
  const lado = 256;
  const lienzo = document.createElement("canvas");
  lienzo.width = lienzo.height = lado;
  const c = lienzo.getContext("2d", { willReadFrequently: true });
  c.fillRect(0, 0, lado, lado);
  c.translate(lado / 2, lado / 2);
  c.scale(3.5, 3.5);
  c.translate(-54, -57.5);
  c.strokeStyle = c.fillStyle = "#fff";
  c.lineWidth = 9;
  c.lineCap = c.lineJoin = "round";
  c.stroke(new Path2D("M31 75 38.5 42 54 63 69.5 42 77 75"));
  let gris = Float32Array.from({ length: lado * lado }, (_, i) => i);
  const datos = c.getImageData(0, 0, lado, lado).data;
  gris = gris.map((_, i) => datos[i * 4]);
  for (const paso of [1, lado, 1, lado]) {
    const copia = gris.slice();
    for (let i = 3 * lado; i < gris.length - 3 * lado; i++) gris[i] = (copia[i - 2 * paso] + copia[i - paso] + copia[i] + copia[i + paso] + copia[i + 2 * paso]) / 5;
  }
  return { lado, pixeles: Uint8Array.from(gris) };
}

const lineal = (hex) => [1, 3, 5].map((i) => (parseInt(hex.slice(i, i + 2), 16) / 255) ** 2.2);
const mezcla = (a, b, t) => a.map((v, i) => v + (b[i] - v) * t);
const suave = (t) => t * t * (3 - 2 * t);
const azar = (n) => { const x = Math.sin(n * 127.1 + 311.7) * 43758.5453; return x - Math.floor(x); };

/** Altura que le falta a una moneda que cae `alto` desde t = 0, con dos rebotes pequeños. */
function caida(alto, t) {
  if (t <= 0) return alto;
  let duracion = Math.sqrt((2 * alto) / GRAVEDAD);
  if (t < duracion) return alto - (GRAVEDAD * t * t) / 2;
  t -= duracion;
  let salto = Math.min(alto * 0.03, 0.22);
  for (let i = 0; i < 2; i++) {
    duracion = 2 * Math.sqrt((2 * salto) / GRAVEDAD);
    if (t < duracion) { const x = t / duracion; return 4 * salto * x * (1 - x); }
    t -= duracion;
    salto *= 0.22;
  }
  return 0;
}
const duracionCaida = (alto) => Math.sqrt((2 * alto) / GRAVEDAD);

function programa(gl, vertice, fragmento) {
  const p = gl.createProgram();
  for (const [tipo, texto] of [[gl.VERTEX_SHADER, vertice], [gl.FRAGMENT_SHADER, fragmento]]) {
    const s = gl.createShader(tipo);
    gl.shaderSource(s, texto);
    gl.compileShader(s);
    if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s));
    gl.attachShader(p, s);
  }
  gl.linkProgram(p);
  if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(p));
  return new Proxy({}, { get: (u, nombre) => (nombre === "usar" ? () => gl.useProgram(p) : (u[nombre] ??= gl.getUniformLocation(p, nombre))) });
}

/**
 * @param {HTMLCanvasElement} lienzo
 * @returns {null | {colocar: Function, pintar: Function, colores: Function}} null si el navegador no puede dibujarlo
 */
export function crearPilas(lienzo) {
  try {
    return preparar(lienzo);
  } catch (error) {
    console.warn("Sin pilas de monedas:", error);
    return null;
  }
}

function preparar(lienzo) {
  const gl = lienzo.getContext("webgl2", { antialias: true, alpha: true, premultipliedAlpha: true, powerPreference: "low-power" });
  if (!gl) return null;

  const monedaGl = programa(gl, VERTICE, FRAGMENTO);
  const sueloGl = programa(gl, VERTICE_SUELO, FRAGMENTO_SUELO);
  const m = malla(84);
  const copias = new Float32Array(400 * DATOS_POR_MONEDA);

  const vaoMoneda = gl.createVertexArray();
  gl.bindVertexArray(vaoMoneda);
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
  gl.bufferData(gl.ARRAY_BUFFER, m.vertices, gl.STATIC_DRAW);
  for (const [i, desde] of [[0, 0], [1, 12]]) { gl.enableVertexAttribArray(i); gl.vertexAttribPointer(i, 3, gl.FLOAT, false, 24, desde); }
  gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, gl.createBuffer());
  gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, m.indices, gl.STATIC_DRAW);
  const bufferCopias = gl.createBuffer();
  gl.bindBuffer(gl.ARRAY_BUFFER, bufferCopias);
  gl.bufferData(gl.ARRAY_BUFFER, copias.byteLength, gl.DYNAMIC_DRAW);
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
  gl.bindVertexArray(null);

  const cara = relieve();
  gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
  gl.pixelStorei(gl.UNPACK_ALIGNMENT, 1);
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.R8, cara.lado, cara.lado, 0, gl.RED, gl.UNSIGNED_BYTE, cara.pixeles);
  gl.generateMipmap(gl.TEXTURE_2D);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);

  gl.enable(gl.DEPTH_TEST);
  gl.enable(gl.CULL_FACE);
  gl.cullFace(gl.BACK);
  gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
  gl.clearColor(0, 0, 0, 0);

  let ancho = 0;
  let alto = 0;
  let vista = { x0: 0, x1: 1, suelo: 0, radio: 40, giro: 0, inclinacion: 0.3 };
  let sitios = [];       // x, z de cada pila
  let monedas = [];      // { pila, tipo, indice, x, z, giro, y, mover: [{desde, hasta, inicio, tipo}] }
  let tinta = null;      // colores a la vista
  let tintaDestino = null;
  let cambioTinta = -1e9;
  let quieto = false;
  let visible = true;
  let pedido = 0;

  const animar = () => { if (!pedido && visible) pedido = requestAnimationFrame(cuadro); };

  function altura(moneda, t) {
    const g = moneda.gesto;
    if (!g) return moneda.y;
    if (g.tipo === "caer") return moneda.y + caida(g.alto, t - g.inicio);
    // Lo ganado se aparta hacia arriba, deja sitio y vuelve a bajar
    const d = t - g.inicio;
    if (d <= 0) return g.desde;
    if (d < g.subir) return g.desde + (g.cima - g.desde) * suave(d / g.subir);
    if (d < g.subir + g.espera) return g.cima;
    return moneda.y + caida(g.cima - moneda.y, d - g.subir - g.espera);
  }

  function cuadro(ms) {
    pedido = 0;
    const t = ms / 1000;
    let sigue = false;

    const avance = quieto ? 1 : Math.min(1, (t - cambioTinta) / 0.5);
    if (avance < 1) sigue = true;
    const colores = [0, 1].map((i) => mezcla(tinta[i], tintaDestino[i], suave(avance)));

    monedas.sort((a, b) => a.pila - b.pila || a.indice - b.indice);
    const alturas = new Float32Array(MAX_PILAS * 4);
    sitios.forEach(([x, z], i) => { alturas[i * 4] = x; alturas[i * 4 + 1] = z; });
    monedas.forEach((k) => {
      k.ahora = altura(k, t);
      const g = k.gesto;
      if (g && t < g.fin) sigue = true;
      else if (g) k.gesto = null;
      if (!k.vuela && k.ahora - k.y < 0.4) alturas[k.pila * 4 + 2] = Math.max(alturas[k.pila * 4 + 2], k.ahora + GROSOR / 2);
    });
    monedas.forEach((k, i) => {
      const g = k.gesto;
      const encima = monedas[i + 1]?.pila === k.pila ? monedas[i + 1].ahora - k.ahora - GROSOR : 9;
      const debajo = monedas[i - 1]?.pila === k.pila ? k.ahora - monedas[i - 1].ahora - GROSOR : k.ahora - GROSOR / 2;
      const aire = k.gesto ? Math.min(1, (k.ahora - k.y) * 0.25) : 0;
      const cabeceo = k.cabeceo ?? Math.sin(t * 7 + k.semilla * 40) * 0.5 * aire;
      const cerca = (d) => Math.max(0, 1 - Math.max(0, d) / 0.8);
      const [x, z] = sitios[k.pila];
      // Una compra entra de lado, por debajo de lo ganado, que espera en el aire
      const lado = g?.deLado ? Math.min(2.7, (k.ahora - k.y) * 0.95) : 0;
      copias.set([x + k.x - lado, k.ahora, z + k.z + lado * 0.25, k.giro + aire * 1.4, cabeceo, cabeceo * 0.7 * (k.semilla > 0.5 ? 1 : -1), k.tipo, cerca(encima), k.pila, cerca(debajo), 1], i * DATOS_POR_MONEDA);
    });

    const yaw = vista.giro;
    const pitch = vista.inclinacion;
    const [cy, sy, cp, sp] = [Math.cos(yaw), Math.sin(yaw), Math.cos(pitch), Math.sin(pitch)];
    const giro = new Float32Array([cy, sp * sy, -cp * sy, 0, cp, sp, sy, -sp * cy, cp * cy]);
    const centro = (vista.x0 + vista.x1) / 2;
    const camara = [(2 * vista.radio) / ancho, (2 * vista.radio) / alto, (2 * centro) / ancho - 1, 1 - (2 * vista.suelo) / alto];
    const distancia = 60;
    const largoLuz = Math.hypot(-0.62, 0.95, 0.5);
    const luz = [-0.62 / largoLuz, 0.95 / largoLuz, 0.5 / largoLuz];
    const comunes = (p) => {
      p.usar();
      gl.uniformMatrix3fv(p.uGiro, false, giro);
      gl.uniform4fv(p.uCamara, camara);
      gl.uniform1f(p.uDistancia, distancia);
      gl.uniform4fv(p.uPilas, alturas);
      gl.uniform1i(p.uCuantas, sitios.length);
      gl.uniform3fv(p.uLuz, luz);
    };

    gl.viewport(0, 0, lienzo.width, lienzo.height);
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
    if (!monedas.length) return;

    comunes(sueloGl);
    const xs = sitios.map(([x]) => x);
    gl.uniform4f(sueloGl.uCaja, Math.min(...xs) - 4, Math.max(...xs) + 9, -9, 4);
    gl.uniform4fv(sueloGl.uSombra, tintaDestino[2]);
    gl.enable(gl.BLEND);
    gl.disable(gl.DEPTH_TEST);
    gl.disable(gl.CULL_FACE);
    gl.bindVertexArray(vaoSuelo);
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
    gl.disable(gl.BLEND);
    gl.enable(gl.DEPTH_TEST);
    gl.enable(gl.CULL_FACE);

    comunes(monedaGl);
    gl.uniform3fv(monedaGl.uColores, colores.flat());
    gl.uniform3fv(monedaGl.uAmbiente, tintaDestino[3]);
    gl.uniform1f(monedaGl.uNoche, tintaDestino[4]);
    gl.bindVertexArray(vaoMoneda);
    gl.bindBuffer(gl.ARRAY_BUFFER, bufferCopias);
    gl.bufferSubData(gl.ARRAY_BUFFER, 0, copias.subarray(0, monedas.length * DATOS_POR_MONEDA));
    gl.drawElementsInstanced(gl.TRIANGLES, m.indices.length, gl.UNSIGNED_SHORT, 0, monedas.length);
    if (sigue) animar();
  }

  function nueva(pila, tipo, indice, orden) {
    const semilla = azar(pila * 31 + orden * 7 + tipo * 101);
    return { pila, tipo, indice, semilla, x: (azar(semilla * 91) - 0.5) * 0.09, z: (azar(semilla * 57) - 0.5) * 0.09, giro: (azar(semilla * 13) - 0.5) * 0.9, y: 0 };
  }
  const alturaDe = (indice) => GROSOR / 2 + indice * GROSOR;

  new IntersectionObserver(([e]) => { visible = e.isIntersecting; if (visible) animar(); }).observe(lienzo);
  lienzo.addEventListener("webglcontextlost", (e) => { e.preventDefault(); visible = false; lienzo.hidden = true; });

  return {
    /** Tamaño y encuadre: dónde van la primera y la última pila, en píxeles del lienzo. */
    pintar(encuadre) {
      ancho = lienzo.clientWidth;
      alto = lienzo.clientHeight;
      if (!ancho || !alto) return;
      const densidad = Math.min(devicePixelRatio || 1, 2, Math.sqrt(5_500_000 / (ancho * alto)));
      const medidas = [Math.round(ancho * densidad), Math.round(alto * densidad)];
      const cambia = lienzo.width !== medidas[0] || lienzo.height !== medidas[1];
      if (cambia) [lienzo.width, lienzo.height] = medidas;
      vista = encuadre;
      const n = encuadre.cuantas;
      const largo = (vista.x1 - vista.x0) / vista.radio / Math.cos(vista.giro);
      sitios = Array.from({ length: n }, (_, i) => [(i / (n - 1) - 0.5) * largo, 0]);
      // Cambiar el tamaño borra el lienzo: se repinta en el acto para que no parpadee
      if (cambia && tinta) { cancelAnimationFrame(pedido); cuadro(performance.now()); } else animar();
    },
    /**
     * @param {{puesto: number, ganado: number}[]} pilas cuántas monedas lleva cada una
     * @param {boolean} entrada si caen todas; si no, solo las nuevas
     */
    colocar(pilas, entrada, sinMovimiento) {
      const t = performance.now() / 1000;
      quieto = sinMovimiento;
      const antes = monedas;
      monedas = pilas.flatMap(({ puesto, ganado }, pila) => {
        const mias = (tipo) => antes.filter((k) => k.pila === pila && k.tipo === tipo).sort((a, b) => a.indice - b.indice);
        const [viejas, viejasGanadas] = [mias(0), mias(1)];
        const nuevas = Math.max(0, puesto - viejas.length);
        const lista = [];
        for (let i = 0; i < puesto; i++) {
          const k = viejas[i] ?? nueva(pila, 0, i, i);
          k.y = alturaDe(i);
          if (!viejas[i] && !sinMovimiento) {
            const alto = entrada ? 13 - i * 0.12 : 9 + (i - viejas.length) * 0.9;
            const inicio = entrada ? t + 0.15 + pila * 0.075 + i * 0.045 : t + 0.3 + (i - viejas.length) * 0.07;
            k.gesto = { tipo: "caer", alto, inicio, fin: inicio + duracionCaida(alto) + 0.6, deLado: !entrada };
          }
          lista.push(k);
        }
        for (let i = 0; i < ganado; i++) {
          const k = viejasGanadas[i] ?? nueva(pila, 1, puesto + i, i);
          const y = alturaDe(puesto + i);
          k.indice = puesto + i;
          if (!viejasGanadas[i] && !sinMovimiento) {
            const alto = 13 - (puesto + i) * 0.12;
            const inicio = t + 0.15 + pila * 0.075 + (puesto + i) * 0.045 + 0.25;
            k.gesto = { tipo: "caer", alto, inicio, fin: inicio + duracionCaida(alto) + 0.6 };
          } else if (nuevas && !sinMovimiento) {
            const cima = y + 2.9 + i * 0.4;
            const espera = 0.62 + Math.min(nuevas, 12) * 0.07;
            k.gesto = { tipo: "apartar", desde: k.y, cima, subir: 0.34, espera, inicio: t + i * 0.03, fin: t + 0.34 + espera + duracionCaida(cima - y) + 0.7 };
          }
          k.y = y;
          lista.push(k);
        }
        return lista;
      }).slice(0, 400);
      animar();
    },
    /**
     * Una sola pila con todo mezclado que se separa en dos: a la izquierda se queda lo puesto y lo ganado sale de
     * lado hasta la derecha. `avance` va de 0 a 1 y puede ir hacia atrás.
     */
    repartir(puesto, ganado, avance) {
      if (sitios.length < 2) return;
      if (monedas.length !== puesto + ganado || monedas.filter((k) => k.tipo).length !== ganado) {
        monedas = Array.from({ length: puesto + ganado }, (_, i) => nueva(0, i < ganado ? 1 : 0, i, i));
        monedas.forEach((k) => { k.torcida = k.x; });
      }
      const total = puesto + ganado;
      const distancia = sitios[1][0] - sitios[0][0];
      const naranjas = monedas.filter((k) => k.tipo);
      const azules = monedas.filter((k) => !k.tipo);
      // Sale primero la de más arriba; las demás la siguen sin esperar a que llegue
      const viajes = naranjas.map((k, i) => {
        const inicio = 0.14 + (0.38 * i) / Math.max(1, ganado);
        const v = Math.min(1, Math.max(0, (avance - inicio) / 0.44));
        return { k, puesto: total - 1 - Math.floor(((i + 0.6) * total) / ganado), v, x: suave(v) * distancia };
      });
      const huecos = new Set(viajes.map((w) => w.puesto));
      const bajada = (sitio) => viajes.reduce((s, w) => s + (w.puesto < sitio ? GROSOR * suave(Math.min(1, Math.max(0, (w.x - 1.95) / 0.7))) : 0), 0);
      let sitio = 0;
      azules.forEach((k) => {
        while (huecos.has(sitio)) sitio++;
        k.y = alturaDe(sitio) - bajada(sitio);
        k.indice = sitio++;
      });
      viajes.forEach(({ k, puesto: sitioDe, v, x }, i) => {
        const cae = suave(Math.min(1, Math.max(0, (v - 0.55) / 0.45)));
        const salida = alturaDe(sitioDe) - bajada(sitioDe);
        k.y = salida + (alturaDe(i) - salida) * cae;
        k.pila = x > distancia / 2 ? 1 : 0;
        k.x = k.torcida + x - k.pila * distancia;
        k.indice = k.pila ? i : sitioDe;
        k.vuela = v > 0 && v < 1;
        k.cabeceo = k.vuela ? Math.sin(Math.PI * Math.min(1, Math.max(0, (v - 0.4) / 0.6))) * -0.32 : 0;
      });
      animar();
    },
    /** Colores en hexadecimal: puesto, ganado, sombra y fondo. */
    colores({ puesto, ganado, sombra, fuerzaSombra, fondo, noche }) {
      const siguiente = [lineal(puesto), lineal(ganado), [...lineal(sombra).map((v) => v ** (1 / 2.2)), fuerzaSombra], lineal(fondo), noche ? 1 : 0];
      const t = performance.now() / 1000;
      if (tinta) {
        const avance = suave(Math.min(1, (t - cambioTinta) / 0.5));
        tinta = [0, 1].map((i) => mezcla(tinta[i], tintaDestino[i], avance));
        cambioTinta = t;
      } else tinta = siguiente;
      tintaDestino = siguiente;
      animar();
    }
  };
}
