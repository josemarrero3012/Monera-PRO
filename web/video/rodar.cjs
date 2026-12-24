/*
 * Rueda el vídeo de la web: abre escena.html, avanza el reloj a mano y guarda cada cuadro. Ver guion.md.
 * Uso, desde web/: node video/rodar.cjs prueba 1.5 6.2 | cuadros 0 720 | montar
 * Con «vertical» delante, el montaje para el móvil.
 */
const { execFileSync } = require("node:child_process");
const fs = require("node:fs");
const path = require("node:path");
const servir = require("./servir.cjs");

const FPS = 60;
const AQUI = __dirname;
const argumentos = process.argv.slice(2);
const VERTICAL = argumentos[0] === "vertical";
const [orden, ...datos] = argumentos.slice(VERTICAL ? 1 : 0);
const CUADROS = path.join(AQUI, "cuadros", VERTICAL ? "vertical" : "horizontal");
const SALIDA = path.join(AQUI, "../public/video");

async function rodar(tomas) {
  const { chromium } = require("./navegador.cjs");
  fs.mkdirSync(CUADROS, { recursive: true });
  const { url, cerrar } = await servir();
  const navegador = await chromium.launch();
  const pagina = await navegador.newPage();
  pagina.on("pageerror", (e) => console.error(e.message));
  pagina.on("console", (m) => { if (!m.text().includes("GL Driver Message")) console.error(m.text()); });
  await pagina.goto(`${url}/video/escena.html${VERTICAL ? "?vertical" : ""}`);
  await pagina.waitForFunction(() => window.cuadro);
  for (const [nombre, t] of tomas) {
    const imagen = await pagina.evaluate((s) => window.cuadro(s), t);
    fs.writeFileSync(path.join(CUADROS, `${nombre}.jpg`), Buffer.from(imagen.split(",")[1], "base64"));
  }
  await navegador.close();
  cerrar();
}

/** Con el codificador del Mac: HEVC, que es el que se ve casi siempre, y H.264 para los navegadores que no lo leen. */
function montar() {
  const total = String(fs.readdirSync(CUADROS).filter((f) => /^\d{4}\.jpg$/.test(f)).length);
  const nombre = VERTICAL ? "moneda-vertical" : "moneda";
  const bits = VERTICAL ? "980000" : "1500000";
  for (const [final, codec] of [["-hevc.mp4", "hevc"], [".mp4", "h264-lento"]]) {
    execFileSync("swift", [path.join(AQUI, "montar.swift"), CUADROS, path.join(SALIDA, nombre + final), total, bits, codec], { stdio: "inherit" });
  }
  execFileSync("sips", ["-s", "format", "jpeg", "-s", "formatOptions", "88", path.join(CUADROS, "0000.jpg"), "--out", path.join(SALIDA, `${nombre}.jpg`)], { stdio: "ignore" });
}

if (orden === "montar") montar();
else if (orden === "prueba") rodar(datos.map((t) => [`prueba-${t}`, Number(t)]));
else if (orden === "cuadros") {
  const [desde, hasta] = datos.map(Number);
  rodar(Array.from({ length: hasta - desde }, (_, i) => [String(desde + i).padStart(4, "0"), (desde + i) / FPS]));
} else console.error("Uso: node video/rodar.cjs [vertical] prueba <segundos…> | cuadros <desde> <hasta> | montar");
