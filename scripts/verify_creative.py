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
time.sleep(30)
recover_launcher()
for attempt in range(1):
    adb('shell','am','force-stop',pkg)
    assert 'Success' in adb('shell','pm','clear',pkg)
    adb('logcat','-c')
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-n',activity)
    wait_for(['app open impression','opening window closed','gallery visible'],34)
    time.sleep(1)
    shot('cold'+str(attempt))
    logs=report()
    print(logs,flush=True)
    if 'app open impression' not in logs:
        wait_for(['app open cached','app open unavailable'],20)
        print(report(),flush=True)
        print(adb("logcat","-d","-s","Ads:I"),flush=True)
    assert logs.count('app open impression')==1, "Missing first-launch impression"
    assert logs.count('app open presenting')==1
    assert 'app open cache hit' not in logs and 'app open timeout' not in logs
    assert 'gallery visible' not in logs.split('app open impression')[0]
    for i in range(4):
        time.sleep(4)
        shot('later'+str(i))
        print(report(),flush=True)
        print(adb('shell','dumpsys','window','windows').split('mCurrentFocus=')[-1][:200],flush=True)
        if 'gallery visible' in report():break
    if 'gallery visible' not in report():adb('shell','input','keyevent','KEYCODE_BACK')
    print(adb("logcat","-d","-s","Ads:I","chromium:W")[-3500:],flush=True)
    wait_for(['gallery visible'],10)
    if 'gallery visible' in report():
        wait_for(['banner impression','banner load failed'],12)
        shot('gallery'+str(attempt))
        logs=report()
        print(logs,flush=True)
        assert 'app open dismissed' in logs.split('gallery visible')[0]
        assert 'app open presenting' not in logs.split('gallery visible')[1]
    assert 'FATAL EXCEPTION' not in adb('logcat','-d','-b','crash','-s','AndroidRuntime:E')
