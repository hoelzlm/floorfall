"""The Understage: the crew under the trapdoors. Black cloth, rope, sandbags and iron counterweights."""

from drawing import Skin

from .shape import Shape

CREW = Skin("#22202a", "cloth")
SHIRT = Skin("#3a3846", "cloth")
SACK = Skin("#b99a63", "wool", 1.2)
SACK_DARK = Skin("#8a6f43", "wool", 1.2)
ROPE = Skin("#d8b878", "wool", 1.4)
IRON = Skin("#59616d", "metal")
IRON_DARK = Skin("#373d47", "metal")
PLANK = Skin("#7a5230", "wood")
PLANK_DARK = Skin("#4f341e", "wood")
IMP = Skin("#5d8a6a", "hide")
BRASS = Skin("#d6a93f", "metal")
FLESH = Skin("#c99a7a", "hide")
RED = Skin("#b02a2e", "cloth")

PALETTE = {"k": "#15121a", "w": "#fffdf2", "g": "#ffd76a", "G": "#a87420", "r": "#d8302b", "n": "#4f341e", "o": "#ff8a1e", "e": "#ffe14d", "E": "#ffffff", "s": "#b99a63", "S": "#7a5f37"}

finale_hatch_imp = Shape("finale_hatch_imp", PALETTE, glow="eE")
for side, sign in (("right", -1), ("left", 1)):
    leg = finale_hatch_imp.part(side + "_leg", at=(sign * 2.5, 5, 0))
    leg.box((-1.5, -5, -1.5), (3, 5, 3), IMP)
    leg.box((-2, -5, -3.5), (4, 2, 5), CREW)
body = finale_hatch_imp.part("body", at=(0, 5, 0), turn=(14, 0, 0))
body.box((-4, 0, -3), (8, 7, 6), CREW, art={"front": ["ss....ss", ".ss..ss.", "..ssss..", "...ss..."]})
head = body.part("head", at=(0, 7, -1), turn=(-12, 0, 0))
head.box((-4, 0, -4), (8, 6, 7), IMP, art={"front": ["........", ".eE..Ee.", ".ek..ke.", "........", "kwkwkwkw", "kkkkkkkk"]})
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 4, 3, 0), turn=(0, 0, sign * -28))
    ear.box((0 if sign > 0 else -5, -1, -0.5), (5, 2, 1), IMP)
lid = head.part("lid", at=(0, 6, 3), turn=(-24, 0, 0))
lid.box((-6, 0, -11), (12, 2, 11), PLANK, art={"top": ["nnnnnnnnnnnn", "", "", "nnnnnnnnnnnn", "", "", "nnnnnnnnnnnn", "", "", "....gggg....", ""], "sides": ["", "nnnnnnnnnnnn"]})
for sign in (-1, 1):
    lid.box((sign * 4 - 1, -0.2, -4), (2, 3, 4), IRON_DARK)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5, 6, 0), turn=(-48, 0, sign * 12))
    arm.box((-1, -7, -1), (2, 8, 2), IMP)
    arm.box((-2, -9, -2), (4, 3, 4), IMP, art={"front": ["", "w.w."]})

finale_counterweight = Shape("finale_counterweight", PALETTE, glow="eE")
for side, sign in (("right", -1), ("left", 1)):
    leg = finale_counterweight.part(side + "_leg", at=(sign * 4.5, 11, 0))
    leg.box((-2.5, -11, -2.5), (5, 11, 5), CREW)
    leg.box((-3.5, -11, -4.5), (7, 4, 8), IRON_DARK)
body = finale_counterweight.part("body", at=(0, 11, 0), turn=(6, 0, 0))
body.box((-8, 0, -7), (16, 13, 14), SACK, art={"front": ["", "SSSSSSSSSSSSSSSS", "", "", ".....kkkkkk.....", ".....k....k.....", ".....k.kk.k.....", ".....k..k.k.....", ".....k..k.k.....", ".....kkkkkk....."], "sides": ["", "SSSSSSSSSSSSSS"]})
body.box((-6, 13, -5), (12, 4, 10), SACK_DARK)
body.box((-7, 14, -6), (14, 2, 12), ROPE)
head = body.part("head", at=(0, 17, -1))
head.box((-4, 0, -4), (8, 7, 8), SACK, art={"front": ["", ".kk..kk.", ".eE..Ee.", "", "..SSSS..", ".kSkSkS.", ""]})
head.box((-2, 7, -2), (4, 2, 4), ROPE)
head.box((-0.5, 9, -0.5), (1, 6, 1), ROPE)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 11, 13, 0), turn=(-18, 0, sign * 7))
    arm.box((-2, -12, -2), (4, 14, 4), ROPE)
    weight = arm.part("weight_" + side, at=(0, -13, 0))
    weight.box((-4, -7, -4), (8, 8, 8), IRON, art={"front": ["kkkkkkkk", "", "..gggg..", "..g..g..", "..gggg..", "", "", "kkkkkkkk"]})
    weight.box((-5, -6, -5), (10, 2, 10), IRON_DARK)
    weight.box((-5, -2, -5), (10, 2, 10), IRON_DARK)

finale_rope_master = Shape("finale_rope_master", PALETTE, glow="eE")
for side, sign in (("right", -1), ("left", 1)):
    leg = finale_rope_master.part(side + "_leg", at=(sign * 2.5, 15, 0))
    leg.box((-1.5, -15, -1.5), (3, 15, 3), CREW)
    leg.box((-2, -15, -3.5), (4, 3, 6), PLANK_DARK)
body = finale_rope_master.part("body", at=(0, 15, 0), turn=(4, 0, 0))
body.box((-5, 0, -3), (10, 13, 6), SHIRT, art={"front": ["ss........", ".ss.......", "..ss......", "...ss.....", "....ss....", ".....ss...", "......ss..", ".......ss.", "........ss", "", "nnnnnnnnnn", "....gg....", ""]})
for n, y in enumerate((8, 6, 4)):
    body.box((-7, y + 4, -4), (14, 1, 8), ROPE, inflate=0.2 - n * 0.1)
head = body.part("head", at=(0, 13, 0))
head.box((-3.5, 0, -3.5), (7, 7, 7), FLESH, art={"front": ["", "kkk.kkk", ".ek.ke.", "", ".kkkkk.", "nnnnnnn", "nnnnnnn"]})
head.box((-4, 5, -4), (8, 4, 8), RED, art={"sides": ["", "", "", "wwwwwwww"]})
head.box((-5, 0, -1), (1, 4, 3), BRASS)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 6.5, 11, 0), turn=(-58 if sign < 0 else -12, 0, sign * 12))
    arm.box((-1.5, -10, -1.5), (3, 11, 3), SHIRT)
    arm.box((-2, -13, -2), (4, 3, 4), FLESH)
    if sign < 0:
        noose = arm.part("noose", at=(0, -13, 0), turn=(50, 0, 0))
        noose.box((-0.5, -10, -0.5), (1, 11, 1), ROPE)
        for corner, size in (((-4, -11, -0.5), (8, 1, 1)), ((-4, -18, -0.5), (8, 1, 1)), ((-5, -17, -0.5), (1, 6, 1)), ((4, -17, -0.5), (1, 6, 1))):
            noose.box(corner, size, ROPE)
    else:
        sack = arm.part("sack", at=(0, -13, 0))
        sack.box((-0.5, -5, -0.5), (1, 5, 1), ROPE)
        sack.box((-3.5, -12, -3.5), (7, 7, 7), SACK, art={"front": ["", "SSSSSSS"]})
