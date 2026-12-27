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
# This job runs only on the debug APK with a Google sample rewarded unit.
from pathlib import Path
assert 'ca-app-pub-3940256099942544/5224354917' in Path('app/build.gradle').read_text()
adb('shell','settings','put','secure','immersive_mode_confirmations','confirmed')
def logs():
    return adb('logcat','-d','-s','EmojiAds:D')
def wait_for(key,timeout):
    for _ in range(timeout):
        if key in logs():return True
        time.sleep(1)
    return False
try:
    adb('shell','am','start','-W','-a','android.intent.action.VIEW','-n',pkg+'/com.lauraapps.emojibattery.MainActivity')
    # Isolate the reward flow from the independent launcher-ad tests.
    assert wait_for('SDK ready',40),logs()
    time.sleep(2)
    tap('Daily rewards')
    tap('Claim free')
    tap('Optional halo')
    choices=[n for n in hierarchy().iter('node') if n.get('resource-id')=='android:id/button1']
    assert choices,'Missing opt-in'
    a,b,c,d=map(int,re.findall(r'-?\d+',choices[0].get("bounds")))
    adb('shell','input','tap',str((a+c)//2),str((b+d)//2))
    assert wait_for('halo ad shown',24),logs()
    assert wait_for('halo reward earned',95),logs()
    time.sleep(2)
    prefs=read('daily_rewards')
    assert 'name="halos" value="1"' in prefs and 'name="count" value="1"' in prefs,prefs
    assert logs().count('halo reward earned')==1
    adb('shell','am','force-stop',pkg)
    start()
    tap('Daily rewards')
    check('Use halo')
    snap('earned')
    tap('Use halo')
    time.sleep(1)
    assert 'name="halo" value="1"' in read('style')
    snap('equipped')
    print('PASS demo reward callback, persistence and equip')
finally:
    print(logs()[-1350:])
    snap('last')
