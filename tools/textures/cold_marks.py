"""Cold Storage's two signature attacks: the red edge and the slope of a tilting floor, and the ice of a statue."""

from PIL import Image

from drawing import CLEAR, mix, random_for, rgb, save, solid

DANGER, HOT = "#d8321e", "#ffb347"
SAFE, WARM = "#38c9a4", "#f4ffd9"
ICE, DEEP, FROST = "#bfe9ff", "#5aa7d8", "#ffffff"
CHEVRONS, TILE = 7, 18


def see_through(colour, alpha):
    return (*rgb(colour), int(alpha))


def brink():
    image = Image.new("RGBA", (32, 32), CLEAR)
    for y in range(32):
        for x in range(32):
            aside = abs(x - 15.5)
            if aside > 13.5:
                image.putpixel((x, y), see_through(HOT if aside > 14.5 else DANGER, 240))
            else:
                image.putpixel((x, y), see_through(DANGER, 205 if (x + y) % 12 < 6 else 110))
    return image


def slope(alpha, edge):
    """Green chevrons all pointing down the slope, which is towards the bottom of the picture."""
    side = CHEVRONS * TILE
    image = Image.new("RGBA", (side, side), CLEAR)
    for y in range(side):
        for x in range(side):
            aside = abs(x % TILE - (TILE - 1) / 2)
            along = y % TILE + aside
            if aside < 6.5 and 8 <= along < 12:
                image.putpixel((x, y), see_through(WARM if along < 9 else SAFE, alpha))
            elif aside < 6.5 and 12 <= along < 13:
                image.putpixel((x, y), see_through(SAFE, edge))
    return image


def statue():
    image = Image.new("RGBA", (16, 16))
    rnd = random_for("cold_statue")
    for y in range(16):
        for x in range(16):
            rim = min(x, y, 15 - x, 15 - y) == 0
            streak = (x * 2 + y) % 13 < 2
            colour = FROST if streak or rim and rnd.random() > 0.3 else mix(ICE, DEEP, y / 22 + rnd.random() * 0.18)
            image.putpixel((x, y), solid(colour))
    return image


def build():
    save(brink(), "entity/mark/cold_brink")
    save(slope(120, 70), "entity/mark/cold_slope")
    save(slope(215, 140), "entity/mark/cold_slide")
    save(statue(), "entity/cold_statue")
