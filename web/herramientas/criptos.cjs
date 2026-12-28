/*
 * Los símbolos de las criptomonedas de la portada, en blanco sobre negro y en una sola imagen de 4 × 3 casillas:
 * js/criptos.js los usa como relieve de cada moneda. Salen de cryptocurrency-icons (CC0).
 *   npm pack cryptocurrency-icons && tar xzf cryptocurrency-icons-*.tgz
 *   node herramientas/criptos.cjs package/svg/color
 */
const fs = require("fs");
const path = require("path");
const { chromium } = require("playwright");

const ORDEN = ["btc", "eth", "sol", "xrp", "bnb", "ada", "doge", "link", "avax", "ltc", "usdt", "trx"]; // el mismo que en js/criptos.js
const LADO = 384;
const carpeta = path.resolve(process.argv[2]);

(async () => {
  const navegador = await chromium.launch();
  const pagina = await navegador.newPage({ viewport: { width: LADO * 4, height: LADO * 3 } });
  const dibujos = ORDEN.map((s) => fs.readFileSync(path.join(carpeta, `${s}.svg`), "utf8").replace(/<circle[^>]*r="16"[^>]*\/>/, ""));
  await pagina.setContent(`<style>body{margin:0;background:#000;display:grid;grid-template-columns:repeat(4,${LADO}px)}svg{display:block;width:${LADO}px;height:${LADO}px}</style>${dibujos.join("")}`);
  const png = (await pagina.screenshot()).toString("base64");
  const webp = await pagina.evaluate(async (datos) => {
    const imagen = new Image();
    imagen.src = `data:image/png;base64,${datos}`;
    await imagen.decode();
    const lienzo = Object.assign(document.createElement("canvas"), { width: imagen.width, height: imagen.height });
    lienzo.getContext("2d").drawImage(imagen, 0, 0);
    return lienzo.toDataURL("image/webp", 0.9).split(",")[1];
  }, png);
  fs.writeFileSync(path.join(__dirname, "../public/img/criptos.webp"), Buffer.from(webp, "base64"));
  await navegador.close();
})();
