/*
 * Saca de la app de verdad (app.cjs) lo que se ve en el móvil del vídeo, con sus propias animaciones a 60 imágenes por segundo.
 * Uso, desde web/: APP=<carpeta compilada> node video/pantallas.cjs [recorrido] [ordenador] [temas]. Sin nombres, lo hace todo.
 * Deja en video/pantallas una carpeta por toma y pantallas.json, que dice cuántos cuadros tiene cada una y dónde está cada botón.
 */
const fs = require("node:fs");
const path = require("node:path");
const { execFileSync } = require("node:child_process");
const abrirApp = require("./app.cjs");

const SALIDA = path.join(__dirname, "pantallas");
const TEMAS = ["ARRECIFE", "LILA", "MENTA", "MELOCOTON", "TROPICAL", "SORBETE", "CREPUSCULO", "OLIVAR", "CIELO", "VERANO"];
// Un sábado a las 9:41: la semana de ejemplo va ganando
const AHORA = Date.parse("2026-12-26T09:41:00+01:00");
const [ANCHO, ALTO] = [390, 794];

/** Para el reloj de la app y lo hace andar cuadro a cuadro, guardando cada uno. */
function camara(app, tomas) {
  let cuadro = 0;
  const foto = (fichero) => app.pagina.screenshot({ path: fichero, type: "png" });
  return {
    /** Para el reloj a la hora de siempre o, si ya ha pasado, donde esté. */
    parar: async () => app.pagina.clock.pauseAt(new Date(Math.max(AHORA, await app.pagina.evaluate(() => Date.now()) + 100))),
    async toma(nombre, cuantos, alEmpezar, enCada) {
      const carpeta = path.join(SALIDA, nombre);
      fs.rmSync(carpeta, { recursive: true, force: true });
      fs.mkdirSync(carpeta, { recursive: true });
      await alEmpezar?.();
      for (let i = 0; i < cuantos; i++) {
        await enCada?.(i);
        await app.pagina.clock.runFor(cuadro++ % 3 ? 17 : 16);
        await foto(path.join(carpeta, `${String(i).padStart(3, "0")}.png`));
      }
      tomas[nombre] = cuantos;
    },
    async pasar(ms) { for (let i = 0; i < ms / 50; i++) await app.pagina.clock.runFor(50); },
    foto
  };
}
const parte = ([x, y, w, h]) => [x / ANCHO, y / ALTO, w / ANCHO, h / ALTO];

async function recorrido() {
  const app = await abrirApp({ ahora: AHORA, alto: ALTO });
  const [tomas, sitios] = [{}, {}];
  const c = camara(app, tomas);
  await c.parar();
  const dedo = (nombre, rol, como) => async () => { sitios[como] = parte(await app.tocar(nombre, rol)); };

  await c.toma("ano", 110, dedo("1 año", "tab", "ano"));
  sitios.total = parte(await app.buscar("3.724,38 €"));
  await c.toma("mes", 90, dedo("1 mes", "tab", "mes"));
  await c.toma("nueva", 45, dedo("Nueva operación", "button", "nueva"));
  await c.toma("importe", 40, dedo("500 €", "button", "importe"));
  await c.toma("revisar", 45, dedo(/^Revisar/, "button", "revisar"));
  await c.toma("guardar", 150, dedo("Confirmar y guardar", "button", "guardar"));
  await app.tocar(/^Operación guardada/); await c.pasar(1000); // la tarjeta se queda hasta que se toca
  await c.toma("semana", 130, dedo("Semana", "tab", "semana"));
  await app.tocar("Perfil", "tab"); await c.pasar(1500);
  await app.tocar(/^1\nAmigos/, "button"); await c.pasar(1500);
  await c.foto(path.join(SALIDA, "amigos.png"));
  await c.toma("amiga", 100, dedo(/^Lucía Ramos/, "button", "amiga"));
  await app.cerrar();
  return { tomas, sitios };
}

/** Deja hecha la compra del recorrido. */
async function comprar(app) {
  for (const [nombre, rol] of [["Nueva operación", "button"], ["500 €", "button"], [/^Revisar/, "button"], ["Confirmar y guardar", "button"], [/^Operación guardada/]]) {
    await app.tocar(nombre, rol);
    await app.pagina.waitForTimeout(900);
  }
}

/**
 * La misma cuenta en una ventana de ordenador: apaisada y, para el montaje vertical, cuadrada. El puntero recorre el año y la app
 * va diciendo lo que había y lo que se había ganado cada día. De aquí salen también las imágenes de la web.
 */
const VENTANAS = [
  { nombre: "ventana", ancho: 1440, alto: 900, camino: [[470, 522], [372, 440], [1296, 300]] },
  { nombre: "ventana-vertical", ancho: 1000, alto: 1000, camino: [[420, 522], [322, 440], [856, 300]] }
];
async function ordenador() {
  const app = await abrirApp({ ahora: AHORA, alto: ALTO, escala: 2.4 });
  const [tomas, raton] = [{}, {}];
  const c = camara(app, tomas);
  const ventana = async (ancho, alto) => { await app.pagina.setViewportSize({ width: ancho, height: alto }); await app.pagina.waitForTimeout(2500); };
  await ventana(1440, 900);
  await app.tocar("1 año", "tab");
  await app.pagina.mouse.move(700, 880);
  await app.pagina.waitForTimeout(3500);
  await c.foto(path.join(SALIDA, "ordenador.png"));

  await ventana(ANCHO, ALTO);
  await comprar(app);
  const suave = (u) => u * u * (3 - 2 * u);
  for (const { nombre, ancho, alto, camino: [sale, entra, llega] } of VENTANAS) {
    await ventana(ancho, alto);
    await app.tocar("1 año", "tab");
    await app.pagina.mouse.move(...sale);
    await app.pagina.waitForTimeout(3000);
    await c.parar();
    raton[nombre] = [];
    // Medio segundo para entrar en la gráfica y dos para recorrer el año
    await c.toma(nombre, 156, null, async (i) => {
      const [u, v] = [suave(Math.min(1, i / 30)), suave(Math.min(1, Math.max(0, (i - 24) / 122)))];
      const punto = [0, 1].map((k) => sale[k] + (entra[k] - sale[k]) * u + (llega[k] - entra[k]) * v);
      raton[nombre].push(punto);
      await app.pagina.mouse.move(...punto);
    });
    await app.pagina.clock.resume();
  }
  await app.cerrar();
  imagenesDeLaWeb();
  return { tomas, raton };
}

/** Las que enseña «En el ordenador, a lo grande»: antes de la compra, después de ella y el móvil recién apuntada. */
function imagenesDeLaWeb() {
  const carpeta = path.join(__dirname, "../public/img/app");
  fs.mkdirSync(carpeta, { recursive: true });
  const pasar = (de, ancho, a) => execFileSync("ffmpeg", ["-y", "-loglevel", "error", "-i", path.join(SALIDA, de), "-vf", `scale=${ancho}:-1:flags=lanczos`, "-c:v", "libwebp", "-quality", "86", path.join(carpeta, `${a}.webp`)]);
  for (const ancho of [1200, 2160]) {
    pasar("ordenador.png", ancho, `ordenador-${ancho}`);
    pasar("ventana/000.png", ancho, `ordenador-despues-${ancho}`);
  }
  pasar("guardar/100.png", 780, "movil");
}

async function temas() {
  const app = await abrirApp({ ahora: AHORA, alto: ALTO });
  const c = camara(app, {});
  await comprar(app);
  for (const tema of TEMAS) {
    await app.vestir(tema);
    await app.tocar("1 año", "tab");
    await app.pagina.waitForTimeout(3500);
    await c.foto(path.join(SALIDA, `tema-${tema}.png`));
  }
  await app.cerrar();
  return { temas: TEMAS };
}

(async () => {
  fs.mkdirSync(SALIDA, { recursive: true });
  const fichero = path.join(SALIDA, "pantallas.json");
  const hecho = fs.existsSync(fichero) ? JSON.parse(fs.readFileSync(fichero, "utf8")) : {};
  const pedidas = process.argv.slice(2);
  // Una detrás de otra: todas siembran los mismos emuladores
  for (const [nombre, hacer] of Object.entries({ recorrido, ordenador, temas })) {
    if (pedidas.length && !pedidas.includes(nombre)) continue;
    const { tomas, sitios, ...resto } = await hacer();
    Object.assign(hecho, resto, { tomas: { ...hecho.tomas, ...tomas }, sitios: { ...hecho.sitios, ...sitios } });
  }
  fs.writeFileSync(fichero, JSON.stringify(hecho, null, 1));
})();
