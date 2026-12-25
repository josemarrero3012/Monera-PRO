// La web repite los temas y el catálogo de la app: estas pruebas avisan si dejan de coincidir.
import test from "node:test";
import assert from "node:assert/strict";
import { existsSync, readFileSync } from "node:fs";
import vm from "node:vm";
import { CATALOGO } from "../public/js/catalogo.js";

const leer = (ruta) => readFileSync(new URL(ruta, import.meta.url), "utf8");
const publico = (ruta) => new URL(`../public/${ruta}`, import.meta.url);

function temasDeLaWeb() {
  const estilo = { setProperty() {} };
  const contexto = { document: { documentElement: { style: estilo }, querySelector: () => null }, window: {} };
  vm.runInNewContext(leer("../public/js/temas.js"), contexto);
  return JSON.parse(JSON.stringify(contexto.window.moneraTemas.TEMAS));
}

test("los temas son los de Temas.kt", () => {
  const kotlin = leer("../../ui/src/commonMain/kotlin/com/josemanuel/monera/ui/theme/Temas.kt");
  const tonos = Object.fromEntries([...kotlin.matchAll(/val (\w+) = Tono\("[^"]+", (.+)\)/g)]
    .map(([, nombre, colores]) => [nombre, [...colores.matchAll(/0xFF(\w{6})/g)].map((c) => `#${c[1]}`)]));
  const temas = [...kotlin.matchAll(/^ {4}([A-Z]+)\("([^"]+)", Tonos\.(\w+)(?:, Tonos\.(\w+))?/gm)]
    .map(([, id, nombre, a, b]) => ({ id, nombre, a: tonos[a], b: tonos[b ?? a], duo: Boolean(b) }));
  assert.equal(temas.length, 18);
  assert.deepEqual(temasDeLaWeb().map((t) => ({ id: t.id, nombre: t.nombre, a: t.a, b: t.b, duo: Boolean(t.segundo) })), temas);
});

test("cada tema tiene su icono", async () => {
  const { ICONOS } = await import("../public/js/iconos-temas.js");
  assert.deepEqual(Object.keys(ICONOS), temasDeLaWeb().map((t) => t.id));
  for (const [id, capas] of Object.entries(ICONOS)) for (const [papel, grosor, d] of capas) {
    assert.match(papel, /^[aAlbBm]$/, id);
    assert.ok(grosor >= 0 && /^M[\d. ACLHSVZM-]+$/.test(d), `${id}: ${d}`);
  }
});

const DE_LA_APP = new URL("../../ui/src/commonMain/kotlin/com/josemanuel/monera/ui/theme/IconosTemas.kt", import.meta.url);
test("los iconos de los temas son los de la app", { skip: !existsSync(DE_LA_APP) && "la app todavía no los lleva" }, async () => {
  const { ICONOS } = await import("../public/js/iconos-temas.js");
  const kotlin = readFileSync(DE_LA_APP, "utf8");
  const app = [...kotlin.matchAll(/TemaMonera\.([A-Z]+) to listOf\(([\s\S]*?)\n {4}\)/g)]
    .map(([, id, capas]) => [id, [...capas.matchAll(/Capa\('(\w)', ([\d.]+)f, "([^"]+)"\)/g)].map(([, papel, grosor, d]) => [papel, Number(grosor), d])]);
  assert.deepEqual(Object.fromEntries(app), ICONOS);
});

test("el catálogo es el de FichaCripto.kt y cada moneda tiene su logo", () => {
  const kotlin = leer("../../shared/src/commonMain/kotlin/com/josemanuel/monera/data/FichaCripto.kt");
  const fichas = [...kotlin.matchAll(/^ {4}\w+\("([^"]+)", "([^"]+)", 0x/gm)].map(([, nombre, simbolo]) => ({ nombre, simbolo }));
  assert.deepEqual(CATALOGO.map(({ nombre, simbolo }) => ({ nombre, simbolo })), fichas);
  // El catálogo crece: ni la portada ni el buscador dicen cuántas hay
  for (const f of ["index.html", "js/ventanas.js"]) assert.doesNotMatch(leer(`../public/${f}`), new RegExp(`\\b${fichas.length}\\b`), f);
  for (const c of CATALOGO) assert.ok(existsSync(publico(`img/cripto/${c.logo}.webp`)), c.logo);
});

test("los ficheros y las secciones que enlaza la portada existen", () => {
  const html = leer("../public/index.html");
  // La app web se copia en app/ al publicar (herramientas/juntar.sh)
  const app = [...html.matchAll(/href="(app\/[^"]*)"/g)].map(([, ruta]) => ruta);
  assert.deepEqual([...new Set(app)].sort(), ["app/", "app/#entrar", "app/#registro"]);
  for (const [, ruta] of html.matchAll(/(?:src|href)="((?!https?:|#|app\/)[^"]+)"/g)) assert.ok(existsSync(publico(ruta)), ruta);
  for (const [, id] of html.matchAll(/href="#([^"]+)"/g)) assert.ok(html.includes(`id="${id}"`), id);
});
