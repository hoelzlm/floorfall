"""Draws the Floor Map's marks. Run from the repo root: python3 tools/textures/floor_map.py"""
import json
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/crawlmode/textures/gui/sprites/floor_map")
OUTLINE = (24, 20, 30)
COLOURS = {
    "o": OUTLINE,
    "w": (255, 255, 255), "g": (190, 196, 212),
    "r": (240, 52, 44), "R": (255, 140, 120), "d": (164, 20, 28),
    "b": (70, 128, 255), "B": (170, 206, 255), "n": (34, 70, 190),
    "y": (255, 214, 74), "Y": (255, 244, 176), "a": (206, 138, 30),
    "G": (112, 255, 96), "e": (40, 176, 60),
    "p": (156, 98, 52), "q": (108, 62, 32), "l": (196, 134, 78),
}

MARKS = {
    "self": """
....o....
...oGo...
...oGo...
..oGGeo..
..oGGeo..
.oGGGeeo.
.oGGoeeo.
oGGo.oeeo
ooo...ooo
""",
    "crawler": """
..ooo..
.oBBbo.
oBBbbbo
oBbbbno
obbbbno
.obnno.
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
    unexplored().save(OUT / "unexplored.png")
    scaling = {"type": "tile", "width": 16, "height": 16}
    (OUT / "unexplored.png.mcmeta").write_text(json.dumps({"gui": {"scaling": scaling}}, indent=2) + "\n")


if __name__ == "__main__":
    main()
