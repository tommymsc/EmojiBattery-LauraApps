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
                adb("shell","am","start","-W","-n","com.lauraapps.EmojiBatteryDIYWidgets.preview43/com.lauraapps.emojibattery.MainActivity","--ez","qa_skip_ads","true")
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

adb("shell","am","force-stop","com.lauraapps.EmojiBatteryDIYWidgets.preview43")
adb("shell","dumpsys","battery","unplug")
adb("shell","dumpsys","battery","set","status","3")
adb("shell","dumpsys","battery","set","level","17")
cold_start=time.monotonic()
adb("shell","am","start","-W","-n","com.lauraapps.EmojiBatteryDIYWidgets.preview43/com.lauraapps.emojibattery.MainActivity","--ez","qa_skip_ads","true")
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
menu_ready=time.monotonic()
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

snap("home")
tap_label("Lock screen")
snap("direct-lock")
tap_label("Lock only")
for _ in range(20):
    if "level=17" in adb("logcat","-d","-s","EmojiLock:D"):break
    time.sleep(1)
else:raise AssertionError("Android did not confirm lock wallpaper")
applied=time.monotonic()
timing=f"Lock only, two taps, QA without ads. Cold launch {applied-cold_start:.2f}s, from menu {applied-menu_ready:.2f}s"
print(timing,flush=True)
with open("qa-timing.txt","w") as out:out.write(timing)
print(adb("logcat","-d","-s","EmojiLock:D"),flush=True)
check_tools()
labels={" ".join(n.get("text","").split()) for n in hierarchy().iter("node")}
assert {"Change background","Change emoji","✦ Premium emojis","Mini pet","Apply","Edit pet"} <= labels,labels
tap_label("Apply")
assert visible("Home screen widget")
tap_label("Lock screen")
assert not visible("Live fill and percentage")
assert visible("Live") and visible("Lock only")
tap_label("Cancel")
adb("shell","input","keyevent","KEYCODE_SLEEP")
time.sleep(2)
adb("shell","input","keyevent","KEYCODE_WAKEUP")
time.sleep(2)
snap("lock-wake")
adb("shell","wm","dismiss-keyguard")
time.sleep(2)
adb("shell","dumpsys","battery","set","level","85")
adb("shell","dumpsys","battery","set","status","2")
for _ in range(20):
    if "level=85" in adb("logcat","-d","-s","EmojiLock:D"):break
    time.sleep(1)
else:raise AssertionError("Lock wallpaper refresh missing")
time.sleep(2)
adb("shell","input","keyevent","KEYCODE_SLEEP")
time.sleep(2)
adb("shell","input","keyevent","KEYCODE_WAKEUP")
time.sleep(3)
snap("lock-85")
adb("shell","wm","dismiss-keyguard")
adb("shell","dumpsys","battery","reset")
time.sleep(3)
adb("shell","locksettings","set-disabled","true")
time.sleep(1)
tap_label("Set up charging screensaver")
adb("shell","input","keyevent","KEYCODE_BACK")
time.sleep(1)
adb("shell","dumpsys","battery","unplug")
adb("shell","dumpsys","battery","set","level","6")
time.sleep(3)
tap_label("Preview screensaver")
time.sleep(2)
snap("dream")
adb("shell","dumpsys","battery","set","level","82")
time.sleep(2)
snap("dream82")
adb("shell","input","keyevent","KEYCODE_BACK")
time.sleep(1)
adb("shell","dumpsys","battery","reset")
time.sleep(3)
tap_label("Set battery wallpaper")
def wait_render():
    for attempt in range(8):
        if any(n.get("resource-id")=="android:id/button1" and n.get("enabled")=="true" for n in hierarchy().iter("node")):
            return
        time.sleep(1)
    raise AssertionError("Wallpaper preview unavailable")
assert visible("Live fill and percentage")
wait_render()
snap("live-level")
try:
    adb("shell","dumpsys","battery","unplug")
    adb("shell","dumpsys","battery","set","status","3")
    for level,color in ((17,"red"),(85,"green")):
        adb("shell","dumpsys","battery","set","level",str(level))
        time.sleep(2)
        snap("live-"+color)
finally:
    adb("shell","dumpsys","battery","reset")
tap_label("Live fill and percentage")
wait_render()
assert visible("Lock only")
snap("static-lock")
adb("shell","input","keyevent","KEYCODE_BACK")
time.sleep(1)
check_tools()

tap("settings_menu","up")
snap("settings")
assert visible("Rate on Google Play")
tap_label("Quick guide")
tap_label("Next")
tap_label("Previous")
tap_label("Close guide")
tap("settings_menu","up")
tap_label("Quick guide")
tap_label("Next")
tap_label("Next")
tap_label("Got it")
assert not visible("Next")
adb("shell","input","keyevent","KEYCODE_BACK")
time.sleep(2)
snap("exit")
assert visible("Exit Emoji Battery?")
adb("shell","input","keyevent","KEYCODE_BACK")
time.sleep(1)
assert not visible("Exit Emoji Battery?")
tap("Charging effects · Energy")
for fx in ["Lightning","Rings","Hearts","Magic wings","Off","Energy"]:
    tap(fx)
    assert "✓" in seek(fx)[0],fx
snap("effects")
tap("Preview at 100%")
snap("effect-full")
tap("Rings")
tap_label("Save")
tap("Charging effects · Rings")
assert "✓" in seek("Rings")[0]
tap("Off")
tap_label("Cancel")
assert locate("Charging effects · Rings")
print("PASS charging styles, simulated full, save and cancel",flush=True)
tap("edit_selected_mascot","up")
adb("shell","input","keyevent","KEYCODE_BACK")
time.sleep(1)
assert locate("edit_selected_mascot")
assert not visible("Next")
tap("edit_selected_mascot","up")
assert locate("back_to_gallery"), "Editor did not open"
assert not visible("Set battery wallpaper"), "Editor duplicates Home shortcuts"
assert locate("battery_status"), "Editor should open directly on preview"
snap("editor")
tap_label("Apply")
for option in ("Set battery wallpaper","Lock screen","Home screen widget","Set up charging screensaver","Preview screensaver","Mini pet"):
    assert visible(option),option
snap("apply-options")
tap_label("Lock screen")
assert visible("Lock only")
tap_label("Cancel")
assert visible("Play") and visible("Move")
tap_label("Apply")
tap_label("Set battery wallpaper")
assert visible("Live fill and percentage")
tap_label("Cancel")
assert visible("Apply") and locate("back_to_gallery")
print("PASS editor apply options, lock and wallpaper dialogs, return to pet",flush=True)
def action_text(prefix):
    return next(n.get("text") for n in hierarchy().iter("node") if n.get("text","").startswith(prefix))
tap_label(action_text("Move"))
hero=next(n for n in hierarchy().iter("node") if n.get("content-desc","").startswith("Emoji Battery • "))
a,b,c,d=map(int,re.findall(r"-?\d+",hero.get("bounds")))
cx,cy=(a+c)//2,(b+d)//2
adb("shell","input","swipe",str(cx),str(cy),str(cx+int((d-b)*.12)),str(cy-15),"340")
time.sleep(.5)
assert "saved 62.0" in adb("logcat","-d","-s","EmojiPlay:D")
snap("moved")
tap_label("Center")
assert "saved 0.0 0.0" in adb("logcat","-d","-s","EmojiPlay:D")
tap_label("Done")
tap_label("Play")
tap_label(action_text("Jump ·"))
assert "reaction JUMP" in adb("logcat","-d","-s","EmojiPlay:D")
print("PASS editor drag, center and menu gesture",flush=True)
slider=next(n for n in hierarchy().iter("node") if n.get("class")=="android.widget.SeekBar")
left,top,right,bottom=map(int,re.findall(r"-?\d+",slider.get("bounds")))
for end,expected in [(left+2,"Sweet dreams"),(right-2,"Fully charged!")]:
    adb("shell","input","swipe",str((left+right)//2),str((top+bottom)//2),str(end),str((top+bottom)//2),"480")
    time.sleep(1)
    assert visible(expected),expected
    snap("sleep" if end==left+2 else "full")
print("PASS mood slider endpoints",flush=True)
tap("REAL","up")
assert not any(n.get("content-desc","").startswith("battery_preview_") for n in hierarchy().iter("node"))
assert "✓" in seek("automatic_battery_mode","down")[0]
tap("Mint","down")
assert "✓" in seek("Mint","up")[0], "Palette did not apply"
assert not locate("fixed_battery_mode") and not locate("battery_preview_15")
# Return to live battery and verify actual Android broadcasts, not just simulated buttons.
try:
    adb("shell","dumpsys","battery","unplug")
    adb("shell","dumpsys","battery","set","status","3")
    for level in (82, 19, 7, 63):
        adb("shell","dumpsys","battery","set","level",str(level))
        status=seek("battery_status","up")
        for attempt in range(10):
            if str(level)+"%" in status[0]:
                break
            time.sleep(2)
            status=seek("battery_status","up")
        assert str(level)+"%" in status[0], f"Live battery mismatch: expected {level}%, got {status[0]}"
    adb("logcat","-c")
    adb("shell","dumpsys","battery","set","ac","1")
    adb("shell","dumpsys","battery","set","status","2")
    for attempt in range(10):
        if "Charging" in seek("battery_status","up")[0]:
            break
        time.sleep(2)
    else:
        raise AssertionError("Charging state not updated")
finally:
    adb("shell","dumpsys","battery","reset")
# Capture selected theme then switch language while the editor is open.
seek("automatic_battery_mode","down")
selected=[n.get("content-desc","") for n in hierarchy().iter("node") if n.get("content-desc","").startswith("selected_mascot_")]
# The selected title may be just above the visible preview controls.
if not selected:
    adb("shell","input","swipe",str(width//2),str(int(height*.3)),str(width//2),str(int(height*.65)),"350")
    time.sleep(.5)
    selected=[n.get("content-desc","") for n in hierarchy().iter("node") if n.get("content-desc","").startswith("selected_mascot_")]
assert selected, "Selected mascot title missing"
tap("settings_menu","up")
tap_label("Language")
def pick_language(label):
    for n in hierarchy().iter("node"):
        if n.get("text")==label:
            x1,y1,x2,y2=map(int,re.findall(r"\d+",n.get("bounds","")))
            adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
            time.sleep(2)
            return
    raise AssertionError("Language missing: "+label)
pick_language("Español")
assert "Volver" in seek("back_to_gallery","up")[0], "Language change left editor"
assert seek(selected[0],"down"), "Selected mascot changed"
snap("spanish")
tap("settings_menu","up")
tap_label("Idioma")
pick_language("English")
assert "Back to gallery" in seek("back_to_gallery","up")[0]
tap("back_to_gallery","up")
assert seek("edit_selected_mascot","up"), "Gallery did not reopen"
assert adb("shell","pidof","com.lauraapps.EmojiBatteryDIYWidgets.preview43").strip(), "App stopped"
print("PASS: gallery/editor navigation, automatic mode, preview slider, return to gallery")

pkg="com.lauraapps.EmojiBatteryDIYWidgets.preview43"
for use in (2,3,4):
    adb("shell","am","force-stop",pkg)
    adb("shell","am","start","-W","-n",pkg+"/com.lauraapps.emojibattery.MainActivity","--ez","qa_skip_ads","true")
    time.sleep(15)
    snap("launch-"+str(use))
    assert visible("Not now")== (use==3), "Unexpected review prompt on launch "+str(use)
    if use==3:
        snap("third-launch")
        tap_label("Not now")
    assert locate("settings_menu")
print("PASS: review prompt appears once on third launch")
