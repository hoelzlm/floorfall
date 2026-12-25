"""Draws the arsenal: weapons, explosives, potions, the armour set and the smoke effect icon.

Run from the repo root: python3 tools/textures/arms.py [preview.png]
Every item is drawn as flat materials at high resolution; tone and outline are added at 16x16.
"""
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ASSETS = Path("src/main/resources/assets/crawlmode/textures")
SCALE = 16
SPAN = 24

MATERIALS = {
    "wood": (132, 88, 48), "grip": (84, 48, 42), "gold": (240, 186, 48), "steel": (176, 188, 204), "dark": (74, 76, 92),
    "blue": (92, 140, 220), "red": (206, 48, 46), "crimson": (176, 30, 48), "paper": (242, 236, 214), "ink": (60, 56, 72),
    "ember": (255, 122, 32), "flame": (255, 214, 72), "cyan": (96, 232, 244), "ice": (142, 210, 248), "frost": (220, 246, 255),
    "copper": (216, 122, 78), "rope": (206, 176, 118), "leather": (150, 92, 50), "clay": (170, 92, 54), "brick": (166, 72, 56),
    "smoke": (128, 130, 142), "smokelight": (186, 188, 198), "violet": (140, 74, 210), "pink": (246, 142, 196),
    "glass": (206, 228, 236), "cork": (188, 142, 88), "ruby": (232, 40, 62), "sapphire": (52, 104, 240), "white": (244, 244, 248),
    "green": (92, 176, 72), "visor": (72, 200, 222), "soot": (48, 44, 56), "coral": (236, 104, 78), "pearl": (240, 226, 244),
}
NAMES = list(MATERIALS)


def scaled(colour, factor):
    return tuple(min(255, int(c * factor)) for c in colour)


def lightened(colour, share):
    return tuple(int(c + (255 - c) * share) for c in colour)


class Sketch:
    """Vector drawing on a 24x24 board; the middle 16x16 becomes the item."""

    def __init__(self, wide=1.0, high=1.0):
        self.wide, self.high = wide, high
        self.image = Image.new("L", (SPAN * SCALE, SPAN * SCALE), 0)
        self.draw = ImageDraw.Draw(self.image)

    def at(self, x, y):
        """Squeezes the board towards the lower end of the haft, so a wide head stays inside the tilted item."""
        return (12 + (x - 12) * self.wide) * SCALE, (22 - (22 - y) * self.high) * SCALE

    def rect(self, material, x0, y0, x1, y1):
        self.poly(material, (x0, y0), (x1, y0), (x1, y1), (x0, y1))

    def poly(self, material, *points):
        self.draw.polygon([self.at(x, y) for x, y in points], fill=NAMES.index(material) + 1)

    def disc(self, material, x, y, r):
        self.draw.ellipse([*self.at(x - r, y - r), *self.at(x + r, y + r)], fill=NAMES.index(material) + 1)

    def hole(self, x, y, r):
        self.draw.ellipse([*self.at(x - r, y - r), *self.at(x + r, y + r)], fill=0)

    def line(self, material, width, *points):
        self.draw.line([self.at(x, y) for x, y in points], fill=NAMES.index(material) + 1,
                       width=int(width * SCALE), joint="curve")

    def pixels(self, tilt):
        image = self.image.rotate(-45, resample=Image.NEAREST) if tilt else self.image
        edge = (SPAN - 16) // 2
        cells = {}
        for y in range(16):
            for x in range(16):
                box = image.crop(((x + edge) * SCALE, (y + edge) * SCALE, (x + edge + 1) * SCALE, (y + edge + 1) * SCALE))
                counts = box.histogram()
                best = max(range(1, len(NAMES) + 1), key=lambda i: counts[i])
                if sum(counts[1:len(NAMES) + 1]) >= 0.42 * SCALE * SCALE:
                    cells[x, y] = NAMES[best - 1]
        return cells


def shaded(cells, touch_ups=()):
    marks = {(x, y): material for x, y, material in touch_ups}
    cells = {**cells, **marks}
    out = Image.new("RGBA", (16, 16))
    for (x, y), material in cells.items():
        colour = MATERIALS[material]
        lit = sum(cells.get(n) != material for n in ((x - 1, y), (x, y - 1)))
        dark = sum(cells.get(n) != material for n in ((x + 1, y), (x, y + 1)))
        if (x, y) in marks:
            pass
        elif lit > dark:
            colour = lightened(colour, 0.22 * lit)
        elif dark > lit:
            colour = scaled(colour, 1 - 0.17 * dark)
        out.putpixel((x, y), (*colour, 255))
    for y in range(16):
        for x in range(16):
            near = [cells[n] for n in ((x, y - 1), (x - 1, y), (x + 1, y), (x, y + 1)) if n in cells]
            if (x, y) not in cells and near:
                out.putpixel((x, y), (*scaled(MATERIALS[near[0]], 0.32), 255))
    return out


def haft(s, top, bottom=22.6, width=2.2, material="wood", grip=5):
    s.rect(material, 12 - width / 2, top, 12 + width / 2, bottom)
    s.rect("grip", 12 - width / 2, bottom - grip, 12 + width / 2, bottom)


def bellringer(s):
    haft(s, 7)
    s.poly("gold", (6, 4), (8, 3), (15, 2.4), (18, 0.8), (18, 10.2), (15, 8.6), (8, 8), (6, 7))
    s.rect("copper", 14.6, 2.2, 16, 8.8)
    s.disc("dark", 18.8, 5.5, 1.5)


def second_opinion(s):
    s.poly("steel", (9.2, 15), (9.2, 3), (10.8, 0.6), (12, 3), (12, 15))
    s.poly("crimson", (13.2, 15), (13.2, 8), (14.6, 5.4), (15.8, 8), (15.8, 15))
    s.rect("gold", 7, 14.6, 17.4, 16.4)
    s.rect("grip", 11, 16.4, 13, 21)
    s.disc("gold", 12, 21.6, 1.3)


def overdue_notice(s):
    haft(s, 3, 22.6, 2.2, "ink", 4)
    s.poly("steel", (13.4, 1), (13.4, 5.4), (9.4, 6), (6.2, 8.6), (3.4, 14.4), (2, 9.4), (4, 4.6), (8, 1.6))
    s.rect("gold", 11, 4.8, 13, 6.6)
    s.poly("paper", (13, 8), (18, 8), (18, 14), (13, 14))
    s.rect("red", 14.2, 10, 16.8, 12)


def grudgekeeper(s):
    haft(s, 2, 22.6, 2.2, "wood", 5)
    s.poly("dark", (11, 4), (7.6, 1.6), (5, 5.6), (5, 8.6), (7.6, 12), (11, 9.4))
    s.poly("dark", (13, 4), (16.4, 1.6), (19, 5.6), (19, 8.6), (16.4, 12), (13, 9.4))
    s.poly("steel", (7.6, 1.6), (6, 1.8), (3.6, 5.6), (3.6, 8.6), (6, 12), (7.6, 12), (5.4, 8.6), (5.4, 5.6))
    s.poly("steel", (16.4, 1.6), (18, 1.8), (20.4, 5.6), (20.4, 8.6), (18, 12), (16.4, 12), (18.6, 8.6), (18.6, 5.6))
    s.disc("ruby", 12, 6.8, 1.9)


def party_line(s):
    haft(s, 7, 22.6, 2.2, "ink", 5)
    s.rect("copper", 10.4, 10, 13.6, 11.6)
    s.rect("copper", 10.4, 13.4, 13.6, 15)
    s.line("gold", 2.2, (6, 6.6), (8, 7.8), (12, 8.4), (16, 7.8), (18, 6.6))
    s.disc("gold", 6.2, 4.6, 2.3)
    s.disc("gold", 17.8, 4.6, 2.3)
    s.poly("cyan", (12.6, 0.4), (10, 4.6), (12, 4.6), (11, 7.6), (14.4, 3.2), (12.4, 3.2), (14, 0.4))


def cold_shoulder(s):
    haft(s, 10, 22.6, 2.2, "steel", 5)
    s.poly("blue", (8, 9), (16, 9), (14, 12.4), (10, 12.4))
    s.poly("ice", (12, 0.6), (15, 4.6), (14, 10), (10, 10), (9, 4.6))
    s.poly("frost", (12, 0.6), (12, 10), (10, 10), (9, 4.6))
    s.poly("ice", (7.4, 3.4), (9, 9.4), (7.4, 10), (5.4, 6.4))
    s.poly("ice", (16.6, 3.4), (18.6, 6.4), (16.6, 10), (15, 9.4))


def long_goodbye(s):
    s.rect("dark", 10.2, 7.6, 13.8, 18)
    s.rect("copper", 9.6, 9, 14.4, 10.6)
    s.poly("wood", (10.4, 16.6), (13.6, 16.6), (15.6, 22.4), (11.4, 22.4))
    s.disc("rope", 8.8, 14, 2.5)
    s.hole(8.8, 14, 0.7)
    s.rect("steel", 11, -0.6, 13, 8)
    s.line("steel", 1.9, (12, 7), (6, 5.6), (5.4, 1.6))
    s.line("steel", 1.9, (12, 7), (18, 5.6), (18.6, 1.6))


def return_to_sender(s):
    for i in range(6):
        a = math.radians(60 * i + 12)
        b = a + math.radians(44)
        s.poly("steel", (12 + 5 * math.cos(a), 12 + 5 * math.sin(a)), (12 + 7.6 * math.cos(b), 12 + 7.6 * math.sin(b)),
               (12 + 5 * math.cos(b), 12 + 5 * math.sin(b)))
    s.disc("steel", 12, 12, 5.8)
    s.rect("paper", 8, 9, 16, 15)


def compound_interest(s):
    s.line("rope", 2.4, (12, 22), (12, 13.4))
    s.line("coral", 2.6, (12, 14), (7, 10.6), (6, 4))
    s.line("coral", 2.6, (12, 14), (17, 10.6), (18, 4))
    s.line("paper", 1.1, (6, 4.6), (12, 8.6), (18, 4.6))
    s.disc("pearl", 12, 7, 3)
    s.disc("gold", 12, 14.4, 1.8)


def last_dance(s):
    haft(s, 15.6, width=1.6)
    s.disc("gold", 12, 15.6, 3.6)
    s.disc("crimson", 12, 15.6, 1.8)
    s.poly("white", (11, 13), (13, 13), (12.6, 0.8), (11.4, 0.8))
    s.poly("crimson", (13.4, 17), (20, 20.4), (17, 21.4), (17.6, 23.4), (12.4, 18.6))


def slow_burn(s):
    haft(s, 7.6, width=2.4)
    s.disc("crimson", 12, 6.4, 3.4)
    s.disc("flame", 12, 4.6, 3)
    s.disc("white", 12, 5.4, 1.4)
    s.rect("rope", 10.2, 12, 13.8, 14)
    s.rect("rope", 10.2, 17, 13.8, 19)


def showstopper(s):
    haft(s, 13, width=2.6)
    s.poly("gold", (5, 1.4), (19, 1.4), (17.6, 9), (14, 12), (10, 12), (6.4, 9))
    s.rect("gold", 2.4, 3, 5.6, 5)
    s.rect("gold", 18.4, 3, 21.6, 5)
    s.rect("gold", 9, 12, 15, 14)
    s.disc("crimson", 12, 6.4, 2.4)
    s.disc("white", 12, 6.4, 1)


def prime_cut(s):
    haft(s, 13, width=2.4)
    s.poly("steel", (4.4, 2), (19.6, 2), (20.4, 12.4), (4.4, 13.6))
    s.poly("white", (4.4, 11.8), (20.3, 10.6), (20.4, 12.4), (4.4, 13.6))
    s.hole(17.4, 4.6, 1.1)
    s.rect("crimson", 7, 5, 11.6, 9)
    s.disc("pink", 9.2, 7, 1.2)


def special_delivery(s):
    s.rect("leather", 3.6, 7, 20.4, 20.4)
    s.poly("cork", (3.6, 7), (7.2, 3.4), (22, 3.4), (20.4, 7))
    s.rect("rope", 10.6, 3.4, 13.6, 20.4)
    s.rect("paper", 5, 12.4, 10, 18)
    s.disc("ice", 17, 14.8, 2.4)


def snowball_effect(s):
    haft(s, 12, width=2.2)
    s.disc("frost", 12, 7.6, 6.6)
    s.disc("white", 10.4, 6, 3.4)
    s.disc("ice", 15.4, 10, 2)
    s.rect("red", 9.6, 14, 14.6, 16)


def small_change(s):
    s.disc("leather", 11.4, 14.4, 4.8)
    s.poly("leather", (8.4, 7.4), (14.4, 7.4), (13.4, 11), (9.4, 11))
    s.rect("rope", 8.6, 9.2, 14.2, 10.4)
    s.disc("gold", 16.6, 16.8, 2)
    s.disc("gold", 7.2, 17.6, 1.6)
    s.disc("gold", 16.8, 7.4, 1.7)


def cause(s):
    s.line("ember", 2.6, (12, 15), (11, 9), (9, 5.4), (6.4, 3.4))
    s.line("flame", 1.2, (12.6, 14), (12, 9), (10.2, 5.8), (7.8, 3.8))
    s.poly("dark", (8, 14.4), (17, 16.4), (16.6, 18), (7.6, 16))
    s.rect("crimson", 11, 17, 13.4, 21.4)
    s.disc("gold", 12.2, 22, 1.5)


def effect(s):
    s.line("blue", 2.6, (12, 15), (13, 9), (15, 5.4), (17.6, 3.4))
    s.line("cyan", 1.2, (11.4, 14), (12, 9), (13.8, 5.8), (16.2, 3.8))
    s.poly("dark", (16, 14.4), (7, 16.4), (7.4, 18), (16.4, 16))
    s.rect("sapphire", 10.6, 17, 13, 21.4)
    s.disc("steel", 11.8, 22, 1.5)


def grassroots_movement(s):
    haft(s, 9.5, 23, 2.2, "wood", 4)
    s.line("clay", 2.4, (12, 11), (7, 9), (6.8, 3.6))
    s.line("clay", 2.4, (12, 11), (17, 9), (17.2, 3.6))
    s.line("clay", 2.4, (12, 12), (12, 0.8))
    s.line("green", 1.5, (13, 20), (16.6, 17.2), (13.4, 14.6), (9, 12.6), (11.6, 10))
    s.poly("green", (16, 18), (20.4, 15), (20.6, 19), (17.6, 20))
    s.poly("green", (9.6, 13.6), (5, 12.4), (4.6, 16), (8, 16.2))
    s.disc("gold", 12, 10.8, 1.7)


def glass_ceiling(s):
    haft(s, 14, 23.2, 2.2, "ink", 4)
    s.poly("glass", (5.2, 13), (5.2, 6.6), (7.4, 3.4), (12, 2), (16.6, 3.4), (18.8, 6.6), (18.8, 13))
    s.poly("ice", (7, 12), (7, 7.4), (8.6, 5), (12, 3.8), (15.4, 5), (17, 7.4), (17, 12))
    s.poly("violet", (12, 10.6), (8, 6.4), (8.4, 9.8), (9.4, 11.6))
    s.poly("pink", (12, 10.6), (16, 6.4), (15.6, 9.8), (14.6, 11.6))
    s.line("ink", 1.1, (12, 6.8), (12, 12))
    s.disc("gold", 12, 1.4, 1.4)
    s.rect("gold", 4, 12.6, 20, 15)


def cut_to_the_chase(s):
    haft(s, 15, 23.4, 2.4, "red", 4)
    s.rect("ink", 4.4, 6.4, 19.6, 15.4)
    s.rect("white", 5.8, 10.6, 18.2, 11.6)
    s.rect("white", 5.8, 12.8, 13, 13.8)
    s.rect("white", 11.4, 10.6, 12.4, 13.8)
    s.poly("white", (4, 5.6), (19, 1), (19.8, 3.6), (4.8, 8))
    for x in (5.6, 10, 14.4):
        s.poly("ink", (x, 7.6 - (x - 4.6) * 0.3), (x + 2.2, 6.9 - (x - 4.6) * 0.3), (x + 1.2, 4.2 - (x - 4.6) * 0.3), (x - 1, 4.9 - (x - 4.6) * 0.3))
    s.disc("gold", 5, 7, 1)


def curb_appeal(s):
    haft(s, 15, 23.4, 2.2, "wood", 4)
    s.poly("brick", (3.4, 6.4), (12, 0.6), (20.6, 6.4))
    s.rect("paper", 5, 6.4, 19, 16)
    s.rect("wood", 5, 9.8, 19, 10.8)
    s.rect("cyan", 6.6, 7.2, 9.6, 9.4)
    s.rect("cyan", 14.4, 7.2, 17.4, 9.4)
    s.rect("cyan", 14.4, 11.8, 17.4, 14.2)
    s.rect("green", 14, 14.2, 17.8, 15.4)
    s.rect("red", 7, 11.6, 10.4, 16)
    s.disc("gold", 9.6, 13.8, 0.5)


def stage_left(s):
    s.poly("steel", (11, 15), (11, 4), (12, 1), (13, 4), (13, 15))
    s.poly("violet", (6, 15), (12, 12.8), (18, 15), (16.4, 17.4), (12, 16.4), (7.6, 17.4))
    s.rect("soot", 11, 16.6, 13, 21.4)
    s.disc("violet", 12, 22, 1.4)


def trading_places(s):
    s.poly("steel", (12, 0), (15.4, 7), (13, 11.4), (11, 11.4), (8.6, 7))
    s.poly("violet", (12, 3), (13.6, 7), (12, 9.6), (10.4, 7))
    s.rect("paper", 11, 11.4, 13, 17.6)
    s.disc("gold", 12, 20, 2.9)
    s.hole(12, 20, 1.5)
    s.poly("red", (13, 12), (18, 11), (16.6, 13.4), (18.4, 15.4), (13, 14.6))


def ups_and_downs(s):
    s.disc("red", 12, 13.6, 6)
    s.disc("white", 12, 13.6, 3.9)
    s.disc("sapphire", 12, 13.6, 2.4)
    s.line("paper", 1.1, (16.6, 9), (17.4, 5), (14.6, 4.2))


def ups_and_downs_out(s):
    s.disc("paper", 12, 15, 3.4)
    s.hole(12, 15, 2)
    s.line("paper", 1.1, (12, 12), (12, 7), (13, 2))


def cutting_remark(s):
    s.rect("leather", 5.4, 13, 8.4, 20)
    s.disc("gold", 6.9, 19.6, 1.7)
    s.line("rope", 1.6, (7, 13), (6.8, 9), (9, 5.8), (13, 5), (16.6, 7), (17, 11), (14.4, 13.6), (11.6, 12.6), (11.8, 9.8), (14, 9.6))
    s.line("rope", 1.4, (17, 11), (18, 15), (17, 18.4))
    s.disc("red", 16.8, 18.8, 1.4)


def red_tape(s):
    s.poly("wood", (11.4, 14), (15.4, 14), (18.6, 20), (14.4, 20))
    s.poly("dark", (5.6, 13), (18.4, 12), (18.4, 15.4), (9, 15.4))
    s.disc("red", 12.6, 9, 5)
    s.disc("paper", 12.6, 9, 2.6)
    s.hole(12.6, 9, 1.1)
    s.line("red", 1.8, (8.4, 11.6), (5, 15), (5, 19.4))
    s.rect("steel", 4.6, 12, 7, 14)


def borrowed_time(s):
    haft(s, 12, 22.6, 2.2, "wood", 5)
    s.rect("gold", 6.6, 0.8, 17.4, 2.8)
    s.rect("gold", 6.6, 11, 17.4, 13)
    s.poly("cyan", (7.4, 2.8), (16.6, 2.8), (13.2, 6.9), (16.6, 11), (7.4, 11), (10.8, 6.9))
    s.poly("ember", (9.6, 4.8), (14.4, 4.8), (12, 7.4))
    s.poly("ember", (7.4, 11), (12, 8), (16.6, 11))


def understudy(face, brow, extra):
    def draw(s):
        haft(s, 10, 22.6, 2, "gold", 4)
        s.poly(face, (6.6, 1.6), (17.4, 1.6), (17.4, 7), (15, 11), (12, 12.4), (9, 11), (6.6, 7))
        s.rect(brow, 6.6, 1, 17.4, 2.8)
        s.poly("ink", (8.2, 4.6), (11, 5.2), (10.8, 6.6), (8.4, 6.4))
        s.poly("ink", (15.8, 4.6), (13, 5.2), (13.2, 6.6), (15.6, 6.4))
        extra(s)
    return draw


def smiling(s):
    s.line("ink", 1.3, (9.4, 8.2), (12, 9.8), (14.6, 8.2))


def growling(s):
    s.rect("ink", 9, 8, 15, 9.8)
    s.poly("dark", (6.6, 3), (3.6, 0), (4.4, 5))
    s.poly("dark", (17.4, 3), (20.4, 0), (19.6, 5))


def soothing(s):
    s.line("ink", 1.2, (10.4, 9), (13.6, 9))
    s.line("green", 1.8, (6, 6), (4.4, 10), (5.4, 13))
    s.line("green", 1.8, (18, 6), (19.6, 10), (18.6, 13))


def crowned(s):
    s.poly("gold", (6.2, 2.8), (6, -1), (8.6, 0.8), (10, -1.8), (12, 0.6), (14, -1.8), (15.4, 0.8), (18, -1), (17.8, 2.8))
    s.line("ink", 1.3, (9, 9.6), (12, 8), (15, 9.6))


def short_fuse(s):
    s.rect("red", 7.6, 8, 11, 20)
    s.rect("red", 13, 8, 16.4, 20)
    s.rect("crimson", 10.2, 7, 13.8, 21)
    s.rect("rope", 7.2, 11, 16.8, 12.6)
    s.rect("rope", 7.2, 16, 16.8, 17.6)
    s.line("ink", 1.2, (12, 7), (12, 4.6), (13.4, 3))
    s.disc("flame", 13.8, 2.2, 1.6)


def firewater_jug(s):
    s.disc("clay", 11.6, 14.4, 5)
    s.rect("clay", 10, 7.6, 13.2, 11)
    s.line("clay", 1.3, (13, 8.8), (16.8, 9.4), (16.6, 13))
    s.rect("paper", 10.2, 6.6, 13, 8)
    s.poly("ember", (11.6, 4.2), (13.6, 6.6), (9.8, 6.6))


def chimney_bomb(s):
    s.rect("brick", 8, 11, 16, 19.6)
    s.rect("smokelight", 7, 9.6, 17, 11.4)
    s.disc("smoke", 10, 7, 2.2)
    s.disc("smokelight", 13.4, 6.4, 2.4)
    s.disc("smoke", 15.6, 8, 1.6)


def doorstep_surprise(s):
    s.rect("green", 5.4, 11, 18.6, 19)
    s.rect("green", 4.8, 9.6, 19.2, 12)
    s.rect("red", 11, 9.6, 13, 19)
    s.poly("red", (12, 9.6), (7.4, 9), (8.2, 5.8))
    s.poly("red", (12, 9.6), (16.6, 9), (15.8, 5.8))


def group_hug(s):
    s.disc("violet", 12, 11.6, 5.4)
    s.line("pink", 1.8, (6.2, 10), (6.4, 15), (11, 16))
    s.line("pink", 1.8, (17.8, 10), (17.6, 13), (13.4, 13.6))
    s.rect("dark", 10.8, 5, 13.2, 7)


def potion(liquid):
    def draw(s):
        s.disc("glass", 12, 14, 5.2)
        s.rect("glass", 10.2, 7, 13.8, 11)
        s.disc(liquid, 12, 14.4, 3.9)
        s.rect("cork", 10.6, 5, 13.4, 7.2)
    return draw


def helmet(s):
    s.disc("red", 12, 11.6, 5.8)
    s.rect("red", 6.2, 11.6, 17.8, 16.6)
    s.rect("white", 11, 5.4, 13, 11)
    s.rect("visor", 8, 11, 17.8, 14.2)


def chestplate(s):
    s.poly("red", (5, 5.4), (9.6, 5.4), (10.6, 7), (13.4, 7), (14.4, 5.4), (19, 5.4), (19, 10.4), (16.6, 10.4),
           (16.6, 18.6), (7.4, 18.6), (7.4, 10.4), (5, 10.4))
    s.rect("white", 5, 8, 7, 10.4)
    s.rect("white", 17, 8, 19, 10.4)
    s.rect("soot", 7.4, 16.6, 16.6, 18.6)


def leggings(s):
    s.poly("red", (7, 5.2), (17, 5.2), (17, 18.8), (13.2, 18.8), (13, 10.6), (11, 10.6), (10.8, 18.8), (7, 18.8))
    s.rect("soot", 7, 5.2, 17, 7.2)
    s.rect("white", 7, 7.2, 8.2, 18.8)
    s.rect("white", 15.8, 7.2, 17, 18.8)


def boots(s):
    s.poly("red", (6.2, 8), (10, 8), (10, 17.8), (5, 17.8), (5, 14.8), (6.2, 14))
    s.poly("red", (14, 8), (17.8, 8), (17.8, 14), (19, 14.8), (19, 17.8), (14, 17.8))
    s.rect("white", 6.2, 8, 10, 9.8)
    s.rect("white", 14, 8, 17.8, 9.8)
    s.rect("soot", 5, 16.8, 10, 18.4)
    s.rect("soot", 14, 16.8, 19, 18.4)


STAR = ((7, 7), (8, 7), (7, 8), (8, 8), (7, 6), (6, 7), (9, 7))
ITEMS = {
    "bellringer": (bellringer, (0.8, 0.78), ()),
    "second_opinion": (second_opinion, (0.95, 0.92), ()),
    "overdue_notice": (overdue_notice, (0.8, 0.78), ()),
    "grudgekeeper": (grudgekeeper, (0.8, 0.78), ()),
    "party_line": (party_line, (0.8, 0.78), ()),
    "cold_shoulder": (cold_shoulder, (0.8, 0.78), ()),
    "long_goodbye": (long_goodbye, (0.8, 0.78), ()),
    "return_to_sender": (return_to_sender, False, (
        (4, 5, "ink"), (5, 6, "ink"), (6, 7, "ink"), (11, 5, "ink"), (10, 6, "ink"), (9, 7, "ink"),
        (7, 8, "red"), (8, 8, "red"), (7, 9, "red"), (8, 9, "red"))),
    "compound_interest": (compound_interest, (0.95, 0.92), ()),
    "last_dance": (last_dance, (0.95, 0.92), ()),
    "slow_burn": (slow_burn, (0.95, 0.92), ()),
    "showstopper": (showstopper, (0.78, 0.76), ()),
    "prime_cut": (prime_cut, (0.9, 0.86), ()),
    "special_delivery": (special_delivery, False, ()),
    "snowball_effect": (snowball_effect, (0.9, 0.86), ()),
    "small_change": (small_change, False, ((6, 10, "gold"), (7, 9, "gold"), (8, 10, "gold"), (7, 11, "gold"))),
    "cause": (cause, (0.95, 0.9), ()),
    "effect": (effect, (0.95, 0.9), ()),
    "grassroots_movement": (grassroots_movement, (0.76, 0.76), ()),
    "glass_ceiling": (glass_ceiling, (0.8, 0.8), ()),
    "cut_to_the_chase": (cut_to_the_chase, (0.82, 0.8), ()),
    "curb_appeal": (curb_appeal, (0.82, 0.8), ()),
    "stage_left": (stage_left, (0.95, 0.92), ()),
    "trading_places": (trading_places, (0.95, 0.86), ()),
    "ups_and_downs": (ups_and_downs, False, ()),
    "ups_and_downs_out": (ups_and_downs_out, False, ()),
    "cutting_remark": (cutting_remark, False, ()),
    "red_tape": (red_tape, False, ()),
    "borrowed_time": (borrowed_time, (0.8, 0.82), ()),
    "understudy": (understudy("white", "violet", smiling), (0.8, 0.82), ()),
    "understudy_heavy": (understudy("brick", "crimson", growling), (0.8, 0.8), ()),
    "understudy_medic": (understudy("frost", "green", soothing), (0.8, 0.82), ()),
    "understudy_lead": (understudy("pink", "gold", crowned), (0.8, 0.76), ()),
    "short_fuse": (short_fuse, (0.9, 0.85), ()),
    "firewater_jug": (firewater_jug, False, (
        (5, 9, "paper"), (7, 9, "paper"), (6, 10, "paper"), (5, 11, "paper"), (7, 11, "paper"),
        (9, 9, "paper"), (9, 11, "paper"), (7, 1, "flame"), (7, 2, "flame"))),
    "chimney_bomb": (chimney_bomb, False, (
        *((x, 10, "paper") for x in range(4, 12)), *((x, 13, "paper") for x in range(4, 12)),
        (6, 8, "paper"), (6, 9, "paper"), (10, 8, "paper"), (10, 9, "paper"), (8, 11, "paper"), (8, 12, "paper"),
        (6, 14, "paper"), (6, 15, "paper"), (10, 14, "paper"), (10, 15, "paper"))),
    "doorstep_surprise": (doorstep_surprise, False, ((7, 4, "flame"), (8, 4, "flame"), (7, 5, "flame"), (8, 5, "flame"))),
    "group_hug": (group_hug, False, (
        (6, 6, "white"), (9, 6, "white"), (6, 7, "ink"), (9, 7, "ink"), (9, 0, "flame"), (8, 0, "rope"))),
    "red_rescue": (potion("ruby"), False, (
        (8, 9, "white"), (8, 10, "white"), (8, 11, "white"), (7, 10, "white"), (9, 10, "white"))),
    "blue_refill": (potion("sapphire"), False, (
        (9, 8, "white"), (8, 9, "white"), (7, 10, "white"), (8, 10, "white"), (9, 10, "white"), (8, 11, "white"),
        (7, 12, "white"))),
    "stunt_double_helmet": (helmet, False, ()),
    "stunt_double_chestplate": (chestplate, False, tuple((x, y + 1, "gold") for x, y in STAR)),
    "stunt_double_leggings": (leggings, False, ()),
    "stunt_double_boots": (boots, False, ()),
}


def item(name):
    draw, tilt, touch_ups = ITEMS[name]
    sketch = Sketch(*tilt) if tilt else Sketch()
    draw(sketch)
    return shaded(sketch.pixels(bool(tilt)), touch_ups)


def panel(image, x, y, width, height, material, rows=None):
    """One face of a worn piece: lit from above, darker towards its edges."""
    for dy in range(height):
        for dx in range(width):
            name = (rows or {}).get((dx, dy), material)
            colour = MATERIALS[name]
            if dx in (0, width - 1) or dy == height - 1:
                colour = scaled(colour, 0.78)
            elif dy == 0 or (dx * 7 + dy * 5) % 11 == 0:
                colour = lightened(colour, 0.14)
            image.putpixel((x + dx, y + dy), (*colour, 255))


def cuboid(image, u, v, width, height, depth, faces):
    """Paints the four side faces of a box in the vanilla layout; faces maps a side to its painter arguments."""
    left = {"right": (u, depth), "front": (u + depth, width), "left": (u + depth + width, depth), "back": (u + 2 * depth + width, width)}
    for side, (x, span) in left.items():
        first, last, material, rows = faces(side, span)
        if last > first:
            panel(image, x, v + depth + first, span, last - first, material, {(dx, dy - first): m for (dx, dy), m in rows.items()})


def worn_upper():
    image = Image.new("RGBA", (64, 32))
    panel(image, 8, 0, 8, 8, "red", {(x, y): "white" for x in (3, 4) for y in range(8)})

    def head(side, span):
        rows = {}
        if side == "front":
            rows = {(x, y): "visor" for x in range(1, 7) for y in (3, 4)} | {(x, 5): "soot" for x in range(1, 7)}
            rows |= {(x, y): "white" for x in (3, 4) for y in (0, 1)}
        elif side == "back":
            rows = {(x, y): "white" for x in (3, 4) for y in range(7)}
        else:
            rows = {(x, 3): "soot" for x in range(span)}
        return 0, 8, "red", rows

    def body(side, span):
        rows = {(x, 10): "soot" for x in range(span)} | {(x, 11): "soot" for x in range(span)}
        if side == "front":
            rows |= {(x, y): "gold" for x, y in ((3, 3), (4, 3), (2, 4), (3, 4), (4, 4), (5, 4), (3, 5), (4, 5), (2, 6), (5, 6))}
        if side == "back":
            rows |= {(x, y): "white" for x in (1, 6) for y in range(10)}
        return 0, 12, "red", rows

    def arm(side, span):
        return 0, 9, "red", {(x, y): "white" for x in range(span) for y in (3, 4)} | {(x, 8): "soot" for x in range(span)}

    def boot(side, span):
        return 7, 12, "red", {(x, 7): "white" for x in range(span)} | {(x, 11): "soot" for x in range(span)}

    cuboid(image, 0, 0, 8, 8, 8, head)
    cuboid(image, 16, 16, 8, 12, 4, body)
    cuboid(image, 40, 16, 4, 12, 4, arm)
    cuboid(image, 0, 16, 4, 12, 4, boot)
    panel(image, 20, 16, 8, 4, "red")
    panel(image, 44, 16, 4, 4, "red")
    panel(image, 8, 16, 4, 4, "soot")
    return image


def worn_leggings():
    image = Image.new("RGBA", (64, 32))

    def waist(side, span):
        return 7, 12, "soot", {(x, 9): "gold" for x in range(span) if side == "front" and x in (3, 4)}

    def leg(side, span):
        stripe = {(x, y): "white" for x in (1, 2) for y in range(12)} if side in ("left", "right") else {}
        return 0, 10, "red", stripe

    cuboid(image, 16, 16, 8, 12, 4, waist)
    cuboid(image, 0, 16, 4, 12, 4, leg)
    return image


def smoke_blind():
    sketch = Sketch()
    sketch.disc("smoke", 9.4, 12.6, 3.4)
    sketch.disc("smokelight", 13, 10.4, 3.8)
    sketch.disc("smoke", 16, 13.4, 2.8)
    sketch.rect("smoke", 8, 13, 17, 16)
    icon = Image.new("RGBA", (18, 18))
    icon.paste(shaded(sketch.pixels(False), ((6, 9, "ink"), (7, 10, "ink"), (6, 11, "ink"), (10, 9, "ink"), (9, 10, "ink"), (10, 11, "ink"))), (1, 1))
    return icon


def effect_icon(draw):
    sketch = Sketch()
    draw(sketch)
    icon = Image.new("RGBA", (18, 18))
    icon.paste(shaded(sketch.pixels(False)), (1, 1))
    return icon


def marked(s):
    s.disc("red", 12, 12, 7)
    s.disc("white", 12, 12, 4.8)
    s.disc("red", 12, 12, 2.6)


def vanished(s):
    s.poly("violet", (5, 9), (12, 6), (19, 9), (18, 14), (14.6, 15), (12, 13), (9.4, 15), (6, 14))
    s.hole(9, 11, 1.4)
    s.hole(15, 11, 1.4)


def main():
    images = {ASSETS / f"item/{name}.png": item(name) for name in ITEMS}
    images[ASSETS / "entity/equipment/humanoid/stunt_double.png"] = worn_upper()
    images[ASSETS / "entity/equipment/humanoid_leggings/stunt_double.png"] = worn_leggings()
    images[ASSETS / "mob_effect/smoke_blind.png"] = smoke_blind()
    images[ASSETS / "mob_effect/marked.png"] = effect_icon(marked)
    images[ASSETS / "mob_effect/vanished.png"] = effect_icon(vanished)
    for path, image in images.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path)
    if len(sys.argv) > 1:
        sheet = Image.new("RGBA", (7 * 180, 6 * 180), (139, 139, 139, 255))
        for i, image in enumerate(images.values()):
            zoom = 160 // image.width
            big = image.resize((image.width * zoom, image.height * zoom), Image.NEAREST)
            sheet.alpha_composite(big, (i % 7 * 180 + 10, i // 7 * 180 + 10))
        sheet.save(sys.argv[1])


if __name__ == "__main__":
    main()
