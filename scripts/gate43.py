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
def tap(key,tries=8):
    for _ in range(tries):
        tree=hierarchy()
        if any(n.get("text","").replace("’","'") in ("Quickstep isn't responding","Pixel Launcher isn't responding") for n in tree.iter("node")):
            close=next(n for n in tree.iter("node") if n.get("resource-id")=="android:id/aerr_close")
            a,b,c,d=map(int,re.findall(r'-?\d+',close.get('bounds')))
            adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            time.sleep(2)
            continue
        for n in tree.iter('node'):
            if not any(key.lower() in n.get(k,'').lower() for k in ('text','content-desc')):continue
            a,b,c,d=map(int,re.findall(r'-?\d+',n.get('bounds')))
            b=max(b,0);d=max(b,d)
            if d-b<24:continue
            adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            time.sleep(1.2)
            return
        # Returning from the editor requires its top action even after focus/IME scroll.
        if key=="back_to_gallery":
            adb("shell","input","swipe",str(width//7),str(int(.32*height)),str(width//7),str(int(.81*height)),"380")
        else:
            adb("shell","input","swipe",str(width//2),str(int(.72*height)),str(width//2),str(int(.38*height)),"460")
        time.sleep(1)
    raise AssertionError(key+" missing "+str([n.get('text') for n in tree.iter('node') if n.get('text')]))

def check(label):
    tree=hierarchy()
    assert any(label in n.get('text','') for n in tree.iter('node')),str([n.get('text') for n in tree.iter('node')])

def read(name):
    return adb("shell","run-as",pkg,"cat","shared_prefs/"+name+".xml")
def seed(name,xml):
    subprocess.run(['adb','shell','run-as',pkg,'sh','-c',"'cat > shared_prefs/"+name+".xml'"],input=xml.encode(),check=True)
def top():
    for _ in range(4):
        adb("shell","input","swipe","540","540","540","1900","250")
    time.sleep(1)
def logs():
    return adb('logcat','-d','-s','EmojiAds:D')
def wait_for(key):
    for _ in range(55):
        if key in logs():return
        time.sleep(1)
    raise AssertionError(logs())
adb("shell","run-as",pkg,"mkdir","-p","shared_prefs")
seed("welcome",'<map><boolean name="done" value="true"/></map>')
adb('shell','am','start','-W','-a','android.intent.action.VIEW','-n',pkg+'/com.lauraapps.emojibattery.MainActivity')
time.sleep(8)
tap('edit_selected_mascot')
wait_for("interstitial loaded")
tap("back_to_gallery")
assert "interstitial shown" not in logs()
tap('edit_selected_mascot')
wait_for("interstitial shown")
assert logs().index("transition count=3")<logs().index("interstitial shown")
print(logs())
snap("interstitial")
