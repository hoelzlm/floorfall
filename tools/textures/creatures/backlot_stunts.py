"""The Stunt Union: people who fall down stairs for a living, and the man who taught them."""

from drawing import Skin
from .shape import Shape

SUIT = Skin("#d9652b", "cloth")
SUIT_DARK = Skin("#a8441c", "cloth")
PAD = Skin("#4a4f58", "hide", 0.8)
FACE = Skin("#d9a27c")
FACE_DARK = Skin("#a56a48")
HELMET = Skin("#efe7d2", "metal", 0.5)
FOAM = Skin("#6fb3c9", "wool", 0.7)
STRAP = Skin("#5a3a24")
BOOT = Skin("#3a2c26")
TIGHTS = Skin("#2e7d78", "cloth")
CAPE = Skin("#c02a3a", "cloth")
MANTLE = Skin("#e08a2c", "cloth")
ROPE = Skin("#c9a86a", "wool")
VEST = Skin("#d8d23a", "cloth")
SHIRT = Skin("#4c6a5a", "cloth")
JEANS = Skin("#3b4f74", "cloth")
CRATE = Skin("#8a6a3e", "wood")
IRON = Skin("#5d646c", "metal")
PLASTER = Skin("#ece6da", "cloth", 0.8)
LEATHER = Skin("#6d4428")
LEATHER_DARK = Skin("#4c2d1b")
HAT = Skin("#b88a54", "hide")
STEEL = Skin("#b9c2c8", "metal")

PALETTE = {"k": "#1b1716", "K": "#3a2c26", "w": "#ffffff", "W": "#e7dfcf", "s": "#b9ab98", "r": "#c02a3a", "R": "#7d1a28", "y": "#ffd84a", "Y": "#fff3b8",
           "o": "#d9652b", "b": "#2f4fa0", "B": "#8fb4ef", "f": "#d9a27c", "F": "#a56a48", "g": "#5d646c", "p": "#e58a8a", "P": "#7a4a86", "h": "#6b3f22",
           "l": "#8ff0a0", "c": "#5a3a24"}


def leg(shape, side, at, size, skin, boot, art=None):
    wide, tall, deep = size
    part = shape.part(side + "_leg", at=at)
    part.box((-wide / 2, -tall, -deep / 2), size, skin, art=art or {})
    part.box((-wide / 2 - 0.5, -tall, -deep / 2 - 1.5), (wide + 1, 3, deep + 2), boot)
    return part


tumbler = Shape("backlot_stair_tumbler", PALETTE, glow="")
body = tumbler.part("body", at=(0, 11, 0), turn=(6, 0, 0))
body.box((-4.5, 0, -2.5), (9, 11, 5), SUIT, art={"front": ["w.......w", ".w.....w.", "..w...w..", "...www...", "...wkw...", "...www...", "", "kkkkkkkkk"], "back": ["", "ccccccccc"]})
body.box((-5.5, 8, -3), (11, 3, 6), PAD)
mattress = body.part("mattress", at=(0, 1, 3), turn=(4, 0, 0))
mattress.box((-6, 0, 0), (12, 13, 3), FOAM, art={"back": ["BB..BB..BB..", "", "ccccccccccc", "", "..BB..BB..BB", "", "BB..BB..BB..", "", "ccccccccccc", "", "..BB..BB..BB"], "left": ["ww."] * 13, "right": [".ww"] * 13})
head = body.part("head", at=(0, 11, 0))
head.box((-3.5, 0, -3.5), (7, 7, 7), FACE, art={"front": ["", "", "kw...kw", "kk...kk", "..FF...", ".kkkkk.", "..www.."], "left": ["", "", "", ".pwp..."]})
head.box((-4, 4, -4), (8, 4, 8), HELMET, art={"front": ["...rr...", "...rr...", "..k..k..", "rrrrrrrr"], "sides": ["...rr...", "...rr...", "", "rrrrrrrr"], "top": ["...rr..."] * 8, "left": ["...rr...", ".kk.....", "...k....", "rrrrrrrr"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5.8, 9.5, 0), turn=(0, 0, sign * 6))
    arm.box((-1.5, -9, -1.5), (3, 10, 3), SUIT, art={"sides": ["", "www", "", "", "...", "", "", "WWW", "sWs"]})
    arm.box((-2, -5.5, -2), (4, 3, 4), PAD, art={"back": ["", ".gg."]})
    arm.box((-1.4, -11, -1.4), (3, 2, 3), FACE)
    limb = leg(tumbler, side, (sign * 2.4, 11, 0), (4, 11, 4), SUIT_DARK, BOOT)
    limb.box((-2.5, -7, -2.8), (5, 4, 3), PAD, art={"front": [".ggg.", "g...g"]})
body.box((1, 2, -3), (3, 3, 1), PLASTER, art={"front": [".r.", "rrr", ".r."]})

walker = Shape("backlot_wire_walker", PALETTE, glow="")
body = walker.part("body", at=(0, 15, 0))
body.box((-4.5, 0, -3), (9, 6, 6), TIGHTS, art={"sides": ["yyyyyyyyy", "yyyyyyyyy"], "front": ["yyyykyyyy", "yyyykyyyy"]})
body.box((-7, 6, -4), (14, 10, 8), TIGHTS, art={"front": ["", "......ww......", "......ww......", "...wwwwwwww...", "....wwwwww....", "....ww..ww....", "...ww....ww..."], "back": ["", "", "kkkkkkkkkkkkkk", "......gg......", "......gg......", "kkkkkkkkkkkkkk"]})
cape = body.part("cape", at=(0, 15, 4.2), turn=(9, 0, 0))
cape.box((-7.5, -24, 0), (15, 24, 1), MANTLE, art={"back": ["", "....yyyyyyy", "", "", "..KK....KKK....", "..KK.....KK....", "", "", ".....KK.....KK.", ".....KK.....KK.", "", "", "..K......KK....", "", "", "", "..ww...........", ".wwww.......ww.", "..ww........ww.", "", ".K..K..K..K..K.", "K..K..K..K..K.."]})
head = body.part("head", at=(0, 16, 0))
head.box((-3.5, 0, -3.5), (7, 8, 7), FACE, art={"front": ["hhhhhhh", "hh...hh", "ooooooo", "owkokwo", "ooooooo", ".......", ".wwwww.", "...F..."], "sides": ["hhhhhhh", "hhhhhhh", "ooooooo", "ooooooo", "ooooooo"], "back": ["hhhhhhh"] * 6, "top": ["hhhhhhh"] * 7})
head.box((-4, 7, -4.5), (8, 2, 6), Skin("#6b3f22", "wool"))
coil = body.part("rope", at=(0, 7, 0), turn=(0, 0, 38))
coil.box((-9, -1.5, -4.8), (18, 3, 1), ROPE, art={"front": ["ch.ch.ch.ch.ch.ch.", "", ".ch.ch.ch.ch.ch.ch"]})
coil.box((-9, -1.5, 3.8), (18, 3, 1), ROPE)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 9.2, 14, 0), turn=(0, 0, sign * 9))
    arm.box((-2.2, -8, -2.5), (4, 10, 5), TIGHTS)
    arm.box((-2.6, -14, -2.6), (5, 6, 5), MANTLE, art={"sides": ["yyyyy", "", "", "", "yyyyy"]})
    arm.box((-1.8, -16, -1.8), (4, 2, 4), FACE)
    leg(walker, side, (sign * 3, 15, 0), (5, 15, 5), TIGHTS, MANTLE, art={"sides": ["", "", "", "", "", "", "", "yyyyy", "ooooo", "ooooo", "ooooo", "ooooo"]})
hook = body.part("harness", at=(0, 14, 4.5))
hook.box((-1, 0, -1), (2, 6, 2), IRON)
hook.box((-2, 6, -1), (4, 2, 2), IRON)

coordinator = Shape("backlot_stunt_coordinator", PALETTE, glow="ly")
body = coordinator.part("body", at=(0, 13, 0))
body.box((-4.5, 0, -2.5), (9, 12, 5), SHIRT)
body.box((-5, 3, -3), (10, 9, 6), VEST, art={"front": ["....kk....", ".kk.kk.kkk", ".kw.kk.wwk", ".kk.kk.kkk", "WWWWkkWWWW", "....kk....", ".rr.kk.bb.", ".rr.kk.bb."], "back": ["", "..kkkkkk..", "..k....k..", "..kk.kkk..", "WWWWWWWWWW"], "sides": ["", "", "", "", "WWWWWWWWWW"]})
head = body.part("head", at=(0, 12, 0))
head.box((-3.5, 0, -3.5), (7, 8, 7), FACE_DARK, art={"front": ["ssssss.", ".......", "kkkkkkk", "kBk.kBk", ".......", ".sssss.", ".skkks.", "..sss.."], "back": ["sssssss"] * 5, "left": ["sssssss", "sssssss", "..sss"], "right": ["sssssss", "sssssss", "..sss"]})
head.box((-4.5, 2, -1.5), (1, 4, 3), PAD, art={"right": ["kkk", "klk"]})
head.box((3.5, 2, -1.5), (1, 4, 3), PAD)
head.box((-4, 8, -1), (8, 1, 2), PAD)
mic = head.part("mic", at=(-4, 3, -2), turn=(0, -14, 0))
mic.box((-0.5, -1, -4), (1, 1, 5), PAD)
box = body.part("plunger", at=(0, 2, -8))
box.box((-4, -3, -3), (8, 6, 5), CRATE, art={"front": ["rrrrrrrr", "ryyyyyyr", "ryk..kyr", "ry.kk.yr", "ryk..kyr", "rrrrrrrr"], "top": [".g....g.", "", "...kk...", "", ".l....r."]})
box.box((-0.5, 3, -1), (1, 4, 1), IRON)
box.box((-3, 7, -1.5), (6, 1, 2), CAPE)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 6, 10.5, 0), turn=(-48, sign * -16, 0))
    arm.box((-1.5, -10, -1.5), (3, 11, 3), SHIRT, art={"sides": ["", "", "", "", "", "", "", "fff", "fff"]})
    arm.box((-1.4, -12, -1.4), (3, 2, 3), FACE_DARK)
    leg(coordinator, side, (sign * 2.4, 13, 0), (4, 13, 4), JEANS, BOOT)
for x, tone in ((-4, "r"), (-1.5, "r"), (1, "r")):
    body.box((x, 0.5, 2.5), (2, 6, 2), CAPE, art={"sides": ["kk", "", "ww"]})

bruno = Shape("backlot_breakneck_bruno", PALETTE, glow="y")
body = bruno.part("body", at=(0, 24, 0), turn=(4, 0, 0))
body.box((-9, 0, -6), (18, 8, 12), PLASTER, art={"front": ["ssssssssssssssssss", "", "...s......s.....s.", "ssssssssssssssssss", "", "cccccccyyyyccccccc", "cccccccykkyccccccc", "cccccccyyyyccccccc"], "sides": ["", "ssssssssssss", "", "", "ssssssssssss", "cccccccccccc", "cccccccccccc", "cccccccccccc"]})
body.box((-13, 8, -7.5), (26, 17, 15), LEATHER, art={"front": ["..........ssssss..........", "..kk......s.ss.s......kk..", "..........ssssss..........", "...yy.....s.ss.s....yy....", "..yyyy....ssssss...yyyy...", "...yy.....ss.s.s....yy....", "..........ssssss..........", ".k........s.ss.s......kk..", ".kk.......ssssss..........", "..........s.ssss..........", "c.c.c.c.c.ssssss.c.c.c.c.c", "c.c.c.c.c.s.s.ss.c.c.c.c.c"],
     "back": ["", "...rr................rr...", "....rr..............rr....", ".....rryyyyyyyyyyyyrr.....", "......ryrryrryrryrryr.....", "......ryyyyyyyyyyyyyr.....", ".....rr....kkkk.....rr....", "....rr.....k..k......rr...", "...........kkkk...........", "", "c.c.c.c.c.c.c.c.c.c.c.c.c.", "c.c.c.c.c.c.c.c.c.c.c.c.c."], "sides": [""] * 10 + ["c.c.c.c.c.c.c.c", "c.c.c.c.c.c.c.c"]})
body.box((-7, 25, -6), (14, 4, 12), PLASTER, art={"sides": ["", "ssssssssssssss", "", "ssssssssssssss"]})
head = body.part("head", at=(0, 28, -1))
head.box((-6, 0, -6), (12, 12, 12), FACE, art={"front": ["", "", ".kkkk..kkk..", ".kwwk...kkk.", ".kwkk.F.kPk.", ".kkkk.FF.PP.", "p.....FF....", "..hhhhhhhh..", ".hhhkkkkhhh.", ".hh.kwkw.hh.", ".h..kkkk..h.", "...FFFFFF..."], "left": ["", "hhhhh.......", "ppwwwpp.....", "ppwwwpp.....", "ppwwwpp....."], "back": ["hhhhhhhhhhhh"] * 5, "right": ["", "hhhhhhhhhhhh", ".....hhhhhhh"]})
head.box((-10, 10, -10), (20, 2, 20), HAT, art={"top": ["c" * 20] + ["c" + "." * 18 + "c"] * 18 + ["c" * 20]})
head.box((-6.5, 12, -6.5), (13, 7, 13), HAT, art={"front": ["....c...c....", "...k.....c...", "", ".........kk..", "rrrrrrrrrrrrr", "RRRRRRRRRRRRR"], "sides": ["", "", "", "..kk.........", "rrrrrrrrrrrrr", "RRRRRRRRRRRRR"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 16, 22, 0), turn=(0, 0, sign * 9))
    arm.box((-3.5, -11, -4), (7, 14, 8), LEATHER, art={"sides": [""] * 10 + ["c.c.c.c.", "c.c.c.c."]})
    if sign > 0:
        arm.box((-4.5, -25, -5), (9, 14, 10), PLASTER, art={"sides": ["ssssssssss", "", "..r.r.....", "..rrr..b..", "...r..b.b.", ".......b..", "ssssssssss", "", ".kk.k.kk..", ".k.kk.k.k.", "", "ssssssssss"]})
        arm.box((-3, -28, -3.5), (6, 3, 7), FACE)
    else:
        arm.box((-3, -22, -3.5), (6, 11, 7), FACE, art={"sides": ["", "", "..bb...", ".bbbb..", "..bb...", "", "WWWWWWW", "sssssss"]})
        crutch = arm.part("crutch", at=(0, -20, -1), turn=(0, 0, 0))
        crutch.box((-1.5, -23, -1.5), (3, 38, 3), CRATE)
        crutch.box((-4, 15, -2.5), (8, 3, 5), CAPE)
        crutch.box((-2, -25, -2), (4, 2, 4), PAD)
    limb = bruno.part(side + "_leg", at=(sign * 5.5, 24, 0))
    if sign < 0:
        limb.box((-5, -20, -5), (10, 20, 10), PLASTER, art={"sides": ["", "ssssssssss", "", "", "ssssssssss", ".rr..rr...", ".rrrrrr...", "..rrrr....", "...rr.....", "ssssssssss", "", "..bbb..k..", "..b.b.kkk.", "..bbb..k..", "ssssssssss"]})
        limb.box((-4, -24, -6), (8, 4, 11), PLASTER)
        limb.box((-4, -23, -8), (8, 2, 2), FACE, art={"front": ["f.f.f.f.", "f.f.f.f."]})
    else:
        limb.box((-4, -20, -4.5), (8, 20, 9), JEANS, art={"front": [""] * 8 + ["..ffff..", ".fFffF..", "..ffff.."]})
        limb.box((-5, -24, -7), (10, 9, 13), LEATHER_DARK, art={"front": ["yyyyyyyyyy", "", "....yy...."]})
        limb.box((-1.5, -21, 6), (3, 3, 4), STEEL)
