"""The Topiary: hedges clipped into hounds, knights and a lady with the shears. Deep green, with terracotta and steel."""

from drawing import Skin
from .shape import Shape

HEDGE = Skin("#3f7a35", "wool", 1.3)
HEDGE_DARK = Skin("#2a5527", "wool", 1.3)
HEDGE_PALE = Skin("#6fa84a", "wool")
TWIG = Skin("#6b4b30", "wood")
TERRACOTTA = Skin("#b8623c", "marble", 0.8)
STEEL = Skin("#cfd8dc", "metal")
BRASS = Skin("#d1a23c", "metal")
GOWN = Skin("#5a2f6b", "cloth")
GOWN_DARK = Skin("#3f2150", "cloth")
FACE = Skin("#e3c3a8")
HAIR = Skin("#cfc9c0", "wool")
STRAW = Skin("#d9b665", "wood")

PALETTE = {"k": "#10200e", "y": "#ffe06a", "Y": "#fff7c8", "r": "#e8486a", "R": "#f8a0b4", "w": "#ffffff", "b": "#8a641c", "B": "#d1a23c",
           "g": "#6fa84a", "G": "#2a5527", "s": "#8f9ca3", "t": "#b8623c", "p": "#5a2f6b"}

LEAVES = ["g...G..g..G.g...G.", "..G....G....g..g..", "....g.....G.......", ".G....g.g....G..g.", "g...G.......g.....", "...g...G..g....G.."]


def leaves(width, height, shift=0):
    return [(LEAVES[(y + shift) % len(LEAVES)] * 3)[shift:shift + width] for y in range(height)]


def clipped(part, corner, size, skin=HEDGE, shift=0):
    """A box of hedge, speckled on every side."""
    wide, tall, deep = size
    return part.box(corner, size, skin, art={"front": leaves(wide, tall, shift), "back": leaves(wide, tall, shift + 3),
                                              "left": leaves(deep, tall, shift + 1), "right": leaves(deep, tall, shift + 2),
                                              "top": leaves(wide, deep, shift + 4)})


box_hound = Shape("hothouse_box_hound", PALETTE, glow="yY")
body = box_hound.part("body", at=(0, 7, 0))
clipped(body, (-4.5, 0, -6), (9, 9, 9))
clipped(body, (-3.5, 1, 3), (7, 7, 4), HEDGE_DARK, 2)
collar = body.part("collar", at=(0, 4, -6))
collar.box((-4, -3, -1.5), (8, 8, 2), TERRACOTTA)
head = body.part("head", at=(0, 6, -7))
clipped(head, (-4, -2, -7), (8, 8, 7), HEDGE, 1)
head.box((-2.5, -2, -11), (5, 4, 4), HEDGE_PALE, art={"front": [".kkk.", "", "w.k.w", "wkkkw"]})
head.box((-3.5, 2, -7.5), (2, 2, 1), TWIG, art={"front": ["yY", "yy"]})
head.box((1.5, 2, -7.5), (2, 2, 1), TWIG, art={"front": ["Yy", "yy"]})
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 3, 6, -3), turn=(-8, 0, sign * 14))
    ear.box((-1.5, 0, -1), (3, 4, 2), HEDGE_DARK)
    ear.box((-0.5, 4, -0.5), (1, 2, 1), HEDGE_PALE)
    for place, z in (("front", -4), ("hind", 5)):
        leg = box_hound.part(f"{side}_{place}_leg", at=(sign * 3, 7, z))
        leg.box((-1, -5, -1), (2, 6, 2), TWIG)
        clipped(leg, (-2, -7, -2.5), (4, 3, 4), HEDGE, 3)
tail = body.part("tail", at=(0, 7, 6), turn=(-30, 0, 0))
tail.box((-0.5, 0, 0), (1, 6, 1), TWIG)
clipped(tail, (-2, 5, -1.5), (4, 4, 4), HEDGE_PALE)

hedge_knight = Shape("hothouse_hedge_knight", PALETTE, glow="yY")
body = hedge_knight.part("body", at=(0, 17, 0))
clipped(body, (-8, 0, -5), (16, 17, 10))
body.box((-8.5, 0, -5.5), (17, 3, 11), TWIG)
body.box((-2, 0, -6), (4, 3, 1), BRASS)
body.box((-4, 6, -5.6), (8, 8, 1), TERRACOTTA, art={"front": ["tttttttt", "t..gg..t", "t.gggg.t", "t..gg..t", "t..GG..t", "t..GG..t", "tttttttt"]})
for side, sign in (("right", -1), ("left", 1)):
    clipped(body, (sign * 8 - 4, 14, -4), (8, 7, 8), HEDGE_DARK, 2 + sign)
head = body.part("head", at=(0, 17, 0))
clipped(head, (-5, 0, -5), (10, 10, 10), HEDGE, 4)
head.box((-4, 4, -5.6), (8, 2, 1), TWIG, art={"front": ["kyykkyyk", "kkkkkkkk"]})
head.box((-0.5, 0, -5.8), (1, 10, 1), BRASS)
crest = head.part("crest", at=(0, 10, 0))
for n, size in enumerate((6, 5, 4, 3, 2)):
    crest.box((-size / 2, n * 2, -size / 2), (size, 2, size), HEDGE_PALE if n % 2 else HEDGE)
crest.box((-0.5, 10, -0.5), (1, 2, 1), BRASS)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 11, 16, 0), turn=(-14, 0, sign * 5))
    clipped(arm, (-2.5, -10, -3), (5, 10, 6), HEDGE_DARK, 1)
    arm.box((-2, -16, -2), (4, 6, 4), TWIG)
    arm.box((-3, -19, -3), (6, 4, 6), HEDGE)
    leg = hedge_knight.part(side + "_leg", at=(sign * 4, 17, 0))
    clipped(leg, (-3, -11, -3), (6, 12, 6), HEDGE_DARK, 5)
    leg.box((-4, -17, -5), (8, 7, 9), TERRACOTTA, art={"sides": ["ssssssss"]})
    if sign < 0:
        blade = arm.part("blade", at=(0, -17, -1), turn=(80, 0, 0))
        blade.box((-1, -3, -1), (2, 6, 2), TWIG)
        blade.box((-3, 3, -1), (6, 2, 2), BRASS)
        blade.box((-1.5, 5, -0.5), (3, 17, 1), STEEL, art={"front": [".w."] * 14})
        blade.box((-0.5, 22, -0.5), (1, 3, 1), STEEL)
    else:
        shield = arm.part("shield", at=(1, -13, -5), turn=(14, 0, 0))
        clipped(shield, (-6, -8, -2), (12, 16, 3), HEDGE, 3)
        shield.box((-7, 8, -2.5), (14, 2, 4), TERRACOTTA)
        shield.box((-2, -2, -3), (4, 4, 1), BRASS, art={"front": [".yy.", "yYYy", "yYYy", ".yy."]})

dame_secateur = Shape("hothouse_dame_secateur", PALETTE, glow="yY")
body = dame_secateur.part("body", at=(0, 16, 0))
body.box((-3.5, 0, -2.5), (7, 11, 5), GOWN, art={"front": ["..www..", "..wBw..", "...w...", "...B...", "...w...", "...B...", "", "", "BBBBBBB"]})
for n, (wide, deep, low) in enumerate(((10, 8, -5), (13, 11, -10), (16, 14, -16))):
    body.box((-wide / 2, low, -deep / 2), (wide, 5 if n < 2 else 6, deep), GOWN if n % 2 == 0 else GOWN_DARK,
             art={"sides": [""] * 4 + ["g.g.g.g.g.g.g.g.", ".r...r...r...r.."]})
head = body.part("head", at=(0, 11, 0))
head.box((-1.5, 0, -1.5), (3, 2, 3), FACE)
head.box((-3.5, 2, -3.5), (7, 8, 7), FACE, art={"front": ["", "", "BBB.BBB", "BkBBBkB", "BBB.BBB", "", "..rrr..", ""], "left": ["ssssss"], "right": ["ssssss"]})
head.box((-4, 6, 0), (8, 6, 5), HAIR)
head.box((-9, 10, -9), (18, 1, 18), STRAW, art={"top": ["b" * 18] + ["b................b"] * 16 + ["b" * 18]})
head.box((-4, 11, -4), (8, 4, 8), STRAW, art={"sides": ["", "", "pppppppp", "pppppppp"]})
for n, (x, z) in enumerate(((-5, -4), (5, -3), (3, 5), (-4, 5))):
    bloom = head.part(f"bloom_{n}", at=(x, 11, z), turn=(0, 45, 0))
    bloom.box((-2, 0, -2), (4, 3, 4), Skin("#e8486a" if n % 2 else "#f2d9e6", "cloth"), art={"top": ["", ".yy.", ".yy."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5, 10, 0), turn=(-28, 0, sign * 10))
    arm.box((-2, -4, -2), (4, 5, 4), GOWN_DARK)
    arm.box((-1, -12, -1), (2, 9, 2), FACE)
    arm.box((-1.5, -10, -1.5), (3, 4, 3), Skin("#e9e2cd", "cloth"))
    leg = dame_secateur.part(side + "_leg", at=(sign * 2, 16, 0))
    leg.box((-1.5, -16, -1.5), (3, 16, 3), GOWN_DARK)
    leg.box((-2, -16, -4), (4, 2, 6), TWIG)
    if sign < 0:
        shears = arm.part("shears", at=(0, -12, 0), turn=(64, 0, 0))
        for half, turn in (("right", -1), ("left", 1)):
            grip = shears.part(half + "_grip", turn=(0, 0, turn * 14))
            grip.box((-1 + turn, -6, -1), (2, 8, 2), Skin("#b8352e", "metal", 0.8))
            blade = shears.part(half + "_blade", turn=(0, 0, turn * -14))
            blade.box((-1.5 + turn * 0.5, 2, -0.5), (3, 9, 1), STEEL, art={"front": ["w.", "w."] * 4})
            blade.box((-0.5 + turn * 0.5, 11, -0.5), (1, 3, 1), STEEL)
        shears.box((-1.5, 0.5, -1.5), (3, 3, 3), BRASS)
