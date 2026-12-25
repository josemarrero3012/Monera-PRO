/*
 * Cómo se ve una moneda: metal anodizado del color del tema, con la cara torneada, el canto estriado y la M del logo
 * en relieve. El relieve se calcula en cada píxel, así que se ve nítido a cualquier tamaño y no hay texturas que cargar.
 */
import { GROSOR } from "./fisica.js";

export const MAX_PILAS = 12;
export const DATOS_POR_MONEDA = 11;
const MEDIO = (GROSOR / 2).toFixed(4);

export const VERTICE = `#version 300 es
precision highp float;
layout(location=0) in vec3 aPos;
layout(location=1) in vec3 aNormal;
layout(location=2) in vec4 aSitio;   // x, y, z, giro sobre su eje
layout(location=3) in vec4 aGesto;   // rumbo e inclinación, tipo, tapada por encima
layout(location=4) in vec3 aPila;    // índice de pila, tapada por debajo, tamaño
uniform mat3 uGiro;
uniform vec4 uCamara;  // escala x, escala y, desplazamiento x, desplazamiento y
uniform float uDistancia;
uniform float uAlto;    // cuánto sube la cámara; la web no la mueve y lo deja a cero
out vec3 vMundo; out vec3 vNormal; out vec3 vLocal; out vec3 vTangente; out vec3 vEje; out vec3 vGesto; out vec3 vCentro; flat out int vPila;
vec4 proyectar(vec3 p) {
  vec3 v = uGiro * p - vec3(0., uAlto, 0.);
  float w = (uDistancia - v.z) / uDistancia;
  return vec4(v.xy * uCamara.xy + uCamara.zw * w, 1.35 * w - .55, w);
}
void main() {
  float c = cos(aSitio.w), s = sin(aSitio.w);
  mat3 giro = mat3(c, 0., -s, 0., 1., 0., s, 0., c);
  // Inclinación alrededor de una recta tumbada
  vec3 e = vec3(cos(aGesto.x), 0., sin(aGesto.x));
  float ci = cos(aGesto.y), si = sin(aGesto.y), k = 1. - ci;
  mat3 inclina = mat3(
    ci + e.x * e.x * k, e.z * si, e.x * e.z * k,
    -e.z * si, ci, e.x * si,
    e.x * e.z * k, -e.x * si, ci + e.z * e.z * k);
  mat3 m = inclina * giro;
  vLocal = aPos;
  vNormal = m * aNormal;
  vEje = m[1];
  vTangente = m * vec3(-aPos.z, 0., aPos.x);
  vMundo = m * aPos * aPila.z + aSitio.xyz;
  vGesto = vec3(aGesto.zw, aPila.y);
  vCentro = aSitio.xyz;
  vPila = int(aPila.x + .5);
  gl_Position = proyectar(vMundo);
}`;

const COMUN = `
uniform vec4 uPilas[${MAX_PILAS}];  // x, z, altura, presencia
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
    if (i == propia || uPilas[i].w <= 0.) continue;
    vec2 a = uPilas[i].xy - p.xz;
    float t = max(dot(a, dir), 0.);
    float lado = length(a - dir * t);
    float blando = .10 + .18 * t;
    float cubre = 1. - tramo(1. - blando, 1. + blando, lado);
    float alto = p.y + max(t - .6, 0.) * subida;
    cubre *= 1. - tramo(uPilas[i].z - blando, uPilas[i].z + blando, alto);
    luz *= 1. - cubre * uPilas[i].w * (propia < 0 ? tramo(9., 1., t) : tramo(6., 1., t));
  }
  return luz;
}`;

export const FRAGMENTO = `#version 300 es
precision highp float;
in vec3 vMundo; in vec3 vNormal; in vec3 vLocal; in vec3 vTangente; in vec3 vEje; in vec3 vGesto; in vec3 vCentro; flat in int vPila;
uniform vec3 uColores[2];
uniform vec3 uAmbiente;
uniform mat3 uGiro;
uniform float uDistancia;
uniform float uAlto;
uniform float uNoche;
uniform float uOjo;     // el punto de la M hecho ojo: 0, no lo es; de casi 0 a 1, lo abierto que está
out vec4 color;
${COMUN}
// Un estudio de fotografía inventado: techo de luz, una pantalla al fondo que se refleja en las caras, dos tiras a los
// lados que dibujan el canto y el suelo de la página, que rebota
float panel(vec3 d, vec3 eje, vec3 u, vec2 medio, float blando) {
  float t = dot(d, eje);
  if (t <= .02) return 0.;
  vec2 q = abs(vec2(dot(d, u), dot(d, cross(eje, u))) / t);
  return tramo(medio.x + blando, medio.x - blando, q.x) * tramo(medio.y + blando, medio.y - blando, q.y);
}
vec3 estudio(vec3 d, float r) {
  vec3 suelo = uAmbiente * mix(.34, .22, uNoche);
  vec3 cielo = vec3(.62, .66, .72) * mix(1., .34, uNoche);
  vec3 c = mix(suelo, cielo, tramo(-.5, .8, d.y));
  c *= 1. - .6 * tramo(.40 + r, .0, abs(d.y - .02)) * tramo(-.7, .1, d.z);
  c += 1.35 * tramo(.02, .62, d.y) * tramo(-.15, -.95, d.z) * tramo(.95, -.55, d.x);
  c += 2.6 * panel(d, normalize(vec3(-.46, .84, .30)), normalize(vec3(.88, .46, 0.)), vec2(.50, .32), .12 + r);
  c += 2.1 * panel(d, normalize(vec3(-.90, .16, .42)), vec3(0., 1., 0.), vec2(.80, .11), .10 + r);
  c += 1.1 * panel(d, normalize(vec3(.93, .20, .22)), vec3(0., 1., 0.), vec2(.70, .09), .08 + r);
  return c;
}
// Distancia a la M del logo, con su dirección. Las medidas son las del dibujo de la app
vec3 cerca(vec3 a, vec3 b) { return a.x < b.x ? a : b; }
vec3 trazo(vec2 p, vec2 a, vec2 b) {
  vec2 q = p - a, l = b - a;
  vec2 r = q - l * clamp(dot(q, l) / dot(l, l), 0., 1.);
  float d = length(r);
  return vec3(d - 4.7, r / max(d, 1e-4));
}
// El ojo se cierra de arriba abajo y, cerrado, es una raya que se curva como una sonrisa
vec2 parpado(vec2 p) {
  vec2 r = p - vec2(69.5, 42.);
  r.y += (1. - uOjo) * (r.x * r.x * .034 - 3.);
  return vec2(r.x, r.y / max(uOjo, .01));
}
vec3 letra(vec2 p) {
  vec3 m = cerca(trazo(p, vec2(31., 75.), vec2(38.5, 42.)), trazo(p, vec2(38.5, 42.), vec2(54., 63.)));
  m = cerca(m, cerca(trazo(p, vec2(54., 63.), vec2(69.5, 42.)), trazo(p, vec2(69.5, 42.), vec2(77., 75.))));
  vec2 r = p - vec2(69.5, 42.);
  float d = length(r);
  if (uOjo <= 0.) return cerca(m, vec3(d - 8.2, r / max(d, 1e-4)));
  vec2 q = parpado(p);
  d = length(q);
  return cerca(m, vec3((d - 13.5) * uOjo, normalize(vec2(q.x, q.y / uOjo) + 1e-4)));
}
void main() {
  vec3 ojo = transpose(uGiro) * vec3(0., uAlto, uDistancia) - vMundo;
  vec3 v = normalize(ojo);
  vec3 n = normalize(vNormal);
  float r = length(vLocal.xz);
  vec3 tangente = normalize(vTangente + vec3(1e-5));
  float lado = vLocal.y > 0. ? 1. : -1.;

  // El canto: estriado fino de lado a lado, que se redondea con la esquina y se funde cuando no cabe en un píxel
  float canto = tramo(.985, .999, r) * tramo(.62, .12, abs(dot(n, vEje)));
  float a = atan(vLocal.z, vLocal.x) * 84.;
  float fino = tramo(2.6, 1., fwidth(a));
  float surco = cos(a) * .5 + .5;
  vec3 lisa = n;
  n = normalize(n + tangente * sin(a) * .55 * canto * fino);
  float fondo = mix(1., mix(.78, mix(.46, 1.10, surco), fino), canto);

  // La cara: la M sube con el borde achaflanado
  float plana = tramo(.90, 1., abs(dot(normalize(vNormal), vEje)));
  float cara = step(r, .775) * plana;
  float relieve = 0.;
  float iris = 0., pupila = 0.;
  // Cuánto dibujo cabe en un píxel, a lo ancho y a lo alto. Se mide aquí porque dentro de un «if» no está definido
  vec2 p = vec2(vLocal.x, vLocal.z * lado) * 48. + vec2(54., 58.5);
  vec2 px = dFdx(p), py = dFdy(p);
  float lejos = cara * tramo(.55, 1.7, max(length(px), length(py)));
  if (cara > 0.) {
    vec3 m = letra(p);
    // El chaflán ocupa siempre un par de píxeles: en una moneda pequeña es más ancho y más tendido, y no se dentella
    float pixel = length(vec2(dot(px, m.yz), dot(py, m.yz)));
    float chaflan = max(3., pixel * 2.4);
    relieve = tramo(chaflan * .5, -chaflan * .5, m.x);
    if (uOjo > 0.) {
      float d = length(parpado(p)), fino = max(.5, pixel * .6);
      iris = tramo(fino, -fino, (d - 13.5) * uOjo);
      pupila = tramo(fino, -fino, (d - 6.4) * uOjo) * tramo(.2, .45, uOjo);
    }
    float cuesta = relieve * (1. - relieve) * 4. * 1.1 * min(1., 3. / chaflan) * mix(1., .55, lejos);
    vec2 radial = vLocal.xz / max(r, 1e-3);
    vec2 g = vec2(m.y, m.z * lado);
    n = normalize(n + (cross(tangente, vEje) * dot(g, radial) + tangente * dot(g, vec2(-radial.y, radial.x))) * cuesta);
  }
  // Una cara plana de verdad reflejaría un solo punto del estudio: va un pelo abombada para recoger un degradado
  vec3 combada = (vMundo - vCentro) * plana * mix(.16, .10, relieve);
  vec3 abombada = normalize(mix(n, lisa, .55 * canto) + combada);

  int tipo = int(vGesto.x + .5);
  int cual = tipo < 2 ? tipo : (tipo == 2) == (lado > 0.) ? 0 : 1;
  vec3 base = mix(mix(uColores[cual], uColores[1 - cual], iris), vec3(.012, .01, .008), pupila);
  // El mismo tono en sombra, más saturado, y a plena luz, tirando a claro: es lo que separa el metal del plástico
  vec3 honda = base * mix(base, vec3(1.), .5);
  vec3 clara = mix(base, sqrt(base), .55);
  float roce = pow(1. - clamp(dot(lisa, v), 0., 1.), 5.);

  // Hueco entre monedas, cara tapada por la de encima y rincón donde la cara se encuentra con el borde
  float borde = tramo(0., .095, ${MEDIO} - vLocal.y);
  float bordeBajo = tramo(0., .095, ${MEDIO} + vLocal.y);
  float hueco = mix(1., mix(.26, 1., borde), vGesto.y) * mix(1., mix(.26, 1., bordeBajo), vGesto.z);
  hueco *= 1. - .34 * tramo(.66, .785, r) * tramo(.835, .79, r);
  float luz = sombra(vMundo + n * .02, vPila);
  float suelo = mix(.76, 1., tramo(0., 1.2, vMundo.y));

  vec3 l = normalize(uLuz);
  float directa = max(dot(n, l), 0.) * luz;
  float claro = .30 * dot(estudio(n, .9), vec3(.333)) + directa * .95 + .05;
  vec3 difusa = mix(honda, base, clamp(claro * 1.1, 0., 1.)) * claro;

  // Reflejo del estudio teñido por el metal: la cara es satinada; la M y el borde, pulidos. El barniz es blanco
  float satinado = cara * (1. - relieve);
  float reflejo = dot(estudio(reflect(-v, abombada), mix(mix(.06, .34, canto) + .22 * lejos, .45, satinado)), vec3(.333));
  vec3 metal = mix(mix(honda, base, tramo(.1, .8, reflejo)), clara, tramo(.8, 2.2, reflejo)) * reflejo * mix(1.12, .74, satinado);
  vec3 barniz = estudio(reflect(-v, normalize(lisa + combada)), .04) * (.025 + .55 * roce) * (1. - .75 * canto) * (1. - .7 * satinado) * mix(clara, vec3(1.), .45);

  // El torneado: surcos en círculo que estiran el brillo de la pantalla del fondo en dos cuñas opuestas
  vec3 h = normalize(normalize(vec3(-.42, .62, -.66)) + v);
  float th = dot(tangente, h) / .16, rh = dot(cross(tangente, vEje), h) / .8;
  float torneado = satinado * exp(-2. * (th * th + rh * rh) / (1. + max(dot(n, h), 0.))) * tramo(.0, .3, r);

  vec3 c = difusa * mix(.80, .60, cara) + (metal * .70 + barniz) * mix(.45, 1., luz);
  c += clara * torneado * .40 * mix(.6, 1., luz) * (1. - .45 * uNoche);
  c *= hueco * suelo * fondo * mix(1., mix(mix(.84, .80, lejos), mix(1.16, 1.34, lejos), relieve), cara);
  if (uOjo > 0.) c *= mix(1., mix(.86, 1.5, relieve), cara); // vista de frente, la M recibe la misma luz que la cara: se separa aquí
  // En las ranuras la luz rebota entre monedas del mismo color y no llega a negro
  c += honda * .13 * (1. - hueco);

  // Los brillos se comprimen sin perder el tono hasta que de verdad queman
  float tope = max(max(c.r, c.g), c.b);
  float menos = tope < .62 ? tope : .62 + .38 * (1. - exp(-(tope - .62) / .52));
  c *= menos / max(tope, 1e-4);
  c = mix(c, menos * mix(clara / max(max(clara.r, clara.g), clara.b), vec3(1.), .6), .6 * tramo(1.1, 2.8, tope));
  color = vec4(pow(clamp(c, 0., 1.), vec3(1. / 2.2)), 1.);
}`;

export const VERTICE_SUELO = `#version 300 es
precision highp float;
layout(location=0) in vec2 aEsquina;
uniform mat3 uGiro; uniform vec4 uCamara; uniform float uDistancia; uniform float uAlto; uniform vec4 uCaja;
out vec3 vMundo;
void main() {
  vMundo = vec3(mix(uCaja.x, uCaja.y, aEsquina.x), 0., mix(uCaja.z, uCaja.w, aEsquina.y));
  vec3 v = uGiro * vMundo - vec3(0., uAlto, 0.);
  float w = (uDistancia - v.z) / uDistancia;
  gl_Position = vec4(v.xy * uCamara.xy + uCamara.zw * w, 1.35 * w - .55, w);
}`;

// El suelo solo se ve por las sombras: una larga, de la luz, y otra pegada a la moneda, que aparece según se acerca
export const FRAGMENTO_SUELO = `#version 300 es
precision highp float;
in vec3 vMundo;
uniform vec4 uSombra;
out vec4 color;
${COMUN}
void main() {
  float luz = mix(1., sombra(vMundo, -1), .60);
  for (int i = 0; i < uCuantas; i++) {
    if (uPilas[i].w <= 0.) continue;
    float d = length(uPilas[i].xy - vMundo.xz);
    luz *= 1. - (.34 * tramo(1.9, .95, d) + .30 * tramo(1.16, .98, d)) * uPilas[i].w;
  }
  float a = (1. - luz) * uSombra.a;
  // Un grano mínimo evita que el degradado se vea a franjas
  a += (fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - .5) / 255. * step(.004, a);
  color = vec4(uSombra.rgb * a, a);
}`;

/** El perfil de la moneda girado alrededor de su eje: cara rebajada, borde ancho y todo redondeado. */
export function malla(vueltas = 112) {
  const h = GROSOR / 2;
  const PASOS = 7;
  // Radio y altura, del centro de la cara al canto: llano rebajado, subida, borde llano y esquina redondeada
  const esquina = Array.from({ length: PASOS }, (_, i) => {
    const a = ((i + 1) / PASOS) * (Math.PI / 2);
    return [0.915 + 0.085 * Math.sin(a), h - 0.078 * (1 - Math.cos(a))];
  });
  const arriba = [[0, h - 0.045], [0.775, h - 0.045], [0.795, h - 0.034], [0.812, h - 0.011], [0.835, h], [0.915, h], ...esquina];
  const perfil = [...arriba, ...arriba.map(([r, y]) => [r, -y]).reverse()];
  const normales = perfil.map((_, i) => {
    const [r0, y0] = perfil[Math.max(0, i - 1)];
    const [r1, y1] = perfil[Math.min(perfil.length - 1, i + 1)];
    const largo = Math.hypot(r1 - r0, y1 - y0) || 1;
    return [(y0 - y1) / largo, (r1 - r0) / largo];
  });
  // Los llanos son llanos hasta su borde
  arriba.forEach(([, y], i) => {
    if (i < 2 || Math.abs(y - h) < 1e-6) { normales[i] = [0, 1]; normales[perfil.length - 1 - i] = [0, -1]; }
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
