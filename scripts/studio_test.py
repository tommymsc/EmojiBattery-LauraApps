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
            b=max(b,0);d=min(d,height)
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
    return adb('shell','run-as',pkg,'cat','shared_prefs/style.xml')
try:
    adb('push','app/src/main/assets/scenes/reef.webp','/sdcard/Download/StudioReef.webp')
    adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file:///sdcard/Download/StudioReef.webp")
    start()
    tap("edit_selected_mascot")
    tap("Advanced editor")
    check("Size")
    snap("01-pet")
    tap("Pet only")
    snap("02-solo")
    tap("Undo")
    tap("Frame")
    check("Opacity")
    tap("Border")
    snap("03-frame")
    tap("Percentage")
    tap("Light badge")
    snap("04-badge")
    tap("Cancel")
    tap("Advanced editor")
    tap("Percentage")
    assert any(n.get("text")=="Dark badge" and n.get("selected")=="true" for n in hierarchy().iter("node"))
    tap("Text only")
    tap("Background")
    tap("Coral reef")
    snap("05-reef")
    tap("Save")
    time.sleep(1)
    assert 'name="studio8" value="2"' in prefs() and 'name="season" value="4"' in prefs(),prefs()
    tap("Advanced editor")
    tap("Reset")
    check("Classic")
    tap("Undo")
    check("Coral reef")
    tap("Background")
    tap("Choose a photo")
    time.sleep(2)
    snap("06-picker")
    if not any("StudioReef" in n.get("text","") for n in hierarchy().iter("node")):
        tap("Show roots")
        tap("Downloads")
    tap("StudioReef")
    check("Zoom")
    slide("Zoom")
    slide("Crop horizontally")
    snap("07-photo")
    tap("Save")
    time.sleep(1)
    assert 'name="studio9" value="100"' not in prefs(),prefs()
    assert 'name="season" value="6"' in prefs() and '.jpg' in prefs(),prefs()
    start()
    tap("edit_selected_mascot")
    tap("Advanced editor")
    check("My photo")
    snap("08-restored")
    tap("Reset")
    tap("Save")
    time.sleep(1)
    assert '.jpg' not in prefs() and 'name="season" value="0"' in prefs(),prefs()
    remaining=adb('shell','run-as',pkg,'ls','no_backup/backgrounds')
    assert '.jpg' not in remaining,remaining
    adb("shell","am","force-stop",pkg)
    xml='<map><string name="tag">es</string></map>'
    subprocess.run(['adb','shell','run-as',pkg,'sh','-c',"'cat > shared_prefs/language.xml'"],input=xml.encode(),check=True)
    start()
    if any("ahora no" in n.get("text","").lower() for n in hierarchy().iter("node")):
        tap("Ahora no")
    tap("edit_selected_mascot")
    tap("Editor avanzado")
    check("Tamaño")
    slide("Tamaño")
    snap("09-mascota")
    tap("Fondo")
    tap("Halloween")
    snap("10-fondo")
    tap("Marco")
    slide("Opacidad")
    snap("11-marco")
    tap("Porcentaje")
    tap("Fondo claro")
    snap("12-porcentaje")
    tap("Cancelar")
finally:
    snap("last")
    print(adb("logcat","-d","-s","AndroidRuntime:E")[-1800:])
