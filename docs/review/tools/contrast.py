#!/usr/bin/env python3
"""Contrast between text and its background in a screenshot. Needs ffmpeg.

contrast.py NAME.png "Text on screen"   finds the text in NAME.xml (uiautomator dump) beside the picture
contrast.py NAME.png X0 Y0 X1 Y1        measures that rectangle, in pixels
Prints background, foreground and ratio. WCAG asks 4.5 for text, 3.0 for large text and for controls.
Foreground is the colour furthest from the background that covers at least 0.5 % of the rectangle.
"""
import collections, re, subprocess, sys

def lum(c):
    v = [x / 255 for x in c]
    v = [x / 12.92 if x <= 0.03928 else ((x + 0.055) / 1.055) ** 2.4 for x in v]
    return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2]

def ratio(a, b):
    a, b = sorted((lum(a), lum(b)), reverse=True)
    return (a + 0.05) / (b + 0.05)

def main():
    pic = sys.argv[1]
    if len(sys.argv) == 6:
        boxes = [("rectangle", tuple(map(int, sys.argv[2:])))]
    else:
        want, boxes = sys.argv[2].lower(), []
        for node in re.findall(r"<node [^>]*>", open(pic[:-4] + ".xml", encoding="utf-8").read()):
            a = dict(re.findall(r'([\w-]+)="([^"]*)"', node))
            if want in a.get("text", "").lower() or want in a.get("content-desc", "").lower():
                boxes.append((a.get("text") or a.get("content-desc"), tuple(map(int, re.findall(r"\d+", a["bounds"])))))
    if not boxes:
        sys.exit("not in the dump")
    for name, (x0, y0, x1, y1) in boxes:
        w, h = x1 - x0, y1 - y0
        raw = subprocess.run(["ffmpeg", "-v", "error", "-i", pic, "-vf", f"crop={w}:{h}:{x0}:{y0}", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
                             capture_output=True, check=True).stdout
        n = collections.Counter(zip(raw[0::3], raw[1::3], raw[2::3]))
        bg = n.most_common(1)[0][0]
        fg = max((c for c, k in n.items() if k >= max(3, w * h * 0.005)), key=lambda c: ratio(c, bg))
        print(f"{ratio(fg, bg):5.2f}:1  bg #%02X%02X%02X  fg #%02X%02X%02X  {name}" % (*bg, *fg))

main()
