"""Validate actual export, cancellation and Android chooser."""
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
def tap(key,tries=8):
    for _ in range(tries):
        tree=hierarchy()
        for n in tree.iter('node'):
            if not any(key.lower() in n.get(k,'').lower() for k in ('text','content-desc')):continue
            a,b,c,d=map(int,re.findall(r'-?\d+',n.get('bounds')))
            b=max(b,0);d=max(b,d)
            if d-b<24:continue
            adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            time.sleep(1.2)
            return
        adb("shell","input","swipe",str(width//2),str(int(.72*height)),str(width//2),str(int(.38*height)),"460")
        time.sleep(1)
    raise AssertionError(key+" missing "+str([n.get('text') for n in tree.iter('node') if n.get('text')]))

def check(label):
    for _ in range(12):
        tree=hierarchy()
        if any(label in n.get('text','') for n in tree.iter('node')):return
        time.sleep(.5)
    assert any(label in n.get('text','') for n in tree.iter('node')),str([n.get('text') for n in tree.iter('node')])

def read(name):
    return adb("shell","run-as",pkg,"cat","shared_prefs/"+name+".xml")
def seed(name,xml):
    subprocess.run(['adb','shell','run-as',pkg,'sh','-c',"'cat > shared_prefs/"+name+".xml'"],input=xml.encode(),check=True)
def top():
    for _ in range(4):
        adb("shell","input","swipe","540","540","540","1900","250")
    time.sleep(1)
try:
    adb("shell","run-as",pkg,"mkdir","-p","shared_prefs")
    seed("language",'<map><string name="tag">es</string></map>')
    adb("shell","dumpsys","battery","unplug")
    adb("shell","dumpsys","battery","set","status","3")
    adb("shell","dumpsys","battery","set","level","62")
    adb("shell","svc","wifi","disable")
    adb("shell","svc","data","disable")
    start()
    tap("edit_selected_mascot")
    tap("Compartir diseño")
    check("PNG")
    snap("image")
    def pull(ext):
        files=adb("shell","run-as",pkg,"ls","cache/designs").split()
        matches=[s for s in files if s.endswith(ext)]
        assert len(matches)==1,files
        with open("design."+ext,"wb") as f:
            subprocess.run(["adb","exec-out","run-as",pkg,"cat","cache/designs/"+matches[0]],stdout=f,check=True)
    pull("png")
    tap("Compartir imagen")
    snap("chooser")
    assert "ChooserActivity" in adb("shell","dumpsys","activity","activities")
    back()
    # Query bounds before encoding. A fresh dump waits for the progress text
    # to stop changing, by which point fast devices have completed the movie.
    tree=hierarchy()
    def center(label):
        n=next(n for n in tree.iter('node') if label in n.get('text',''))
        a,b,c,d=map(int,re.findall(r'-?\d+',n.get('bounds')))
        return f"{(a+c)//2} {(b+d)//2}"
    create=center("Crear video")
    cancel=center("Compartir imagen")
    adb("shell",f"input tap {create}; sleep 0.35; input tap {cancel}")
    time.sleep(1)
    check("PNG")
    tap("Crear video")
    for _ in range(75):
        tree=hierarchy()
        if any("MP4" in n.get("text","") for n in tree.iter("node")):break
        time.sleep(2)
    check("MP4")
    snap("movie")
    pull("mp4")
    tap("Compartir video")
    snap("video-chooser")
    assert "ChooserActivity" in adb("shell","dumpsys","activity","activities")
    back()
    tap("Volver a la imagen")
    check("PNG")
    tap("Guardar una copia")
    snap("save")
    assert "documentsui" in adb("shell","dumpsys","activity","activities").lower()
    back()
    adb("shell","am","force-stop",pkg)
    adb("shell","run-as",pkg,"mkdir","-p","no_backup/backgrounds")
    subprocess.run(["adb","shell","run-as",pkg,"sh","-c","'cat > no_backup/backgrounds/photo123.jpg'"],
                   input=open("design.png","rb").read(),check=True)
    seed("style",'<map><int name="season" value="6"/><string name="portraitFile">photo123.jpg</string></map>')
    start()
    tap("edit_selected_mascot")
    tap("Compartir diseño")
    check("¿Incluir tu foto?")
    snap("privacy")
    tap("Usar clásico")
    check("PNG")
    assert 'name="season" value="6"' in read("style")
    tap("Volver al editor")
    tap("Compartir diseño")
    check("¿Incluir tu foto?")
    tap("Incluir foto")
    check("PNG")
    snap("photo")
    print("PASS image, cancel, video, chooser, document picker and personal photo choice")
finally:
    if not __import__('os').path.exists("design.mp4"):
        try:pull("mp4")
        except Exception:pass
    print(adb('logcat','-d','-s','EmojiExport:W','AndroidRuntime:E')[-2200:])
    snap("last")
    adb("shell","svc","wifi","enable")
    adb("shell","svc","data","enable")
    adb("shell","dumpsys","battery","reset")
    print(adb('logcat','-d','-s','AndroidRuntime:E')[-1300:])
