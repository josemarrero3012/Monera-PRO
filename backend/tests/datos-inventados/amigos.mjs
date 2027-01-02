// Las personas inventadas de la red de Marcos (cien@ejemplo.test): doce amigos muy distintos y dos solicitudes.
// Cada una tiene su cuenta, así que también se puede entrar como ella para ver su cartera entera.
const cada = (cripto, desde, hasta, paso, euros, extra = {}) => {
  const o = []; for (let d = desde, i = 0; d >= hasta; d -= paso, i++) o.push([cripto, Math.round(d), "C", Array.isArray(euros) ? euros[i % euros.length] : euros, { com: .75, ...extra }]); return o;
};
const compra = (cripto, d, euros, extra) => [cripto, d, "C", euros, { com: +(euros * .005).toFixed(2), ...extra }];
const venta = (cripto, d, euros, extra) => [cripto, d, "V", euros, { com: +(euros * .005).toFixed(2), ...extra }];
const nov = (dias, cripto, texto) => ({ dias, cripto, texto });

export const AMIGOS = [
  { id: "lucia", nombre: "Lucía", apellidos: "Ramos", avatar: ["buho", "violeta", "sol"], quien: "Compra todos los meses desde hace tres años",
    ops: [...cada("BITCOIN", 1080, 10, 30, 150), ...cada("ETHEREUM", 1050, 30, 60, 120), ...cada("SOLANA", 600, 60, 90, 80)],
    config: { mostrarRendimiento: true, tesis: { BITCOIN: "Lo compro cada mes y no lo miro", ETHEREUM: "Casi todo lo que uso está construido ahí" }, watchlist: ["CHAINLINK", "SUI"] },
    novedades: [nov(2, "BITCOIN", "Lo compro cada mes y no lo miro"), nov(6, "SUI")] },
  { id: "elena", nombre: "Elena", apellidos: "Gil", avatar: ["zorro", "verde", "cielo"], quien: "Solo comparte la composición",
    ops: [compra("ETHEREUM", 620, 1400), compra("ETHEREUM", 410, 900), compra("CHAINLINK", 500, 1100), compra("CHAINLINK", 130, 300)], config: { nivel: "composicion" } },
  { id: "hugo", nombre: "Hugo", apellidos: "Navarro", avatar: ["cohete", "azul", "melocoton"], quien: "Cartera grande y muy repartida",
    ops: [["BITCOIN", 1085, "I", 0, { uds: .62, precioU: 19400 }], ...cada("BITCOIN", 980, 40, 47, [900, 1500, 600]), ...cada("ETHEREUM", 960, 80, 110, 1200), compra("SOLANA", 905, 2400), compra("SOLANA", 300, 900), venta("SOLANA", 395, 3800), compra("BNB", 840, 1600), compra("XRP", 760, 1300), compra("TRON", 700, 800), compra("CHAINLINK", 655, 1100), compra("LITECOIN", 590, 500), compra("AAVE", 520, 900), compra("HYPERLIQUID", 330, 1500), compra("ZCASH", 290, 700), compra("MONERO", 280, 650), compra("RENDER", 240, 400), compra("USD_COIN", 45, 3000)],
    config: { mostrarRendimiento: true, tesis: { BITCOIN: "La base de todo lo demás", HYPERLIQUID: "El único intercambio que uso a diario" }, watchlist: ["SUI", "NEAR", "AAVE", "TONCOIN", "RENDER", "ARBITRUM"] },
    novedades: [nov(1, "ARBITRUM"), nov(9, "HYPERLIQUID", "El único intercambio que uso a diario"), nov(21, "TONCOIN")] },
  { id: "carmen", nombre: "María del Carmen", apellidos: "Fernández de la Fuente", usuario: "mcarmen_fdez_fuente", avatar: ["cima", "rojo", "menta"], quien: "Nombre muy largo y una sola criptomoneda",
    ops: [...cada("BITCOIN", 900, 20, 80, 400)], config: { mostrarRendimiento: true, tesis: { BITCOIN: "No necesito más" }, watchlist: [] }, novedades: [nov(12, "BITCOIN", "No necesito más")] },
  { id: "diego", nombre: "Diego", apellidos: "Molina", avatar: ["rayo", "naranja", "marino"], quien: "Con pérdidas fuertes",
    ops: [compra("CARDANO", 740, 900), compra("POLKADOT", 735, 700), compra("AVALANCHE", 728, 800), compra("COSMOS", 720, 400), compra("OPTIMISM", 715, 500), compra("SHIBA_INU", 748, 350), venta("AVALANCHE", 200, 120), compra("DOGECOIN", 690, 400), compra("FILECOIN", 700, 300)],
    config: { mostrarRendimiento: true, tesis: { CARDANO: "Esperando a recuperar lo que puse" }, watchlist: ["BITCOIN", "ETHEREUM", "XRP"] }, novedades: [nov(4, "BITCOIN"), nov(15, "CARDANO", "Esperando a recuperar lo que puse")] },
  { id: "sara", nombre: "Sara", apellidos: "Iglesias", avatar: ["perro", "gris", "lavanda"], quien: "Recién llegada, con una compra", experiencia: "principiante",
    ops: [compra("BITCOIN", 5, 50)], config: { mostrarRendimiento: true, watchlist: ["ETHEREUM"] }, novedades: [nov(5, "ETHEREUM")] },
  { id: "adrian", nombre: "Adrián", apellidos: "Castro", avatar: ["planeta", "verde", "carbon"], quien: "Casi todo en staking de Bittensor",
    ops: [compra("BITTENSOR", 640, 1800), compra("BITTENSOR", 430, 1500), compra("BITTENSOR", 210, 900), compra("ETHEREUM", 380, 700), compra("SOLANA", 260, 600)],
    staking: [{ tipo: "SUBNET", netuid: 64, nombreSubnet: "Chutes", idCoinGecko: "chutes", cantidad: 32, plataforma: "Nova", dias: 300, salida: 3, tao: 3 }, { tipo: "SUBNET", netuid: 51, nombreSubnet: "lium", idCoinGecko: "celium", cantidad: 40, plataforma: "Nova", dias: 190, salida: 1.8, tao: 1.8 }, { tipo: "NORMAL", cripto: "ETHEREUM", cantidad: .2, plataforma: "Lido", dias: 350, salida: .2 }, { tipo: "NORMAL", cripto: "SOLANA", cantidad: 3, plataforma: "Phantom", dias: 120, salida: 3 }],
    config: { mostrarRendimiento: true, tesis: { BITTENSOR: "Aquí sí entiendo de dónde sale lo que pagan", SOLANA: "Por lo rápida que va" }, watchlist: ["RENDER", "NEAR", "INTERNET_COMPUTER"] }, novedades: [nov(0, "INTERNET_COMPUTER"), nov(3, "BITTENSOR", "Aquí sí entiendo de dónde sale lo que pagan")] },
  { id: "irene", nombre: "Irene", apellidos: "Pascual", avatar: ["escudo", "azul", "rosa"], quien: "Perfil privado",
    ops: [compra("MONERO", 500, 1200), compra("BITCOIN", 480, 2000)], config: { nivel: "privado" } },
  { id: "tomas", nombre: "Tomás", apellidos: "Herrero", avatar: ["toro", "violeta", "cielo"], quien: "Sin operaciones: solo sigue criptomonedas", experiencia: "principiante",
    ops: [], config: { watchlist: ["BITCOIN", "ETHEREUM", "SOLANA", "XRP", "CARDANO", "CHAINLINK", "AVALANCHE", "POLKADOT"] }, novedades: [nov(7, "POLKADOT"), nov(7, "AVALANCHE"), nov(18, "CARDANO")] },
  { id: "marta", nombre: "Marta", apellidos: "Beltrán", avatar: ["diamante", "azul", "sol"], quien: "Compra y vende a menudo: más de 200 operaciones",
    ops: [...cada("BITCOIN", 720, 6, 7, [120, 200, 90]), ...cada("SOLANA", 715, 9, 15, 140), ...cada("ETHEREUM", 710, 12, 14, 110), ...Array.from({ length: 14 }, (_, i) => venta("BITCOIN", 690 - i * 48, 420)), ...Array.from({ length: 12 }, (_, i) => venta("SOLANA", 660 - i * 52, 260))],
    config: { mostrarRendimiento: true, tesis: { SOLANA: "Entro y salgo según el mes" }, watchlist: ["DOGECOIN", "SHIBA_INU", "HYPERLIQUID"] }, novedades: [nov(1, "HYPERLIQUID"), nov(8, "SOLANA", "Entro y salgo según el mes")] },
  { id: "ruben", nombre: "Rubén", apellidos: "Cano", avatar: ["ola", "verde", "melocoton"], quien: "Más de la mitad en moneda estable",
    ops: [compra("USD_COIN", 220, 3500), compra("USD_COIN", 95, 2500), compra("BITCOIN", 365, 1800), compra("ETHEREUM", 180, 900), venta("ETHEREUM", 70, 300)], config: { mostrarRendimiento: true, tesis: { USD_COIN: "Espero a que baje para entrar" }, watchlist: ["BITCOIN"] }, novedades: [nov(10, "USD_COIN", "Espero a que baje para entrar")] },
  { id: "noa", nombre: "Noa", apellidos: "Prieto", avatar: ["eslabones", "naranja", "lavanda"], quien: "Explica todo lo que tiene y no enseña su rendimiento",
    ops: [compra("CHAINLINK", 560, 700), compra("HEDERA", 540, 300), compra("STELLAR", 510, 300), compra("XRP", 500, 600), compra("ALGORAND", 430, 200), compra("BITCOIN", 300, 800)],
    config: { mostrarWatchlist: false, watchlist: ["VECHAIN"], tesis: { CHAINLINK: "Conecta los contratos con datos de fuera. Sin eso, la mitad de los proyectos no funciona", XRP: "Me interesa para enviar dinero a mi familia, que vive en otro país y el banco le cobra mucho", HEDERA: "La usan empresas que conozco", STELLAR: "Comisiones casi a cero", BITCOIN: "Por si todo lo demás sale mal" } },
    novedades: [nov(2, "XRP", "Me interesa para enviar dinero a mi familia, que vive en otro país y el banco le cobra mucho"), nov(11, "HEDERA", "La usan empresas que conozco"), nov(26, "STELLAR", "Comisiones casi a cero")] },
];

/** Aún no son amigos de Marcos: le han enviado una solicitud hace [dias]. */
export const SOLICITUDES = [
  { id: "pablo", nombre: "Pablo", apellidos: "Ruiz", avatar: ["toro", "azul", "menta"], dias: 2 },
  { id: "julia", nombre: "Julia", apellidos: "Serrano", usuario: "julia_serrano_vigo", avatar: ["cohete", "rojo", "cielo"], dias: 9 },
];
