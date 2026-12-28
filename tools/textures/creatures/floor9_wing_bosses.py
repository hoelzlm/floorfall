"""The two Area Bosses of the Finale, the grandest of the game: the patron in his walking royal box and the curtain itself."""

from drawing import Skin

from .shape import Shape

VELVET = Skin("#a3141f", "cloth")
VELVET_DEEP = Skin("#6b0b18", "cloth")
GOLD = Skin("#efbe45", "metal")
GOLD_DARK = Skin("#b07d22", "metal")
ERMINE = Skin("#f4efe2", "wool")
WHITE = Skin("#fbf6ec", "plain")
WIG = Skin("#e6e1d8", "wool", 1.3)
FLESH = Skin("#e0b394")
BLACK = Skin("#17101c", "cloth")
NAVY = Skin("#22285c", "cloth")
CRYSTAL = Skin("#cfefff", "metal")
GLOVE = Skin("#f1e8d6", "cloth")
SHADE = Skin("#22060c", "plain")

PALETTE = {"k": "#17101c", "g": "#ffd76a", "G": "#a87420", "r": "#d42a44", "R": "#6b0b18", "w": "#fffaf0", "e": "#ffe14d", "E": "#ffffff", "c": "#9fe0ff", "p": "#f3a6bd", "v": "#6b3fa0", "s": "#d8c9a8"}

ERMINE_DOTS = ["", "..k.....k.....k.....k.....k.....k.....k.....k...", "", ".....k.....k.....k.....k.....k.....k.....k.....k", ""]


def dots(width):
    return [row[:width] for row in ERMINE_DOTS]


def swag(width, height):
    """A gold-fringed garland of velvet across a front."""
    rows = [["." for _ in range(width)] for _ in range(height)]
    for x in range(width):
        dip = 2 + round(3 * abs(__import__("math").sin(x * 3.14159 / 14)))
        for y in range(min(height, dip)):
            rows[y][x] = "R" if y < dip - 1 else "g"
    return ["".join(row) for row in rows]


def candelabrum(part, name, at):
    lamp = part.part(name, at=at)
    lamp.box((-0.5, 0, -0.5), (1, 7, 1), GOLD)
    lamp.box((-4, 5, -0.5), (8, 1, 1), GOLD)
    for x in (-4, -0.5, 3):
        lamp.box((x, 6, -0.5), (1, 3, 1), WHITE)
        lamp.box((x, 9, -0.5), (1, 2, 1), GOLD, art={"sides": ["e", "e"], "top": ["E"]})


finale_grand_patron = Shape("finale_grand_patron", PALETTE, glow="eEc")
for side, sign in (("right", -1), ("left", 1)):
    leg = finale_grand_patron.part(side + "_leg", at=(sign * 13, 16, 0))
    leg.box((-5, -12, -5), (10, 14, 10), GOLD_DARK, art={"sides": ["gggggggggg", "", "g.g.g.g.g."]})
    leg.box((-7, -16, -10), (14, 5, 17), GOLD, art={"front": ["GG.GG..GG.GG.."]})
body = finale_grand_patron.part("body", at=(0, 16, 0))
body.box((-22, -2, -16), (44, 4, 31), GOLD, art={"front": ["g.G.g.G.g.G.g.G.g.G.g.G.g.G.g.G.g.G.g.G.g.G."] , "sides": ["g.G.g.G.g.G.g.G.g.G.g.G.g.G.g.G.g.G.g.G.g.G."]})
body.box((-20, 2, -15), (40, 13, 3), VELVET, art={"front": swag(40, 13)})
body.box((-20, 2, 11), (40, 13, 3), VELVET_DEEP)
for sign in (-1, 1):
    body.box((sign * 19 - 1.5, 2, -13), (3, 13, 25), VELVET, art={"left": swag(25, 13), "right": swag(25, 13)})
body.box((-23, 15, -18), (46, 3, 6), GOLD, art={"front": ["", ".c..r..c..r..c..r..c..r..c..r..c..r..c..r..c."]})
for x in (-21.5, -8, 5, 18.5):
    body.box((x, 3, -17), (3, 12, 2), GOLD, art={"front": ["ggg", "", "GGG", "", "", "", "", "GGG", "", "ggg"]})
for sign, name in ((-1, "right"), (1, "left")):
    candelabrum(body, name + "_candles", (sign * 20, 18, -15))
chest = body.part("chest", at=(0, 6, 0), turn=(3, 0, 0))
chest.box((-12, 0, -9), (24, 24, 17), NAVY, art={"front": [""] * 8 + ["....g......wwwwww......g", "....g.......wwww........", "....g........ww.........", ".gg.g......rrrrrr.......", ".gg.g.......rrrr........", "....g........rr.........",
                                                             "....g.....g..rr..g......", "....g....g...rr...g.....", "....g...g....rr....g....", "....g..g.....rr.....g...", "....gggggggggccgggggg..."]})
chest.box((-17, 17, -10), (34, 8, 19), ERMINE, art={"front": dots(34), "back": dots(34), "top": ["..k.....k.....k.....k.....k.....k."[:34], "", "", ".....k.....k.....k.....k.....k....."[:34]] * 2})
train = chest.part("train", at=(0, 22, 10), turn=(10, 0, 0))
train.box((-18, -34, 0), (36, 34, 2), VELVET, art={"back": ["g" * 36] + ["g" + "." * 34 + "g"] * 28 + ["g" * 36, "w" * 36, "w.k.w.k.w.k.w.k.w.k.w.k.w.k.w.k.w.kw", "w" * 36]})
head = chest.part("head", at=(0, 25, -2))
head.box((-7, 0, -7), (14, 12, 13), FLESH, art={"front": ["", "", "kkkkk....kkkkk", "..............", "..eEk....kEe..", "..kk......kk..", "..pp......pp..", "..............",
                                                         "...kk....kk...", "..kk.rrrr.kk..", "......rr......", ""]})
head.box((0.5, 4, -8), (6, 6, 1), GOLD, art={"front": ["gggggg", "g....g", "g....g", "g....g", "g....g", "gggggg"]})
head.box((-2, -4, -7.5), (4, 5, 1), WIG)
for x, high in ((-11, 16), (6, 16)):
    for n in range(4):
        head.box((x + (n % 2) * 0.5, n * 4 - 6, -5), (5, 4, 10), WIG, art={"front": [".ss.", "s..s", ".ss."]})
head.box((-9, 11, -7), (18, 6, 14), WIG, art={"sides": ["", "..s...s...s...s...", "", ".s...s...s...s...."]})
head.box((-7, 17, -6), (14, 6, 11), WIG, art={"sides": ["", "s...s...s...s.", "", "..s...s...s..."]})
crown = head.part("crown", at=(0, 23, 0))
crown.box((-6, 0, -5), (12, 3, 10), GOLD, art={"sides": ["", ".c.r.c.r.c.r", "GGGGGGGGGGGG"]})
for x in (-6, -1, 4):
    crown.box((x, 3, -5), (2, 5 if x == -1 else 3, 2), GOLD)
    crown.box((x, 8 if x == -1 else 6, -5), (2, 2, 2), CRYSTAL, art={"front": ["cE", "cc"]})
halo = chest.part("orbit", at=(0, 36, 6))
for x, y in ((-24, 2), (-17, 12), (15, 12), (22, 2), (-7, 18), (5, 18)):
    halo.box((x, y, 0), (2, 6, 2), CRYSTAL, art={"sides": ["cE", "cc", "Ec"]})
    halo.box((x - 0.5, y + 6, -0.5), (3, 2, 3), GOLD)
for side, sign in (("right", -1), ("left", 1)):
    arm = chest.part(side + "_arm", at=(sign * 17, 19, -1), turn=(-48, 0, sign * 16))
    arm.box((-4.5, -15, -4.5), (9, 18, 9), NAVY)
    arm.box((-5.5, -18, -5.5), (11, 5, 11), ERMINE, art={"sides": dots(11)})
    arm.box((-4, -25, -4), (8, 8, 8), GLOVE)
    if sign < 0:
        cane = arm.part("cane", at=(0, -22, -2), turn=(48, 0, -16))
        cane.box((-1.5, -28, -1.5), (3, 42, 3), BLACK)
        cane.box((-4, 14, -4), (8, 8, 8), GOLD, art={"sides": ["", "..cc..", ".cEEc.", ".cEEc.", "..cc.."]})
        cane.box((-2.5, -31, -2.5), (5, 3, 5), GOLD)
    else:
        glasses = arm.part("glasses", at=(0, -25, -2), turn=(56, 0, 0))
        glasses.box((-1, -12, -1), (2, 12, 2), GOLD_DARK)
        for x in (-8, 1):
            glasses.box((x, 0, -3), (7, 7, 9), GOLD, art={"front": ["ggggggg", "gcccccg", "gcEcccg", "gccEccg", "gcccccg", "gcccccg", "ggggggg"]})

finale_final_curtain = Shape("finale_final_curtain", PALETTE, glow="eE")


def pleats(wide, tall):
    """Folds of velvet: light and shadow side by side."""
    return [("r...R..." * 4)[:wide]] * tall


def fold(part, corner, size):
    wide, tall, deep = size
    hem = ["g" * wide, "g.g." * (wide // 4) + "g" * (wide % 4)]
    front = pleats(wide, tall - 3) + ["G" * wide] + hem
    part.box(corner, size, VELVET, art={"front": front, "back": front, "left": pleats(deep, tall - 3) + ["G" * deep, "g" * deep], "right": pleats(deep, tall - 3) + ["G" * deep, "g" * deep]})


inside = finale_final_curtain.part("body", at=(0, 4, 0))
inside.box((-14, 2, -1), (28, 56, 4), SHADE)
for side, sign in (("right", -1), ("left", 1)):
    half = finale_final_curtain.part(side + "_leg", at=(sign * 12, 8, 0))
    fold(half, (-11 if sign < 0 else -1, -8, -6), (12, 34, 10))
    fold(half, (-12 if sign < 0 else 7, -8, -9), (5, 30, 7))
    fold(half, (-7 if sign < 0 else 4, -8, -8), (3, 26, 14))
upper = inside.part("chest", at=(0, 22, 0))
for side, sign in (("right", -1), ("left", 1)):
    fold(upper, (-22 if sign < 0 else 8, 0, -6), (14, 30, 10))
    fold(upper, (-24 if sign < 0 else 19, 2, -8), (5, 27, 7))
    fold(upper, (-12 if sign < 0 else 5, 14, -5), (7, 16, 6))
    tie = upper.part(side + "_tie", at=(sign * 15, 8, -8), turn=(0, 0, sign * -8))
    tie.box((-8, -1, -1), (16, 3, 2), GOLD, art={"front": ["g.G.g.G.g.G.g.G."]})
    tie.box((sign * 6 - 2, -9, -1.5), (4, 8, 3), GOLD_DARK, art={"sides": ["gggg", "", "g.g.", ".g.g", "g.g."]})
head = upper.part("head", at=(0, 30, -5))
head.box((-8, -14, -1), (16, 15, 5), SHADE, art={"front": ["................", "................", ".eeeee....eeeee.", "..eEEee..eeEEe..", "....eee..eee....", "................", "................", "................",
                                                          "..w.w.w.w.w.w...", "...kkkkkkkkkk...", "....w.w.w.w.w..."]})
head.box((-26, 0, -6), (52, 9, 9), VELVET_DEEP, art={"front": ["G" * 52] + swag(52, 7) + ["g.g." * 13]})
head.box((-28, 9, -7), (56, 4, 11), GOLD, art={"front": ["", ".r..G..r..G..r..G..r..G..r..G..r..G..r..G..r..G..r..G..", "GGGG" * 14]})
for x in (-27, 22):
    head.box((x, 13, -5), (5, 8, 5), GOLD, art={"front": [".gGg.", "g.G.g", ".gGg.", "..G..", ".gGg."]})
for name, x, mood, colour in (("comedy", -15, 1, WHITE), ("tragedy", 5, -1, GOLD)):
    mask = head.part(name, at=(x + 5, 15, -5), turn=(0, 0, mood * 8))
    mouth = ["..........", "..........", "..kk..kk..", "..kk..kk..", "..........", "...........", "kk......kk", ".kkkkkkkk.", "..kkkkkk..", ".........."] if mood > 0 else ["..........", "..........", "..kk..kk..", "..kk..kk..", "..........", "...kkkk...", "..kkkkkk..", ".kk....kk.", "..........", ".........."]
    mask.box((-5, -3, -2), (10, 11, 3), colour, art={"front": [row[:10] for row in mouth]})
star = head.part("orbit", at=(0, 24, -3))
for corner, size in (((-2, 0, -1), (4, 4, 2)), ((-1, 4, -0.5), (2, 5, 1)), ((-1, -5, -0.5), (2, 5, 1)), ((-7, 1, -0.5), (5, 2, 1)), ((2, 1, -0.5), (5, 2, 1))):
    star.box(corner, size, GOLD, art={"front": ["eeee"[:size[0]]] * size[1]})
for side, sign in (("right", -1), ("left", 1)):
    arm = upper.part(side + "_arm", at=(sign * 24, 25, -3), turn=(-34, 0, sign * 18))
    arm.box((-3, -12, -3), (6, 14, 6), VELVET_DEEP, art={"sides": pleats(6, 14)})
    for n in range(3):
        arm.box((-1.5 + (n % 2), -16 - n * 5, -1.5), (3, 5, 3), GOLD_DARK, art={"sides": ["g..", ".g.", "..g"]})
    arm.box((-4, -30, -4), (8, 5, 8), GOLD)
    arm.box((-5, -40, -5), (10, 10, 10), GOLD_DARK, art={"sides": ["gggggggggg", "", "g.g.g.g.g.", "g.g.g.g.g.", "g.g.g.g.g.", "g.g.g.g.g.", "g.g.g.g.g.", "g.g.g.g.g.", "g.g.g.g.g.", "g.g.g.g.g."]})
lamps = finale_final_curtain.part("lamps", at=(0, 0, -12))
for x in range(-20, 21, 8):
    lamps.box((x - 2, 0, -1), (4, 3, 3), GOLD_DARK, art={"front": [".ee.", "eEEe"], "top": ["", ".EE."]})
