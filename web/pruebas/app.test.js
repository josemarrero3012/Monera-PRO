// La web repite los temas y el catálogo de la app: estas pruebas avisan si dejan de coincidir.
import test from "node:test";
import assert from "node:assert/strict";
import { existsSync, readFileSync, readdirSync } from "node:fs";
import vm from "node:vm";
import { CATALOGO } from "../public/js/catalogo.js";
import { resolver } from "../public/js/rutas.js";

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

test("el catálogo es el de FichaCripto.kt y cada moneda tiene su logo", () => {
  const kotlin = leer("../../shared/src/commonMain/kotlin/com/josemanuel/monera/data/FichaCripto.kt");
  const fichas = [...kotlin.matchAll(/^ {4}\w+\("([^"]+)", "([^"]+)", 0x/gm)].map(([, nombre, simbolo]) => ({ nombre, simbolo }));
  assert.deepEqual(CATALOGO.map(({ nombre, simbolo }) => ({ nombre, simbolo })), fichas);
  // Se irán añadiendo más: la página no dice cuántas hay
  assert.doesNotMatch(leer("../public/index.html"), new RegExp(`${fichas.length} cripto`));
  for (const c of CATALOGO) assert.ok(existsSync(publico(`img/cripto/${c.logo}.webp`)), c.logo);
});

test("cada tema tiene su icono, el mismo que en la app", () => {
  const web = leer("../public/js/iconos.js");
  const trazados = [...web.matchAll(/"([Mm][^"]+)"/g)].map(([, d]) => d);
  for (const { id } of temasDeLaWeb()) assert.match(web, new RegExp(`${id}: \\[`), id);
  const app = "../../ui/src/commonMain/kotlin/com/josemanuel/monera/ui/components/IconosTema.kt";
  if (!existsSync(new URL(app, import.meta.url))) return; // llega con su propio pull request
  const kotlin = leer(app);
  for (const d of trazados) assert.ok(kotlin.includes(d), d);
});

test("los ficheros y las secciones que enlaza la portada existen", () => {
  const html = leer("../public/index.html");
  // La app web se copia en app/ al publicar (herramientas/juntar.sh)
  const app = [...html.matchAll(/href="(app\/[^"]*)"/g)].map(([, ruta]) => ruta);
  assert.deepEqual([...new Set(app)].sort(), ["app/", "app/#entrar", "app/#registro"]);
  for (const [, ruta] of html.matchAll(/(?:src|href)="((?!https?:|#|app\/)[^"]+)"/g)) assert.ok(existsSync(publico(ruta)), ruta);
  for (const [, id] of html.matchAll(/href="#([^"]+)"/g)) assert.ok(html.includes(`id="${resolver("#" + id).parte ?? id}"`), id);
});

test("lo que el código busca por su clase en toda la página está una sola vez", () => {
  const html = leer("../public/index.html");
  const clases = [...html.matchAll(/class="([^"]+)"/g)].flatMap(([, lista]) => lista.split(/\s+/));
  for (const fichero of readdirSync(publico("js"))) {
    for (const [, clase] of leer(`../public/js/${fichero}`).matchAll(/document\.querySelector\("\.([\w-]+)"\)/g)) {
      const veces = clases.filter((c) => c === clase).length;
      assert.ok(veces <= 1, `${fichero}: .${clase} está ${veces} veces`);
    }
  }
});
