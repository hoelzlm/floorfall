"""Draws the second half of the arsenal: explosives, potions, trinkets, their effect icons and the armour sets after the first.

Run from the repo root: python3 tools/textures/gear.py [preview.png]
It uses the board and the shading of arms.py; see there how an item is drawn.
"""
import math
import sys

from PIL import Image

import arms
from arms import ASSETS, Sketch, effect_icon, shaded

arms.MATERIALS.update({
    "yellow": (250, 214, 60), "lime": (170, 214, 60), "teal": (44, 150, 150), "navy": (44, 58, 110), "brass": (206, 156, 66),
    "felt": (188, 88, 96), "plaid": (128, 74, 60), "cream": (246, 224, 178), "coffee": (92, 54, 36), "orange": (244, 146, 40),
    "chili": (222, 60, 28), "stone": (148, 146, 140), "stonedark": (112, 110, 108), "sky": (120, 190, 250), "rubber": (240, 150, 190),
    "black": (34, 32, 44), "plum": (98, 44, 110), "mint": (150, 226, 190), "scarlet": (196, 34, 44), "tweed": (150, 126, 88),
})
arms.NAMES[:] = list(arms.MATERIALS)


def plus_one(s):
    s.disc("lime", 12, 13, 5.6)
    s.poly("lime", (6.4, 16), (8, 21), (10, 17.6), (12, 21.4), (14, 17.6), (16.4, 20.6), (17.4, 16))
    s.rect("dark", 10.6, 5.4, 13.4, 8)
    s.line("rope", 1.2, (12, 6), (13.6, 4.2), (15.6, 4.6))


def rolling_stock(s):
    s.disc("wood", 12, 12, 7)
    s.disc("dark", 12, 12, 5.2)
    s.disc("red", 12, 12, 3.8)
    for i in range(6):
        a = math.radians(60 * i)
        s.disc("steel", 12 + 6.2 * math.cos(a), 12 + 6.2 * math.sin(a), 0.9)


def extended_family(s):
    s.disc("sapphire", 8.6, 14.6, 3.7)
    s.disc("green", 15.8, 14.8, 3.6)
    s.disc("red", 12.2, 9.4, 4)
    s.line("rope", 1.2, (12.2, 6), (13, 4.4), (15, 4.4))


def on_my_cue(s):
    s.rect("dark", 5.6, 11, 18.4, 18.6)
    s.poly("white", (5.6, 9.4), (18.4, 9.4), (18.4, 11), (5.6, 11))
    s.poly("dark", (5, 8.4), (17.6, 4.4), (18.4, 6.8), (5.8, 10.4))
    s.poly("white", (7.4, 7.6), (9.4, 7), (9.8, 9), (7.8, 9.6))
    s.poly("white", (11.6, 6.4), (13.6, 5.8), (14, 7.8), (12, 8.4))


def flash_photography(s):
    s.rect("dark", 4.8, 9, 19.2, 18.4)
    s.rect("steel", 4.8, 9, 19.2, 11)
    s.rect("dark", 9.4, 6.4, 14.6, 9)
    s.disc("steel", 12, 14, 3.9)
    s.disc("cyan", 12, 14, 2.6)
    s.rect("yellow", 15.6, 4.6, 19, 8.6)


def group_therapy(s):
    s.disc("pink", 8.8, 10.4, 3.9)
    s.disc("pink", 15.2, 10.4, 3.9)
    s.poly("pink", (5.2, 12), (18.8, 12), (12, 20))
    s.rect("white", 11, 9, 13, 15.4)
    s.rect("white", 8.8, 11.2, 15.2, 13.2)
    s.line("rope", 1.2, (12, 7), (12.6, 4.6), (14.6, 4))


def prop_department(s):
    s.disc("rubber", 9.4, 14.6, 4.2)
    s.poly("rubber", (9, 11), (12, 8), (17, 6.4), (18, 9), (14, 13), (12.6, 16))
    s.disc("rubber", 17, 6.8, 2.3)
    s.poly("orange", (18.4, 6), (20.6, 7.4), (18, 8.6))
    s.poly("red", (14.8, 5.4), (16, 3.8), (17.4, 5))
    s.line("orange", 1.2, (8, 18), (7.4, 20))
    s.line("orange", 1.2, (11, 18), (11, 20))


def tip_jar(s):
    s.rect("steel", 7, 5, 17, 7.4)
    s.poly("glass", (7.6, 7.4), (16.4, 7.4), (18, 10), (18, 19.4), (6, 19.4), (6, 10))
    s.rect("gold", 7.4, 13, 16.6, 18.2)
    s.disc("gold", 9.6, 12.8, 1.7)
    s.disc("gold", 14, 12.4, 1.7)


def gas_leak(s):
    s.rect("lime", 8, 9, 16, 20)
    s.disc("lime", 12, 9.4, 4)
    s.rect("yellow", 8, 12.4, 16, 16)
    s.rect("steel", 10.6, 4.6, 13.4, 6.6)
    s.rect("red", 8.6, 3.8, 15.4, 5.2)


def eager_intern(s):
    s.disc("red", 12, 11, 5.2)
    s.rect("white", 9, 9, 15, 12.4)
    s.poly("navy", (11, 13), (13, 13), (13.4, 17), (12, 18.4), (10.6, 17))
    s.line("ink", 1.5, (9.4, 15.6), (8, 19.6), (6.4, 19.8))
    s.line("ink", 1.5, (14.6, 15.6), (16.6, 18.6), (18.4, 18))
    s.line("steel", 1.4, (12, 6), (12, 4))
    s.line("steel", 1.4, (10, 4.2), (14, 4.2))


EXPLOSIVES = {
    "plus_one": (plus_one, False, ((6, 7, "ink"), (9, 7, "ink"), (6, 10, "ink"), (7, 11, "ink"), (8, 11, "ink"), (9, 10, "ink"),
                                   (11, 0, "flame"), (12, 1, "flame"))),
    "rolling_stock": (rolling_stock, False, ((7, 7, "white"), (8, 7, "white"), (7, 8, "white"), (8, 8, "white"))),
    "extended_family": (extended_family, False, (
        (3, 9, "white"), (10, 9, "white"), (7, 4, "white"), (11, 0, "flame"), (12, 0, "flame"))),
    "on_my_cue": (on_my_cue, False, ((4, 10, "red"), (5, 10, "red"), (4, 11, "red"), (5, 11, "red"), (8, 10, "white"), (9, 10, "white"),
                                     (10, 10, "white"), (8, 12, "white"), (9, 12, "white"))),
    "flash_photography": (flash_photography, False, ((7, 9, "white"), (3, 9, "red"), (15, 1, "flame"), (10, 1, "flame"))),
    "group_therapy": (group_therapy, False, ((11, 0, "flame"), (10, 0, "flame"))),
    "prop_department": (prop_department, False, ((12, 2, "ink"),)),
    "tip_jar": (tip_jar, False, ((6, 6, "white"), (7, 6, "white"), (8, 6, "white"), (9, 6, "white"), (3, 8, "white"), (3, 9, "white"))),
    "gas_leak": (gas_leak, False, ((7, 9, "ink"), (8, 9, "ink"), (6, 10, "ink"), (9, 10, "ink"), (7, 11, "ink"), (8, 11, "ink"))),
    "eager_intern": (eager_intern, False, ((6, 6, "ink"), (9, 6, "ink"), (6, 7, "ink"), (9, 7, "ink"))),
}


def dazzled(s):
    s.disc("yellow", 12, 12, 4)
    for i in range(8):
        a = math.radians(45 * i)
        s.line("yellow", 1.8, (12 + 5 * math.cos(a), 12 + 5 * math.sin(a)), (12 + 7.6 * math.cos(a), 12 + 7.6 * math.sin(a)))


def rubber_props(s):
    s.poly("rubber", (7, 5), (9.6, 5), (14, 11), (13, 14), (16.4, 18.6), (14.4, 19.6), (10.6, 15.4), (8.4, 14))
    s.rect("dark", 6, 14.6, 12, 16.4)


ITEMS = {**EXPLOSIVES}
EFFECTS = {"dazzled": dazzled, "rubber_props": rubber_props}


def item(name):
    draw, tilt, touch_ups = ITEMS[name]
    sketch = Sketch(*tilt) if tilt else Sketch()
    draw(sketch)
    return shaded(sketch.pixels(bool(tilt)), touch_ups)


def main():
    images = {ASSETS / f"item/{name}.png": item(name) for name in ITEMS}
    images |= {ASSETS / f"mob_effect/{name}.png": effect_icon(draw) for name, draw in EFFECTS.items()}
    for path, image in images.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path)
    if len(sys.argv) > 1:
        rows = (len(images) + 7) // 8
        sheet = Image.new("RGBA", (8 * 150, rows * 150), (139, 139, 139, 255))
        for i, image in enumerate(images.values()):
            zoom = max(1, 140 // image.width)
            sheet.alpha_composite(image.resize((image.width * zoom, image.height * zoom), Image.NEAREST), (i % 8 * 150 + 5, i // 8 * 150 + 5))
        sheet.save(sys.argv[1])


if __name__ == "__main__":
    main()
