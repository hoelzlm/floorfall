"""The three Factions of the Drowned Arcade: a salvage crew in diving gear, crabs in stolen goods, and a choir of eels."""

from drawing import Skin

from .shape import Shape

CANVAS = Skin("#b98d4a", "cloth")
SUIT = Skin("#8a6535", "cloth")
BRASS = Skin("#d9a441", "metal")
COPPER = Skin("#b8643c", "metal")
VERDIGRIS = Skin("#4f9b86", "metal")
LEAD = Skin("#4b5159", "metal")
IRON = Skin("#7d868c", "metal")
RUBBER = Skin("#2b2d33", "plain")
GLASS = Skin("#123b46", "plain")
CORAL = Skin("#e2653f", "hide")
CLAW = Skin("#f08a4b", "hide")
BELLY = Skin("#f3d3a0", "hide")
TEAL_CRAB = Skin("#2f8f9a", "hide")
TEAL_CLAW = Skin("#5fc1bd", "hide")
SAFE = Skin("#5a6470", "metal")
TILL = Skin("#a8322f", "metal")
PEARL = Skin("#f3ecf6", "plain")
SHELL = Skin("#e8c9b8", "marble")
SILK = Skin("#d85a86", "cloth")
EEL = Skin("#2a3f78", "hide")
EEL_BELLY = Skin("#8fd6d9", "hide")
GHOST = Skin("#4a6fb5", "hide", 0.8)
FIN = Skin("#a95fd0", "cloth")
SHIRT = Skin("#eef2f5", "cloth")
TAILS = Skin("#1b1c2b", "cloth")
GOWN = Skin("#7a2f6e", "cloth")

PALETTE = {"k": "#0b141b", "K": "#26333d", "g": "#ffd76a", "G": "#9a6a1e", "w": "#ffffff", "W": "#d7e2e6", "r": "#d8392b", "R": "#7d1f1b",
           "c": "#57e6ea", "C": "#c8fff9", "l": "#9fe8d8", "o": "#ff9d3c", "O": "#ffe1a0", "b": "#3a2a1c", "B": "#6a4a2a", "m": "#f08fb6",
           "v": "#6f49a8", "V": "#d9b0ff", "t": "#1f6f7a", "T": "#3aa3a5", "y": "#fff36b", "Y": "#fffbd0", "p": "#ffb3a1", "s": "#a9b4ba",
           "S": "#5b656c", "n": "#5a3a22"}

PORT = ["GGGGG", "GkccG", "GkkcG", "GckkG", "GGGGG"]
LIT = ["GGGGG", "GyyYG", "GyYyG", "GoyyG", "GGGGG"]


def ring(width, a, b):
    return "".join(a if x % 2 else b for x in range(width))


def helmet(head, size, skin, face, x=0):
    """a round copper helmet with a window in front and one on each side"""
    s = size / 2
    head.box((-s, 0, -s), (size, size, size), skin, art={"front": face, "left": side_window(size), "right": side_window(size),
                                                         "back": ["", "." * (size // 2 - 1) + "GG"]})
    head.box((-s + 1, size, -s + 1), (size - 2, 1, size - 2), skin)
    head.box((-s, -1, -s), (size, 2, size), BRASS, art={"sides": [ring(size, "G", "."), ""]}, inflate=0.5)


def side_window(size):
    pad = "." * ((size - 4) // 2)
    return ["", ""] + [pad + row for row in ("GGGG", "GkcG", "GkkG", "GGGG")]


def boots(shape, width, tall, apart, skin, sole=LEAD):
    for side, sign in (("right", -1), ("left", 1)):
        leg = shape.part(side + "_leg", at=(sign * apart, tall, 0))
        leg.box((-width / 2, -tall + 3, -width / 2), (width, tall - 2, width), skin, art={"sides": ["", "", ring(width, "b", ".")]})
        leg.box((-width / 2, -tall, -width / 2 - 1), (width, 3, width + 1), sole, art={"front": ["", "." + "s" * (width - 2)]}, inflate=0.25)


# --- the Salvage Crew ------------------------------------------------------------------------------------------------
arcade_deckhand = Shape("arcade_deckhand", PALETTE, glow="cCyY")
boots(arcade_deckhand, 4, 9, 2.5, SUIT)
body = arcade_deckhand.part("body", at=(0, 9, 0), turn=(8, 0, 0))
body.box((-4.5, 0, -3), (9, 10, 6), CANVAS, art={"front": ["GG.....GG", ".G.....G.", "..GGGGG..", "...kGk...", "", "b.......b", "bbbbbbbbb", "bbbgGgbbb", "b.......b", ""],
                                                  "back": ["", "", "b.......b", "", "", "", "bbbbbbbbb", "bbbbbbbbb"]})
tank = body.part("tank", at=(0, 5, 3))
tank.box((-3.5, -4, 0), (3, 9, 3), VERDIGRIS, art={"sides": ["GGG", "", "", "", "", "GGG"]})
tank.box((0.5, -4, 0), (3, 9, 3), VERDIGRIS, art={"sides": ["GGG", "", "", "", "", "GGG"]})
tank.box((-2, 5, 1), (4, 1, 1), BRASS)
head = body.part("head", at=(0, 10, 0), turn=(-6, 0, 0))
helmet(head, 9, COPPER, ["", ".GGGGGGG.", ".GkccckG.", ".GcCkkcG.", ".GkkkkkG.", ".GkckkCG.", ".GkkcckG.", ".GGGGGGG."])
head.box((-1, 9, -1), (2, 3, 2), BRASS)
head.box((-2.5, 11, -0.5), (5, 1, 1), BRASS)
arm = body.part("right_arm", at=(-5.5, 9, 0), turn=(-52, -8, 0))
arm.box((-2, -7, -2), (4, 8, 4), CANVAS)
arm.box((-1.5, -9, -1.5), (3, 3, 3), RUBBER)
wand = arm.part("wand", at=(0, -9, 0))
wand.box((-0.5, -9, -0.5), (1, 11, 1), BRASS)
wand.box((-3, -15, -0.5), (6, 1, 1), BRASS)
wand.box((-3, -10, -0.5), (6, 1, 1), BRASS)
wand.box((-3, -14, -0.5), (1, 4, 1), BRASS)
wand.box((2, -14, -0.5), (1, 4, 1), BRASS)
wand.box((-2, -14, -0.5), (4, 4, 1), GLASS, art={"front": ["cC.c", "C..c", "c...", "cc.C"], "back": ["cC.c", "C..c", "c...", "cc.C"]})
arm = body.part("left_arm", at=(5.5, 9, 0), turn=(-24, 0, 6))
arm.box((-2, -7, -2), (4, 8, 4), CANVAS)
arm.box((-1.5, -9, -1.5), (3, 3, 3), RUBBER)
pail = arm.part("pail", at=(0, -9, 0), turn=(24, 0, 0))
pail.box((-2.5, -7, -2.5), (5, 5, 5), IRON, art={"sides": ["GGGGG", "", "cccCc"], "top": ["", ".cCc.", ".ccc.", ".Ccc."]})
pail.box((-0.5, -2, -0.5), (1, 2, 1), IRON)

arcade_bell_diver = Shape("arcade_bell_diver", PALETTE, glow="yYoOcC")
boots(arcade_bell_diver, 7, 11, 5, RUBBER)
body = arcade_bell_diver.part("body", at=(0, 11, 0), turn=(3, 0, 0))
body.box((-7, 0, -5), (14, 5, 10), RUBBER)
body.box((-10, 4, -8), (20, 4, 16), VERDIGRIS, art={"sides": [ring(20, "G", "."), "", "", ring(20, "G", ".")]})
body.box((-9, 8, -7), (18, 11, 14), COPPER, art={"front": ["", "....GGGGGGGGGG....", "...GkkyyyyyykkG...", "...GkyYYyyYYykG...", "...GkyykyykyykG...", "...GkyYYyyYYykG...",
                                                                "...GkkyykkyykkG...", "....GGGGGGGGGG....", "", "g..g..g..g..g..g.."],
                                                      "back": ["", "", "..gg..........gg..", "", "", "......SSSSSS......", "......SkkkkS......", "......SSSSSS......"]})
body.box((-7, 19, -5), (14, 4, 10), COPPER, art={"sides": ["", ring(14, "g", ".")]})
body.box((-3, 23, -2), (6, 2, 4), BRASS)
hook = body.part("hook", at=(0, 25, 0))
hook.box((-1, 0, -1), (2, 4, 2), IRON)
hook.box((-3, 4, -1), (6, 2, 2), IRON)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 11, 13, 0), turn=(-28, 0, sign * 4))
    arm.box((-3, -9, -3), (6, 11, 6), RUBBER, art={"sides": ["", "GGGGGG", "", "", "GGGGGG", "", "", "GGGGGG"]})
    arm.box((-3.5, -13, -3.5), (7, 5, 7), LEAD, art={"sides": ["sssssss"]})
    if sign < 0:
        anchor = arm.part("anchor", at=(0, -12, 0), turn=(-60, 0, 0))
        anchor.box((-1, -14, -1), (2, 16, 2), IRON)
        anchor.box((-4, -2, -1), (8, 2, 2), IRON)
        anchor.box((-7, -16, -1), (14, 3, 2), IRON)
        anchor.box((-7, -13, -1), (2, 3, 2), IRON)
        anchor.box((5, -13, -1), (2, 3, 2), IRON)
    else:
        for x in (-3, 1):
            arm.box((x, -17, -1), (2, 5, 3), LEAD)

arcade_pump_keeper = Shape("arcade_pump_keeper", PALETTE, glow="cCyYr")
boots(arcade_pump_keeper, 4, 8, 3, SUIT)
body = arcade_pump_keeper.part("body", at=(0, 8, 0), turn=(14, 0, 0))
body.box((-5, 0, -3.5), (10, 11, 7), Skin("#7c7f3f", "cloth"), art={"front": ["b........b", ".b.GGGG.b.", "..GkkkrG..", "..GkkrkG..", "..GkrkkG..", "...GGGG...", "", "bbbbbbbbbb", "bbbbggbbbb"]})
pump = body.part("pump", at=(0, 3, 3.5))
pump.box((-6, -3, 0), (12, 8, 7), TILL, art={"back": ["GGGGGGGGGGGG", "", "..GG....GG..", ".GkkG..GkkG.", ".GkrG..GkcG.", "..GG....GG..", "", "GGGGGGGGGGGG"], "left": ["GGGGGGG"], "right": ["GGGGGGG"]})
for x in (-4.5, 1.5):
    pump.box((x, 5, 2), (3, 7, 3), BRASS, art={"sides": ["GGG", "", "", "GGG"]})
handle = pump.part("tail", at=(0, 13, 3.5), turn=(0, 0, 12))
handle.box((-8, 0, -1), (16, 2, 2), IRON, art={"front": ["rrr..........rrr"], "back": ["rrr..........rrr"]})
head = body.part("head", at=(0, 11, -1), turn=(-14, 0, 0))
helmet(head, 9, BRASS, ["", "..rrrrr..", ".rkcckcr.", ".rcCkkkr.", ".rkkkkkr.", ".rkkkcCr.", "..rrrrr..", ""])
head.box((-5, 7, -5), (10, 2, 10), Skin("#e2c22f", "cloth"))
head.box((-3.5, 9, -3.5), (7, 3, 7), Skin("#e2c22f", "cloth"))
head.box((-5, 7, 5), (10, 1, 3), Skin("#e2c22f", "cloth"))
arm = body.part("right_arm", at=(-6, 10, 0), turn=(-48, 0, 0))
arm.box((-2, -7, -2), (4, 8, 4), Skin("#7c7f3f", "cloth"))
arm.box((-1.5, -9, -1.5), (3, 3, 3), RUBBER)
mine = arm.part("charge", at=(0, -11, 0))
mine.box((-2.5, -4, -2.5), (5, 5, 5), LEAD, art={"sides": ["", "..r..", ".rrr.", "..r.."]})
for x, y in ((-3.5, -2), (2.5, -2)):
    mine.box((x, y, -0.5), (1, 1, 1), BRASS)
arm = body.part("left_arm", at=(6, 10, 0), turn=(-40, 0, 6))
arm.box((-2, -7, -2), (4, 8, 4), Skin("#7c7f3f", "cloth"))
arm.box((-1.5, -9, -1.5), (3, 3, 3), RUBBER)
arm.box((-1, -14, -1), (2, 6, 2), RUBBER)
arm.box((-1.5, -16, -1.5), (3, 2, 3), BRASS)

arcade_sea_mine = Shape("arcade_sea_mine", PALETTE, glow="ryY")
body = arcade_sea_mine.part("body", at=(0, 7, 0))
body.box((-5, -5, -5), (10, 10, 10), LEAD, art={"sides": ["", "SSSSSSSSSS", "", "...rrrr...", "..ryyyyr..", "..ryYYyr..", "...rrrr...", "", "SSSSSSSSSS"], "top": ["", "", "...SSSS...", "..SrrrrS..", "..SryyrS..", "..SryyrS..", "..SrrrrS..", "...SSSS..."]})
for corner, size in (((-3, 5, -3), (6, 1, 6)), ((-3, -6, -3), (6, 1, 6)), ((5, -3, -3), (1, 6, 6)), ((-6, -3, -3), (1, 6, 6)), ((-3, -3, 5), (6, 6, 1)), ((-3, -3, -6), (6, 6, 1))):
    body.box(corner, size, LEAD, art={side: ["", ".rrrr.", ".ryyr.", ".ryyr.", ".rrrr."] for side, (w, h) in {"front": size[:2], "back": size[:2], "left": (size[2], size[1]), "right": (size[2], size[1]), "top": (size[0], size[2])}.items() if (w, h) == (6, 6)})
for n, (x, y, z) in enumerate(((0, 6, 0), (6, 0, 0), (-7, 0, 0), (0, 0, 6), (0, 0, -8), (5, 5, 5), (-6, 5, 5), (5, 5, -6), (-6, 5, -6))):
    body.box((x - (0 if abs(x) > 4 else 0.5), y, z - (0 if abs(z) > 4 else 0.5)), (2 if abs(x) == 6 and y == 0 else 1, 2 if y >= 5 else 1, 2 if abs(z) in (6, 8) and y == 0 and x == 0 else 1), BRASS)


# --- the Shoplifters -------------------------------------------------------------------------------------------------
def crab_legs(shape, skin, high, half, long, thick=2):
    for side, sign in (("right", -1), ("left", 1)):
        for place, z, turn in (("front", -half, 26), ("mid", 0, 0), ("hind", half, -26)):
            leg = shape.part(f"{side}_{place}_leg", at=(sign * half, high, z), turn=(0, sign * turn, 0))
            upper = leg.part(f"{side}_{place}_thigh", turn=(0, 0, sign * 24))
            upper.box((0 if sign > 0 else -long, -thick / 2, -thick / 2), (long, thick, thick), skin)
            lower = upper.part(f"{side}_{place}_shin", at=(sign * long, 0, 0), turn=(0, 0, sign * -24))
            lower.box((-thick / 2, -high - int(long * 0.4), -thick / 2), (thick, high + int(long * 0.4), thick), skin)


def claw(parent, side, sign, at, turn, scale, skin, arm_skin):
    arm = parent.part(side + "_arm", at=at, turn=turn)
    s = scale
    arm.box((-s / 2, -s / 2, -s * 2), (s, s, s * 2), arm_skin)
    fist = arm.part(side + "_claw", at=(0, 0, -s * 2), turn=(0, sign * -14, 0))
    fist.box((-s, -s, -s * 2), (s * 2, s * 2, s * 2), skin, art={"top": ["", "." + "p" * (s * 2 - 2)], "front": ["", "." + "p" * (s * 2 - 2)]})
    fist.box((-s, 0, -s * 4), (s * 2, s, s * 2), skin, art={"bottom": ["w." * s, "", "w." * s], "sides": ["", "w." * s]})
    thumb = fist.part(side + "_thumb", at=(0, -1, -s * 2), turn=(16, 0, 0))
    thumb.box((-s + 1, -s + 1, -s * 2 + 1), (s * 2 - 2, s - 1, s * 2 - 1), arm_skin, art={"sides": ["w." * s]})


def eyes(head, apart, high, skin, lids=None):
    for side, sign in (("right", -1), ("left", 1)):
        stalk = head.part(side + "_ear", at=(sign * apart, 0, 0), turn=(-6, 0, sign * -8))
        stalk.box((-0.5, 0, -0.5), (1, high, 1), skin)
        stalk.box((-1.5, high, -1.5), (3, 3, 3), Skin("#f7f1dc", "plain"), art={"front": ["...", "kk.", "kk."] if sign > 0 else ["...", ".kk", ".kk"]})


arcade_till_crab = Shape("arcade_till_crab", PALETTE, glow="lcy")
crab_legs(arcade_till_crab, CORAL, 6, 4, 6)
body = arcade_till_crab.part("body", at=(0, 5, 0))
body.box((-5, -1, -6), (10, 5, 9), CORAL, art={"front": ["", "..kk..kk..", "...bbbb...", "..b.bb.b.."]})
till = body.part("till", at=(0, 4, 1), turn=(-6, 0, 3))
till.box((-7, 0, -5), (14, 6, 11), TILL, art={"front": ["GGGGGGGGGGGGGG", "", ".WWWWWWWWWWWW.", ".WggWWGGWWggW.", ".WWWWWWWWWWWW.", ""], "left": ["GGGGGGGGGGG"], "right": ["GGGGGGGGGGG"], "back": ["GGGGGGGGGGGGGG", "", "...GGGGGGGG..."]})
till.box((-6, 6, -1), (12, 5, 6), TILL, art={"front": ["GGGGGGGGGGGG", "GkkkkkkkkkkG", "GklkllklklkG", "GkkkkkkkkkkG", "GGGGGGGGGGGG"], "back": ["GGGGGGGGGGGG", "", "", "", "GGGGGGGGGGGG"]})
for x in (-5, -2, 1, 4):
    till.box((x, 6, -4), (2, 1, 2), PEARL, art={"top": ["kk"]})
till.box((7, 1, -1), (3, 1, 1), BRASS)
till.box((9, 1, -1), (1, 5, 1), BRASS)
till.box((-3, 11, 1), (6, 4, 1), Skin("#f3e6b8", "plain"), art={"front": ["RRRRRR", "R.RR.R", "R.R..R", "RRRRRR"]})
head = body.part("head", at=(0, 3, -6))
eyes(head, 2.5, 4, CORAL)
claw(body, "right", -1, (-6, 1, -5), (0, 24, 0), 3, CLAW, CORAL)
claw(body, "left", 1, (6, 1, -5), (0, -16, 0), 2, CLAW, CORAL)

arcade_safe_crab = Shape("arcade_safe_crab", PALETTE, glow="gy")
crab_legs(arcade_safe_crab, TEAL_CRAB, 8, 7, 8, 3)
body = arcade_safe_crab.part("body", at=(0, 7, 0))
body.box((-9, -2, -9), (18, 7, 15), TEAL_CRAB, art={"front": ["", "...kkk......kkk...", "...kgk......kgk...", ".....bbbbbbbb.....", "....b.wb..bw.b....", ""]})
body.box((-7, -3, -7), (14, 2, 12), BELLY)
safe = body.part("safe", at=(0, 5, 1), turn=(-4, 0, -4))
safe.box((-10, 0, -8), (20, 17, 16), SAFE, art={"front": ["SSSSSSSSSSSSSSSSSSSS", "S..................S", "S.KKKKKKKKKKKKKKKK.S", "S.K..............K.S", "S.K....gggg......K.S", "S.K...gG..Gg.....K.S", "S.K..g..kk..g..s.K.S",
                                                               "S.K..g.kyyk.g..s.K.S", "S.K..g.kyyk.g..s.K.S", "S.K..g..kk..g..s.K.S", "S.K...gG..Gg.....K.S", "S.K....gggg......K.S", "S.K..............K.S", "S.KKKKKKKKKKKKKKKK.S", "S..................S", "SSSSSSSSSSSSSSSSSSSS"],
                                                    "sides": [ring(20, "S", "S"), "", "s..................s"] + [""] * 10 + ["s..................s"]})
safe.box((-8, 17, -5), (9, 4, 9), Skin("#c9b36a", "cloth"), art={"sides": ["", "..GG..GG."]})
safe.box((3, 17, -3), (5, 3, 6), Skin("#d9a441", "metal"), art={"sides": ["ggggg", "GGGGG"]})
key = safe.part("wheel_lock", at=(-1, 8, -9))
key.box((-1, -1, 0), (2, 2, 1), BRASS)
head = body.part("head", at=(0, 4, -9))
eyes(head, 4, 5, TEAL_CRAB)
claw(body, "right", -1, (-10, 1, -8), (0, 18, 0), 5, TEAL_CLAW, TEAL_CRAB)
claw(body, "left", 1, (10, 1, -8), (0, -18, 0), 4, TEAL_CLAW, TEAL_CRAB)

arcade_pearl_broker = Shape("arcade_pearl_broker", PALETTE, glow="V")
foot = arcade_pearl_broker.part("base", at=(0, 0, 0))
foot.box((-4, 0, -6), (8, 3, 14), Skin("#caa7c9", "hide"), art={"sides": ["", "v..v..v..v..v.", "vv.vv.vv.vv.vv"]})
body = arcade_pearl_broker.part("body", at=(0, 3, 0), turn=(4, 0, 0))
body.box((-3.5, 0, -4), (7, 14, 6), Skin("#caa7c9", "hide"), art={"front": ["mm...mm", "mSm.mSm", ".mmmmm.", "...V...", "...m...", "...V...", "...m...", "...V..."]})
shell = body.part("shell", at=(0, 5, 3), turn=(-14, 0, 0))
shell.box((-6, -5, -1), (12, 13, 9), SHELL, art={"left": ["", "..ppppp..", ".p.....p.", ".p.ppp.p.", ".p.p.p.p.", ".p.p.ppp.", ".p.p.....", ".p.pppppp", ".p.......", "..ppppppp"], "right": ["", "..ppppp..", ".p.....p.", ".p.ppp.p.", ".p.p.p.p.", ".ppp.p.p.", ".....p.p.", "pppppp.p.", ".......p.", "ppppppp.."], "back": ["p.p.p.p.p.p.", "", "p.p.p.p.p.p.", "", "p.p.p.p.p.p.", "", "p.p.p.p.p.p."]})
shell.box((-4, 8, 1), (8, 5, 6), SHELL, art={"sides": ["p.p.p.p.", "", "p.p.p.p."]})
shell.box((-2, 13, 2), (4, 4, 4), SHELL, art={"sides": ["", "p.p."]})
head = body.part("head", at=(0, 14, -1))
head.box((-4, 0, -4), (8, 6, 7), Skin("#d8b8d6", "hide"), art={"front": ["", ".gg..gg.", "gkkgggkg", ".gg..gg.", "...mm...", "..mmmm.."]})
hat = head.part("hat", at=(0, 6, 0), turn=(-6, 0, 6))
hat.box((-6, 0, -6), (12, 1, 12), SILK)
hat.box((-3.5, 1, -3.5), (7, 4, 7), SILK, art={"sides": ["", "", "", "WWWWWWW"]})
hat.box((2, 2, -5), (3, 3, 3), PEARL, art={"sides": ["", ".V."]})
for side, sign in (("right", -1), ("left", 1)):
    horn = head.part(side + "_ear", at=(sign * 3, 5, -3), turn=(24, 0, sign * -24))
    horn.box((-0.5, 0, -0.5), (1, 5, 1), Skin("#caa7c9", "hide"))
arm = body.part("right_arm", at=(-4.5, 11, -1), turn=(-62, -6, 0))
arm.box((-1, -9, -1), (2, 10, 2), Skin("#caa7c9", "hide"), art={"sides": [""] * 7 + ["WW", "WW"]})
arm.box((-2.5, -14, -2.5), (5, 5, 5), PEARL, art={"sides": ["", ".VV..", ".V..."]})
arm = body.part("left_arm", at=(4.5, 11, -1), turn=(-30, 0, 14))
arm.box((-1, -9, -1), (2, 10, 2), Skin("#caa7c9", "hide"), art={"sides": [""] * 7 + ["WW", "WW"]})
stick = arm.part("parasol", at=(0, -9, 0), turn=(30, 0, -14))
stick.box((-0.5, -4, -0.5), (1, 24, 1), Skin("#5d4a45", "wood"))
stick.box((-6, 18, -6), (12, 1, 12), SILK, art={"top": ["WW..WW..WW.."] * 12, "sides": [ring(12, "W", ".")]})
stick.box((-4, 19, -4), (8, 1, 8), SILK, art={"top": ["WW..WW.."] * 8})


# --- the Drowned Chorus ----------------------------------------------------------------------------------------------
def eel_tail(body, width, lengths, skin, belly, at):
    """a body that trails off into a tail, waving as a ghost's hem does"""
    parent, spot, turn = body, at, 14
    for name, long, narrower in zip(("wisp", "wisp_middle", "wisp_tip"), lengths, (0, 2, 4)):
        wide = max(2, width - narrower)
        parent = parent.part(name, at=spot, turn=(turn, 0, 0))
        parent.box((-wide / 2, -long, -wide / 2), (wide, long, wide), skin, art={"front": [("." + "l" * (wide - 2)) if y % 2 else ("." + "T" * (wide - 2)) for y in range(long)]})
        parent.box((-0.5, -long, wide / 2), (1, long, 3), FIN, art={"left": ["V.v"] * long, "right": ["v.V"] * long})
        spot, turn = (0, -long + 1, 0), 18


def eel_head(body, size, at, open_jaw=10):
    head = body.part("head", at=at, turn=(-6, 0, 0))
    s = size
    head.box((-s / 2, 0, -s), (s, s - 1, s + 2), GHOST, art={"front": [""] + ["." * 1 + "yy" + "." * (s - 6) + "yy", "." + "Yk" + "." * (s - 6) + "kY"], "left": ["", ".c..c..c", "", "..c..c.."], "right": ["", ".c..c..c", "", "..c..c.."]})
    head.box((-s / 2 + 1, 0, -s - 3), (s - 2, s // 2, 3), GHOST, art={"sides": [""] * (s // 2 - 1) + ["w." * (s // 2)]})
    jaw = head.part("jaw", at=(0, 0, -1), turn=(open_jaw, 0, 0))
    jaw.box((-s / 2 + 1, -2, -s - 1), (s - 2, 2, s + 1), EEL_BELLY, art={"sides": ["w." * (s // 2)], "top": ["RRRRRRRR"[:s - 2]] * (s - 1)})
    fin = head.part("crest", at=(0, s - 1, -s / 2))
    fin.box((-0.5, 0, 0), (1, 4, s + 1), FIN, art={"left": ["V..V..V..V"[:s + 1], "", "v.v.v.v.v."[:s + 1]], "right": ["V..V..V..V"[:s + 1], "", "v.v.v.v.v."[:s + 1]]})
    for side, sign in (("right", -1), ("left", 1)):
        ear = head.part(side + "_ear", at=(sign * s / 2, s / 2, 0), turn=(0, sign * 30, sign * -14))
        ear.box((0 if sign > 0 else -4, -2, 0), (4, 5, 1), FIN, art={"front": ["V..V", "", "v..v", "", "V..V"]})
    return head


arcade_live_wire = Shape("arcade_live_wire", PALETTE, glow="cCyYlV")
body = arcade_live_wire.part("body", at=(0, 14, 0), turn=(16, 0, 0))
body.box((-3, 0, -3), (6, 8, 6), GHOST, art={"front": [".llll.", ".TTTT."] * 4, "left": ["..c...", "", "c....c", "", "..c..."], "right": ["...c..", "", "c....c", "", "...c.."]})
body.box((-3, 5, -3), (6, 2, 6), SILK, art={"front": ["mm..mm", ".mRRm."]}, inflate=0.4)
eel_tail(body, 6, (5, 5, 5), GHOST, EEL_BELLY, (0, 1, 0))
eel_head(body, 7, (0, 7, 0))
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 3.5, 6, 0), turn=(-40, 0, sign * 34))
    arm.box((-0.5 if sign > 0 else -0.5, -8, -2), (1, 9, 4), FIN, art={"left": ["....", "V..V", "", "v..v", "", "V..V", "", ".cc.", "cCCc"], "right": ["....", "V..V", "", "v..v", "", "V..V", "", ".cc.", "cCCc"]})

arcade_siren_tenor = Shape("arcade_siren_tenor", PALETTE, glow="cCyYlVoO")
body = arcade_siren_tenor.part("body", at=(0, 18, 0), turn=(8, 0, 0))
body.box((-6, 0, -4), (12, 12, 8), TAILS, art={"front": ["K..wwwwww..K", ".K.wwkkww.K.", "..KwwRRwwK..", "..KwwwwwwK..", "...Kwggw K..".replace(" ", "."), "...KwwwwK...", "....KggK....", "....KwwK....", "", "g..........g", "", ""], "back": ["", "", "", ".....KK.....", ".....KK.....", "...g.KK.g...", ".....KK....."]})
eel_tail(body, 9, (7, 7, 7), EEL, EEL_BELLY, (0, 1, 0))
for side, sign in (("right", -1), ("left", 1)):
    tail = body.part(side + "_skirt", at=(sign * 3.5, 1, 4), turn=(20, 0, sign * 6))
    tail.box((-2.5, -13, 0), (5, 14, 1), TAILS, art={"back": [""] * 12 + [".KKK.", "..K.."]})
head = eel_head(body, 9, (0, 12, 0), 16)
lure = head.part("tail", at=(0, 8, -6), turn=(-40, 0, 0))
lure.box((-0.5, 0, -0.5), (1, 9, 1), EEL)
bulb = lure.part("lantern", at=(0, 9, 0), turn=(40, 0, 0))
bulb.box((-2, -2, -2), (4, 4, 4), Skin("#ffb347", "plain"), art={"sides": ["oOOo", "OYYO", "OYYO", "oOOo"], "top": ["oOOo", "OYYO", "OYYO", "oOOo"], "bottom": ["oOOo", "OYYO", "OYYO", "oOOo"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 7, 11, 0), turn=(-56 if sign < 0 else -20, 0, sign * 16))
    arm.box((-2, -9, -2), (4, 10, 4), TAILS, art={"sides": [""] * 9 + ["wwww"]})
    arm.box((-1.5, -12, -2), (3, 3, 4), SHIRT)

arcade_high_note = Shape("arcade_high_note", PALETTE, glow="cCyYlV")
body = arcade_high_note.part("body", at=(0, 17, 0), turn=(6, 0, 0))
body.box((-4, 0, -3), (8, 11, 6), GOWN, art={"front": ["..llll..", "..lTTl..", "g..ll..g", ".g....g.", "..gggg..", "...VV...", "........", "...VV...", "", "gggggggg"]})
gown = body.part("wisp", at=(0, 1, 0), turn=(6, 0, 0))
gown.box((-5, -7, -4), (10, 8, 8), GOWN, art={"sides": ["", "g........g", "", "..g....g..", "", "", "VvVvVvVvVv"]})
low = gown.part("wisp_middle", at=(0, -6, 0), turn=(10, 0, 0))
low.box((-6, -5, -5), (12, 5, 10), GOWN, art={"sides": ["", "", "V..V..V..V..", "vV.vV.vV.vV.", "v.vv.vv.vv.v"]})
tip = low.part("wisp_tip", at=(0, -4, 0), turn=(24, 0, 0))
tip.box((-2, -7, -2), (4, 7, 4), GHOST, art={"front": [".ll.", ".TT."] * 3})
tip.box((-4, -10, 0), (8, 4, 1), FIN, art={"front": ["V..VV..V"], "back": ["V..VV..V"]})
head = eel_head(body, 8, (0, 11, 0), 24)
for n, x in enumerate((-3, 0, 3)):
    feather = head.part(f"feather_{n}", at=(x, 7, 1), turn=(-22, 0, x * 7))
    feather.box((-1, 0, -0.5), (2, 9 if x == 0 else 7, 1), SILK, art={"front": ["mm", "", "m.", ".m"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5, 10, 0), turn=(-50, 0, sign * 22))
    arm.box((-1, -8, -1), (2, 9, 2), GHOST)
    arm.box((-1.5, -11, -1.5), (3, 5, 3), SHIRT)
arm = body.part("fan", at=(5, 3, -5), turn=(-20, 0, 0))
arm.box((-4, 0, 0), (8, 6, 1), SILK, art={"front": ["WmWmWmWm", "", ".W.mm.W.", "..WmmW..", "...GG...", "...GG..."], "back": ["WmWmWmWm", "", ".W.mm.W."]})

