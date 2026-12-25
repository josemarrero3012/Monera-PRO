// Las cifras de la historia, sacadas de la misma cartera de ejemplo que enseñan los demás apartados.
import { operacionesDeEjemplo, serie, valorEn } from "./datos.js";
import { variacion } from "./motor.js";

export const ahora = Date.now();
const compras = operacionesDeEjemplo(ahora);
const puesto = compras.reduce((suma, op) => suma + op.importe, 0);

export const DATOS = {
  compras,
  puesto,
  ganado: valorEn(compras, ahora, ahora) - puesto,
  // La de «1 año» en la Cartera. Una compra de hoy no la mueve: aún no lleva tiempo invertida
  rentabilidad: variacion(serie(compras, compras[0].t, ahora, 110), compras).rentabilidad,
  mas: 500,     // la compra que se apunta en el cuarto plano
  moneda: 250,  // euros que vale cada moneda de la pila grande
  suelta: 50    // y las del primer plano, más pequeñas, para que se note qué compra fue mayor
};
