"""Drives the real app on an emulator and saves Google Play screenshots (1080x1920)."""
import os, re, subprocess, time, urllib.request
PKG = 'com.lon3wolf2k.cmt'
def sh(*a, **k): return subprocess.run(['adb', *a], capture_output=True, **k).stdout
def shell(c): return sh('shell', c).decode(errors='replace')
os.makedirs('shots', exist_ok=True)
print(sh('install', '-r', '-g', 'app/build/outputs/apk/debug/app-debug.apk'))
shell('wm size 1080x1920'); shell('wm density 420')
shell('settings put secure location_mode 3')
shell('settings put global sysui_demo_allowed 1')
for c in ('enter', 'clock -e hhmm 0900', 'battery -e level 100 -e plugged false', 'network -e wifi show -e level 4 -e fully true',
          'network -e mobile show -e datatype none -e level 4', 'notifications -e visible false'):
    shell('am broadcast -a com.android.systemui.demo -e command ' + c)
g = urllib.request.urlopen(urllib.request.Request('https://corfumountaintrail.com/wp-content/uploads/2026/12/cmt-olive-tree-24km.gpx', headers={'User-Agent': 'CMT-Android-test'})).read().decode()
pts = [(re.search(r'lat="([\d.]+)"', t).group(1), re.search(r'lon="([\d.]+)"', t).group(1)) for t in re.findall(r'<trkpt[^>]*>', g)]
print('points', len(pts))
def fix(p, n=1):
    for _ in range(n):
        sh('emu', 'geo', 'fix', p[1], p[0]); time.sleep(1)
def nodes():
    shell('uiautomator dump /sdcard/u.xml'); x = shell('cat /sdcard/u.xml')
    out = []
    for m in re.finditer(r'<node [^>]*>', x):
        t = m.group(0); a = dict(re.findall(r'([\w-]+)="([^"]*)"', t))
        b = list(map(int, re.findall(r'\d+', a.get('bounds', '')))) or [0]*4
        out.append((a.get('text', ''), a.get('content-desc', ''), b))
    return out
def tap(*want, tries=8, scroll=False):
    for i in range(tries):
        for t, d, b in nodes():
            if any(w == t or w == d or (w.endswith('*') and t.startswith(w[:-1])) for w in want) and b[3] < 1900:
                shell(f'input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}'); time.sleep(3); return True
        if scroll: shell('input swipe 540 1500 540 800 400')
        time.sleep(2)
    print('NOT FOUND', want, [n[:2] for n in nodes() if n[0] or n[1]]); return False
def shot(n):
    open(f'shots/{n}.png', 'wb').write(sh('exec-out', 'screencap', '-p')); print('shot', n)
def back(): shell('input keyevent 4'); time.sleep(2)
T = {'el': ('Ρυθμίσεις', 'Δες*', 'el-GR'), 'en': ('Settings', 'Show*', 'en-US')}
SHOWLIVE = {'el': os.popen("grep -oP 'show_live_position\">\\K[^<]+' app/src/main/res/values-el/strings.xml").read().strip(), 'en': 'Show my live position'}
CENTER = {'el': os.popen("grep -oP 'center_on_me\">\\K[^<]+' app/src/main/res/values-el/strings.xml").read().strip(), 'en': 'Center on my position'}
SOS = {'el': os.popen("grep -oP 'name=\"sos_button\">\\K[^<]+' app/src/main/res/values-el/strings.xml").read().strip(), 'en': 'SOS · Emergency'}
shell('cmd uimode night yes')
for lang in ('el', 'en'):
    shell(f'cmd locale set-app-locales {PKG} --locales {T[lang][2]}')
    shell(f'am force-stop {PKG}')
    fix(pts[0], 2)
    shell(f'am start -n {PKG}/com.cmt.app.MainActivity'); time.sleep(20)
    shot(f'{lang}-1-events')
    tap('Corfu Mountain Trail'); time.sleep(2); shot(f'{lang}-2-event')
    tap('Olive Tree', 'Olive Tree*', scroll=True); time.sleep(8); shot(f'{lang}-3-race')
    tap(SHOWLIVE[lang], scroll=True); time.sleep(5)
    end = int(len(pts) * .42)
    for i in range(0, end + 1, max(1, end // 25)): fix(pts[i])
    fix(pts[end], 4); time.sleep(12); shot(f'{lang}-4-map')
    tap(CENTER[lang]); time.sleep(20); fix(pts[end], 3); shot(f'{lang}-5-map-zoom')
    back(); back(); back()
    tap(SOS[lang], 'SOS*'); fix(pts[end], 4); shot(f'{lang}-6-sos'); back()
    tap(T[lang][0]); shot(f'{lang}-7-settings')
    shell('input swipe 540 1600 540 300 300'); time.sleep(1); shell('input swipe 540 1600 540 300 300'); time.sleep(2); shot(f'{lang}-8-settings2'); back()
    print(shell("logcat -d -t 200 *:E | grep -iE 'cmt|maplibre|AndroidRuntime' | tail -15"))
