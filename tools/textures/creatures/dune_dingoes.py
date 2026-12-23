"""Dune Dingo Riders: war-painted dingoes and the scarfed, scaly raiders on their backs. All rope, bone and brass."""

from drawing import Skin
from .shape import Shape

SAND = Skin("#d49a55")
PALE = Skin("#ecd2a0")
DUSK = Skin("#9a5a34")
DARK = Skin("#4a3230")
SCALE = Skin("#4f8c86", "hide", 1.1)
BELLY = Skin("#9cc4a4", "hide", 0.8)
SCARF = Skin("#c8402e", "cloth")
LINEN = Skin("#e4d3ae", "cloth")
INDIGO = Skin("#38406e", "cloth")
LEATHER = Skin("#6e4326", "cloth")
BONE = Skin("#eadfc0", "hide", 0.8)
WOOD = Skin("#8a6038", "wood")
IRON = Skin("#8b8f9a", "metal")
BRASS = Skin("#d8a63c", "metal")
CLAW = Skin("#2b2025", "metal", 0.6)

PALETTE = {"k": "#1b1318", "w": "#f7ecd2", "W": "#fffaf0", "r": "#c33b28", "y": "#ffd23f", "n": "#5a321c", "d": "#8a4f2c", "s": "#f0dcae",
           "t": "#3df0d0", "T": "#c9fff0", "b": "#2e3560", "g": "#d8a63c", "l": "#7fb8ac", "D": "#35605e"}
STRIPES = ["", "..d...d...d...d.", "..d...d...d...d.", "...d...d...d....", ""]


def dingo(shape, high, wide=7, deep=8, long=16, coat=SAND, war=False):
    """The beast: neck, head, jaw, tail and four long legs. Returns its body for saddles and riders."""
    body = shape.part("body", at=(0, high, 0))
    half = wide / 2
    body.box((-half, 0, -long / 2), (wide, deep, long), coat, art={"left": [row[:long] for row in STRIPES], "right": [row[:long] for row in STRIPES],
                                                               "top": ["n" * wide if y % 4 == 1 else "" for y in range(long)]})
    body.box((-half - 0.5, -1, -long / 2 - 1), (wide + 1, deep, 7), coat)
    body.box((-half + 1, -1.5, -long / 2 + 1), (wide - 2, 2, long - 5), PALE)
    neck = body.part("neck", at=(0, deep - 2, -long / 2), turn=(38, 0, 0))
    neck.box((-2.5, -2, -3), (5, 9, 6), coat, art={"front": ["", "", ".www."]})
    neck.box((-1, 0, 3), (2, 8, 1), DARK)
    head = neck.part("head", at=(0, 6, 0), turn=(-38, 0, 0))
    paint = ["..w..w..", "kyw..wyk", ".kw..wk.", "..w..w..", ""]
    head.box((-4, -1, -4), (8, 6, 6), coat, art={"front": paint, "left": ["", "..r...", "..rr..", "..r..."], "right": ["", "...r..", "..rr..", "...r.."]})
    head.box((-2, -1, -9), (4, 3, 5), PALE, art={"front": [".kk.", ".kk."], "top": [".kk.", ".dd.", ".dd.", ".dd."],
                                                "left": ["", "", "w.w.w"], "right": ["", "", "w.w.w"]})
    jaw = head.part("jaw", at=(0, -1, -3), turn=(12, 0, 0))
    jaw.box((-1.5, -1, -5), (3, 1, 5), DUSK, art={"top": ["w.w", "", ".r.", ".r."]})
    for side, sign in (("right", -1), ("left", 1)):
        ear = head.part(side + "_ear", at=(sign * 3, 4, 0), turn=(-8, 0, sign * -14))
        ear.box((-2, 0, -0.5), (4, 3, 1), coat, art={"front": [".nn.", ".nn.", ".nn."]})
        ear.box((-1, 3, -0.5), (2, 2, 1), coat, art={"front": ["d.", "nn"]})
    tail = body.part("tail", at=(0, deep - 1, long / 2), turn=(52, 0, 0))
    tail.box((-1, -8, -1), (2, 9, 2), coat)
    tail.box((-1.5, -13, -1.5), (3, 6, 3), DARK, art={"sides": ["", "", "", "", "www", "www"]})
    for place, z in (("front", -long / 2 + 2), ("hind", long / 2 - 2)):
        for side, sign in (("right", -1), ("left", 1)):
            leg = shape.part(f"{side}_{place}_leg", at=(sign * (half - 1), high + 1, z))
            leg.box((-1.5, -5, -2), (3, 7, 4), coat)
            leg.box((-1, -high, -1), (2, high - 4, 2), DUSK if war else coat, art={"sides": ["", "ww", "", "ww"] if place == "front" else []})
            leg.box((-1.5, -high - 1, -2.5), (3, 2, 4), DARK, art={"front": ["", "w.w"]})
    return body, neck, head


def raider(body, y, z, scale=1, helm=True):
    """The one in the saddle: scaly, goggled, wrapped in a scarf. Returns torso, head and both arms."""
    rider = body.part("rider", at=(0, y, z), turn=(6, 0, 0))
    rider.box((-3, 0, -2), (6, 7, 4), INDIGO, art={"front": ["l....l", ".nggn.", "", "", "nnggnn"], "back": ["", "", "", "", "nnnnnn"]})
    head = rider.part("rider_head", at=(0, 7, 0))
    head.box((-3, 0, -3), (6, 5, 6), SCALE, art={"front": ["......", "kkkkkk", "kTtktT", "kkkkkk", "......"], "left": ["", "kkkkkk"], "right": ["", "kkkkkk"]})
    head.box((-2, 0, -6), (4, 2, 3), SCALE, art={"front": [".kk.", "wllw"], "top": ["k..k"]})
    head.box((-3, -1, -3), (6, 2, 6), SCARF, inflate=0.6)
    arms = []
    for side, sign in (("right", -1), ("left", 1)):
        arm = rider.part(side + "_arm", at=(sign * 3, 6, 0), turn=(-42, 0, sign * -8))
        arm.box((-2 if sign < 0 else 0, -7, -1), (2, 8, 2), SCALE, art={"sides": ["", "", "gg"]})
        arms.append(arm)
        thigh = rider.part(side + "_thigh", at=(sign * 3, 1, 0), turn=(-28, 0, sign * -16))
        thigh.box((-1, -7, -1.5), (2, 8, 3), LEATHER, art={"sides": ["", "", "nnn"]})
        thigh.box((-1, -8, -3), (2, 2, 4), SCALE, art={"front": ["", "w."]})
    return rider, head, arms


dingo_rider = Shape("dingo_rider", PALETTE, glow="tT")
body, neck, head = dingo(dingo_rider, 10)
body.box((-4, 6, -4), (8, 3, 9), SCARF, art={"left": ["g.g.g.g.g", ".g.g.g.g."], "right": ["g.g.g.g.g", ".g.g.g.g."]}, inflate=0.2)
body.box((-3, 8, 3), (6, 3, 2), LEATHER)
rider, face, (right, left) = raider(body, 8, 0)
face.box((-3, 5, -3), (6, 2, 6), LINEN, art={"sides": ["", "rrrrrr"]}, inflate=0.4)
tail = face.part("scarf", at=(0, 4, 3), turn=(-38, 0, 0))
tail.box((-1.5, -9, 0), (3, 9, 1), SCARF, art={"back": ["", "", "", "", "", "", "g.g", ".g.", "r.r"]})
lance = right.part("lance", at=(-1, -7, 0), turn=(-34, 6, 0))
lance.box((-0.5, -20, -0.5), (1, 30, 1), WOOD)
lance.box((-1.5, -10, -1.5), (3, 2, 3), BRASS)
lance.box((-1, -26, -0.5), (2, 7, 1), BONE)
lance.box((-0.5, -28, -0.5), (1, 3, 1), BONE)
lance.box((0.5, -19, 0), (4, 5, 1), SCARF, art={"front": ["", ".g..", "..g."]})
shield = left.part("shield", at=(2, -5, -1), turn=(42, 0, 0))
shield.box((0, -4, -4), (1, 8, 8), LEATHER, art={"left": ["..gggg..", ".gwwwwg.", "gwkwwkwg", "gwwwwwwg", "gwkkkkwg", "gwwwwwwg", ".gwwwwg.", "..gggg.."]})

dingo_packleader = Shape("dingo_packleader", PALETTE, glow="tT")
body, neck, head = dingo(dingo_packleader, 13, wide=10, deep=10, long=19, coat=DUSK, war=True)
body.box((-5.5, 5, -10), (11, 6, 7), BONE, art={"front": ["k..kkkk..k", "..k....k..", "..k....k.."], "left": [".k.k.k.", ".k.k.k.", ".k.k.k."], "right": [".k.k.k."] * 3}, inflate=0.3)
for x in (-6, 5):
    body.box((x, 9, -8), (1, 4, 1), BONE)
    body.box((x, 9, -5), (1, 4, 1), BONE)
neck.box((-3, 1, -3), (6, 2, 6), LEATHER, art={"sides": ["g.g.g.", "g.g.g."]}, inflate=0.6)
head.box((-3, 4, -5), (6, 2, 6), BONE, inflate=0.3)
head.box((-0.5, 5, -6), (1, 4, 1), BONE)
body.box((-6, 7, -2), (12, 4, 9), INDIGO, art={"left": ["ggggggggg", ".w..w..w.", "", "g.g.g.g.g"], "right": ["ggggggggg", ".w..w..w.", "", "g.g.g.g.g"]})
rider, face, (right, left) = raider(body, 10, 1)
rider.box((-4, 4, -3), (8, 4, 6), BONE, art={"front": ["k......k", ".kk..kk."]}, inflate=0.1)
face.box((-3, 3, -4), (6, 4, 7), BONE, art={"front": ["......", ".k..k.", "......"]}, inflate=0.4)
for side, sign in (("right", -1), ("left", 1)):
    horn = face.part(side + "_horn", at=(sign * 3, 5, -1), turn=(0, 0, sign * -62))
    horn.box((-1, 0, -1), (2, 5, 2), BONE)
    tip = horn.part(side + "_tip", at=(0, 5, 0), turn=(0, 0, sign * 58))
    tip.box((-0.5, -0.5, -0.5), (1, 5, 1), DARK)
pole = rider.part("banner", at=(0, 2, 3), turn=(-10, 0, 0))
pole.box((-0.5, 0, -0.5), (1, 21, 1), WOOD)
pole.box((-6, 19, -0.5), (12, 1, 1), WOOD)
pole.box((-5, 7, 0), (10, 12, 1), SCARF, art={side: ["gggggggggg", "g........g", "...wwww...", "..wwwwww..", "..wkwwkw..", "..wwwwww..", "...wkkw...", "...w..w...",
                                                   "", "g........g", ".g.g..g.g.", "k.k.kk.k.k"] for side in ("front", "back")})
coil = right.part("coil", at=(-1, -7, 0), turn=(42, 0, 0))
for box in (((-4, 0, -0.5), (1, 6, 1)), ((3, 0, -0.5), (1, 6, 1)), ((-3, -1, -0.5), (6, 1, 1)), ((-3, 6, -0.5), (6, 1, 1))):
    coil.box(*box, LINEN, art={"sides": ["d", ".", "d", ".", "d"]})
blade = left.part("blade", at=(1, -7, 0), turn=(-20, 0, 0))
blade.box((-0.5, -3, -0.5), (1, 6, 1), WOOD)
blade.box((-0.5, -14, -2), (1, 11, 4), IRON)
blade.box((-0.5, -16, -3), (1, 4, 3), IRON)

dune_dingo = Shape("dune_dingo", PALETTE)
body, neck, head = dingo(dune_dingo, 10)
body.box((-4, 6, -3), (8, 3, 7), SCARF, art={"left": ["g.g.g.g", ".k.g.gk"], "right": ["g.g.g.g", "k.g.k.g"]}, inflate=0.2)
strap = body.part("strap", at=(4, 7, 1), turn=(16, 0, 12))
strap.box((0, -9, -0.5), (1, 9, 1), LEATHER)
strap.box((0, -11, -1.5), (1, 2, 3), BRASS)
neck.box((-2.5, 2, -3), (5, 1, 6), LEATHER, inflate=0.5)

dingo_mystic = Shape("dingo_mystic", PALETTE, glow="tT")
body = dingo_mystic.part("body", at=(0, 11, 0), turn=(6, 0, 0))
body.box((-5, -8, -4), (10, 9, 8), LINEN, art={"front": ["....bb....", "....bb....", "...bttb...", "....bb....", "....bb....", "g.g.bb.g.g", ".g.gbbg.g.", "gggggggggg"],
                                             "left": [""] * 5 + ["g.g.g.g.", ".g.g.g.g", "gggggggg"], "right": [""] * 5 + ["g.g.g.g.", ".g.g.g.g", "gggggggg"],
                                             "back": [""] * 5 + ["g.g.g.g.g.", ".g.g.g.g.g", "gggggggggg"]})
body.box((-4, 0, -3), (8, 11, 6), LINEN, art={"front": ["bbbttbbb", ".bbTTbb.", "..bbbb..", "...bb...", "", "nnnnnnnn", "nnggggnn"]})
body.box((-5, 8, -4), (10, 4, 8), INDIGO, art={"sides": ["", "", "g.g.g.g.g.", ".g.g.g.g.g"]}, inflate=0.2)
neck = body.part("neck", at=(0, 11, 0))
neck.box((-2.5, -1, -2.5), (5, 4, 5), DARK)
neck.box((-3, -1, -3), (6, 2, 6), BRASS, inflate=0.5)
head = neck.part("head", at=(0, 3, 0), turn=(-4, 0, 0))
head.box((-4, 0, -4), (8, 6, 7), DARK, art={"front": ["", "tTk..kTt", ".tt..tt.", "........"], "left": ["", "g......"], "right": ["", "......g"]})
head.box((-2, 0, -10), (4, 3, 6), DARK, art={"front": [".gg.", ".kk."], "left": ["", "", ".w.w.w"], "right": ["", "", "w.w.w."], "top": ["gggg", ".gg.", ".gg.", ".gg."]})
jaw = head.part("jaw", at=(0, 0, -3), turn=(10, 0, 0))
jaw.box((-1.5, -1, -6), (3, 1, 6), DUSK, art={"top": ["w.w"]})
head.box((-4, 5, -4), (8, 2, 5), BRASS, art={"front": ["g.tTTt.g", "g..tt..g"]}, inflate=0.2)
for x in (-5, 3):
    head.box((x, -5, -2), (2, 9, 5), INDIGO, art={"sides": ["ggggg", "", "ggggg", "", "ggggg", "", "ggggg"]})
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 2.5, 6, 0), turn=(-4, 0, sign * -8))
    ear.box((-1.5, 0, -0.5), (3, 9, 1), DARK, art={"front": [".g.", "ngn", "nnn", "nnn", "nnn", "nnn", "nnn"]})
    ear.box((-0.5, 9, -0.5), (1, 2, 1), DARK)
    leg = dingo_mystic.part(side + "_leg", at=(sign * 2, 5, 0))
    leg.box((-1.5, -4, -1.5), (3, 5, 3), DARK)
    leg.box((-1.5, -5, -4), (3, 2, 5), DUSK, art={"front": ["", "w.w"]})
arm = body.part("right_arm", at=(-5, 10, 0), turn=(-58, 0, 0))
arm.box((-3, -8, -2), (3, 9, 4), LINEN, art={"sides": [""] * 7 + ["gggg", "bbbb"]})
arm.box((-2.5, -10, -1), (2, 2, 2), DARK)
staff = arm.part("staff", at=(-1.5, -9, 0), turn=(52, 0, 0))
staff.box((-0.5, -12, -0.5), (1, 31, 1), WOOD, art={"sides": ["", "g", "", "g"]})
staff.box((-2.5, 19, -3), (5, 4, 5), BONE, art={"front": ["", "tT.Tt", ".t.t.", "..k.."], "left": ["", "...k."]})
staff.box((-1.5, 18, -6), (3, 2, 4), BONE, art={"front": ["k.k", "w.w"]})
for side, sign in (("right", -1), ("left", 1)):
    horn = staff.part(side + "_antler", at=(sign * 2, 22, 0), turn=(0, 0, sign * -24))
    horn.box((-0.5, 0, -0.5), (1, 7, 1), BONE)
    horn.box((min(0, sign * 3) + (0.5 if sign > 0 else -0.5), 3, -0.5), (3, 1, 1), BONE)
    plume = staff.part(side + "_plume", at=(sign * 2.5, 18, 0), turn=(0, 0, sign * 10))
    plume.box((-0.5, -6, -1), (1, 6, 2), SCARF, art={"sides": ["", "", "", "", "gg", "kk"]})
arm = body.part("left_arm", at=(5, 10, 0), turn=(-34, 0, -10))
arm.box((0, -8, -2), (3, 9, 4), LINEN, art={"sides": [""] * 7 + ["gggg", "bbbb"]})
arm.box((0.5, -10, -1), (2, 2, 2), DARK)
orbit = dingo_mystic.part("orbit", at=(0, 14, 0))
for x, z in ((-13, 0), (6, -11), (7, 9)):
    orbit.box((x, 0, z), (3, 3, 3), Skin("#d49a55", "marble"), art={"sides": [".t.", "tTt", ".t."]})
    orbit.box((x + 1, 3, z + 1), (1, 1, 1), BRASS)
