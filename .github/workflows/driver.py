import subprocess, time, re, xml.etree.ElementTree as ET
def sh(c): return subprocess.run(c, shell=True, capture_output=True, text=True).stdout
def nodes():
    r = None
    for _ in range(3):
        sh("adb shell uiautomator dump /sdcard/d.xml >/dev/null 2>&1; adb pull /sdcard/d.xml /tmp/d.xml >/dev/null 2>&1")
        try:
            r = ET.parse('/tmp/d.xml').getroot(); break
        except Exception: time.sleep(1)
    out = []
    if r is None: return out
    for n in r.iter('node'):
        b = list(map(int, re.findall(r'\d+', n.get('bounds'))))
        out.append(dict(text=n.get('text') or '', desc=n.get('content-desc') or '', cls=n.get('class'), click=n.get('clickable') == 'true', b=b))
    return out
def tap_xy(x, y): sh(f"adb shell input tap {x} {y}"); time.sleep(2)
def centro(n): return ((n['b'][0] + n['b'][2]) // 2, (n['b'][1] + n['b'][3]) // 2)
def sin_anr(ns):
    w = [n for n in ns if n['text'] == 'Wait']
    if w: x, y = centro(w[0]); sh(f"adb shell input tap {x} {y}"); time.sleep(2); return True
    return False
def tap(t, i=0, desc=False, espera=2):
    for _ in range(5):
        ns = nodes()
        if sin_anr(ns): ns = nodes()
        ns = [n for n in ns if (n['desc'] if desc else n['text']) == t]
        if len(ns) > i:
            x, y = centro(ns[i]); sh(f"adb shell input tap {x} {y}"); time.sleep(espera); return True
        time.sleep(2)
    print('NO ENCONTRADO', t); return False
def shot(nombre): time.sleep(1.5); sh(f"adb exec-out screencap -p > shots/{nombre}.png")
def scroll(): sh("adb shell input swipe 540 1900 540 800 500"); time.sleep(2)
def atras(): sh("adb shell input keyevent 4"); time.sleep(2)
def avatar():
    sin_anr(nodes())
    ns = [n for n in nodes() if n['click'] and n['b'][0] > 800 and n['b'][1] < 500]
    if ns: tap_xy(*centro(ns[0]))
    else: print('NO AVATAR')
def editar_paso2():
    avatar(); tap('Editar perfil', espera=3); tap('Continuar', espera=3)
def guardar():
    tap('Continuar', espera=3); tap('Guardar cambios', espera=5)
def amigos(p):
    tap('Amigos', espera=5); shot(p + 'amigos'); atras()

time.sleep(40)
sin_anr(nodes())
sh("adb shell am start -n com.josemanuel.monera/.MainActivity"); time.sleep(12)
sin_anr(nodes())
tap('Correo electrónico', espera=1); sh("adb shell input text 'prueba@monera.test'"); time.sleep(1)
tap('Contraseña', espera=1); sh("adb shell input text 'Monera123'"); time.sleep(1)
sh("adb shell input keyevent 111"); time.sleep(1)
tap('Iniciar sesión', espera=10)
shot('a01_inicio_cohete_antiguo')
editar_paso2(); shot('a02_paso2_cohete')
tap('Perro', desc=True); tap('Azul'); tap('Cielo'); shot('a03_perro_azul_cielo')
scroll(); shot('a04_scroll')
guardar(); shot('a05_perfil')
amigos('a06_')
atras(); shot('a07_inicio')
# Modo oscuro
avatar(); tap('Ajustes', espera=3); tap('Modo oscuro', espera=3); atras(); atras()
shot('b01_inicio_oscuro')
editar_paso2(); shot('b02_paso2_guardado')
tap('Búho', desc=True); tap('Violeta'); tap('Ciruela'); shot('b03_buho_violeta_ciruela')
tap('Naranja'); tap('Crema'); shot('b04_naranja_crema')
guardar(); amigos('b05_'); atras(); shot('b06_inicio')
# Reabrir la app: la elección se mantiene
sh("adb shell am force-stop com.josemanuel.monera"); time.sleep(2)
sh("adb shell am start -n com.josemanuel.monera/.MainActivity"); time.sleep(10)
shot('c01_reabierta')
avatar(); shot('c02_perfil')
