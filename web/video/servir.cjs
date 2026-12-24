// Sirve la carpeta web/ en este equipo mientras se hacen las pantallas o se rueda el vídeo.
const { createServer } = require("node:http");
const fs = require("node:fs");
const path = require("node:path");

const TIPOS = { ".html": "text/html", ".js": "text/javascript", ".css": "text/css", ".json": "application/json", ".svg": "image/svg+xml", ".png": "image/png", ".webp": "image/webp", ".jpg": "image/jpeg", ".woff2": "font/woff2", ".mp4": "video/mp4", ".wasm": "application/wasm" };

module.exports = async (carpeta = path.join(__dirname, "..")) => {
  const servidor = createServer((peticion, respuesta) => {
    let fichero = path.join(carpeta, path.normalize(decodeURIComponent(new URL(peticion.url, "http://x").pathname)));
    if (fichero.endsWith(path.sep)) fichero += "index.html";
    if (!fs.existsSync(fichero)) { respuesta.writeHead(404).end(); return; }
    respuesta.writeHead(200, { "Content-Type": TIPOS[path.extname(fichero)] ?? "application/octet-stream" });
    fs.createReadStream(fichero).pipe(respuesta);
  });
  await new Promise((listo) => servidor.listen(0, "127.0.0.1", listo));
  return { url: `http://127.0.0.1:${servidor.address().port}`, cerrar: () => { servidor.closeAllConnections(); servidor.close(); } };
};
