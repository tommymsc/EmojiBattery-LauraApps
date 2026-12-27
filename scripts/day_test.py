"""Exercise gallery/editor navigation, real preview and both battery modes."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET

def adb(*args):
    return subprocess.run(["adb", *args], check=True, stdout=subprocess.PIPE,
                          stderr=subprocess.PIPE, text=True, timeout=45).stdout

def hierarchy():
    for attempt in range(4):
        try:
            adb("shell", "uiautomator", "dump", "/sdcard/emoji-window.xml")
            return ET.fromstring(adb("shell", "cat", "/sdcard/emoji-window.xml"))
        except (subprocess.SubprocessError, ET.ParseError):
            if attempt == 3:
                raise
            time.sleep(1)

# Let Android finish initial display configuration before measuring cold launch.
time.sleep(18)
adb("shell","locksettings","set-disabled","false")
adb("shell","wm","dismiss-keyguard")
adb("logcat","-c")
sizes = re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))
width, height = map(int, sizes[-1])

pkg='com.lauraapps.EmojiBatteryDIYWidgets.preview43'
def start():
    adb("shell","am","force-stop",pkg)
    adb("shell","am","start","-W","-a","android.intent.action.MAIN","-n",pkg+"/com.lauraapps.emojibattery.MainActivity","--ez","qa_skip_ads","true")
    time.sleep(1.6)
    snap("opening")
    time.sleep(5)
def snap(name):
    with open("qa-"+name+".png","wb") as file:
        subprocess.run(["adb","exec-out","screencap","-p"],stdout=file,check=True,timeout=30)
def back():
    adb("shell","input","keyevent","KEYCODE_BACK")
    time.sleep(1)
def tap(key,tries=4,up=False):
    for _ in range(tries):
        tree=hierarchy()
        for n in tree.iter('node'):
            if not any(key.lower() in n.get(k,'').lower() for k in ('text','content-desc')):continue
            a,b,c,d=map(int,re.findall(r'-?\d+',n.get('bounds')))
            b=max(b,0);d=min(d,height)
            if d-b<24:continue
            adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            time.sleep(1.2)
            return
        adb("shell","input","swipe",str(width//2),str(int((.34 if up else .72)*height)),str(width//2),str(int((.78 if up else .38)*height)),"460")
        time.sleep(1)
    raise AssertionError(key+" missing "+str([n.get('text') for n in tree.iter('node') if n.get('text')]))

def check(label):
    for _ in range(4):
        tree=hierarchy()
        if any(label in n.get("text","") for n in tree.iter("node")):return
        time.sleep(1)
    assert any(label in n.get('text','') for n in tree.iter('node')),str([n.get('text') for n in tree.iter('node')])
def prefs():
    return adb('shell','run-as',pkg,'cat','shared_prefs/style.xml')
def exact(label):
    for n in hierarchy().iter('node'):
        if n.get('text')==label and n.get("clickable")=="true":
            a,b,c,d=map(int,re.findall(r'-?\d+',n.get('bounds')))
            adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            time.sleep(1.3)
            return
    raise AssertionError(label+" is not clickable")
try:
    adb("shell","dumpsys","battery","unplug")
    adb("shell","dumpsys","battery","set","level","68")
    adb('shell','run-as',pkg,'mkdir','-p','shared_prefs')
    xml='<map><string name="tag">es</string></map>'
    subprocess.run(['adb','shell','run-as',pkg,'sh','-c',"'cat > shared_prefs/language.xml'"],input=xml.encode(),check=True)
    start()
    tap("Horario de la mascota")
    check("Tu fondo")
    exact("Por horario")
    for title,mood in [("Mañana","Saludo"),("Tarde","Actividad"),("Noche","Descanso"),("Madrugada","Sueño")]:
        exact(title)
        check(mood)
        snap("period-"+mood)
    exact("06:00")
    snap("clock")
    back()
    exact("Playa")
    tap("Halloween",up=True)
    tap("Ahorro de energía")
    exact("Cancelar")
    tap("Horario de la mascota")
    check("Tu fondo")
    exact("Por horario")
    check("Playa")
    exact("Playa")
    tap("Halloween",up=True)
    tap("Ahorro de energía")
    exact("Guardar")
    time.sleep(2)
    for pair in ['name="useSchedule" value="true"','name="scheduleEco" value="true"','name="periodScene1" value="2"']:
        assert pair in prefs(),prefs()
    adb("shell","dumpsys","battery","set","level","12")
    start()
    tap("Horario de la mascota")
    check("Halloween")
    check("Prioridad de batería baja")
    snap("low")
    exact("Todo el día")
    exact("Guardar")
    time.sleep(1)
    assert 'name="useSchedule" value="false"' in prefs(),prefs()
    print("PASS schedule preview, cancellation, cold restore, power saving, low battery and manual mode")
finally:
    snap("last")
    adb("shell","dumpsys","battery","reset")
    print(adb('logcat','-d','-s','AndroidRuntime:E')[-1500:])
