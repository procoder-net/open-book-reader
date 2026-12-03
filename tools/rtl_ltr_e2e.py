#!/usr/bin/env python3
"""
E2E RTL/LTR matrix on a real emulator (evals E-F3.4-7, E-F5.4-1..12, E-C4).
For each book (RTL + LTR) x UI direction (en LTR, ur RTL) checks swipe, arrow buttons (and their screen side),
volume key, and direction flip. Reads the page from the page view's accessibility label "Page n of N".
"""
import subprocess, re, time, os, sys, json
ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb"); S = os.environ.get("OBR_SERIAL", "emulator-5554"); PKG = "org.openbookreader"
def sh(*a): return subprocess.run([ADB, "-s", S, *a], capture_output=True).stdout.decode("utf-8", "ignore")
_m = re.search(r"(\d+)x(\d+)", sh("shell", "wm", "size").split("Override")[-1])
MID = int(_m.group(1)) // 2 if _m else 540  # screen centre, so the side check works on any phone
def nodes():
    sh("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    x = sh("shell", "cat", "/sdcard/ui.xml")
    out = []
    for m in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x):
        t, d, x1, y1, x2, y2 = m.groups(); out.append((t, d, (int(x1)+int(x2))//2, (int(y1)+int(y2))//2))
    return out
def find(s):
    for n in nodes():
        if s in n[0] or s in n[1]: return n
    return None
def tap(s, tries=3):
    for _ in range(tries):
        n = find(s)
        if n: sh("shell", "input", "tap", str(n[2]), str(n[3])); return n
        time.sleep(1.5)
    raise SystemExit("not found: " + s)
def page():
    for _ in range(8):
        for t, d, x, y in nodes():
            m = re.match(r"Page (\d+) of (\d+)", d)
            if m: return int(m.group(1))
        time.sleep(1)
    return None
def swipe(right):
    a, b = (250, 830) if right else (830, 250)
    sh("shell", "input", "swipe", str(a), "1150", str(b), "1150", "120"); time.sleep(1.8)
def ensure_menu():
    if not find("Go to page"): tap("Menu"); time.sleep(1)
def open_book(title):
    sh("shell", "am", "force-stop", PKG); sh("shell", "am", "start", "-n", PKG + "/.ui.MainActivity"); time.sleep(3)
    for _ in range(4):
        n = find(title)
        if n: break
        sh("shell", "input", "swipe", "540", "1800", "540", "900", "300"); time.sleep(1)
    tap(title); time.sleep(6)
    p = page()
    if p is not None and p >= 160: # keep away from the last page
        pass
    return p
def set_ui(lang):
    if lang == "ur": sh("shell", "cmd", "locale", "set-app-locales", PKG, "--locales", "ur-PK")
    else: sh("shell", "cmd", "locale", "set-app-locales", PKG, "--locales", "en-US")
    time.sleep(1)

results = []
def check(name, got, want):
    ok = got == want; results.append((name, got, want, "PASS" if ok else "FAIL")); print(f"{'PASS' if ok else 'FAIL'}  {name}: got {got} want {want}", flush=True)

BOOKS = [("ALL_PDF_Books_For_Class", True), ("Animal Farm", False)]
for ui in ["en", "ur"]:
    set_ui(ui)
    for title, rtl in BOOKS:
        tag = f"[{'RTL' if rtl else 'LTR'} book, {ui} UI]"
        p0 = open_book(title)
        # go to a middle page so both directions can move
        ensure_menu(); tap("Go to page"); time.sleep(1.5); sh("shell", "input", "text", "20"); time.sleep(0.5); sh("shell", "input", "keyevent", "66"); time.sleep(4)
        p0 = page(); check(tag + " go to page 20", p0, 20)
        swipe(True);  p1 = page(); check(tag + " swipe finger right", p1 - p0, +1 if rtl else -1)
        swipe(False); p2 = page(); check(tag + " swipe finger left", p2 - p1, -1 if rtl else +1)
        ensure_menu()
        nxt = find("Next page"); prv = find("Previous page")
        check(tag + " Next button on screen side", "left" if nxt[2] < MID else "right", "left" if rtl else "right")
        tap("Next page"); time.sleep(2); p3 = page(); check(tag + " tap Next", p3 - p2, +1)
        tap("Previous page"); time.sleep(2); p4 = page(); check(tag + " tap Previous", p4 - p3, -1)
        sh("shell", "input", "keyevent", "25"); time.sleep(2); p5 = page(); check(tag + " volume-down = next", p5 - p4, +1)
        # flip direction and test the swipe again
        ensure_menu(); tap("More"); time.sleep(1.5); tap("Direction"); time.sleep(1.5)
        swipe(True); p6 = page(); check(tag + " after flip: swipe finger right", p6 - p5, -1 if rtl else +1)
        ensure_menu(); nxt = find("Next page"); check(tag + " after flip: Next side", "left" if nxt[2] < MID else "right", "right" if rtl else "left")
        ensure_menu(); tap("More"); time.sleep(1.5); tap("Direction"); time.sleep(2.5)  # flip back
        ensure_menu(); nxt = find("Next page"); check(tag + " after flip-back: Next side restored", "left" if nxt[2] < MID else "right", "left" if rtl else "right")
set_ui("en")
p = sum(1 for r in results if r[3] == "PASS")
print(f"\nRESULT {p}/{len(results)} passed")
json.dump(results, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "rtl_ltr_results.json"), "w"), ensure_ascii=False, indent=1)
