"""Saca de la app los recursos que usa la web: letras, logos y catálogo de criptomonedas.

Se ejecuta a mano cuando cambian en la app (desde la raíz del repositorio):
    pip install fonttools brotli pillow
    python web/herramientas/preparar_recursos.py
"""
import json
import re
from pathlib import Path

from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer
from PIL import Image

RAIZ = Path(__file__).resolve().parents[2]
RECURSOS = RAIZ / "ui/src/commonMain/composeResources"
FICHA = RAIZ / "shared/src/commonMain/kotlin/com/josemanuel/monera/data/FichaCripto.kt"
LOGOS = RAIZ / "ui/src/commonMain/kotlin/com/josemanuel/monera/ui/screens/LogoCripto.kt"
WEB = RAIZ / "web/public"

# Latín básico y suplemento (español), comillas, guiones, puntos suspensivos, € y signo menos
CARACTERES = [*range(0x20, 0x7F), *range(0xA0, 0x100), 0x2013, 0x2014, 0x2018, 0x2019, 0x201C, 0x201D, 0x2026, 0x20AC, 0x2212]


def letra(nombre: str, ejes: dict) -> None:
    fuente = instancer.instantiateVariableFont(TTFont(RECURSOS / f"font/{nombre}.ttf"), ejes)
    opciones = subset.Options(layout_features=["*"], flavor="woff2")
    recorte = subset.Subsetter(opciones)
    recorte.populate(unicodes=CARACTERES)
    recorte.subset(fuente)
    fuente.flavor = "woff2"
    fuente.save(WEB / f"fuentes/{nombre}.woff2")


def logos_y_catalogo() -> None:
    imagen = dict(re.findall(r"FichaCripto\.(\w+) -> Res\.drawable\.(\w+)", LOGOS.read_text("utf-8")))
    catalogo = []
    for clave, nombre, simbolo in re.findall(r'^    (\w+)\("([^"]+)", "([^"]+)", 0x', FICHA.read_text("utf-8"), re.M):
        origen = next((RECURSOS / "drawable").glob(f"{imagen[clave]}.*"))
        logo = imagen[clave].removeprefix("cripto_")
        with Image.open(origen) as original:
            original.convert("RGBA").resize((128, 128), Image.Resampling.LANCZOS).save(WEB / f"img/cripto/{logo}.webp", quality=86)
        catalogo.append({"nombre": nombre, "simbolo": simbolo, "logo": logo})
    filas = ",\n".join("  " + json.dumps(c, ensure_ascii=False) for c in catalogo)
    (WEB / "js/catalogo.js").write_text(
        "// Generado por herramientas/preparar_recursos.py a partir de FichaCripto.kt. No editar a mano.\n"
        f"export const CATALOGO = [\n{filas}\n];\n", "utf-8")


letra("outfit", {"wght": (200, 700)})
letra("roboto", {"wght": (400, 700), "wdth": 100})
logos_y_catalogo()
