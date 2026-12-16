#!/usr/bin/env python3
"""Starts the app in an emulator and updates it from a local server.
usage: smoke.py AtomicGram.apk   (the apk is built with OWN_UPDATE_URL=http://10.0.2.2:8000/repo/...)"""
import base64, functools, hashlib, http.server, io, json, pathlib, re, shutil, subprocess, sys, tempfile, threading, time
from PIL import Image

APK = pathlib.Path(sys.argv[1]).resolve()
PKG = 'io.github.prokurennyy.atomicgram'
BASE = 'http://10.0.2.2:8000/repo/releases/download'


def adb(*args, binary=False):
    r = subprocess.run(['adb', *args], capture_output=True, timeout=180)
    return r.stdout if binary else (r.stdout + r.stderr).decode(errors='replace').strip()


def shot(name):
    try:
        im = Image.open(io.BytesIO(adb('exec-out', 'screencap', '-p', binary=True))).convert('RGB')
        im.thumbnail((360, 800))
        b = io.BytesIO()
        im.save(b, 'JPEG', quality=60)
        print(f'SHOT {name} {base64.b64encode(b.getvalue()).decode()}', flush=True)
    except Exception as e:
        print('no screenshot', name, e)


def fail(why):
    shot('fail')
    print('OURS'); print(adb('logcat', '-d', '-s', 'AtomicGram:V'))
    print('EVENTS'); print('\n'.join(l for l in adb('logcat', '-d', '-b', 'events').splitlines() if PKG in l)[-5000:])
    print('LOGCAT'); print(adb('logcat', '-d', '-t', '400', '*:W')[-12000:])
    sys.exit(f'FAIL {why}')


def alive():
    crash = adb('logcat', '-d', '-b', 'crash')
    if PKG in crash or not adb('shell', 'pidof', PKG):
        print(crash[-6000:])
        fail('the app crashed')


def find(*texts):
    adb('shell', 'uiautomator', 'dump', '/sdcard/ui.xml')
    for node in re.findall(r'<node [^>]*>', adb('shell', 'cat', '/sdcard/ui.xml')):
        label = re.search(r' text="([^"]*)"', node)[1] or re.search(r'content-desc="([^"]*)"', node)[1]
        if any(label.strip().lower() == t.lower() for t in texts):
            x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node).groups())
            return (x1 + x2) // 2, (y1 + y2) // 2


def tap(*texts, wait=60):
    end = time.time() + wait
    while time.time() < end:
        at = find(*texts)
        if not at and find('Wait'):
            adb('shell', 'input', 'tap', *map(str, find('Wait') or (0, 0)))
            continue
        if at:
            adb('shell', 'input', 'tap', *map(str, at))
            print('tapped', texts[0], flush=True)
            return True
        time.sleep(2)
    return False


def updated():
    return re.search(r'lastUpdateTime=(.*)', adb('shell', 'dumpsys', 'package', PKG))[1]


root = pathlib.Path(tempfile.mkdtemp())
files = root / 'repo/releases/download'
(files / 'android-channel').mkdir(parents=True)
(files / 'test').mkdir()
shutil.copy(APK, files / 'test/AtomicGram.apk')
(files / 'android-channel/update.json').write_text(json.dumps({
    'build': 999, 'version': '9.9.9', 'url': f'{BASE}/test/AtomicGram.apk', 'changelog': 'Smoke test',
    'sha256': hashlib.sha256(APK.read_bytes()).hexdigest()}))
server = http.server.ThreadingHTTPServer(('0.0.0.0', 8000), functools.partial(http.server.SimpleHTTPRequestHandler, directory=root))
threading.Thread(target=server.serve_forever, daemon=True).start()

print(adb('install', '-r', str(APK)))
# The launcher of a slow emulator often hangs and covers the screen.
adb('shell', 'settings', 'put', 'global', 'hide_error_dialogs', '1')
adb('shell', 'appops', 'set', PKG, 'REQUEST_INSTALL_PACKAGES', 'allow')
before = updated()
adb('logcat', '-c')
adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
time.sleep(30)
alive()
shot('start')
if not tap('Download Now', wait=90):
    fail('the update was not offered')
if not tap('Update Now', wait=120):
    fail('the update was not downloaded')
alive()
time.sleep(5)
shot('installer')
if not tap('Update', 'Install', wait=60):
    fail('Android did not offer to install')
for _ in range(60):
    if updated() != before:
        break
    time.sleep(2)
else:
    fail('the update was not installed')
print('updated:', before, '->', updated())
adb('shell', 'am', 'force-stop', PKG)
adb('logcat', '-c')
adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
time.sleep(20)
alive()
shot('after')
print('OK the app starts and updates itself')
