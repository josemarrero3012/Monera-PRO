/*
 * El movimiento de las monedas, en fórmulas cerradas: a cada instante le corresponde una postura exacta. Así no se
 * acumulan errores, dura lo mismo a 60 que a 120 imágenes por segundo y, al acabar, no queda nada temblando.
 * Unidades: radios de moneda y segundos. Una postura dice lo que le falta a la moneda para estar en su sitio.
 */
export const GROSOR = 0.3;
export const GRAVEDAD = 42;
// Un disco apoyado en su canto se vuelca con esta aceleración: g·r entre su inercia, 5/4·r²
const VUELCO = 0.8 * GRAVEDAD;

const limitar = (x) => Math.min(1, Math.max(0, x));
export const suave = (t) => t * t * (3 - 2 * t);

/** Altura del centro de la moneda que ocupa ese puesto en una pila. */
export const alturaDe = (indice) => GROSOR / 2 + indice * GROSOR;

/** Segundos que tarda en caer `alto` si ya baja a `velocidad`. */
export const tiempoDeCaida = (alto, velocidad = 0) => (Math.sqrt(velocidad ** 2 + 2 * GRAVEDAD * alto) - velocidad) / GRAVEDAD;

/** Botes cada vez más bajos de algo que toca el suelo a `velocidad`. */
function botes(velocidad, rebote, u) {
  for (let i = 0; i < 2; i++) {
    velocidad *= rebote;
    const dura = (2 * velocidad) / GRAVEDAD;
    if (u < dura) return velocidad * u - (GRAVEDAD * u * u) / 2;
    u -= dura;
  }
  return 0;
}

/** Tras tocar con el canto, la moneda se vuelca hasta quedar plana y da un último vaivén hacia el otro lado. */
function volcar(angulo, velocidad, u) {
  const hastaPlana = (Math.sqrt(velocidad ** 2 + 2 * VUELCO * angulo) - velocidad) / VUELCO;
  if (u < hastaPlana) return angulo - velocidad * u - (VUELCO * u * u) / 2;
  u -= hastaPlana;
  const vuelta = 0.3 * (velocidad + VUELCO * hastaPlana);
  return u < (2 * vuelta) / VUELCO ? (VUELCO * u * u) / 2 - vuelta * u : 0;
}

/**
 * Una parábola que acaba en el sitio de la moneda. Sale de (x, y, z), que son distancias a ese sitio, y dura `dura`.
 * Llega inclinada `angulo` y girando a `giro` radianes por segundo, como cualquier cosa lanzada: sin frenar en el aire.
 */
export function arco({ x = 0, y, z = 0, dura, angulo, giro, rebote = 0.13 }) {
  const canto = Math.sin(angulo); // al tocar con el borde, el centro aún está así de alto
  const subida = ((GRAVEDAD * dura * dura) / 2 + canto - y) / dura;
  const llegada = GRAVEDAD * dura - subida;
  return {
    fin: dura + 0.5,
    en(t) {
      const falta = dura - t;
      if (falta > 0) {
        const q = falta / dura;
        return { x: x * q, y: y + subida * t - (GRAVEDAD * t * t) / 2, z: z * q, angulo: angulo + giro * falta };
      }
      const a = volcar(angulo, giro, -falta);
      return { x: 0, y: Math.abs(Math.sin(a)) + botes(llegada, rebote, -falta), z: 0, angulo: a };
    }
  };
}

/** Una caída desde `alto`, ya en marcha al aparecer. */
export function caida({ alto, velocidad, angulo, giro, rebote }) {
  return arco({ y: alto, dura: tiempoDeCaida(alto - Math.sin(angulo), velocidad), angulo, giro, rebote });
}

/**
 * Cara o cruz: sube, da `medias` medias vueltas, cae de canto y rueda sobre el borde cada vez más tumbada hasta
 * pararse, como una moneda de verdad en una mesa. `rumbo` es hacia dónde se inclina. Se ve muy de cerca, así que pesa
 * menos: cuanto más grande parece algo, más despacio cae.
 */
export function lanzamiento({ dura, medias, angulo = 0.34, rodar = 1.25, gravedad = 21 }) {
  const subida = (gravedad * dura) / 2 + Math.sin(angulo) / dura;
  const total = medias * Math.PI + angulo;
  return {
    fin: dura + rodar,
    en(t) {
      if (t < dura) return { y: Math.max(0, subida * t - (gravedad * t * t) / 2), angulo: (total * t) / dura, rumbo: 0, medias: 0 };
      const s = limitar((t - dura) / rodar);
      const a = angulo * (1 - s) ** 1.6;
      return { y: Math.sin(a), angulo: a, rumbo: rodar * (13 * s + 5 * s * s), medias };
    }
  };
}

const LIBRE = 2.1;  // a esta distancia la moneda ya no toca la pila, ni siquiera inclinada
const DENTRO = 0.55; // parte del viaje que pasa saliendo de su hueco

/**
 * La moneda que sale de una pila y cae en la de al lado, según lo avanzado que vaya el viaje (0 a 1). En su hueco cabe
 * justa, así que sale tumbada; solo cuando ha dejado atrás la pila se inclina y cae en parábola. `aire` es cuánto lleva
 * de esa caída.
 */
export function salida(avance, distancia, desde, hasta) {
  if (avance <= DENTRO) {
    const t = avance / DENTRO;
    // Llega al borde con la misma velocidad que llevará en el aire
    const impulso = ((distancia - LIBRE) * DENTRO) / (1 - DENTRO);
    return { x: LIBRE * suave(t) + impulso * (t - 1) * t * t, y: desde, angulo: 0, aire: 0 };
  }
  const s = limitar((avance - DENTRO) / (1 - DENTRO));
  const y = desde - (desde - hasta) * s * s;
  const hueco = Math.max(0, y - hasta);
  return { x: LIBRE + (distancia - LIBRE) * s, y, angulo: -Math.min(0.62 * Math.sin(Math.PI * s ** 0.8), Math.asin(limitar(hueco * 0.85))), aire: s };
}

/** Lo que han bajado las de encima, que no se mueven hasta que la que sale ha dejado libre todo su hueco. */
export const hundimiento = (aire) => GROSOR * limitar(aire / 0.55) ** 2;

/**
 * Coloca las monedas de una pila mezclada según cuánto se ha avanzado, de 0 a 1: las ganadas (`tipo` 1) salen y forman
 * la suya a `distancia`. Cada moneda se reconoce por su `orden`, no por su puesto en la lista, que cambia al dibujar.
 */
export function separar(monedas, avance, distancia) {
  const enOrden = [...monedas].sort((a, b) => a.orden - b.orden);
  const ganadas = enOrden.filter((k) => k.tipo);
  const total = monedas.length;
  // Sale primero la de más arriba. La siguiente asoma cuando la anterior está a punto de posarse: antes chocarían
  const relevo = 0.9;
  const dura = 0.84 / (1 + relevo * (ganadas.length - 1));
  const viajes = ganadas.map((k, i) => {
    const sitio = total - 1 - Math.floor(((i + 0.6) * total) / ganadas.length);
    return { k, i, sitio, v: limitar((avance - 0.12) / dura - relevo * i) };
  });
  // Primero cuánto se ha apartado cada una y luego las alturas, porque las de encima bajan cuando dejan hueco
  viajes.forEach((w) => { w.aire = salida(w.v, distancia, 0, 0).aire; });
  const bajada = (sitio) => viajes.reduce((s, w) => s + (w.sitio < sitio ? hundimiento(w.aire) : 0), 0);
  const huecos = new Set(viajes.map((w) => w.sitio));
  let sitio = 0;
  enOrden.filter((k) => !k.tipo).forEach((k) => {
    while (huecos.has(sitio)) sitio++;
    k.y = alturaDe(sitio) - bajada(sitio);
    sitio++;
  });
  viajes.forEach(({ k, i, sitio: suyo, v }) => {
    const p = salida(v, distancia, alturaDe(suyo) - bajada(suyo), alturaDe(i));
    k.pila = p.x > distancia / 2 ? 1 : 0;
    k.x = k.torcida + p.x - k.pila * distancia;
    k.y = p.y;
    k.libre = v > 0 && v < 1 ? { rumbo: Math.PI / 2, angulo: p.angulo } : null;
  });
}
