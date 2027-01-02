// Una Monera de prueba en este ordenador: emuladores de Firebase, precios y personas inventadas. node abrir.mjs
// No usa ninguna cuenta real ni el proyecto de Firebase de verdad. Cada vez que se abre, los datos se crean de nuevo.
import { spawn, spawnSync } from "node:child_process";
import fs from "node:fs";
import http from "node:http";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { AMIGOS } from "./amigos.mjs";
import { servir } from "./precios.mjs";

const AQUI = path.dirname(fileURLToPath(import.meta.url)), RAIZ = path.resolve(AQUI, "../../..");
const APP = process.env.APP ?? path.join(RAIZ, "composeApp/build/dist/wasmJs/productionExecutable");
const WEB = 8765, PRECIOS = 8124;
const salir = m => { console.error(`\n${m}`); process.exit(1); };
// Los emuladores necesitan Java; si no está instalado, sirve el que trae Android Studio
const JBR = ["/Applications", path.join(os.homedir(), "Applications")].map(c => `${c}/Android Studio.app/Contents/jbr/Contents/Home`).find(c => fs.existsSync(c));
const hayJava = () => spawnSync("java", ["-version"]).status === 0;
if (!hayJava() && JBR) { process.env.JAVA_HOME = JBR; process.env.PATH = `${JBR}/bin:${process.env.PATH}`; }
if (!hayJava()) salir("Falta Java: lo necesitan los emuladores de Firebase.");
if (process.argv.includes("--compilar") || !fs.existsSync(path.join(APP, "index.html"))) {
  console.log("Compilando la app web. Tarda unos minutos…");
  if (spawnSync("./gradlew", [":composeApp:wasmJsBrowserDistribution", "-q"], { cwd: RAIZ, stdio: "inherit" }).status !== 0) salir("No se ha podido compilar la app web.");
}

const PERSONAS = [["cien", "Marcos Ferrer", "Más de 100 operaciones, 12 amigos y 2 solicitudes"], ...AMIGOS.map(a => [a.id, `${a.nombre} ${a.apellidos}`, a.quien]),
  ["tres", "Nora Vidal", "Tres operaciones"], ["vacia", "Vera Soto", "Cuenta sin estrenar"], ["roja", "Iván Prieto", "Con pérdidas, sin amigos"], ["falta", "Olga Marín", "Le faltan compras por apuntar"]];

// La app pide los precios a los servicios de verdad: aquí se cambian por los inventados
const DESVIO = `<script>{const a={"https://api.coingecko.com":"/cg","https://api.frankfurter.dev":"/fx","https://coins.llama.fi":"/llama"},f=window.fetch;window.fetch=(q,o)=>{let u=typeof q==="string"?q:q.url??String(q);for(const k in a)if(u.startsWith(k))u="http://127.0.0.1:${PRECIOS}"+a[k]+u.slice(k.length);if(/opentensor\\.ai/.test(u))u="http://127.0.0.1:${PRECIOS}/tao";return f(typeof q==="string"||q instanceof URL?u:u===q.url?q:new Request(u,q),o)}}</script>`;
const PORTADA = `<!doctype html><html lang="es"><meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>Monera de prueba</title>
<style>body{margin:0;background:#fcfaf8;color:#17130e;font:16px/1.45 system-ui,sans-serif}main{max-width:880px;margin:0 auto;padding:48px 24px}h1{font-size:34px;line-height:1.1;margin:0 0 8px}p{margin:0 0 28px;max-width:60ch}ul{list-style:none;margin:0;padding:0;display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:10px}button{width:100%;height:100%;text-align:left;font:inherit;color:inherit;background:#fff;border:0;border-radius:18px;padding:16px 18px;cursor:pointer}li:first-child{grid-column:1/-1}li:first-child button{background:#ffdc6e}button:hover,button:focus-visible{outline:2px solid #17130e}b{display:block;font-size:18px}</style>
<main><h1>Monera de prueba</h1><p>Personas y precios inventados, solo en este ordenador. Elige con quién entrar. Para cambiar de persona, vuelve a esta página.</p><ul>${PERSONAS.map(([id, n, q]) => `<li><button data-id="${id}"><b>${n}</b>${q}</button></li>`).join("")}</ul></main>
<script>
const bd=()=>new Promise((ok,mal)=>{const r=indexedDB.open("firebaseLocalStorageDb",1);r.onupgradeneeded=()=>r.result.createObjectStore("firebaseLocalStorage",{keyPath:"fbase_key"});r.onsuccess=()=>ok(r.result);r.onerror=()=>mal(r.error)});
async function entrar(id){
  const email=id+"@ejemplo.test",r=await(await fetch("http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=demo",{method:"POST",headers:{"content-type":"application/json"},body:JSON.stringify({email,password:"prueba1234",returnSecureToken:true})})).json();
  const ahora=String(Date.now()),value={uid:r.localId,email,emailVerified:true,isAnonymous:false,providerData:[{providerId:"password",uid:email,displayName:null,email,phoneNumber:null,photoURL:null}],stsTokenManager:{refreshToken:r.refreshToken,accessToken:r.idToken,expirationTime:Date.now()+3600000},createdAt:ahora,lastLoginAt:ahora,apiKey:"demo",appName:"[DEFAULT]"};
  const d=await bd(),t=d.transaction("firebaseLocalStorage","readwrite");t.objectStore("firebaseLocalStorage").clear();t.objectStore("firebaseLocalStorage").put({fbase_key:"firebase:authUser:demo:[DEFAULT]",value});
  t.oncomplete=()=>{d.close();location.href="/app/"};
}
document.querySelectorAll("button").forEach(b=>b.addEventListener("click",()=>entrar(b.dataset.id)));
</script></html>`;
const TIPOS = { ".html": "text/html; charset=utf-8", ".js": "text/javascript", ".wasm": "application/wasm", ".json": "application/json", ".css": "text/css", ".svg": "image/svg+xml", ".png": "image/png", ".webp": "image/webp" };
const web = http.createServer((q, r) => {
  const p = decodeURIComponent(new URL(q.url, "http://x").pathname);
  const da = (c, t, s = 200) => { r.writeHead(s, { "content-type": t, "cache-control": "no-store" }); r.end(c); };
  if (p === "/") return da(PORTADA, TIPOS[".html"]);
  if (p === "/app/firebase-config.json") return da(JSON.stringify({ apiKey: "demo", appId: "1:1:web:1", projectId: "demo-monera", emulador: true }), TIPOS[".json"]);
  const f = path.join(APP, p === "/app/" ? "index.html" : p.replace(/^\/app/, ""));
  if (!p.startsWith("/app/") || !f.startsWith(APP) || !fs.existsSync(f) || !fs.statSync(f).isFile()) return da("No está", "text/plain; charset=utf-8", 404);
  if (f.endsWith("index.html")) return da(fs.readFileSync(f, "utf8").replace("<head>", "<head>" + DESVIO), TIPOS[".html"]);
  r.writeHead(200, { "content-type": TIPOS[path.extname(f)] ?? "application/octet-stream", "cache-control": "no-store" }); fs.createReadStream(f).pipe(r);
});

const carpeta = fs.mkdtempSync(path.join(os.tmpdir(), "monera-prueba-"));
fs.copyFileSync(path.join(RAIZ, "firestore.rules"), path.join(carpeta, "firestore.rules"));
fs.writeFileSync(path.join(carpeta, "firebase.json"), JSON.stringify({ firestore: { rules: "firestore.rules" }, emulators: { auth: { port: 9099, host: "127.0.0.1" }, firestore: { port: 8080, host: "127.0.0.1" }, ui: { enabled: false }, singleProjectMode: false } }));
const [orden, previos] = spawnSync("firebase", ["--version"]).status === 0 ? ["firebase", []] : ["npx", ["-y", "firebase-tools"]];
console.log("Abriendo los emuladores de Firebase…");
const emuladores = spawn(orden, [...previos, "emulators:start", "--project", "demo-monera", "--only", "auth,firestore"], { cwd: carpeta, stdio: ["ignore", "pipe", "inherit"], detached: true });
// La CLI abre otros procesos (npx, Java): se cierra el grupo entero para que no quede ninguno
const cerrar = () => { try { process.kill(-emuladores.pid, "SIGINT"); } catch { /* Ya estaba cerrado */ } };
let registro = ""; emuladores.stdout.on("data", x => { registro += x; });
emuladores.on("exit", c => { fs.rmSync(carpeta, { recursive: true, force: true }); if (c) console.error(registro.slice(-1500)); process.exit(c ?? 0); });
for (const s of ["SIGINT", "SIGTERM", "SIGHUP"]) process.on(s, cerrar);
const vivo = u => fetch(u).then(() => true, () => false);
while (!registro.includes("All emulators ready") || !(await vivo("http://127.0.0.1:8080")) || !(await vivo("http://127.0.0.1:9099"))) await new Promise(x => setTimeout(x, 500));
servir(PRECIOS);
console.log("Creando las personas inventadas…");
if (spawnSync(process.execPath, [path.join(AQUI, "sembrar.mjs")], { stdio: "inherit" }).status !== 0) { cerrar(); salir("No se han podido crear los datos."); }
web.listen(WEB, "127.0.0.1", () => {
  const url = `http://localhost:${WEB}/`;
  console.log(`\nMonera de prueba en ${url}\nPara cerrarla, pulsa Control + C en esta ventana.`);
  if (process.platform === "darwin" && !process.env.SIN_ABRIR) spawn("open", [url]);
});
