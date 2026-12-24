/*
 * Saca las pantallas que salen en el vídeo. Son las de la app de verdad (la interfaz de :ui, compilada para la web), abiertas en el
 * plató de estudio/ con la cartera inventada de la página. Antes hay que compilarlo con estudio/preparar.sh.
 * Uso, desde web/: node video/pantallas.cjs <carpeta productionExecutable>. Deja en video/pantallas los móviles ya enmarcados, la
 * ventana de ordenador y pantallas.json, que dice dónde está cada botón.
 */
const { execFileSync } = require("node:child_process");
const fs = require("node:fs");
const path = require("node:path");
const { chromium } = require("./navegador.cjs");
const servir = require("./servir.cjs");

const PLATO = path.resolve(process.argv[2] ?? "");
const SALIDA = path.join(__dirname, "pantallas");
const TEMAS = ["ARRECIFE", "LILA", "MENTA", "MELOCOTON", "TROPICAL", "SORBETE", "CREPUSCULO", "OLIVAR", "CIELO"];
const AHORA = new Date("2026-12-24T18:42:00").getTime();
const [W, H, MARCO, BARRA] = [390, 812, 12, 44];

// Los botones que se pulsan, en puntos de la pantalla: x, y, ancho y alto
const BOTONES = { mes: [164, 455, 62, 36], ano: [226, 455, 62, 36], nueva: [170, 744, 50, 50], importe: [266, 375, 64, 40], revisar: [20, 746, 350, 54], guardar: [20, 734, 350, 54], total: [40, 164, 208, 38] };
const centro = (n) => { const [x, y, w, h] = BOTONES[n]; return [x + w / 2, y + h / 2]; };

(async () => {
  if (!fs.existsSync(path.join(PLATO, "monera.js"))) throw new Error("Falta la carpeta del plató compilado (estudio/preparar.sh)");
  fs.mkdirSync(SALIDA, { recursive: true });
  execFileSync(process.execPath, [path.join(__dirname, "estudio/datos.mjs"), String(AHORA), path.join(PLATO, "datos.json")]);
  const { url, cerrar } = await servir(PLATO);
  const navegador = await chromium.launch();

  const abrir = async (consulta, viewport, escala) => {
    const pagina = await navegador.newPage({ viewport, deviceScaleFactor: escala, locale: "es-ES" });
    pagina.on("pageerror", (e) => console.error(consulta, e.message));
    await pagina.clock.install({ time: AHORA });
    await pagina.clock.resume();
    await pagina.goto(`${url}/?${consulta}`);
    await pagina.waitForFunction(() => window.listo);
    await pagina.waitForTimeout(1200);
    return pagina;
  };
  const pulsar = async (pagina, ...punto) => { await pagina.mouse.click(...punto); await pagina.mouse.move(5, 5); await pagina.waitForTimeout(1600); };

  const taller = await navegador.newPage({ viewport: { width: W + 2 * MARCO, height: H + 2 * MARCO }, deviceScaleFactor: 3 });
  /** La captura, dentro de un móvil y con la hora arriba. */
  const enmarcar = async (pagina, nombre) => {
    const captura = (await pagina.screenshot()).toString("base64");
    const velo = nombre === "revisa" ? "color:#17130ecc" : "color:#17130e";
    await taller.setContent(`<style>*{box-sizing:border-box}body{margin:0;background:none}main{position:relative;width:${W + 2 * MARCO}px;height:${H + 2 * MARCO}px;padding:${MARCO}px;border-radius:57px;background:#15120f}
      img{display:block;width:${W}px;height:${H}px;border-radius:45px}p{position:absolute;inset:${MARCO}px ${MARCO}px auto;height:${BARRA}px;margin:0;padding:6px 26px 0 30px;display:flex;align-items:center;justify-content:space-between;font:600 15px Roboto,system-ui;${velo}}
      i{position:absolute;left:50%;top:14px;width:20px;height:20px;margin-left:-10px;border-radius:50%;background:#15120f}</style>
      <main><img src="data:image/png;base64,${captura}"><p>18:42<svg width="50" height="16" viewBox="0 0 50 16" fill="currentColor"><path d="M1 14 15 1v13z"/><rect x="24" y="3" width="22" height="11" rx="3.5"/><rect x="47" y="6.5" width="2" height="4" rx="1"/></svg><i></i></p></main>`);
    await taller.locator("main").screenshot({ path: path.join(SALIDA, `${nombre}.png`), omitBackground: true });
  };

  const MOVIL = [{ width: W, height: H }, 3];
  const ARRIBA = `arriba=${BARRA}`;
  let p = await abrir(`p=cartera&${ARRIBA}`, ...MOVIL);
  await enmarcar(p, "cartera-7d");
  await pulsar(p, ...centro("mes")); await enmarcar(p, "cartera-mes");
  await pulsar(p, ...centro("ano")); await enmarcar(p, "cartera-ano");
  await p.close();
  p = await abrir(`p=nueva&${ARRIBA}`, ...MOVIL);
  await enmarcar(p, "nueva");
  await pulsar(p, ...centro("importe")); await enmarcar(p, "nueva-500");
  await pulsar(p, ...centro("revisar")); await enmarcar(p, "revisa");
  await p.close();
  p = await abrir(`p=amigo&${ARRIBA}`, ...MOVIL);
  await enmarcar(p, "amigo");
  await p.close();
  for (const tema of ["VERANO", ...TEMAS]) {
    p = await abrir(`p=cartera&comprada=1&tema=${tema}&${ARRIBA}`, ...MOVIL);
    await pulsar(p, ...centro("ano"));
    await enmarcar(p, tema === "VERANO" ? "cartera-comprada" : `tema-${tema}`);
    await p.close();
  }
  // La ventana de ordenador: apaisada y, para el montaje vertical, cuadrada
  for (const [nombre, width, height] of [["ordenador", 1440, 900], ["ordenador-vertical", 1000, 1000]]) {
    p = await abrir("escritorio=1&comprada=1", { width, height }, 2);
    await pulsar(p, width - 212, 183); await p.screenshot({ path: path.join(SALIDA, `${nombre}-mes.png`) });
    await pulsar(p, width - 130, 183); await p.screenshot({ path: path.join(SALIDA, `${nombre}-ano.png`) });
    await p.close();
  }

  const sitios = Object.fromEntries(Object.entries(BOTONES).map(([n, [x, y, w, h]]) => [n, [(x + MARCO) / (W + 2 * MARCO), (y + MARCO) / (H + 2 * MARCO), w / (W + 2 * MARCO), h / (H + 2 * MARCO)]]));
  fs.writeFileSync(path.join(SALIDA, "pantallas.json"), JSON.stringify({ sitios, temas: TEMAS }, null, 1));
  await navegador.close();
  cerrar();
})();
