"""The Critics: they have seen every season and liked none of them. Ink, tweed, newsprint and very sharp nibs."""

from drawing import Skin

from .shape import Shape

INK = Skin("#1c2440", "cloth")
INK_DEEP = Skin("#10162b", "cloth")
TWEED = Skin("#6b5a44", "wool", 1.3)
TWEED_DARK = Skin("#45392c", "wool", 1.2)
PAPER = Skin("#efe9d8", "plain")
LEATHER = Skin("#8a2f2a", "hide")
LEATHER_GREEN = Skin("#2f5a46", "hide")
BRASS = Skin("#d6a93f", "metal")
STEEL = Skin("#c7ced8", "metal")
FLESH = Skin("#d9b99a")
BLUSH = Skin("#b5406e", "cloth")
FEATHER = Skin("#f6f1e3", "wool")
PLUM = Skin("#6b2f78", "cloth")

PALETTE = {"k": "#14101a", "w": "#fffdf2", "p": "#efe9d8", "g": "#ffd76a", "G": "#a87420", "r": "#d42a44", "R": "#7d1024", "b": "#2b3f8a", "B": "#5a78d8",
           "e": "#ff5b3d", "E": "#ffd9a0", "n": "#8f887a"}


def print_rows(width, height, shift=0):
    """Columns of newsprint: short black lines with gaps."""
    line = "kk.kkkk.k.kkk..kk.k.kkkk.kk.k.kkk."
    return [line[(y * 3 + shift) % 9:][:width] if y % 2 else "" for y in range(height)]


finale_poison_pen = Shape("finale_poison_pen", PALETTE, glow="eE")
for side, sign in (("right", -1), ("left", 1)):
    leg = finale_poison_pen.part(side + "_leg", at=(sign * 2, 9, 0))
    leg.box((-1, -9, -1), (2, 9, 2), INK_DEEP)
    leg.box((-1.5, -9, -3), (3, 2, 5), INK)
body = finale_poison_pen.part("body", at=(0, 9, 0), turn=(8, 0, 0))
body.box((-3, 0, -3), (6, 12, 6), INK, art={"front": ["gggggg", "......", "......", "......", "......", "......", "......", "......", "......", "gggggg", "", "gggggg"],
                                            "back": ["gggggg"], "sides": ["gggggg"] + [""] * 8 + ["gggggg", "", "gggggg"]})
clip = body.part("clip", at=(2, 12, -3.5))
clip.box((-0.5, -9, -1), (1, 9, 1), BRASS)
head = body.part("head", at=(0, 12, 0))
head.box((-3.5, 0, -3.5), (7, 6, 7), STEEL, art={"front": [".......", "eE...Ee", "kk...kk", "...k...", "...k...", "..kkk.."]})
for y, wide in ((6, 6), (8, 4), (10, 2)):
    head.box((-wide / 2, y, -1.5), (wide, 2, 3), BRASS, art={"front": ["." * (wide // 2 - 1) + "kk"] * 2})
head.box((-0.5, 12, -0.5), (1, 3, 1), INK_DEEP)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 4, 10, 0), turn=(-20, 0, sign * 14))
    arm.box((-1, -7, -1), (2, 8, 2), INK)
    arm.box((-1.5, -9, -1.5), (3, 3, 3), FLESH)
    if sign < 0:
        quill = arm.part("quill", at=(0, -8, -1), turn=(100, 0, 0))
        quill.box((-0.5, -2, -0.5), (1, 13, 1), PAPER)
        quill.box((-2, 6, -0.5), (4, 9, 1), FEATHER, art={"front": ["..k.", ".kk.", "..kk", ".kk.", "..kk", ".kk.", "..k."]})

finale_heavy_reviewer = Shape("finale_heavy_reviewer", PALETTE, glow="eE")
for side, sign in (("right", -1), ("left", 1)):
    leg = finale_heavy_reviewer.part(side + "_leg", at=(sign * 4.5, 10, 0))
    leg.box((-3, -10, -3), (6, 10, 6), TWEED_DARK)
    leg.box((-3.5, -10, -5), (7, 4, 8), INK_DEEP)
body = finale_heavy_reviewer.part("body", at=(0, 10, 0), turn=(5, 0, 0))
body.box((-9, 0, -7), (18, 14, 14), TWEED, art={"front": ["......wwwwww......", ".......wwww.......", "........rr........", "........rr........", "........rr........", ".......rrrr.......",
                                                          "........rr........", "..g...............", "..g...............", "..g...............", "...ggggg..........", "", "..kkkk......kkkk..", ""]})
body.box((-8, 14, -5), (16, 6, 10), TWEED, art={"front": ["kk....wwww....kk", ".kk...wrrw...kk.", "..kk..wrrw..kk..", "...kkkwrrwkkk...", ".....kwrrwk.....", "......wrrw......"]})
head = body.part("head", at=(0, 20, -1))
head.box((-4.5, 0, -4.5), (9, 8, 9), FLESH, art={"front": [".........", "kkkk.kkkk", ".........", ".ek...ke.", ".........", "...kkk...", "..k...k..", "........."],
                                                  "sides": ["nnnnnnnnn", "nn..nnnnn", "....nnnnn"], "back": ["nnnnnnnnn"] * 4})
head.box((0.5, 2, -5.5), (4, 4, 1), BRASS, art={"front": ["gggg", "g..g", "g..g", "gggg"]})
head.box((-4, 0, -5.3), (8, 2, 1), Skin("#8f887a", "wool"))
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 11.5, 17, 0), turn=(-42, 0, sign * 5))
    arm.box((-3, -11, -3), (6, 14, 6), TWEED)
    arm.box((-2.5, -15, -2.5), (5, 4, 5), FLESH)
    tome = arm.part("tome_" + side, at=(-sign * 1, -16, -2), turn=(62, 0, sign * -4))
    cover = LEATHER if sign < 0 else LEATHER_GREEN
    tome.box((-6, -2, -8), (12, 3, 14), cover, art={"top": ["............", ".gggggggggg.", ".g........g.", ".g..gggg..g.", ".g...gg...g.", ".g...gg...g.", ".g........g.", ".gggggggggg."]})
    tome.box((-5.5, -1.5, -7.5), (11, 2, 14), PAPER, art={"front": ["kkkkkkkkkkk"]}, inflate=0.2)

finale_gossip_columnist = Shape("finale_gossip_columnist", PALETTE, glow="eE")
for side, sign in (("right", -1), ("left", 1)):
    leg = finale_gossip_columnist.part(side + "_leg", at=(sign * 2, 14, 0))
    leg.box((-1, -14, -1), (2, 14, 2), INK_DEEP)
    leg.box((-1.5, -14, -3), (3, 2, 5), BLUSH)
body = finale_gossip_columnist.part("body", at=(0, 14, 0))
body.box((-6, -9, -5), (12, 10, 10), PLUM, art={"sides": [""] * 7 + ["pppppppppppp", "p.pp.pp.pp.p"]})
body.box((-3.5, 0, -2.5), (7, 11, 5), PLUM, art={"front": ["..ppp..", "..ppp..", "...p...", "...g...", "", "...g..."]})
for n in range(9):
    boa = body.part(f"boa_{n}", at=(-6 + n * 1.5, 10 - abs(n - 4) // 2 * 2, -3 + abs(n - 4) * 0.7), turn=(0, n * 17, n * 23))
    boa.box((-1.5, -1.5, -1.5), (3, 3, 3), Skin("#e86a9a" if n % 2 else "#f4a6c4", "wool", 1.3))
head = body.part("head", at=(0, 11, 0), turn=(0, 0, 8))
head.box((-3.5, 0, -3.5), (7, 8, 7), FLESH, art={"front": [".......", "kkk.kkk", "kekkkek", "kkk.kkk", ".......", ".rrrrr.", "..rrr..", "......."], "sides": ["", "kkkk"]})
head.box((-4, 7, -4), (8, 3, 8), PLUM)
brim = head.part("brim", at=(0, 8, 0), turn=(-8, 0, -10))
brim.box((-8, 0, -8), (16, 1, 16), INK, art={"top": ["g" * 16] + ["g..............g"] * 14 + ["g" * 16]})
brim.box((2, 1, 1), (2, 9, 4), FEATHER)
sheet = brim.part("scoop", at=(-4, 1, -2), turn=(0, 25, -18))
sheet.box((-3, 0, -0.5), (6, 6, 1), PAPER, art={"front": ["kkkkkk", "", *print_rows(6, 4)]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5, 9, 0), turn=(-70 if sign < 0 else -35, 0, sign * (-8 if sign < 0 else 24)))
    arm.box((-1, -8, -1), (2, 9, 2), PLUM)
    arm.box((-1.5, -10, -1.5), (3, 3, 3), FLESH)
    if sign > 0:
        paper = arm.part("paper", at=(0, -10, 0), turn=(65, 0, 0))
        paper.box((-6, -2, -1), (12, 10, 1), PAPER, art={"front": ["kkkkkkkkkkkk", "", "kkkkk.kkkkk.", "", "kkkkk.kkkkk.", "rrrr..kkkkk.", "rrrr........", "kkkkk.kkkkk."], "back": print_rows(12, 10, 2)})
    else:
        pencil = arm.part("pencil", at=(0, -10, -1), turn=(110, 0, 0))
        pencil.box((-0.5, -1, -0.5), (1, 8, 1), Skin("#e8c23a", "wood"))
        pencil.box((-0.5, 7, -0.5), (1, 1, 1), INK_DEEP)
