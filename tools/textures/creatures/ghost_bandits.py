"""Ghost Bandits: robbers who died on the job and never handed in the loot. Pale teal, legless, torn at the hem."""

from drawing import Skin
from .shape import Shape

PALE = Skin("#a9dcd6", "hide", 0.8)
MIST = Skin("#7fc4c4", "cloth")
FAINT = Skin("#5fa9b3", "cloth")
JACKET = Skin("#33636f", "cloth")
COAT = Skin("#274a63", "cloth")
CAPE = Skin("#1d3650", "cloth")
FELT = Skin("#1b2b3d", "cloth")
SCARF = Skin("#b0455f", "cloth")
STEEL = Skin("#c3dfe6", "metal")
BRASS = Skin("#c9a553", "metal")
WOOD = Skin("#5d4a45", "wood")
SACK = Skin("#8a8262", "cloth")
WAIST = Skin("#6b4a6e", "cloth")

PALETTE = {"k": "#0c1c26", "K": "#16323c", "e": "#9dfff0", "E": "#f2fffb", "t": "#4f939c", "l": "#d3f5ef", "r": "#7c2b43",
           "R": "#d8708a", "g": "#e3c56b", "G": "#8d6d2c", "s": "#e6f6f8", "S": "#7f9aa6", "n": "#3c2f33", "o": "#ffd27a",
           "O": "#fff3cf", "d": "#122a38", "p": "#a578ab", "b": "#6a6248", "w": "#e8e2cc"}


def hem(part, width, depth, length, skin, at, inner=FAINT):
    """What a ghost has for legs: a skirt of mist that thins out to a trailing tip."""
    tears = {side: [""] * (length - 2) + [("tt." * 6)[:size], (".t." * 6)[:size]]
             for side, size in (("front", width), ("back", width), ("left", depth), ("right", depth))}
    wisp = part.part("wisp", at=at, turn=(10, 0, 0))
    wisp.box((-width / 2, -length, -depth / 2), (width, length, depth), skin, art=tears)
    middle = wisp.part("wisp_middle", at=(0, -length + 1, 0), turn=(16, 0, 0))
    middle.box((-(width - 3) / 2, -4, -(depth - 1) / 2), (width - 3, 4, depth - 1), inner)
    tip = middle.part("wisp_tip", at=(0, -3, 0), turn=(24, 0, 0))
    tip.box((-1, -5, -1), (2, 5, 2), MIST, art={"sides": ["", "", "l.", ".l", "l."]})


ghost_cutthroat = Shape("ghost_cutthroat", PALETTE, glow="eE")
body = ghost_cutthroat.part("body", at=(0, 12, 0), turn=(20, 0, 0))
body.box((-3.5, 0, -2), (7, 8, 4), JACKET, art={
    "front": ["l.....l", ".l...l.", "..l.l..", "...l...", "..KKK..", "...K...", "nnnnnnn", "nngGnnn"],
    "back": ["", "", "..K....", "...K...", "....K..", "", "nnnnnnn", "nnnnnnn"], "left": [""] * 6 + ["nnnn"] * 2,
    "right": [""] * 6 + ["nnnn"] * 2})
body.box((2.5, -2, -3), (3, 4, 3), Skin("#7a5a3c", "cloth"), art={"front": ["ngn", "...", ".g."]})
hem(body, 7, 5, 6, JACKET, (0, 1, 0))
head = body.part("head", at=(0, 8, -0.5), turn=(-16, 0, 0))
head.box((-3.5, 0, -4), (7, 7, 7), PALE, art={"front": ["", "", ".kk.kk.", "kEekEek", ".kk.kk."]})
head.box((-3.5, -0.5, -4), (7, 3, 7), SCARF, art={"front": ["R..R..R", ".rRrRr.", "..r.r.."], "left": ["R..R..R", ".r..r.."],
                                                  "right": ["R..R..R", ".r..r.."]}, inflate=0.35)
head.box((-3.5, 5, -4), (7, 3, 8), JACKET, art={"front": ["", "K.....K", "KKKKKKK"]}, inflate=0.6)
head.box((-3.5, 0, 1), (7, 6, 3), JACKET, inflate=0.55)
head.box((-2.5, 8, -2), (5, 2, 6), JACKET, inflate=0.2)
peak = head.part("tail", at=(0, 9.5, 3), turn=(48, 0, 0))
peak.box((-1.5, -8, -1), (3, 8, 2), JACKET, art={"back": ["", "", ".K.", "", "K..", "", ".K.", "K.K"]})
for x, turn in ((-1.5, -14), (1.5, 18)):
    knot = head.part("knot" + ("_right" if x < 0 else "_left"), at=(x, 1.5, 3.8), turn=(34, 0, -turn))
    knot.box((-1, -6, 0), (2, 6, 1), SCARF, art={"back": ["", "R.", ".R", "", "r.", ".r"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 4, 7, 0), turn=(-48, sign * -8, sign * 10))
    arm.box((-1.5, -5, -1.5), (3, 6, 3), JACKET, art={"sides": ["", "", "", "", "K.K", ".K."]})
    arm.box((-1, -9, -1), (2, 5, 2), PALE)
    knife = arm.part(side + "_knife", at=(0, -9, 0), turn=(-58 if sign < 0 else 62, 0, 0))
    knife.box((-0.5, -1, -2.5), (1, 1, 5), BRASS)
    knife.box((-0.5, 0, -0.5), (1, 3, 1), WOOD)
    knife.box((-0.5, -8, -1), (1, 7, 2), STEEL, art={"left": ["sS"] * 6 + ["s."], "right": ["Ss"] * 6 + [".s"]})
    knife.box((-0.5, -10, 0 if sign < 0 else -1), (1, 2, 1), STEEL)

ghost_highwayman = Shape("ghost_highwayman", PALETTE, glow="eEoO")
body = ghost_highwayman.part("body", at=(0, 15, 0), turn=(6, 0, 0))
body.box((-4, 0, -2.5), (8, 11, 5), COAT, art={
    "front": ["..lllll.", "..tltlt.", "...lll..", "g.KtltKg", "..KlllK.", "g.KtltKg", "..KlllK.", "g.KKKKKg", "nnnnnnnn", "nnngGnnn", "g......g"],
    "back": [""] * 8 + ["nnnnnnnn", "nnnnnnnn"], "left": [""] * 8 + ["nnnnn"] * 2, "right": [""] * 8 + ["nnnnn"] * 2})
strap = body.part("strap", at=(0, 5.5, -2.6), turn=(0, 0, 38))
strap.box((-6, -1, -0.5), (12, 2, 1), Skin("#4a3830", "cloth"), art={"front": ["g..g..g..g..", ""]})
hem(body, 9, 6, 9, COAT, (0, 1, 0))
for side, sign in (("right", -1), ("left", 1)):
    skirt = body.part(side + "_skirt", at=(sign * 4, 2, 0), turn=(6, 0, sign * 16))
    skirt.box((-1.5, -10, -3.5), (3, 11, 7), COAT, art={"front": ["g..", "", "g..", "", "", "", "", "", "", "t.t", ".t."],
                                                       "left": [""] * 9 + ["t..t..t", ".t..t.."], "right": [""] * 9 + ["t..t..t", ".t..t.."]})
cape = body.part("tail", at=(0, 10, 2.8), turn=(12, 0, 0))
cape.box((-6, -17, 0), (12, 18, 1), CAPE, art={"back": [""] * 5 + ["...t........", "....t..K....", ".......K....", "", ".K..........", "..K.....t...",
                                                             ".........t..", "", "..t.........", "...t....K...", "K..K...K..K.", "tt.tt.t.tt.t", ".t..t.t..t.."]})
body.box((-6, 8, -3.5), (12, 3, 7), CAPE, art={"front": ["ggg......ggg", "...g....g...", ""]}, inflate=0.3)
for x in (-4.5, 1.5):
    collar = body.part("collar" + ("_right" if x < 0 else "_left"), at=(x + 1.5, 11, 0.5), turn=(-6, 0, -10 if x > 0 else 10))
    collar.box((-1.5, 0, -3), (3, 5, 6), CAPE, art={"front": ["g..", ".g."]})
head = body.part("head", at=(0, 11, 0), turn=(-4, 0, 0))
head.box((-3.5, 0, -3.5), (7, 8, 7), PALE, art={"front": ["", "", "kkkkkkk", "kEekEek", "kkkkkkk", "..tkt..", ".KKKKK.", "...K..."]})
head.box((-1, -2, -4), (2, 3, 1), PALE, art={"front": ["K.", ".K", "K."]})
hat = head.part("hat", at=(0, 7, 0), turn=(-7, 0, 5))
hat.box((-3.5, 0, -3.5), (7, 4, 7), FELT, art={"sides": ["", "", "ggggggg"]}, inflate=0.2)
for name, at, turn, size in (("brim_back", (0, 0.5, 3.4), (-32, 0, 0), 12), ("brim_right", (-1.8, 0.5, -1.4), (-32, 122, 0), 12),
                             ("brim_left", (1.8, 0.5, -1.4), (-32, -122, 0), 12)):
    brim = hat.part(name, at=at, turn=turn)
    brim.box((-size / 2, 0, 0), (size, 5, 1), FELT, art={"back": ["g" * size], "front": ["g" * size]})
plume = hat.part("left_ear", at=(4, 3, 2), turn=(-34, 0, -26))
plume.box((-0.5, 0, -1.5), (1, 9, 3), Skin("#cfeeea", "wool"), art={"left": ["l..", ".l.", "", "t..", ".t."], "right": ["..l", ".l.", "", "..t", ".t."]})
arm = body.part("right_arm", at=(-5.5, 9, 0), turn=(-58, -8, 0))
arm.box((-2, -7, -2), (4, 8, 4), COAT)
arm.box((-2, -8, -2), (4, 3, 4), CAPE, art={"sides": ["gggg", "", "g..g"]}, inflate=0.4)
arm.box((-1, -10, -1), (2, 2, 2), PALE)
gun = arm.part("gun", at=(0, -10, 0), turn=(0, 0, 0))
gun.box((-1, -1, 0), (2, 3, 4), WOOD)
gun.box((-1, -9, -1), (2, 9, 2), WOOD, art={"sides": ["gg", "", "", "gg", "", "", "gg"]})
gun.box((-0.5, -12, -0.5), (1, 5, 1), BRASS)
gun.box((-1.5, -14, -1.5), (3, 3, 3), BRASS)
gun.box((-2.5, -16, -2.5), (5, 2, 5), BRASS, art={"bottom": ["ggggg", "gkkkg", "gkokg", "gkkkg", "ggggg"]})
arm = body.part("left_arm", at=(5.5, 9, 0), turn=(-46, 30, 0))
arm.box((-2, -7, -2), (4, 8, 4), COAT)
arm.box((-2, -8, -2), (4, 3, 4), CAPE, art={"sides": ["gggg", "", "g..g"]}, inflate=0.4)
arm.box((-1, -10, -1), (2, 2, 2), PALE)

ghost_fence = Shape("ghost_fence", PALETTE, glow="eEoO")
body = ghost_fence.part("body", at=(0, 9, 0), turn=(16, 0, 0))
body.box((-5, 0, -4), (10, 9, 8), WAIST, art={
    "front": ["p...ll...p", ".p..tt..p.", "..p.ll.p..", "...pggp...", "....p.....", "...pggp...", "....p.....", "...pggp...", "nnnnnnnnnn"]})
for x in (-6, 3):
    lapel = ["K..", "Kg.", "K.o", "KgO", "K.o", "Kg.", "KOo", "K.g", "Ko.", "t.t"]
    body.box((x, -1, -5), (3, 10, 2), JACKET, art={"front": lapel if x > 0 else [row[::-1] for row in lapel]})
body.box((-6, -1, -3), (12, 10, 8), JACKET, art={"back": [""] * 9 + ["tt.t.tt.t.tt"], "left": [""] * 9 + ["t.tt.t.t"], "right": [""] * 9 + ["t.tt.t.t"]})
hem(body, 10, 7, 5, JACKET, (0, 0.5, 0.5))
sack = body.part("sack", at=(1, 5, 2.6), turn=(-8, 0, 9))
sack.box((-7, -4, 0), (14, 12, 9), SACK, art={"back": ["", "", "", "...bbbbb......", "...b.wwb......", "...bw.wb..b...", "...bbbbb...b..", "....b...b.....", "", "..b...........", "...b......b..."],
                                            "left": ["", "", "..b......", "...b.....", "", "......b..", ".....b..."]})
sack.box((-5, 8, 1), (10, 3, 7), SACK, art={"sides": ["bbbbbbbbbb", "nnnnnnnnnn"]}, inflate=0.1)
sack.box((-6, -6, 1), (12, 2, 7), SACK)
candle = sack.part("candlestick", at=(-3, 10, 4), turn=(8, 0, 20))
candle.box((-0.5, 0, -0.5), (1, 6, 1), BRASS)
candle.box((-2.5, 4, -0.5), (5, 1, 1), BRASS)
for x in (-2.5, -0.5, 1.5):
    candle.box((x, 5 if x != -0.5 else 6, -0.5), (1, 3, 1), Skin("#efe8cf", "plain"), art={"sides": ["o"], "top": ["O"]})
frame = sack.part("painting", at=(3, 9, 5), turn=(-10, 16, -14))
frame.box((-3, 0, -0.5), (7, 8, 1), BRASS, art={"front": ["", ".KKKKK.", ".KwwKK.", ".KkwKK.", ".KwwwK.", ".KKwKK."], "back": ["", ".nnnnn.", ".nnnnn.", ".nnnnn."]})
hilt = sack.part("hilt", at=(0, 10, 2), turn=(-12, 0, -4))
hilt.box((-0.5, 0, -0.5), (1, 6, 1), STEEL)
hilt.box((-2.5, 5, -0.5), (5, 1, 1), BRASS)
hilt.box((-0.5, 6, -0.5), (1, 3, 1), WOOD)
head = body.part("head", at=(0, 9, -3), turn=(-16, 0, 0))
head.box((-4, -1, -6), (8, 7, 7), PALE, art={"front": ["", ".kk..ggg", "kEek.gOg", ".kk..ggg", "", ".KKKKKK.", "..l..l.."]})
head.box((-1, 0, -9), (2, 3, 3), PALE, art={"left": ["", "", "tt."], "right": ["", "", ".tt"]})
head.box((-4, -3, -5), (8, 3, 5), Skin("#d3e8e2", "wool"))
head.box((-4, 5, -5), (8, 3, 7), FELT, art={"sides": ["", "", "tttttttt"]}, inflate=0.5)
head.box((-4, 5, -8), (8, 1, 3), FELT)
arm = body.part("right_arm", at=(-6, 7, -1), turn=(-62, 12, 0))
arm.box((-2, -6, -2), (4, 7, 4), JACKET)
arm.box((-1.5, -9, -1.5), (3, 3, 3), PALE)
for x in (-1.5, 0.5):
    arm.box((x, -12, -1.5), (1, 3, 1), PALE)
arm = body.part("left_arm", at=(6, 7, -1), turn=(-76, -6, 0))
arm.box((-2, -6, -2), (4, 7, 4), JACKET)
arm.box((-1.5, -8, -1.5), (3, 2, 3), PALE)
lamp = arm.part("lamp", at=(0, -8, 0), turn=(76, 0, 0))
lamp.box((-0.5, -3, -0.5), (1, 3, 1), BRASS)
lamp.box((-2, -4, -2), (4, 1, 4), BRASS)
lamp.box((-1.5, -8, -1.5), (3, 4, 3), Skin("#ffd27a", "plain"), art={"sides": ["ooo", "oOo", "OOO", "oOo"]})
lamp.box((-2, -9, -2), (4, 1, 4), BRASS)
