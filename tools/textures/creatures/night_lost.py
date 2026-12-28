"""The Lost Property: whatever was left on a seat a hundred years ago and has since learnt to walk, fly and tell fortunes."""

from drawing import Skin

from .shape import Shape

PLUM = Skin("#5a2f63", "cloth")
DUSK = Skin("#3a2746", "wool")
TEAL = Skin("#2a6d73", "cloth")
BRASS = Skin("#d9a93f", "metal")
WOOD = Skin("#6b4326", "wood")
LEATHER = Skin("#8a4a24", "hide", 0.8)
DARKLEATHER = Skin("#63311a", "hide", 0.8)
PAPER = Skin("#efe2b8", "plain")
SKIN = Skin("#c9b7a0", "hide", 0.8)
VEIL = Skin("#7a5a8c", "wool")
GLASS = Skin("#7fd6e8", "plain")

PALETTE = {"k": "#181022", "w": "#fbf6e0", "e": "#ffd83a", "E": "#fff6b0", "g": "#f0c95c", "G": "#94701f", "r": "#d6432f",
           "b": "#3c7bff", "v": "#c05af0", "y": "#ffd23c", "p": "#e79aa0", "n": "#3b2519", "c": "#bff0ff"}


def stripes(width, high, every=4, key="g"):
    return ["".join(key if x % every == 0 else "." for x in range(width)) for _ in range(high)]


night_umbrella_bat = Shape("night_umbrella_bat", PALETTE, glow="eE")
body = night_umbrella_bat.part("body", at=(0, 9, 0))
body.box((-2.5, -1, -2), (5, 7, 4), DUSK)
crook = body.part("tail", at=(0, -1, 1), turn=(8, 0, 0))
crook.box((-0.5, -7, -0.5), (1, 8, 1), WOOD)
crook.box((-0.5, -8, -3.5), (1, 1, 4), WOOD)
crook.box((-0.5, -7, -3.5), (1, 2, 1), BRASS)
head = body.part("head", at=(0, 6, -1))
head.box((-3.5, 0, -3), (7, 6, 6), DUSK, art={"front": ["", ".ee.ee.", ".ek.ke.", "", ".wkkkw.", "..w.w.."]})
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 2.5, 5, 0), turn=(0, 0, sign * -22))
    ear.box((-1.5, 0, -0.5), (3, 5, 1), DUSK, art={"front": ["...", ".p.", ".p.", ".p.", ".p."]})
ferrule = head.part("cap", at=(0, 6, 0))
ferrule.box((-0.5, 0, -0.5), (1, 4, 1), BRASS)
for side, sign in (("right", -1), ("left", 1)):
    wing = body.part(side + "_wing", at=(sign * 2.5, 5, 0), turn=(0, 0, sign * 12))
    low = 0 if sign > 0 else -1
    wing.box((0 if sign > 0 else -13, -0.5, -0.5), (13, 1, 1), BRASS)
    for n, (start, high) in enumerate(((0, 8), (4, 10), (9, 7))):
        x = start if sign > 0 else -start - 5
        skin = PLUM if n % 2 == 0 else TEAL
        art = ["." * 5] * (high - 2) + ["g...g", ".ggg."]
        wing.box((x, -high, -0.4 + 0.05 * n), (5, high, 1), skin, art={"front": art, "back": art})
        wing.box((x + (4 if sign > 0 else 0), -high - 2, -0.4), (1, 2, 1), BRASS)

night_suitcase_ogre = Shape("night_suitcase_ogre", PALETTE, glow="eE")
for side, sign in (("right", -1), ("left", 1)):
    leg = night_suitcase_ogre.part(side + "_leg", at=(sign * 6, 9, 0))
    leg.box((-3, -7, -3), (6, 9, 6), DARKLEATHER)
    leg.box((-4, -9, -5), (8, 3, 9), Skin("#1c1a1c", "plain"))
body = night_suitcase_ogre.part("body", at=(0, 9, 0), turn=(4, 0, 0))
body.box((-11, 0, -6), (22, 20, 12), LEATHER, art={"front": [
    "gg..................gg", "g....................g", "", "..bbbbbb..............", "..bwwwwb......vvvvv...", "..bbbbbb......vwwwv...",
    "..............vvvvv...", "nnnnnnnnnnnnnnnnnnnnnn", "gggggggggggggggggggggg", "nnnnnnnnnnnnnnnnnnnnnn", "", ".......yyyyy..........",
    ".......ykkky....rrrr..", ".......yyyyy....rwwr..", "................rrrr..", "", "", "", "g....................g", "gg..................gg"],
    "back": ["", "", "", "....rrrrrr............", "....rwwwwr............", "....rrrrrr............", "", "nnnnnnnnnnnnnnnnnnnnnn",
             "gggggggggggggggggggggg", "nnnnnnnnnnnnnnnnnnnnnn"]})
body.box((-12, 19, -7), (24, 3, 14), DARKLEATHER)
for x in (-12, 9):
    body.box((x, -1, -6.5), (3, 3, 13), BRASS)
handle = body.part("handle", at=(0, 22, 0))
for x in (-5, 3):
    handle.box((x, 0, -1), (2, 4, 2), WOOD)
handle.box((-5, 4, -1.5), (10, 2, 3), WOOD)
head = body.part("head", at=(0, 16, -7))
head.box((-5, 0, -5), (10, 8, 5), SKIN, art={"front": ["", "kkkk..kkkk", ".ek....ke.", "", "....pp....", ".kkkkkkkk.", ".kwkwkwkw.", "..k....k.."]})
tagged = head.part("ticket", at=(5, 4, -5), turn=(0, 0, 18))
tagged.box((0, -6, -0.5), (4, 6, 1), PAPER, art={"front": ["kk..", ".nn.", "", "nnnn", "", "rrr."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 13, 17, 0), turn=(-10, 0, sign * -8))
    arm.box((-3, -14, -3), (6, 16, 6), DARKLEATHER, art={"sides": ["", "", "", "gggggg", "", "", "nnnnnn"]})
    case = arm.part(side + "_case", at=(0, -15, 0))
    case.box((-1, 0, -2), (2, 2, 4), WOOD)
    skin = Skin("#2a6d73", "hide", 0.7) if sign < 0 else Skin("#7a2f36", "hide", 0.7)
    case.box((-3.5, -10, -6), (7, 10, 12), skin, art={"left": ["g..........g", "", "....gggg....", "....gwwg....", "....gggg...."],
                                                      "right": ["g..........g", "", "....gggg....", "....gwwg....", "....gggg...."]})

night_claims_medium = Shape("night_claims_medium", PALETTE, glow="eEcv")
body = night_claims_medium.part("body", at=(0, 16, 0), turn=(4, 0, 0))
body.box((-3.5, 0, -2.5), (7, 13, 5), PLUM, art={"front": ["gg...gg", ".g.w.g.", "..gwg..", "..wgw..", "...g...", "..g.g..", "...g...", "", "ggggggg"]})
skirt = body.part("skirt", at=(0, 0, 0), turn=(-4, 0, 0))
skirt.box((-4.5, -9, -3.5), (9, 10, 7), PLUM, art={"sides": [""] * 7 + ["g.g.g.g.g"]})
skirt.box((-5.5, -16, -4.5), (11, 7, 9), DUSK, art={"front": ["", "..y...v....", "", ".v...y...b.", "", "b.g.g.g.g.g", ".g.g.g.g.g."]})
body.box((-5, 11, -3), (10, 3, 6), VEIL)
head = body.part("head", at=(0, 14, 0))
head.box((-3, 0, -3), (6, 7, 6), SKIN, art={"front": ["", "", "kk..kk", ".e..e.", "..pp..", ".kkkk.", ""]})
head.box((-3.5, 5, -3.5), (7, 3, 7), VEIL, art={"front": ["ggggggg", "g.g.g.g"]})
head.box((-4, -6, 1), (8, 12, 3), VEIL)
hat = head.part("hat", at=(0, 8, 0), turn=(-8, 0, 6))
hat.box((-4.5, 0, -4.5), (9, 2, 9), PLUM)
hat.box((-2.5, 2, -2.5), (5, 4, 5), PLUM, art={"sides": ["ggggg"]})
hat.box((-1.5, 6, -1.5), (3, 4, 3), PLUM)
hat.box((-0.5, 10, -0.5), (1, 3, 1), BRASS)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 4.5, 12, 0), turn=(-40, 0, sign * -8))
    arm.box((-1.5, -9, -1.5), (3, 10, 3), PLUM, art={"sides": ["", "", "", "", "", "", "", "ggg"]})
    arm.box((-1, -13, -1), (2, 4, 2), SKIN)
globe = body.part("globe", at=(0, 6, -10))
globe.box((-3.5, -3, -3.5), (7, 2, 7), WOOD)
globe.box((-3, -1, -3), (6, 6, 6), GLASS, art={"sides": ["cccccc", "c....c", "c.ww.c", "c.ww.c", "c....c", "cccccc"], "top": ["cccccc", "c....c", "c.ww.c", "c.ww.c", "c....c", "cccccc"]})
tags = body.part("orbit", at=(0, 20, 0))
for n, key in enumerate(("y", "b", "v", "w")):
    one = tags.part(f"tag_{n}", turn=(0, 90 * n, 0))
    one.box((-2, -3, -10), (4, 5, 1), PAPER, art={"front": [".kk.", key * 4, key * 4, ".nn.", ""], "back": [".kk.", key * 4, key * 4, "", ""]})
