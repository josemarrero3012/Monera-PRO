// El resto de la página: el ejemplo de rentabilidad, la privacidad con amigos, el catálogo y los temas.
import { CATALOGO } from "./catalogo.js";
import { variacion } from "./motor.js";
import { eurosEnteros, porcentaje } from "./formato.js";
import { quieto } from "./movimiento.js";

const $ = (s) => document.querySelector(s);

/* ── Rentabilidad: 1.000 € al empezar el mes, una aportación y 60 € de resultado ── */
{
  const INICIAL = 1000;
  const RESULTADO = 60;
  const DIAS = 30;
  const dia = $("#dia");
  const aporta = $("#aporta");
  const pintar = () => {
    const d = Number(dia.value);
    const a = Number(aporta.value);
    const final = INICIAL + a + RESULTADO;
    const v = variacion([{ t: 0, valor: INICIAL }, { t: DIAS, valor: final }], [{ t: d, importe: a }]);
    $("#dia-texto").textContent = `día ${d}`;
    $("#aporta-texto").textContent = eurosEnteros(a);
    $("#saldo-pct").textContent = porcentaje((final / INICIAL - 1) * 100);
    $("#real-pct").textContent = porcentaje(v.rentabilidad);
    $("#b-aporta").style.flexGrow = a;
    $("#aporta-parte").textContent = eurosEnteros(a);
    $("#final").textContent = eurosEnteros(final);
    $("#base").textContent = `De media has tenido ${eurosEnteros((RESULTADO / v.rentabilidad) * 100)} trabajando. 60 € sobre eso son un ${porcentaje(v.rentabilidad).slice(1)}.`;
  };
  dia.addEventListener("input", pintar);
  aporta.addEventListener("input", pintar);
  pintar();
}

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
    $("#nivel-texto").textContent = NIVELES[nivel];
  };
  document.querySelectorAll("input[name=nivel]").forEach((r) => r.addEventListener("change", pintar));
  const inicioRacha = new Date(Date.now() - 11 * 7 * 86_400_000).toLocaleDateString("es-ES", { month: "long" });
  $(".inicio-racha").textContent = `Compra cada lunes desde ${inicioRacha}`;
  pintar();
}

/* ── Catálogo ── */
$("#catalogo").innerHTML = CATALOGO.map((c) =>
  `<li id="cripto-${c.logo}"><img src="img/cripto/${c.logo}.webp" alt="" width="64" height="64" loading="lazy"><span>${c.nombre}</span></li>`).join("");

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
    });
  });
  marcar();
}
