#!/usr/bin/env python3
"""Make a camera picture for the emulator: words.py OUT.png TEXT...  (one line per TEXT, black on white, macOS only)"""
import subprocess
import sys
import tempfile

out, *lines = sys.argv[1:]
rows = "".join(f'<text x="360" y="{480 + (i - (len(lines) - 1) / 2) * 90}" font-family="Helvetica" font-weight="bold" '
               f'font-size="{min(72, 1000 // max(map(len, lines)))}" text-anchor="middle">{t}</text>' for i, t in enumerate(lines))
with tempfile.NamedTemporaryFile("w", suffix=".svg", delete=False) as f:
    f.write(f'<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="960"><rect width="1280" height="960" fill="white"/>{rows}</svg>')
subprocess.run(["sips", "-s", "format", "png", f.name, "--out", out], check=True, capture_output=True)
