// El resto de la página: lo que ve un amigo, el catálogo y los temas.
import { pila } from "./pila.js";
import { CATALOGO } from "./catalogo.js";
import { alVer, quieto } from "./movimiento.js";
import { narrar } from "./escenas.js";

const $ = (s) => document.querySelector(s);

/* ── Amigos: qué se ve en cada nivel de privacidad ── */
{
  const NIVELES = {
    visible: "Ves su composición, su estilo, su racha, por qué compra cada cripto y cuáles sigue.",
    composicion: "Ves el porcentaje de cada cripto. Nada más.",
    privado: "Seguís siendo amigos, pero solo ves su nombre y su usuario."
  };
  const perfil = $("#perfil");
  const pintar = () => {
    const nivel = document.querySelector("input[name=nivel]:checked").value;
    perfil.dataset.nivel = nivel;
    perfil.querySelectorAll("[data-en]").forEach((e) => { e.hidden = !e.dataset.en.split(" ").includes(nivel); });
    document.querySelectorAll(".se-ve li").forEach((e) => e.classList.toggle("no", !e.dataset.en.split(" ").includes(nivel)));
    $("#nivel-texto").textContent = NIVELES[nivel];
  };
  // Lucía baja la persiana, cambia lo que enseña y la sube
  const persiana = perfil.querySelector(".persiana");
  let bajando = null;
  async function cambiar() {
    if (quieto.matches) return pintar();
    bajando?.cancel();
    const abajo = persiana.animate({ translate: ["0 -101%", "0 0"] }, { duration: 260, easing: "cubic-bezier(.5, 0, .9, .6)", fill: "forwards" });
    bajando = abajo;
    try { await abajo.finished; } catch { return; } // otra elección la ha interrumpido
    pintar();
    perfil.querySelector(".deslizable").scrollTop = 0;
    bajando = persiana.animate({ translate: ["0 0", "0 -101%"] }, { duration: 520, delay: 90, easing: "cubic-bezier(.22, 1, .36, 1)", fill: "forwards" });
    abajo.cancel();
  }
  document.querySelectorAll("input[name=nivel]").forEach((r) => r.addEventListener("change", cambiar));
  // Al llegar, Lucía prueba los tres niveles y se queda como estaba
  const elegir = (nivel, ms) => async (espera) => { $(`#n-${nivel}`).checked = true; cambiar(); await espera(ms); };
  narrar($("#amigos"), { al: perfil, momentos: [(espera) => espera(1500), elegir("composicion", 2300), elegir("privado", 2300), elegir("visible", 900)] });
  const inicioRacha = new Date(Date.now() - 11 * 7 * 86_400_000).toLocaleDateString("es-ES", { month: "long" });
  $(".inicio-racha").textContent = `Compra cada lunes desde ${inicioRacha}`;
  pintar();
}

/* ── Catálogo ── */
$("#catalogo").innerHTML = CATALOGO.map((c) =>
  `<li id="cripto-${c.logo}"><img src="img/cripto/${c.logo}.webp" alt="" width="64" height="64" loading="lazy"><span>${c.nombre}</span></li>`).join("");
// Las monedas se dan la vuelta una a una y el titular las va contando
{
  const lista = $("#catalogo");
  const titular = $(".monedas-web h2");
  const texto = titular.textContent;
  const PASO = 38;
  lista.style.setProperty("--paso", `${PASO}ms`);
  [...lista.children].forEach((e, i) => e.style.setProperty("--i", i));
  alVer(lista, () => {
    lista.classList.add("contando");
    titular.setAttribute("aria-label", texto);
    let inicio = 0;
    const cuadro = (t) => {
      inicio ||= t;
      const n = Math.min(CATALOGO.length, Math.floor((t - inicio) / PASO));
      titular.textContent = texto.replace(/^\d+/, String(n).padStart(2, "0"));
      if (n < CATALOGO.length) requestAnimationFrame(cuadro);
    };
    requestAnimationFrame(cuadro);
  });
}

const filtro = $(".busca-catalogo input");
filtro.addEventListener("input", () => {
  const consulta = filtro.value.trim().toLowerCase();
  let n = 0;
  [...$("#catalogo").children].forEach((item, i) => {
    const { nombre, simbolo } = CATALOGO[i];
    item.hidden = !(nombre + " " + simbolo).toLowerCase().includes(consulta);
    if (!item.hidden) n++;
  });
  $(".busca-catalogo span").textContent = consulta ? n + " de " + CATALOGO.length : "";
  $("#catalogo").scrollLeft = 0;
});

document.querySelectorAll("[data-pila]").forEach(nodo => {
  pila(nodo, ...nodo.dataset.pila.split(",").map(Number));
});

/* ── Temas: visten toda la página ── */
{
  const { TEMAS, elegir } = window.moneraTemas;
  const muro = $("#temas-lista");
  muro.innerHTML = TEMAS.map((t) => `
    <button type="button" data-id="${t.id}" style="--uno:${t.a[2]};--dos:${t.segundo ? t.b[2] : t.a[0]};--tinta:${t.a[4]}">
      <span>${t.nombre}</span></button>`).join("");
  const marcar = () => {
    const actual = window.moneraTemas.actual;
    muro.querySelectorAll("button").forEach((b) => b.setAttribute("aria-pressed", b.dataset.id === actual.id));
    $("#tema-actual").textContent = actual.nombre;
    $("#nombre-tema").textContent = actual.nombre;
    const i = TEMAS.indexOf(actual);
    for (const abanico of document.querySelectorAll(".abanico")) {
      abanico.innerHTML = [7, 9, 5, 15, 0].map((paso, n) => {
        const t = TEMAS[(i + paso) % TEMAS.length];
        return `<i style="--n:${n - 2};--uno:${t.a[2]};--dos:${t.segundo ? t.b[2] : t.a[0]}"></i>`;
      }).join("");
    }
  };
  muro.addEventListener("click", (e) => {
    const boton = e.target.closest("button");
    if (!boton) return;
    estrenar(boton, () => { elegir(boton.dataset.id); marcar(); });
  });
  // El tema nuevo se abre en redondo desde lo que se ha pulsado, si el navegador sabe hacerlo
  function estrenar(desde, cambiar) {
    if (!document.startViewTransition || quieto.matches) return cambiar();
    const r = desde.getBoundingClientRect();
    document.documentElement.style.setProperty("--desde", `${r.left + r.width / 2}px ${r.top + r.height / 2}px`);
    document.startViewTransition(cambiar).ready.catch(() => {}); // la siguiente puede saltarse esta
  }
  const modo = $("#modo");
  // Al llegar, tres temas muy distintos y vuelta al que había
  {
    let puesto = null;
    const probar = (nombre) => async (espera) => {
      const id = nombre ?? puesto;
      const boton = [...muro.children].find((b) => b.dataset.id === id);
      estrenar(boton, () => { elegir(id); marcar(); });
      await espera(1250);
    };
    narrar($("#temas"), {
      al: muro,
      antes() { puesto = window.moneraTemas.actual.id; },
      momentos: [(espera) => espera(700), ...["ARRECIFE", "LAVANDA", "TROPICAL"].map(probar), probar()],
      // Quien la corta no ha elegido el tema que hubiera en ese momento
      acabar(tocada) { if (tocada) { elegir(puesto); marcar(); } }
    });
  }
  modo.addEventListener("click", () => {
    estrenar(modo, () => {
      window.moneraTemas.oscurecer(!window.moneraTemas.oscuro);
      modo.setAttribute("aria-pressed", window.moneraTemas.oscuro);
    });
  });
  marcar();
}

/* ── La baraja: cada tarjeta hace lo suyo cuando se ve, y otra vez al pasarle por encima ── */
{
  const observador = new IntersectionObserver((avisos) => avisos.forEach(({ target, isIntersecting }) => target.classList.toggle("en-escena", isIntersecting)), { threshold: 0.55 });
  for (const postal of document.querySelectorAll(".postal")) {
    observador.observe(postal);
    postal.addEventListener("pointerenter", (e) => {
      if (e.pointerType !== "mouse") return;
      postal.classList.remove("en-escena");
      void postal.offsetWidth;
      postal.classList.add("en-escena");
    });
  }
}

/* ── Los personajes del perfil ── */
{
  const NOMBRES = ["zorro", "buho", "perro", "toro", "cohete", "planeta", "rayo", "diamante", "ola", "escudo", "eslabones", "cima"];
  const lista = $(".personajes");
  lista.innerHTML = NOMBRES.map((n, i) => `<li><button type="button" style="--i:${i}" aria-pressed="${!i}" aria-label="${n[0].toUpperCase() + n.slice(1)}"><img src="img/personajes/${n}.webp" alt="" width="256" height="256" loading="lazy"></button></li>`).join("");
  lista.addEventListener("click", (e) => {
    const boton = e.target.closest("button");
    if (!boton) return;
    lista.querySelectorAll("button").forEach((b) => b.setAttribute("aria-pressed", b === boton));
    const mio = $("#mi-personaje");
    mio.src = boton.firstElementChild.src;
    if (!quieto.matches) mio.animate([{ scale: 0.6, rotate: "-14deg" }, { scale: 1.12, rotate: "5deg", offset: 0.6 }, { scale: 1, rotate: "0deg" }], { duration: 480, easing: "cubic-bezier(.22,1,.36,1)" });
  });
}
