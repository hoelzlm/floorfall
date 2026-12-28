"""The Portrait Gallery: rough sketches, a gentleman who never left his frame and the woman who touches them all up."""

from drawing import Skin

from .shape import Shape

CHARCOAL = Skin("#3a373f", "wool")
PAPER = Skin("#ded8c6", "cloth")
GILT = Skin("#d9a531", "metal")
COAT = Skin("#2e2440", "cloth")
VEST = Skin("#7a2433", "cloth")
SKIN = Skin("#e3bd98")
HAIR = Skin("#3a2416", "wool")
SMOCK = Skin("#4f6f5a", "cloth")
BERET = Skin("#8c2a3c", "wool")
WOOD = Skin("#9a7044", "wood")
STEEL = Skin("#8b8f99", "metal")

PALETTE = {"k": "#141018", "w": "#f4f0e2", "g": "#8c8894", "y": "#ffe14a", "o": "#8a6418", "r": "#d8321e", "b": "#2e6fd0",
           "n": "#3fae6a", "v": "#a14fc4", "s": "#b98a68", "c": "#9fe8ff"}


def hatched(width, high):
    return ["".join("g" if (x + 2 * y) % 5 == 0 else "." for x in range(width)) for y in range(high)]


loose_sketch = Shape("loose_sketch", PALETTE, glow="w")
for side, sign in (("right", -1), ("left", 1)):
    leg = loose_sketch.part(side + "_leg", at=(sign * 2, 12, 0))
    leg.box((-1, -12, -1), (2, 12, 2), CHARCOAL, art={"sides": hatched(2, 12)})
    leg.box((-1.5, -12, -3), (3, 1, 4), CHARCOAL)
body = loose_sketch.part("body", at=(0, 12, 0), turn=(8, 0, 0))
body.box((-3, 0, -1.5), (6, 4, 3), CHARCOAL, art={"sides": hatched(6, 4)})
body.box((-4, 4, -2), (8, 7, 4), CHARCOAL, art={"front": hatched(8, 7), "back": hatched(8, 7)})
body.box((-1, 11, -1), (2, 2, 2), CHARCOAL)
head = body.part("head", at=(0, 13, 0), turn=(-8, 0, 0))
head.box((-4, 0, -3.5), (8, 8, 7), PAPER, art={
    "front": ["kk..k.kk", "k......k", ".kk..kk.", ".wk..kw.", "........", "..k.k...", "...k.kk.", "k..k...k"],
    "left": ["kkkkkkk", "k.k..kk", "..kk..k", "....kkk"], "right": ["kkkkkkk", "kk..k.k", "k..kk..", "kkk...."],
    "back": hatched(8, 8), "top": ["kkkkkkkk", "k.kk.k.k", "kkk..kkk"]})
head.box((-3, 8, -1), (1, 3, 1), CHARCOAL)
head.box((0, 8, 1), (1, 4, 1), CHARCOAL)
head.box((2, 8, -2), (1, 2, 1), CHARCOAL)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5, 10, 0), turn=(-20, 0, sign * -12))
    arm.box((-1, -10, -1), (2, 11, 2), CHARCOAL, art={"sides": hatched(2, 11)})
    arm.box((-1.5, -13, -1.5), (3, 3, 3), PAPER)
    if sign < 0:
        stick = arm.part("stick", at=(0, -12, 0), turn=(-80, 0, 0))
        stick.box((-1, -7, -1), (2, 9, 2), Skin("#17151a", "hide"))

framed_gentleman = Shape("framed_gentleman", PALETTE, glow="y")
for side, sign in (("right", -1), ("left", 1)):
    leg = framed_gentleman.part(side + "_leg", at=(sign * 3.5, 9, 0))
    leg.box((-2, -9, -2), (4, 9, 4), COAT)
    leg.box((-2.5, -9, -4), (5, 2, 6), Skin("#1a1620", "metal"))
body = framed_gentleman.part("body", at=(0, 9, 0))
body.box((-6, 0, -3), (12, 14, 6), COAT, art={"front": ["...wwwwww...", "...wwkkww...", "..vvwkkwvv..", "..vvvwwvvv..", "..vvyvvvvv..",
                                                      "..vvvvvvvv..", "..vvyvvvvv..", "..vvvvvvvv..", "..vvyvvvvv..", "..vvvvvvvv.."]})
body.box((-6, -5, 1), (4, 5, 2), COAT)
body.box((2, -5, 1), (4, 5, 2), COAT)
for x, y, w, h in ((-13, -3, 26, 4), (-13, 29, 26, 4), (-13, 1, 4, 28), (9, 1, 4, 28)):
    art = ["".join("o" if (i + j) % 4 == 0 else "." for i in range(w)) for j in range(h)]
    body.box((x, y, -6), (w, h, 3), GILT, art={"front": art, "back": art})
for x, y in ((-14, -4), (10, -4), (-14, 30), (10, 30)):
    body.box((x, y, -7), (4, 4, 4), GILT, art={"front": [".oo.", "oyyo", "oyyo", ".oo."]})
body.box((-4, 33, -5.5), (8, 3, 2), GILT, art={"front": ["oooooooo", "o.oooo.o"]})
head = body.part("head", at=(0, 14, 0))
head.box((-4, 0, -4), (8, 8, 7), SKIN, art={"front": ["kkkkkkkk", "........", ".kk..kk.", ".wk..kw.", "...ss...", "kkkkkkkk", "k.kkkk.k", "........"]})
head.box((-5.5, 8, -5.5), (11, 1, 10), COAT)
head.box((-3.5, 9, -3.5), (7, 5, 7), COAT, art={"sides": ["", "", "", "vvvvvvv"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 8, 13, 0), turn=(-20, 0, 0))
    arm.box((-2, -11, -2), (4, 12, 4), COAT, art={"sides": [""] * 10 + ["wwww"]})
    arm.box((-1.5, -14, -1.5), (3, 3, 3), Skin("#f2ecdf", "cloth"))
    if sign < 0:
        cane = arm.part("cane", at=(0, -13, -1), turn=(-70, 0, 0))
        cane.box((-0.5, -13, -0.5), (1, 14, 1), Skin("#2a1c14", "wood"))
        cane.box((-1.5, 1, -1.5), (3, 3, 3), GILT)

restorer = Shape("restorer", PALETTE, glow="c")
for side, sign in (("right", -1), ("left", 1)):
    leg = restorer.part(side + "_leg", at=(sign * 2, 8, 0))
    leg.box((-1.5, -8, -1.5), (3, 8, 3), COAT)
    leg.box((-2, -8, -3), (4, 2, 5), WOOD)
body = restorer.part("body", at=(0, 8, 0), turn=(8, 0, 0))
body.box((-5, -3, -3.5), (10, 6, 7), SMOCK, art={"front": ["..r.......", ".......bb.", "...y......", "........n.", ".v...r....", ".........."]})
body.box((-4, 3, -3), (8, 10, 6), SMOCK, art={"front": ["ww....ww", ".w....w.", "........", "..b.....", ".....y..", "........", ".r......", "kkkkkkkk"]})
head = body.part("head", at=(0, 13, -0.5), turn=(-6, 0, 0))
head.box((-3.5, 0, -3.5), (7, 7, 7), SKIN, art={"front": [".......", "kkk.kkk", "kckkkck", "kkk.kkk", "...s...", "..rrr..", "......."]})
head.box((-4, 3, 0), (8, 5, 5), HAIR)
head.box((-2.5, 2, 4), (5, 4, 3), HAIR)
head.box((-5, 7, -4), (10, 2, 9), BERET)
head.box((-0.5, 9, -0.5), (1, 2, 1), BERET)
arm = body.part("right_arm", at=(-5.5, 11, 0), turn=(-40, 0, 0))
arm.box((-2, -9, -2), (3, 10, 4), SMOCK)
arm.box((-1.5, -11, -1), (2, 2, 2), SKIN)
brush = arm.part("brush", at=(-0.5, -10, -1), turn=(-70, 0, 0))
brush.box((-0.5, -10, -0.5), (1, 13, 1), WOOD)
brush.box((-1, -12, -1), (2, 2, 2), STEEL)
brush.box((-1, -16, -1), (2, 4, 2), Skin("#d8321e", "wool"))
arm = body.part("left_arm", at=(5.5, 11, 0), turn=(-55, 0, 0))
arm.box((-1, -9, -2), (3, 10, 4), SMOCK)
arm.box((-0.5, -11, -1), (2, 2, 2), SKIN)
palette = arm.part("palette", at=(1, -10, -2), turn=(55, -15, 0))
palette.box((-5, -1, -8), (10, 1, 9), WOOD, art={"top": ["..........", ".rr...bb..", ".rr...bb..", "..........", "....ww....", ".yy.....n.", ".yy...vv..", "......vv.."]})
