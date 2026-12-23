"""Draws the icon of the Spoiled effect: a cracked, mouldy heart. Run: python3 tools/textures/spoiled_effect.py"""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/crawlmode/textures/mob_effect/spoiled.png"

PALETTE = {
    ".": (0, 0, 0, 0),
    "o": (38, 30, 22, 255),
    "h": (188, 201, 104, 255),
    "m": (136, 152, 66, 255),
    "d": (94, 108, 44, 255),
    "s": (66, 76, 34, 255),
    "g": (74, 140, 88, 255),
}

ICON = """
..................
..................
...oooo....oooo...
..ohhmmo..ommmdo..
.ohhmmmdoohmmmmdo.
.ohmmmmoohmmggmdo.
.ohmmmmdoommgmmdo.
.ommgmmmoohmmmdso.
.ommmmmoohmmmmdso.
..ommmmdoommmdso..
...ommmmoohmdso...
....omgoohmdso....
.....ommoddso.....
......omodso......
.......ooso.......
........oo........
..................
..................
"""


def main():
    rows = ICON.split()
    assert len(rows) == 18 and all(len(row) == 18 for row in rows)
    image = Image.new("RGBA", (18, 18))
    image.putdata([PALETTE[char] for row in rows for char in row])
    OUT.parent.mkdir(parents=True, exist_ok=True)
    image.save(OUT)


if __name__ == "__main__":
    main()
