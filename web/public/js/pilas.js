/*
 * Las monedas en 3D de la web, con WebGL2 y sin librerías. Cada moneda es una copia de la misma malla. Cómo se ven
 * está en materiales.js y cómo se mueven, en fisica.js; aquí se decide cuándo y dónde. Solo dibuja mientras algo se mueve.
 */
import { GROSOR, arco, caida, hundimiento, lanzamiento, salida, suave } from "./fisica.js";
import { DATOS_POR_MONEDA, FRAGMENTO, FRAGMENTO_SUELO, MAX_PILAS, VERTICE, VERTICE_SUELO, malla } from "./materiales.js";

export { GROSOR };

const MAX_MONEDAS = 400;
const DISTANCIA = 60;
const LUZ = [-0.62, 0.95, 0.5].map((v, _, l) => v / Math.hypot(...l));
const PASO_MAXIMO = 1 / 30; // si el navegador se atasca, la animación sigue donde iba en vez de saltar

const lineal = (hex) => [1, 3, 5].map((i) => (parseInt(hex.slice(i, i + 2), 16) / 255) ** 2.2);
const mezcla = (a, b, t) => a.map((v, i) => v + (b[i] - v) * t);
const azar = (n) => { const x = Math.sin(n * 127.1 + 311.7) * 43758.5453; return x - Math.floor(x); };
const alturaDe = (indice) => GROSOR / 2 + indice * GROSOR;

function programa(gl, vertice, fragmento) {
  const p = gl.createProgram();
  for (const [tipo, texto] of [[gl.VERTEX_SHADER, vertice], [gl.FRAGMENT_SHADER, fragmento]]) {
    const s = gl.createShader(tipo);
    gl.shaderSource(s, texto);
    gl.compileShader(s);
    gl.attachShader(p, s);
  }
  gl.linkProgram(p);
  const sitios = {};
  return { p, usar: () => gl.useProgram(p), de: (nombre) => (sitios[nombre] ??= gl.getUniformLocation(p, nombre)) };
}

/** Espera a que la gráfica compile los programas por su cuenta, sin parar la página. */
async function compilados(gl, programas) {
  const paralelo = gl.getExtension("KHR_parallel_shader_compile");
  const cuadro = () => new Promise((sigue) => requestAnimationFrame(sigue));
  await cuadro();
  while (paralelo && !gl.isContextLost() && !programas.every(({ p }) => gl.getProgramParameter(p, paralelo.COMPLETION_STATUS_KHR))) await cuadro();
  for (const { p } of programas) {
    if (gl.getProgramParameter(p, gl.LINK_STATUS)) continue;
    const errores = gl.getAttachedShaders(p).map((s) => gl.getShaderInfoLog(s)).join("\n");
    throw new Error(errores || gl.getProgramInfoLog(p) || "la gráfica no ha respondido");
  }
}

/**
 * @param {HTMLCanvasElement} lienzo
 * @returns {null | object} null si el navegador no puede dibujarlo. `lista` se cumple con `true` cuando ya puede
 *   animar sin tirones, o con `false` si al final no puede.
 */
export function crearPilas(lienzo) {
  const gl = lienzo.getContext("webgl2", { antialias: true, alpha: true, premultipliedAlpha: true });
  if (!gl) return null;

  const monedaGl = programa(gl, VERTICE, FRAGMENTO);
  const sueloGl = programa(gl, VERTICE_SUELO, FRAGMENTO_SUELO);
  const m = malla();
  const copias = new Float32Array(MAX_MONEDAS * DATOS_POR_MONEDA);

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

  gl.enable(gl.DEPTH_TEST);
  gl.enable(gl.CULL_FACE);
  gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
  gl.clearColor(0, 0, 0, 0);

  let ancho = 0;
  let alto = 0;
  let vista = null;
  let sitios = [];       // x, z de cada pila
  let monedas = [];      // de abajo arriba y pila a pila
  let tinta = null;      // colores a la vista
  let tintaDestino = null;
  let cambioTinta = -9;
  let preparada = false;
  let visible = true;
  let pedido = 0;
  let reloj = 0;         // segundos de animación, que solo corren mientras se dibuja
  let ultimo = 0;
  let calidad = 1;       // baja si la gráfica no llega; en reposo siempre se dibuja a tamaño completo
  let lentos = 0;
  let siguiendo = false; // el movimiento lo marca quien baja por la página
  let alReposar = [];

  const animar = () => { if (!pedido && visible && preparada) pedido = requestAnimationFrame(cuadro); };

  function medir(nitidez) {
    const densidad = Math.min(devicePixelRatio || 1, 3, Math.sqrt(5_500_000 / (ancho * alto))) * nitidez;
    const medidas = [Math.round(ancho * densidad), Math.round(alto * densidad)];
    if (lienzo.width === medidas[0] && lienzo.height === medidas[1]) return;
    [lienzo.width, lienzo.height] = medidas;
  }

  /** Coloca cada moneda en el instante `t`. Devuelve si queda algo en marcha. */
  function mover(t) {
    let sigue = false;
    let debajo = null;
    for (const k of monedas) {
      const g = k.gesto;
      const p = k.postura;
      Object.assign(p, { x: k.x, y: k.y, z: k.z, angulo: 0, rumbo: k.rumbo, tamano: 1, ver: true });
      if (k.libre) Object.assign(p, k.libre);
      if (g) {
        const u = t - g.inicio;
        const q = g.camino.en(Math.max(0, u));
        sigue = true;
        p.x += q.x ?? 0;
        p.y += q.y;
        p.z += q.z ?? 0;
        p.angulo = q.angulo;
        p.rumbo = q.rumbo ?? k.rumbo;
        // Hasta que no le toca salir, no existe: nada espera su turno flotando a la vista
        p.ver = u >= 0 || Boolean(g.estaba);
        if (g.crece) p.tamano = 0.3 + 0.7 * suave(Math.min(1, Math.max(0, u / g.crece)));
        if (g.mengua) p.tamano = 1 - suave(Math.min(1, Math.max(0, u / g.mengua)));
        // Al caer del revés, la cara de abajo pasa a ser la de arriba
        if (q.medias && !g.cayo) {
          g.cayo = true;
          if (k.tipo !== g.cae) { k.tipo = g.cae; k.giro = -k.giro; }
          g.alCaer?.();
        }
        if (u >= g.camino.fin) { k.gesto = null; k.fuera = Boolean(g.mengua); }
      }
      // Dos monedas de la misma pila nunca se atraviesan: la de arriba se apoya en la de abajo
      if (debajo && debajo.pila === k.pila && p.ver && debajo.postura.ver && !k.libre && !debajo.libre && Math.abs(p.x - debajo.postura.x) < 1.2) {
        const [a, b] = [p, debajo.postura];
        const torcidas = Math.hypot(a.angulo * Math.cos(a.rumbo) - b.angulo * Math.cos(b.rumbo), a.angulo * Math.sin(a.rumbo) - b.angulo * Math.sin(b.rumbo));
        p.y = Math.max(p.y, b.y + GROSOR + Math.sin(Math.min(0.9, torcidas)) * 0.55);
      }
      if (p.ver) debajo = k;
    }
    if (monedas.some((k) => k.fuera)) monedas = monedas.filter((k) => !k.fuera);
    return sigue;
  }

  /** Pinta las monedas tal como las dejó `mover`. */
  function dibujar(t) {
    const avance = Math.min(1, (t - cambioTinta) / 0.5);
    const colores = [0, 1].map((i) => mezcla(tinta[i], tintaDestino[i], suave(avance)));
    const pilas = new Float32Array(MAX_PILAS * 4);
    sitios.forEach(([x, z], i) => { pilas[i * 4] = x; pilas[i * 4 + 1] = z; });
    const vistas = monedas.filter((k) => k.postura.ver);
    for (const k of vistas) {
      if (k.libre) continue;
      const falta = k.postura.y - k.y;
      // La sombra de una pila nace según se acerca la primera moneda y crece con cada una que se posa
      const cerca = suave(Math.max(0, 1 - Math.max(0, falta) / 3.2)) * k.postura.tamano;
      const i = k.pila * 4;
      pilas[i + 3] = Math.max(pilas[i + 3], cerca);
      if (falta < 0.6) pilas[i + 2] = Math.max(pilas[i + 2], k.y + GROSOR / 2);
    }
    if (!vistas.length) copias.fill(0, 0, DATOS_POR_MONEDA);
    const roza = (hueco) => Math.max(0, 1 - Math.max(0, hueco) / 0.9) ** 1.5;
    vistas.forEach((k, i) => {
      const p = k.postura;
      const [x, z] = sitios[k.pila];
      const [abajo, arriba] = [vistas[i - 1], vistas[i + 1]];
      const encima = arriba?.pila === k.pila ? arriba.postura.y - p.y - GROSOR + Math.abs(arriba.postura.x - p.x) * 0.5 : 9;
      const bajo = abajo?.pila === k.pila ? p.y - abajo.postura.y - GROSOR + Math.abs(abajo.postura.x - p.x) * 0.5 : p.y - GROSOR / 2;
      copias.set([x + p.x, p.y, z + p.z, k.giro, p.rumbo, p.angulo, k.tipo, roza(encima), k.pila, roza(bajo), p.tamano], i * DATOS_POR_MONEDA);
    });

    const [cy, sy, cp, sp] = [Math.cos(vista.giro), Math.sin(vista.giro), Math.cos(vista.inclinacion), Math.sin(vista.inclinacion)];
    const giro = new Float32Array([cy, sp * sy, -cp * sy, 0, cp, sp, sy, -sp * cy, cp * cy]);
    const centro = (vista.x0 + vista.x1) / 2;
    const camara = [(2 * vista.radio) / ancho, (2 * vista.radio) / alto, (2 * centro) / ancho - 1, 1 - (2 * vista.suelo) / alto];
    const comunes = (p) => {
      p.usar();
      gl.uniformMatrix3fv(p.de("uGiro"), false, giro);
      gl.uniform4fv(p.de("uCamara"), camara);
      gl.uniform1f(p.de("uDistancia"), DISTANCIA);
      gl.uniform4fv(p.de("uPilas"), pilas);
      gl.uniform1i(p.de("uCuantas"), sitios.length);
      gl.uniform3fv(p.de("uLuz"), LUZ);
    };

    gl.viewport(0, 0, lienzo.width, lienzo.height);
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);

    comunes(sueloGl);
    const xs = sitios.map(([x]) => x);
    gl.uniform4f(sueloGl.de("uCaja"), Math.min(...xs) - 4, Math.max(...xs) + 9, -9, 4);
    gl.uniform4fv(sueloGl.de("uSombra"), tintaDestino[2]);
    gl.enable(gl.BLEND);
    gl.disable(gl.DEPTH_TEST);
    gl.disable(gl.CULL_FACE);
    gl.bindVertexArray(vaoSuelo);
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
    gl.disable(gl.BLEND);
    gl.enable(gl.DEPTH_TEST);
    gl.enable(gl.CULL_FACE);

    comunes(monedaGl);
    gl.uniform3fv(monedaGl.de("uColores"), colores.flat());
    gl.uniform3fv(monedaGl.de("uAmbiente"), tintaDestino[3]);
    gl.uniform1f(monedaGl.de("uNoche"), tintaDestino[4]);
    gl.bindVertexArray(vaoMoneda);
    gl.bindBuffer(gl.ARRAY_BUFFER, bufferCopias);
    gl.bufferSubData(gl.ARRAY_BUFFER, 0, copias.subarray(0, Math.max(1, vistas.length) * DATOS_POR_MONEDA));
    gl.drawElementsInstanced(gl.TRIANGLES, m.indices.length, gl.UNSIGNED_SHORT, 0, Math.max(1, vistas.length));
  }

  function cuadro(ms) {
    pedido = 0;
    if (!ancho || !tinta || !vista) return;
    const paso = ultimo ? (ms - ultimo) / 1000 : 0;
    ultimo = ms;
    reloj += Math.min(PASO_MAXIMO, paso);
    // Si la mayoría de los cuadros llegan tarde, se dibuja con menos píxeles hasta que todo se pose
    lentos = Math.max(0, lentos + (paso > 0.024 ? 1 : -0.5));
    if (lentos > 5 && calidad > 0.5) { calidad -= 0.25; lentos = 0; }
    const seMueve = mover(reloj);
    const tinte = reloj - cambioTinta < 0.5;
    medir(seMueve || tinte || siguiendo ? calidad : 1);
    dibujar(reloj);
    if (seMueve || tinte) return animar();
    if (!siguiendo) ultimo = 0;
    const avisar = alReposar;
    alReposar = [];
    avisar.forEach((f) => f());
  }

  /** Repinta en el acto, sin que corra el tiempo: cambiar el tamaño borra el lienzo y si no, parpadearía. */
  function repintar() {
    if (!preparada || !tinta || !vista || !ancho) return;
    const seMueve = mover(reloj);
    medir(seMueve || siguiendo ? calidad : 1);
    dibujar(reloj);
    animar();
  }

  function nueva(pila, tipo, orden) {
    const semilla = azar(pila * 31 + orden * 7 + tipo * 101);
    return {
      pila, tipo, semilla, y: 0,
      x: (azar(semilla * 91) - 0.5) * 0.085, z: (azar(semilla * 57) - 0.5) * 0.085,
      giro: (azar(semilla * 13) - 0.5) * 0.9, rumbo: azar(semilla * 29) * Math.PI * 2, postura: {}
    };
  }
  // Cada una llega con su inclinación y su giro, siempre los mismos para esa moneda
  const caracter = (k) => ({ angulo: 0.09 + 0.11 * azar(k.semilla * 71), giro: 0.5 + 0.9 * azar(k.semilla * 43) });

  /** Radios que hay desde el suelo hasta por encima del borde del lienzo. */
  const techo = () => vista.suelo / (vista.radio * Math.cos(vista.inclinacion)) + 1.8;

  const lista = compilados(gl, [monedaGl, sueloGl]).then(() => {
    preparada = true;
    // El primer dibujo es el más caro: se gasta aquí, con el lienzo vacío, y no en plena caída
    if (vista && tinta && ancho) { medir(1); dibujar(reloj); }
    animar();
    return true;
  }).catch((error) => { console.warn("Sin monedas en 3D:", error); lienzo.hidden = true; return false; });

  new IntersectionObserver(([e]) => { visible = e.isIntersecting; ultimo = 0; if (visible) animar(); }).observe(lienzo);
  lienzo.addEventListener("webglcontextlost", (e) => { e.preventDefault(); visible = false; lienzo.hidden = true; });

  return {
    lista,
    /** Se llama cuando todo se haya posado. */
    reposo: () => new Promise((hecho) => { alReposar.push(hecho); animar(); }),
    /** Tamaño y encuadre: dónde van la primera y la última pila, en píxeles del lienzo. */
    encuadrar(encuadre) {
      const medidas = [lienzo.clientWidth, lienzo.clientHeight];
      if (!medidas[0] || !medidas[1]) return;
      const igual = vista && medidas[0] === ancho && medidas[1] === alto && Object.keys(encuadre).every((c) => Math.abs(encuadre[c] - vista[c]) < 0.5);
      if (igual) return;
      [ancho, alto] = medidas;
      vista = encuadre;
      const n = encuadre.cuantas;
      const largo = (vista.x1 - vista.x0) / vista.radio / Math.cos(vista.giro);
      sitios = Array.from({ length: n }, (_, i) => [n > 1 ? (i / (n - 1) - 0.5) * largo : 0, 0]);
      repintar();
    },
    /**
     * @param {{puesto: number, ganado: number}[]} pilas cuántas monedas lleva cada una
     * @param {{entrada?: boolean, quieto?: boolean, origen?: [number, number]}} como si llueven todas o solo se
     *   añaden las nuevas, y desde qué punto del lienzo salen
     */
    colocar(pilas, { entrada, quieto, origen } = {}) {
      const t = reloj;
      const antes = monedas.filter((k) => !k.gesto?.mengua);
      const alto = entrada && !quieto ? techo() : 0;
      const siguientes = [];
      pilas.forEach(({ puesto, ganado }, pila) => {
        const mias = (tipo) => antes.filter((k) => k.pila === pila && k.tipo === tipo);
        const [azules, naranjas] = [mias(0), mias(1)];
        const nuevas = Math.max(0, puesto - azules.length);
        const cadencia = Math.min(0.07, 0.5 / Math.max(1, nuevas));
        const vuelo = 0.62;
        const mandar = (k, indice) => {
          const { angulo, giro } = caracter(k);
          if (entrada) {
            k.gesto = { inicio: t + pila * 0.1 + indice * 0.055, camino: caida({ alto: alto - alturaDe(indice), velocidad: 13, angulo, giro, rebote: indice === puesto + ganado - 1 ? 0.2 : 0.12 }) };
          } else {
            // Sale volando del sitio que la ha creado y se cuela debajo de lo ganado, que ha saltado para dejarle hueco
            const [ox, oy] = origen ?? [vista.x1, 0];
            const x = (ox - vista.x1) / vista.radio + (sitios[pilas.length - 1][0] - sitios[pila][0]);
            const y = (vista.suelo - oy) / (vista.radio * Math.cos(vista.inclinacion)) - alturaDe(indice);
            k.gesto = { inicio: t + (indice - azules.length) * cadencia, crece: 0.16, camino: arco({ x, y, dura: vuelo, angulo, giro, rebote: 0.1 }) };
          }
        };
        for (let i = 0; i < puesto; i++) {
          const k = azules[i] ?? nueva(pila, 0, i);
          k.y = alturaDe(i);
          if (!azules[i] && !quieto) mandar(k, i);
          siguientes.push(k);
        }
        for (let i = 0; i < ganado; i++) {
          const k = naranjas[i] ?? nueva(pila, 1, i);
          const y = alturaDe(puesto + i);
          const cambia = y - k.y;
          k.y = y;
          if (quieto) k.gesto = null;
          else if (!naranjas[i]) mandar(k, puesto + i);
          else if (nuevas) {
            const dura = 0.7 + (nuevas - 1) * cadencia + i * 0.035;
            const { angulo } = caracter(k);
            k.gesto = { inicio: t + vuelo - 0.42, estaba: true, camino: arco({ y: -cambia, dura, angulo, giro: -angulo / dura, rebote: 0.16 }) };
          } else if (cambia < -0.01) k.gesto = { inicio: t, estaba: true, camino: caida({ alto: -cambia, velocidad: 0, angulo: 0, giro: 0, rebote: 0.16 }) };
          siguientes.push(k);
        }
        // Las que sobran encogen y desaparecen en su sitio
        const sobran = [...azules.slice(puesto), ...naranjas.slice(ganado)];
        if (!quieto) sobran.forEach((k) => { k.gesto = { inicio: t, mengua: 0.2, camino: { fin: 0.2, en: () => ({ y: 0, angulo: 0 }) } }; siguientes.push(k); });
      });
      monedas = siguientes.sort((a, b) => a.pila - b.pila || a.y - b.y).slice(0, MAX_MONEDAS);
      repintar();
    },
    /**
     * Una sola pila con todo mezclado que se separa en dos: a la izquierda se queda lo puesto y lo ganado sale de
     * lado hasta la derecha. `avance` va de 0 a 1 y puede ir hacia atrás.
     */
    repartir(puesto, ganado, avance, enMarcha) {
      if (sitios.length < 2) return;
      siguiendo = enMarcha;
      if (monedas.length !== puesto + ganado || monedas.filter((k) => k.tipo).length !== ganado) {
        monedas = Array.from({ length: puesto + ganado }, (_, i) => nueva(0, i < ganado ? 1 : 0, i));
        monedas.forEach((k) => { k.torcida = k.x; });
      }
      const total = puesto + ganado;
      const distancia = sitios[1][0] - sitios[0][0];
      // Sale primero la de más arriba; las demás la siguen sin esperar a que llegue
      const viajes = monedas.filter((k) => k.tipo).map((k, i) => {
        const inicio = 0.12 + (0.38 * i) / Math.max(1, ganado);
        const sitio = total - 1 - Math.floor(((i + 0.6) * total) / ganado);
        return { k, i, sitio, v: Math.min(1, Math.max(0, (avance - inicio) / 0.46)) };
      });
      // Primero cuánto se ha apartado cada una y luego las alturas, porque las de encima bajan cuando dejan hueco
      viajes.forEach((w) => { w.x = salida(w.v, distancia, 0, 0).x; });
      const bajada = (sitio) => viajes.reduce((s, w) => s + (w.sitio < sitio ? hundimiento(w.x) : 0), 0);
      const huecos = new Set(viajes.map((w) => w.sitio));
      let sitio = 0;
      monedas.filter((k) => !k.tipo).forEach((k) => {
        while (huecos.has(sitio)) sitio++;
        k.y = alturaDe(sitio) - bajada(sitio);
        sitio++;
      });
      viajes.forEach(({ k, i, sitio: suyo, v }) => {
        const p = salida(v, distancia, alturaDe(suyo) - bajada(suyo), alturaDe(i));
        k.pila = p.x > distancia / 2 ? 1 : 0;
        k.x = k.torcida + p.x - k.pila * distancia;
        k.y = p.y;
        k.libre = v > 0 && v < 1 ? { rumbo: Math.PI / 2, angulo: p.angulo } : null;
      });
      monedas.sort((a, b) => a.pila - b.pila || a.y - b.y);
      if (!preparada || !visible) return;
      cancelAnimationFrame(pedido);
      cuadro(performance.now());
    },
    /** Una moneda sola, con lo puesto por una cara y lo ganado por la otra. Cae de `cara` (0 o 1). */
    lanzar(cara, quieto, alCaer) {
      const k = monedas[0] ?? { ...nueva(0, 2, 0), x: 0, z: 0, giro: -0.12 };
      monedas = [k];
      k.y = alturaDe(0);
      const actual = k.tipo - 2;
      if (quieto) { k.tipo = 2 + cara; k.gesto = null; repintar(); return Promise.resolve(); }
      const medias = 4 + (actual === cara ? 0 : 1);
      k.gesto = { inicio: reloj, cae: 2 + cara, alCaer, camino: lanzamiento({ dura: 1.02, medias }) };
      animar();
      return this.reposo();
    },
    /** Colores en hexadecimal: puesto, ganado, sombra y fondo. */
    colores({ puesto, ganado, sombra, fuerzaSombra, fondo, noche }) {
      const siguiente = [lineal(puesto), lineal(ganado), [...lineal(sombra).map((v) => v ** (1 / 2.2)), fuerzaSombra], lineal(fondo), noche ? 1 : 0];
      if (tinta) {
        const avance = suave(Math.min(1, (reloj - cambioTinta) / 0.5));
        tinta = [0, 1].map((i) => mezcla(tinta[i], tintaDestino[i], avance));
        cambioTinta = reloj;
      } else tinta = siguiente;
      tintaDestino = siguiente;
      animar();
    }
  };
}
