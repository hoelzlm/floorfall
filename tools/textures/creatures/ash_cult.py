"""Cult of the Ashen Lamp: soot, wax and iron, and somewhere on each of them a flame that is looked after too well."""

from drawing import Skin
from .shape import Shape

ASH = Skin("#8b8587", "cloth")
SOOT = Skin("#4a4448", "cloth")
CHAR = Skin("#2d282d", "cloth")
EMBER = Skin("#a33421", "cloth")
IRON = Skin("#3f3d45", "metal")
OLD_IRON = Skin("#5e5a60", "metal")
GOLD = Skin("#c98f34", "metal")
WAX = Skin("#ead9b0", "hide", 0.7)
SKIN = Skin("#b9a89c", "hide", 0.7)
BONE = Skin("#ded3c0", "cloth", 0.8)
FLAME = Skin("#ff9d2e", "plain")
WOOD = Skin("#54392c", "wood")
VOID = Skin("#15101a", "plain")

PALETTE = {"k": "#120d14", "K": "#2a2228", "f": "#ff8a1f", "F": "#ffd257", "W": "#fff6cc", "r": "#c23a1f", "R": "#6d1d14",
           "a": "#a9a2a3", "A": "#c9c2bf", "g": "#e2b04e", "G": "#80571c", "w": "#f5e8c6", "x": "#cdb88a", "s": "#77727a",
           "c": "#5c545a", "b": "#e8dfd0", "n": "#6f5b51"}

LAMP = ["kFFk", "fWWf", "FWWF", "fFFf", "kffk"]


def candle(part, x, y, z, high):
    part.box((x, y, z), (1, high, 1), WAX, art={"sides": ["w", "x"]})
    part.box((x, y + high, z), (1, 1, 1), FLAME, art={side: ["F"] for side in ("sides", "top")})


def lantern(part, y, size=4, high=5, metal=IRON):
    """A caged flame hanging from the pivot of a part."""
    half = size / 2
    part.box((-half - 0.5, y, -half - 0.5), (size + 1, 1, size + 1), metal)
    part.box((-half + 1, y + 1, -half + 1), (size - 2, 1, size - 2), metal)
    rows = [("k" + row[1:3].center(size - 2, "F") + "k") for row in LAMP][:high]
    part.box((-half, y - high, -half), (size, high, size), FLAME, art={"sides": rows, "bottom": ["f" * size] * size})
    part.box((-half - 0.5, y - high - 1, -half - 0.5), (size + 1, 1, size + 1), metal)


ashen_acolyte = Shape("ashen_acolyte", PALETTE, glow="fFW")
body = ashen_acolyte.part("body", at=(0, 3, 0), turn=(10, 0, 0))
body.box((-5, -1, -4), (10, 7, 8), ASH, art={side: ["", "", "", "", "c..c.c..c.", "cc.ccc.ccc", "KcKKcKKcKc"] if side in ("front", "back") else
                                            ["", "", "", "", "c..c.c..", "cc.ccc.c", "KcKKcKKc"] for side in ("front", "back", "left", "right")})
body.box((-4, 6, -3), (8, 8, 6), ASH, art={"front": ["...rr...", "...rr...", "...rr...", "..rFFr..", "..rFFr..", "...rr...", "nnnnnnnn", "...rr..."],
                                         "back": [""] * 6 + ["nnnnnnnn"], "left": [""] * 6 + ["nnnnnn"], "right": [""] * 6 + ["nnnnnn"]})
body.box((-1, -1, -5), (2, 8, 1), EMBER, art={"front": ["", "", "gg", "", "", "gg", "R.", ".R"]})
body.box((-5, 11, -4), (10, 3, 8), SOOT, art={"sides": ["", "", "c.c.c.c.c."]}, inflate=0.3)
candle(body, 3.5, 14, -1, 3)
candle(body, 4.2, 14, 1.2, 2)
candle(body, -4.8, 14, 0, 2)
head = body.part("head", at=(0, 14, -2), turn=(6, 0, 0))
head.box((-3.5, -1, -3), (7, 7, 6), VOID, art={"front": ["", "", ".ff.ff.", ".FW.WF.", "", "", ""]})
hood = [("right", -4.5, 2), ("left", 2.5, 2)]
for side, x, w in hood:
    head.box((x, -2, -5), (w, 9, 8), SOOT, art={"front": ["a."[:w], "a", "a", "a", "a", "a", "a"] if x > 0 else [".a"] * 7})
head.box((-4.5, 6, -5.5), (9, 2, 9), SOOT, art={"front": ["", "aaaaaaaaa"]})
head.box((-3.5, 7.6, -3), (7, 1, 6), SOOT)
head.box((-4.5, -2, 2), (9, 9, 2), SOOT)
pole = body.part("pole", at=(2.5, 5, 4), turn=(-10, 0, 0))
pole.box((-0.5, 0, 0), (1, 23, 1), WOOD, inflate=0.15)
bend = pole.part("pole_bend", at=(0, 23, 0.5), turn=(58, 10, 0))
bend.box((-0.5, -0.5, -0.5), (1, 11, 1), WOOD, inflate=0.15)
crook = bend.part("pole_crook", at=(0, 10.5, 0), turn=(42, 0, 0))
crook.box((-0.5, -0.5, -0.5), (1, 8, 1), WOOD, inflate=0.1)
lamp = crook.part("lamp", at=(0, 7, 0), turn=(-100, 0, 0))
lamp.box((-0.5, -3, -0.5), (1, 3, 1), OLD_IRON)
lantern(lamp, -5)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 4.5, 12, -1), turn=(-62, sign * 26, 0))
    arm.box((-1.5, -7, -2), (3, 8, 4), ASH, art={"sides": [""] * 6 + ["c.cc", "KKKK"]})
    arm.box((-1, -9, -1), (2, 2, 2), SKIN)
    leg = ashen_acolyte.part(side + "_leg", at=(sign * 2.2, 3, 0))
    leg.box((-1.5, -3, -3), (3, 3, 5), WOOD, art={"front": ["", "n.n"]})

lamp_zealot = Shape("lamp_zealot", PALETTE, glow="fFW")
body = lamp_zealot.part("body", at=(0, 13, 0), turn=(6, 0, 0))
body.box((-5, 0, -3.5), (10, 5, 7), CHAR, art={"front": ["", "", "nnnngGnnnn", "nnnnGgnnnn", ""]})
body.box((-7, 5, -5), (14, 10, 10), IRON, art={"front": ["s............s", "......ff......", ".....fFFf.....", ".....fWWf.....", "....kkkkkk....", "....k.kk.k....", "....kkkkkk....", "", "s............s"],
                                             "back": ["s............s", "", "..RR......RR..", "...RR....RR...", "....RR..RR....", ".....RRRR.....", "......RR......", "", "s............s"]})
body.box((-4, -9, -4), (8, 10, 1), EMBER, art={"front": ["", "", "...ff...", "..fFFf..", "..fWWf..", "..kkkk..", "", "R.R..R.R", "R.RR.RRR", ".R..R..R"]})
body.box((-4, -8, 3), (8, 9, 1), EMBER, art={"back": [""] * 6 + ["R.R..R.R", "R.RR.RRR", ".R..R..R"]})
for sign in (-1, 1):
    tasset = body.part("tasset" + ("_right" if sign < 0 else "_left"), at=(sign * 5, 2, 0), turn=(0, 0, sign * 10))
    tasset.box((-1, -7, -3.5), (2, 8, 7), CHAR, art={"left": ["", "", "", "", "", "c.c.c.c"], "right": ["", "", "", "", "", "c.c.c.c"]}, inflate=0.2)
head = body.part("head", at=(0, 15, 0), turn=(-6, 0, 0))
head.box((-3, 0, -3), (6, 1, 6), OLD_IRON, inflate=0.4)
flame = [".ffff.", "fFFFFf", "fFWWFf", "kWWWWk", "FkWWkF", "FWWWWF", "fFkkFf", ".ffff."]
head.box((-2.5, 1, -2.5), (5, 7, 5), FLAME, art={"sides": ["ffFff", "fFWFf", "kFWFk", "FkWkF", "FWWWF", "FkkkF", "fFFFf"], "top": ["fffff", "fFFFf", "fFWFf", "fFFFf", "fffff"]})
for x in (-4, 3):
    for z in (-4, 3):
        head.box((x, 0.5, z), (1, 8, 1), IRON)
for x, z, w, d in ((-0.5, -4, 1, 1), (-0.5, 3, 1, 1), (-4, -0.5, 1, 1), (3, -0.5, 1, 1)):
    head.box((x, 5.5, z), (w, 3, d), IRON)
head.box((-4.5, 8, -4.5), (9, 2, 9), IRON, art={"sides": ["", "s.s.s.s.s"]})
head.box((-3, 10, -3), (6, 2, 6), IRON)
head.box((-1, 12, -1), (2, 2, 2), OLD_IRON)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 8, 13, 0), turn=(-16 if sign < 0 else -10, 0, sign * -8))
    x = -4 if sign < 0 else 0
    arm.box((x, -7, -2.5), (4, 9, 5), CHAR)
    arm.box((x - (1.5 if sign < 0 else 0.5), 0, -3.5), (6, 4, 7), IRON, art={"sides": ["s.....s", "", "", "s.s.s.s"]}, inflate=0.2)
    candle(arm, x + 1, 4, -2, 3)
    candle(arm, x + 2.5, 4, 0.5, 2)
    arm.box((x - 0.5, -13, -3), (5, 6, 6), OLD_IRON, art={"sides": ["s....s", "", "k.kk.k"]})
    if sign < 0:
        chain = arm.part("chain", at=(-2, -13, 0), turn=(16, 0, 0))
        for n in range(2):
            chain.box((-0.5 - 0.5 * (n % 2), -2 * n - 2, -1 + 0.5 * (n % 2)), (1 + n % 2, 2, 2 - n % 2), OLD_IRON)
        lantern(chain, -5.5, 6, 5)
        chain.box((-1, -13.5, -1), (2, 2, 2), OLD_IRON)
    leg = lamp_zealot.part(side + "_leg", at=(sign * 3, 13, 0))
    leg.box((-2.5, -10, -2.5), (5, 10, 5), CHAR)
    leg.box((-2.5, -10, -3), (5, 6, 6), IRON, art={"front": ["s...s", "", "..s..", "..s.."]}, inflate=0.3)
    leg.box((-2.5, -13, -4.5), (5, 3, 7), OLD_IRON, art={"front": ["", "s.s.s"]}, inflate=0.2)

lamp_oracle = Shape("lamp_oracle", PALETTE, glow="fFW")
body = lamp_oracle.part("body", at=(0, 16, 0))
body.box((-3.5, 0, -2.5), (7, 10, 5), BONE, art={"front": ["g.....g", ".g...g.", "..gGg..", "...G...", "..fFf..", "..FWF..", "..fFf..", "...G...", "ggggggg", "GGGGGGG"],
                                               "back": [""] * 8 + ["ggggggg", "GGGGGGG"], "left": [""] * 8 + ["ggggg", "GGGGG"], "right": [""] * 8 + ["ggggg", "GGGGG"]})
body.box((-5.5, 7, -3.5), (11, 3, 7), EMBER, art={"sides": ["", "", "g.g.g.g.g.g"]}, inflate=0.2)
gown = body.part("wisp", at=(0, 0, 0), turn=(4, 0, 0))
gown.box((-4, -6, -3), (8, 6, 6), BONE, art={"front": ["...rr...", "...rr...", "...rr...", "...rr...", "...rr...", "...rr..."]})
low = gown.part("wisp_middle", at=(0, -5, 0), turn=(6, 0, 0))
low.box((-5, -6, -4), (10, 6, 8), BONE, art={"front": ["....rr....", "....rr....", "....rr....", "...gRRg...", "a..a..a..a", "cacacacaca"], "back": [""] * 4 + ["a..a..a..a", "cacacacaca"],
                                           "left": [""] * 4 + ["a..a..a.", "cacacaca"], "right": [""] * 4 + ["a..a..a.", "cacacaca"]})
ash = low.part("wisp_tip", at=(0, -5, 0), turn=(8, 0, 0))
ash.box((-4, -4, -3), (8, 4, 6), SOOT, art={"sides": ["", "c.c.c.c.", "f..f...f", "..f..f.."], "bottom": ["ffffffff", "fFFFFFFf", "fFWWWWFf", "fFWWWWFf", "fFFFFFFf", "ffffffff"]})
head = body.part("head", at=(0, 10, 0))
head.box((-1.5, 0, -1.5), (3, 2, 3), SKIN)
head.box((-3, 1, -3.5), (6, 8, 6), SKIN, art={"front": ["", "", "", "", "", "n....n", "..nn..", "......"]})
head.box((-3, 4, -3.5), (6, 3, 6), EMBER, art={"front": ["..FF..", ".FWWF.", "..FF.."], "left": ["R.R.R."], "right": ["R.R.R."]}, inflate=0.3)
head.box((-3.5, 7, -3.5), (7, 3, 7), BONE, art={"front": ["", "", "ggggggg"]}, inflate=0.5)
head.box((-3.5, -1, 1), (7, 9, 3), BONE, inflate=0.2)
for x in (-2, 1):
    head.box((x, -4, 2.5), (1, 5, 1), GOLD)
halo = head.part("halo", at=(0, 7, 5))
for n in range(8):
    ray = halo.part(f"ray_{n}", turn=(0, 0, 45 * n))
    ray.box((-3.5, 7, -0.5), (7, 2, 1), GOLD, art={"front": ["g.....g", "..GGG.."]})
    ray.box((-0.5, 9, -0.5), (1, 4 if n % 2 == 0 else 2, 1), GOLD, art={"sides": ["F", "f"]})
orbit = body.part("orbit", at=(0, 4, 0))
for n in range(4):
    spoke = orbit.part(f"orbit_{n}", at=(0, 0, 0), turn=(0, 90 * n, 0))
    bowl = spoke.part(f"bowl_{n}", at=(0, 0 if n % 2 else 3, -12))
    bowl.box((-1.5, 0, -1.5), (3, 1, 3), IRON)
    bowl.box((-2, 1, -2), (4, 1, 4), GOLD)
    bowl.box((-1, 2, -1), (2, 3, 2), FLAME, art={"sides": ["f.", "FF", "WF"], "top": ["fF", "Ff"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 4.5, 8, 0), turn=(-30, 0, sign * -34))
    arm.box((-1.5, -6, -2), (3, 8, 4), BONE)
    arm.box((-2, -11, -2.5), (4, 6, 6), BONE, art={"sides": ["", "", "", "gggggg", "rrrrrr"]})
    hand = arm.part(side + "_hand", at=(0, -11, -1), turn=(-26, 0, 0))
    hand.box((-1, -3, -1), (2, 3, 2), SKIN)
    hand.box((-1, -6, -1), (1, 3, 1), SKIN)
    hand.box((0.5, -5, -1), (1, 2, 1), SKIN)
