"""The two newest Faction Bosses of the Finale: the critic who has the last word and the machinist who works the flies."""

from drawing import Skin

from . import finale_critics as critics
from . import finale_understage as under
from .shape import Shape

ROBE = Skin("#16192e", "cloth")
ROBE_DEEP = Skin("#0d0f1f", "cloth")
SPINE = tuple(Skin(colour, "hide") for colour in ("#8a2f2a", "#2f5a46", "#2b3f8a", "#6b2f78", "#8a641c"))
GOLD = Skin("#e8b93a", "metal")
OVERALL = Skin("#26354f", "cloth")


def quill(part, name, at, turn, long):
    feather = part.part(name, at=at, turn=turn)
    feather.box((-0.5, 0, -0.5), (1, long, 1), critics.PAPER)
    feather.box((-2.5, long - 11, -0.5), (5, 12, 1), critics.FEATHER, art={"front": ["..k..", ".kk..", "..kk.", ".kk..", "..kk.", ".kk..", "..kk.", ".kk..", "..k.."]})
    feather.box((-0.5, -3, -0.5), (1, 3, 1), critics.BRASS)


finale_last_word = Shape("finale_last_word", critics.PALETTE, glow="eE")
books = (((-12, 10, -10), (24, 5, 20)), ((-11, 5, -11), (21, 5, 19)), ((-13, 0, -9), (25, 5, 20)))
body = finale_last_word.part("body", at=(0, 0, 0))
for n, (corner, size) in enumerate(books):
    body.box(corner, size, SPINE[n], art={"front": ["." * size[0], "..gg" + "." * (size[0] - 8) + "gg..", "..gg.....gggggg", "..gg", "." * size[0]]})
    body.box((corner[0] + 1, corner[1] + 1, corner[2] - 0.5), (size[0] - 2, size[1] - 2, 1), critics.PAPER, art={"front": ["kkkk.kk.kkkkk.kk.kk"]})
body.box((-10, 15, -8), (20, 16, 16), ROBE, art={"front": ["gg.....wwww.....gg..", "gg.....wwww.....gg..", "gg......ww......gg..", "gg......rr......gg..", "gg......rr......gg..", "gg.....rrrr.....gg..",
                                                        "gg.....rrrr.....gg..", "gg......rr......gg..", "gg..............gg..", "gg..............gg..", "gggggggggggggggggg.."]})
body.box((-13, 31, -9), (26, 9, 18), ROBE, art={"front": ["", "gggggggggg......gggggggggg", "", "", "..kk..................kk.."]})
body.box((-15, 39, -5), (30, 3, 12), ROBE_DEEP)
for n, (x, turn, long) in enumerate(((-12, 62, 26), (-9, 42, 32), (-4, 20, 36), (0, 0, 40), (4, -20, 36), (9, -42, 32), (12, -62, 26))):
    quill(body, f"fan_{n}", (x, 34, 8), (-8, 0, turn), long - 6)
head = body.part("head", at=(0, 42, -2))
head.box((-7, 0, -7), (14, 13, 13), critics.FLESH, art={"front": ["..............", "..............", "kkkkk....kkkkk", ".kkkkk..kkkkk.", "..............", "..eEk....kEe..", "..............", "..............",
                                                                  "....kkkkkk....", "..kk......kk..", "..............", "..............", ".............."],
                                                        "sides": ["pppppppppppppp", "ppppppppppppp", "......pppppppp", "........pppppp"], "back": ["pppppppppppppp"] * 7, "top": ["pppppppppppppp"] * 13})
head.box((-6, -3, -8), (12, 4, 2), Skin("#efe9d8", "wool"))
head.box((1, 3, -8.5), (6, 6, 1), GOLD, art={"front": ["gggggg", "g....g", "g....g", "g....g", "g....g", "gggggg"]})
head.box((6.5, -8, -8), (1, 11, 1), GOLD)
cap = head.part("cap", at=(0, 13, 0), turn=(-6, 0, 4))
cap.box((-6, 0, -6), (12, 4, 12), ROBE_DEEP)
cap.box((-10, 4, -10), (20, 2, 20), ROBE_DEEP, art={"top": ["g" * 20] + ["g" + "." * 18 + "g"] * 18 + ["g" * 20]})
cap.box((-1.5, 6, -1.5), (3, 2, 3), GOLD)
cap.box((9, -5, -0.5), (1, 10, 1), GOLD)
cap.box((8, -9, -1.5), (3, 4, 3), GOLD)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 17, 37, 0), turn=(-32, 0, sign * 9))
    arm.box((-4, -20, -4), (8, 23, 8), ROBE)
    arm.box((-6, -24, -6), (12, 7, 12), ROBE, art={"sides": ["", "", "", "", "", "gggggggggggg"]})
    arm.box((-3, -29, -3), (6, 6, 6), critics.FLESH)
    if sign < 0:
        pen = arm.part("pen", at=(0, -27, -1), turn=(112, 0, 0))
        pen.box((-2, -6, -2), (4, 22, 4), Skin("#9a1f2a", "metal", 0.6), art={"sides": ["gggg", "", "", "", "", "gggg"]})
        pen.box((-2.5, 16, -2.5), (5, 3, 5), GOLD)
        pen.box((-1.5, 19, -1.5), (3, 6, 3), critics.STEEL, art={"front": [".k.", ".k.", ".k."]})
        pen.box((-0.5, 25, -0.5), (1, 3, 1), critics.STEEL)
    else:
        verdict = arm.part("verdict", at=(0, -30, 0), turn=(30, 0, 0))
        verdict.box((-8, -12, -1), (16, 20, 2), critics.PAPER, art={"front": ["kkkkkkkkkkkkkkkk", "", "..r..........r..", "...r........r...", "....r......r....", ".....r....r.....", "......r..r......", ".......rr.......",
                                                                            "......r..r......", ".....r....r.....", "....r......r....", "...r........r...", "..r..........r..", "", "kkkk.kkkk.kkk..."]})

finale_grand_machinist = Shape("finale_grand_machinist", under.PALETTE, glow="eE")
for side, sign in (("right", -1), ("left", 1)):
    leg = finale_grand_machinist.part(side + "_leg", at=(sign * 7, 18, 0))
    leg.box((-4, -13, -4), (8, 14, 8), OVERALL)
    leg.box((-5.5, -18, -7), (11, 6, 13), under.IRON_DARK, art={"front": ["ggggggggggg"]})
body = finale_grand_machinist.part("body", at=(0, 18, 0), turn=(5, 0, 0))
body.box((-11, 0, -8), (22, 11, 15), OVERALL, art={"front": ["ssssssssssssssssssssss", "ssssssssssgggsssssssss"]})
body.box((-14, 11, -10), (28, 17, 19), under.SHIRT, art={"front": ["......gg............gg......", "......kk............kk......", "......kk............kk......", "......kk....rrrr....kk......", "......kk....rwwr....kk......",
                                                                  "......kk....rrrr....kk......", "......kk............kk......", "......kkkkkkkkkkkkkkkk......", "......kkkkkkkkkkkkkkkk......"]})
wheel = body.part("wheel", at=(0, 20, 12))
for turn in (0, 45, 90, 135):
    spoke = wheel.part(f"spoke_{turn}", turn=(0, 0, turn))
    spoke.box((-18, -1.5, -1), (36, 3, 2), under.PLANK)
    for sign in (-1, 1):
        spoke.box((sign * 16 - 7.5 * (sign > 0) - 0 * sign, -1.5, -1.5), (6, 3, 3), under.IRON)
wheel.box((-4, -4, -2), (8, 8, 4), under.BRASS)
for side, sign in (("right", -1), ("left", 1)):
    mast = body.part(side + "_mast", at=(sign * 11, 27, 6), turn=(0, 0, sign * -12))
    mast.box((-1.5, 0, -1.5), (3, 24, 3), under.PLANK_DARK)
    mast.box((-4, 22, -2), (8, 6, 4), under.IRON, art={"front": ["", "..gggg..", "..gkkg..", "..gggg.."]})
    mast.box((sign * 4 - 0.5, 3, -0.5), (1, 20, 1), under.ROPE)
    mast.box((sign * 4 - 3.5, -4, -3.5), (7, 8, 7), under.SACK, art={"front": ["", "SSSSSSS"]})
head = body.part("head", at=(0, 28, -3), turn=(-4, 0, 0))
head.box((-6, 0, -6), (12, 11, 12), under.FLESH, art={"front": ["", "", "kkkkk..kkkkk", ".eEe....eEe.", ".ekk....kke.", "", "nnnnnnnnnnnn", "nnnkkkkkknnn", "nnnnnnnnnnnn", "nnnnnnnnnnnn", "nnnnnnnnnnnn"], "sides": ["", "nnnnnn", "nnnnnn", "", "", "", "nnnnnnnnnnnn", "nnnnnnnnnnnn", "nnnnnnnnnnnn", "nnnnnnnnnnnn", "nnnnnnnnnnnn"]})
head.box((-5, -6, -7), (10, 7, 3), Skin("#4f341e", "wool", 1.3))
head.box((-7, 10, -7), (14, 5, 14), under.BRASS, art={"sides": ["", "", "", "nnnnnnnnnnnnnn", "nnnnnnnnnnnnnn"]})
head.box((-8.5, 9, -8.5), (17, 2, 17), under.BRASS)
head.box((-3, 12, -9), (6, 6, 3), under.IRON, art={"front": [".EEEE.", "EeeeeE", "EeeeeE", "EeeeeE", "EeeeeE", ".EEEE."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 18, 24, 0), turn=(-28, 0, sign * 10))
    arm.box((-4.5, -15, -4.5), (9, 19, 9), under.SHIRT)
    arm.box((-4, -26, -4), (8, 12, 8), under.FLESH)
    arm.box((-5, -25, -5), (10, 4, 10), under.PLANK_DARK)
    arm.box((-5.5, -33, -5.5), (11, 8, 11), under.FLESH)
    if sign < 0:
        lever = arm.part("lever", at=(0, -30, 0), turn=(80, 0, 0))
        lever.box((-2, -8, -2), (4, 32, 4), under.IRON)
        lever.box((-3.5, 24, -3.5), (7, 7, 7), Skin("#d8302b", "marble", 0.6))
        lever.box((-5, 2, -5), (10, 3, 10), under.BRASS)
    else:
        coil = arm.part("loop", at=(0, -34, 0))
        for corner, size in (((-8, -2, -2), (16, 3, 3)), ((-8, -17, -2), (16, 3, 3)), ((-10, -15, -2), (3, 14, 3)), ((7, -15, -2), (3, 14, 3)), ((-5, -5, -1), (10, 2, 2)), ((-5, -13, -1), (10, 2, 2))):
            coil.box(corner, size, under.ROPE)
