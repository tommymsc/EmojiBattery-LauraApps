"""Observe Google demo SDK callbacks without clicking creatives or simulating impressions."""
import subprocess, time
from pathlib import Path
import re, xml.etree.ElementTree as ET
pkg='com.lauraapps.EmojiBatteryDIYWidgets.preview43'
activity=pkg+'/com.lauraapps.emojibattery.MainActivity'
def adb(*args):
    return subprocess.check_output(['adb',*args],timeout=40,text=True)
def report():
    return adb('logcat','-d','-s','EmojiAds:D')
def wait_for(terms,seconds):
    until=time.monotonic()+seconds
    while time.monotonic()<until:
        snapshot=report()
        if any(s in snapshot for s in terms):break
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
import sys
time.sleep(35)
# Test the Android 13 first-use dialog and the Android 15 post-tutorial state separately.
if sys.argv[1]=='35':
    adb('shell','settings','put','secure','immersive_mode_confirmations','confirmed')

recover_launcher()
for attempt in range(2):
    adb('shell','am','force-stop',pkg)
    assert 'Success' in adb('shell','pm','clear',pkg)
    adb('logcat','-c')
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-n',activity)
    wait_for(['gallery visible'],12)
    assert 'gallery visible' in report() and 'app open presenting' not in report(),report()
    adb('shell','am','force-stop',pkg)
    adb('logcat','-b','events','-c')
    adb('logcat','-c')
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-n',activity)
    time.sleep(2)
    shot('opening'+str(attempt))
    wait_for(['app open impression','opening window closed','gallery visible'],34)
    time.sleep(1)
    shot('cold'+str(attempt))
    logs=report()
    print(logs,flush=True)
    if 'app open impression' not in logs:
        wait_for(['app open cached','app open unavailable'],8)
        assert 'gallery visible' in report() and 'app open presenting' not in report(),report()
        print('PASS no late overlay',report(),flush=True)
        continue
    assert logs.index('startup charge 100') < logs.index('app open presenting'), logs
    assert logs.count('app open impression')==1, "Missing eligible launch impression"
    assert logs.count('app open presenting')==1
    assert logs.index('SDK ready')<logs.index('app open request')
    assert 'app open cache hit' not in logs and 'app open timeout' not in logs
    assert 'gallery visible' not in logs.split('app open impression')[0]
    time.sleep(6)
    shot('creative'+str(attempt))
    time.sleep(1)
    events=adb('logcat','-d','-b','events','-s','am_anr:I')
    print(events,flush=True)
    assert pkg not in events, "ANR during opening"
    if sys.argv[1]=='33':
        try:
            adb('shell','uiautomator','dump','/sdcard/immersive.xml')
            root=ET.fromstring(adb('shell','cat','/sdcard/immersive.xml'))
            if any(n.get('text')=='Viewing full screen' for n in root.iter('node')):
                for n in root.iter('node'):
                    if n.get('text')=='Got it' and n.get('package') in ['android','com.android.systemui']:
                        x,y,r,b=map(int,re.findall(r'\d+',n.get('bounds')))
                        adb('shell','input','tap',str((x+r)//2),str((y+b)//2))
                        break
        except (ET.ParseError,subprocess.SubprocessError):pass
    adb('shell','input','keyevent','KEYCODE_BACK')
    wait_for(['gallery visible'],10)
    if 'gallery visible' in report():
        wait_for(['banner impression','banner load failed'],12)
        shot('gallery'+str(attempt))
        logs=report()
        print(logs,flush=True)
        assert 'app open dismissed' in logs.split('gallery visible')[0]
        assert 'app open presenting' not in logs.split('gallery visible')[1]
    assert 'FATAL EXCEPTION' not in adb('logcat','-d','-b','crash','-s','AndroidRuntime:E')

# Isolated emulator, restore connectivity regardless of outcome.
adb('shell','am','force-stop',pkg)
adb('shell','cmd','connectivity','airplane-mode','enable')
try:
    adb('shell','svc','wifi','disable')
    time.sleep(4)
    adb('logcat','-c')
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-n',activity)
    wait_for(['gallery visible'],12)
    result=report()
    print(result,flush=True)
    assert 'gallery visible' in result and 'app open presenting' not in result,result
finally:
    adb('shell','cmd','connectivity','airplane-mode','disable')
    adb('shell','svc','wifi','enable')
