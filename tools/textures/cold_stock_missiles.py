"""What Floor 7's newer creatures throw: an icicle, a lump of carving ice, a tally tag, a dial and a splash of frost."""

import math

from PIL import Image

from drawing import CLEAR, random_for, rgb, save, sprite

SHAPES = {
    "cold_icicle": ("""
..........ww
.........wiw
........wiiI
.......wiiI.
......wiiI..
.....wiiI...
....wiiI....
...wiII.....
..wiI.......
..iI........
.I..........
............""", {"w": "#ffffff", "i": "#c9efff", "I": "#5aa7d8"}),
    "cold_block": ("""
..IIIIIIII..
.IwwwwwwiII.
IwiiiiiiiIIi
IwiwiiiiiIdI
IwiiiiiiiIdI
IwiiiiwiiIdI
IwiiiiiiiIdI
IwiiiiiiiIdI
IIIIIIIIIIdI
.IddddddddII
..IIIIIIIII.
............""", {"w": "#ffffff", "i": "#a8e2f8", "I": "#4f9fd4", "d": "#2f6f9f"}),
    "cold_tally": ("""
....kkk.....
...k...k....
...k...k....
....kkk.....
..yyykyyyy..
..yyyyyyyy..
..ykykkyky..
..ykykkyky..
..ykykkyky..
..yyyyyyyy..
..oooooooo..
............""", {"k": "#2a1d10", "y": "#ffd34d", "o": "#c98a1e"}),
    "cold_dial": ("""
....gggg....
..ggwwwwgg..
.gwwwrwwwwg.
.gwwwrwwwwg.
gwbwwrwwwrwg
gwwwwkrwwwwg
gwbwwwwwwrwg
gwwwwwwwwwwg
.gwwwwwwwwg.
.gwwkkkkwwg.
..ggwwwwgg..
....gggg....""", {"g": "#dcae45", "w": "#f8fbfd", "r": "#e23a2c", "b": "#2f7fd6", "k": "#2c343c"}),
    "cold_frost": ("""
.....ww.....
..w..ww..w..
..ww.ii.ww..
...iwiiwi...
.....ii.....
wwiiiwwiiiww
wwiiiwwiiiww
.....ii.....
...iwiiwi...
..ww.ii.ww..
..w..ww..w..
.....ww.....""", {"w": "#ffffff", "i": "#8fd8f2"}),
}


def patch():
    """The ice a Frost Muse's splash leaves lying: a ragged sheet with white cracks."""
    image = Image.new("RGBA", (32, 32), CLEAR)
    rnd = random_for("cold_frost_patch")
    for y in range(32):
        for x in range(32):
            dx, dy = x - 15.5, y - 15.5
            away, turn = math.hypot(dx, dy), math.atan2(dy, dx)
            if away > 14 + 1.5 * math.sin(turn * 7):
                continue
            crack = math.sin(turn * 5 + away * 0.3) > 0.96 or rnd.random() > 0.95
            image.putpixel((x, y), (*rgb("#ffffff" if crack else "#8fd8f2"), 230 if crack or away > 12 else 165))
    return image


def build():
    save(patch(), "entity/puddle/cold_frost")
    for name, (rows, palette) in SHAPES.items():
        save(sprite(rows.strip().split("\n"), palette), "entity/missile/" + name)
