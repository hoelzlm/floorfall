"""What the Finale puts on the floor and into the air: marks of its attacks, masks, candles, kegs, chairs, the count over a champion, missiles."""

import math

from PIL import Image

from drawing import CLEAR, random_for, rgb, save, solid, sprite

INK = {"k": "#1a1018", "w": "#fffaf0", "W": "#e4dcc8", "g": "#ffd76a", "G": "#b07d22", "D": "#6e4a12", "r": "#d8302b", "R": "#8f1a1a", "m": "#5c1226", "o": "#ff8a1e", "y": "#ffd23f",
       "Y": "#fff6c8", "b": "#4fb8ff", "B": "#1f5fa8", "s": "#c3ccd6", "S": "#77828f", "n": "#7a5230", "N": "#4d3019", "v": "#a06bff", "V": "#5b30a8", "p": "#ff9fb5"}

MASK = """
..kkkkkkkkkk..
.kggggggggggk.
kwwwwwwwwwwwwk
kwkkkwwwwkkkwk
kkrrkkwwkkrrkk
kwkrkwwwwkrkwk
kwwkwwwwwwkwwk
kwwwwwkkwwwwwk
kWwwwwwwwwwwWk
kWkwwwwwwwwkWk
.kWkrrrrrrkWk.
.kWwkkkkkkwWk.
..kkWwwwwWkk..
....kkkkkk...."""
CANDLE = """
......r.....
.....roo....
.....oyo....
....oyYyo...
....oyYyo...
.....oyo....
......k.....
....kkkkk...
...kwwwwWk..
...kwWwwWk..
...krrrrRk..
...kwwwwWk..
...krrrrRk..
...kwwwwWk..
...kwwWwWk..
..kggggggGk.
.kGGGGGGGGDk
..kkkkkkkkk."""
SPARK = """
...o....o...
.o..o..o..o.
..o.yyyy.o..
...yyYYyy...
.oyyYwwYyyo.
..yYwwwwYy..
..yYwwwwYy..
.oyyYwwYyyo.
...yyYYyy...
..o.yyyy.o..
.o..o..o..o.
...o....o..."""
KEG = """
......oo........
.....oyYo.......
......yk........
.......kk.......
..kkkkkkkkkkkk..
.knnNnnNnnNnnNk.
.kSsssssssssSSk.
kNnnNnnNnnNnnNNk
kNnnkkkkkkkkNnNk
kNnnkwwkkwwkNnNk
kNnnkwwkkwwkNnNk
kNnnkkwkkwkkNnNk
kNnnNkwwwwkNnnNk
kNnnNkkwkkkNnnNk
.kSsssssssssSSk.
.knnNnnNnnNnnNk.
..kkkkkkkkkkkk.."""
CHAIR = """
...kkkkkkkk...
..kggGggGggk..
..kgrrrrrrgk..
..kGrrRRrrGk..
..kgrRggRrgk..
..kgrRggRrgk..
..kGrrRRrrGk..
..kgrrrrrrgk..
.kkggGggGggkk.
kgrrrrrrrrrrgk
kGRRRRRRRRRRGk
kggGggGggGgggk
.kGkkkkkkkkGk.
.kgk......kgk.
.kGk......kGk.
.kgk......kgk.
.kk........kk."""
THRONE = """
..g....gg....g..
.kgk.kggggk.kgk.
.kggkggbbggkggk.
.kgggggbbgggggk.
.kGggGggggGggGk.
.kgvvvvvvvvvvgk.
.kGvVvVvvVvVvGk.
.kgvvvggggvvvgk.
.kGvVvgYYgvVvGk.
.kgvvvggggvvvgk.
.kGvVvVvvVvVvGk.
kkgvvvvvvvvvvgkk
kggGggGggGggGggk
kGvvvvvvvvvvvvGk
kgVVVVVVVVVVVVgk
kGggGggGggGggGgk
.kgGkkkkkkkkGgk.
.kGgk......kgGk.
.kggk......kggk.
.kkk........kkk."""
DIGITS = {1: ("..##..", ".###..", "..##..", "..##..", "..##..", "..##..", ".####."), 2: (".####.", "##..##", "....##", "..###.", ".##...", "##....", "######"),
          3: (".####.", "##..##", "....##", "..###.", "....##", "##..##", ".####.")}
NOTES = {"blade": """
.......ww
......wsw
.....wsw.
....wsw..
.g.wsw...
.ggsw....
..gg.....
.n.gg....
n........""", "shot": """
..n....w.
.n.n...ww
n...n.w..
n....w...
n...ww...
n..w.n...
n.w.n....
r..n.....
rr......."""
, "spell": """
....v....
..v.w.v..
...vvv...
.vvwwwvv.
vwvwYwvwv
.vvwwwvv.
...vvv...
..v.w.v..
....v....""", "blast": """
......y..
.....o...
....k....
..kkkkk..
.kkSkkkk.
.kSkkkkk.
.kkkkkkk.
.kkkkkkk.
..kkkkk.."""}
FEATHERED_MASK = """
..r......b..
..rr....bb..
...rr..bb...
.kkkkkkkkkk.
kwwwwggwwwwk
kwkkwwwwkkwk
kwkrkwwkrkwk
kwwkwwwwkwwk
.kwwwkkwwwk.
..kkrrrrkk..
....kkkk...."""
TOWEL = """
.kkkkkkkkkk.
kwwwwwwwwwwk
kwWwwwwWwwwk
kbbbbbbbbbbk
kwwwwwwwwwwk
kbbbbbbbbbbk
kwwWwwwwwWwk
kwwwwwwwwwwk
kwwwWwwWwwwk
kw.w.w.w.w.k
.k.k.k.k.k.."""
CUP = """
.kkkkkkkkkk.
kggggYgggGGk
kgkgYggggGkGk
kgkgYggggGkGk
.kkgYggggGkk
..kgggggGGk.
...kgggGGk..
....kgGGk...
.....kGk....
....kgGGk...
...kggGGGk..
...kkkkkkk.."""


WINNERS_CUP = """
................
...kkkkkkkkkk...
.kkkggYgggGGkkk.
kgkkgYggggGGkkGk
kg.kgYgrggGGk.Gk
kg.kgYrrrgGGk.Gk
.kgkgYgrggGGkGk.
..kkkgYggGGkkk..
.....kgYGGk.....
......kgGk......
......kgGk......
.....kgYGGk.....
....kkkkkkkk....
...krrrwwrrrk...
...krrrrrrrrk...
...kkkkkkkkkk..."""


def curtain():
    """one breadth of red velvet with a gold hem, for the closing credits"""
    folds = [0.42, 0.55, 0.72, 0.9, 1.0, 0.94, 0.8, 0.62, 0.48, 0.4, 0.5, 0.68, 0.86, 0.78, 0.6, 0.46]
    out = Image.new("RGBA", (16, 64), CLEAR)
    for x, light in enumerate(folds):
        for y in range(64):
            shade = light * (0.82 + 0.18 * y / 63)
            red, green, blue = (232, 178, 60) if y in (52, 53) or y >= 60 and (x + y) % 2 else (176, 24, 38)
            out.putpixel((x, y), (int(red * shade), int(green * shade), int(blue * shade), 255))
    return out


def art(text, palette=INK):
    return sprite(text.strip("\n").split("\n"), palette)


def framed(image, size):
    out = Image.new("RGBA", (size, size), CLEAR)
    out.alpha_composite(image, ((size - image.width) // 2, size - image.height))
    return out


def number(count):
    """a referee's card"""
    out = Image.new("RGBA", (12, 12), CLEAR)
    for y in range(12):
        for x in range(12):
            edge = min(x, y, 11 - x, 11 - y)
            out.putpixel((x, y), solid("#1a1018" if edge == 0 else "#d8302b" if edge == 1 else "#fffaf0"))
    for y, row in enumerate(DIGITS[count]):
        for x, key in enumerate(row):
            if key == "#":
                out.putpixel((x + 3, y + 3), solid("#1a1018"))
    return out


def note(kind):
    """an open book with a drawing of the blow its owner has read"""
    out = Image.new("RGBA", (15, 15), CLEAR)
    for y in range(15):
        for x in range(15):
            edge = min(x, y, 14 - x, 14 - y)
            out.putpixel((x, y), solid("#4d2412" if edge == 0 else "#ffd76a" if edge == 1 else "#f6eeda"))
    out.alpha_composite(art(NOTES[kind]), (3, 3))
    return out


def see_through(colour, alpha):
    return (*rgb(colour), int(alpha))


def spot():
    """a limelight: bright rim, warm haze"""
    out = Image.new("RGBA", (64, 64), CLEAR)
    for y in range(64):
        for x in range(64):
            away, turn = math.hypot(x - 31.5, y - 31.5), math.atan2(y - 31.5, x - 31.5)
            if away <= 31.5:
                rim = away > 28.5
                ray = away > 20 and math.sin(turn * 16) > 0.7
                out.putpixel((x, y), see_through("#fff6c8" if rim else "#ffd23f", 235 if rim else 170 if ray else 95))
    return out


def tile(edge, fill, picture):
    """repeats along a ring: v runs outwards from the inner edge"""
    out = Image.new("RGBA", (32, 32), CLEAR)
    for y in range(32):
        for x in range(32):
            out.putpixel((x, y), see_through(edge if picture(x, y) else fill, 210 if picture(x, y) else 85))
    return out


def chevron(x, y):
    return (y + abs(x - 15.5)) % 16 < 4


def hop(x, y):
    """arrows that say: up"""
    head = 6 <= y % 32 < 16 and abs(x - 15.5) < (y % 32) - 5
    return head or 16 <= y % 32 < 26 and abs(x - 15.5) < 4


def fuse():
    out = Image.new("RGBA", (16, 16), CLEAR)
    rnd = random_for("finale_fuse")
    for y in range(16):
        for x in range(16):
            wave = 7.5 + 2.2 * math.sin(y * math.pi / 8)
            away = abs(x - wave)
            if away < 4.6 and (away < 2.6 or rnd.random() > 0.55):
                out.putpixel((x, y), solid(("#2b2430", "#443a46", "#171219", "#ff8a1e")[3 if rnd.random() > 0.95 else rnd.randrange(3)]))
    return out


def scorch():
    out = Image.new("RGBA", (32, 32), CLEAR)
    rnd = random_for("finale_scorch")
    for y in range(32):
        for x in range(32):
            away = math.hypot(x - 15.5, y - 15.5) + rnd.random() * 4
            if away < 16:
                heat = (y * 3 + x * 5 + rnd.randrange(6)) % 11
                out.putpixel((x, y), solid("#fff6c8" if away < 5 and heat < 5 else "#ffd23f" if heat < 3 else "#ff8a1e" if heat < 7 else "#c8391a" if heat < 9 else "#3a1a14"))
    return out


QUILL = """
..........kkk.
........kkwwwk
......kkwwwWk.
.....kwwwwwk..
....kwwWwwk...
...kwwwwwk....
...kwWwwk.....
..kgwwwk......
..kGgkk.......
..kgk.........
.kkk..........
kkk...........
kk............"""
SANDBAG = """
......kk......
.....knnk.....
......kk......
....kksskk....
...ksssssSk...
..kssssssSSk..
.kssssssssSSk.
.kssskkkkssSk.
kssskssskssSSk
kssssskkssSSSk
kssssssssSSSSk
.kssssssSSSSk.
..kkSSSSSSkk..
....kkkkkk...."""


def build():
    prop = "entity/finale/"
    cloth = {**INK, "s": "#c7a66a", "S": "#8f7447"}
    save(framed(art(QUILL), 14), prop + "quill")
    save(framed(art(SANDBAG, cloth), 14), prop + "sandbag")
    for name, text, size in (("mask", MASK, 14), ("candle", CANDLE, 18), ("spark", SPARK, 12), ("keg", KEG, 17), ("chair", CHAIR, 17), ("throne", THRONE, 20)):
        save(framed(art(text), size), prop + name)
    for count in DIGITS:
        save(number(count), f"{prop}count_{count}")
    for kind in NOTES:
        save(note(kind), prop + "read_" + kind)
    save(spot(), "entity/mark/finale_spot")
    save(tile("#ffb347", "#d8321e", chevron), "entity/mark/finale_ring")
    save(tile("#fff6c8", "#7a4be0", hop), "entity/mark/finale_hop")
    save(fuse(), "entity/mark/finale_fuse")
    save(art(WINNERS_CUP), "item/winners_cup")
    save(curtain(), "gui/curtain")
    save(scorch(), "entity/puddle/finale_scorch")
    for name, text in (("finale_mask", FEATHERED_MASK), ("finale_towel", TOWEL), ("finale_cup", CUP)):
        image = art(text)
        save(framed(image, max(image.size)), "entity/missile/" + name)
