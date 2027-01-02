// Cuentas inventadas en los emuladores locales (proyecto demo-monera). node sembrar.mjs
import { AMIGOS, SOLICITUDES } from "./amigos.mjs";
import { M, precio } from "./precios.mjs";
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
const ID = { BITCOIN: "bitcoin", ETHEREUM: "ethereum", TETHER: "tether", BNB: "binancecoin", SOLANA: "solana", XRP: "ripple", USD_COIN: "usd-coin", CARDANO: "cardano", DOGECOIN: "dogecoin", TRON: "tron", POLKADOT: "polkadot", CHAINLINK: "chainlink", AVALANCHE: "avalanche-2", LITECOIN: "litecoin", SHIBA_INU: "shiba-inu", STELLAR: "stellar", MONERO: "monero", BITTENSOR: "bittensor", HYPERLIQUID: "hyperliquid", SUI: "sui", AAVE: "aave", ZCASH: "zcash", HEDERA: "hedera-hashgraph", COSMOS: "cosmos", OPTIMISM: "optimism", FILECOIN: "filecoin", RENDER: "render-token", ALGORAND: "algorand" };
let n = 0; const cuenta = {};
const hace = d => { const x = new Date(N - d * D); x.setUTCHours(10, (d * 7) % 60, 0, 0); return x.getTime(); };
/** Una operación hace [d] días: importe en euros (o unidades, si [uds]) al precio inventado de ese día. */
async function op(u, c, d, tipo, importe, { com = 0, nota = "", uds, precioU, ...extra } = {}) {
  const t = hace(d), p = precioU ?? +precio(ID[c], t).toPrecision(7), unidades = uds ?? +(importe / p).toFixed(8), eur = +(unidades * p).toFixed(2);
  cuenta[u] = (cuenta[u] ?? 0) + 1;
  await pon(`usuarios/${u}/operaciones/op${String(++n).padStart(18, "0")}`, { nombreCriptomoneda: c, importeEuros: R(eur), precioUnidad: R(p), fecha: t, esVenta: tipo === "V", totalUnidades: R(unidades), esSaldoInicial: tipo === "I", precioMedioConocido: true, comisionEuros: R(com), nota, revision: 1, creada: t + n, version: 2, ...extra });
  return { c, t, uds: unidades, eur, com, venta: tipo === "V" };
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
// La red de Marcos: cada amigo con su cuenta, sus operaciones y lo que comparte
const Dn = d => N - d * D;
/** Lo que la app publicaría para sus amigos, con las mismas cuentas que calcularEstadisticas. */
function estadisticas({ ops, config: c, novedades = [] }, hechas) {
  const nivel = c.nivel ?? "visible"; if (nivel === "privado") return { nivel };
  const neto = {}, compradas = {}; let base = 0, recuperado = 0;
  for (const o of hechas) {
    neto[o.c] = (neto[o.c] ?? 0) + (o.venta ? -o.uds : o.uds);
    if (o.venta) recuperado += o.eur - o.com; else { base += o.eur + o.com; (compradas[o.c] ??= []).push(o); }
  }
  const valor = Object.entries(neto).map(([k, u]) => [k, Math.max(0, u) * M[ID[k]][2]]).filter(x => x[1] > 1e-9), total = valor.reduce((a, x) => a + x[1], 0);
  const partes = valor.map(([cripto, e]) => ({ cripto, exacto: e / total * 100 })).map(x => ({ ...x, porcentaje: Math.floor(x.exacto) }));
  let resto = 100 - partes.reduce((a, x) => a + x.porcentaje, 0);
  for (const x of [...partes].sort((a, b) => b.exacto % 1 - a.exacto % 1)) if (total && resto-- > 0) x.porcentaje++;
  const composicion = partes.filter(x => x.porcentaje).sort((a, b) => b.porcentaje - a.porcentaje).map(({ cripto, porcentaje }) => ({ cripto, porcentaje }));
  if (nivel === "composicion") return { nivel, composicion };
  const edad = k => { const u = compradas[k].reduce((a, o) => a + o.uds, 0); return compradas[k].reduce((a, o) => a + (N - o.t) * o.uds, 0) / u; };
  const r = { nivel, composicion, tesis: c.tesis ?? {}, novedades: novedades.filter(n => n.texto || c.mostrarWatchlist !== false).map(aNovedad) };
  if (total) r.mesesMedios = Math.floor(valor.reduce((a, [k, e]) => a + edad(k) * e, 0) / total / (30 * D));
  if (c.mostrarRendimiento && base) r.rendimiento = R(Math.round((total + recuperado - base) / base * 1000) / 10);
  if (c.mostrarWatchlist !== false) r.watchlist = c.watchlist ?? [];
  return r;
}
const aNovedad = n => ({ tipo: n.texto ? "tesis" : "watchlist", fecha: Dn(n.dias) - 3600000, cripto: n.cripto, ...(n.texto && { texto: n.texto }) });
const cara = ([avatar, avatarColor, avatarFondo]) => ({ avatar, avatarColor, avatarFondo });
const sinTildes = x => x.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();
const perfilDe = x => ({ nombre: x.nombre, apellidos: x.apellidos, usuario: x.usuario ?? sinTildes(`${x.nombre}_${x.apellidos}`), ...cara(x.avatar) });
for (const [i, a] of AMIGOS.entries()) {
  const id = quien[a.id] = await persona(`${a.id}@ejemplo.test`, perfilDe(a), a.experiencia), hechas = [];
  for (let k = 0; k < a.ops.length; k += 20) hechas.push(...await Promise.all(a.ops.slice(k, k + 20).map(o => op(id, ...o))));
  for (const [k, { dias, salida, tao, cantidad, ...e }] of (a.staking ?? []).entries()) await pon(`usuarios/${id}/staking/st${k + 1}`, { ...e, cantidad: R(cantidad), fechaInicio: hace(dias), salidaCartera: R(salida), ...(tao && { taoAportados: R(tao) }), devueltoACartera: false });
  const { nivel = "visible", mostrarRendimiento = false, mostrarWatchlist = true, tesis = {}, watchlist = [] } = a.config;
  await pon(`configAmigos/${id}`, { nivel, mostrarRendimiento, mostrarWatchlist, avisarWatchlist: true, tesis, watchlist, novedades: (a.novedades ?? []).map(aNovedad), privacidadVista: true });
  await pon(`estadisticas/${id}`, estadisticas(a, hechas));
  const desde = new Date(Dn(300 - i * 22));
  await pon(`usuarios/${g}/amigos/${id}`, { desde }); await pon(`usuarios/${id}/amigos/${g}`, { desde });
}
for (const x of SOLICITUDES) { const id = await persona(`${x.id}@ejemplo.test`, perfilDe(x)); await pon(`solicitudes/${id}_${g}`, { de: id, para: g, fecha: new Date(Dn(x.dias)) }); }
await pon(`configAmigos/${g}`, { nivel: "visible", mostrarRendimiento: true, mostrarWatchlist: true, avisarWatchlist: true, tesis: { BITCOIN: "Es la que mejor entiendo" }, watchlist: ["CHAINLINK", "SUI", "HEDERA"], novedades: [], privacidadVista: true });
console.log("sembrado", Object.fromEntries(Object.entries(quien).map(([k, id]) => [k, cuenta[id] ?? 0])));
