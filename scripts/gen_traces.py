#!/usr/bin/env python3
"""Generates the synthetic accelerometer traces in domain/src/test/resources/traces (R-342).

Deterministic (fixed seeds), 50 Hz, columns: t_ms,x,y,z in m/s^2 with gravity included.
They model the motions the detectors must tell apart. Real recordings from devices can be added next to them
(same format) and picked up by the tests automatically if listed in TraceTest.
Usage: python3 scripts/gen_traces.py
"""
import math
import os
import random

G = 9.80665
HZ = 50
OUT = os.path.join(os.path.dirname(__file__), "..", "domain", "src", "test", "resources", "traces")


def write(name, rows):
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, name), "w") as f:
        f.write("t_ms,x,y,z\n")
        for t, x, y, z in rows:
            f.write(f"{t},{x:.4f},{y:.4f},{z:.4f}\n")


def frames(seconds):
    return [int(i * 1000 / HZ) for i in range(int(seconds * HZ))]


def walk(name, steps, hz, gravity_axis, seed, amp=2.6):
    rnd = random.Random(seed)
    rows = []
    for t in frames(steps / hz + 1.0):
        s = t / 1000
        active = s < steps / hz
        v = amp * math.sin(2 * math.pi * hz * s) if active else 0.0
        sway = 0.5 * math.sin(2 * math.pi * hz / 2 * s) if active else 0.0
        n = [rnd.gauss(0, 0.15) for _ in range(3)]
        if gravity_axis == "y":  # phone upright in a pocket
            rows.append((t, sway + n[0], G + v + n[1], 0.3 * sway + n[2]))
        else:  # phone flat in the hand
            rows.append((t, sway + n[0], 0.3 * sway + n[1], G + v + n[2]))
    write(name, rows)


def hand_shake(name, seconds, hz, amp, seed):
    rnd = random.Random(seed)
    rows = []
    for t in frames(seconds):
        s = t / 1000
        x = amp * math.sin(2 * math.pi * hz * s) + rnd.gauss(0, 0.2)
        y = 0.4 * amp * math.sin(2 * math.pi * hz * s + 0.7) + rnd.gauss(0, 0.2)
        z = G + 0.3 * math.sin(2 * math.pi * hz * 2 * s) + rnd.gauss(0, 0.2)
        rows.append((t, x, y, z))
    write(name, rows)


def bounce(name, seconds, hz, amp, seed):
    """Vertical bouncing of the phone in hand, faster than anyone walks."""
    rnd = random.Random(seed)
    rows = []
    for t in frames(seconds):
        s = t / 1000
        rows.append((t, rnd.gauss(0, 0.15), rnd.gauss(0, 0.15), G + amp * math.sin(2 * math.pi * hz * s) + rnd.gauss(0, 0.15)))
    write(name, rows)


def squats(name, reps, period, depth, seed):
    rnd = random.Random(seed)
    rows = []
    w = 2 * math.pi / period
    for t in frames(1.0 + reps * period + 1.0):
        s = t / 1000 - 1.0
        a = -depth / 2 * w * w * math.cos(w * s) if 0 <= s < reps * period else 0.0
        rows.append((t, rnd.gauss(0, 0.12), G + a + rnd.gauss(0, 0.12), rnd.gauss(0, 0.12)))
    write(name, rows)


def jumping_jacks(name, reps, period, seed):
    rnd = random.Random(seed)
    rows = []
    for t in frames(1.0 + reps * period + 1.0):
        s = t / 1000 - 1.0
        if 0 <= s < reps * period:
            phase = (s % period) / period
            if phase < 0.08:  # landing impact
                v = 1.6 * G * math.sin(math.pi * phase / 0.08)
            elif 0.35 < phase < 0.65:  # airborne
                v = -0.8 * G
            else:
                v = 0.0
            arms = 2.0 * math.sin(2 * math.pi * s / period)
        else:
            v, arms = 0.0, 0.0
        rows.append((t, arms + rnd.gauss(0, 0.2), G + v + rnd.gauss(0, 0.2), rnd.gauss(0, 0.2)))
    write(name, rows)


def still(name, seconds, seed):
    rnd = random.Random(seed)
    write(name, [(t, rnd.gauss(0, 0.05), rnd.gauss(0, 0.05), G + rnd.gauss(0, 0.05)) for t in frames(seconds)])


def shakes(name, count, hz, amp_g, seed):
    rnd = random.Random(seed)
    rows = []
    for t in frames(1.0 + count / hz + 1.0):
        s = t / 1000 - 1.0
        x = amp_g * G * math.sin(2 * math.pi * hz * s) if 0 <= s < count / hz else 0.0
        rows.append((t, x + rnd.gauss(0, 0.2), rnd.gauss(0, 0.2), G + rnd.gauss(0, 0.2)))
    write(name, rows)


if __name__ == "__main__":
    walk("walk_pocket_60_steps.csv", 60, 1.8, "y", 1)
    walk("walk_hand_40_steps.csv", 40, 2.0, "z", 2, amp=2.0)
    hand_shake("hand_shake_20s.csv", 20, 5.0, 6.0, 3)
    hand_shake("hand_shake_slow_20s.csv", 20, 2.0, 7.0, 4)
    bounce("bounce_fast_20s.csv", 20, 5.0, 4.0, 5)
    bounce("bounce_3hz_20s.csv", 20, 3.0, 9.0, 10)  # strong in-hand bounce below the shake classifier's 3.5 Hz
    squats("squats_10.csv", 10, 2.0, 0.4, 6)
    jumping_jacks("jumping_jacks_15.csv", 15, 0.9, 7)
    still("still_30s.csv", 30, 8)
    shakes("shake_40_at_4hz.csv", 40, 4.0, 2.4, 9)
