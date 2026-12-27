"""Floor 6: what the Grand Mulch and the Maze Lord paint and grow, and what the newer Factions throw."""

from PIL import Image

from drawing import CLEAR, random_for, rgb, save, solid, sprite
from missiles import puddle

LOOKS = {
    "hothouse_clod": ({"k": "#1f150d", "s": "#5a3f2a", "S": "#7d5a3a", "c": "#8ab35a", "o": "#e0772a", "e": "#efe6d0"}, """
................
................
.....kkkk.......
...kkssSSkk.....
..kssSScSSsk....
..ksSsccssSkkk..
.ksssSSssssssok.
.kssoossSSsssok.
.ksssoSSsseSssk.
..kssssSseessk..
..kkscssssssk...
....kkssssskk...
......kkkkk.....
................
................
................"""),
    "hothouse_rot": ({"k": "#1a220c", "g": "#55661f", "G": "#8aa02c", "y": "#c8e05a"}, """
................
................
.......kk.......
......kGgk...k..
...kkkGyGgk.kyk.
..kGGgGGgggk.k..
..kGyGgGgggkk...
..kgGggGyGggk...
.kggggGggggggk..
.kgGyGgggGgggk..
.kggGggggggggk..
..kgggggGgggk...
...kkgggggkk....
.....kkkkk......
................
................"""),
    "hothouse_clipping": ({"k": "#14280f", "g": "#4f8f3a", "G": "#86bf55", "b": "#6b4b30"}, """
................
.........kk.....
........kGGk....
.......kGGgk....
....kk.kGggk....
...kGGkkggk.....
...kGggkbk......
....kggbbkkkk...
.....kkbkgGGGk..
......kbkgggGk..
.....kbk.kkgk...
....kbk....kk...
...kbk..........
..kbk...........
..kk............
................"""),
}


def tilth():
    """Freshly turned ground, safe to stand on: green furrows with a bright edge."""
    image = Image.new("RGBA", (64, 64), CLEAR)
    rnd = random_for("mark", "tilth")
    for y in range(64):
        for x in range(64):
            edge = min(x, y, 63 - x, 63 - y)
            if edge < 3:
                image.putpixel((x, y), (*rgb("#f4ffd9" if edge < 1 else "#38c9a4"), 235))
            else:
                image.putpixel((x, y), (*rgb("#38c9a4"), 130 if x % 10 < 3 and rnd.random() > 0.15 else 66))
    save(image, "entity/mark/hothouse_tilth")


def gateway():
    """The way out of the thorns: a green path with arrows pointing along it."""
    image = Image.new("RGBA", (32, 32), CLEAR)
    for y in range(32):
        for x in range(32):
            aside = abs(x - 15.5)
            arrow = 0 <= (y + aside) % 16 < 6 and aside < 11
            rim = aside > 13
            image.putpixel((x, y), (*rgb("#f4ffd9" if rim or arrow else "#38c9a4"), 235 if rim or arrow else 170))
    save(image, "entity/mark/hothouse_gateway")


def thorns():
    """A hedge of bramble: canes, leaves and red-tipped thorns, with gaps to see through."""
    image = Image.new("RGBA", (48, 32), CLEAR)
    rnd = random_for("mark", "thorns")
    for cane in range(12):
        x = rnd.randrange(48)
        for y in range(31, rnd.randrange(2, 12), -1):
            x = (x + rnd.choice((-1, 0, 0, 1))) % 48
            for wide in (0, 1):
                image.putpixel(((x + wide) % 48, y), solid("#3a2a1c" if wide else "#5a4128"))
            if y % 4 == cane % 4:
                side = 1 if cane % 2 else -1
                for out, colour in ((2, "#5a4128"), (3, "#c8384a")):
                    image.putpixel(((x + side * out) % 48, max(0, y - out + 2)), solid(colour))
    for _ in range(110):
        x, y = rnd.randrange(48), 4 + rnd.randrange(27)
        colour = rnd.choice(("#2a5527", "#3f7a35", "#6fa84a"))
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1), (2, 1)):
            image.putpixel(((x + dx) % 48, min(31, y + dy)), solid(colour))
    for x in range(48):
        image.putpixel((x, 31), solid("#d8321e"))
        image.putpixel((x, 30), solid("#d8321e"))
    save(image, "entity/mark/hothouse_thorns")


def build():
    tilth()
    gateway()
    thorns()
    puddle("hothouse_rot", "#2f3a14", "#55661f", "#8aa02c", "#c8e05a")
    for look, (palette, rows) in LOOKS.items():
        save(sprite(rows.strip("\n").split("\n"), palette, (16, 16)), "entity/missile/" + look)
