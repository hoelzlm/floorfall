"""The nine gates of the Stairwells. A picture is 8 blocks wide and 10 high at 16 texels a block; a gate shows as much of its lower middle as it is
large, so the sign with the steps sits where every gate shows it."""

import math

from PIL import Image

from drawing import mix, random_for, save, shade, solid

WIDTH, HEIGHT = 128, 160
SIGN = (64, 104)
STEPS = [(x, y) for step in range(5) for x in range(5 * step, 5 * step + 5) for y in range(4 * step, 21)]


class Canvas:
    def __init__(self, key, base, grain=0.05):
        self.rnd = random_for("stairwell", key)
        self.image = Image.new("RGBA", (WIDTH, HEIGHT))
        for y in range(HEIGHT):
            for x in range(WIDTH):
                self.image.putpixel((x, y), solid(shade(base, self.rnd.uniform(-grain, grain))))

    def dot(self, x, y, colour):
        if 0 <= x < WIDTH and 0 <= y < HEIGHT:
            self.image.putpixel((int(x), int(y)), solid(colour))

    def tone(self, x, y, amount):
        if 0 <= x < WIDTH and 0 <= y < HEIGHT:
            self.dot(x, y, shade(self.image.getpixel((x, y)), amount))

    def box(self, x0, y0, x1, y1, colour, grain=0.05, relief=0.25):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                edge = relief if x == x0 or y == y0 else -relief if x == x1 or y == y1 else 0
                self.dot(x, y, shade(colour, edge + self.rnd.uniform(-grain, grain)))

    def hollow(self, x0, y0, x1, y1):
        for x in range(x0, x1 + 1):
            self.tone(x, y0, -0.45), self.tone(x, y1, 0.3)
        for y in range(y0, y1 + 1):
            self.tone(x0, y, -0.4), self.tone(x1, y, 0.22)

    def rivet(self, x, y, colour):
        for dx, dy, amount in ((0, 0, 0.45), (1, 0, 0.15), (0, 1, 0.1), (1, 1, -0.4), (2, 1, -0.5), (1, 2, -0.5)):
            self.dot(x + dx, y + dy, shade(colour, amount))

    def sign(self, plate, rim, mark, radius=22):
        """The one sign all gates share: steps going down in a roundel."""
        cx, cy = SIGN
        for y in range(cy - radius - 3, cy + radius + 4):
            for x in range(cx - radius - 3, cx + radius + 4):
                far = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                if far < radius - 2:
                    self.dot(x, y, shade(plate, self.rnd.uniform(-0.04, 0.04)))
                elif far < radius:
                    self.dot(x, y, shade(rim, 0.35 if x + y < cx + cy else -0.25))
                elif far < radius + 2 and x + y > cx + cy:
                    self.tone(x, y, -0.4)
        for x, y in STEPS:
            self.dot(cx - 13 + x, cy - 9 + y, shade(mark, 0.35 if y % 4 == 0 and y // 4 == x // 5 else 0))
        for i in range(8):
            for dy in range(3):
                self.dot(cx - 2 + i, cy - 14 + i + dy, mark)
        for i in range(6):
            self.dot(cx + 5 - i, cy - 5, mark), self.dot(cx + 5 - i, cy - 4, mark)
            self.dot(cx + 5, cy - 5 - i, mark), self.dot(cx + 6, cy - 5 - i, mark)


def bronze():
    c = Canvas("bronze", "#8a5a2b")
    for x0 in (2, 34, 66, 98):
        for y0 in range(4, HEIGHT, 39):
            c.box(x0, y0, x0 + 27, y0 + 34, "#a06c34")
            c.hollow(x0 + 4, y0 + 4, x0 + 23, y0 + 30)
            for i in range(6):
                for x, y in ((x0 + 13 - i, y0 + 11 + i), (x0 + 14 + i, y0 + 11 + i), (x0 + 13 - i, y0 + 23 - i), (x0 + 14 + i, y0 + 23 - i)):
                    c.dot(x, y, "#e0a957")
    for y in range(HEIGHT):
        c.dot(63, y, "#2b1a0c"), c.dot(64, y, "#2b1a0c"), c.dot(62, y, "#d39a4c"), c.dot(65, y, "#d39a4c")
        for x in range(WIDTH):
            if c.rnd.random() < 0.03:
                c.dot(x, y, mix(c.image.getpixel((x, y)), "#4f9c84", 0.55))
    c.sign("#3a2412", "#f0bf62", "#ffdc8a")
    return c


def steel():
    c = Canvas("steel", "#5b626d")
    for y0 in range(0, HEIGHT, 20):
        c.box(0, y0, 127, y0 + 19, "#69717d" if y0 // 20 % 2 else "#59606b")
        for x in range(4, 128, 12):
            c.rivet(x, y0 + 3, "#8b94a0")
    for y0 in (140, 72):
        for y in range(y0, y0 + 12):
            for x in range(WIDTH):
                c.dot(x, y, shade("#f0b51d" if (x + y) // 8 % 2 else "#1d1d20", c.rnd.uniform(-0.1, 0.05)))
    for x in (21, 104):
        c.box(x, 0, x + 6, 159, "#7f8894")
    c.sign("#1d2026", "#f0b51d", "#ffc62e")
    return c


def oak():
    c = Canvas("oak", "#6b4a2a")
    for x0 in range(0, WIDTH, 11):
        tone = c.rnd.uniform(-0.12, 0.1)
        for x in range(x0, x0 + 11):
            streak = c.rnd.uniform(-0.1, 0.08)
            for y in range(HEIGHT):
                c.dot(x, y, shade("#77532f", tone + streak + c.rnd.uniform(-0.04, 0.04) - (0.45 if x == x0 else 0)))
    for y0 in (12, 48, 84, 134):
        c.box(0, y0, 127, y0 + 8, "#33363d")
        for x in range(5, 128, 11):
            c.rivet(x, y0 + 3, "#6d7480")
    for y in range(HEIGHT):
        c.dot(63, y, "#130c06"), c.dot(64, y, "#130c06")
    c.sign("#241a10", "#8b929e", "#cfc3ff")
    return c


def shutter():
    c = Canvas("shutter", "#c9d6da")
    for y in range(HEIGHT):
        for x in range(WIDTH):
            c.dot(x, y, shade("#b9c8ce", (0.3, 0.16, 0.06, 0, -0.04, -0.1, -0.2, -0.5)[y % 8] + c.rnd.uniform(-0.03, 0.03)))
    c.box(0, 148, 127, 159, "#1f5fa8")
    for x in range(WIDTH):
        for y in (152, 153, 154):
            c.dot(x, y, "#f7fbff")
    c.box(0, 80, 127, 85, "#1f5fa8", relief=0.1)
    c.sign("#f7fbff", "#1f5fa8", "#143f78")
    return c


def sluice():
    c = Canvas("sluice", "#3f8f7c", 0.08)
    for x0 in range(0, WIDTH, 32):
        c.box(x0, 0, x0 + 5, 159, "#59b39b")
    for y0 in (4, 56, 146):
        c.box(0, y0, 127, y0 + 9, "#59b39b")
        for x in range(9, 128, 16):
            c.rivet(x, y0 + 3, "#8fdcc6")
    for x in range(WIDTH):
        streak = int(c.rnd.uniform(0, 26))
        for y in range(streak):
            c.tone(x, 66 + y, -0.14), c.tone(x, 14 + y, -0.14)
        for y in range(136, HEIGHT):
            if c.rnd.random() < (y - 132) / 60:
                c.dot(x, y, "#2f5f33")
    for turn in range(360):
        for radius in (26, 27, 28):
            c.dot(64 + radius * math.cos(math.radians(turn)), 104 + radius * math.sin(math.radians(turn)), shade("#d98a4a", 0.2 if turn > 180 else -0.2))
    for turn in range(0, 360, 45):
        for radius in range(28, 33):
            for wide in (0, 1, 2):
                c.dot(63 + wide + radius * math.cos(math.radians(turn)), 104 + radius * math.sin(math.radians(turn)), "#e59a57")
    c.sign("#0f3a38", "#e59a57", "#7ff5dc")
    return c


def lattice():
    c = Canvas("lattice", "#a9d9b5", 0.06)
    for y in range(HEIGHT):
        for x in range(WIDTH):
            if (x + y) % 16 in (0, 1) or (x - y) % 16 in (0, 1):
                c.dot(x, y, shade("#2f6b45", 0.15 if (x + y) % 16 == 0 else -0.1))
    for x0 in (0, 29, 58, 64, 93, 122):
        c.box(x0, 0, x0 + 5, 159, "#e9efe4")
    for y0 in (0, 74, 148):
        c.box(0, y0, 127, y0 + 7, "#e9efe4")
    for vine in range(9):
        x = c.rnd.uniform(0, WIDTH)
        for y in range(int(c.rnd.uniform(60, 150))):
            x += c.rnd.uniform(-1, 1)
            c.dot(x, y, "#2c5a22")
            if y % 3 == 0:
                for dx, dy in ((1, 0), (2, 0), (1, 1), (-1, 0), (-2, 1), (-1, 1)):
                    c.dot(x + dx, y + dy, c.rnd.choice(("#4f9a34", "#6fbf45", "#3d7d2b")))
            if c.rnd.random() < 0.03:
                for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
                    c.dot(x + dx, y + dy, "#ff9ac0")
    c.sign("#1e4a2c", "#e9efe4", "#c8ff8a")
    return c


def freezer():
    c = Canvas("freezer", "#dfe8ec", 0.02)
    for x0, x1 in ((3, 124),):
        c.box(x0, 4, x1, 155, "#e8f0f3")
        c.hollow(x0 + 5, 9, x1 - 5, 150)
    for y0 in (24, 76, 138):
        c.box(100, y0, 127, y0 + 7, "#8f9aa3")
        c.rivet(106, y0 + 2, "#c5ced4"), c.rivet(118, y0 + 2, "#c5ced4")
    c.box(22, 84, 29, 142, "#9aa6ae"), c.box(19, 108, 32, 118, "#c23a30")
    for y in range(HEIGHT):
        for x in range(WIDTH):
            edge = min(x - 16, 111 - x, y, HEIGHT - 1 - y)
            if c.rnd.random() < 0.75 - max(edge, 0) / 14:
                c.dot(x, y, c.rnd.choice(("#bfe6fb", "#a5d6f5", "#ffffff")))
    for x in range(16, 112, 3):
        for y in range(int(c.rnd.uniform(3, 22))):
            c.dot(x, y, "#c9ecff"), c.dot(x + 1, y // 2, "#ffffff")
    c.sign("#2a6fa8", "#ffffff", "#e6f8ff")
    return c


def scenery():
    c = Canvas("scenery", "#5aa9e0", 0.02)
    for y in range(HEIGHT):
        for x in range(WIDTH):
            hill = 122 + 10 * math.sin(x / 14) + 4 * math.sin(x / 5)
            if y > hill:
                c.dot(x, y, shade("#6fb04a", -0.004 * (y - hill) + (0.1 if (x + y) % 9 == 0 else 0)))
            else:
                c.dot(x, y, shade("#5aa9e0", 0.003 * y + (0.05 if (x * 3 + y) % 11 == 0 else 0)))
    for cx, cy in ((34, 40), (90, 66), (28, 84), (98, 22)):
        for dx, dy, r in ((-8, 2, 6), (0, -1, 9), (9, 2, 6)):
            for y in range(cy + dy - r, cy + dy + 5):
                for x in range(cx + dx - r, cx + dx + r + 1):
                    if math.hypot(x - cx - dx, y - cy - dy) < r:
                        c.dot(x, y, "#ffffff" if y < cy + dy + 1 else "#d5e8f4")
    for x0 in (16, 62, 108):
        c.box(x0, 0, x0 + 3, 159, "#d8b47c")
    for y0 in (0, 78, 156):
        c.box(0, y0, 127, y0 + 3, "#d8b47c")
    for x0, y0 in ((18, 74), (96, 74), (54, 152)):
        for y in range(9):
            for x in range(16):
                c.dot(x0 + x, y0 + y + x // 6, "#23242a")
    c.sign("#1c1c20", "#ffd84a", "#fff4c4")
    return c


def curtain():
    c = Canvas("curtain", "#a01422")
    for y in range(HEIGHT):
        for x in range(WIDTH):
            wave = math.sin((abs(x - 63.5)) * 2 * math.pi / 12 + math.sin(y / 30) * 0.5)
            c.dot(x, y, shade("#b3172a", 0.24 * wave - 0.16 + c.rnd.uniform(-0.03, 0.03) - (0.5 if x in (63, 64) else 0)))
    for y0, deep in ((142, 14), (60, 8)):
        c.box(0, y0, 127, y0 + 3, "#e8b93c")
        for x in range(WIDTH):
            for y in range(deep - (x % 4 == 0) * 3):
                c.dot(x, y0 + 4 + y, shade("#e8b93c", -0.3 if x % 4 == 3 else 0.12 - y * 0.02))
    for y in range(HEIGHT):
        for dx in (57, 58, 69, 70):
            c.dot(dx, y, shade("#e8b93c", 0.2 if y % 4 < 2 else -0.15))
    c.sign("#5a0a14", "#ffd65a", "#fff1b8")
    return c


def tunnel():
    """What lies behind an open gate, in greys that the client tints: steps running down into the light."""
    c = Canvas("tunnel", "#ffffff", 0)
    middle = 92
    for y in range(HEIGHT):
        for x in range(WIDTH):
            across = abs(x + 0.5 - 64) / 64
            along = (middle - y) / middle if y < middle else (y - middle) / (HEIGHT - middle)
            size = max(across, along, 0.02)
            far = math.log(1 / size) * 3.2
            light = min(1.0, 0.36 + 0.24 * far)
            if size > 0.2:
                if y > middle and along >= across:
                    light *= 1.25 if far % 1 < 0.45 else 0.62
                elif far % 1 < 0.12:
                    light *= 0.7
                elif along >= across:
                    light *= 0.8
            grey = round(255 * min(1.0, light * c.rnd.uniform(0.97, 1.03)))
            c.dot(x, y, (grey, grey, grey))
    return c


def daylight():
    """Behind the last gate lies the world above."""
    c = Canvas("daylight", "#8fd3ff", 0)
    for y in range(HEIGHT):
        for x in range(WIDTH):
            sun = math.hypot(x - 64, y - 58)
            if y < 104 + 5 * math.sin(x / 17):
                c.dot(x, y, mix("#fffbe0", mix("#7cc8ff", "#cfeeff", y / 104), min(1, max(0, sun - 15) / 30)))
            elif abs(x - 64 + 6 * math.sin((y - 104) / 9)) < 2 + (y - 104) * 0.34:
                c.dot(x, y, shade("#e2c68c", c.rnd.uniform(-0.06, 0.06)))
            else:
                c.dot(x, y, shade("#78c850", c.rnd.uniform(-0.1, 0.08) - (y - 104) * 0.002))
    for cx, foot in ((14, 112), (32, 106), (100, 107), (117, 114)):
        for y in range(foot - 9, foot + 1):
            c.dot(cx, y, "#6b4a2a"), c.dot(cx + 1, y, "#5a3d22")
        for y in range(foot - 24, foot - 7):
            for x in range(cx - 8, cx + 10):
                if math.hypot(x - cx - 0.5, y - foot + 15) < 8.5 + c.rnd.uniform(-1, 0.5):
                    c.dot(x, y, shade("#4fa03c", 0.12 - (y - foot + 24) * 0.02))
    for _ in range(70):
        x, y = c.rnd.randrange(WIDTH), c.rnd.randrange(114, HEIGHT)
        if abs(x - 64) > 24:
            c.dot(x, y, c.rnd.choice(("#ffffff", "#ffe14d", "#ff7a8a")))
    return c


BEYOND = (tunnel, daylight)
GATES = (bronze, steel, oak, shutter, sluice, lattice, freezer, scenery, curtain)


def build():
    for picture in GATES + BEYOND:
        save(picture().image, "entity/stairwell/" + picture.__name__)
