"""The Cleaning Staff: brooms that hop, a brass polisher and a keeper of linen, still on shift in the marble halls."""

from drawing import Skin

from .shape import Shape

STRAW = Skin("#d8b154", "wool")
WOOD = Skin("#8a6238", "wood")
RED = Skin("#b3342e", "cloth")
BRASS = Skin("#c9962e", "metal")
STEEL = Skin("#8b8f99", "metal")
DARK = Skin("#33303a", "metal")
BRISTLE = Skin("#cfc4a0", "wool")
LINEN = Skin("#e9e6dc", "cloth")
SHADOW = Skin("#b8b6c8", "cloth")
BLUE = Skin("#5f8fc0", "cloth")
SKIN = Skin("#d9b79a")

PALETTE = {"k": "#1c1420", "w": "#fff6dc", "y": "#ffd83a", "s": "#8a6a22", "r": "#8c2a2a", "b": "#4d7fb8", "g": "#c9c6d8",
           "c": "#8fe8ff", "o": "#7a4a20", "p": "#e79aa0"}


def straw_rows(width, high):
    return ["".join("s" if (x + y // 3) % 3 == 0 else "." for x in range(width)) for y in range(high)]


broom_sprite = Shape("broom_sprite", PALETTE, glow="c")
for side, x in (("right", -2), ("left", 2)):
    leg = broom_sprite.part(side + "_leg", at=(x, 4, 0))
    leg.box((-0.5, -4, -0.5), (1, 4, 1), WOOD)
    leg.box((-1.5, -4, -2.5), (3, 1, 3), RED)
body = broom_sprite.part("body", at=(0, 4, 0))
body.box((-5, 0, -3), (10, 4, 6), STRAW, art={"sides": straw_rows(10, 4)})
body.box((-4, 4, -2.5), (8, 3, 5), STRAW, art={"sides": straw_rows(8, 3)})
body.box((-3.5, 6, -2.5), (7, 2, 5), RED, inflate=0.2)
body.box((-1, 8, -1), (2, 4, 2), WOOD)
head = body.part("head", at=(0, 12, 0))
head.box((-3.5, 0, -3), (7, 6, 6), WOOD, art={"front": [".......", ".cc.cc.", ".ck.kc.", ".......", "..kkk..", "......."]})
head.box((-1.5, 6, -1), (3, 2, 3), STRAW)
head.box((-2.5, 7, -1.5), (1, 3, 1), STRAW)
head.box((1.5, 7, 0.5), (1, 3, 1), STRAW)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 1.5, 11, 0), turn=(-25, 0, sign * -38))
    arm.box((-0.5, -7, -0.5), (1, 7, 1), WOOD)
    arm.box((-1.5, -9, -1), (3, 2, 2), STRAW)

floor_polisher = Shape("floor_polisher", PALETTE, glow="y")
for side, sign in (("right", -1), ("left", 1)):
    leg = floor_polisher.part(side + "_leg", at=(sign * 5, 10, 0))
    leg.box((-2.5, -7, -2.5), (5, 8, 5), STEEL)
    leg.box((-5, -9, -5), (10, 2, 10), BRASS)
    leg.box((-4, -10, -4), (8, 1, 8), BRISTLE, art={"sides": ["s.s.s.s."]})
body = floor_polisher.part("body", at=(0, 10, 0), turn=(6, 0, 0))
body.box((-6, 0, -5), (12, 4, 10), DARK)
body.box((-8, 4, -6), (16, 13, 12), BRASS, art={
    "front": ["w..............w", "................", "....kkkkkkkk....", "...kyyyyyyyyk...", "...kyy.yy.yyk...",
              "...kyyyyyyyyk...", "....kkkkkkkk....", "................", "..s..s....s..s..", "................",
              "................", "................", "w..............w"],
    "back": ["", "..kkkkkkkkkkkk..", "", "..kkkkkkkkkkkk..", "", "..kkkkkkkkkkkk.."]})
body.box((-9, 9, -6.5), (18, 2, 13), STEEL)
head = body.part("head", at=(0, 17, -2), turn=(-6, 0, 0))
head.box((-4, 0, -4), (8, 8, 8), STEEL, art={"front": ["", ".kkkkkk.", ".kyyyyk.", ".kyy.yk.", ".kkkkkk.", "", ".s.s.s.."]})
head.box((-4.5, 8, -4.5), (9, 2, 9), BRASS)
head.box((-1.5, 10, -1.5), (3, 2, 3), RED)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 10, 14, 0), turn=(-30, 0, sign * -10))
    arm.box((-2, -10, -2), (4, 12, 4), STEEL, art={"sides": ["", "", "", "kkkk", "", "kkkk"]})
    arm.box((-2.5, -12, -2.5), (5, 3, 5), BRASS)
    brush = arm.part(side + "_brush", at=(0, -12, -1), turn=(30, 0, sign * 10))
    brush.box((-5, -2, -5), (10, 2, 10), BRASS, art={"top": ["", "..ssssss..", ".s......s.", ".s..ss..s.", ".s.s..s.s.",
                                                          ".s.s..s.s.", ".s..ss..s.", ".s......s.", "..ssssss.."]})
    brush.box((-4.5, -5, -4.5), (9, 3, 9), BRISTLE, art={"sides": ["", "s.s.s.s.s", "s.s.s.s.s"]})

linen_keeper = Shape("linen_keeper", PALETTE, glow="c")
for side, x in (("right", -2.5), ("left", 2.5)):
    leg = linen_keeper.part(side + "_leg", at=(x, 7, 0))
    leg.box((-1.5, -7, -1.5), (3, 7, 3), SHADOW)
    leg.box((-2, -7, -3), (4, 2, 5), BLUE)
body = linen_keeper.part("body", at=(0, 7, 0), turn=(5, 0, 0))
body.box((-6, -3, -4.5), (12, 7, 9), LINEN, art={"sides": ["", "", "", "", "bbbbbbbbbbbb", "", "bbbbbbbbbbbb"]})
body.box((-5, 4, -4), (10, 8, 8), LINEN, art={"front": [".g....g...", ".g....g...", "..g..g....", "..g..g....", "...gg.....", "...gg.....", "...g......", "...g......"]})
body.box((-4, 12, -3.5), (8, 7, 7), LINEN, art={"front": ["..g..g..", "..g..g..", "...gg...", "...gg...", "...g....", "...g....", "...g...."]})
body.box((-5.5, 17, -4), (11, 3, 8), SHADOW)
head = body.part("head", at=(0, 20, -0.5), turn=(-5, 0, 0))
head.box((-3.5, 0, -3.5), (7, 7, 7), SKIN, art={"front": [".......", ".......", ".kk.kk.", ".ck.kc.", "..ppp..", "..kkk..", "......."]})
head.box((-4, 5, -4), (8, 3, 8), LINEN, inflate=0.2)
for level, (width, skin) in enumerate(((9, LINEN), (8, BLUE), (7, LINEN), (6, SHADOW))):
    head.box((-width / 2, 8 + level * 2, -3 + (level % 2) * 0.5), (width, 2, 6), skin)
drape = body.part("tail", at=(0, 16, 4), turn=(14, 0, 0))
drape.box((-6, -22, 0), (12, 22, 1), LINEN, art={"back": [""] * 16 + ["bbbbbbbbbbbb", "", "bbbbbbbbbbbb"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 6, 17, 0), turn=(-45, 0, sign * -5))
    arm.box((-2, -9, -2), (4, 10, 4), LINEN, art={"sides": ["", "", "", "", "", "", "", "bbbb"]})
    arm.box((-1, -14, -1), (2, 5, 2), SKIN)
    arm.box((-2.5, -16, -3), (5, 2, 6), BLUE if sign < 0 else SHADOW)
    arm.box((-2.5, -18, -3), (5, 2, 6), LINEN)
