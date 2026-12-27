"""The Well Folk: whatever came up with the water when the village stopped looking down."""

from drawing import Skin

from .shape import Shape

OAK = Skin("#8a6238", "wood")
DARK_OAK = Skin("#5a3d24", "wood")
HOOP = Skin("#5d6670", "metal")
WATER = Skin("#2f86c0", "plain")
SLIME = Skin("#3f7f74", "hide", 0.9)
TOAD = Skin("#5f7a36", "hide", 1.2)
BELLY = Skin("#c9c48a", "hide", 0.8)
MOSS = Skin("#3f7a30", "wool", 1.3)
CAP = Skin("#b7402f", "hide", 0.7)
STALK = Skin("#e6dcbc", "plain")
MOURNING = Skin("#20242f", "cloth")
VEIL = Skin("#384657", "cloth", 0.8)
PALE = Skin("#b9d6d2", "hide", 0.7)
HAIR = Skin("#16323c", "wool")
ROPE = Skin("#b09a62", "cloth")

PALETTE = {"k": "#0c141c", "w": "#f0fbff", "e": "#7ff0e0", "E": "#e8fffb", "b": "#8fd6f2", "g": "#a6bf63", "y": "#ffd23a",
           "Y": "#fff0a0", "r": "#d8476a", "d": "#1b4f70", "s": "#d9f0f6"}


bucket_creeper = Shape("bucket_creeper", PALETTE, glow="eEb")
for place, z, forward in (("front", -3, -1), ("hind", 3, 1)):
    for side, sign in (("right", -1), ("left", 1)):
        leg = bucket_creeper.part(f"{side}_{place}_leg", at=(sign * 4, 7, z), turn=(forward * 16, 0, sign * -30))
        leg.box((-1, -5, -1), (2, 6, 2), SLIME)
        shin = leg.part(f"{side}_{place}_shin", at=(0, -5, 0), turn=(forward * -14, 0, sign * 30))
        shin.box((-0.5, -5, -0.5), (1, 6, 1), SLIME)
        shin.box((-1.5, -6, -2), (3, 1, 3), SLIME)
body = bucket_creeper.part("body", at=(0, 6, 0), turn=(0, 0, 0))
body.box((-5, 0, -5), (10, 10, 10), OAK, art={"sides": ["k..k..k..k", "k..k..k..k", "k..k..k..k", "k..k..k..k", "k..k..k..k",
                                                        "k..k..k..k", "k..k..k..k", "k..k..k..k", "k..k..k..k", "k..k..k..k"]})
for y in (1, 8):
    body.box((-5.5, y, -5.5), (11, 1, 11), HOOP)
head = body.part("head", at=(0, 9, 0))
head.box((-4, 0, -4), (8, 2, 8), WATER, art={"top": ["b.......", "..b..b..", "........", ".b....b.", "....b...", "..b.....",
                                                     "......b.", "........"]})
head.box((-4, 1, -5), (8, 5, 5), SLIME, art={"front": [".EE..EE.", "EEkEEkEE", ".EE..EE.", "........", ".kkkkkk."]})
handle = body.part("handle", at=(0, 9, 1), turn=(24, 0, 0))
for x in (-5.5, 4.5):
    handle.box((x, 0, -0.5), (1, 8, 1), HOOP)
handle.box((-5.5, 8, -0.5), (11, 1, 1), HOOP)
handle.box((-2, 7.5, -1), (4, 2, 2), DARK_OAK)
tail = body.part("tail", at=(0, 6, 5), turn=(20, 0, 0))
tail.box((-1.5, -8, 0), (3, 8, 1), SLIME, art={"back": ["", "", ".b.", "", "b..", "", ".b.", "..b"]})

mossback_toad = Shape("mossback_toad", PALETTE, glow="yY")
for side, sign in (("right", -1), ("left", 1)):
    front = mossback_toad.part(side + "_front_leg", at=(sign * 9, 10, -7), turn=(0, 0, sign * -10))
    front.box((-2.5, -9, -2.5), (5, 10, 5), TOAD)
    front.box((-3.5, -10, -6), (7, 2, 8), TOAD, art={"top": ["", "k..k..k"]})
    hind = mossback_toad.part(side + "_hind_leg", at=(sign * 11, 9, 7))
    hind.box((-3.5, -6, -6), (7, 9, 11), TOAD, art={"sides": ["", "", "..gg..", "..gg.."]})
    hind.box((-3, -9, -9), (6, 3, 12), TOAD, art={"top": ["k.k.k."]})
body = mossback_toad.part("body", at=(0, 4, 0), turn=(-8, 0, 0))
body.box((-10, 0, -10), (20, 13, 21), TOAD, art={"left": ["", "..g.....k....g.......", "", ".....g......g........"],
                                                 "right": ["", "....g....k.....g.....", "", "..g......g..........."]})
body.box((-9, -1, -11), (18, 5, 14), BELLY, art={"front": ["", "", "..k..k..k..k..k..k"]})
body.box((-8.5, 12, -5), (17, 4, 15), MOSS, art={"sides": ["g..g..g..g..g..g.", ".g..g..g..g..g..g"]})
body.box((-5, 15, -2), (10, 3, 9), MOSS)
for n, (x, z, high) in enumerate(((-6, 6, 5), (3, 1, 7), (6, 7, 4), (-2, -2, 3))):
    cap = body.part(f"mushroom_{n}", at=(x, 15, z), turn=(6 * n - 8, 0, 8 - 5 * n))
    cap.box((-0.5, 0, -0.5), (1, high, 1), STALK)
    cap.box((-2, high, -2), (4, 2, 4), CAP, art={"top": ["w..", "..w.", ".w..", "...w"]})
head = body.part("head", at=(0, 7, -10), turn=(8, 0, 0))
head.box((-9, -1, -8), (18, 7, 8), TOAD, art={"front": ["", "", "", "..................", "", "kkkkkkkkkkkkkkkkkk"]})
for side, sign in (("right", -1), ("left", 1)):
    head.box((sign * 6 - 3, 5, -7), (6, 5, 5), TOAD)
    head.box((sign * 6 - 2.5, 5.5, -7.5), (5, 4, 1), Skin("#ffd23a", "plain"), art={"front": ["yyyyy", "ykkky", "yYkYy", "yyyyy"]})
jaw = head.part("jaw", at=(0, -1, -1), turn=(4, 0, 0))
jaw.box((-8.5, -3, -7.5), (17, 3, 8), BELLY, art={"front": ["kkkkkkkkkkkkkkkkk"], "top": [""] * 2 + [".....rrrrrrr....."] * 5})

well_widow = Shape("well_widow", PALETTE, glow="eE")
for side, x in (("right", -2), ("left", 2)):
    leg = well_widow.part(side + "_leg", at=(x, 8, 0))
    leg.box((-1, -8, -1), (2, 8, 2), PALE)
body = well_widow.part("body", at=(0, 8, 0), turn=(6, 0, 0))
body.box((-7, -8, -6), (14, 6, 12), MOURNING, art={"sides": ["", "", "", "b..b..b..b..b.", "", "d.d.d.d.d.d.d."]})
body.box((-6, -2, -5), (12, 7, 10), MOURNING, art={"sides": [""] * 5 + ["b..b..b..b.."]})
body.box((-4, 5, -3), (8, 11, 6), MOURNING, art={"front": ["ss....ss", ".s....s.", "..s..s..", "...ss...", "...ee...",
                                                           "...ee...", "", "kkkkkkkk"]})
head = body.part("head", at=(0, 16, -0.5), turn=(10, 0, -5))
head.box((-3.5, 0, -3.5), (7, 8, 7), PALE, art={"front": ["", "", ".kk.kk.", ".eE.Ee.", "..b.b..", "..b....", "..kkk..", ""]})
head.box((-4, 5, -4), (8, 4, 8), HAIR)
head.box((-4.5, -4, -2), (2, 11, 5), HAIR)
head.box((2.5, -4, -2), (2, 11, 5), HAIR)
head.box((-5, 9, -5), (10, 2, 10), MOURNING)
veil = head.part("veil", at=(0, 9, 3), turn=(10, 0, 0))
veil.box((-5.5, -21, 0), (11, 22, 1), VEIL, art={"back": [""] * 18 + ["b..b..b..b.", "", ".b..b..b..b"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5, 14, 0), turn=(-38, 0, sign * -8))
    arm.box((-1.5, -8, -1.5), (3, 9, 3), MOURNING)
    arm.box((-2, -10, -2), (4, 3, 4), MOURNING, art={"sides": ["", "", "bbbb"]})
    arm.box((-1, -14, -1), (2, 4, 2), PALE)
    if sign < 0:
        pail = arm.part("pail", at=(0, -14, -1), turn=(38, 0, 0))
        pail.box((-0.5, -5, -0.5), (1, 5, 1), ROPE)
        pail.box((-3, -11, -3), (6, 6, 6), DARK_OAK, art={"top": ["eeeeee", "eEeeee", "eeeeee", "eeeEee", "eeeeee", "eeeeee"]})
        pail.box((-3.5, -10, -3.5), (7, 1, 7), HOOP)
