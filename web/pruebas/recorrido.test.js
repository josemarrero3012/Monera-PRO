import test from "node:test";
import assert from "node:assert/strict";
import { existsSync, readFileSync } from "node:fs";
import { CATALOGO } from "../public/js/catalogo.js";
import { MONEDAS } from "../public/js/datos.js";
import { capitulos, resolver, rutas } from "../public/js/rutas.js";
import { piezas } from "../public/js/pila.js";

const leer = ruta => readFileSync(new URL(ruta, import.meta.url));
const pagina = leer("../public/index.html").toString();
const ui = "../../ui/src/commonMain/";

test("cada enlace de navegación abre una vista y cada paso tiene salida", () => {
  for (const [, hash] of pagina.matchAll(/<a [^>]*href="(#[^"]+)"/g)) {
    if (!["#contenido", "#inicio"].includes(hash) && !resolver(hash).parte) assert.notEqual(resolver(hash).vista, "inicio", hash);
  }
  for (const [id, [, siguiente]] of Object.entries(rutas)) {
    assert.equal(resolver("#" + id).vista, id);
    assert.ok(pagina.includes('id="' + id + '"'), id);
    assert.ok(Object.hasOwn(rutas, siguiente), id);
  }
  assert.deepEqual(resolver("#que-es"), { vista: "inicio", parte: "contado" });
  assert.deepEqual(resolver("#sobre-mi"), { vista: "inicio", parte: "sobre-mi" });
  assert.equal(resolver("#dentro").vista, "cartera");
  assert.equal(resolver("#perfil").vista, "amigos");
  assert.equal(resolver("#movil-avisos").vista, "avisos");
});

test("el catálogo, los detalles y las hojas se pueden abrir por su enlace", () => {
  for (const c of CATALOGO) {
    const foco = "cripto-" + c.logo;
    assert.deepEqual(resolver("#" + foco), { vista: "monedas", foco });
  }
  for (const moneda of Object.keys(MONEDAS)) {
    assert.deepEqual(resolver("#cripto/" + moneda), { vista: "cripto", moneda });
    assert.deepEqual(resolver("#alerta/" + moneda), { vista: "avisos", hoja: "alerta", moneda });
    assert.deepEqual(resolver("#compra/" + moneda), { vista: "apuntar", moneda });
  }
  assert.equal(resolver("#desglose").hoja, "desglose");
  for (const hash of ["", "#constructor", "#cripto/__proto__", "#alerta/%", "#cripto-bitcoin/1", "#compra/bitcoin/extra"]) {
    assert.equal(resolver(hash).vista, "inicio", hash);
  }
});

test("las pestañas conservan los nombres y el orden de BarraMonera", () => {
  const app = leer(ui + "kotlin/com/josemanuel/monera/ui/components/BarraMonera.kt").toString();
  const nombres = [...app.matchAll(/[A-Z]+\("([^"]+)", IconosMonera\./g)].map(m => m[1]);
  const barra = pagina.match(/<nav class="barra-app"[^>]*>([\s\S]*?)<\/nav>/)[1];
  assert.equal(nombres.length, 4);
  assert.deepEqual([...barra.matchAll(/<\/svg>([^<]+)<\/a>/g)].map(m => m[1]), nombres);
  assert.match(barra, /Operaciones<\/a>\s*<button[^>]+aria-label="Nueva operación"/);
});

test("las piezas de la cartera usan las dos caras de la app y distinguen beneficio y pérdida", () => {
  for (const nombre of ["moneda_lisa.webp", "moneda_ganada.webp"]) {
    assert.deepEqual(leer("../public/img/pila/" + nombre), leer(ui + "composeResources/drawable/" + nombre));
  }
  assert.deepEqual(piezas(0, 0), []);
  const ganancia = piezas(750, 250, 10);
  assert.equal(ganancia.at(-1).altura, 10);
  assert.equal(ganancia.filter(p => !p.naranja).at(-1).altura, 7.5);
  const perdida = piezas(1000, -250, 10);
  assert.ok(perdida.every(p => !p.naranja));
  assert.equal(perdida.at(-1).altura, 7.5);
});

test("la portada conserva sus accesos y el vídeo queda en una plantilla hasta entrar", () => {
  assert.ok(pagina.includes("<h1><span>Lo que aportas</span> <span>y lo que ganas</span></h1>"));
  assert.match(pagina, /href="app\/#registro">Comienza ya/);
  assert.match(pagina, /href="app\/#entrar">Inicia sesión/);
  assert.match(pagina, /href="#cartera">Pruébala sin cuenta/);
  const pelicula = pagina.match(/<template id="pelicula">([\s\S]*?)<\/template>/)[1];
  assert.equal((pelicula.match(/img\/vuelo\//g) || []).length, 6);
});

test("la portada prefiere el vídeo de más detalle y siempre tiene uno que cualquier navegador entiende", () => {
  const fuentes = [...pagina.matchAll(/<source src="([^"]+)" type=(?:"([^"]+)"|'([^']+)')( media=)?/g)]
    .map(([, src, simple, conCodec, media]) => ({ src, tipo: simple ?? conCodec, vertical: Boolean(media) }));
  assert.deepEqual(fuentes.map(f => f.vertical), [true, true, false, false]);
  for (const [fina, corriente] of [fuentes.slice(0, 2), fuentes.slice(2)]) {
    assert.match(fina.tipo, /codecs="hvc1/);
    assert.equal(corriente.tipo, "video/mp4");
  }
  for (const { src } of fuentes) assert.ok(existsSync(new URL("../public/" + src, import.meta.url)), src);
});

test("el vídeo empieza en silencio y ofrece activar el sonido", () => {
  assert.match(pagina, /<video muted loop playsinline/);
  assert.match(pagina, /<button class="sonido" type="button">[\s\S]*?<span>Activar sonido<\/span>/);
});

test("los trece capítulos salen una vez y las escenas se explican con palabras", () => {
  assert.equal(capitulos.length, 13);
  assert.equal(new Set(capitulos).size, 13);
  // Las cuatro escenas que se narran solas dicen cada paso con palabras, y cada paso se puede volver a ver
  const listas = [...pagina.matchAll(/<ol class="pasos[^"]*">([\s\S]*?)<\/ol>/g)].map(m => m[1].match(/<button type="button">[^<]+/g).length);
  assert.deepEqual(listas, [3, 4, 4, 3]);
});

test("el globo de «En el ordenador» dice lo mismo que el de la app en sus capturas", async () => {
  const { operacionesDeEjemplo, valorEn } = await import("../public/js/datos.js");
  const [, ahora] = leer("../public/js/ordenador.js").toString().match(/AHORA = Date\.parse\("([^"]+)"\)/);
  const compras = operacionesDeEjemplo(Date.parse(ahora));
  // Leídos en la app: el 27 de abril, el 21 de octubre y el día de la captura
  for (const [dia, valor] of [["2026-04-27", 1337.59], ["2026-10-21", 2960.63], ["2026-12-26", 3724.38]]) {
    assert.equal(Number(valorEn(compras, Date.parse(`${dia}T09:41:00+01:00`), Date.parse(ahora)).toFixed(2)), valor);
  }
});
