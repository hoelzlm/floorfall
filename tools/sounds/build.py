"""Makes the sounds of the endings from noise and falling tones. Run: python3 tools/sounds/build.py <path to ffmpeg>.

Plain Python writes a WAV of each, ffmpeg (with libvorbis) turns it into the OGG the game reads. Nothing is sampled.
"""

import math
import random
import struct
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

RATE = 44100
TARGET = Path(__file__).resolve().parents[2] / "src/main/resources/assets/crawlmode/sounds/ending"


def low_pass(samples, cutoff):
    share = 1 - math.exp(-2 * math.pi * cutoff / RATE)
    level = 0.0
    out = []
    for sample in samples:
        level += share * (sample - level)
        out.append(level)
    return out


def noise(count, rnd):
    return [rnd.uniform(-1, 1) for _ in range(count)]


def loud(samples, peak):
    most = max(abs(sample) for sample in samples)
    return [sample * peak / most for sample in samples]


def mixed(*parts):
    return [sum(values) for values in zip(*parts)]


def rumble(rnd):
    seconds, overlap = 8, 1
    count, blend = seconds * RATE, overlap * RATE
    deep = loud(low_pass(low_pass(noise(count + blend, rnd), 60), 60), 1)
    grit = loud(low_pass(low_pass(noise(count + blend, rnd), 240), 240), 1)
    swell = [0.65 + 0.2 * math.sin(2 * math.pi * 3 * i / count) + 0.15 * math.sin(2 * math.pi * 7 * i / count + 1) for i in range(count + blend)]
    raw = [math.tanh(1.8 * (d + 0.45 * g) * s) for d, g, s in zip(deep, grit, swell)]
    body = raw[:count]
    for i in range(blend):
        share = i / blend
        body[i] = raw[i] * math.sqrt(share) + raw[count + i] * math.sqrt(1 - share)
    return loud(body, 0.85)


def tone(count, start, end, fades):
    phase, out = 0.0, []
    for i in range(count):
        at = i / RATE
        phase += 2 * math.pi * (end + (start - end) * math.exp(-at * 5)) / RATE
        out.append(math.sin(phase) * math.exp(-at * fades))
    return out


def jolt(rnd):
    count = int(2.6 * RATE)
    thud = tone(count, 95, 31, 1.9)
    roar = [s * math.exp(-i / RATE * 1.7) for i, s in enumerate(loud(low_pass(low_pass(noise(count, rnd), 170), 170), 1))]
    snap = [s * math.exp(-i / RATE * 16) for i, s in enumerate(loud(low_pass(noise(count, rnd), 1500), 1))]
    return loud([math.tanh(1.5 * (t + 0.8 * r + 0.35 * s)) for t, r, s in zip(thud, roar, snap)], 0.92)


def fall(rnd):
    count = int(2.4 * RATE)
    wind = loud(low_pass(noise(count, rnd), 900), 1)
    crash = [s * math.exp(-i / RATE * 2.2) for i, s in enumerate(loud(low_pass(low_pass(noise(count, rnd), 300), 300), 1))]
    boom = tone(count, 80, 26, 1.2)
    rising = [min(1.0, i / RATE / 1.4) ** 2 * min(1.0, (count - i) / (0.35 * RATE)) for i in range(count)]
    return loud(mixed([w * r * 0.55 for w, r in zip(wind, rising)], crash, [0.8 * b for b in boom]), 0.9)


def write(name, samples, ffmpeg):
    TARGET.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as folder:
        path = Path(folder) / "sound.wav"
        with wave.open(str(path), "wb") as file:
            file.setnchannels(1)
            file.setsampwidth(2)
            file.setframerate(RATE)
            file.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, s)) * 32767)) for s in samples))
        subprocess.run([ffmpeg, "-v", "error", "-y", "-i", str(path), "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact",
                        "-c:a", "libvorbis", "-q:a", "4", str(TARGET / (name + ".ogg"))], check=True)


def main():
    ffmpeg = sys.argv[1] if len(sys.argv) > 1 else "ffmpeg"
    for number, make in enumerate((rumble, jolt, fall)):
        write(make.__name__, make(random.Random(76 + number)), ffmpeg)
        print("built", make.__name__)


if __name__ == "__main__":
    main()
