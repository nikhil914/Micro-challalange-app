"""Synthesizes the game's sound effects into composeApp/src/commonMain/composeResources/files/sfx/.

Run from the repository root: python3 tools/sfx/generate_sfx.py
"""
import math
import struct
import wave

SR = 22050
OUT = "composeApp/src/commonMain/composeResources/files/sfx"


def env(i, n, attack=0.004, release=0.6):
    """Short linear attack, then a power-curve fade to silence."""
    t = i / SR
    return min(1, t / attack) * max(0, 1 - i / n) ** release


def tone(freqs, dur, vol=0.5, shape="sine", decay=1.5):
    n = int(SR * dur)
    out = []
    for i in range(n):
        t = i / SR
        s = 0.0
        for f in freqs:
            ph = 2 * math.pi * f * t
            if shape == "sine":
                s += math.sin(ph)
            elif shape == "tri":
                s += 2 / math.pi * math.asin(math.sin(ph))
            elif shape == "soft-square":
                s += math.tanh(3 * math.sin(ph))
        s /= len(freqs)
        out.append(s * vol * env(i, n, release=decay))
    return out


def seq(parts):
    out = []
    for p in parts:
        out += p
    return out


def write(name, samples):
    with wave.open(f"{OUT}/{name}.wav", "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, s)) * 32767)) for s in samples))


write("tap", tone([1400], 0.035, 0.35, "tri", 2.5))
write("tick", tone([880], 0.07, 0.35, "sine", 1.2))
write("go", tone([1320], 0.16, 0.4, "sine", 1.0))
write("correct", seq([tone([660, 1320], 0.06, 0.4, "sine", 1.0), tone([990, 1980], 0.11, 0.4, "sine", 1.8)]))
write("wrong", tone([196, 233], 0.18, 0.35, "soft-square", 1.2))
write("combo", seq([tone([784], 0.05, 0.35, "tri", 1.0), tone([988], 0.05, 0.35, "tri", 1.0), tone([1319], 0.12, 0.4, "tri", 1.8)]))
write("finish", seq([
    tone([523, 1046], 0.09, 0.35, "sine", 1.0),
    tone([659, 1318], 0.09, 0.35, "sine", 1.0),
    tone([784, 1568], 0.09, 0.35, "sine", 1.0),
    tone([1046, 2093], 0.3, 0.4, "sine", 2.0),
]))
