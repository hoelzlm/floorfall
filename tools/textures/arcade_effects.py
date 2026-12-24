"""What the creatures of the Drowned Arcade shoot and roll: bubble, pearl, note, depth charge and the crest of a wave."""

import math

from PIL import Image

from drawing import CLEAR, random_for, rgb, save, sprite

LOOKS = {
    "pearl": ({"k": "#7d6a86", "d": "#c9b4d3", "m": "#ece0f2", "l": "#ffffff", "v": "#f3bfe0"}, """
................
................
................
.....kkkkkk.....
....kmmmmmmk....
...kmllmmmmdk...
...kmllmmvmdk...
...kmmmmmvmdk...
...kmmmmvvmdk...
...kmvvvvmddk...
...kmmmmmmddk...
....kdddddkk....
.....kkkkkk.....
................
................
................"""),
    "note": ({"k": "#241445", "v": "#7f4fd0", "V": "#d9b0ff", "c": "#8ff7ee"}, """
................
......kkkkkkkk..
......kVVVVVVk..
......kvvvvvvk..
......kvkkkkvk..
......kvk..kvk..
......kvk..kvk..
......kvk..kvk..
......kvk..kvk..
..kkkkkvk..kvk..
.kVVvvvvkkkkvk..
.kVcvvvkkVVvvk..
.kvvvvvkkVcvvk..
..kkkkk..kvvk...
..........kk....
................"""),
    "depth_charge": ({"k": "#14181d", "d": "#3b424b", "m": "#5d6671", "l": "#96a1ab", "r": "#d8392b", "y": "#fff36b", "b": "#d9a441"}, """
................
.......bb.......
....b..bb..b....
.....kkkkkk.....
...kkmmmmmmkk...
..bkmllmmmmdkb..
...kmlrrrrmdk...
..kmmrryyrrmdk..
bbkmmryyyyrmdkbb
..kmmryyyyrmdk..
...kmrryyrrdk...
...kmmrrrrddk...
..bkddddddddkb..
...kkkkkkkkkk...
....b..bb..b....
.......bb......."""),
}


def bubble():
    image = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(16):
        for x in range(16):
            away = math.hypot(x - 7.5, y - 7.5)
            if away > 7.8:
                continue
            if away > 6.6:
                image.putpixel((x, y), (*rgb("#c9fff9"), 255))
            elif away > 5.4 and x + y > 13:
                image.putpixel((x, y), (*rgb("#6fd9e0"), 255))
    for x, y in ((4, 3), (5, 3), (3, 4), (4, 4), (3, 5), (10, 11), (11, 10)):
        image.putpixel((x, y), (255, 255, 255, 255))
    save(image, "entity/missile/bubble")


def crest():
    """A wall of water: foam at the lip, streaks that run up, dark at the foot. It repeats sideways."""
    rnd = random_for("mark", "crest")
    image = Image.new("RGBA", (32, 32), CLEAR)
    streak = [rnd.random() for _ in range(32)]
    for x in range(32):
        lip = 3 + round(2 * math.sin(x * math.pi / 8) + 1.3 * math.sin(x * math.pi / 4 + 1))
        for y in range(32):
            if y < lip - 2:
                continue
            if y < lip + 2 or (y < lip + 7 and rnd.random() < 0.45 - (y - lip) * 0.05):
                colour, alpha = "#f4fffb", 245
            else:
                bright = streak[x] > 0.62 and (y + x * 3) % 13 < 9
                colour, alpha = ("#7fe6db" if bright else "#2fae9f" if (x + y // 3) % 5 else "#1f8f8a"), 205
            image.putpixel((x, y), (*rgb(colour), alpha))
    save(image, "entity/mark/crest")


def build():
    bubble()
    crest()
    for look, (palette, rows) in LOOKS.items():
        save(sprite(rows.strip("\n").split("\n"), palette, (16, 16)), "entity/missile/" + look)
