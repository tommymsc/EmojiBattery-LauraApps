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
def tap(key,tries=4):
    for _ in range(tries):
        tree=hierarchy()
        for n in tree.iter('node'):
            if not any(key.lower() in n.get(k,'').lower() for k in ('text','content-desc')):continue
            a,b,c,d=map(int,re.findall(r'-?\d+',n.get('bounds')))
            b=max(b,0)
            if d-b<24:continue
            adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            time.sleep(1.2)
            return
        adb("shell","input","swipe",str(width//2),str(int(.72*height)),str(width//2),str(int(.38*height)),"460")
        time.sleep(1)
    raise AssertionError(key+" missing "+str([n.get('text') for n in tree.iter('node') if n.get('text')]))

def check(label):
    tree=hierarchy()
    assert any(label in n.get('text','') for n in tree.iter('node')),str([n.get('text') for n in tree.iter('node')])
def slide(name):
    for n in hierarchy().iter('node'):
        if n.get('content-desc')==name:
            a,b,c,d=map(int,re.findall(r'-?\d+',n.get('bounds')))
            adb("shell","input","swipe",str((a+c)//2),str((b+d)//2),str((a+3*c)//4),str((b+d)//2),"550")
            time.sleep(1)
            return
    raise AssertionError(name)
def prefs():
    return adb('shell','run-as',pkg,'cat','shared_prefs/widget_layout.xml')
def verifyPet():
    nodes=list(hierarchy().iter("node"))
    assert any("63%" in n.get("content-desc","") for n in nodes),[n.get("content-desc") for n in nodes]
try:
    adb("shell","dumpsys","battery","unplug")
    adb("shell","dumpsys","battery","set","level","63")
    adb('shell','run-as',pkg,'mkdir','-p','shared_prefs')
    xml='<map><string name="tag">es</string></map>'
    subprocess.run(['adb','shell','run-as',pkg,'sh','-c',"'cat > shared_prefs/language.xml'"],input=xml.encode(),check=True)
    start()
    snap("access")
    tap("Widgets ·")
    tap("1×1")
    verifyPet()
    snap("mini")
    tap("2×2")
    tap("Reloj")
    tap("Fecha")
    verifyPet()
    snap("square")
    tap("4×1")
    slide("Transparencia")
    verifyPet()
    snap("wide")
    for i in range(3):assert "companion "+str(i) in adb("logcat","-d","-s","WidgetCheck:I")
    tap("Guardar")
    assert 'name="last" value="2"' in prefs(),prefs()
    assert 'name="clear2" value="0"' not in prefs(),prefs()
    tap("Widgets ·")
    tap("Reloj")
    tap("Cancelar")
    assert 'name="clock2" value="true"' in prefs(),prefs()
    tap("Widgets ·")
    button=next(n for n in hierarchy().iter('node') if 'widget  ·  4×1' in n.get('text','').lower())
    print("Action",button.attrib)
    a,b,c,d=map(int,re.findall(r'-?\d+',button.get('bounds')))
    adb('shell','input','tap',str((a+c)//2),str((b+d)//2))
    time.sleep(3)
    snap("pin")
    nodes=list(hierarchy().iter("node"))
    labels=[n.get("text","") for n in nodes if n.get("text")]
    print("Launcher response",labels[:12])
    assert not any('Añadir widget  ·' in s for s in labels),labels
    add=next(n for n in nodes if n.get("text","").lower() in ("add automatically","add to home screen","add"))
    a,b,c,d=map(int,re.findall(r'-?\d+',add.get("bounds")))
    adb('shell','input','tap',str((a+c)//2),str((b+d)//2))
    time.sleep(6)
    snap("launcher")
    widgets=adb("shell","dumpsys","appwidget")
    bindings=[s for s in widgets.splitlines() if 'WideWidgetProvider' in s]
    print(bindings[:6])
    assert len(bindings)>=2,bindings
    for attempt in range(3):
        if any("63%" in n.get("content-desc","") for n in hierarchy().iter("node")):break
        if attempt==0:adb("shell","input","keyevent","KEYCODE_HOME")
        else:adb("shell","input","swipe","890","1120","140","1120","350")
        time.sleep(2)
    snap("installed")
    verifyPet()
    adb("shell","dumpsys","battery","set","level","14")
    time.sleep(10)
    adb("shell","cmd","statusbar","collapse")
    time.sleep(2)
    snap("changed")
    assert any("14%" in n.get("content-desc","") for n in hierarchy().iter("node"))
    print("Battery data", [n.get("content-desc") for n in hierarchy().iter("node") if '%' in n.get("content-desc","")])
    print("PASS all three RemoteViews, transparency, save and cancel")
finally:
    snap("last")
    adb("shell","dumpsys","battery","reset")
    print(adb("logcat","-d","-s","AndroidRuntime:E","RemoteViews:E")[-1600:])
