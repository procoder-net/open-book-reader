#!/usr/bin/env python3
"""
Stress test on a real emulator: many/large PDFs + hostile files.
Per book: open time, first-page render, 50 rapid page turns (key spam), 10 random jumps, zoom in/out,
thumbnail grid flings, memory (PSS), crashes/ANRs. Page timings come from the app's "OBR shown ..." log.
"""
import subprocess, re, time, os, json, random, sys
ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb"); S = os.environ.get("OBR_SERIAL", "emulator-5554"); PKG = "org.openbookreader"
random.seed(7)
def sh(*a, t=60): return subprocess.run([ADB, "-s", S, *a], capture_output=True, timeout=t).stdout.decode("utf-8", "ignore")
def nodes():
    sh("shell", "uiautomator", "dump", "/sdcard/ui.xml"); x = sh("shell", "cat", "/sdcard/ui.xml")
    return [(m.group(1), m.group(2), (int(m.group(3))+int(m.group(5)))//2, (int(m.group(4))+int(m.group(6)))//2)
            for m in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)]
def find(s, ns=None):
    for n in (ns or nodes()):
        if s in n[0] or s in n[1]: return n
def tap(s):
    for _ in range(4):
        n = find(s)
        if n: sh("shell", "input", "tap", str(n[2]), str(n[3])); return True
        time.sleep(1.2)
    return False
def logs(): return sh("logcat", "-d", "-s", "OBR:I")
def crashes(): return sh("logcat", "-d", "-s", "AndroidRuntime:E", "ActivityManager:E")
def pss():
    m = re.search(r"TOTAL PSS:\s+(\d+)", sh("shell", "dumpsys", "meminfo", PKG)) or re.search(r"TOTAL\s+(\d+)", sh("shell", "dumpsys", "meminfo", PKG))
    return int(m.group(1)) // 1024 if m else None
def shown_times(text):
    return [(int(p), int(ms), c) for p, ms, c in re.findall(r"shown page=(\d+) ms=(\d+) cached=(\d)", text)]
def open_from_library(title):
    sh("shell", "am", "force-stop", PKG); sh("logcat", "-c"); sh("shell", "am", "start", "-n", PKG + "/.ui.MainActivity"); time.sleep(3)
    for i in range(16):
        n = find(title)
        if n: sh("shell", "input", "tap", str(n[2]), str(n[3])); return True
        # slow drag (no fling) so items are not skipped; scroll down 10 times, then back up
        y1, y2 = ("1500", "900") if i < 10 else ("900", "1500")
        sh("shell", "input", "swipe", "540", y1, "540", y2, "900"); time.sleep(0.8)
    return False
def pct(v, q):
    v = sorted(v); return v[min(len(v)-1, int(round(q * (len(v)-1))))] if v else None

BOOKS = [("Tafseer jawahir ul quran muqadimah", "large"), ("3part1", "large"), ("3part2", "large"), ("3part3", "large"),
         ("stress 3000 pages", "huge-count"), ("stress giant page", "giant"), ("stress mixed sizes", "mixed"),
         ("stress locked", "locked"), ("stress corrupt", "corrupt"), ("stress empty", "empty")]
if len(sys.argv) > 1: BOOKS = [b for b in BOOKS if any(f in b[0] for f in sys.argv[1:])]
report = []
for title, kind in BOOKS:
    row = {"book": title, "kind": kind}
    t0 = time.time()
    if not open_from_library(title): row["result"] = "NOT IN LIBRARY"; report.append(row); print(row, flush=True); continue
    time.sleep(5)
    L = logs()
    if "open-failed" in L or kind in ("locked", "corrupt", "empty"):
        ns = nodes()
        msg = [n[0] for n in ns if any(k in n[0] for k in ("locked", "moved", "can't", "Can't", "not", "problem"))]
        row["open"] = "message: " + (msg[0][:60] if msg else "none")
        row["crash"] = "FATAL" in crashes() or "ANR" in crashes()
        row["result"] = "PASS" if (msg and not row["crash"]) else "FAIL"
        report.append(row); print(row, flush=True); continue
    first = shown_times(L)
    row["first_page_ms"] = first[0][1] if first else None
    # 50 rapid page turns (volume-down spam)
    for _ in range(50): sh("shell", "input", "keyevent", "25")
    time.sleep(6)
    # 10 random jumps via Go to page
    for _ in range(10):
        if not find("Go to page"): tap("Menu"); time.sleep(0.8)
        tap("Go to page"); time.sleep(1.2)
        sh("shell", "input", "text", str(random.randint(1, 450 if kind != "giant" else 3))); sh("shell", "input", "keyevent", "66"); time.sleep(2.5)
    # zoom in twice, wait for hi-res, fit
    if not find("Zoom in"): tap("Menu"); time.sleep(0.8)
    tap("Zoom in"); time.sleep(0.6); tap("Zoom in"); time.sleep(3); tap("Fit page"); time.sleep(1)
    # thumbnails: open grid, fling 5 times, back
    if not find("Pages"): tap("Menu"); time.sleep(0.8)
    tap("Pages"); time.sleep(3)
    for _ in range(5): sh("shell", "input", "swipe", "540", "2000", "540", "500", "80"); time.sleep(0.7)
    time.sleep(2); sh("shell", "input", "keyevent", "4"); time.sleep(2)
    L = logs(); T = shown_times(L)
    uncached = [ms for _, ms, c in T if c == "0"]; cached = [ms for _, ms, c in T if c == "1"]
    row.update({"pages_shown": len(T), "uncached_p50_ms": pct(uncached, .5), "uncached_p95_ms": pct(uncached, .95),
                "cached_p95_ms": pct(cached, .95), "max_ms": max([ms for _, ms, _ in T], default=None), "pss_mb": pss()})
    c = crashes(); row["crash"] = ("FATAL EXCEPTION" in c) or ("ANR in " + PKG in c)
    row["result"] = "PASS" if (not row["crash"] and T) else "FAIL"
    report.append(row); print(row, flush=True)
json.dump(report, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "stress_results%s.json" % ("_" + sys.argv[1].replace(" ", "_") if len(sys.argv) > 1 else "")), "w"), indent=1)
print("RESULT", sum(1 for r in report if r.get("result") == "PASS"), "/", len(report))
