"""
Convierte los PNG de los avatares de Monera en dibujos vectoriales por capas y genera
ui/src/commonMain/kotlin/com/josemanuel/monera/ui/components/DibujosAvatar.kt.

Uso:  pip install numpy scipy pillow potracer
      python tools/avatares/generar.py <carpeta con avatar_*.png> [cima.png]

Cada PNG es un círculo oscuro con el dibujo en naranja, blanco y detalles oscuros. Por cada uno:
1. Se recorta al círculo y se escala a 600 x 600.
2. Cada píxel se clasifica por luminosidad y saturación: oscuro, blanco o naranja; el naranja se
   divide en principal, sombra (más oscuro) y luz (más claro y desaturado).
3. Lo oscuro conectado con el borde es el fondo; lo oscuro encerrado por el dibujo son detalles (tinta).
4. Cada capa se vectoriza con potrace y se escribe como path de SVG en una cuadrícula de 100 x 100.
   El contorno es la silueta cerrada y engordada, que se pinta oscura en los fondos claros.

avatar_cima.png resultó ser otro zorro: la Cima es un dibujo nuevo (cima.svg) con el mismo estilo,
que se rasteriza aparte (por ejemplo con un navegador) y se pasa como segundo argumento.
"""
import glob, os, sys
import numpy as np
import potrace
from PIL import Image
from scipy import ndimage as ndi

N = 600
DIBUJOS = [('zorro', 'Zorro'), ('perro', 'Perro'), ('buho', 'Búho'), ('toro', 'Toro'), ('cohete', 'Cohete'),
           ('rayo', 'Rayo'), ('planeta', 'Planeta'), ('diamante', 'Diamante'), ('escudo', 'Escudo'),
           ('eslabones', 'Eslabones'), ('ola', 'Ola'), ('cima', 'Cima')]
CAPAS = ['contorno', 'base', 'sombra', 'luz', 'blanco', 'tinta']


def disco(r):
    y, x = np.mgrid[-r:r + 1, -r:r + 1]
    return x * x + y * y <= r * r


def limpiar(m, minimo=40):
    c, n = ndi.label(m)
    if n == 0:
        return m
    tam = ndi.sum(m, c, range(1, n + 1))
    return np.isin(c, 1 + np.where(tam >= minimo)[0])


def capas(png):
    im = Image.open(png).convert('RGBA')
    a = np.array(im)[..., 3]
    ys, xs = np.where(a > 128)
    lado = max(ys.max() - ys.min(), xs.max() - xs.min())
    cy, cx = (ys.min() + ys.max()) / 2, (xs.min() + xs.max()) / 2
    caja = (int(cx - lado / 2), int(cy - lado / 2), int(cx + lado / 2), int(cy + lado / 2))
    rgb = np.array(im.crop(caja).resize((N, N), Image.LANCZOS)).astype(float)[..., :3]
    yy, xx = np.mgrid[0:N, 0:N]
    dentro = (yy - N / 2 + .5) ** 2 + (xx - N / 2 + .5) ** 2 < (N / 2 - 3) ** 2
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    mx, mn = rgb.max(-1), rgb.min(-1)
    lum = 0.299 * r + 0.587 * g + 0.114 * b
    sat = (mx - mn) / (mx + 1e-6)
    oscuro = lum < 70
    blanco = (lum > 200) & (sat < 0.18) & dentro
    naranja = ~oscuro & ~blanco & dentro
    luz = naranja & (sat < 0.55) & (lum > 150)
    sombra = naranja & ~luz & (mx < 215)
    resto = (oscuro & dentro) | ~dentro
    comp, _ = ndi.label(resto)
    fondo = (comp == comp[0, 0]) | ~dentro
    tinta = oscuro & dentro & ~fondo
    figura = limpiar(~fondo & dentro, 200)
    suave = lambda m: ndi.binary_opening(ndi.binary_closing(m, disco(1)), disco(1))
    return {
        'contorno': ndi.binary_dilation(ndi.binary_closing(figura, disco(6)), disco(12)),
        'base': ndi.binary_closing(figura, disco(2)),
        'sombra': suave(limpiar(sombra)),
        'luz': suave(limpiar(luz)),
        'blanco': suave(limpiar(blanco)),
        'tinta': suave(limpiar(tinta)),
    }


def num(v):
    s = f"{v * 100 / N:.1f}".rstrip('0').rstrip('.')
    return '0' if s == '-0' else s


def trazar(m, motas=12):
    if not m.any():
        return ''
    curvas = potrace.Bitmap(~m.astype(bool)).trace(turdsize=motas, alphamax=1.0, opticurve=True, opttolerance=0.3)
    d = []
    for c in curvas:
        d.append(f"M{num(c.start_point.x)} {num(c.start_point.y)}")
        for s in c.segments:
            if s.is_corner:
                d.append(f"L{num(s.c.x)} {num(s.c.y)}L{num(s.end_point.x)} {num(s.end_point.y)}")
            else:
                d.append(f"C{num(s.c1.x)} {num(s.c1.y)} {num(s.c2.x)} {num(s.c2.y)} {num(s.end_point.x)} {num(s.end_point.y)}")
        d.append('Z')
    return ''.join(d)


def main():
    carpeta = sys.argv[1]
    cima = sys.argv[2] if len(sys.argv) > 2 else os.path.join(carpeta, 'avatar_cima.png')
    paths = {}
    for clave, _ in DIBUJOS:
        png = cima if clave == 'cima' else os.path.join(carpeta, f'avatar_{clave}.png')
        m = capas(png)
        paths[clave] = {k: trazar(m[k], 6 if k == 'tinta' else 12) for k in CAPAS}
    destino = os.path.join(os.path.dirname(__file__), '../../ui/src/commonMain/kotlin/com/josemanuel/monera/ui/components/DibujosAvatar.kt')
    with open(destino, 'w') as f:
        f.write(kotlin(paths))


def kotlin(P):
    o = ['package com.josemanuel.monera.ui.components', '',
         '// Archivo generado con tools/avatares/generar.py a partir de los PNG originales de los avatares.',
         '// No lo edites a mano: cambia los dibujos y vuelve a generarlo.', '',
         '/**',
         ' * Capas de un dibujo de avatar en una cuadrícula de 100 x 100 (el círculo entero), escritas como paths de SVG',
         ' * con la regla par-impar, para poder usar los mismos dibujos en la web, el escritorio e iOS.',
         ' * - [contorno]: silueta algo engordada; se pinta oscura detrás del dibujo cuando el fondo es claro.',
         ' * - [base]: el dibujo entero en el color principal.',
         ' * - [sombra] y [luz]: tonos más oscuro y más claro del color principal.',
         ' * - [blanco] y [tinta]: detalles que no cambian de color (blancos y casi negros).',
         ' */',
         'class CapasDibujo(',
         '    val contorno: String,', '    val base: String,', '    val sombra: String,', '    val luz: String,',
         '    val blanco: String,', '    val tinta: String', ')', '',
         '/** Dibujos de los avatares de Monera. El [id] es el que se guarda en el perfil. */',
         'enum class DibujoAvatar(val id: String, val etiqueta: String, val capas: CapasDibujo) {']
    for i, (k, n) in enumerate(DIBUJOS):
        o += [f'    {k.upper()}(', f'        "{k}", "{n}",', '        CapasDibujo(']
        o += [f'            {c} = "{P[k][c]}"' + (',' if j < 5 else '') for j, c in enumerate(CAPAS)]
        o += ['        )', '    )' + (',' if i < len(DIBUJOS) - 1 else ';')]
    o += ['', '    companion object {', '        fun desdeId(id: String?): DibujoAvatar? = entries.find { it.id == id }',
          '    }', '}', '']
    return '\n'.join(o)


if __name__ == '__main__':
    main()
