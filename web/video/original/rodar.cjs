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
  const { chromium } = require("playwright");
  fs.mkdirSync(CUADROS, { recursive: true });
  const { url, cerrar } = await servir();
  const navegador = await chromium.launch({ args: ["--use-gl=angle", "--use-angle=swiftshader", "--enable-unsafe-swiftshader"] });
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

function montar() {
  fs.mkdirSync(SALIDA, { recursive: true });
  const entrada = ["-y", "-loglevel", "error", "-framerate", String(FPS), "-i", path.join(CUADROS, "%04d.jpg")];
  // Los JPEG vienen en rango completo y BT.601; sin convertirlos, el amarillo del vídeo no sería el de la página
  const color = "scale=in_color_matrix=bt601:in_range=pc:out_color_matrix=bt709:out_range=tv,format=yuv420p";
  const marcas = ["-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc", "bt709", "-color_range", "tv", "-an"];
  const ffmpeg = (...resto) => execFileSync("ffmpeg", [...entrada, ...resto], { stdio: "inherit" });
  const nombre = VERTICAL ? "moneda-vertical" : "moneda";
  ffmpeg("-vf", color, "-c:v", "libx264", "-preset", "slow", "-crf", VERTICAL ? "24" : "22", "-profile:v", "high", ...marcas, "-movflags", "+faststart", path.join(SALIDA, `${nombre}.mp4`));
  ffmpeg("-frames:v", "1", "-q:v", "3", path.join(SALIDA, `${nombre}.jpg`));
}

if (orden === "montar") montar();
else if (orden === "prueba") rodar(datos.map((t) => [`prueba-${t}`, Number(t)]));
else if (orden === "cuadros") {
  const [desde, hasta] = datos.map(Number);
  rodar(Array.from({ length: hasta - desde }, (_, i) => [String(desde + i).padStart(4, "0"), (desde + i) / FPS]));
} else console.error("Uso: node video/rodar.cjs [vertical] prueba <segundos…> | cuadros <desde> <hasta> | montar");
