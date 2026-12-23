"""The friendly faces of the Crawl: the guide, the two traders and the pet."""

from drawing import Skin
from .shape import Shape

WAX = Skin("#efe2bd", "plain")
WAX_DRIP = Skin("#fbf3d8", "plain")
COAT = Skin("#6b4a3a", "cloth")
APRON = Skin("#d8cfb8", "cloth")
BRASS = Skin("#c99a3b", "metal")
FLAME = Skin("#ff9d2e", "plain")

PALETTE = {"k": "#1b1622", "w": "#fbf5e4", "f": "#ffb02e", "F": "#fff0a0", "o": "#ff7a1e", "h": "#d8c48e", "b": "#4a3228",
           "n": "#c99a3b", "a": "#b8ad92", "p": "#3f6fd0", "q": "#2a9aa8", "r": "#c23a3a", "s": "#8f2f3a", "g": "#5c7a3a",
           "y": "#ffd84a", "e": "#86a84c", "t": "#f0e8d0", "m": "#7a2440", "c": "#e06a8a", "i": "#8a8f9c", "d": "#33222a"}

wick = Shape("wick", PALETTE, glow="fFo")
body = wick.part("body", at=(0, 11, 0))
body.box((-4, -9, -3), (8, 10, 6), COAT, inflate=0.6)
body.box((-3, -8, -4), (6, 14, 1), APRON, art={"front": ["n....n", "......", "......", "......", ".aaaa.", ".a..a.", ".aaaa."]})
body.box((-4, 1, -3), (8, 8, 6), COAT, art={"back": ["", "", "", "", "", "tttttttt", "...tt..."]})
body.box((-4, 7, -3), (8, 2, 6), APRON, inflate=0.5)
head = body.part("head", at=(0, 9, 0))
head.box((-3, 0, -3), (6, 8, 6), WAX, art={"front": ["h.h..h", "h....h", "bb..bb", ".k..k.", ".k..k.", "......", ".k..k.", "..kk.."]}, inflate=0.4)
head.box((-4, 7, -4), (8, 2, 8), WAX_DRIP)
head.box((-4, 3, -4), (2, 4, 2), WAX_DRIP)
head.box((3, 1, -2), (1, 6, 2), WAX_DRIP)
head.box((-2, 4, 3), (2, 3, 1), WAX_DRIP)
head.box((-0.5, 9, -0.5), (1, 1, 1), Skin("#2c2420"))
flame = head.part("flame", at=(0, 10, 0))
flame.box((-1.5, 0, -1.5), (3, 3, 3), FLAME, art={"sides": ["off", "ofF", "oFF"], "top": ["ofo", "fFf", "ofo"], "bottom": ["ofo", "fFf", "ofo"]})
flame.box((-0.5, 3, -0.5), (1, 2, 1), FLAME, art={"sides": ["o", "f"], "top": ["o"]})
arm = body.part("right_arm", at=(-5, 7, 0), turn=(-42, 0, 4))
arm.box((-2, -8, -1.5), (3, 9, 3), COAT, art={"sides": [""] * 6 + ["nnn"]})
arm.box((-1.5, -10, -1), (2, 2, 2), WAX)
lantern = arm.part("lantern", at=(-0.5, -10, 0), turn=(42, 0, 0))
lantern.box((-0.5, -2, -0.5), (1, 2, 1), BRASS)
lantern.box((-1.5, -6, -1.5), (3, 4, 3), FLAME, art={"sides": ["nnn", "fFf", "oFo", "nnn"], "top": ["nnn"] * 3, "bottom": ["nnn"] * 3})
arm = body.part("left_arm", at=(5, 7, 0), turn=(-12, 0, -4))
arm.box((-1, -8, -1.5), (3, 9, 3), COAT, art={"sides": [""] * 6 + ["nnn"]})
arm.box((-0.5, -10, -1), (2, 2, 2), WAX)
towel = arm.part("towel", at=(0.5, -5, -1.5))
towel.box((-2, -5, -1), (4, 6, 1), Skin("#e8e4da", "cloth"), art={"front": ["", "", "", "rrrr", "", "rrrr"]})
for side, x in (("right", -2), ("left", 2)):
    wick.part(side + "_leg", at=(x, 3, 0)).box((-1.5, -3, -3), (3, 3, 5), Skin("#33241f"), art={"front": ["", ".n."]})

FEATHER = Skin("#23232e", "wool")
SHEEN = Skin("#27406b", "wool")
WHITE = Skin("#e9e6de", "wool")
BEAK = Skin("#3a3a42", "metal")
SHAWL = Skin("#8f2f4a", "cloth")
PACK = Skin("#8a5a32", "wood")
SCALY = Skin("#4a4650")

madam_pica = Shape("madam_pica", PALETTE, glow="fF")
body = madam_pica.part("body", at=(0, 7, 0), turn=(22, 0, 0))
body.box((-4, 0, -4), (8, 11, 7), FEATHER)
body.box((-3, 0, -5), (6, 7, 2), WHITE, art={"front": ["......", "......", "a....a", "......", ".a..a."]})
body.box((-5, 7, -5), (10, 5, 9), SHAWL, art={"sides": ["", "nsnsnsnsns", "", "s.s.s.s.s.", "n.n.n.n.n."]}, inflate=0.3)
body.box((-1, 6, -6), (2, 2, 1), BRASS, art={"front": ["yn", "nn"]})
head = body.part("head", at=(0, 12, -2), turn=(-22, 0, 0))
head.box((-3, 0, -4), (6, 6, 6), FEATHER, art={"front": ["......", "......", "ww..ww", "wk..kw", "......"],
                                               "right": ["", "", "...pp."], "left": ["", "", ".pp..."]})
head.box((-1, 1, -10), (2, 2, 6), BEAK)
head.box((-0.5, 0, -8), (1, 1, 4), BEAK)
head.box((-3.5, 4, -4.5), (7, 3, 7), SHAWL, art={"front": ["n.n.n.n", ".......", "sssssss"]}, inflate=0.1)
head.box((-2, 0.5, 2), (4, 3, 2), SHAWL)
spectacle = head.part("spectacle", at=(2.2, 2.5, -4.2))
spectacle.box((-1.5, -1.5, -0.6), (3, 3, 1), BRASS, art={"front": ["nyn", "yFy", "nyn"]})
pack = body.part("pack", at=(0, 1, 4), turn=(-10, 0, 0))
pack.box((-5, 0, 0), (10, 12, 6), PACK, art={"back": ["", "nnnnnnnnnn", "", "....yy....", "....nn....", "", "", "nnnnnnnnnn"]})
pack.box((-6, 11, 0), (12, 4, 5), Skin("#5a7a5c", "cloth"), art={"back": ["", "ssssssssssss"]})
pack.box((-7, 2, 1), (2, 5, 4), Skin("#a4503a", "cloth"))
pack.box((5, 1, 1), (3, 3, 3), Skin("#5f8f9c", "metal"))
lamp = pack.part("lamp", at=(6.5, 12, 1))
lamp.box((-0.5, -2, -0.5), (1, 3, 1), BRASS)
lamp.box((-1.5, -6, -1.5), (3, 4, 3), FLAME, art={"sides": ["nnn", "fFf", "fFf", "nnn"], "top": ["nnn"] * 3, "bottom": ["nnn"] * 3})
tail = body.part("tail", at=(0, 1, 3), turn=(-24, 0, 0))
tail.box((-2, -1, 0), (4, 1, 10), SHEEN, art={"top": ["pq..", ".pq.", "..pq", "pq..", ".pq.", "..pq", "pq..", ".pq."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5, 9, -1), turn=(-26, 0, sign * -6))
    arm.box((-2 if sign < 0 else 0, -9, -2), (2, 10, 5), SHEEN, art={"sides": ["", "", "", "ppppp", ".....", "q.q.q", ".....", "wwwww", "wwwww"]})
    leg = madam_pica.part(side + "_leg", at=(sign * 2, 8, 0))
    leg.box((-0.5, -7, -0.5), (1, 7, 1), SCALY)
    leg.box((-1.5, -8, -3), (3, 1, 4), SCALY, art={"top": ["i.i", "...", "...", "..."]})

TOAD = Skin("#6f8a3e")
BELLY = Skin("#cfc88e")
WAISTCOAT = Skin("#b06a24", "cloth")
FELT = Skin("#3c2f45", "cloth")

uncle_gullet = Shape("uncle_gullet", PALETTE)
body = uncle_gullet.part("body", at=(0, 4, 0))
body.box((-7, 0, -5), (14, 11, 11), TOAD, art={"back": ["", "..e.....g.....", "......g....e..", "", "...g......e...", "", "......e......."]})
body.box((-6, 0, -7), (12, 9, 2), BELLY, art={"front": ["", "", "....g..g....", "", "", "...a....a..."]})
body.box((-7, 1, -5), (14, 8, 11), WAISTCOAT, art={"back": ["ssssssssssssss", "", "", ".....nnnn.....", ".....n..n....."]}, inflate=0.4)
for x in (-7.2, 3.2):
    body.box((x, 1, -7.6), (4, 8, 3), WAISTCOAT, art={"front": ["n..n", "....", ".nn.", "....", "....", ".nn."]})
body.box((-1, 3, -7.4), (2, 1, 1), BRASS)
body.box((-3, 2, -7.3), (6, 1, 1), BRASS)
head = body.part("head", at=(0, 10, -1))
head.box((-7, 0, -6), (14, 6, 10), TOAD, art={"front": ["..............", "....g....g....", "..............", "kkkkkkkkkkkkkk", "tttttttttttttt"],
                                              "left": ["", "", "", "kkkkkk", "tttttt"], "right": ["", "", "", "....kkkkkk", "....tttttt"]})
head.box((-6, -2, -7), (12, 3, 8), BELLY, art={"front": ["", "...a....a..."]})
for sign in (-1, 1):
    head.box((-6 if sign < 0 else 2, 5, -5), (4, 4, 4), TOAD, art={"front": ["gggg", "yyyy", "kkkk", "yyyy"]}, inflate=0.1)
hat = head.part("hat", at=(0, 6, 1), turn=(-8, 0, 8))
hat.box((-4, 0, -3), (8, 1, 7), FELT)
hat.box((-2.5, 1, -1.5), (5, 5, 4), FELT, art={"sides": ["", "", "", "rrrrr"]})
hat.box((2, 1, -2), (1, 4, 1), Skin("#e8e4da"))
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 7, 8, -1), turn=(-34, 0, sign * -12))
    x = -3 if sign < 0 else 0
    arm.box((x, -8, -2), (3, 9, 4), TOAD)
    arm.box((x, -2, -2), (3, 3, 4), Skin("#e8e0cc", "cloth"), inflate=0.3)
    arm.box((x - 0.5, -10, -3), (4, 2, 5), TOAD, art={"front": ["", "t.t."]})
    leg = uncle_gullet.part(side + "_leg", at=(sign * 5, 4, 1))
    leg.box((-3, -3, -4), (6, 6, 8), TOAD)
    leg.box((-3, -4, -7), (6, 1, 9), Skin("#5b7434"), art={"top": ["t.tt.t"]})

CRATE = Skin("#9a5f34", "wood")
GUMS = Skin("#7a2440", "plain")

boxling = Shape("boxling", PALETTE, glow="yF")
body = boxling.part("body", at=(0, 3, 0))
body.box((-6, 0, -5), (12, 6, 10), CRATE, art={
    "front": ["nnnnnnnnnnnn", "n..........n", "n..........n", "n...cccc...n", "n..........n", "nnnnnnnnnnnn"],
    "back": ["nnnnnnnnnnnn", "n....nn....n", "n....nn....n", "n....nn....n", "n....nn....n", "nnnnnnnnnnnn"],
    "left": ["nnnnnnnnnn", "n........n", "n........n", "n........n", "n........n", "nnnnnnnnnn"],
    "right": ["nnnnnnnnnn", "n........n", "n........n", "n........n", "n........n", "nnnnnnnnnn"],
    "top": ["dddddddddddd", "dmmmmmmmmmmd", "dmmccccccmmd", "dmccccccccmd", "dmmccccccmmd", "dmmmccccmmmd"] + ["dmmmmmmmmmmd"] * 3 + ["dddddddddddd"]})
for x in (-5, -2, 1, 4):
    body.box((x, 5.4, -5.2), (1, 2, 1), Skin("#f4ecd2", "plain"))
eyes = body.part("eyes", at=(0, 5.5, -2))
for x in (-4, 1):
    eyes.box((x, 0, -1), (3, 3, 2), Skin("#f6efd8", "plain"), art={"front": ["wyy", "yky", "yky"] if x < 0 else ["yyw", "yky", "yky"]})
lid = body.part("lid", at=(0, 6, 5), turn=(-24, 0, 0))
lid.box((-6, 0, -10), (12, 3, 10), CRATE, art={
    "front": ["nnnnnnnnnnnn", "n....nn....n", "nnnnnyynnnnn"], "back": ["nnnnnnnnnnnn", "n..........n", "nnnnnnnnnnnn"],
    "left": ["nnnnnnnnnn", "n........n", "nnnnnnnnnn"], "right": ["nnnnnnnnnn", "n........n", "nnnnnnnnnn"],
    "top": ["nnnnnnnnnnnn", "n....nn....n", "n....nn....n", "n....nn....n", "n....nn....n", "n....nn....n", "n....nn....n", "n....nn....n", "n....nn....n", "nnnnnnnnnnnn"],
    "bottom": ["dddddddddddd"] + ["dmmmmmmmmmmd"] * 8 + ["dddddddddddd"]}, inflate=0.1)
for x in (-4, 0, 3):
    lid.box((x, -1.6, -10), (1, 2, 1), Skin("#f4ecd2", "plain"))
lid.box((-1.5, 3, -6), (3, 1, 3), BRASS)
tail = body.part("tail", at=(0, 3, 5), turn=(30, 0, 0))
tail.box((-0.5, -0.5, 0), (1, 1, 5), Skin("#c23a3a", "cloth"))
tail.box((-1.5, -1, 4), (3, 2, 2), Skin("#e0a030", "wool"))
for side, x in (("right", -4), ("left", 4)):
    for place, z in (("front", -3), ("hind", 3)):
        boxling.part(f"{side}_{place}_leg", at=(x, 3, z)).box((-1.5, -3, -1.5), (3, 3, 3), Skin("#6b3f24"), art={"front": ["", "", "t.t"]})
