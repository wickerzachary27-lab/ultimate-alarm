#!/usr/bin/env python3
"""Read the lit tiles of the Memory challenge from quick screenshots, on a 780x1688 screen. Needs `adb`.

memory.py COUNT   reads /sdcard/m1.raw to /sdcard/mCOUNT.raw and prints the tiles in the order they lit up (1 to 9)
Take the shots first, right after tapping "Show again"; a longer sequence needs more of them:
  adb shell 'for k in $(seq 1 30); do screencap /sdcard/m$k.raw; sleep 0.15; done'
"""
import subprocess
import sys

CENTRES = [(167 + (i % 3) * 222, 621 + (i // 3) * 223) for i in range(9)]


def lit(shot):
    raw = subprocess.run(["adb", "exec-out", "cat", f"/sdcard/m{shot}.raw"], capture_output=True).stdout
    width, height = (int.from_bytes(raw[i:i + 4], "little") for i in (0, 4))
    header = len(raw) - width * height * 4
    return [i + 1 for i, (x, y) in enumerate(CENTRES) if raw[header + (y * width + x - 60) * 4] > 150]


order, before = [], None
for tiles in (lit(k) for k in range(1, int(sys.argv[1]) + 1)):
    if tiles and tiles != before:
        order += tiles
    before = tiles
print(*order)
