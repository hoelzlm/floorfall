"""What a Boss paints on the floor before it strikes: a ring and a lane of danger, and a ring of refuge."""

import math

from PIL import Image

from drawing import CLEAR, random_for, rgb, save

DANGER, HOT = "#d8321e", "#ffb347"
SAFE, WARM = "#38c9a4", "#f4ffd9"


def see_through(colour, alpha):
    return (*rgb(colour), int(alpha))


def ring(edge, spark, runes, key):
    rnd = random_for("mark", key)
    image = Image.new("RGBA", (64, 64), CLEAR)
    for y in range(64):
        for x in range(64):
            dx, dy = x - 31.5, y - 31.5
            away, turn = math.hypot(dx, dy), math.atan2(dy, dx)
            if away > 31.5:
                continue
            if away > 28.5:
                image.putpixel((x, y), see_through(spark if away > 30 else edge, 235))
            elif 22 < away < 27 and math.sin(turn * runes) > 0.25 and rnd.random() > 0.12:
                image.putpixel((x, y), see_through(edge, 190))
            elif 20 < away < 21:
                image.putpixel((x, y), see_through(edge, 200))
            else:
                image.putpixel((x, y), see_through(edge, 62 if (x + y) % 4 else 100))
    return image


def filling(edge, spark):
    """The disc that grows until the strike lands."""
    image = Image.new("RGBA", (64, 64), CLEAR)
    for y in range(64):
        for x in range(64):
            away = math.hypot(x - 31.5, y - 31.5)
            if away <= 31.5:
                image.putpixel((x, y), see_through(spark if away > 29 else edge, 220 if away > 29 else 80))
    return image


def lane():
    image = Image.new("RGBA", (32, 32), CLEAR)
    for y in range(32):
        for x in range(32):
            aside = abs(x - 15.5)
            arrow = 0 <= (y - aside) % 16 < 5 and aside < 12
            if aside > 13.5:
                image.putpixel((x, y), see_through(HOT if aside > 14.5 else DANGER, 235))
            else:
                image.putpixel((x, y), see_through(DANGER, 200 if arrow else 70))
    return image


def build():
    save(ring(DANGER, HOT, 12, "circle"), "entity/mark/circle")
    save(filling(DANGER, HOT), "entity/mark/circle_fill")
    save(ring(SAFE, WARM, 8, "refuge"), "entity/mark/refuge")
    save(filling(SAFE, WARM), "entity/mark/refuge_fill")
    save(lane(), "entity/mark/lane")
