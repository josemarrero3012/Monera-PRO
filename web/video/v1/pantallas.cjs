/*
 * Saca de la propia web las pantallas que salen en el vídeo, para que sean las de verdad y siempre con datos inventados.
 * Uso, desde web/: node video/pantallas.cjs. Las deja en video/pantallas, con pantallas.json, que dice dónde está cada botón.
 */
const fs = require("node:fs");
const path = require("node:path");
const { chromium } = require("playwright");
const servir = require("./servir.cjs");

const SALIDA = path.join(__dirname, "pantallas");
const TEMAS = ["ARRECIFE", "LILA", "MENTA", "MELOCOTON", "TROPICAL", "SORBETE", "CREPUSCULO", "OLIVAR", "CIELO"];

(async () => {
  fs.mkdirSync(SALIDA, { recursive: true });
  const { url, cerrar } = await servir();
  const navegador = await chromium.launch();
  const pagina = await navegador.newPage({ viewport: { width: 1440, height: 1000 }, deviceScaleFactor: 3, reducedMotion: "reduce" });
  await pagina.goto(`${url}/public/`);
  await pagina.evaluate(() => document.fonts.ready);
  // Solo se ve el móvil elegido, entero y sin sombra, sobre nada
  await pagina.addStyleTag({ content: `
    html, body { background: none !important; }
    body * { visibility: hidden !important; animation: none !important; transition: none !important; }
    .sola, .sola * { visibility: visible !important; }
    .sola [hidden], .sola [hidden] * { visibility: hidden !important; }
    .movil.sola { position: fixed !important; inset: 0 auto auto 0 !important; margin: 0 !important; translate: none !important; box-shadow: none !important; z-index: 99 !important; height: 45.5rem !important; border-bottom: .625rem solid #15120f !important; border-radius: 3.125rem !important; }
    :has(> .movil.sola), :has(.movil.sola) { transform: none !important; contain: none !important; overflow: visible !important; isolation: auto !important; }
    .con-hoja .pantalla { filter: none !important; }
    .sin-hoja .hoja { display: none !important; }` });
  const sola = (selector) => pagina.evaluate((s) => {
    document.querySelectorAll(".sola").forEach((e) => e.classList.remove("sola"));
    document.querySelector(s).classList.add("sola");
  }, selector);
  const foto = async (selector, nombre) => { await pagina.waitForTimeout(150); await pagina.locator(selector).screenshot({ path: path.join(SALIDA, `${nombre}.png`), omitBackground: true }); };
  const pulsar = (selector) => pagina.evaluate((s) => document.querySelector(s).click(), selector);
  /** Dónde cae un botón dentro del móvil, de 0 a 1. */
  const sitio = (movil, selector) => pagina.evaluate(([m, s]) => {
    const [a, b] = [m, s].map((q) => document.querySelector(q).getBoundingClientRect());
    return [(b.left - a.left) / a.width, (b.top - a.top) / a.height, b.width / a.width, b.height / a.height];
  }, [movil, selector]);

  const sitios = {};
  await sola("#cartera");
  for (const [i, nombre] of ["24h", "7d", "mes", "ano"].entries()) {
    sitios[nombre] = await sitio("#cartera", `#cartera .periodos button:nth-child(${i + 1})`);
    await pulsar(`#cartera .periodos button:nth-child(${i + 1})`);
    await foto("#cartera", `cartera-${nombre}`);
  }
  sitios.nueva = await sitio("#cartera", "#cartera .nueva");
  sitios.total = await sitio("#cartera", "#cartera .total");
  for (const tema of TEMAS) {
    await pagina.evaluate((t) => window.moneraTemas.elegir(t), tema);
    await foto("#cartera", `tema-${tema}`);
  }
  await pagina.evaluate(() => window.moneraTemas.elegir("VERANO"));
  await pulsar("#cartera .nueva");
  await pagina.waitForTimeout(300);
  sitios.hoja = await sitio("#cartera", "#compra");
  sitios.guardar = await sitio("#cartera", "#compra .guardar");
  await pagina.evaluate(() => document.activeElement?.blur());
  await foto("#compra", "hoja");
  await pulsar("#compra .guardar");
  await pagina.waitForTimeout(900);
  await pagina.evaluate(() => document.activeElement?.blur());
  await foto("#cartera", "cartera-comprada");
  await sola("#perfil");
  await foto("#perfil", "perfil");
  fs.writeFileSync(path.join(SALIDA, "pantallas.json"), JSON.stringify({ sitios, temas: TEMAS }, null, 1));
  await navegador.close();
  cerrar();
})();
