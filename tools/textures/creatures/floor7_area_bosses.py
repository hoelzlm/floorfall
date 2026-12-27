"""Floor 7's two Area Bosses: the thermostat that rules the walk-in, all dials and pipes, and the mammoth
that has been in the ice since long before there was a loading dock."""

from drawing import Skin

from .shape import Shape

CASE = Skin("#d9e0e4", "metal")
CASE_DARK = Skin("#8f9ca6", "metal")
COPPER = Skin("#c8733a", "metal")
BRASS = Skin("#dcae45", "metal")
IRON = Skin("#4c5662", "metal")
SCREEN = Skin("#10242a", "plain")
RED = Skin("#d63a2e", "plain")
BLUE = Skin("#2f7fd6", "plain")
FROST = Skin("#eef9ff", "wool")
ICE = Skin("#a8e2f8", "marble")
DEEP_ICE = Skin("#4f9fd4", "marble")
FUR = Skin("#5c4436", "wool")
FUR_DARK = Skin("#3a2a24", "wool")
MOSS = Skin("#6f8a72", "wool")
HIDE = Skin("#7d6253", "hide")
IVORY = Skin("#e9ddb6", "marble")

PALETTE = {"k": "#10161c", "w": "#f8fbfd", "r": "#e23a2c", "R": "#ff8a6a", "b": "#2f7fd6", "B": "#8fd2ff", "g": "#e3b64a", "G": "#8a6a24",
           "e": "#7ff0ff", "E": "#f4ffff", "y": "#ffcf3a", "n": "#3a2618", "i": "#d8f4ff", "o": "#ff9a2e", "c": "#64e08a"}

DIGITS = {"-": ("000", "000", "111", "000", "000"), "1": ("010", "110", "010", "010", "111"), "8": ("111", "101", "111", "101", "111"),
          "°": ("010", "101", "010", "000", "000"), "C": ("011", "100", "100", "100", "011")}


def readout(text, key):
    return ["." + "".join(DIGITS[letter][line].replace("1", key).replace("0", ".") + "." for letter in text) for line in range(5)]


def dial(size, needle, rim="g"):
    """A round gauge: a brass rim, a white face with marks and one needle, cold at the left and warm at the right."""
    middle = (size - 1) / 2
    rows = []
    for y in range(size):
        row = ""
        for x in range(size):
            dx, dy = x - middle, y - middle
            far = (dx * dx + dy * dy) ** 0.5
            if far > middle + 0.4:
                row += "."
            elif far > middle - 1:
                row += rim
            elif far > middle - 2.2 and (x + y) % 3 == 0 and dy <= 1:
                row += "b" if dx < 0 else "r"
            elif needle(dx, dy) and far < middle - 1.5:
                row += "r"
            elif far < 1.2:
                row += "k"
            else:
                row += "w"
        rows.append(row)
    return rows


def up_left(dx, dy):
    return abs(dx - dy) < 1 and dx <= 0


def up_right(dx, dy):
    return abs(dx + dy) < 1 and dx >= 0


def up(dx, dy):
    return abs(dx) < 1 and dy <= 0


def pipe(part, corner, size, joints=True):
    part.box(corner, size, COPPER)
    if joints:
        x, y, z = corner
        w, h, d = size
        axis = max(range(3), key=lambda i: size[i])
        for end in (0, size[axis] - 2):
            at, wide = [x - 0.5, y - 0.5, z - 0.5], [w + 1, h + 1, d + 1]
            at[axis] = corner[axis] + end
            wide[axis] = 2
            part.box(tuple(at), tuple(wide), BRASS)


cold_thermostat = Shape("cold_thermostat", PALETTE, glow="eEbBrRc")
for side, sign in (("right", -1), ("left", 1)):
    leg = cold_thermostat.part(side + "_leg", at=(sign * 11, 24, 0))
    pipe(leg, (-4, -20, -4), (8, 24, 8))
    leg.box((-7, -24, -10), (14, 5, 18), IRON, art={"front": ["", "g.g.g.g.g.g.g."]})
    leg.box((-5.5, -12, -5.5), (11, 4, 11), IRON)
body = cold_thermostat.part("body", at=(0, 24, 0))
body.box((-18, 0, -9), (36, 36, 17), CASE)
body.box((-20, -2, -10), (40, 4, 19), CASE_DARK)
body.box((-20, 35, -10), (40, 4, 19), CASE_DARK)
for x in (-20, 17):
    body.box((x, 2, -10), (3, 33, 3), CASE_DARK, art={"front": [".k.", "", ""] * 11})
big = body.part("face", at=(0, 23, -9))
big.box((-10, -10, -2), (20, 20, 2), CASE, art={"front": dial(20, up_right)})
big.box((-2, -2, -3), (4, 4, 1), BRASS)
for x, needle in ((-13, up_left), (13, up)):
    small = body.part("gauge_" + ("a" if x < 0 else "b"), at=(x, 9, -9))
    small.box((-5, -5, -1), (10, 10, 1), CASE, art={"front": dial(10, needle)})
screen = body.part("screen", at=(0, 6, -9))
screen.box((-7, -3, -1), (14, 8, 1), SCREEN, art={"front": [""] + readout("-18", "B") + [""]})
tube = body.part("thermometer", at=(15, 24, -10))
tube.box((-1.5, -8, -1), (3, 18, 1), FROST, art={"front": ["", ".k.", "", ".k.", "", ".k.", "", ".k.", "", ".b.", ".b.", ".b.", ".b.", ".b.", ".b.", ".b.", "bbb", "bbb"]})
tube.box((-2, -11, -1.5), (4, 4, 2), BLUE, art={"front": ["bbbb", "bBbb", "bbbb", "bbbb"]})
for x in (-16, -12, -8):
    body.box((x - 1, 24, -9.5), (2, 2, 1), Skin("#2c343c", "plain"), art={"front": ["cc", "cc"] if x == -16 else ["rr", "rr"] if x == -8 else ["oo", "oo"]})
for x in range(-14, 15, 4):
    body.box((x - 1, 33, -9.5), (2, 1, 1), IRON)
head = body.part("head", at=(0, 39, -2))
head.box((-10, 0, -7), (20, 13, 13), CASE, art={"front": ["", "", ".kkkkkkk....kkkkkkk.", ".kkEEEkk....kkEEEkk.", "..keeek......keeek..", "...kkk........kkk...", "", "", ".....kkkkkkkkkk.....", ".....kBkBkBkBkk.....", ".....kkkkkkkkkk....."]})
head.box((-11, 10, -8), (22, 4, 4), IRON)
lamp = head.part("orbit", at=(0, 14, 0))
lamp.box((-2.5, 0, -2.5), (5, 5, 5), RED, art={"sides": ["RRRRR", "RrrrR", "rrrrr", "rrrrr", "rrrrr"]})
for x in (-16, -8, 6, 14):
    high = 12 if abs(x) > 10 else 8
    stack = body.part(f"stack_{x + 16}", at=(x, 39, 3))
    pipe(stack, (0, 0, 0), (3, high, 3))
    stack.box((-1, high, -1), (5, 3, 5), FROST)
for x, high in ((-18, 9), (-11, 6), (-3, 11), (4, 5), (12, 8)):
    body.box((x, -2 - high, -10), (2, high, 2), ICE)
pipe(body, (-19, 5, 8), (38, 4, 4))
pipe(body, (-19, 27, 8), (38, 4, 4))
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 21, 28, 0), turn=(-22, 0, sign * -8))
    arm.box((-4, -3, -4), (8, 8, 8), IRON)
    pipe(arm, (-2.5, -20, -2.5), (5, 18, 5))
    arm.box((-4, -28, -4), (8, 9, 8), CASE_DARK)
    for x in (-3, 1):
        arm.box((x, -34, -4), (2, 7, 3), IRON)
        arm.box((x, -34, 1), (2, 7, 3), IRON)
    valve = arm.part(side + "_valve", at=(sign * 4, -12, 0))
    valve.box((-1, -5, -5), (2, 10, 10), RED, art={"left": ["", "..kk..kk", ".k..kk..k", ".k..kk..k", "..kkrrkk", "..kkrrkk", ".k..kk..k", ".k..kk..k", "..kk..kk"], "right": ["", "..kk..kk", ".k..kk..k", ".k..kk..k", "..kkrrkk", "..kkrrkk", ".k..kk..k", ".k..kk..k", "..kk..kk"]})

cold_old_permafrost = Shape("cold_old_permafrost", PALETTE, glow="eEiBb")
for front, z in (("front", -13), ("hind", 14)):
    for side, sign in (("right", -1), ("left", 1)):
        leg = cold_old_permafrost.part(f"{side}_{front}_leg", at=(sign * 13, 24, z))
        leg.box((-6.5, -16, -6.5), (13, 20, 13), FUR, art={"sides": [""] * 14 + ["n.n.n.n.n.n.n", ".n.n.n.n.n.n."]})
        leg.box((-7.5, -24, -7.5), (15, 10, 15), ICE, art={"front": ["", "i..i..i..i..i..", "", "", "", "", "", "", "..ww..ww..ww"]})
body = cold_old_permafrost.part("body", at=(0, 24, 2))
body.box((-16, -1, -17), (32, 23, 34), FUR, art={"sides": [""] * 20 + ["n.n.n.n.n.n.n.n.n.n.n.n.n.n.n.n.n.n.n.n", ".n...n...n...n...n...n...n...n...n..."]})
body.box((-17, 9, -18), (34, 12, 16), FUR_DARK)
slab = body.part("glacier", at=(0, 21, 2))
slab.box((-15, 0, -15), (30, 11, 28), ICE, art={"left": ["", "...iiii", "..i", "..i", "", "", "..........kkkk....", ".........kwkkkk.kk", "..........kkkk...."], "right": ["", "......ii", ".....i", "", "....oooo", "...owwoo", "..oooooooo"], "back": ["", "..ii", ".i", "", "", ".........gggg", ".........g..g", ".........gggg"]})
slab.box((-11, 11, -11), (22, 7, 20), DEEP_ICE)
slab.box((-17, 2, -6), (34, 6, 10), DEEP_ICE)
for x, z, high, wide, turn in ((-12, -8, 16, 6, (8, 0, -18)), (-2, -2, 22, 7, (-6, 0, 3)), (9, -9, 14, 5, (14, 0, 20)), (-8, 8, 12, 5, (-22, 0, -12)), (10, 7, 18, 6, (-20, 0, 16))):
    spike = slab.part(f"spike_{x + 12}_{z + 9}", at=(x, 17, z), turn=turn)
    spike.box((-wide / 2, 0, -wide / 2), (wide, high - 6, wide), ICE)
    spike.box((-wide / 2 + 1, high - 6, -wide / 2 + 1), (wide - 2, 6, wide - 2), FROST)
body.box((-17, 2, -13), (1, 9, 12), MOSS)
body.box((16, 4, 3), (1, 11, 11), MOSS)
for x, z, high in ((-15, -16, 8), (-9, -17.5, 5), (11, -16, 10), (14, -6, 7), (-16, 6, 9), (13, 14, 6), (-11, 15, 8)):
    body.box((x, -2 - high, z), (2, high, 2), ICE)
neck = body.part("neck", at=(0, 16, -19))
neck.box((-11, -11, -5), (22, 22, 8), FUR_DARK)
head = neck.part("head", at=(0, 3, -5), turn=(6, 0, 0))
head.box((-10, -11, -11), (20, 23, 12), HIDE, art={"front": [""] * 9 + ["..nnnn........nnnn", "..kEEk........kEEk", "..keek........keek", "...ee..........ee"]})
head.box((-9, 11, -10), (18, 7, 11), FUR_DARK)
head.box((-7, 18, -8), (14, 3, 8), FROST)
crown = head.part("crown", at=(0, 20, -5))
for x, high, turn in ((-8, 7, -24), (-4, 9, -10), (0, 12, 0), (4, 9, 10), (8, 7, 24)):
    point = crown.part(f"point_{x + 8}", at=(x, 0, 0), turn=(0, 0, -turn))
    point.box((-1.5, 0, -1.5), (3, high, 3), ICE, art={"front": ["EEE", "eie", "eee"]})
brow = head.part("brow", at=(0, 4, -11))
for x in (-9, 3):
    brow.box((x, 0, -1), (6, 3, 2), FROST)
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 10, 6, -3), turn=(0, sign * -22, 0))
    ear.box((-10 if sign < 0 else 0, -10, -1), (10, 13, 2), FUR)
    tusk = head.part(side + "_tusk", at=(sign * 7, -9, -10), turn=(20, sign * -14, 0))
    tusk.box((-2.5, -13, -2.5), (5, 14, 5), IVORY)
    far = tusk.part(side + "_tusk_bend", at=(0, -12, 0), turn=(-14, 0, 0))
    far.box((-2.5, -3, -17), (5, 5, 18), IVORY)
    if sign < 0:
        curl = far.part(side + "_tusk_tip", at=(0, 0, -16), turn=(-30, 0, 0))
        curl.box((-2, -1, -9), (4, 4, 10), IVORY)
        curl.box((-1.5, 2, -11), (3, 7, 4), ICE)
    else:
        far.box((-3, -3.5, -19), (6, 6, 3), ICE)
trunk = head
for number, (at, size) in enumerate((((0, -5, -11), 8), ((0, -9, 0), 7), ((0, -9, 0), 6), ((0, -8, 0), 5))):
    trunk = trunk.part(f"trunk_{number + 1}", at=at, turn=((-12, -6, 14, 28)[number], 0, 0))
    trunk.box((-size / 2, -9, -size / 2 - (1 if number == 0 else 0)), (size, 10, size), HIDE, art={"front": ["", "n" * size, "", "", "n" * size, "", "", "n" * size]})
tail = body.part("tail", at=(0, 16, 19), turn=(-22, 0, 0))
tail.box((-2, -15, -1), (4, 16, 4), FUR)
tail.box((-3.5, -22, -2.5), (7, 8, 7), ICE)
