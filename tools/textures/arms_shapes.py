"""Signature Weapons with a body: box models, one texture sheet each, item and display files.

Run from the repo root: python3 tools/textures/arms_shapes.py
Weapons stand upright: the grip is around y=8 or below and what hits points up. A box is
(skin, from, to) or (skin, from, to, (axis, degrees, origin)), in sixteenths of a block.
"""
import json
import math

from PIL import Image

from drawing import ASSETS, Skin, random_for, save, solid

SKINS = {
    "iron": Skin("#5b6070", "metal"), "steel": Skin("#b4c0d0", "metal"), "gold": Skin("#e8b23a", "metal"),
    "brass": Skin("#c78a3e", "metal"), "soot": Skin("#34303c", "metal"), "red_iron": Skin("#c23a34", "metal"),
    "wood": Skin("#8a5a32", "wood"), "darkwood": Skin("#5c3a28", "wood"), "redwood": Skin("#8c3b2c", "wood"),
    "plank": Skin("#a8743f", "wood"), "leather": Skin("#5a3630", "hide"), "tape": Skin("#ece6d2", "cloth"),
    "ivory": Skin("#efe3c2", "marble", 0.7), "tassel": Skin("#c22f3a", "cloth"), "foam": Skin("#f0a63a", "hide", 0.8),
    "foamlight": Skin("#ffc766", "hide", 0.7), "cuff": Skin("#c8323c", "cloth"), "white": Skin("#f2efe6", "cloth"),
    "canopy": Skin("#3f7fd0", "cloth"), "canopy_light": Skin("#f0f0ea", "cloth"), "lamp": Skin("#fff3ae", "plain"),
    "lampcore": Skin("#fffdf0", "plain"), "ember": Skin("#ff8a2a", "plain"), "lacquer": Skin("#b3202e", "metal", 0.7),
    "black": Skin("#26222e", "metal", 0.8), "glass": Skin("#9fd4e8", "metal", 0.6), "sign": Skin("#d8342f", "plain"),
}
APART = 0.04
BLOCKING_TURN = (-102.25, 13.365, 78.05)
BLOCKING_MOVE = (-0.14142136, 0.08, 0.14142136)
RAISED = {"door_policy": ([0, 0, 0], [-11, 5, 0], 0.5), "talk_to_the_hand": ([-8, 0, 0], [-9, 4, -2], 0.45)}
SHINING = ("lamp", "lampcore", "ember")
GRIP_FORWARD = {
    "thirdperson_righthand": ([0, -90, 10], [0, 4, 1], 0.72), "firstperson_righthand": ([0, -90, 8], [1.6, 3.6, -1], 0.42),
}
AIMED = {
    "thirdperson_righthand": ([0, -90, 6], [0, 4.5, 1], 0.75), "firstperson_righthand": ([0, -90, 72], [1.4, 4.2, -3], 0.45),
}
SHIELD = {
    "thirdperson_righthand": ([0, 90, 96], [4, 1, 1.5], 0.8), "firstperson_righthand": ([0, -8, 0], [-0.5, 2, 0], 0.42),
}


def octagon(skin, y0, y1, half, x=8, z=8):
    """A round plate: a square and the same one turned by 45 degrees, both cut back at the corners."""
    side = half * math.tan(math.pi / 8)
    out = []
    for turn in (0, 45):
        spin = ("y", turn, (x, y0, z))
        for wide, deep in ((half, side), (side, half)):
            apart = APART * len(out)
            out.append((skin, (x - wide, y0 + apart, z - deep), (x + wide, y1 - apart, z + deep), spin))
    return out


def dead_lift():
    boxes = [("steel", (7.2, -9, 7.2), (8.8, 25, 8.8)), ("leather", (6.9, 3, 6.9), (9.1, 12, 9.1))]
    for y, way in ((-8, 1), (24, -1)):
        low = lambda a, b: (min(y + way * a, y + way * b), max(y + way * a, y + way * b))
        boxes += octagon("iron", *low(0, 2.5), 7)
        boxes += octagon("red_iron", *low(2.5, 4.5), 5)
        boxes += octagon("soot", *low(4.5, 5.6), 2.2)
    return boxes


def final_verdict():
    boxes = [("darkwood", (7, -4, 7), (9, 19, 9)), ("leather", (6.7, -4, 6.7), (9.3, 3, 9.3)), ("gold", (6.6, -5, 6.6), (9.4, -4, 9.4)),
             ("redwood", (0, 18, 3.6), (16, 26.8, 12.4)), ("redwood", (0, 17.4, 5), (16, 27.4, 11)), ("redwood", (0, 19.4, 3), (16, 25.4, 13)),
             ("gold", (2.6, 17, 2.6), (4.4, 27.8, 13.4)), ("gold", (11.6, 17, 2.6), (13.4, 27.8, 13.4)),
             ("darkwood", (-1, 18.6, 4.2), (0, 26.2, 11.8)), ("darkwood", (16, 18.6, 4.2), (17, 26.2, 11.8))]
    return boxes


def loose_cannon():
    return [("darkwood", (6.6, -4, 6.4), (9.4, 5, 9.6)), ("leather", (6.3, -3, 6.1), (9.7, 1, 9.9)),
            ("wood", (5, 4, 5.4), (11, 13, 10.6)), ("black", (4, 6, 4), (12, 26, 12)), ("black", (4.8, 5, 4.8), (11.2, 6, 11.2)),
            ("brass", (3.3, 9, 3.3), (12.7, 11, 12.7)), ("brass", (3.3, 18, 3.3), (12.7, 20, 12.7)),
            ("iron", (3, 24.5, 3), (13, 27.5, 13)), ("soot", (5.4, 27.5, 5.4), (10.6, 27.7, 10.6)),
            ("white", (3.7, 7, 7.2), (4, 8.4, 8.8)), ("ember", (7.3, 6.5, 2.4), (8.7, 8.2, 4))]


def limelight():
    return [("soot", (7, -4, 7), (9, 6, 9)), ("leather", (6.7, -3, 6.7), (9.3, 3, 9.3)), ("iron", (1.8, 5, 7.2), (3, 15, 8.8)),
            ("iron", (13, 5, 7.2), (14.2, 15, 8.8)), ("iron", (1.8, 4.6, 7), (14.2, 6, 9)),
            ("black", (3, 8, 3), (13, 20, 13)), ("soot", (5, 6.8, 5), (11, 8, 11)), ("brass", (2.5, 18, 2.5), (13.5, 20.5, 13.5)),
            ("lamp", (3.8, 20.5, 3.8), (12.2, 20.9, 12.2)), ("lampcore", (6, 20.9, 6), (10, 21.2, 10)),
            ("black", (3, 20.5, 2), (13, 26, 2.6), ("x", -22.5, (8, 20.5, 2.6))), ("black", (3, 20.5, 13.4), (13, 26, 14), ("x", 22.5, (8, 20.5, 13.4))),
            ("black", (2, 20.5, 3), (2.6, 25, 13), ("z", 22.5, (2.6, 20.5, 8))), ("black", (13.4, 20.5, 3), (14, 25, 13), ("z", -22.5, (13.4, 20.5, 8)))]


def rain_check():
    boxes = [("steel", (7.4, -3, 7.4), (8.6, 24, 8.6)), ("wood", (6.9, -6, 6.9), (9.1, 1, 9.1)), ("wood", (9.1, -8, 6.9), (13, -6, 9.1)),
             ("wood", (6.9, -8, 6.9), (9.1, -6, 9.1)), ("wood", (11, -6, 6.9), (13, -4, 9.1)), ("gold", (7, 24, 7), (9, 27, 9))]
    for half, y, height in ((10, 15.5, 1.6), (8.2, 17.1, 2), (5.8, 19.1, 2), (3, 21.1, 2)):
        ring = octagon("canopy", y, y + height, half)
        boxes += ring[:2] + [("canopy_light", *box[1:]) for box in ring[2:]]
    return boxes


def personal_space():
    boxes = [("darkwood", (7.2, -15, 7.2), (8.8, 20, 8.8)), ("leather", (6.9, 1, 6.9), (9.1, 9, 9.1)), ("gold", (6.8, -16, 6.8), (9.2, -14.5, 9.2)),
             ("gold", (6.4, 18.5, 6.4), (9.6, 20.5, 9.6)), ("tassel", (6.2, 14.5, 6.2), (9.8, 18.5, 9.8)), ("tassel", (6.8, 12.5, 6.8), (8.4, 14.5, 9.6))]
    for x, y0, y1, half in ((8, 20.5, 23.5, 1.7), (8.4, 23.5, 26.5, 1.4), (9.1, 26.5, 29, 1.0), (10, 29, 31.6, 0.6)):
        boxes.append(("ivory", (x - half, y0, 8 - half), (x + half, y1, 8 + half)))
    boxes += [("ivory", (4.4, 19, 7.3), (6.4, 20.6, 8.7)), ("ivory", (3.2, 20, 7.4), (4.6, 23, 8.6)),
              ("ivory", (9.6, 19, 7.3), (11.6, 20.6, 8.7)), ("ivory", (11.4, 20, 7.4), (12.8, 23, 8.6))]
    return boxes


def power_chord():
    boxes = [("darkwood", (6.9, -6, 7.3), (9.1, 14, 8.7)), ("black", (6.6, -10, 7.2), (10, -6, 8.8), ("z", 0, (8, -6, 8))),
             ("lacquer", (3, 13, 6.4), (13, 19, 9.6)), ("lacquer", (4.4, 11.4, 6.4), (11.6, 13, 9.6)),
             ("lacquer", (0.4, 16, 6.5), (5.4, 27, 9.5), ("z", 22.5, (4, 17, 8))), ("lacquer", (10.6, 16, 6.5), (15.6, 27, 9.5), ("z", -22.5, (12, 17, 8))),
             ("steel", (0, 15, 7.4), (1, 26, 8.6), ("z", 22.5, (4, 17, 8))), ("steel", (15, 15, 7.4), (16, 26, 8.6), ("z", -22.5, (12, 17, 8))),
             ("black", (5.6, 13.4, 9.6), (10.4, 14.8, 10)), ("black", (5.6, 16, 9.6), (10.4, 17.2, 10)), ("gold", (5.4, 18, 9.6), (10.6, 19.2, 10.2))]
    boxes += [("gold", (x, -6, 8.7), (x + 0.3, 18.4, 9.0 if x else 9)) for x in (7.2, 7.85, 8.5)]
    boxes += [("steel", (6.9, y, 8.7), (9.1, y + 0.35, 8.85)) for y in range(-4, 12, 3)]
    boxes += [("gold", (x, y, 7.6), (x + 1, y + 1, 8.4)) for x in (5.6, 10) for y in (-9.6, -7.8)]
    return boxes


def door_policy():
    front = 9.5
    boxes = [("plank", (1, -5, 6.5), (15, 23, 9)), ("darkwood", (0.4, -5.6, 6.2), (2.4, 23.6, 9.4)), ("darkwood", (13.6, -5.6, 6.2), (15.6, 23.6, 9.4)),
             ("darkwood", (2.4, 21.6, 6.2), (13.6, 23.6, 9.4)), ("darkwood", (2.4, -5.6, 6.2), (13.6, -3.6, 9.4)), ("darkwood", (2.4, 6, 6.2), (13.6, 8, 9.4)),
             ("glass", (6, 14, 9), (10, 18, 9.3)), ("iron", (5.2, 13.2, 9), (6, 18.8, front)), ("iron", (10, 13.2, 9), (10.8, 18.8, front)),
             ("iron", (6, 18, 9), (10, 18.8, front)), ("iron", (6, 13.2, 9), (10, 14, front)), ("iron", (7.7, 14, 9.2), (8.3, 18, front)),
             ("gold", (11.6, 8.4, 9), (13.2, 10, 11)), ("sign", (4, 0, 9), (12, 3.4, 9.4)), ("white", (5, 1.3, 9.4), (11, 2.1, 9.5)),
             ("iron", (0, 18, 5.9), (3.4, 19.4, 9.7)), ("iron", (0, -1, 5.9), (3.4, 0.4, 9.7)), ("leather", (6.8, 4, 4.4), (9.2, 11, 5.4)),
             ("leather", (6.8, 4, 5.4), (9.2, 5, 6.5)), ("leather", (6.8, 10, 5.4), (9.2, 11, 6.5))]
    return boxes


def talk_to_the_hand():
    boxes = [("foam", (2.5, 3, 6), (13, 13, 9.5)), ("cuff", (3.4, -2, 5.6), (12.2, 3, 9.9)), ("white", (3, -3, 5.2), (12.6, -1, 10.3)),
             ("foamlight", (4, 5, 9.5), (11.5, 11.5, 10)), ("leather", (6.6, 2, 4), (9, 10, 5)), ("leather", (6.6, 2, 5), (9, 3, 6)), ("leather", (6.6, 9, 5), (9, 10, 6))]
    for x, top, tilt in ((2.5, 20, 6), (5.2, 22.4, 2), (7.9, 22, -2), (10.6, 19, -7)):
        boxes += [("foam", (x, 13, 6.3), (x + 2.4, top, 9.2), ("z", tilt, (x + 1.2, 13, 8))),
                  ("foamlight", (x + 0.5, 14, 9.2), (x + 1.9, top - 1, 9.5), ("z", tilt, (x + 1.2, 13, 8)))]
    boxes += [("foam", (12, 5, 6.4), (18, 8, 9.1), ("z", 40, (13, 6.5, 8))), ("foamlight", (13.6, 5.6, 9.1), (17.2, 7.4, 9.4), ("z", 40, (13, 6.5, 8)))]
    return boxes


def right_of_way():
    """A dispatcher's paddle: a red and white disc on a pole, with a signal lamp on top."""
    boxes = [("darkwood", (7.1, -10, 7.1), (8.9, 16, 8.9)), ("leather", (6.8, -3, 6.8), (9.2, 4, 9.2)), ("brass", (6.7, -11.5, 6.7), (9.3, -9.5, 9.3)),
             ("brass", (6.6, 13.5, 6.6), (9.4, 15.5, 9.4)), ("brass", (6.4, 29.5, 6.4), (9.6, 30.5, 9.6)), ("sign", (6.6, 30.5, 6.6), (9.4, 33.5, 9.4)),
             ("lampcore", (7.2, 31.2, 6.4), (8.8, 32.8, 9.6)), ("brass", (6.8, 33.5, 6.8), (9.2, 34.3, 9.2))]
    for n, (low, high, half) in enumerate(((15.5, 17, 4), (17, 18.6, 5.8), (18.6, 26.4, 7.2), (26.4, 28, 5.8), (28, 29.5, 4))):
        boxes.append(("sign", (8 - half, low, 7.3), (8 + half, high, 8.7)))
    boxes += [("white", (2.6, 19, 6.9), (13.4, 26, 9.1)), ("white", (4.2, 17.6, 6.9), (11.8, 19, 9.1)), ("white", (4.2, 26, 6.9), (11.8, 27.4, 9.1)),
              ("sign", (1.6, 21.2, 6.6), (14.4, 23.8, 9.4))]
    return [(skin, (low[0], low[1] - 4, low[2]), (high[0], high[1] - 4, high[2])) for skin, low, high in boxes]


def sinking_feeling():
    """A platelayer's shovel that bites: the blade has teeth and a star of pink feelers on its socket."""
    boxes = [("wood", (7.1, -8, 7.1), (8.9, 15, 8.9)), ("tape", (6.9, 2, 6.9), (9.1, 7, 9.1)), ("darkwood", (4, -10.5, 7), (12, -8.5, 9)),
             ("iron", (4, -8.5, 7.2), (5.2, -5.5, 8.8)), ("iron", (10.8, -8.5, 7.2), (12, -5.5, 8.8)), ("iron", (5.2, -6.6, 7.2), (10.8, -5.4, 8.8)),
             ("iron", (6.4, 12, 6.4), (9.6, 17, 9.6)), ("iron", (2.4, 16.5, 7.4), (13.6, 27, 8.6)), ("soot", (2, 16, 7), (3.4, 26, 9.6)),
             ("soot", (12.6, 16, 7), (14, 26, 9.6)), ("steel", (3.2, 27, 7.5), (12.8, 28.4, 8.5)), ("steel", (7.4, 17, 8.6), (8.6, 25, 9.2))]
    boxes += [("ivory", (x, 28.4, 7.4), (x + 1.4, 31.4 - abs(x - 7.3) * 0.35, 8.6)) for x in (3.4, 5.35, 7.3, 9.25, 11.2)]
    boxes += [("foamlight", (7.4, 15, 9.6), (8.6, 18.4, 10.2), ("z", turn, (8, 15, 9.9))) for turn in (0, 45, -45, 22.5, -22.5)]
    return boxes


LONG = {"gui": ([15, -20, -45], [-1.2, -1.2, 0], 0.52), "fixed": ([0, 180, 45], [0, 0, 0], 0.6)}
WEAPONS = {
    "dead_lift": (dead_lift, {**GRIP_FORWARD, "gui": ([25, 0, -45], [0, 0, 0], 0.5), "firstperson_righthand": ([15, 0, 62], [2, 8.5, -2], 0.4)}),
    "final_verdict": (final_verdict, {**GRIP_FORWARD, "gui": ([20, -30, -40], [-2.6, -2.2, 0], 0.52)}),
    "loose_cannon": (loose_cannon, {**AIMED, "gui": ([25, -35, -55], [-1.6, -0.8, 0], 0.55)}),
    "limelight": (limelight, {**AIMED, "gui": ([50, -35, -30], [-1.0, -0.4, 0], 0.55)}),
    "rain_check": (rain_check, {**GRIP_FORWARD, "gui": ([-18, 20, -35], [-1.6, -1.2, 0], 0.52), "firstperson_righthand": ([0, -90, 12], [2.4, 3, -1.5], 0.4)}),
    "personal_space": (personal_space, {"gui": ([0, -20, -45], [0, 0, 0], 0.46), "thirdperson_righthand": ([0, -90, 4], [0, 3, 1], 1.05),
                                        "firstperson_righthand": ([0, -90, 66], [1.4, 3.6, -3], 0.6)}),
    "right_of_way": (right_of_way, {**GRIP_FORWARD, "gui": ([12, -25, -40], [-2.4, -2.6, 0], 0.46), "firstperson_righthand": ([0, 0, 0], [1.4, 1.6, -1], 0.42),
                                    "thirdperson_righthand": ([0, 0, 0], [0, 4, 1], 0.72)}),
    "sinking_feeling": (sinking_feeling, {**GRIP_FORWARD, "gui": ([12, -25, -45], [-2.4, -2.4, 0], 0.5)}),
    "power_chord": (power_chord, {**GRIP_FORWARD, "gui": ([10, 20, -45], [-2.6, -2.4, 0], 0.5)}),
    "door_policy": (door_policy, {**SHIELD, "firstperson_righthand": ([0, -8, 0], [-0.5, 5, -1], 0.42), "gui": ([12, -28, 0], [0, -0.5, 0], 0.5)}),
    "talk_to_the_hand": (talk_to_the_hand, {**SHIELD, "gui": ([10, -25, 0], [0.4, -0.8, 0], 0.58)}),
}
SIDES = {"north": ("front", 0, 1), "south": ("front", 0, 1), "east": ("left", 2, 1), "west": ("left", 2, 1), "up": ("top", 0, 2), "down": ("bottom", 0, 2)}


class TooSmall(Exception):
    """The faces of a weapon do not fit its sheet."""


class Sheet:
    """Packs the faces of one weapon into rows, reusing faces that look the same."""

    def __init__(self, name, size):
        self.name, self.size = name, size
        self.image = Image.new("RGBA", (size, size))
        self.places = {}
        self.x = self.y = self.row = 0

    def place(self, skin, side, width, height):
        key = (skin, side, width, height)
        if key not in self.places:
            if self.x + width > self.size:
                self.x, self.y, self.row = 0, self.y + self.row, 0
            if self.y + height > self.size:
                raise TooSmall()
            for (dx, dy), colour in SKINS[skin].face(side, width, height, random_for(self.name, *key)).items():
                self.image.putpixel((self.x + dx, self.y + dy), solid(colour))
            self.places[key] = (self.x, self.y)
            self.x += width
            self.row = max(self.row, height)
        x, y = self.places[key]
        scale = 16 / self.size
        return [round(v * scale, 4) for v in (x, y, x + width, y + height)]


def rounded(point):
    return [round(v, 3) for v in point]


def model(name, boxes, display, size=64):
    try:
        return fitted(name, boxes, display, size)
    except TooSmall:
        return model(name, boxes, display, 2 * size)


def fitted(name, boxes, display, size):
    sheet = Sheet(name, size)
    elements = []
    for skin, start, end, *turn in boxes:
        spans = [b - a for a, b in zip(start, end)]
        faces = {}
        for face, (side, across, up) in SIDES.items():
            uv = sheet.place(skin, side, max(1, round(spans[across])), max(1, round(spans[up])))
            faces[face] = {"uv": uv, "texture": "#skin"}
        element = {"from": rounded(start), "to": rounded(end), "faces": faces}
        if skin in SHINING:
            element["light_emission"] = 15
        if turn and turn[0][1]:
            axis, angle, origin = turn[0]
            element["rotation"] = {"angle": angle, "axis": axis, "origin": rounded(origin)}
        elements.append(element)
    texture = f"crawlmode:item/{name}"
    return sheet.image, {"gui_light": "front", "texture_size": [size, size], "textures": {"skin": texture, "particle": texture},
                         "elements": elements, "display": {key: shown(*value) for key, value in display.items()}}


def shown(rotation, translation, scale):
    return {"rotation": rotation, "translation": translation, "scale": [scale] * 3}


def with_left_hand(display):
    out = {**LONG, "ground": ([0, 0, 0], [0, 3, 0], 0.45), "head": ([0, 180, 0], [0, 14, 5], 0.8), **display}
    for view in ("thirdperson", "firstperson"):
        out[view + "_lefthand"] = out[view + "_righthand"]
    return out


def turned(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    return {"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]], "z": [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[axis]


def times(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(len(b[0]))] for i in range(3)]


def spun(rotation):
    return times(times(turned("x", rotation[0]), turned("y", rotation[1])), turned("z", rotation[2]))


def raised(rotation, translation, scale):
    """The display that ends up as asked although the game lays every blocking item flat in first person."""
    back = [list(row) for row in zip(*spun(BLOCKING_TURN))]
    turn = times(back, spun(rotation))
    moved = times(back, [[t - 16 * b] for t, b in zip(translation, BLOCKING_MOVE)])
    y = math.asin(max(-1, min(1, turn[0][2])))
    x, z = math.atan2(-turn[1][2], turn[2][2]), math.atan2(-turn[0][1], turn[0][0])
    return shown([round(math.degrees(v), 3) for v in (x, y, z)], [round(v[0], 3) for v in moved], scale)


def write(path, content):
    target = ASSETS / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(content) + "\n")


def main():
    for name, (shape, display) in WEAPONS.items():
        image, body = model(name, shape(), with_left_hand(display))
        save(image, f"item/{name}")
        write(f"models/item/{name}.json", body)
        look = {"type": "minecraft:model", "model": f"crawlmode:item/{name}"}
        if name in RAISED:
            up = raised(*RAISED[name])
            write(f"models/item/{name}_raised.json", {"parent": f"crawlmode:item/{name}",
                                                      "display": {"firstperson_righthand": up, "firstperson_lefthand": up}})
            look = {"type": "minecraft:condition", "property": "minecraft:using_item", "on_false": look,
                    "on_true": {"type": "minecraft:model", "model": f"crawlmode:item/{name}_raised"}}
        write(f"items/{name}.json", {"model": look})


if __name__ == "__main__":
    main()
