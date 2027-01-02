#!/usr/bin/env python3
"""Drive the app on an emulator by what is written on the screen. Needs `adb`; set ANDROID_SERIAL first.

  ui.py shot NAME [DIR]      picture and accessibility dump: DIR/NAME.png and .xml (DIR: ./captures)
  ui.py texts                everything with a text or a label, with its size in dp; "*" can be tapped
  ui.py tap TEXT [N]         tap the N-th (from 1) element whose text or label is TEXT, else contains it
  ui.py find TEXT            like tap, but only says where it is; exit code 1 when it is not there
  ui.py scroll down|up|end|top
  ui.py solve [COUNT]        solve COUNT Math problems on the ringing screen (default: until it closes)
  ui.py wrong                give one wrong answer to the Math problem
"""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET


def adb(*args, binary=False):
    out = subprocess.run(["adb", *args], capture_output=True, timeout=60).stdout
    return out if binary else out.decode(errors="replace")


def dump(tries=6):
    """The accessibility tree of all windows on screen. It needs a still screen, so it tries a few times."""
    for _ in range(tries):
        adb("shell", "rm", "-f", "/sdcard/ui.xml")
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        xml = adb("exec-out", "cat", "/sdcard/ui.xml")
        if xml.startswith("<?xml"):
            return xml
        time.sleep(0.5)
    sys.exit("no dump: the screen never stood still")


def density():
    found = re.findall(r"density: (\d+)", adb("shell", "wm", "density"))
    return int(found[-1]) / 160


def nodes(xml):
    for n in ET.fromstring(xml).iter("node"):
        a = n.attrib
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", a["bounds"]))
        yield {
            "text": a.get("text", ""), "label": a.get("content-desc", ""), "tap": a.get("clickable") == "true",
            "on": a.get("checked") == "true", "enabled": a.get("enabled") == "true", "box": (x1, y1, x2, y2),
        }


def find(xml, what):
    all_nodes = [n for n in nodes(xml) if n["box"][2] > n["box"][0] and n["box"][3] > n["box"][1]]
    exact = [n for n in all_nodes if what in (n["text"], n["label"])]
    return exact or [n for n in all_nodes if what.lower() in (n["text"] + "\n" + n["label"]).lower()]


def tap_box(box):
    adb("shell", "input", "tap", str((box[0] + box[2]) // 2), str((box[1] + box[3]) // 2))


def tap(what, nth=1):
    hits = find(dump(), what)
    if len(hits) < nth:
        sys.exit(f"not on the screen: {what}")
    tap_box(hits[nth - 1]["box"])


def shot(name, folder):
    os.makedirs(folder, exist_ok=True)
    xml = dump()
    with open(f"{folder}/{name}.xml", "w") as f:
        f.write(xml)
    with open(f"{folder}/{name}.png", "wb") as f:
        f.write(adb("exec-out", "screencap", "-p", binary=True))
    print(name)


def size():
    """Width and height in pixels, as the screen is turned now."""
    return tuple(map(int, re.search(r"cur=(\d+)x(\d+)", adb("shell", "dumpsys", "window", "displays")).groups()))


def scroll(way):
    w, h = size()
    a, b = (int(h * 0.75), int(h * 0.3)) if way in ("down", "end") else (int(h * 0.35), int(h * 0.8))
    for _ in range(6 if way in ("end", "top") else 1):
        adb("shell", "input", "swipe", str(w // 2), str(a), str(w // 2), str(b), "120" if way in ("end", "top") else "400")
    time.sleep(0.8)


def problem(xml):
    for n in nodes(xml):
        m = re.fullmatch(r"Problem: (.+)", n["label"])
        if m:
            return m.group(1)
    return None


def answer(xml, value):
    keys = {n["label"] or n["text"]: n["box"] for n in nodes(xml) if n["tap"]}
    for n in nodes(xml):
        for t in (n["label"], n["text"]):
            if t and (t in "0123456789" or t in ("Toggle minus", "Submit")):
                keys.setdefault(t, n["box"])
    for c in str(value):
        tap_box(keys["Toggle minus" if c == "-" else c])
    if "Submit" not in keys:
        scroll("down")
        keys["Submit"] = find(dump(), "Submit")[0]["box"]
    tap_box(keys["Submit"])


def solve(count):
    done = 0
    while done < count:
        xml = dump()
        p = problem(xml)
        if p is None:
            break
        answer(xml, eval(re.sub(r"[^0-9+*-]", "", p.replace("times", "*").replace("minus", "-"))))
        done += 1
        time.sleep(0.7)
    print("solved", done)


def main(a):
    if not a or a[0] not in ("shot", "texts", "tap", "find", "scroll", "solve", "wrong"):
        sys.exit(__doc__)
    if a[0] == "shot":
        shot(a[1], a[2] if len(a) > 2 else "captures")
    elif a[0] == "texts":
        d = density()
        for n in nodes(dump()):
            if n["text"] or n["label"] or n["tap"]:
                x1, y1, x2, y2 = n["box"]
                flags = ("*" if n["tap"] else " ") + ("x" if n["on"] else " ") + (" " if n["enabled"] else "-")
                print(f"{flags} {(x2 - x1) / d:4.0f}x{(y2 - y1) / d:<4.0f} @{x1},{y1}  {n['text']!r} {n['label']!r}")
    elif a[0] == "tap":
        tap(a[1], int(a[2]) if len(a) > 2 else 1)
    elif a[0] == "find":
        hits = find(dump(), a[1])
        print(*[h["box"] for h in hits], sep="\n")
        sys.exit(0 if hits else 1)
    elif a[0] == "scroll":
        scroll(a[1])
    elif a[0] == "solve":
        solve(int(a[1]) if len(a) > 1 else 99)
    else:
        answer(dump(), 1)


if __name__ == "__main__":
    main(sys.argv[1:])
