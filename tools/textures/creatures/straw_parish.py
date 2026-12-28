"""The Straw Parish: scarecrows, a walking haystack and the woman who keeps the crows, still bringing in the harvest."""

from drawing import Skin

from .shape import Shape

BURLAP = Skin("#b9945a", "cloth")
SACK = Skin("#cdb07a", "cloth")
STRAW = Skin("#e3bd4c", "wool")
HAY = Skin("#d4a93a", "wool")
OLD_HAY = Skin("#a98526", "wool")
TWINE = Skin("#8c3a2a", "cloth")
WOOD = Skin("#6b4a2a", "wood")
PATCH = Skin("#7a3b34", "cloth")
BLUE = Skin("#46607a", "cloth")
FELT = Skin("#4a3424", "cloth")
BLACK = Skin("#262030", "cloth")
FEATHER = Skin("#171420", "wool")
BONE = Skin("#e9dfc6", "marble", 0.6)
IRON = Skin("#8b8f99", "metal")

PALETTE = {"k": "#1a120c", "w": "#f6ecc8", "s": "#8a6a22", "r": "#8c2a2a", "y": "#ffd83a", "o": "#ff8a2a",
           "O": "#ffe08a", "g": "#6f8f36", "b": "#4d6f8f"}


def straw_rows(width, high):
    return ["".join("s" if (x + y // 3) % 3 == 0 else "." for x in range(width)) for y in range(high)]


def crow(part, name, at, turn=(0, 0, 0), size=1):
    bird = part.part(name, at=at, turn=turn)
    bird.box((-1.5 * size, 1, -2 * size), (3 * size, 3 * size, 5 * size), FEATHER)
    bird.box((-1 * size, 3 * size, -4 * size), (2 * size, 2 * size, 3 * size), FEATHER,
             art={"left": ["o."], "right": [".o"]})
    bird.box((-0.5, 3 * size, -5 * size - 1), (1, 1, 2), Skin("#e8a23a", "plain"))
    bird.box((-1 * size, 2, 3 * size), (2 * size, 1, 3 * size), FEATHER)
    bird.box((-0.5, 0, -0.5), (1, 1, 1), Skin("#e8a23a", "plain"))
    return bird


straw_man = Shape("straw_man", PALETTE, glow="oO")
for side, x in (("right", -2), ("left", 2)):
    leg = straw_man.part(side + "_leg", at=(x, 11, 0))
    leg.box((-0.5, -11, -0.5), (1, 11, 1), WOOD)
    leg.box((-1.5, -5, -1.5), (3, 6, 3), BLUE, art={"sides": ["", "", "", "k.k", ".s.", "s.s"]})
    leg.box((-2, -11, -2.5), (4, 2, 4), STRAW, art={"sides": straw_rows(4, 2)})
body = straw_man.part("body", at=(0, 11, 0), turn=(4, 0, 0))
body.box((-4.5, 0, -2.5), (9, 10, 5), BURLAP, art={"front": ["....k....", "rr..k....", "rr..k....", "....k....", "....k....",
                                                             "....k.bb.", "....k.bb.", "sssssssss", ".s.s.s.s."]})
body.box((-5, -1, -3), (10, 2, 6), TWINE, art={"sides": ["", "s.s.s.s.s."]})
head = body.part("head", at=(0, 10, 0), turn=(8, 0, 6))
head.box((-4, 0, -4), (8, 8, 8), SACK, art={"front": ["........", "........", ".oo..oo.", ".oO..Oo.", "........",
                                                      "k.k..k.k", ".kkkkkk.", "k.k..k.k"]})
head.box((-4.5, -1, -4.5), (9, 1, 9), TWINE)
head.box((-6, 7, -6), (12, 1, 12), FELT)
head.box((-3.5, 8, -3.5), (7, 4, 7), FELT, art={"sides": ["", "", "rrrrrrr", "rrrrrrr"]})
head.box((-5.5, 3, -3), (2, 4, 6), STRAW, art={"sides": straw_rows(2, 4)})
head.box((3.5, 3, -3), (2, 4, 6), STRAW, art={"sides": straw_rows(2, 4)})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 4.5, 8.5, 0), turn=(0, 0, sign * -74))
    arm.box((-0.5, -10, -0.5), (1, 10, 1), WOOD)
    arm.box((-2, -6, -2), (4, 7, 4), BURLAP, art={"sides": ["", "", "", "", "", "k.k.", ".k.k"]})
    arm.box((-2.5, -12, -2), (5, 4, 4), STRAW, art={"sides": straw_rows(5, 4)})
    arm.box((-1.5, -15, -1), (3, 3, 2), STRAW, art={"sides": ["", "s.s", ".s."]})

hay_golem = Shape("hay_golem", PALETTE, glow="oO")
for side, sign in (("right", -1), ("left", 1)):
    leg = hay_golem.part(side + "_leg", at=(sign * 6, 11, 0))
    leg.box((-4, -11, -4), (8, 12, 8), OLD_HAY, art={"sides": straw_rows(8, 12)})
    leg.box((-4.5, -8, -4.5), (9, 2, 9), TWINE)
body = hay_golem.part("body", at=(0, 11, 0), turn=(8, 0, 0))
body.box((-11, 0, -7), (22, 18, 14), HAY, art={"sides": straw_rows(22, 18)})
for y in (3, 13):
    body.box((-11.5, y, -7.5), (23, 2, 15), TWINE)
body.box((-5, 6, -8), (10, 6, 1), WOOD, art={"front": ["kkkkkkkkkk", "k..k..k..k", "k..k..k..k", "k..k..k..k", "k..k..k..k",
                                                       "kkkkkkkkkk"]})
body.box((-8, 18, -5), (16, 4, 11), OLD_HAY, art={"sides": straw_rows(16, 4), "top": straw_rows(16, 11)})
fork = body.part("fork", at=(5, 17, 4), turn=(-30, 0, 14))
fork.box((-0.5, 0, -0.5), (1, 16, 1), WOOD)
fork.box((-3.5, 0, -0.5), (7, 1, 1), IRON)
for x in (-3.5, -0.5, 2.5):
    fork.box((x, -5, -0.5), (1, 5, 1), IRON)
head = body.part("head", at=(0, 18, -5), turn=(-8, 0, 0))
head.box((-5, -1, -5), (10, 9, 9), HAY, art={"front": ["ssssssssss", "..........", ".kkk..kkk.", ".koO..Ook.", ".kkk..kkk.",
                                                       "..........", ".kkkkkkkk.", ".k.k.k.k..", ".........."]})
head.box((-3, 8, -3), (6, 3, 5), STRAW, art={"sides": straw_rows(6, 3)})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 14, 15, 0), turn=(-14, 0, sign * -10))
    arm.box((-4, -10, -4), (8, 13, 8), HAY, art={"sides": straw_rows(8, 13)})
    arm.box((-4.5, -5, -4.5), (9, 2, 9), TWINE)
    arm.box((-5.5, -20, -5.5), (11, 10, 11), OLD_HAY, art={"sides": straw_rows(11, 10)})
    arm.box((-6, -15, -6), (12, 2, 12), TWINE)

crow_keeper = Shape("crow_keeper", PALETTE, glow="oO")
for side, x in (("right", -2), ("left", 2)):
    leg = crow_keeper.part(side + "_leg", at=(x, 9, 0))
    leg.box((-1, -9, -1), (2, 9, 2), BLACK)
    leg.box((-1.5, -9, -3), (3, 2, 4), FELT)
body = crow_keeper.part("body", at=(0, 9, 0), turn=(6, 0, 0))
body.box((-6, -5, -4), (12, 8, 8), BLACK, art={"sides": [""] * 6 + ["k.k.k.k.k.k.", ".k.k.k.k.k.k"]})
body.box((-4.5, 3, -3), (9, 11, 6), BLACK, art={"front": ["....r....", "...rrr...", "....r....", "....k....", "....k....",
                                                          "ssssssss.", ".s....s..", "..s...s.."]})
body.box((-7, 12, -4), (14, 3, 8), FEATHER, art={"sides": ["", "", "k.k.k.k.k.k.k."]})
head = body.part("head", at=(0, 15, -0.5), turn=(-2, 0, 0))
head.box((-3.5, 0, -3.5), (7, 7, 7), BLACK)
head.box((-3, 1, -4.5), (6, 5, 2), BONE, art={"front": ["......", "kk..kk", "kO..Ok", "......", "......"]})
beak = head.part("jaw", at=(0, 2.5, -4), turn=(14, 0, 0))
beak.box((-1.5, -1, -6), (3, 2, 6), BONE, art={"sides": ["", "ssssss"]})
head.box((-7, 6, -7), (14, 1, 14), FELT)
head.box((-3.5, 7, -3.5), (7, 3, 7), FELT, art={"sides": ["", "", "rrrrrrr"]})
head.box((-2.5, 10, -2.5), (5, 4, 5), FELT)
crow(head, "brim_crow", (4, 7, -3), (0, -30, 0))
crow(body, "shoulder_crow", (-6, 15, 1), (0, 25, 0))
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 6, 12, 0), turn=(-34, 0, sign * -8))
    arm.box((-2, -9, -2), (4, 10, 4), BLACK, art={"sides": ["", "", "", "", "", "", "", "k.k."]})
    arm.box((-3, -12, -2), (6, 4, 3), FEATHER, art={"sides": ["", "", "k.k.k.", ".k.k.k"]})
    arm.box((-1, -13, -1), (2, 3, 2), BONE)
    if sign < 0:
        staff = arm.part("staff", at=(0, -12, -1), turn=(34, 0, 0))
        staff.box((-0.5, -14, -0.5), (1, 34, 1), WOOD)
        staff.box((-4, 19, -0.5), (8, 1, 1), WOOD)
        crow(staff, "perch_crow", (2.5, 20, 0), (0, -20, 0))
        staff.box((-3.5, 15, -0.5), (1, 4, 1), STRAW)
