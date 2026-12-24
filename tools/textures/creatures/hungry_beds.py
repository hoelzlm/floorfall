"""The Hungry Beds: carnivorous plants that pulled up their roots and walked. Leaf green outside, meat red inside."""

from drawing import Skin
from .shape import Shape

LEAF = Skin("#5f9a3a")
LEAF_DARK = Skin("#3f7430")
LEAF_PALE = Skin("#94bf55")
STEM = Skin("#77a548")
FLESH = Skin("#c8384a", "hide", 0.8)
FLESH_DEEP = Skin("#8f2140")
ROOT = Skin("#7a5638", "wood")
ROOT_PALE = Skin("#a37b50", "wood")
SOIL = Skin("#4b3425", "wool")
MOSS = Skin("#6d8f3a", "wool")
TOOTH = Skin("#eef0c0", "plain")
PITCHER = Skin("#a8b34a")
PITCHER_RIM = Skin("#b53a4e", "metal", 0.7)
PETAL = Skin("#f2d9e6", "cloth", 0.7)
PETAL_PINK = Skin("#e58ab0", "cloth", 0.7)
NECTAR = Skin("#f0a828", "metal", 0.8)
COPPER = Skin("#c27845", "metal")

PALETTE = {"k": "#1d2416", "K": "#2e3a20", "r": "#c8384a", "R": "#8f2140", "p": "#f08a98", "y": "#ffe27a", "Y": "#fff6c4", "o": "#ffb43a",
           "g": "#3f7430", "G": "#28512a", "l": "#a9d15f", "w": "#f6f4d2", "m": "#b53a4e", "M": "#6e1c38", "b": "#6b4a30", "v": "#d86a5a",
           "h": "#ff9ac0", "H": "#ffd3e4"}


def root_leg(shape, name, at, thick, reach, lean, skin=ROOT):
    """A root that leaves the ground plant sideways and stands on its splayed tip."""
    leg = shape.part(name, at=at)
    side = -1 if at[0] < 0 else 1
    hip = leg.part(name + "_hip", turn=(0, 0, -side * lean))
    hip.box((-thick / 2, -at[1] * 0.62, -thick / 2), (thick, round(at[1] * 0.62) + 1, thick), skin)
    leg.box((side * reach - (thick + 1) / 2, -at[1], -(thick + 1) / 2), (thick + 1, round(at[1] * 0.55), thick + 1), skin)
    leg.box((side * reach - thick / 2, -at[1], -thick - 2), (thick, 1 if thick < 4 else 2, thick + 1), ROOT_PALE)
    return leg


def teeth(part, width, y, z, long, offset, step=2, thick=1):
    x = -width / 2 + offset
    while x <= width / 2 - thick:
        part.box((x, y, z), (thick, long, thick), TOOTH)
        x += step


snapling = Shape("hothouse_snapling", PALETTE, glow="oyY")
body = snapling.part("body", at=(0, 5, 0))
body.box((-4.5, 0, -4), (9, 6, 9), SOIL, art={"sides": ["g.gg.g.gg", ".b..b...b", "", "b...b..b."], "top": ["ggggggggg"] * 9})
body.box((-3.5, -2, -3), (7, 2, 7), ROOT)
for n, (x, z, turn, lean) in enumerate(((-4, -1, 90, 34), (4, 1, -90, 40), (1, 5, 180, 48))):
    leaf = body.part(f"leaf_{n}", at=(x, 5, z), turn=(0, turn, 0))
    blade = leaf.part(f"blade_{n}", turn=(lean, 0, 0))
    blade.box((-2.5, 0, -7), (5, 1, 8), LEAF, art={"top": ["..l..", ".gl..", "..lg.", "..l..", ".gl.."]})
    tip = blade.part(f"blade_tip_{n}", at=(0, 0.5, -7), turn=(-30, 0, 0))
    tip.box((-1.5, -0.5, -5), (3, 1, 5), LEAF_PALE)
neck = body.part("neck", at=(0, 5, 1), turn=(10, 0, 0))
neck.box((-1.5, 0, -1.5), (3, 9, 3), STEM, art={"sides": ["", "g..", "..g", "", ".g."]})
neck.box((-2, 3, -2), (4, 1, 4), LEAF_DARK)
head = neck.part("head", at=(0, 9, 1), turn=(-14, 0, 0))
head.box((-7, 0, -12), (14, 3, 13), LEAF, art={
    "bottom": ["RRRRRRRRRRRRRR"] + ["RrrrrrrrrrrrrR", "RrprrorrprrorR", "RrrrprrrrrrrrR"] * 4,
    "top": ["", "...g......g...", "", "...g......g...", "", "", "..kkk....kkk..", "..koyk..kyok..", "..kook..kook..", "...kk....kk...", "", "......ll......", ".....llll....."],
    "front": ["llllllllllllll", "", "RrRrRrRrRrRrRr"]})
head.box((-5, 3, -8), (10, 1, 8), LEAF_DARK, art={"front": [".oo....oo."]})
teeth(head, 14, -3, -12.6, 4, 0.5, 3)
for side, sign in (("right", -1), ("left", 1)):
    for z in (-9, -5, -1):
        head.box((sign * 6.6 - 0.5, -3, z), (1, 4, 1), TOOTH)
jaw = head.part("jaw", at=(0, 0, 0), turn=(24, 0, 0))
jaw.box((-6.5, -3, -12), (13, 3, 13), LEAF_PALE, art={
    "top": ["RrrrrrrrrrrrR", "RrrprrrrrprrR", "RrorrrprrrorR"] * 4 + ["RRRRRRRRRRRRR"], "front": ["RrRrRrRrRrRrR", "", "ggggggggggggg"]})
teeth(jaw, 13, -1, -12.5, 4, 1.5, 3)
for name, x, z in (("right_front_leg", -3, -3), ("left_front_leg", 3, -3), ("right_hind_leg", -3, 3), ("left_hind_leg", 3, 3)):
    root_leg(snapling, name, (x, 5, z), 2, 3, 40)

pitcher_hulk = Shape("hothouse_pitcher_hulk", PALETTE, glow="oyY")
body = pitcher_hulk.part("body", at=(0, 7, 0))
veins = ["..v....v.....v....v...", "..v...v..m...v...v....", ".v....v......v..v...m.", ".v..m.v.....v...v.....", "v.....v...m.v....v....", "v....v......v....v..m.", ".v...v..m....v...v....", ".v..v........v....v..."]
body.box((-9, -1, -9), (18, 5, 18), PITCHER, art={"sides": ["gggggggggggggggggg"[:18], "g.g.g..g.g..g.g..g"]})
body.box((-12, 4, -12), (24, 14, 24), PITCHER, art={"sides": veins + ["..g..g....g...g....g...g", "g.g.gg.g.ggg.g.gg.gg.g.g"]})
body.box((-7, 7, -12.6), (5, 6, 1), LEAF_DARK, art={"front": [".kkk.", "koook", "koYok", "kooyk", "koook", ".kkk."]})
body.box((2, 7, -12.6), (5, 6, 1), LEAF_DARK, art={"front": [".kkk.", "koook", "koYok", "kyook", "koook", ".kkk."]})
for x, z, w, d in ((-10, -10, 20, 3), (-10, 7, 20, 3), (-10, -7, 3, 14), (7, -7, 3, 14)):
    body.box((x, 18, z), (w, 10, d), PITCHER, art={side: [row[:w if w > 3 else d] for row in veins] for side in (("front", "back") if w > 3 else ("left", "right"))})
for x, z, w, d in ((-12, -12, 24, 4), (-12, 8, 24, 4), (-12, -8, 4, 16), (8, -8, 4, 16)):
    body.box((x, 28, z), (w, 3, d), PITCHER_RIM)
wing = body.part("wing", at=(0, 4, -12))
for x in (-9.5, 8.5):
    wing.box((x, 0, -2), (1, 22, 3), LEAF_DARK, art={"sides": ["l..", ".l."] * 11})
lid = body.part("lid", at=(0, 31, 9), turn=(-38, 0, 0))
lid.box((-10, 0, -20), (20, 2, 20), LEAF, art={"bottom": ["RrrrrrrrrrrrrrrrrrrR", "RrrorrrprrrrorrrprrR"] * 10, "top": ["..g...g...ll...g..g.", ".....g....ll....g..."] * 10, "front": ["llllllllllllllllllll"]})
lid.box((-6, 0, -25), (12, 2, 5), LEAF_PALE, art={"top": ["....gggg....", "..gg.ll.gg.."]})
lid.box((-1.5, 0, -1), (3, 4, 5), STEM)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 13, 16, -1), turn=(-26, 0, sign * 14))
    arm.box((-3, -11, -3), (6, 13, 6), STEM, art={"sides": ["", ".g..g.", "", "g...g.", "", "..g..g"]})
    fore = arm.part(side + "_fore", at=(0, -10, 0), turn=(-28, 0, sign * -10))
    fore.box((-2.5, -9, -2.5), (5, 10, 5), LEAF_DARK)
    fore.box((-4, -14, -4), (8, 6, 8), ROOT, art={"sides": ["g.g..g.g", "", "b..b..b."]})
    fore.box((-1, -12, -7), (2, 2, 4), TOOTH)
    fore.box((-3.5, -17, -3), (2, 4, 2), TOOTH)
    fore.box((1.5, -17, -3), (2, 4, 2), TOOTH)
for name, x, z in (("right_front_leg", -6, -6), ("left_front_leg", 6, -6), ("right_hind_leg", -6, 6), ("left_hind_leg", 6, 6)):
    root_leg(pitcher_hulk, name, (x, 8, z), 5, 3, 24)

nectar_nurse = Shape("hothouse_nectar_nurse", PALETTE, glow="oyYhH")
body = nectar_nurse.part("body", at=(0, 12, 0), turn=(4, 0, 0))
body.box((-3, 0, -2), (6, 10, 4), STEM, art={"front": ["g....g", ".gllg.", "", "..hh..", ".hHHh.", "..hh..", "", "g....g"]})
for n in range(6):
    petal = body.part(f"skirt_{n}", at=(0, 2, 0), turn=(0, 60 * n, 0))
    fold = petal.part(f"skirt_fold_{n}", at=(0, 0, -2.5), turn=(-26, 0, 0))
    fold.box((-3, -9, -1), (6, 10, 1), PETAL if n % 2 else PETAL_PINK, art={"front": [""] * 6 + ["..hh..", ".h..h.", "h....h"]})
tank = body.part("tank", at=(0, 4, 2.5), turn=(6, 0, 0))
tank.box((-4, -1, 0), (8, 9, 6), NECTAR, art={"sides": ["kkkkkkkk", "oyyooooo", "oYyooooo", "oyoooYoo", "oooooooo", "ooYoooyo", "oooooooo", "kkkkkkkk"]})
tank.box((-2, 8, 1.5), (4, 2, 3), COPPER)
head = body.part("head", at=(0, 10, -0.5))
head.box((-1.5, 0, -1.5), (3, 2, 3), STEM)
head.box((-3.5, 1, -4), (7, 7, 6), Skin("#f3d36a", "wool"), art={"front": ["o.o.o.o", "", ".kk.kk.", ".kY.Yk.", ".kk.kk.", "..h.h..", "...rr.."]})
for n in range(7):
    ray = head.part(f"petal_{n}", at=(0, 4.5, -1), turn=(0, 0, 360 / 7 * n))
    lobe = ray.part(f"petal_lobe_{n}", at=(0, 3, 0), turn=(-16, 0, 0))
    lobe.box((-2.5, 0, -0.5), (5, 7, 1), PETAL, art={"front": ["..h..", "", ".h.h.", "", "hh.hh", "hhhhh", "hhhhh"], "back": ["", "..g..", "..g..", ".ggg."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 3.8, 9, 0), turn=(-34, 0, sign * 8))
    arm.box((-1, -9, -1), (2, 10, 2), LEAF_DARK)
    arm.box((-1.5, -4, -1.5), (3, 2, 3), LEAF_PALE)
    leg = nectar_nurse.part(side + "_leg", at=(sign * 1.8, 11, 0))
    leg.box((-1, -10, -1), (2, 10, 2), LEAF_DARK)
    leg.box((-1.5, -11, -3), (3, 2, 5), ROOT)
    if sign < 0:
        can = arm.part("can", at=(0, -9, 0), turn=(34, 0, 0))
        can.box((-2.5, -6, -3), (5, 5, 5), COPPER, art={"front": ["", ".o.o.", "..o.."]})
        can.box((-0.5, -5, -8), (1, 1, 5), COPPER)
        can.box((-1.5, -5.5, -9.5), (3, 2, 2), COPPER, art={"front": ["oyo", "yoy"]})
        can.box((-0.5, -1, -2), (1, 2, 3), COPPER)
