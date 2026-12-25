"""What the Factions of Floor 8 throw and light up: missiles, the puddle of stuffing, the limelight and the falling house front."""

import math

from PIL import Image

from drawing import CLEAR, random_for, rgb, save, sprite
from missiles import puddle

LOOKS = {
    "backlot_hanger": ({"k": "#2c1c12", "b": "#a8703a", "B": "#e0a868", "s": "#d8e2e8"}, """
................
.......sss......
......s...s.....
..........s.....
.........ss.....
........ss......
.......kkkk.....
......kBBBbk....
.....kBbkkbbk...
....kBbk..kbbk..
...kBbk....kbbk.
..kBbk......kbbk
.kBbkkkkkkkkkkbk
.kbbbbbbbbbbbbbk
..kkkkkkkkkkkkk.
................"""),
    "backlot_script": ({"k": "#2a2430", "w": "#fbf6e4", "W": "#d8ceb0", "t": "#6a6478", "r": "#d8382c"}, """
................
....kkkkkkk.....
...kwwwwwwwkk...
...kwttttwwwkk..
...kwwwwwwwwwk..
..kwwttttttwwk..
..kwwwwwwwwwk...
..kwrrrrrwwwk...
..kwwwwwwwwwk...
.kwwttttttwwk...
.kwwwwwwwwwk....
.kwtttttwwwk....
.kWwwwwwwwwk....
..kkWWWWWWk.....
....kkkkkk......
................"""),
    "backlot_stuffing": ({"k": "#8a7a4c", "f": "#f2e6bc", "F": "#fffbe6", "d": "#cdbd88", "g": "#4f9d86"}, """
................
.....kkk........
....kFFfkkk.....
..kkFFFffFFkk...
.kfFFffffFFffk..
.kfffffdfffffk..
..kfdffffffdfk..
.kFFffFFfffffk..
.kFFfFFFFffdk...
.kfffFFFffffgk..
..kdfffffdffgk..
..kffdffffffkk..
...kkffdffkk....
.....kkkkk......
................
................"""),
}
WIDE, HIGH, BLOCK = 224, 112, 16
OPENINGS, HALF_OPENING = (-4.5, 0, 4.5), 1.35


def limelight():
    image = Image.new("RGBA", (64, 64), CLEAR)
    for y in range(64):
        for x in range(64):
            away = math.hypot(x - 31.5, y - 31.5)
            if away > 31.5:
                continue
            rim = away > 29
            image.putpixel((x, y), (*rgb("#ffffff" if rim else "#fff0a0" if away > 14 else "#fffbe0"), 235 if rim else 120 if (x + y) % 2 else 150))
    save(image, "entity/mark/backlot_limelight")


def beam():
    image = Image.new("RGBA", (16, 32), CLEAR)
    for y in range(32):
        for x in range(16):
            image.putpixel((x, y), (*rgb("#fff6c0"), int(10 + 62 * y / 31) + (14 if x % 5 == 0 else 0)))
    save(image, "entity/mark/backlot_beam")


def in_opening(x, y, more=0):
    across, up = (x + 0.5) / BLOCK - WIDE / BLOCK / 2, (HIGH - y - 0.5) / BLOCK - HIGH / BLOCK / 2
    return any(max(abs(across - opening), abs(up)) <= HALF_OPENING + more for opening in OPENINGS)


def shaded(colour, factor):
    return (*(max(0, min(255, int(part * factor))) for part in rgb(colour)), 255)


def front():
    """The painted side: timber frame, plaster, a cornice, and a row of flowers under every window."""
    rnd = random_for("backlot", "front")
    image = Image.new("RGBA", (WIDE, HIGH), CLEAR)
    for y in range(HIGH):
        for x in range(WIDE):
            if in_opening(x, y):
                continue
            tone, colour = 1 + rnd.uniform(-0.05, 0.05), "#e8d3a6"
            if in_opening(x, y, 0.16):
                colour = "#f6f0dc"
            elif in_opening(x, y, 0.3):
                colour = "#8c2f28"
            elif y < 9:
                colour, tone = "#8c2f28", tone * (0.8 if (x // 6) % 2 and y > 5 else 1.05)
            elif y < 12:
                colour = "#f6f0dc"
            elif y > 100:
                colour, tone = "#7a7d86", tone * (0.75 if y % 6 == 0 or (x + (y // 6) * 7) % 14 == 0 else 1)
            elif x % 72 in (2, 3, 4, 5) or y in (12, 13, 14, 96, 97, 98, 99) or abs((x % 72) - (y - 8) * 0.9) < 2 and y < 34:
                colour, tone = "#5a3a24", tone * (0.85 if x % 3 == 0 else 1)
            elif 82 <= y < 88 and any(abs(x - centre) < 20 for centre in (40, 112, 184)):
                colour = ("#3f8f43", "#e2445c", "#ffd24a", "#3f8f43")[rnd.randrange(4)]
            image.putpixel((x, y), shaded(colour, tone))
    save(image, "entity/mark/backlot_front")


def back():
    """The honest side: raw boards, battens and crossed braces."""
    rnd = random_for("backlot", "back")
    image = Image.new("RGBA", (WIDE, HIGH), CLEAR)
    for y in range(HIGH):
        for x in range(WIDE):
            if in_opening(x, y):
                continue
            tone = 1 + rnd.uniform(-0.06, 0.06) + ((x // 14) % 3 - 1) * 0.05
            colour = "#b98c54"
            if in_opening(x, y, 0.25):
                colour = "#f4ffd9"
            elif x % 14 == 0:
                tone *= 0.6
            batten = y in range(8, 14) or y in range(98, 104) or x % 72 in range(1, 7)
            brace = abs((x % 72) - y * 0.64) < 3 or abs(72 - (x % 72) - y * 0.64) < 3
            if (batten or brace) and not in_opening(x, y, 0.25):
                colour, tone = "#e0bd84", tone * (0.75 if y in (13, 103) or x % 72 == 6 else 1)
            image.putpixel((x, y), shaded(colour, tone))
    save(image, "entity/mark/backlot_front_back")


def build():
    limelight()
    beam()
    front()
    back()
    puddle("backlot_stuffing", "#a8935c", "#cdbd88", "#f2e6bc", "#fffbe6")
    for look, (palette, rows) in LOOKS.items():
        save(sprite(rows.strip("\n").split("\n"), palette, (16, 16)), "entity/missile/" + look)
