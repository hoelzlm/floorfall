"""The Buskers: they played the platforms for coins and never found out that the last train had gone."""

from drawing import Skin

from .shape import Shape

TIN = Skin("#b7c3c9", "metal")
BRASS = Skin("#d9a93f", "metal")
COAT = Skin("#7a2f36", "cloth")
PATCH = Skin("#27405e", "cloth")
GREEN = Skin("#2f6b4a", "cloth")
FELT = Skin("#4a3a30", "wool")
SKIN = Skin("#d9b79a", "hide", 0.8)
FUR = Skin("#8a5a34", "wool")
MUZZLE = Skin("#d2ab7c", "wool")
DRUM = Skin("#c23a3a", "cloth")
HEADSKIN = Skin("#efe6cc", "plain")
WOOD = Skin("#6b4326", "wood")
GHOST = Skin("#4f7f8c", "cloth", 0.8)
GHOSTDARK = Skin("#2f4f61", "cloth", 0.8)
BELLOWS = Skin("#1d2027", "cloth")
PEARL = Skin("#d8dfe6", "plain")

PALETTE = {"k": "#14101a", "w": "#fbf6e0", "e": "#8dffc8", "E": "#eafff6", "g": "#f0c95c", "G": "#94701f", "r": "#d6432f",
           "p": "#e79aa0", "n": "#3b2519", "s": "#d5dbe0", "b": "#3c7bff", "v": "#c05af0", "y": "#ffd23c"}


def legs(shape, high, wide, apart, skin):
    for side, sign in (("right", -1), ("left", 1)):
        leg = shape.part(side + "_leg", at=(sign * apart, high, 0))
        leg.box((-wide / 2, -high + 2, -wide / 2), (wide, high - 1, wide), skin)
        leg.box((-wide / 2, -high, -wide / 2 - 2), (wide, 2, wide + 2), Skin("#1c1a1c", "plain"))


night_tin_whistler = Shape("night_tin_whistler", PALETTE, glow="eE")
legs(night_tin_whistler, 8, 2, 2, PATCH)
body = night_tin_whistler.part("body", at=(0, 8, 0), turn=(8, 0, 0))
body.box((-3, 0, -2), (6, 9, 4), GREEN, art={"front": ["w....w", ".w..w.", "..ww..", "..kg..", "..k...", "..kg..", "", "nnnnnn"], "back": ["", ".rrr..", ".r.r..", ".rrr.."]})
for side, sign in (("right", -1), ("left", 1)):
    tail = body.part(side + "_coat", at=(sign * 2, 1, 2), turn=(20, 0, sign * 8))
    tail.box((-1.5, -7, -0.5), (3, 8, 1), GREEN, art={"back": [""] * 5 + ["g.g"]})
head = body.part("head", at=(0, 9, 0), turn=(-8, 0, 0))
head.box((-3.5, 0, -3.5), (7, 7, 7), SKIN, art={"front": ["", "", "kk...kk", ".e...e.", "p..p..p", "..kkk..", ""]})
head.box((-4, 5.5, -4), (8, 3, 8), FELT, art={"sides": ["", "", "nnnnnnnn"]})
head.box((-4, 5.5, -6), (8, 1, 2), FELT)
feather = head.part("feather", at=(3, 8, 0), turn=(0, 0, 26))
feather.box((-0.5, 0, -1), (1, 6, 2), DRUM)
pipe = head.part("jaw", at=(0, 2, -3.5), turn=(28, 0, 0))
pipe.box((-1, -1, -10), (2, 2, 10), TIN, art={"top": ["..", "kk", "..", "kk", "..", "kk"]})
pipe.box((-1.5, -1.5, -11), (3, 3, 2), BRASS)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 4, 8, 0), turn=(-64, sign * -26, 0))
    arm.box((-1, -8, -1), (2, 9, 2), GREEN)
    arm.box((-1, -10, -1), (2, 2, 2), SKIN)

night_drum_bear = Shape("night_drum_bear", PALETTE, glow="eE")
legs(night_drum_bear, 9, 7, 5.5, FUR)
body = night_drum_bear.part("body", at=(0, 9, 0), turn=(2, 0, 0))
body.box((-10, -1, -6), (20, 19, 13), FUR)
body.box((-10.5, 8, -6.5), (21, 3, 14), COAT, art={"sides": ["g" * 21]})
drum = body.part("drum", at=(0, 7, -10))
face = ["rrrrrrrrrrrrrr", "rggggggggggggr", "rg..........gr", "rg...kkkk...gr", "rg..k....k..gr", "rg.k.wwww.k.gr", "rg.k.wrrw.k.gr",
        "rg.k.wrrw.k.gr", "rg.k.wwww.k.gr", "rg..k....k..gr", "rg...kkkk...gr", "rg..........gr", "rggggggggggggr", "rrrrrrrrrrrrrr"]
drum.box((-7, -7, -4), (14, 14, 5), DRUM, art={"sides": ["gggggggggggggg"]})
drum.box((-6.5, -6.5, -5), (13, 13, 1), HEADSKIN, art={"front": [row[:13] for row in face[:13]]})
for x, y in ((-7.5, -7.5), (5.5, -7.5), (-7.5, 5.5), (5.5, 5.5)):
    drum.box((x, y, -5.2), (2, 2, 1), BRASS)
head = body.part("head", at=(0, 18, -3))
head.box((-6, 0, -5), (12, 10, 10), FUR, art={"front": ["", "", "..kk....kk..", "..ke....ek..", "", ""]})
head.box((-3, 0, -8), (6, 5, 3), MUZZLE, art={"front": ["..kk..", "..kk..", "...k..", ".kkkk.", ""]})
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 5, 9, 0))
    ear.box((-2, 0, -1), (4, 4, 2), FUR, art={"front": ["", ".pp.", ".pp."]})
fez = head.part("hat", at=(0, 10, 0), turn=(0, 0, 8))
fez.box((-3, 0, -3), (6, 5, 6), DRUM)
fez.box((-0.5, 5, -0.5), (1, 2, 1), BRASS)
fez.box((2.5, 1, -0.5), (1, 4, 1), BRASS)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 12, 15, 0), turn=(-34, sign * -14, sign * -8))
    arm.box((-3, -12, -3), (6, 14, 6), FUR)
    arm.box((-2.5, -14, -2.5), (5, 3, 5), MUZZLE)
    stick = arm.part(side + "_stick", at=(0, -13, -2), turn=(-56, sign * 20, 0))
    stick.box((-0.5, -10, -0.5), (1, 10, 1), WOOD)
    stick.box((-2, -13, -2), (4, 4, 4), Skin("#efe6cc", "wool"))

night_squeeze_wraith = Shape("night_squeeze_wraith", PALETTE, glow="eE")
body = night_squeeze_wraith.part("body", at=(0, 16, 0), turn=(6, 0, 0))
body.box((-5, 0, -3), (10, 13, 6), GHOST, art={"front": ["", "g...ww...g", "....ww....", ".g......g.", "....g.....", "", "....g....."]})
tatters = body.part("tail", at=(0, 0, 0), turn=(8, 0, 0))
tatters.box((-6, -6, -4), (12, 7, 8), GHOST)
for x, high, z in ((-6, 9, -3), (-2, 12, 0), (2, 8, -4), (3, 11, 1), (-4, 7, 2)):
    tatters.box((x, -6 - high, z), (3, high, 3), GHOSTDARK)
head = body.part("head", at=(0, 13, -1))
head.box((-3.5, 0, -3), (7, 8, 6), Skin("#c4d6cf", "hide", 0.6), art={"front": ["", "", "kk...kk", "kek.kek", "", "..kkk..", "..kkk..", "..kk..."]})
head.box((-5, 6, -5), (10, 2, 10), FELT)
head.box((-3.5, 8, -3.5), (7, 5, 7), FELT, art={"sides": ["", "", "", "rrrrrrr"]})
box = body.part("globe", at=(0, 7, -7))
for n, x in enumerate((-5, -3, -1, 1, 3)):
    box.box((x, -5 + (n % 2) * 0.5, -3), (2, 10 - (n % 2), 6), BELLOWS, art={"front": ["ss"]})
for side, sign in (("right", -1), ("left", 1)):
    x = -9 if sign < 0 else 5
    box.box((x, -6, -3.5), (4, 12, 7), COAT, art={"front": ["gggg", "g..g", "g.wg", "g..g", "g.wg", "g..g", "g.wg", "g..g", "g.wg", "g..g", "g..g", "gggg"]})
    arm = body.part(side + "_arm", at=(sign * 6, 11, 0), turn=(-30, 0, sign * -22))
    arm.box((-1.5, -9, -1.5), (3, 10, 3), GHOST)
    arm.box((-1, -12, -1), (2, 3, 2), PEARL)
notes = body.part("orbit", at=(0, 18, 0))
for n, key in enumerate(("v", "y", "b")):
    one = notes.part(f"note_{n}", turn=(0, 120 * n, 0))
    one.box((-1, -1, -13), (3, 3, 1), Skin("#14101a", "plain"), art={"front": [key * 3, key + "." + key, key * 3]})
    one.box((1, 2, -13), (1, 5, 1), Skin("#14101a", "plain"), art={"front": [key] * 5})
