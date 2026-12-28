"""Draws the Floor Map's marks. Run from the repo root: python3 tools/textures/floor_map.py"""
import json
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path("src/main/resources/assets/crawlmode/textures/gui/sprites/floor_map")
OUTLINE = (24, 20, 30)
COLOURS = {
    "o": OUTLINE,
    "w": (255, 255, 255), "g": (190, 196, 212),
    "r": (240, 52, 44), "R": (255, 140, 120), "d": (164, 20, 28),
    "b": (70, 128, 255), "B": (170, 206, 255), "n": (34, 70, 190),
    "y": (255, 214, 74), "Y": (255, 244, 176), "a": (206, 138, 30),
    "p": (156, 98, 52), "q": (108, 62, 32), "l": (196, 134, 78),
    "m": (72, 214, 84), "M": (188, 255, 168), "k": (26, 128, 58),
}

MARKS = {
    "crawler": """
..ooo..
.oBBbo.
oBBbbbo
oBbbbno
obbbbno
.obnno.
..ooo..
""",
    "mate": """
..ooo..
.oMMmo.
oMMmmmo
oMmmmmo
ommmmko
.okkko.
..ooo..
""",
    "npc": """
...o...
..owo..
.owwwo.
owwwwgo
.owwgo.
..ogo..
...o...
""",
    "monster": """
.......
o.....o
rooooor
orRrrdo
.orrdo.
.orrdo.
..ooo..
""",
    "boss": """
.o...o...o.
oyo.oyo.oyo
oyyoyYyoyyo
oyyyyyyyyao
oooooooooo.
.owwwwwwgo.
.owoowoogo.
.owoowoogo.
.owwwowwgo.
..owowogo..
...ooooo...
""",
    "area_boss": """
.o.....o.....o.
oyo...oyo...oyo
oyyo.oyYyo.oyyo
oyyyoyyyyyoyyyo
oyyyyyyyyyyyyyo
oaraaaaraaaarao
ooooooooooooooo
.orRRRRRRRRRro.
.orooRRRRRooro.
.orooRRRRRooro.
.orrrrroorrrro.
..orrrrrrrrro..
...orrrrrrro...
...ororororo...
....ooooooo....
""",
    "safe_room_door": """
.ooooooooo.
.oyyyyyyao.
.oylppplao.
.oylpqplao.
.oylpppqao.
.oylpqpqao.
.oylppyqao.
.oylpqpqao.
.oylpppqao.
.oylpqpqao.
.ooooooooo.
""",
}


def mark(art):
    rows = art.strip("\n").split("\n")
    image = Image.new("RGBA", (len(rows[0]), len(rows)))
    for y, row in enumerate(rows):
        assert len(row) == image.width, row
        for x, char in enumerate(row):
            if char != ".":
                image.putpixel((x, y), COLOURS[char] + (255,))
    return image


def arrow():
    """Twice the resolution of the other marks, because the map turns it to any angle."""
    image = Image.new("RGBA", (22, 22))
    draw = ImageDraw.Draw(image)
    draw.polygon([(10, 0), (11, 0), (18, 20), (17, 21), (11, 17), (10, 17), (4, 21), (3, 20)], fill=OUTLINE + (255,))
    draw.polygon([(10, 4), (10, 14), (5, 18)], fill=(132, 255, 110, 255))
    draw.polygon([(11, 4), (11, 14), (16, 18)], fill=(38, 170, 62, 255))
    return image


def unexplored():
    image = Image.new("RGBA", (16, 16), (12, 10, 18, 255))
    for x in range(16):
        for y in range(16):
            if (x + y) % 8 == 0:
                image.putpixel((x, y), (30, 26, 42, 255))
    return image


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, art in MARKS.items():
        mark(art).save(OUT / f"{name}.png")
    arrow().save(OUT / "self.png")
    unexplored().save(OUT / "unexplored.png")
    scaling = {"type": "tile", "width": 16, "height": 16}
    (OUT / "unexplored.png.mcmeta").write_text(json.dumps({"gui": {"scaling": scaling}}, indent=2) + "\n")


if __name__ == "__main__":
    main()
