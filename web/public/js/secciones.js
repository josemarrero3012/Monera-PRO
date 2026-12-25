// El resto de la página: lo que ve un amigo, el catálogo y los temas.
import { pila } from "./pila.js";
import { CATALOGO } from "./catalogo.js";
import { iconoDe } from "./iconos-temas.js";
import { alVer, demostrar, quieto } from "./movimiento.js";

const $ = (s) => document.querySelector(s);

/* ── Amigos: qué se ve en cada nivel de privacidad ── */
{
  const NIVELES = {
    visible: "Se muestran la composición, el estilo, la racha, los motivos de compra y las criptomonedas seguidas.",
    composicion: "Solo se muestra el porcentaje de cada criptomoneda.",
    privado: "Solo se muestran el nombre y el usuario."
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
  document.querySelectorAll("input[name=nivel]").forEach((r) => r.addEventListener("change", async () => {
    if (quieto.matches) return pintar();
    bajando?.cancel();
    const abajo = persiana.animate({ translate: ["0 -101%", "0 0"] }, { duration: 260, easing: "cubic-bezier(.5, 0, .9, .6)", fill: "forwards" });
    bajando = abajo;
    try { await abajo.finished; } catch { return; } // otra elección la ha interrumpido
    pintar();
    perfil.querySelector(".deslizable").scrollTop = 0;
    bajando = persiana.animate({ translate: ["0 0", "0 -101%"] }, { duration: 520, delay: 90, easing: "cubic-bezier(.22, 1, .36, 1)", fill: "forwards" });
    abajo.cancel();
  }));
  const inicioRacha = new Date(Date.now() - 11 * 7 * 86_400_000).toLocaleDateString("es-ES", { month: "long" });
  $(".inicio-racha").textContent = `Compra cada lunes desde ${inicioRacha}`;
  pintar();
  // Al llegar, Lucía cambia de idea dos veces: se ve qué desaparece en cada nivel
  const bloque = $("#amigos");
  const texto = $("#nivel-texto");
  alVer(perfil, () => {
    const pasos = [["composicion", 0.2], ["privado", 0.5], ["visible", 0.8]];
    texto.ariaLive = "off";
    demostrar(bloque, {
      ms: 7600,
      paso(t) {
        if (!pasos.length || t < pasos[0][1]) return;
        const elegido = $(`#n-${pasos.shift()[0]}`);
        elegido.checked = true;
        elegido.dispatchEvent(new Event("change"));
      },
      acabar() { texto.ariaLive = "polite"; }
    });
  });
}

/* ── Catálogo ── */
$("#catalogo").innerHTML = CATALOGO.map((c) =>
  `<li id="cripto-${c.logo}"><img src="img/cripto/${c.logo}.webp" alt="" width="64" height="64" loading="lazy"><span>${c.nombre}</span></li>`).join("");
// Las monedas se dan la vuelta una a una
{
  const lista = $("#catalogo");
  const PASO = 38;
  lista.style.setProperty("--paso", `${PASO}ms`);
  [...lista.children].forEach((e, i) => e.style.setProperty("--i", i));
  alVer(lista, () => {
    lista.classList.add("contando");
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
  $(".busca-catalogo span").textContent = consulta ? n + (n === 1 ? " resultado" : " resultados") : "";
  $("#catalogo").scrollLeft = 0;
});

document.querySelectorAll("[data-pila]").forEach(nodo => {
  const [puesto, ganado] = nodo.dataset.pila.split(",").map(Number);
  pila(nodo, puesto, ganado, puesto + ganado);
});

/* ── Temas: visten toda la página ── */
{
  const { TEMAS, elegir } = window.moneraTemas;
  // Al elegir un tema, su icono se monta capa a capa y hace un gesto propio
  const GESTOS = {
    MELOCOTON: "bota", MANTEQUILLA: "bota", LIMONADA: "bota", SORBETE: "bota", FLAMENCO: "bota",
    LAVANDA: "mece", MENTA: "mece", LILA: "mece", ARRECIFE: "mece", OLIVAR: "mece", JARDIN: "mece", TROPICAL: "mece",
    CIELO: "pasa", BRISA: "pasa", COSTA: "pasa",
    ATARDECER: "sube", CREPUSCULO: "sube", VERANO: "gira"
  };
  const grande = $(".icono-grande");
  const muro = $("#temas-lista");
  muro.innerHTML = TEMAS.map((t) => `
    <button type="button" data-id="${t.id}" style="--uno:${t.a[2]};--dos:${t.segundo ? t.b[2] : t.a[0]};--tinta:${t.a[4]}">
      <span>${t.nombre}</span>${iconoDe(t)}</button>`).join("");
  const marcar = () => {
    const actual = window.moneraTemas.actual;
    muro.querySelectorAll("button").forEach((b) => b.setAttribute("aria-pressed", b.dataset.id === actual.id));
    $("#tema-actual").textContent = actual.nombre;
    $("#nombre-tema").textContent = actual.nombre;
    const i = TEMAS.indexOf(actual);
    for (const abanico of document.querySelectorAll(".abanico")) {
      abanico.innerHTML = [7, 9, 5, 15, 0].map((paso, n) => {
        const t = TEMAS[(i + paso) % TEMAS.length];
        return `<i style="--n:${n - 2};--uno:${t.a[2]};--dos:${t.segundo ? t.b[2] : t.a[0]}">${iconoDe(t)}</i>`;
      }).join("");
    }
    grande.innerHTML = iconoDe(actual, window.moneraTemas.oscuro);
    grande.dataset.gesto = GESTOS[actual.id];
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
    document.startViewTransition(cambiar);
  }
  const modo = $("#modo");
  modo.addEventListener("click", () => {
    estrenar(modo, () => {
      window.moneraTemas.oscurecer(!window.moneraTemas.oscuro);
      modo.setAttribute("aria-pressed", window.moneraTemas.oscuro);
      marcar();
    });
  });
  marcar();
}
