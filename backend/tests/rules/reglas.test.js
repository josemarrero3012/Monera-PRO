// Pruebas de firestore.rules contra el emulador de Firestore (A0 del plan maestro).
// Solo usan cuentas y datos ficticios en el proyecto «demo-monera»: el emulador nunca
// se conecta a Firebase de verdad.
//
// Cuentas:
//   ana   · dueña de los datos
//   berto · amigo de ana (existe la amistad en los dos lados)
//   carla · otra cuenta con sesión, sin relación con ana
//   sin sesión
//
// Política del paquete A2: la ficha pública (usuarios/{uid}) solo tiene nombre, usuario y avatar;
// lo privado del perfil va en usuarios/{uid}/privado, y «Privado» oculta las estadísticas a los amigos.

import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, it } from 'node:test';
import { fileURLToPath } from 'node:url';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  Bytes,
  deleteDoc,
  deleteField,
  doc,
  getDoc,
  setDoc,
  setLogLevel,
  updateDoc,
} from 'firebase/firestore';

// Cada rechazo esperado lo escribe el SDK como aviso; se silencia para leer solo el resultado
setLogLevel('silent');

const RUTA_REGLAS = fileURLToPath(new URL('../../../firestore.rules', import.meta.url));

let entorno;

const ana = () => entorno.authenticatedContext('ana').firestore();
const berto = () => entorno.authenticatedContext('berto').firestore();
const carla = () => entorno.authenticatedContext('carla').firestore();
const anonimo = () => entorno.unauthenticatedContext().firestore();

const operacion = {
  nombreCriptomoneda: 'Bitcoin',
  importeEuros: 100,
  precioUnidad: 50000,
  totalUnidades: 0.002,
  fecha: 1766188800000,
  esVenta: false,
};

const staking = { tipo: 'NORMAL', cantidad: 2, fechaInicio: 1766188800000 };

const alerta = {
  tipo: 'PRECIO',
  direccion: 'ARRIBA',
  umbral: '60000.00',
  umbralNum: 60000,
  unaVez: true,
  estado: 'ACTIVA',
};

before(async () => {
  entorno = await initializeTestEnvironment({
    projectId: 'demo-monera',
    firestore: { rules: readFileSync(RUTA_REGLAS, 'utf8') },
  });
});

after(async () => {
  await entorno?.cleanup();
});

// Datos de partida escritos sin reglas, como si ya existieran en la base
beforeEach(async () => {
  await entorno.clearFirestore();
  await entorno.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'usuarios/ana'), { nombre: 'Ana', apellidos: 'Demo', usuario: 'ana_demo', avatar: null });
    await setDoc(doc(db, 'usuarios/ana/privado/perfil'), { moneda: 'EUR', experiencia: 'media', objetivo: 'CENTINELA-objetivo' });
    await setDoc(doc(db, 'usuarios/ana/operaciones/1'), operacion);
    await setDoc(doc(db, 'usuarios/ana/staking/1'), staking);
    await setDoc(doc(db, 'usuarios/ana/alertas/1'), alerta);
    await setDoc(doc(db, 'usuarios/ana/dispositivos/token-ana'), { creado: 1 });
    await setDoc(doc(db, 'usuarios/ana/amigos/berto'), { desde: 1 });
    await setDoc(doc(db, 'usuarios/berto/amigos/ana'), { desde: 1 });
    await setDoc(doc(db, 'configAmigos/ana'), { tesis: 'privada', watchlist: ['bitcoin'] });
    await setDoc(doc(db, 'estadisticas/ana'), { reparto: { bitcoin: 100 } });
    await setDoc(doc(db, 'contacto/m1'), { uid: 'ana', texto: 'Hola' });
    await setDoc(doc(db, 'nombresUsuario/ana_demo'), { uid: 'ana' });
    await setDoc(doc(db, 'mercado/precios'), { bitcoin: 50000 });
    await setDoc(doc(db, 'historicos/bitcoin'), { cierres: {} });
    await setDoc(doc(db, 'sistema/consumo'), { llamadas: 0 });
    await setDoc(doc(db, 'avisosDiarios/ana'), { n: 0 });
  });
});

describe('Operaciones, staking, alertas y dispositivos: solo su dueño', () => {
  for (const ruta of [
    'usuarios/ana/operaciones/1',
    'usuarios/ana/staking/1',
    'usuarios/ana/alertas/1',
    'usuarios/ana/dispositivos/token-ana',
  ]) {
    it(`${ruta}: la dueña lee, el amigo, otra cuenta y sin sesión no`, async () => {
      await assertSucceeds(getDoc(doc(ana(), ruta)));
      await assertFails(getDoc(doc(berto(), ruta)));
      await assertFails(getDoc(doc(carla(), ruta)));
      await assertFails(getDoc(doc(anonimo(), ruta)));
    });

    it(`${ruta}: nadie más que la dueña lo borra`, async () => {
      await assertFails(deleteDoc(doc(berto(), ruta)));
      await assertFails(deleteDoc(doc(carla(), ruta)));
      await assertSucceeds(deleteDoc(doc(ana(), ruta)));
    });
  }

  it('una operación válida la crea su dueña y nadie más', async () => {
    await assertSucceeds(setDoc(doc(ana(), 'usuarios/ana/operaciones/2'), operacion));
    await assertFails(setDoc(doc(carla(), 'usuarios/ana/operaciones/3'), operacion));
  });

  it('una operación con tipos incorrectos se rechaza', async () => {
    await assertFails(setDoc(doc(ana(), 'usuarios/ana/operaciones/2'), { ...operacion, importeEuros: '100' }));
    await assertFails(setDoc(doc(ana(), 'usuarios/ana/operaciones/2'), { ...operacion, fecha: 1.5 }));
    const { esVenta, ...sinTipo } = operacion;
    await assertFails(setDoc(doc(ana(), 'usuarios/ana/operaciones/2'), sinTipo));
  });

  it('B4: una operación nueva entra con la revisión 1 (o sin revisión, como las apps antiguas)', async () => {
    await assertSucceeds(setDoc(doc(ana(), 'usuarios/ana/operaciones/aB3dE5fG7hI9jK1lM3nO'), { ...operacion, revision: 1, creada: 5 }));
    await assertFails(setDoc(doc(ana(), 'usuarios/ana/operaciones/otra'), { ...operacion, revision: 4 }));
    await assertFails(setDoc(doc(ana(), 'usuarios/ana/operaciones/otra'), { ...operacion, revision: 1, creada: 'hoy' }));
  });

  it('B4: solo se acepta la revisión siguiente; una edición sobre una versión vieja se rechaza', async () => {
    const ruta = 'usuarios/ana/operaciones/1'; // Antigua: sin revisión
    await assertFails(setDoc(doc(ana(), ruta), { ...operacion, nota: 'sin revisión' }));
    await assertSucceeds(setDoc(doc(ana(), ruta), { ...operacion, revision: 1 }));
    // Otro móvil que aún veía la versión antigua intenta guardar también la 1: se rechaza
    await assertFails(setDoc(doc(ana(), ruta), { ...operacion, revision: 1, nota: 'otro móvil' }));
    await assertSucceeds(setDoc(doc(ana(), ruta), { ...operacion, revision: 2, nota: 'tras ver el cambio' }));
    await assertFails(setDoc(doc(ana(), ruta), { ...operacion, revision: 4 }));
  });

  it('un staking con un tipo desconocido se rechaza', async () => {
    await assertSucceeds(setDoc(doc(ana(), 'usuarios/ana/staking/2'), { ...staking, tipo: 'SUBNET' }));
    await assertFails(setDoc(doc(ana(), 'usuarios/ana/staking/3'), { ...staking, tipo: 'OTRO' }));
  });

  it('la app solo activa o pausa una alerta; «AVISADA» lo marca el backend', async () => {
    await assertSucceeds(setDoc(doc(ana(), 'usuarios/ana/alertas/2'), { ...alerta, estado: 'PAUSADA' }));
    await assertFails(setDoc(doc(ana(), 'usuarios/ana/alertas/3'), { ...alerta, estado: 'AVISADA' }));
  });

  it('una alerta ya avisada por el backend se puede editar sin cambiarle el estado', async () => {
    await entorno.withSecurityRulesDisabled((ctx) =>
      setDoc(doc(ctx.firestore(), 'usuarios/ana/alertas/4'), { ...alerta, estado: 'AVISADA' }));
    await assertSucceeds(updateDoc(doc(ana(), 'usuarios/ana/alertas/4'), { umbral: '61000.00', umbralNum: 61000 }));
  });
});

describe('Perfil, foto y nombre de usuario', () => {
  it('solo la dueña cambia su perfil', async () => {
    await assertSucceeds(updateDoc(doc(ana(), 'usuarios/ana'), { nombre: 'Ana M.' }));
    await assertFails(updateDoc(doc(carla(), 'usuarios/ana'), { nombre: 'Otra' }));
  });

  it('la ficha pública mínima la lee cualquier cuenta con sesión (para buscar por usuario)', async () => {
    await assertSucceeds(getDoc(doc(carla(), 'usuarios/ana')));
    await assertFails(getDoc(doc(anonimo(), 'usuarios/ana')));
  });

  it('la ficha pública no admite campos privados ni desconocidos', async () => {
    const ficha = { nombre: 'Ana', apellidos: 'Demo', usuario: 'ana_demo', avatar: 'cima', avatarColor: 'a', avatarFondo: 'b' };
    await assertSucceeds(setDoc(doc(ana(), 'usuarios/ana'), ficha));
    await assertFails(setDoc(doc(ana(), 'usuarios/ana'), { ...ficha, objetivo: 'jubilarme' }));
    await assertFails(setDoc(doc(ana(), 'usuarios/ana'), { ...ficha, email: 'ana@ejemplo.invalid' }));
    await assertFails(updateDoc(doc(ana(), 'usuarios/ana'), { moneda: 'EUR' }));
  });

  it('una ficha antigua con campos privados se puede limpiar borrándolos', async () => {
    await entorno.withSecurityRulesDisabled((ctx) =>
      setDoc(doc(ctx.firestore(), 'usuarios/ana'), { nombre: 'Ana', usuario: 'ana_demo', moneda: 'EUR', objetivo: 'x' }));
    await assertSucceeds(updateDoc(doc(ana(), 'usuarios/ana'), { moneda: deleteField(), objetivo: deleteField() }));
  });

  it('los datos privados del perfil solo los lee y escribe su dueña', async () => {
    await assertSucceeds(getDoc(doc(ana(), 'usuarios/ana/privado/perfil')));
    await assertFails(getDoc(doc(berto(), 'usuarios/ana/privado/perfil')));
    await assertFails(getDoc(doc(carla(), 'usuarios/ana/privado/perfil')));
    await assertFails(getDoc(doc(anonimo(), 'usuarios/ana/privado/perfil')));
    await assertFails(setDoc(doc(carla(), 'usuarios/ana/privado/perfil'), { objetivo: 'otro' }));
    await assertSucceeds(setDoc(doc(ana(), 'usuarios/ana/privado/perfil'), { objetivo: 'otro' }));
  });

  it('la foto de perfil: bytes de menos de 100 KB y solo la sube su dueña', async () => {
    const pequena = Bytes.fromUint8Array(new Uint8Array(1024));
    const grande = Bytes.fromUint8Array(new Uint8Array(100 * 1024));
    await assertSucceeds(setDoc(doc(ana(), 'fotosPerfil/ana'), { jpeg: pequena }));
    await assertFails(setDoc(doc(ana(), 'fotosPerfil/ana'), { jpeg: grande }));
    await assertFails(setDoc(doc(ana(), 'fotosPerfil/ana'), { jpeg: 'no-son-bytes' }));
    await assertFails(setDoc(doc(carla(), 'fotosPerfil/ana'), { jpeg: pequena }));
  });

  it('un nombre de usuario se reserva para uno mismo y con formato válido', async () => {
    await assertSucceeds(setDoc(doc(carla(), 'nombresUsuario/carla_99'), { uid: 'carla' }));
    await assertFails(setDoc(doc(carla(), 'nombresUsuario/otra_cuenta'), { uid: 'ana' }));
    await assertFails(setDoc(doc(carla(), 'nombresUsuario/No-Vale'), { uid: 'carla' }));
    await assertFails(setDoc(doc(carla(), 'nombresUsuario/ab'), { uid: 'carla' }));
  });

  it('un nombre ya reservado no se puede quitar ni pisar', async () => {
    await assertFails(setDoc(doc(carla(), 'nombresUsuario/ana_demo'), { uid: 'carla' }));
    await assertFails(deleteDoc(doc(carla(), 'nombresUsuario/ana_demo')));
    await assertSucceeds(deleteDoc(doc(ana(), 'nombresUsuario/ana_demo')));
  });
});

describe('Amigos y lo que se comparte', () => {
  it('las estadísticas las leen la dueña y sus amigos, no otra cuenta', async () => {
    await assertSucceeds(getDoc(doc(ana(), 'estadisticas/ana')));
    await assertSucceeds(getDoc(doc(berto(), 'estadisticas/ana')));
    await assertFails(getDoc(doc(carla(), 'estadisticas/ana')));
    await assertFails(getDoc(doc(anonimo(), 'estadisticas/ana')));
  });

  it('con «Privado» el amigo no las lee, aunque quede algo de antes', async () => {
    await entorno.withSecurityRulesDisabled((ctx) =>
      setDoc(doc(ctx.firestore(), 'estadisticas/ana'), { nivel: 'privado', reparto: { bitcoin: 100 } }));
    await assertFails(getDoc(doc(berto(), 'estadisticas/ana')));
    await assertSucceeds(getDoc(doc(ana(), 'estadisticas/ana')));
  });

  it('un amigo que aún no ha publicado nada se puede leer sin error', async () => {
    await assertSucceeds(getDoc(doc(ana(), 'estadisticas/berto')));
  });

  it('la retirada al pasar a «Privado» borra campos y deja el nivel', async () => {
    await assertSucceeds(setDoc(doc(ana(), 'estadisticas/ana'),
      { reparto: deleteField(), nivel: 'privado' }, { merge: true }));
    const leida = await getDoc(doc(ana(), 'estadisticas/ana'));
    if (leida.get('reparto') !== undefined || leida.get('nivel') !== 'privado') throw new Error('No se retiró');
    await assertFails(getDoc(doc(berto(), 'estadisticas/ana')));
  });

  it('solo la dueña escribe sus estadísticas', async () => {
    await assertFails(setDoc(doc(berto(), 'estadisticas/ana'), { reparto: {} }));
    await assertSucceeds(setDoc(doc(ana(), 'estadisticas/ana'), { reparto: {} }));
  });

  it('la configuración de amigos (tesis, watchlist) es privada, también para los amigos', async () => {
    await assertSucceeds(getDoc(doc(ana(), 'configAmigos/ana')));
    await assertFails(getDoc(doc(berto(), 'configAmigos/ana')));
    await assertFails(getDoc(doc(carla(), 'configAmigos/ana')));
  });

  it('una solicitud la crea quien la envía, con el id {de}_{para}', async () => {
    await assertSucceeds(setDoc(doc(carla(), 'solicitudes/carla_ana'), { de: 'carla', para: 'ana' }));
    await assertFails(setDoc(doc(carla(), 'solicitudes/otro_id'), { de: 'carla', para: 'ana' }));
    await assertFails(setDoc(doc(carla(), 'solicitudes/ana_berto'), { de: 'ana', para: 'berto' }));
    await assertFails(setDoc(doc(carla(), 'solicitudes/carla_carla'), { de: 'carla', para: 'carla' }));
  });

  it('no se envía una solicitud a quien ya es amigo', async () => {
    await assertFails(setDoc(doc(ana(), 'solicitudes/ana_berto'), { de: 'ana', para: 'berto' }));
  });

  it('una solicitud la ven las dos partes y nadie más', async () => {
    await entorno.withSecurityRulesDisabled((ctx) =>
      setDoc(doc(ctx.firestore(), 'solicitudes/carla_ana'), { de: 'carla', para: 'ana' }));
    await assertSucceeds(getDoc(doc(carla(), 'solicitudes/carla_ana')));
    await assertSucceeds(getDoc(doc(ana(), 'solicitudes/carla_ana')));
    await assertFails(getDoc(doc(berto(), 'solicitudes/carla_ana')));
  });

  it('sin solicitud no se puede crear una amistad', async () => {
    await assertFails(setDoc(doc(carla(), 'usuarios/carla/amigos/ana'), { desde: 1 }));
    await assertFails(setDoc(doc(carla(), 'usuarios/ana/amigos/carla'), { desde: 1 }));
  });

  it('quien recibe la solicitud crea la amistad en los dos lados; quien la envía no', async () => {
    await entorno.withSecurityRulesDisabled((ctx) =>
      setDoc(doc(ctx.firestore(), 'solicitudes/carla_ana'), { de: 'carla', para: 'ana' }));
    await assertFails(setDoc(doc(carla(), 'usuarios/carla/amigos/ana'), { desde: 1 }));
    await assertSucceeds(setDoc(doc(ana(), 'usuarios/ana/amigos/carla'), { desde: 1 }));
    await assertSucceeds(setDoc(doc(ana(), 'usuarios/carla/amigos/ana'), { desde: 1 }));
  });

  it('cualquiera de los dos rompe la amistad; un tercero no', async () => {
    await assertFails(deleteDoc(doc(carla(), 'usuarios/ana/amigos/berto')));
    await assertSucceeds(deleteDoc(doc(berto(), 'usuarios/ana/amigos/berto')));
  });
});

describe('Contacto con el desarrollador', () => {
  it('cada cuenta lee solo sus mensajes', async () => {
    await assertSucceeds(getDoc(doc(ana(), 'contacto/m1')));
    await assertFails(getDoc(doc(carla(), 'contacto/m1')));
  });

  it('un mensaje válido se crea, sin respuesta y con un texto de 1 a 2000 caracteres', async () => {
    await assertSucceeds(setDoc(doc(carla(), 'contacto/m2'), { uid: 'carla', texto: 'Hola' }));
    await assertFails(setDoc(doc(carla(), 'contacto/m3'), { uid: 'carla', texto: '' }));
    await assertFails(setDoc(doc(carla(), 'contacto/m4'), { uid: 'carla', texto: 'x'.repeat(2001) }));
    await assertFails(setDoc(doc(carla(), 'contacto/m5'), { uid: 'carla', texto: 'Hola', respuesta: 'Yo misma' }));
    await assertFails(setDoc(doc(carla(), 'contacto/m6'), { uid: 'ana', texto: 'Suplantación' }));
  });

  it('la app no puede escribir la respuesta', async () => {
    await assertFails(updateDoc(doc(ana(), 'contacto/m1'), { respuesta: 'Hecho' }));
  });

  it('cada cuenta borra sus mensajes (al eliminarse) y no los de otra', async () => {
    await assertFails(deleteDoc(doc(carla(), 'contacto/m1')));
    await assertFails(deleteDoc(doc(anonimo(), 'contacto/m1')));
    await assertSucceeds(deleteDoc(doc(ana(), 'contacto/m1')));
  });
});

describe('Datos del backend', () => {
  it('mercado e históricos: se leen con sesión y nadie los escribe desde la app', async () => {
    await assertSucceeds(getDoc(doc(carla(), 'mercado/precios')));
    await assertSucceeds(getDoc(doc(carla(), 'historicos/bitcoin')));
    await assertFails(getDoc(doc(anonimo(), 'mercado/precios')));
    await assertFails(setDoc(doc(ana(), 'mercado/precios'), { bitcoin: 1 }));
    await assertFails(setDoc(doc(ana(), 'historicos/bitcoin'), { cierres: {} }));
  });

  it('sistema/ y avisosDiarios/ no se leen ni escriben desde la app', async () => {
    await assertFails(getDoc(doc(ana(), 'sistema/consumo')));
    await assertFails(setDoc(doc(ana(), 'sistema/consumo'), { llamadas: 0 }));
    await assertFails(getDoc(doc(ana(), 'avisosDiarios/ana')));
    await assertFails(setDoc(doc(ana(), 'avisosDiarios/ana'), { n: 0 }));
  });
});
