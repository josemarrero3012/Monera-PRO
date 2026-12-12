import subprocess, sys, time, re, xml.etree.ElementTree as ET
def sh(c): return subprocess.run(c, shell=True, capture_output=True, text=True).stdout
def nodes():
    for _ in range(3):
        sh("adb shell uiautomator dump /sdcard/d.xml >/dev/null 2>&1; adb pull /sdcard/d.xml /tmp/d.xml >/dev/null 2>&1")
        try:
            r = ET.parse('/tmp/d.xml').getroot(); break
        except Exception: time.sleep(1)
    out = []
    for n in r.iter('node'):
        b = list(map(int, re.findall(r'\d+', n.get('bounds'))))
        out.append(dict(text=n.get('text') or '', desc=n.get('content-desc') or '', cls=n.get('class'), click=n.get('clickable') == 'true', b=b))
    return out
def tap_xy(x, y): sh(f"adb shell input tap {x} {y}"); time.sleep(2)
def centro(n): return ((n['b'][0] + n['b'][2]) // 2, (n['b'][1] + n['b'][3]) // 2)
def tap(t, i=0, contiene=False, desc=False, espera=2):
    for _ in range(6):
        ns = [n for n in nodes() if (t in (n['desc'] if desc else n['text'])) if contiene] if False else None
        ns = [n for n in nodes() if ((t in (n['desc'] if desc else n['text'])) if contiene else ((n['desc'] if desc else n['text']) == t))]
        if len(ns) > i:
            x, y = centro(ns[i]); sh(f"adb shell input tap {x} {y}"); time.sleep(espera); return True
        time.sleep(2)
    print('NO ENCONTRADO', t); return False
def escribir(i, texto):
    ns = [n for n in nodes() if n['cls'] == 'android.widget.EditText']
    if len(ns) <= i: print('NO EDIT', i); return
    tap_xy(*centro(ns[i])); sh(f"adb shell input text '{texto}'"); time.sleep(1)
def shot(nombre):
    time.sleep(1.5); sh(f"adb exec-out screencap -p > shots/{nombre}.png")
def scroll(): sh("adb shell input swipe 540 1800 540 700 400"); time.sleep(2)
def atras(): sh("adb shell input keyevent 4"); time.sleep(2)
def avatar():
    ns = [n for n in nodes() if n['click'] and n['b'][0] > 800 and n['b'][1] < 500]
    if ns: tap_xy(*centro(ns[0]))
    else: print('NO AVATAR')

sh("adb shell am start -n com.josemanuel.monera/.MainActivity"); time.sleep(10)
escribir(0, 'prueba@monera.test'); escribir(1, 'Monera123'); sh("adb shell input keyevent 111"); time.sleep(1)
tap('Iniciar sesión', espera=10)
shot('00_inicio')
# Seguir Bitcoin desde el detalle
tap('Buscar', espera=4); tap('Bitcoin', espera=4); tap('Seguir', desc=True, espera=2); shot('01_detalle_seguir'); atras(); atras()
avatar(); time.sleep(2); shot('02_perfil')
tap('Amigos', espera=4); shot('03_amigos_solicitud')
tap('Aceptar', espera=5); shot('04_aceptada')
tap('Añadir'); escribir(0, 'lucia'); tap('Buscar', desc=True, espera=5); shot('05_buscar')
tap('Enviar solicitud', espera=4); shot('06_enviada'); tap('Cerrar')
tap('Novedades', espera=3); shot('07_novedades')
tap('Amigos', i=1, espera=3)
tap('Laura Martín', espera=4); shot('08_laura'); scroll(); shot('09_laura_abajo')
tap('¿Y si hubiera', contiene=True, espera=15); shot('10_ysi'); tap('1 año', espera=12); shot('11_ysi_ano'); atras(); atras()
tap('Dani Ruiz', espera=4); shot('12_dani'); atras()
tap('Carmen Sanz', espera=4); shot('13_carmen'); atras(); atras()
tap('Privacidad entre amigos', espera=4); shot('14_privacidad')
tap('Mostrar mi rendimiento en %', espera=2); scroll(); shot('15_privacidad_abajo'); atras()
tap('Tu resumen semanal está listo', espera=25); shot('16_resumen'); atras()
# Modo oscuro
tap('Ajustes', espera=3); tap('Modo oscuro', espera=3); atras()
shot('17_perfil_oscuro')
tap('Amigos', espera=4); shot('18_amigos_oscuro')
tap('Laura Martín', espera=4); shot('19_laura_oscuro'); scroll(); shot('20_laura_abajo_oscuro')
tap('¿Y si hubiera', contiene=True, espera=12); shot('21_ysi_oscuro'); atras(); atras(); atras()
tap('Privacidad entre amigos', espera=4); shot('22_privacidad_oscuro'); atras()
tap('Tu resumen semanal está listo', espera=10); shot('23_resumen_oscuro')
