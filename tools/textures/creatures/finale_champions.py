"""The Old Champions: they won earlier seasons and never left the building. The last of them has never lost."""

from drawing import Skin

from .shape import Shape

TAN = Skin("#c98f64", "hide")
BLUEISH = Skin("#6f9bb0", "hide")
PLUM = Skin("#8a6a9c", "hide")
RED = Skin("#d8302b", "cloth")
WHITE = Skin("#f2efe6", "cloth")
NAVY = Skin("#253a6b", "cloth")
GOLD = Skin("#efbe45", "metal")
STEEL = Skin("#aeb8c4", "metal")
DARK = Skin("#4a5260", "metal")
LEATHER = Skin("#7a4a2a", "hide")
GREEN = Skin("#2f8f4e", "cloth")
BLACK = Skin("#1d1a26", "cloth")
FUR = Skin("#efe6d2", "wool")
WOOD = Skin("#7a5230", "wood")

PALETTE = {"k": "#171219", "w": "#fffdf4", "g": "#ffd76a", "G": "#a87420", "r": "#d8302b", "R": "#861715", "b": "#3f7fe0", "e": "#ffe14d", "E": "#ffffff", "s": "#8f99a6", "d": "#c9c2b0",
           "y": "#f7c531", "t": "#38c9b0"}


def legs(shape, high, apart, thick, trunks, boot):
    for side, sign in (("right", -1), ("left", 1)):
        leg = shape.part(side + "_leg", at=(sign * apart, high, 0))
        leg.box((-thick / 2, -high + 4, -thick / 2), (thick, high - 3, thick), trunks, art={"sides": ["w" + "." * (thick - 1)] * (high - 3)})
        leg.box((-thick / 2 - 0.5, -high, -thick / 2 - 1.5), (thick + 1, 5, thick + 2), boot, art={"front": ["w" * (thick + 1), ".w.w.w.w.w.w"[:thick + 1], "", "." * (thick + 1)]})


def belt(body, at, wide, deep, high, number=()):
    """A title belt: a strap and a round plate in front."""
    body.box((-wide / 2 - 0.5, at, -deep / 2 - 0.5), (wide + 1, high, deep + 1), BLACK)
    plate = min(wide - 2, high + 4)
    body.box((-plate / 2, at - 1, -deep / 2 - 1.5), (plate, high + 2, 1), GOLD, art={"front": list(number)})


finale_comeback_kid = Shape("finale_comeback_kid", PALETTE, glow="eE")
legs(finale_comeback_kid, 10, 3, 5, RED, WHITE)
body = finale_comeback_kid.part("body", at=(0, 10, 0), turn=(6, 0, 0))
body.box((-5, 0, -3.5), (10, 6, 7), TAN)
body.box((-7, 5, -4), (14, 8, 8), TAN, art={"front": ["......dd......", "....dddddd....", "", "ww............", ".www..........", "...www........", ".....www......", ".......www...."], "back": ["", "...rrrrrrrr...", "...r.r..r.r...", "...rrrrrrrr..."]})
belt(body, 0, 10, 7, 2, ["GgggggG"[:6], "gerreg", "gggggg", "GggggG"])
head = body.part("head", at=(0, 13, -1))
head.box((-4.5, 0, -4), (9, 8, 8), TAN, art={"front": ["rrrrrrrrr", "rwrrrrrwr", "rkkkrkkkr", "rkeErEekr", "rrkkrkkrr", ".rrrrrrr.", "..wwkww..", "...www..."], "sides": ["rrrrrrrr", "rrrrwwrr", "rrrrwrrr", "rrrrwwrr", "rrrrrrrr", "rrrr...."], "back": ["rrrrrrrrr"] * 5, "top": ["rrrrrrrrr"] * 8})
for sign in (-1, 1):
    fin = head.part("fin_" + ("a" if sign < 0 else "b"), at=(sign * 3, 8, 1), turn=(-18, 0, sign * 14))
    fin.box((-0.5, -1, -2), (1, 4, 5), GOLD)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 8.5, 11, 0), turn=(-50, 0, sign * 10))
    arm.box((-2, -8, -2), (4, 10, 4), TAN, art={"sides": ["", "", "", "", "wwww", "wwww", "", "wwww"]})
    arm.box((-3.5, -14, -3.5), (7, 7, 7), RED, art={"sides": ["wwwwwww", "", "", "...ww..", "...ww.."], "bottom": ["", "", "..www.."]})

finale_old_rival = Shape("finale_old_rival", PALETTE, glow="eE")
legs(finale_old_rival, 15, 3.5, 5, NAVY, DARK)
body = finale_old_rival.part("body", at=(0, 15, 0), turn=(3, 0, 0))
body.box((-6, 0, -4), (12, 7, 8), NAVY)
body.box((-8, 6, -4.5), (16, 10, 9), STEEL, art={"front": ["ssssssssssssssss", "", "..rr..bb..yy....", "..rr..bb..yy....", "..gg..gg..gg....", "..gg..gg..gg....", "", ".......gg.......", "......gggg......"], "back": ["", ".....ggggg......", ".....g...g......", ".....ggggg......", "........gg......", ".....gggg......."]})
belt(body, 1, 12, 8, 2, ["GggggG", "gbeebg", "gbeebg", "GggggG"])
for sign in (-1, 1):
    tasset = body.part("tasset_" + ("a" if sign < 0 else "b"), at=(sign * 4.5, 1, 0), turn=(0, 0, sign * 12))
    tasset.box((-2.5, -7, -4.5), (5, 8, 9), DARK, art={"front": ["ggggg"], "sides": ["ggggggggg"]})
cape = body.part("cape", at=(0, 16, 4.6), turn=(7, 0, 0))
cape.box((-8, -26, 0), (16, 26, 1), RED, art={"back": ["g" * 16] + ["R..............R"] * 5 + ["R.....gggg.....R", "R....g....g....R", "R....g....g....R", "R.....gggg.....R"] + ["R..............R"] * 14 + ["g" * 16, "R.R.RR.R.R..R.RR"]})
head = body.part("head", at=(0, 16, 0))
head.box((-4, 0, -4), (8, 9, 8), PLUM, art={"front": ["dddddddd", "d......d", ".kk..kk.", ".eE..Ee.", "...kk...", "dd.kk.dd", "dddddddd", "ddkkkkdd", "dddddddd"], "sides": ["dddddddd", "d..ddddd", "...ddddd", "....dddd"], "back": ["dddddddd"] * 6})
head.box((-2.5, -4, -4.5), (5, 5, 2), Skin("#c9c2b0", "wool"))
wreath = head.part("wreath", at=(0, 6, 0), turn=(8, 0, 0))
wreath.box((-5, 0, -5), (10, 2, 10), GOLD, art={"sides": ["g.g.g.g.g.", ".g.g.g.g.g"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 10, 13.5, 0), turn=(-28, 0, sign * 6))
    arm.box((-3, -2, -3.5), (6, 5, 7), GOLD, art={"sides": ["GGGGGGG", "", "GGGGGGG"]})
    arm.box((-2, -12, -2), (4, 12, 4), PLUM)
    arm.box((-2.5, -13, -2.5), (5, 6, 5), DARK, art={"sides": ["sssss", "", "", "", "sssss"]})
    if sign < 0:
        sword = arm.part("sword", at=(0, -12, 0), turn=(70, 0, 0))
        sword.box((-4, 0, -1), (8, 2, 2), GOLD)
        sword.box((-1, -4, -1), (2, 5, 2), LEATHER)
        sword.box((-1.5, 2, -0.5), (3, 22, 1), STEEL, art={"front": ["wsw"] * 22, "back": ["wsw"] * 22})
        sword.box((-0.5, 24, -0.5), (1, 2, 1), STEEL)
    else:
        notes = arm.part("notes", at=(0, -13, 0), turn=(40, 0, 0))
        notes.box((-4, -1, -5), (8, 1, 9), LEATHER)
        notes.box((-3.5, 0, -4.5), (7, 1, 8), WHITE, art={"top": [".kkkkk.", "", ".kk.rr.", "", ".kkkk..", "", ".rrkkk."]})

finale_corner_coach = Shape("finale_corner_coach", PALETTE, glow="eE")
legs(finale_corner_coach, 9, 3.5, 5, GREEN, WHITE)
body = finale_corner_coach.part("body", at=(0, 9, 0), turn=(5, 0, 0))
body.box((-7, 0, -6), (14, 11, 11), GREEN, art={"front": [".......w......"] * 11, "sides": ["w.........."] * 11, "back": ["", "..wwwwwwwwww..", "..w.w.ww.w.w..", "..wwwwwwwwww.."]})
body.box((-6, 11, -4), (12, 6, 8), GREEN, art={"front": ["......w.....", "..gg..w.....", "..gg..w....."]})
for sign in (-1, 1):
    towel = body.part("towel_" + ("a" if sign < 0 else "b"), at=(sign * 4, 17.5, -4), turn=(-6, 0, sign * 3))
    towel.box((-2, -11, -1), (4, 12, 1), FUR, art={"front": ["", "", "", "", "", "", "", "bbbb", "", "bbbb"]})
body.box((-6, 17, -4.5), (12, 2, 9), FUR)
head = body.part("head", at=(0, 18, -1))
head.box((-4, 0, -4), (8, 8, 8), BLUEISH, art={"front": ["", "", "kkkkkkkk", "kEek.kEe", ".kk...kk", "..dddd..", "..kkkk..", ""]})
head.box((-4.5, 6, -4.5), (9, 3, 9), GREEN, art={"front": ["...ggg...", "...grg...", "...ggg..."]}, inflate=0.1)
head.box((-4.5, 6, -9), (9, 1, 5), GREEN)
whistle = head.part("whistle", at=(1, 1, -4.5), turn=(0, 20, 0))
whistle.box((-1, -1, -3), (2, 2, 3), GOLD)
arm = body.part("right_arm", at=(-8, 15, 0), turn=(-50, 0, 8))
arm.box((-2.5, -10, -2.5), (5, 12, 5), GREEN, art={"sides": ["w....."[:5]] * 12})
arm.box((-2, -13, -2), (4, 3, 4), BLUEISH)
rag = arm.part("rag", at=(0, -13, 0), turn=(55, 0, 0))
rag.box((-3, -9, -0.5), (6, 10, 1), FUR, art={"front": ["", "", "", "", "", "", "bbbbbb", "", "bbbbbb"], "back": ["", "", "", "", "", "", "bbbbbb", "", "bbbbbb"]})
arm = body.part("left_arm", at=(8, 15, 0), turn=(-14, 0, -12))
arm.box((-2.5, -10, -2.5), (5, 12, 5), GREEN, art={"sides": ["....w"] * 12})
arm.box((-2, -13, -2), (4, 3, 4), BLUEISH)
bucket = arm.part("bucket", at=(0, -14, 0), turn=(14, 0, 12))
bucket.box((-3, -2, -0.5), (6, 1, 1), DARK)
bucket.box((-4, -10, -4), (8, 8, 8), STEEL, art={"sides": ["ssssssss", "", "", ".rrrrrr.", "", "", "ssssssss"], "top": ["ssssssss"] + ["sbbtbbbs"] * 6 + ["ssssssss"]})

finale_undisputed = Shape("finale_undisputed", PALETTE, glow="eEt")
for side, sign in (("right", -1), ("left", 1)):
    leg = finale_undisputed.part(side + "_leg", at=(sign * 7.5, 22, 0))
    leg.box((-5, -12, -5), (10, 14, 10), BLACK, art={"sides": ["g........g"] * 9 + ["gggggggggg"]})
    leg.box((-5.5, -22, -6), (11, 12, 13), GOLD, art={"front": ["GGGGGGGGGGG", ".w.......w.", "..w.....w..", ".w.......w.", "..w.....w..", ".w.......w.", "", "GGGGGGGGGGG"]})
body = finale_undisputed.part("body", at=(0, 22, 0), turn=(6, 0, 0))
body.box((-11, 0, -7), (22, 12, 14), TAN, art={"front": ["....d....dd....d....", "....d....dd....d....", "", "....ddddd..ddddd....", "", "....ddddd..ddddd...."]})
body.box((-16, 11, -9), (32, 17, 18), TAN, art={"front": ["", "", "", "...dd......................dd...", "..d....................w....d...", "......................w.........", ".....................w..........", "....................w...........", "", "...d........................d...", "....dddddddddd....dddddddddd...."]})
belt(body, 0, 22, 14, 6, ["GggggggggG", "gGbbeebbGg", "gbeEEEEebg", "geEttttEeg", "gbeEEEEebg", "gGbbeebbGg", "GggggggggG"])
for x in (-9.5, 6.5):
    body.box((x, 1, -8), (4, 4, 1), GOLD, art={"front": ["GggG", "geeg"]})
sash = body.part("sash", at=(0, 28, -9.4), turn=(0, 0, 48))
sash.box((-3, -30, -0.5), (6, 24, 1), RED, art={"front": ["gggggg"] + ["g....g"] * 22 + ["gggggg"]})
mantle = body.part("mantle", at=(0, 27, 1))
mantle.box((-17, 0, -8), (34, 5, 17), FUR, art={"sides": ["", "..k....k....k....k....k....k....k.", "", "....k....k....k....k....k....k...."]})
cape = body.part("cape", at=(0, 28, 9), turn=(9, 0, 0))
crest = ["....gggggggg....", "...g........g...", "..g..g.gg.g..g..", "..g..gggggg..g..", "..g...gggg...g..", "..g....gg....g..", "...g..gggg..g...", "....gggggggg...."]
cape.box((-16, -44, 0), (32, 45, 2), RED, art={"back": ["g" * 32] + ["g" + "." * 30 + "g"] * 9 + ["g......." + row + ".......g" for row in crest] + ["g" + "." * 30 + "g"] * 22 + ["g" * 32, "k..k..k..k..k..k..k..k..k..k..k.", "", "w" * 32, "w" * 32]})
trophies = body.part("trophies", at=(0, 24, 12), turn=(-4, 0, 0))
trophies.box((-1, -14, -1), (2, 26, 2), DARK)
for i in range(8):
    fan = (i - 3.5) * 21
    pole = trophies.part(f"pole_{i}", at=(0, 2, 0), turn=(0, 0, fan))
    pole.box((-0.5, 0, -0.5), (1, 24, 1), DARK)
    cup = GOLD if i % 2 else STEEL
    pole.box((-1.5, 24, -1.5), (3, 1, 3), cup)
    pole.box((-0.5, 25, -0.5), (1, 2, 1), cup)
    pole.box((-2.5, 27, -2.5), (5, 5, 5), cup, art={"front": [".....", ".w...", ".w.r.", "...r."]})
    pole.box((-4, 28, -0.5), (8, 1, 1), cup)
head = body.part("head", at=(0, 29, -4), turn=(-6, 0, 0))
head.box((-6, 0, -6), (12, 13, 12), GOLD, art={"front": ["GGGGGGGGGGGG", "gGggggggggGg", "gGggggggggGg", "gkkkkggkkkkg", "gkEekggkeEkg", "gkkkkggkkkkg", "gggggGGggggg", "ggggGggGgggg", "gGkkkkkkkkGg", "gGkwkwwkwkGg", "gGkkkkkkkkGg", "ggGGGGGGGGgg"],
                                                  "sides": ["GGGGGGGGGGGG", "", "", "....G..G....", "....G..G....", "....G..G...."]})
crown = head.part("crown", at=(0, 13, 0))
crown.box((-6.5, 0, -6.5), (13, 3, 13), GOLD, art={"sides": ["", ".r.b.r.t.r.b.", "GGGGGGGGGGGGG"]})
for x, z in ((-6.5, -6.5), (-1.5, -6.5), (3.5, -6.5), (-6.5, 3.5), (-1.5, 3.5), (3.5, 3.5)):
    high = 7 if x == -1.5 else 5
    crown.box((x, 3, z), (3, high, 3), GOLD, art={"sides": [".E.", "EtE", ".E."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 20, 24, 0), turn=(-34, 0, sign * 10))
    arm.box((-5, -13, -5), (10, 17, 10), TAN)
    arm.box((-5.5, -7, -5.5), (11, 3, 11), WHITE, art={"sides": ["", "gg.gg.gg.gg"]})
    arm.box((-4.5, -19, -4.5), (9, 7, 9), WHITE, art={"sides": ["", "ddddddddd", "", "", "ddddddddd"]})
    arm.box((-7.5, -33, -7.5), (15, 15, 15), GOLD, art={"sides": ["GGGGGGGGGGGGGGG", "", "", "", "....GGGGGGG....", "...G.......G...", "...G...E...G...", "...G..EEE..G...", "...G...E...G...", "....GGGGGGG...."]})
    arm.box((-sign * 7 - 2.5, -28, -6), (5, 9, 6), GOLD)
