// El navegador con el que se rueda: el de Playwright o, si solo está playwright-core (PLAYWRIGHT dice dónde), el Chrome instalado, que pinta con la gráfica.
const modulo = process.env.PLAYWRIGHT ?? "playwright";
const { chromium } = require(modulo);
module.exports = { chromium: { launch: () => chromium.launch(process.env.PLAYWRIGHT ? { channel: "chrome", args: ["--use-angle=metal"] } : { args: ["--use-gl=angle", "--use-angle=swiftshader", "--enable-unsafe-swiftshader"] }) } };
