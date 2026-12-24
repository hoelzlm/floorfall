"""The Night Train of Floor 4: the side, the roof and both ends of a ghostly carriage, and its headlight."""

import math

from PIL import Image

from drawing import CLEAR, mix, random_for, rgb, save, shade

BODY, STRIPE, STEEL, DARK = "#23424a", "#c9a24b", "#8fa9a6", "#0d181c"
GLOW, PALE = "#ffe9a3", "#bff5e4"
LONG = 224


def put(image, x, y, colour, alpha=255):
    image.putpixel((x, y), (*rgb(colour), alpha))


def side(image):
    rnd = random_for("night_train", "side")
    for x in range(LONG):
        for y in range(32):
            colour = shade(BODY, 0.12 if y < 6 else -0.05 * (y > 24))
            if y in (6, 20):
                colour = STRIPE
            if y == 0 or y == 31:
                colour = DARK
            if y >= 28:
                colour = DARK if (x // 5) % 9 not in (1, 2) else STEEL
            if x % 28 == 0:
                colour = shade(BODY, -0.35)
            if rnd.random() < 0.05:
                colour = shade(colour, -0.15)
            put(image, x, y, colour)
        inside = x % 28
        if 4 <= inside <= 11 or 16 <= inside <= 23:
            for y in range(9, 18):
                edge = y in (9, 17) or inside in (4, 11, 16, 23)
                put(image, x, y, STEEL if edge else mix(GLOW, PALE, (y - 9) / 9), 255 if edge else 225)
    for window, tilt in ((6, 0), (18, 1), (62, 0), (102, 1), (130, 0), (186, 1), (214, 0)):
        for y, width in ((12, 1), (13, 1), (14, 0), (15, 2), (16, 2)):
            for dx in range(-width, width + 1):
                put(image, window + dx + (tilt if y < 14 else 0), y, DARK)


def roof(image):
    for x in range(LONG):
        for y in range(32):
            colour = shade(BODY, -0.25 + 0.2 * math.sin(y / 31 * math.pi))
            if 12 < y < 19 and x % 28 in range(8, 20):
                colour = STEEL if (x + y) % 3 else DARK
            put(image, x, 32 + y, colour)


def end(image, left, front):
    for x in range(56):
        for y in range(32):
            colour = shade(BODY, 0.1 if y < 5 else 0)
            if x in (0, 55) or y in (0, 31):
                colour = DARK
            if y in (6, 20):
                colour = STRIPE
            put(image, left + x, 64 + y, colour)
    for lo, hi in ((5, 21), (34, 50)):
        for x in range(lo, hi + 1):
            for y in range(8, 18):
                edge = y in (8, 17) or x in (lo, hi)
                put(image, left + x, 64 + y, STEEL if edge else (DARK if front else mix(GLOW, PALE, 0.5)))
    for x in range(24, 32):
        for y in range(8, 28):
            put(image, left + x, 64 + y, shade(BODY, -0.3) if x not in (24, 31) else STEEL)
    for middle in (12, 43):
        for dx in range(-5, 6):
            for dy in range(-4, 5):
                away = math.hypot(dx, dy * 1.2)
                if away <= 5:
                    lamp = (GLOW if front else "#e0402a") if away < 3.6 else STEEL
                    put(image, left + middle + dx, 64 + 25 + dy if 25 + dy < 31 else 64 + 30, lamp)
    for x in range(20, 36):
        for y in range(1, 6):
            put(image, left + x, 64 + y, DARK if y in (1, 5) or x in (20, 35) else ("#f29b38" if (x + y) % 3 else DARK))


def light():
    image = Image.new("RGBA", (64, 64), CLEAR)
    for x in range(64):
        for y in range(64):
            away = math.hypot(x - 31.5, y - 31.5) / 31.5
            if away < 1:
                image.putpixel((x, y), (*rgb(mix("#fffbe6", GLOW, min(1, away * 1.6))), int(245 * (1 - away) ** 1.6)))
    return image


def build():
    image = Image.new("RGBA", (LONG, 96), CLEAR)
    side(image)
    roof(image)
    end(image, 0, True)
    end(image, 56, False)
    save(image, "entity/night_train")
    save(light(), "entity/night_train_light")
