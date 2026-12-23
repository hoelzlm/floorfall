"""Rust Wasps: scrap-metal hornets of the machine halls, their plates eaten orange by their own acid."""

from drawing import Skin
from .shape import Shape

RUST = Skin("#b5582a", "metal")
OLD = Skin("#7c3b22", "metal")
IRON = Skin("#50535e", "metal")
SOOT = Skin("#2a2630", "metal", 0.7)
STEEL = Skin("#a5abb8", "metal")
WING = Skin("#d9c08a", "plain")
FUR = Skin("#d98a2c", "wool")
PAPER = Skin("#c9b48c", "cloth")
SHADE = Skin("#8f7a5a", "cloth")
GOLD = Skin("#e0a83a", "metal")

PALETTE = {"k": "#17131a", "r": "#ff5a24", "R": "#ffc08a", "o": "#d97a30", "n": "#5a2a1a", "v": "#8dff4a", "V": "#e2ffb8", "s": "#a5abb8",
           "b": "#6a5236", "y": "#f0b03a", "d": "#8a6f4a", "g": "#3d7a2a"}


def veins(wide, long):
    rows = []
    for y in range(long):
        rows.append("".join("b" if x in (0, wide - 1) or y in (0, long - 1) or (x + 2 * y) % 7 == 0 else "." for x in range(wide)))
    return rows


def wing(body, name, sign, at, wide, long, turn):
    part = body.part(name, at=at, turn=turn)
    x = 0 if sign > 0 else -wide
    part.box((x, 0, -long / 2), (wide, 1, long), WING, art={"top": veins(wide, long), "bottom": veins(wide, long)})
    part.box((x, 0, -long / 2 - 1), (wide, 1, 1), SOOT)


def eyes(head, x, y, z, high, deep):
    for side, sign in (("right", -1), ("left", 1)):
        head.box((-x - 1 if sign < 0 else x - 1, y, z), (2, high, deep), Skin("#ff5a24", "plain"),
                 art={"sides": ["rRrRrR"[:max(deep, 2)], "RrrrRr"[:max(deep, 2)]] + ["rrRrrr"[:max(deep, 2)]] * (high - 2)}, inflate=0.2)


def abdomen(body, at, turn, rings, sting):
    """Banded plates, each hung a little lower than the last, then the stinger."""
    part = body.part("abdomen", at=at, turn=turn)
    z = 0
    for index, (wide, long) in enumerate(rings):
        skin = RUST if index % 2 == 0 else SOOT
        part.box((-wide / 2, -wide / 2, z), (wide, wide, long), skin, art={"sides": ["s" + "." * (wide - 2) + "s"] if index % 2 == 0 else []})
        z += long
    part.box((-1, -1, z), (2, 2, 2), IRON)
    part.box((-0.5, -0.5, z + 2), (1, 1, sting), STEEL)
    return part


def dangling(body, side, sign, place, x, y, z, long):
    leg = body.part(f"{side}_{place}_leg", at=(sign * x, y, z), turn=(18, 0, sign * -16))
    leg.box((-0.5, -long, -0.5), (1, long, 1), IRON)
    foot = leg.part(f"{side}_{place}_foot", at=(0, -long, 0), turn=(46, 0, 0))
    foot.box((-0.5, -long + 1, -0.5), (1, long, 1), OLD)


rust_wasp = Shape("rust_wasp", PALETTE, glow="rR")
body = rust_wasp.part("body", at=(0, 10, 0))
body.box((-3, -3, -3), (6, 6, 7), RUST, art={"top": ["s....s", "", "..nn..", "..nn..", "", "", "s....s"], "sides": ["", ".o..o.", "", "..nn.."]})
body.box((-2.5, 2, -2), (5, 2, 5), SOOT)
head = body.part("head", at=(0, 0, -3), turn=(10, 0, 0))
head.box((-3, -3, -4), (6, 5, 4), SOOT, art={"front": ["", "", "..oo..", ".koko.", ""]})
eyes(head, 3, -1, -4, 3, 3)
saw = head.part("jaw", at=(0, -2, -4))
saw.box((-2, -1, -2), (1, 2, 3), STEEL)
saw.box((1, -1, -2), (1, 2, 3), STEEL)
for side, sign in (("right", -1), ("left", 1)):
    feeler = head.part(side + "_ear", at=(sign * 1.5, 2, -3), turn=(38, 0, sign * -18))
    feeler.box((-0.5, 0, -0.5), (1, 5, 1), IRON, art={"sides": ["o"]})
    wing(body, side + "_wing", sign, (sign * 2, 4, 0), 11, 5, (0, sign * -12, 0))
    wing(body, side + "_rear_wing", sign, (sign * 2, 3.5, 3), 7, 4, (0, sign * -34, 0))
    for place, z in (("front", -2), ("mid", 0), ("hind", 2)):
        dangling(body, side, sign, place, 2, -3, z, 3)
abdomen(body, (0, 0, 4), (-34, 0, 0), ((4, 1), (7, 3), (6, 2), (6, 2), (4, 2)), 5)

hornet_matron = Shape("hornet_matron", PALETTE, glow="rR")
body = hornet_matron.part("body", at=(0, 24, -2), turn=(-14, 0, 0))
body.box((-6, -5, -5), (12, 10, 11), OLD, art={"sides": ["s....s.....s", "", "...nnnn.....", "", "..o......o..", "", "s....s.....s"], "top": ["s..........s", "", "....oooo....", "....oooo...."]})
body.box((-7, 0, -6), (14, 6, 7), FUR, inflate=0.2)
for x in (-7, 3):
    body.box((x, 4, -3), (4, 4, 7), RUST, art={"sides": ["s..s", "", ""]})
    body.box((x + 1.5, 8, 0), (1, 4, 1), STEEL)
head = body.part("head", at=(0, 2, -6), turn=(18, 0, 0))
head.box((-5, -5, -6), (10, 9, 6), SOOT, art={"front": ["....oo....", "...oooo...", "....oo....", "", "", "..o....o..", "..nnnnnn..", "...k..k..."]})
eyes(head, 5, -2, -6, 5, 4)
for x, high in ((-4, 4), (-2, 6), (0, 8), (2, 6), (4, 4)):
    head.box((x - 0.5, 4, -4), (1, high, 1), GOLD)
head.box((-5, 3, -5), (10, 2, 3), GOLD, art={"front": ["y.r.R.r.y."]}, inflate=0.1)
for side, sign in (("right", -1), ("left", 1)):
    fang = head.part(side + "_fang", at=(sign * 3, -5, -5), turn=(-18, 0, sign * -14))
    fang.box((-1, -4, -1), (2, 5, 2), STEEL)
    fang.box((-0.5 - sign * 0.5, -6, -0.5), (1, 3, 1), STEEL)
    wing(body, side + "_wing", sign, (sign * 4, 6, 2), 22, 9, (0, sign * -10, 0))
    wing(body, side + "_rear_wing", sign, (sign * 4, 5, 6), 15, 7, (0, sign * -34, 0))
    for place, z in (("front", -3), ("mid", 0), ("hind", 3)):
        dangling(body, side, sign, place, 5, -4, z, 6)
abdomen(body, (0, -1, 6), (-58, 0, 0), ((6, 2), (13, 5), (12, 4), (11, 4), (9, 3), (6, 2)), 8)

venom_caller = Shape("venom_caller", PALETTE, glow="vV")
body = venom_caller.part("body", at=(0, 16, 0), turn=(6, 0, 0))
body.box((-4, 0, -3), (8, 9, 6), PAPER, art={"front": ["d.d..d.d", ".dkkkkd.", "..kvvk..", ".dkVvkd.", "..kvvk..", "d.dkkd.d", "", "dd.dd.dd"], "back": ["", "dd.dd.dd", "", ".dd..dd.", "", "dd.dd.dd"]})
body.box((-5, 6, -4), (10, 3, 8), FUR, inflate=0.2)
robe = body.part("abdomen", at=(0, 1, 0), turn=(8, 0, 0))
robe.box((-5, -6, -4), (10, 6, 8), PAPER, art={"sides": ["dd.dd.dd.d", "", ".dd.dd.dd.", "", "d.dd.dd.dd"]})
robe.box((-4, -11, -3), (8, 6, 6), SHADE, art={"sides": ["", "d.dd.d.d", "", ".d.dd.d."]})
tip = robe.part("robe_tip", at=(0, -11, 0), turn=(16, 0, 0))
tip.box((-2.5, -5, -2), (5, 6, 4), SOOT, art={"sides": ["ooooo", "", "ooooo"]})
tip.box((-0.5, -9, -0.5), (1, 4, 1), STEEL, art={"sides": ["", "", "v", "V"]})
head = body.part("head", at=(0, 9, 0), turn=(-6, 0, 0))
cell = "kvVk"
head.box((-5, 0, -5), (10, 5, 10), PAPER, art={"front": ["dddddddddd", ".kk....kk.", "kvVk..kVvk", "kvvk..kvvk", ".kk....kk."], "left": ["dddddddddd", "", "..kk...kk.", "..kv...kk."],
                                              "right": ["dddddddddd", "", ".kk...kk..", ".kk...vk.."], "back": ["dddddddddd", "", ".kk.kk.kk.", ".kk.kv.kk."]})
head.box((-6, 5, -6), (12, 4, 12), SHADE, art={"sides": ["", "d.dd.dd.dd.d", "", "bbbbbbbbbbbb"]})
head.box((-4, 9, -4), (8, 4, 8), PAPER, art={"sides": ["dddddddd", "..kk..kk", "..kv..kk"]})
head.box((-2, 13, -2), (4, 3, 4), SHADE)
head.box((-2, -2, -5), (4, 3, 3), SOOT, art={"front": ["k..k", ".ss.", "s..s"]})
for side, sign in (("right", -1), ("left", 1)):
    wing(body, side + "_wing", sign, (sign * 2, 8, 4), 13, 5, (0, sign * -30, sign * -14))
    wing(body, side + "_rear_wing", sign, (sign * 2, 4, 4), 9, 4, (0, sign * -40, sign * 10))
arm = body.part("right_arm", at=(-4, 7, 0), turn=(-62, 0, 6))
arm.box((-2, -8, -1), (2, 9, 2), IRON, art={"sides": ["", "", "oo"]})
arm.box((-2.5, -4, -1.5), (3, 4, 3), PAPER, art={"sides": ["", "", "d.d", ".d."]})
staff = arm.part("staff", at=(-1, -8, 0), turn=(56, 0, 0))
staff.box((-0.5, -10, -0.5), (1, 26, 1), OLD)
staff.box((-3, 15, -0.5), (6, 1, 1), OLD)
for x in (-3, 2):
    staff.box((x, 13, -0.5), (1, 2, 1), OLD)
lamp = staff.part("lamp", at=(0, 18, 0), turn=(0, 45, 0))
lamp.box((-2, -2, -2), (4, 5, 4), Skin("#8dff4a", "plain"), art={"sides": ["gvvg", "vVVv", "vVvv", "vvVv", "gvvg"], "top": ["gvvg", "vVVv", "vVVv", "gvvg"]})
lamp.box((-1, 3, -1), (2, 1, 2), OLD)
arm = body.part("left_arm", at=(4, 7, 0), turn=(-36, 0, -14))
arm.box((0, -8, -1), (2, 9, 2), IRON, art={"sides": ["", "", "oo"]})
arm.box((-0.5, -4, -1.5), (3, 4, 3), PAPER, art={"sides": ["", "", "d.d", ".d."]})
for z in (-1, 1):
    arm.box((0.5, -11, z - 0.5), (1, 3, 1), STEEL)
