"""Observe Google demo SDK callbacks without clicking creatives or simulating impressions."""
import subprocess, time
from pathlib import Path
import re, xml.etree.ElementTree as ET
pkg='com.lauraapps.EmojiBatteryDIYWidgets'
activity=pkg+'/com.lauraapps.emojibattery.MainActivity'
def adb(*args):
    return subprocess.check_output(['adb',*args],timeout=40,text=True)
def report():
    return adb('logcat','-d','-s','EmojiAds:D')
def wait_for(terms,seconds):
    until=time.monotonic()+seconds
    while time.monotonic()<until:
        if any(s in report() for s in terms):break
        time.sleep(1)
def shot(name):
    with Path('qa-demo-'+name+'.png').open('wb') as f:
        subprocess.run(['adb','exec-out','screencap','-p'],stdout=f,timeout=30,check=True)
def recover_launcher():
    # Only clear the emulator launcher ANR. Never dismiss app errors or touch ads.
    try:
        adb("shell","uiautomator","dump","/sdcard/window.xml")
        tree=ET.fromstring(adb("shell","cat","/sdcard/window.xml"))
    except (subprocess.SubprocessError,ET.ParseError):return
    if not any(n.get("text","").replace("’","'") in ("Pixel Launcher isn't responding","Quickstep isn't responding") for n in tree.iter("node")):return
    for n in tree.iter("node"):
        if n.get('resource-id')=='android:id/aerr_close':
            x,y,r,b=map(int,re.findall(r'\d+',n.get('bounds')))
            adb('shell','input','tap',str((x+r)//2),str((y+b)//2))
            print('Recovered external emulator launcher',flush=True)
            time.sleep(2)
            break
time.sleep(24)
recover_launcher()
for n in range(3):
    adb("logcat","-c")
    adb('shell','am','start','-W','-f','0x10008000','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-n',activity)
    wait_for(['app open impression','gallery visible'],25)
    logs=report()
    print(logs,flush=True)
    if 'app open impression' not in logs:
        assert 'app open presenting' not in logs
        time.sleep(12)
        continue
    assert 'gallery visible' not in logs
    time.sleep(6)
    shot('ad')
    for trial in range(4):
        adb("shell","uiautomator","dump","/sdcard/window.xml")
        root=ET.fromstring(adb("shell","cat","/sdcard/window.xml"))
        for node in root.iter('node'):
            if any(node.get(prop,'').strip().lower() in ('continue to app','continue to app ›','close ad') for prop in ('text','content-desc')):
                a,b,c,d=map(int,re.findall(r'\d+',node.get('bounds')))
                adb('shell','input','tap',str((a+c)//2),str((b+d)//2))
                break
        else:
            adb('shell','input','keyevent','KEYCODE_BACK')
        wait_for(['gallery visible'],4)
        if 'gallery visible' in report():break
    time.sleep(2)
    shot("after")
    logs=report()
    print(logs)
    assert logs.index("app open shown") < logs.index("app open dismissed") < logs.index("gallery visible")
    print("PASS: gallery only after demo dismissal")
    break
else:raise AssertionError('No demo ad observed')
