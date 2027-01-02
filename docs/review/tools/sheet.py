#!/usr/bin/env python3
"""Put pictures side by side: sheet.py OUT.png HEIGHT PICTURE... Needs ffmpeg."""
import subprocess
import sys

out, height, *pics = sys.argv[1:]
n = len(pics)
scaled = "".join(f"[{i}:v]scale=-1:{height},pad=iw+8:ih:0:0:gray[v{i}];" for i in range(n))
inputs = [x for p in pics for x in ("-i", p)]
subprocess.run(["ffmpeg", "-v", "error", "-y", *inputs, "-filter_complex",
                scaled + "".join(f"[v{i}]" for i in range(n)) + f"hstack={n}", out], check=True)
