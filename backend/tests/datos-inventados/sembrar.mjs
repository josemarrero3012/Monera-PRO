// Cuentas inventadas en los emuladores locales (proyecto demo-monera). node sembrar.mjs
import { precio } from "./precios.mjs";
const D = 86400000, P = "demo-monera", AU = "http://127.0.0.1:9099", FS = "http://127.0.0.1:8080", CL = "prueba1234", N = Date.now();
async function api(u, m, b) { const r = await fetch(u, { method: m, headers: { "content-type": "application/json", authorization: "Bearer owner" }, body: b && JSON.stringify(b) }); if (!r.ok) throw Error(u + " " + await r.text()); return r.json().catch(() => ({})); }
const R = n => ({ real: n });
const v = x => typeof x === "string" ? { stringValue: x } : typeof x === "boolean" ? { booleanValue: x } : typeof x === "number" ? { integerValue: String(Math.round(x)) } : x instanceof Date ? { timestampValue: x.toISOString() } : Array.isArray(x) ? { arrayValue: { values: x.map(v) } } : "real" in x ? { doubleValue: x.real } : { mapValue: { fields: f(x) } };
const f = o => Object.fromEntries(Object.entries(o).map(([k, x]) => [k, v(x)]));
const pon = (r, d) => api(`${FS}/v1/projects/${P}/databases/(default)/documents/${r}`, "PATCH", { fields: f(d) });
async function persona(correo, perfil, exp = "intermedio") {
  const { localId: id } = await api(`${AU}/identitytoolkit.googleapis.com/v1/accounts:signUp?key=x`, "POST", { email: correo, password: CL });
  await api(`${AU}/identitytoolkit.googleapis.com/v1/projects/${P}/accounts:update`, "POST", { localId: id, emailVerified: true });
  if (perfil) { await pon(`usuarios/${id}`, perfil); await pon(`nombresUsuario/${perfil.usuario}`, { uid: id }); await pon(`usuarios/${id}/privado/perfil`, { moneda: "EUR", experiencia: exp, objetivo: "ahorro" }); }
  return id;
}
const ID = { BITCOIN: "bitcoin", ETHEREUM: "ethereum", SOLANA: "solana", CHAINLINK: "chainlink", BITTENSOR: "bittensor", DOGECOIN: "dogecoin", CARDANO: "cardano", XRP: "ripple", AVALANCHE: "avalanche-2", SUI: "sui", HEDERA: "hedera-hashgraph", POLKADOT: "polkadot", SHIBA_INU: "shiba-inu", USD_COIN: "usd-coin" };
let n = 0; const cuenta = {};
const hace = d => { const x = new Date(N - d * D); x.setUTCHours(10, (d * 7) % 60, 0, 0); return x.getTime(); };
/** Una operación hace [d] días: importe en euros (o unidades, si [uds]) al precio inventado de ese día. */
async function op(u, c, d, tipo, importe, { com = 0, nota = "", uds, precioU, ...extra } = {}) {
  const t = hace(d), p = precioU ?? +precio(ID[c], t).toPrecision(7), unidades = uds ?? +(importe / p).toFixed(8), eur = +(unidades * p).toFixed(2);
  cuenta[u] = (cuenta[u] ?? 0) + 1;
  return pon(`usuarios/${u}/operaciones/op${String(++n).padStart(18, "0")}`, { nombreCriptomoneda: c, importeEuros: R(eur), precioUnidad: R(p), fecha: t, esVenta: tipo === "V", totalUnidades: R(unidades), esSaldoInicial: tipo === "I", precioMedioConocido: true, comisionEuros: R(com), nota, revision: 1, creada: t + n, version: 2, ...extra });
}
await api(`${AU}/emulator/v1/projects/${P}/accounts`, "DELETE"); await api(`${FS}/emulator/v1/projects/${P}/databases/(default)/documents`, "DELETE");
const quien = {};
// 0 operaciones
quien.vacia = await persona("vacia@ejemplo.test", { nombre: "Vera", apellidos: "Soto", usuario: "vera_soto", avatar: "buho", avatarColor: "violeta", avatarFondo: "sol" }, "principiante");
// 3 operaciones
const t = quien.tres = await persona("tres@ejemplo.test", { nombre: "Nora", apellidos: "Vidal", usuario: "nora_vidal", avatar: "zorro", avatarColor: "naranja", avatarFondo: "cielo" }, "principiante");
await op(t, "BITCOIN", 118, "C", 400, { com: 2, nota: "Primera compra, en Bit2Me" }); await op(t, "ETHEREUM", 64, "C", 250, { com: 1.25 }); await op(t, "SOLANA", 12, "C", 150, { com: .75 });
// Más de 100: tres años de compras, ventas, un saldo inicial, staking, alertas y amigos
const g = quien.cien = await persona("cien@ejemplo.test", { nombre: "Marcos", apellidos: "Ferrer", usuario: "marcos_ferrer", avatar: "toro", avatarColor: "rojo", avatarFondo: "cielo" });
await op(g, "BITCOIN", 1090, "I", 0, { uds: .05, precioU: 24500 });
const tarea = [];
for (let i = 0; i < 72; i++) { const d = 1060 - i * 14.6; tarea.push(() => op(g, "BITCOIN", Math.round(d), "C", [50, 50, 75, 60][i % 4], { com: .75 })); }
for (let i = 0; i < 24; i++) tarea.push(() => op(g, "ETHEREUM", Math.round(980 - i * 40), "C", i % 5 ? 80 : 200, { com: .9 }));
for (const [c, d, e, nota] of [["SOLANA", 900, 300, "La uso para probar aplicaciones"], ["SOLANA", 610, 250, ""], ["CHAINLINK", 700, 200, "Me interesa el proyecto, a largo plazo"], ["CHAINLINK", 520, 150, ""], ["CARDANO", 735, 400, "Me la recomendó un compañero"], ["CARDANO", 700, 250, ""], ["DOGECOIN", 742, 180, "Capricho, no repetir"], ["BITTENSOR", 420, 500, "Quiero probar las subnets"], ["BITTENSOR", 260, 300, ""], ["AVALANCHE", 720, 220, ""], ["XRP", 480, 200, ""], ["SUI", 330, 150, ""]]) tarea.push(() => op(g, c, d, "C", e, { com: +(e * .005).toFixed(2), nota }));
for (const [c, d, e, nota] of [["BITCOIN", 690, 900, "Para la matrícula"], ["SOLANA", 400, 350, ""], ["DOGECOIN", 250, 110, "Cerrada con pérdidas"], ["ETHEREUM", 180, 600, ""], ["AVALANCHE", 150, 60, ""]]) tarea.push(() => op(g, c, d, "V", e, { com: +(e * .005).toFixed(2), nota }));
for (const x of tarea) await x();
await op(g, "BITCOIN", 3, "C", 100, { com: .75 }); await op(g, "ETHEREUM", 1, "C", 80, { com: .4 });
await pon(`usuarios/${g}/staking/st1`, { tipo: "NORMAL", cripto: "ETHEREUM", cantidad: R(.4), plataforma: "Kraken", fechaInicio: hace(170), salidaCartera: R(.4), devueltoACartera: false });
await pon(`usuarios/${g}/staking/st2`, { tipo: "SUBNET", netuid: 51, nombreSubnet: "lium", idCoinGecko: "celium", cantidad: R(24), plataforma: "Nova", fechaInicio: hace(240), salidaCartera: R(1.1), taoAportados: R(1.1), devueltoACartera: false });
const al = (id, d) => pon(`usuarios/${g}/alertas/${id}`, { estado: "ACTIVA", creada: N - 5 * D, ...d });
await al("alerta1", { tipo: "PRECIO", direccion: "ARRIBA", umbral: "85000", umbralNum: R(85000), unaVez: true, nombre: "Bitcoin", moneda: "bitcoin", cripto: "BITCOIN" });
await al("alerta2", { tipo: "VARIACION", direccion: "ABAJO", umbral: "2376", umbralNum: R(2376), unaVez: false, nombre: "Ethereum", moneda: "ethereum", cripto: "ETHEREUM", porcentaje: "10", precioReferencia: "2640" });
// En pérdidas
const r = quien.roja = await persona("roja@ejemplo.test", { nombre: "Iván", apellidos: "Prieto", usuario: "ivan_prieto", avatar: "gato", avatarColor: "azul", avatarFondo: "menta" });
for (const [c, d, e, k] of [["SOLANA", 735, 900, "C"], ["CARDANO", 730, 700, "C"], ["ETHEREUM", 725, 1200, "C"], ["CHAINLINK", 715, 500, "C"], ["DOGECOIN", 700, 300, "C"], ["BITCOIN", 420, 600, "C"], ["CARDANO", 300, 150, "V"], ["ETHEREUM", 90, 300, "C"], ["SOLANA", 20, 200, "C"]]) await op(r, c, d, k, e, { com: +(e * .005).toFixed(2) });
// Un solo activo y una venta sin compra anterior
const s = quien.falta = await persona("falta@ejemplo.test", { nombre: "Olga", apellidos: "Marín", usuario: "olga_marin", avatar: "buho", avatarColor: "verde", avatarFondo: "sol" });
await op(s, "BITCOIN", 200, "C", 500, { com: 2 }); await op(s, "ETHEREUM", 90, "V", 400, { com: 2 }); await op(s, "CHAINLINK", 60, "I", 0, { uds: 20, precioU: 0, precioMedioConocido: false, importeEuros: R(0) });
// Amigas de Marcos
const l = await persona("lucia@ejemplo.test", { nombre: "Lucía", apellidos: "Ramos", usuario: "lucia_ramos", avatar: "buho", avatarColor: "violeta", avatarFondo: "sol" });
const e = await persona("elena@ejemplo.test", { nombre: "Elena", apellidos: "Gil", usuario: "elena_gil", avatar: "zorro", avatarColor: "verde", avatarFondo: "cielo" });
const p = await persona("pablo@ejemplo.test", { nombre: "Pablo", apellidos: "Ruiz", usuario: "pablo_ruiz", avatar: "toro", avatarColor: "azul", avatarFondo: "menta" });
const desde = new Date(N - 90 * D);
for (const a of [l, e]) { await pon(`usuarios/${g}/amigos/${a}`, { desde }); await pon(`usuarios/${a}/amigos/${g}`, { desde }); }
await pon(`solicitudes/${p}_${g}`, { de: p, para: g, fecha: new Date(N - 2 * D) });
await pon(`configAmigos/${g}`, { nivel: "visible", mostrarRendimiento: true, mostrarWatchlist: true, avisarWatchlist: true, tesis: { BITCOIN: "Es la que mejor entiendo" }, watchlist: ["CHAINLINK", "SUI", "HEDERA"], novedades: [], privacidadVista: true });
const comp = o => o.map(([cripto, porcentaje]) => ({ cripto, porcentaje }));
await pon(`estadisticas/${l}`, { nivel: "visible", composicion: comp([["BITCOIN", 55], ["ETHEREUM", 30], ["SOLANA", 15]]), estilo: "holder", mesesMedios: 14, rachaSemanas: 6, semanas: [true, false, true, true, true, true, true, true], diaHabitual: 1, inicioRacha: N - 42 * D, rendimiento: R(18.4), tesis: { BITCOIN: "Lo compro cada mes y no lo miro" }, watchlist: ["CHAINLINK", "SUI"], novedades: [{ tipo: "tesis", fecha: N - 2 * D, cripto: "BITCOIN", texto: "Lo compro cada mes y no lo miro" }, { tipo: "racha", fecha: N - 4 * D, semanas: 6 }] });
await pon(`estadisticas/${e}`, { nivel: "composicion", composicion: comp([["ETHEREUM", 70], ["CHAINLINK", 30]]) });
console.log("sembrado", Object.fromEntries(Object.entries(quien).map(([k, id]) => [k, cuenta[id] ?? 0])));
