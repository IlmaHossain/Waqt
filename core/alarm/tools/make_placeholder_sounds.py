#!/usr/bin/env python3
# Generates the PLACEHOLDER sounds in src/main/res/raw (sine-tone phrases, 16 kHz mono 16-bit
# WAV) so the adhan engine can be built and tested before real recordings are licensed.
# TODO(SRS-question): PLAN.md open question — which adhan recordings can be licensed? Replace
# these files with real recordings (see ../sounds/README.md); keep the same resource names.
#
# Usage: python3 make_placeholder_sounds.py

import math
import os
import struct
import wave

RATE = 16000
OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src", "main", "res", "raw")


def tone(freq, seconds, volume=0.5, attack=0.04, release=0.25):
    n = int(RATE * seconds)
    out = []
    for i in range(n):
        t = i / RATE
        env = min(1.0, t / attack) * min(1.0, (seconds - t) / release)
        # fundamental + soft overtone for a warmer voice-like tone
        s = math.sin(2 * math.pi * freq * t) + 0.3 * math.sin(4 * math.pi * freq * t)
        out.append(volume * env * s / 1.3)
    return out


def silence(seconds):
    return [0.0] * int(RATE * seconds)


def phrase(notes):
    samples = []
    for freq, dur in notes:
        samples += silence(dur) if freq == 0 else tone(freq, dur)
    return samples


def write(name, samples):
    path = os.path.join(OUT, name + ".wav")
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, s)) * 32767)) for s in samples))
    print(f"{path}: {os.path.getsize(path) // 1024} KB")


# Notes (Hz) of a D-based maqam-like scale.
D, E, F, G, A, Bb, C, D2 = 293.7, 329.6, 349.2, 392.0, 440.0, 466.2, 523.3, 587.3

adhan = phrase([(D, .9), (F, .5), (G, .5), (A, 1.4), (0, .3), (A, .5), (Bb, .5), (A, .5), (G, 1.2), (0, .4),
                (G, .5), (A, .5), (C, .7), (A, .6), (G, .6), (F, 1.4), (0, .3), (E, .5), (F, .5), (D, 1.8)])
fajr = phrase([(A, .9), (G, .5), (F, .5), (E, 1.3), (0, .3), (F, .5), (G, .5), (A, .6), (Bb, 1.2), (0, .4),
               (A, .5), (G, .5), (F, .6), (E, .6), (D, 2.0)])
takbir = phrase([(D, .5), (F, .4), (G, .4), (A, 1.0), (0, .2), (G, .4), (F, .4), (D, 1.2)])

chime = []
for freq, start in [(D2, 0.0), (A, 0.35), (D, 0.7)]:
    part = silence(start) + tone(freq, 2.3 - start, volume=0.35, attack=0.005, release=1.8)
    chime = [a + b for a, b in zip(chime + [0.0] * (len(part) - len(chime)), part)] if chime else part

write("adhan_placeholder", adhan)
write("adhan_fajr_placeholder", fajr)
write("takbir_placeholder", takbir)
write("soft_chime", chime)
