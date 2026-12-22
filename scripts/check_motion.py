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
def locate(key):
    tree=hierarchy()
    # Recover only from a known external launcher ANR; never dismiss an app ANR.
    if any(n.get("text") in ("Pixel Launcher isn't responding","Quickstep isn't responding","Quickstep isn’t responding") for n in tree.iter("node")):
        for n in tree.iter("node"):
            if n.get("resource-id")=="android:id/aerr_close":
                x1,y1,x2,y2=map(int,re.findall(r"-?\d+",n.get("bounds","")))
                adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
                print("Recovered from external Pixel Launcher ANR",flush=True)
                time.sleep(2)
                adb("shell","am","start","-W","-n","com.lauraapps.EmojiBatteryDIYWidgets/com.lauraapps.emojibattery.MainActivity","--ez","qa_skip_ads","true")
                tree=hierarchy()
                break
    for n in tree.iter("node"):
        if n.get("content-desc") != key:
            continue
        coords = re.findall(r"-?\d+", n.get("bounds", ""))
        if len(coords) != 4:
            continue
        x1,y1,x2,y2 = map(int,coords)
        x1,y1,x2,y2 = max(0,x1),max(0,y1),min(width,x2),min(height,y2)
        if x2-x1>10 and y2-y1>18:
            return n.get("text",""),(x1+x2)//2,(y1+y2)//2
    return None

def seek(key, direction="down", attempts=10):
    for _ in range(attempts):
        result=locate(key)
        if result:
            return result
        start,end=(int(height*.80),int(height*.30)) if direction=="down" else (int(height*.30),int(height*.80))
        adb("shell","input","swipe",str(width//2),str(start),str(width//2),str(end),"400")
        time.sleep(.7)
    raise AssertionError("Control not reachable: "+key)

def tap(key,direction="down"):
    _,x,y=seek(key,direction)
    adb("shell","input","tap",str(x),str(y))
    time.sleep(1)

adb("shell","am","force-stop","com.lauraapps.EmojiBatteryDIYWidgets")
adb("shell","am","start","-W","-n","com.lauraapps.EmojiBatteryDIYWidgets/com.lauraapps.emojibattery.MainActivity","--ez","qa_skip_ads","true")
with open("qa-opening.png","wb") as shot:
    time.sleep(1)
    subprocess.run(["adb","exec-out","screencap","-p"],stdout=shot,check=True,timeout=30)
# Wait for the initial gallery without swiping away from its top controls.
for attempt in range(15):
    if locate("settings_menu"):
        break
    time.sleep(2)
else:
    with open("qa-start-error.png","wb") as f:
        subprocess.run(["adb","exec-out","screencap","-p"],stdout=f,timeout=30)
    print(adb("shell","dumpsys","activity","activities"))
    print(ET.tostring(hierarchy(),encoding="unicode"))
    print(adb("logcat","-d","-t","300"))
    raise AssertionError("Initial gallery did not become ready")
events=adb("logcat","-d","-s","EmojiAds:D")
assert "opening window closed" in events, events
assert "app open request" not in events, events
def tap_label(label):
    for n in hierarchy().iter("node"):
        if n.get("text","").casefold()==label.casefold():
            x1,y1,x2,y2=map(int,re.findall(r"-?\d+",n.get("bounds","")))
            adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
            time.sleep(1)
            return
    raise AssertionError("Missing control: "+label)

def visible(label):
    return any(n.get("text","").casefold()==label.casefold() for n in hierarchy().iter("node"))

def check_tools():
    for label in ("Set up charging screensaver","Preview screensaver","Set battery wallpaper"):
        assert visible(label), "Requires scrolling: "+label

def snap(name):
    with open("qa-"+name+".png","wb") as file:
        subprocess.run(["adb","exec-out","screencap","-p"],stdout=file,check=True,timeout=30)

adb("shell","settings","put","global","animator_duration_scale","1")
adb("shell","dumpsys","battery","unplug")
adb("shell","dumpsys","battery","set","status","3")
adb("shell","dumpsys","battery","set","level","44")
time.sleep(1)
tap_label("Preview screensaver")
for i in range(5):snap("swim"+str(i))
adb("shell","dumpsys","battery","set","ac","1")
adb("shell","dumpsys","battery","set","status","2")
for i in range(5):snap("spark"+str(i))
adb("shell","settings","put","global","animator_duration_scale","0")
time.sleep(2)
for i in range(2):
    snap("still"+str(i))
    time.sleep(1)
adb("shell","dumpsys","battery","reset")
assert "FATAL EXCEPTION" not in adb("logcat","-d","-b","crash","-s","AndroidRuntime:E")
