// Precios inventados y verosímiles para las pruebas. node precios.mjs <puerto>
import http from "node:http";
const D = 86400000;
const AHORA = () => Date.now();
// Cotas mensuales (fin de mes) de Bitcoin desde diciembre de 2021. La última es la de hoy
const BTC = [42000,34000,38500,41000,36000,29500,19000,22800,20000,19800,20700,16500,15500,21300,21900,26200,26500,25500,27900,26600,24000,25500,32700,34600,38300,39400,56600,66000,56800,62200,58500,59700,53400,56900,64500,91200,90200,98700,81300,76300,83100,92200,91000,101500,92600,97200,95000,78400,75200,71800,66400,69900,74600,81200,77300,72500,79800,84600,82900,76100,78125];
const mezcla = (a, b) => { let h = (a * 374761393 + b * 668265263) | 0; h = Math.imul(h ^ (h >>> 13), 1274126177); return ((h ^ (h >>> 16)) >>> 0) / 4294967295 * 2 - 1; };
// Ruido continuo: valores al azar en una rejilla, unidos con una curva suave
const ruido = (s, x) => { const i = Math.floor(x), f = x - i, u = f * f * (3 - 2 * f); return mezcla(s, i) * (1 - u) + mezcla(s, i + 1) * u; };
const fractal = (s, dias) => .55 * ruido(s, dias / 11) + .3 * ruido(s + 7, dias / 3.7) + .16 * ruido(s + 13, dias / 1.1) + .08 * ruido(s + 19, dias * 3) + .04 * ruido(s + 23, dias * 9);
const suelo = t => { const mes = BTC.length - 1 - (AHORA() - t) / (30.44 * D); if (mes <= 0) return Math.log(BTC[0]); const i = Math.min(BTC.length - 2, Math.floor(mes)), f = Math.min(1, mes - i), u = f * f * (3 - 2 * f); return Math.log(BTC[i]) * (1 - u) + Math.log(BTC[i + 1]) * u; };
// id: [símbolo, nombre, precio de hoy, arrastre respecto a Bitcoin, deriva anual propia, vaivén, capitalización en miles de millones]
export const M = {
  bitcoin: ["btc", "Bitcoin", 78125, 1, 0, .05, 1560], ethereum: ["eth", "Ethereum", 2640, 1.15, -.22, .08, 318], tether: ["usdt", "Tether", .92, 0, 0, .002, 172], binancecoin: ["bnb", "BNB", 600, .7, .12, .05, 83],
  solana: ["sol", "Solana", 142, 1.5, .1, .12, 78], ripple: ["xrp", "XRP", 1.9, .9, .3, .11, 115], "usd-coin": ["usdc", "USD Coin", .92, 0, 0, .002, 70], cardano: ["ada", "Cardano", .42, 1.2, -.35, .11, 15], dogecoin: ["doge", "Dogecoin", .12, 1.2, -.1, .13, 18],
  tron: ["trx", "TRON", .26, .3, .3, .05, 24], polkadot: ["dot", "Polkadot", 2.4, 1.2, -.5, .11, 3.9], chainlink: ["link", "Chainlink", 15.2, 1.2, -.02, .11, 10], "avalanche-2": ["avax", "Avalanche", 16.4, 1.4, -.35, .12, 7], litecoin: ["ltc", "Litecoin", 84, .7, -.05, .08, 6.4],
  "polygon-ecosystem-token": ["pol", "POL (ex-MATIC)", .17, 1.1, -.6, .11, 1.8], "shiba-inu": ["shib", "Shiba Inu", .0000082, 1.1, -.3, .13, 4.8], stellar: ["xlm", "Stellar", .22, .9, .2, .1, 7], monero: ["xmr", "Monero", 288, .4, .35, .06, 5.3], bittensor: ["tao", "Bittensor", 296, 1.3, .15, .14, 3],
  hyperliquid: ["hype", "Hyperliquid", 28.4, 1.1, .5, .14, 9.5], sui: ["sui", "Sui", 1.4, 1.4, -.1, .14, 5.1], "bitcoin-cash": ["bch", "Bitcoin Cash", 455, .8, .2, .08, 9.1], near: ["near", "NEAR Protocol", 1.7, 1.3, -.4, .13, 2.1], uniswap: ["uni", "Uniswap", 5.1, 1.2, -.2, .12, 3.2], aave: ["aave", "Aave", 162, 1.2, .1, .12, 2.5],
  zcash: ["zec", "Zcash", 310, .6, .9, .16, 5], "leo-token": ["leo", "LEO Token", 8.3, .1, .2, .03, 7.6], dai: ["dai", "Dai", .92, 0, 0, .002, 4.9], "ethena-usde": ["usde", "Ethena USDe", .92, 0, 0, .002, 9], "the-open-network": ["ton", "Toncoin", 1.5, .8, -.5, .1, 3.7], "hedera-hashgraph": ["hbar", "Hedera", .085, 1.1, .1, .12, 3.6],
  "internet-computer": ["icp", "Internet Computer", 3.2, 1.2, -.5, .12, 1.7], cosmos: ["atom", "Cosmos Hub", 2.2, 1.1, -.6, .1, 1], aptos: ["apt", "Aptos", 2.1, 1.3, -.6, .13, 1.5], arbitrum: ["arb", "Arbitrum", .21, 1.3, -.6, .13, 1.1], optimism: ["op", "Optimism", .3, 1.3, -.7, .13, .6], filecoin: ["fil", "Filecoin", 1.3, 1.2, -.7, .12, .9],
  "render-token": ["render", "Render", 1.8, 1.3, -.3, .14, .95], algorand: ["algo", "Algorand", .13, 1.1, -.3, .11, 1.1], vechain: ["vet", "VeChain", .013, 1.1, -.4, .11, 1.1], "crypto-com-chain": ["cro", "Cronos", .1, .8, -.05, .1, 3.8], "stronghold-token": ["shx", "Stronghold SHx", .008, .9, .1, .13, .05], "xdce-crowd-sale": ["xdc", "XDC Network", .05, .7, .1, .1, .9] };
const ids = Object.keys(M);
export function precio(id, t) {
  const m = M[id]; if (!m) return null; const [, , hoy, b, deriva, v] = m, s = 101 + ids.indexOf(id) * 31, ahora = AHORA();
  const dias = t / D, ref = ahora / D; const atras = (ahora - t) / D;
  const comun = b * ((suelo(t) - suelo(ahora)) + .05 * (fractal(5, dias) - fractal(5, ref)));
  const propio = id === "bitcoin" ? 0 : v * (fractal(s, dias) - fractal(s, ref));
  return hoy * Math.exp(comun + propio - deriva * atras / 365);
}
const SUBNETS = [["celium", "SN51", "lium", 12.5], ["chutes", "SN64", "Chutes", 25], ["targon", "SN4", "Targon", 18.2], ["templar", "SN3", "Templar", 9.4]];
const alpha = (id, t) => { const c = SUBNETS.find(x => x[0] === id)[3]; const d = (AHORA() - t) / D; return c * Math.exp(.12 * (fractal(900 + c, t / D) - fractal(900 + c, AHORA() / D)) - .35 * d / 365); };
let modo = "ok", espera = 0;
const serie = (fn, dias, n, fin = AHORA()) => Array.from({ length: n }, (_, i) => { const t = Math.round(fin - dias * D * (1 - i / (n - 1))); return [t, fn(t)]; });
export function servir(puerto) {
  return http.createServer(async (q, r) => {
    const u = new URL(q.url, "http://x"), p = u.pathname;
    const da = (o, s = 200) => { r.writeHead(s, { "content-type": "application/json", "access-control-allow-origin": "*", "access-control-allow-headers": "*", "access-control-allow-methods": "*" }); r.end(JSON.stringify(o)); };
    if (q.method === "OPTIONS") return da({});
    if (p === "/modo") { modo = u.searchParams.get("m") ?? modo; espera = +(u.searchParams.get("ms") ?? espera); return da({ modo, espera }); }
    if (espera) await new Promise(x => setTimeout(x, espera));
    if (modo === "503" || modo === "429") return da({ error: modo }, +modo);
    if (modo === "colgado") return;
    if (p.includes("/coins/markets")) {
      if (u.searchParams.get("category")) return da(SUBNETS.map(([id, symbol, name, c]) => { const s = serie(t => alpha(id, t), 7, 169).map(x => x[1]); return { id, symbol, name, image: "", current_price: c, price_change_percentage_24h: (c / s[144] - 1) * 100, sparkline_in_7d: { price: s } }; }));
      return da(ids.map((id, i) => { const [s, nombre, hoy, , , , cap] = M[id]; const dia = serie(t => precio(id, t), 1, 25).map(x => x[1]);
        return { id, symbol: s, name: nombre, image: "", current_price: hoy, price_change_percentage_24h: (hoy / dia[0] - 1) * 100, price_change_24h: hoy - dia[0], market_cap: cap * 1e9, market_cap_rank: i + 1, total_volume: cap * 4e7, high_24h: Math.max(...dia), low_24h: Math.min(...dia), ath: hoy * 1.6, circulating_supply: cap * 1e9 / hoy, max_supply: null, sparkline_in_7d: { price: serie(t => precio(id, t), 7, 169).map(x => x[1]) } }; }));
    }
    const c = p.match(/coins\/([^/]+)\/(market_chart|history)/);
    if (c) {
      const sub = SUBNETS.some(x => x[0] === c[1]); if (!M[c[1]] && !sub) return da({ error: "not found" }, 404); const fn = sub ? t => alpha(c[1], t) : t => precio(c[1], t);
      if (c[2] === "market_chart") { const d = +u.searchParams.get("days"); return da({ prices: serie(fn, d, d <= 7 ? d * 24 + 1 : d <= 30 ? 721 : d + 1) }); }
      const [d, m, a] = u.searchParams.get("date").split("-").map(Number); return da({ market_data: { current_price: { eur: fn(Date.UTC(a, m - 1, d, 0)) } } }); }
    const h = decodeURIComponent(p).match(/prices\/historical\/(\d+)\/(.+)/);
    if (h) { const t = +h[1] * 1000, coins = {}; for (const x of h[2].split(",")) { const id = x.replace("coingecko:", ""); if (M[id]) coins[x] = { price: precio(id, t), symbol: M[id][0], timestamp: +h[1], confidence: .99 }; else if (SUBNETS.some(y => y[0] === id)) coins[x] = { price: alpha(id, t), timestamp: +h[1] }; } return da({ coins }); }
    const l = p.match(/chart\/coingecko(?::|%3A)([^/?]+)/i);
    if (l) { const n = +u.searchParams.get("span"), per = { "7d": 7, "1d": 1, "3h": 1 / 8, "1h": 1 / 24 }[u.searchParams.get("period")] ?? 1; if (!M[l[1]]) return da({ coins: {} }); return da({ coins: { ["coingecko:" + l[1]]: { prices: serie(t => precio(l[1], t), per * (n - 1), n).map(([t, v]) => ({ timestamp: Math.floor(t / 1000), price: v })) } } }); }
    if (/\/v1\//.test(p) && !/chat/.test(p)) { const ini = Date.parse(p.match(/(\d{4}-\d\d-\d\d)/)?.[1] ?? "2026-12-01"); const rates = {}; for (let t = ini; t < AHORA(); t += D) rates[new Date(t).toISOString().slice(0, 10)] = { EUR: 1 }; return da({ base: "USD", rates }); }
    if (q.method === "POST") return da({ jsonrpc: "2.0", id: 1, result: 50000000 });
    da({}, 404);
  }).listen(puerto, "127.0.0.1", () => console.log("precios en", puerto));
}
if (process.argv[1]?.endsWith("precios.mjs")) servir(+process.argv[2] || 8124);
