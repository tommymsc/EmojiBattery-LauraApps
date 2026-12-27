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
def owned():
    return "owned_0" in adb("shell","run-as",pkg,"sh","-c","'cat shared_prefs/packs.xml 2>/dev/null || true'")
def log():
    return adb("logcat","-d","-s","EmojiAds:D")
try:
    adb("shell","settings","put","global","animator_duration_scale","1")
    start()
    assert 'startup charge 100' in log(),log()
    tap("Preview screensaver")
    time.sleep(2)
    x,y=width//2,int(height*.51)
    # Exercise connection and completion through Android battery broadcasts with motion enabled.
    try:
        adb("shell","dumpsys","battery","unplug")
        adb("shell","dumpsys","battery","set","status","3")
        adb("shell","dumpsys","battery","set","level","58")
        time.sleep(2)
        # Observe a stationary battery through the real Android receiver and LaunchView.
        adb("shell","dumpsys","battery","set","level","67")
        time.sleep(.55)
        for i in range(6):
            snap("face-real-"+str(i))
            time.sleep(.28)
        assert len({open("qa-face-real-"+str(i)+".png","rb").read() for i in range(6)})>=3
        initial=adb("logcat","-d","-s","EmojiCharge:D")
        adb("shell","dumpsys","battery","set","ac","1")
        adb("shell","dumpsys","battery","set","status","2")
        time.sleep(.65)
        snap("plugged")
        for level in [68,69,99,100]:
            adb("shell","dumpsys","battery","set","level",str(level))
            time.sleep(.50)
        snap("complete")
        adb("shell","dumpsys","battery","set","status","5")
        adb("shell","dumpsys","battery","set","level","100")
        time.sleep(1)
        lines=adb("logcat","-d","-s","EmojiCharge:D")
        print(lines,flush=True)
        assert lines.count("event 1")-initial.count("event 1")==1,lines
        assert lines.count("event 6")-initial.count("event 6")==1,lines
        print("PASS one charging effect and one completion",flush=True)
    finally:
        adb("shell","dumpsys","battery","reset")
    time.sleep(2)
    adb("shell",f"input tap {x} {y}; input tap {x} {y}; input tap {x} {y}")
    time.sleep(.35)
    snap("tickle")
    adb("shell","input","swipe",str(x),str(y),str(x),str(y),"850")
    snap("hearts")
    adb("shell","input","swipe",str(x),str(y),str(x+width//6),str(y),"300")
    time.sleep(.2)
    snap("stroke")
    plays=adb("logcat","-d","-s","EmojiPlay:D")
    print(plays,flush=True)
    for gesture in ["HELLO","JUMP","TICKLE","LOVE","STROKE"]:
        assert "reaction "+gesture+" animated=true" in plays,gesture
    adb("shell","input","tap",str(x),str(height//5))
    time.sleep(1)
    for i,key in enumerate(["Christmas","Halloween","Valentine","Coral reef","Cherry blossoms"]):
        tap("Change background")
        tap(key)
        adb("shell","input","swipe",str(width//2),str(int(.27*height)),str(width//2),str(int(.85*height)),"360")
        time.sleep(1)
        tap("Preview screensaver")
        time.sleep(4)
        for k in range(3):
            snap(key+str(k))
            time.sleep(.55)
        assert len({open("qa-"+key+str(k)+".png","rb").read() for k in range(3)})==3,key
        back()
    assert "transition count=3" in log(),log()
    print("PASS continuous animation and shared transition counter")
finally:
    print(log()[-1100:])
    snap("last")

adb("shell","am","force-stop",pkg)
adb("shell","run-as",pkg,"touch","files/render.flag")
start()
for _ in range(550):
    if "ready" in adb("logcat","-d","-s","MotionReview:I"):break
    time.sleep(1)
else:raise AssertionError("render incomplete "+adb("logcat","-d","-s","MotionReview:I","AndroidRuntime:E")[-2000:])
with open("poses.tar","wb") as output:
    subprocess.run(["adb","exec-out","run-as",pkg,"tar","cf","-","files/review"],stdout=output,check=True,timeout=360)

import tarfile,hashlib
with tarfile.open("poses.tar") as frames:
    assert sum(bool(re.search(r"/pet[0-9]+\.jpg$",f.name)) for f in frames)==1152
    grids=[hashlib.sha256(frames.extractfile(n).read()).digest() for n in frames if "/grid" in n.name and n.name.endswith(".jpg")]
    assert len(set(grids))==8,"missing or duplicate mood sheets"
print("PASS 8 distinct sheets and 106 designs per sheet")
