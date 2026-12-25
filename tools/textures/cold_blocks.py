"""Cold Storage: the heater that keeps its surroundings warm and the conveyor belt that carries whoever stands on it."""

import json

from PIL import Image

from drawing import ASSETS, mix, random_for, save, shade, solid

FRAMES, SHIFT = 4, 2
RUBBER, STEEL, YELLOW = "#2b2e36", "#8c97a3", "#e2b13a"
CASE, HEAT, HOTTEST = "#6b4636", "#ff8a2a", "#fff0b0"


def belt_top():
    image = Image.new("RGBA", (16, 16 * FRAMES))
    rnd = random_for("cold_conveyor")
    speck = [[rnd.random() * 0.12 for _ in range(8)] for _ in range(16)]
    for frame in range(FRAMES):
        for y in range(16):
            for x in range(16):
                row = (y + frame * SHIFT) % 8
                if x in (0, 15):
                    colour = shade(STEEL, 0.2 if x == 0 else -0.3)
                else:
                    aside = abs(x - 7.5)
                    arrow = 4 <= (row - aside) % 8 < 6 and aside < 4
                    colour = YELLOW if arrow else shade(RUBBER, speck[x][row] + (0.22 if row == 0 else 0))
                image.putpixel((x, y + 16 * frame), solid(colour))
    return image


def belt_side():
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if y < 3:
                colour = shade(RUBBER, 0.1 if y == 0 else -0.1)
            elif 4 <= y < 9:
                away = ((x % 8 - 3.5) ** 2 + (y - 6) ** 2) ** 0.5
                colour = shade(STEEL, 0.4 - away * 0.2) if away < 2.6 else shade(STEEL, -0.6)
            else:
                colour = YELLOW if y in (10, 11, 12) and (x + y) % 6 < 3 else shade(STEEL, -0.35 if y != 15 else -0.6)
            image.putpixel((x, y), solid(colour))
    return image


def heater_side():
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 1, 14, 15):
                colour = shade(CASE, 0.25 if x == 0 or y == 0 else -0.15)
            elif y % 3 == 0:
                colour = shade(CASE, -0.35)
            else:
                colour = mix(HEAT, HOTTEST, max(0, 1 - abs(x - 7.5) / 7))
            image.putpixel((x, y), solid(colour))
    return image


def heater_top():
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            away = max(abs(x - 7.5), abs(y - 7.5))
            hole = away < 6 and x % 3 == 1
            image.putpixel((x, y), solid(HEAT if hole else shade(CASE, 0.2 if away > 7 else -0.05)))
    return image


def build():
    save(belt_top(), "block/cold_conveyor_top")
    (ASSETS / "textures/block/cold_conveyor_top.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 1}}) + "\n")
    save(belt_side(), "block/cold_conveyor_side")
    save(heater_side(), "block/cold_heater_side")
    save(heater_top(), "block/cold_heater_top")
