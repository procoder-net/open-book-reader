#!/usr/bin/env python3
"""Emulator helper: tap a UI element by visible text (substring), dump texts, screenshot."""
import subprocess, sys, re, os, time
ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb"); S = os.environ.get("OBR_SERIAL", "emulator-5554")
def sh(*a): return subprocess.run([ADB, "-s", S, *a], capture_output=True).stdout
def dump():
    sh("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    x = sh("shell", "cat", "/sdcard/ui.xml").decode("utf-8", "ignore")
    out = []
    for m in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x):
        t, d, x1, y1, x2, y2 = m.groups()
        if t or d: out.append((t.replace("&#10;", " | "), d, (int(x1)+int(x2))//2, (int(y1)+int(y2))//2))
    return out
cmd = sys.argv[1]
if cmd == "dump":
    for t, d, x, y in dump(): print(f"{x},{y}  {t!r} {d!r}")
elif cmd == "tap":
    want = sys.argv[2]; nth = int(sys.argv[3]) if len(sys.argv) > 3 else 0
    hits = [e for e in dump() if want in e[0] or want in e[1]]
    if not hits: print("NOT FOUND", want); sys.exit(1)
    t, d, x, y = hits[nth]; sh("shell", "input", "tap", str(x), str(y)); print("tapped", repr(t or d), x, y)
elif cmd == "shot":
    disp = os.environ.get("OBR_DISPLAY")  # needed on multi-display phones (e.g. foldables)
    open(sys.argv[2], "wb").write(sh("exec-out", "screencap", *(["-d", disp] if disp else []), "-p"))
elif cmd == "crash":
    print(subprocess.run([ADB, "-s", S, "logcat", "-d", "-s", "AndroidRuntime:E"], capture_output=True).stdout.decode()[-2000:])
