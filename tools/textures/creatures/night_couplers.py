"""The Rear Carriage: a gang that moved into the last carriage and builds everything else from what it unscrews."""

from drawing import Skin
from .shape import Shape

SKIN = Skin("#9a7f6a", "hide", 0.8)
FUR = Skin("#77706a", "wool")
JACKET = Skin("#3f3a45", "cloth")
CLOTH = Skin("#b3432f", "cloth")
TEAL = Skin("#1f7f86", "cloth")
PANEL = Skin("#c8402f", "metal")
STEEL = Skin("#8b949b", "metal")
COPPER = Skin("#c77345", "metal")
RUBBER = Skin("#26262b", "plain")
SEAT = Skin("#5c3a78", "wool")
WIRE = Skin("#e3b23b", "plain")

PALETTE = {"k": "#141318", "K": "#2a2830", "w": "#f2efe6", "o": "#ff9a2e", "O": "#ffe7a0", "c": "#58d6ff", "C": "#e6fbff", "s": "#cfd6da",
           "S": "#5d656c", "r": "#ff5a3c", "g": "#e8c14a", "G": "#8a6a1c", "m": "#e056b0", "l": "#8be04e", "p": "#d99a8e"}


def limbs(shape, high, wide, apart, skin):
    for side, sign in (("right", -1), ("left", 1)):
        leg = shape.part(side + "_leg", at=(sign * apart, high, 0))
        leg.box((-wide / 2, -high + 3, -wide / 2), (wide, high - 2, wide), skin)
        leg.box((-wide / 2, -high, -wide / 2 - 1), (wide, 3, wide + 1), RUBBER, art={"front": ["g" * wide]}, inflate=0.1)


night_rail_rat = Shape("night_rail_rat", PALETTE, glow="oO")
limbs(night_rail_rat, 8, 3, 2, JACKET)
body = night_rail_rat.part("body", at=(0, 8, 0), turn=(26, 0, 0))
body.box((-4, 0, -2.5), (8, 9, 5), TEAL, art={"front": ["K.gg.gK.", "K..gg.K.", "K.gg..K.", "KKKKKKKK", "", "SSSSSSSS"], "back": ["", "..mm.l..", ".m..ml..", "..mm.l.."]})
pack = body.part("pack", at=(0, 5, 3), turn=(-8, 0, 0))
pack.box((-5, -4, 0), (10, 10, 6), Skin("#6b5a3a", "cloth"), art={"back": ["", "gggggggggg", "", "...SSSS...", "...S..S...", "...SSSS..."]})
for n, turn in enumerate((-22, 6, 30)):
    jaws = pack.part(f"trap_{n}", at=(-3 + 3 * n, 6, 3), turn=(-8, 24 * n, turn))
    jaws.box((-3.5, 0, -0.5), (7, 7, 1), STEEL, art={"front": ["s.s.s.s", "SSSSSSS", "S.....S", "S.kkk.S", "S.....S", "SSSSSSS", "s.s.s.s"], "back": ["s.s.s.s", "SSSSSSS", "S.....S", "S.kkk.S", "S.....S", "SSSSSSS", "s.s.s.s"]})
head = body.part("head", at=(0, 9, -1), turn=(-26, 0, 0))
head.box((-3.5, 0, -4), (7, 6, 7), FUR)
head.box((-2, 0, -8), (4, 3, 4), FUR, art={"front": [".pp.", "", "ww.."]})
goggles = head.part("goggles", at=(0, 3.5, -4.2))
goggles.box((-4, -1.5, -0.5), (3, 3, 1), COPPER, art={"front": ["sos", "oOo", "sos"]})
goggles.box((1, -1.5, -0.5), (3, 3, 1), COPPER, art={"front": ["sos", "oOo", "sos"]})
goggles.box((-4, -1, 0.2), (8, 2, 8), RUBBER, inflate=0.05)
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 3, 5, 0), turn=(-8, 0, sign * -28))
    ear.box((-2.5, 0, -0.5), (5, 6, 1), FUR, art={"front": [".ppp.", "ppppp", "ppppp", ".ppp."]})
    arm = body.part(side + "_arm", at=(sign * 5, 7, 0), turn=(-66, sign * -8, 0))
    arm.box((-1.5, -6, -1.5), (3, 7, 3), TEAL)
    arm.box((-1, -9, -1), (2, 3, 2), FUR)
wrench = body.part("wrench", at=(-5, 5, -8), turn=(-20, 0, 24))
wrench.box((-0.5, -2, -0.5), (1, 11, 1), STEEL)
wrench.box((-2, 8, -0.5), (4, 2, 1), STEEL)
wrench.box((-2, 10, -0.5), (1, 2, 1), STEEL)
wrench.box((1, 10, -0.5), (1, 2, 1), STEEL)
tail = body.part("tail", at=(0, 0, 2), turn=(64, 0, 0))
tail.box((-0.5, -14, -0.5), (1, 15, 1), Skin("#c98d80", "hide"))

night_door_keeper = Shape("night_door_keeper", PALETTE, glow="oO")
limbs(night_door_keeper, 14, 6, 4, JACKET)
body = night_door_keeper.part("body", at=(0, 14, 0), turn=(10, 0, 0))
body.box((-8, 0, -5), (16, 15, 10), CLOTH, art={"front": ["KK............KK", "KKK..KKKKKK..KKK", ".KKK..KKKK..KKK.", "..KKK..KK..KKK..", "", "SSSSSSSSSSSSSSSS", "", "...k......k....."], "back": ["", "..mmm...lll.....", ".m...m..l..l....", ".m......lll.....", ".m...m..l.......", "..mmm...l......."]})
body.box((-10, 11, -5.5), (20, 6, 11), SEAT, art={"sides": ["", "", "", "", "gggggggggggggggggggg"]})
for x in (-10.5, 6.5):
    body.box((x, 15, -4), (4, 4, 8), RUBBER, art={"sides": ["", "SSSSSSSS"]})
head = body.part("head", at=(0, 16, -3), turn=(-8, 0, 0))
head.box((-4, 0, -4), (8, 8, 8), SKIN, art={"front": ["", "", "KKKKKKKK", "KooKKooK", "KKKKKKKK", "...pp...", ".wkwkwk.", ".kwkwkw."]})
head.box((-4.5, 5, -4.5), (9, 4, 9), STEEL, art={"sides": ["", "S.S.S.S.S", "", "SSSSSSSSS"]}, inflate=0.1)
head.box((-1, 9, -4), (2, 4, 9), Skin("#d53a7a", "wool"))
arm = body.part("right_arm", at=(-10, 13, 0), turn=(-26, 0, 6))
arm.box((-3, -11, -3), (6, 13, 6), SKIN, art={"sides": ["KKKKKK", "KKKKKK", "", "", ".mm...", "..m.m.", ".m.mm."]})
arm.box((-3, -15, -3), (6, 5, 6), RUBBER)
hook = arm.part("coupling", at=(0, -14, 0), turn=(60, 0, 0))
hook.box((-1.5, -10, -1.5), (3, 14, 3), STEEL)
hook.box((-1.5, -13, -5), (3, 3, 7), STEEL)
hook.box((-1.5, -11, -7), (3, 6, 3), STEEL)
arm = body.part("left_arm", at=(10, 13, -2), turn=(-70, 34, 0))
arm.box((-3, -10, -3), (6, 12, 6), SKIN, art={"sides": ["KKKKKK", "KKKKKK"]})
arm.box((-3, -13, -3), (6, 4, 6), RUBBER)
door = body.part("carriage_door", at=(1, 1, -15), turn=(-10, 6, 0))
door.box((-9, -13, -1), (18, 33, 2), PANEL, art={
    "front": ["s" * 18, "s................s", "s.SSSSSS..SSSSSS.s"] + ["s.ScCccS..SccccS.s", "s.SCcccS..ScccCS.s", "s.ScccCS..SccCcS.s"] * 3 + ["s.SSSSSS..SSSSSS.s", "s................s", "wwwwwwwwwwwwwwwwww", "wwwwwwwwwwwwwwwwww", "s.......kk.......s", "s.mm....kk...ll..s", "sm..m...kk..l..l.s", "s...m...kk...l...s", "s..m....kk..l....s", "s.mmmm..kk..llll.s"] + ["s.......kk.......s"] * 3 + ["gkgkgkgkgkgkgkgkgk", "kgkgkgkgkgkgkgkgkg", "s" * 18],
    "back": ["S" * 18] + ["S................S"] * 8 + ["S....SSSSSSSS....S", "S....S......S....S", "S....SSSSSSSS....S"] + ["S................S"] * 18})

night_fuse_fitter = Shape("night_fuse_fitter", PALETTE, glow="cCoO")
limbs(night_fuse_fitter, 10, 4, 2.5, JACKET)
body = night_fuse_fitter.part("body", at=(0, 10, 0), turn=(12, 0, 0))
body.box((-4.5, 0, -3), (9, 11, 6), Skin("#d59b32", "cloth"), art={"front": ["KK.....KK", ".KK...KK.", ".KKKKKKK.", ".KgKKKgK.", ".KKKKKKK.", ".KKSSSKK.", ".KKSSSKK.", ".KKKKKKK."]})
coil = body.part("coil", at=(0, 6, 4), turn=(-6, 0, 0))
coil.box((-4, -5, 0), (8, 12, 6), STEEL, art={"back": ["", ".cccccc.", ".cCCCCc.", ".cccccc.", "", ".oo..oo.", ".oO..Oo.", "", "SSSSSSSS"]})
for side, x in (("right", -3), ("left", 2)):
    mast = coil.part(side + "_mast", at=(x + 0.5, 7, 3), turn=(-8, 0, -16 if x < 0 else 16))
    mast.box((-0.5, 0, -0.5), (1, 12, 1), COPPER)
    for n in range(3):
        mast.box((-2, 2 + 3 * n, -2), (4, 1, 4), COPPER)
    mast.box((-1.5, 11, -1.5), (3, 3, 3), Skin("#bff0ff", "plain"), art={"sides": ["cCc", "CCC", "cCc"], "top": ["cCc", "CCC", "cCc"]})
head = body.part("head", at=(0, 11, -1), turn=(-10, 0, 0))
head.box((-3.5, 0, -3.5), (7, 7, 7), SKIN)
mask = head.part("mask", at=(0, 3, -4), turn=(6, 0, 0))
mask.box((-4, -4, -1), (8, 9, 2), STEEL, art={"front": ["SSSSSSSS", "S......S", "S.cccc.S", "S.CccC.S", "S.cccc.S", "S......S", "S.r..r.S", "S..rr..S", "SSSSSSSS"]})
head.box((-4, 5, -3.5), (8, 3, 8), CLOTH, art={"sides": ["", "g.g.g.g.", "K.K.K.K."]})
knot = head.part("tail", at=(0, 6, 4), turn=(30, 0, 0))
knot.box((-1.5, -6, 0), (3, 6, 1), CLOTH)
arm = body.part("right_arm", at=(-6, 9, 0), turn=(-60, -6, 0))
arm.box((-1.5, -8, -1.5), (3, 9, 3), Skin("#d59b32", "cloth"))
arm.box((-2, -11, -2), (4, 4, 4), RUBBER)
clamp = arm.part("clamp", at=(0, -11, 0))
clamp.box((-1.5, -6, -0.5), (1, 6, 1), COPPER)
clamp.box((0.5, -6, -0.5), (1, 6, 1), COPPER)
clamp.box((-1, -8, -1), (2, 2, 2), Skin("#bff0ff", "plain"), art={"sides": ["cC", "Cc"], "bottom": ["CC", "CC"]})
arm = body.part("left_arm", at=(6, 9, 0), turn=(-40, 10, 0))
arm.box((-1.5, -8, -1.5), (3, 9, 3), Skin("#d59b32", "cloth"))
arm.box((-2, -11, -2), (4, 4, 4), RUBBER)
reel = arm.part("reel", at=(0, -12, 0), turn=(40, 0, 0))
reel.box((-3, -5, -1.5), (6, 6, 3), WIRE, art={"front": [".KKKK.", "K.gg.K", "Kg..gK", "Kg..gK", "K.gg.K", ".KKKK."]})

night_fuse_box = Shape("night_fuse_box", PALETTE, glow="cCroO")
body = night_fuse_box.part("body", at=(0, 0, 0))
for x, z in ((-5, -4), (3, -4), (-5, 2), (3, 2)):
    body.box((x, 0, z), (2, 4, 2), RUBBER)
body.box((-6, 4, -5), (12, 12, 10), STEEL, art={"front": ["gkgkgkgkgkgk", "", ".KKKKKKKKKK.", ".KcC.oo.cCK.", ".Kcc.oO.ccK.", ".K........K.", ".KSSSSSSSSK.", ".K.r.r.r..K.", ".KKKKKKKKKK.", "", "mm........l.", "kgkgkgkgkgkg"], "sides": ["", "..SSSSSS..", "", "..SSSSSS..", "", "..SSSSSS.."]})
head = body.part("head", at=(0, 16, 0))
head.box((-3, 0, -3), (6, 2, 6), COPPER)
head.box((-1.5, 2, -1.5), (3, 6, 3), COPPER, art={"sides": ["", "SSS", "", "SSS"]})
head.box((-1, 4, -7), (2, 2, 6), COPPER)
head.box((-2.5, 7, -2.5), (5, 5, 5), Skin("#bff0ff", "plain"), art={"sides": ["ccCcc", "cCCCc", "CCCCC", "cCCCc", "ccCcc"], "top": ["cCcCc", "CCCCC", "cCcCc"]})
