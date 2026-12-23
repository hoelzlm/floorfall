"""Drawing helpers shared by every texture topic: colours, shading, materials and character sprites."""

import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/crawlmode"
CLEAR = (0, 0, 0, 0)
LIGHT = (255, 246, 220)
DARK = (22, 14, 34)


def rgb(colour):
    """'#rrggbb' or an (r, g, b) tuple to a tuple."""
    if isinstance(colour, str):
        return tuple(int(colour[i:i + 2], 16) for i in (1, 3, 5))
    return tuple(colour[:3])


def mix(one, other, share):
    one, other = rgb(one), rgb(other)
    return tuple(round(a + (b - a) * share) for a, b in zip(one, other))


def shade(colour, amount):
    """amount -1..1: below 0 towards a cool dark, above 0 towards a warm light."""
    amount = max(-1.0, min(1.0, amount))
    return mix(colour, DARK, -amount) if amount < 0 else mix(colour, LIGHT, amount)


def solid(colour):
    return (*rgb(colour), 255)


def sprite(rows, palette, size=None):
    """An image from rows of characters. '.' and ' ' stay clear, every other character is a palette key."""
    width = max(len(row) for row in rows)
    image = Image.new("RGBA", size or (width, len(rows)), CLEAR)
    for y, row in enumerate(rows):
        for x, key in enumerate(row):
            if key not in ". ":
                image.putpixel((x, y), solid(palette[key]))
    return image


def save(image, name):
    """Writes assets/crawlmode/textures/<name>.png."""
    path = ASSETS / "textures" / (name + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, optimize=True)


class Skin:
    """A material. Called for one texel of a face, it returns the colour there."""

    def __init__(self, base, kind="hide", contrast=1.0):
        self.base = rgb(base)
        self.paint = getattr(self, "_" + kind)
        self.contrast = contrast

    def face(self, side, width, height, rnd):
        """The texels of one face as a dict (x, y) -> colour."""
        tone = {"top": 0.10, "bottom": -0.28, "back": -0.06}.get(side, 0.0)
        cells = {}
        self.grain = [[rnd.random() for _ in range(width + 2)] for _ in range(height + 2)]
        for y in range(height):
            for x in range(width):
                fall = 0.0 if side in ("top", "bottom") else 0.10 - 0.24 * y / max(1, height - 1)
                amount = tone + fall + self.paint(x, y, width, height)
                cells[x, y] = shade(self.base, amount * self.contrast)
        return cells

    def _hide(self, x, y, w, h):
        edge = -0.10 if x in (0, w - 1) else 0
        return edge + round((self.grain[y][x] - 0.5) * 3) * 0.07

    def _wool(self, x, y, w, h):
        row = y // 2
        curl = self.grain[row][min(w, (x + row % 2) // 2)] - 0.5
        lower = -0.13 if y % 2 and (x + row) % 2 else 0.04
        return curl * 0.22 + lower

    def _metal(self, x, y, w, h):
        if x == 0 or y == 0:
            return 0.28
        if x == w - 1 or y == h - 1:
            return -0.36
        glint = 0.20 if (x + y) % 7 == 0 and self.grain[y][x] > 0.35 else 0
        return glint + (self.grain[y][0] - 0.5) * 0.16 - (0.16 if self.grain[y][x] > 0.90 else 0)

    def _cloth(self, x, y, w, h):
        fold = (0.05, -0.02, -0.14, 0.0)[(x + int(self.grain[0][0] * 4)) % 4]
        hem = -0.16 if y == h - 1 else 0
        return fold + hem + (self.grain[y][x] - 0.5) * 0.08

    def _wood(self, x, y, w, h):
        return (self.grain[0][x] - 0.5) * 0.4 + (-0.18 if self.grain[y][x] > 0.86 else 0)

    def _marble(self, x, y, w, h):
        vein = abs((x * 0.8 + y * 1.3 + self.grain[0][0] * 9 + self.grain[y // 2][1] * 2) % 7 - 3.5) < 0.6
        chip = -0.22 if (x in (0, w - 1) and self.grain[y][x] > 0.7) else 0
        return (-0.26 if vein else 0.04) + chip + (self.grain[y][x] - 0.5) * 0.05

    def _plain(self, x, y, w, h):
        return (self.grain[y][x] - 0.5) * 0.06


def random_for(*key):
    """Randomness that is the same on every run and every machine."""
    return random.Random("/".join(str(part) for part in key))
