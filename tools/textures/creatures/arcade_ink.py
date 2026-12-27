"""The Ink Parlour: little blots, the squid at the door and the reader who can see your future in the stains."""

from drawing import Skin

from .arcade import BRASS, PALETTE, PEARL, ring
from .shape import Shape

INK = Skin("#2c1a52", "hide")
INK_LIGHT = Skin("#6a46b0", "hide")
MANTLE = Skin("#b4426e", "hide")
SUCKERS = Skin("#f2b7c4", "hide")
SUIT = Skin("#1b1c2b", "cloth")
SHIRT = Skin("#eef2f5", "cloth")
ROBE = Skin("#1f6f7a", "cloth")
SEER = Skin("#8a5fd0", "hide")
PAGE = Skin("#f3e6c4", "plain")
COVER = Skin("#7d1f1b", "cloth")

arcade_inklet = Shape("arcade_inklet", PALETTE, glow="cCyV")
for name, x, z, turn in (("right_front_leg", -3, -3, (-20, 0, -28)), ("left_front_leg", 3, -3, (-20, 0, 28)),
                         ("right_hind_leg", -3, 3, (20, 0, -28)), ("left_hind_leg", 3, 3, (20, 0, 28))):
    leg = arcade_inklet.part(name, at=(x, 4, z), turn=turn)
    leg.box((-1.5, -5, -1.5), (3, 6, 3), INK)
    leg.box((-2, -5, -2.5), (4, 1, 4), INK_LIGHT)
body = arcade_inklet.part("body", at=(0, 3, 0))
head = body.part("head", at=(0, 1, 0))
head.box((-5, 0, -4.5), (10, 8, 9), INK, art={"front": ["", ".CCC..CCC.", ".CkC..CkC.", ".CCC..CCC.", "....vv....", "...kkkk...", "...kwwk..."],
                                              "sides": ["", "..VV", "..V.", "......V"]})
head.box((-3.5, 8, -3), (7, 3, 6), INK)
head.box((-1.5, 11, -1), (3, 2, 3), INK_LIGHT)
drip = head.part("drip", at=(2, 12, 1), turn=(0, 0, -30))
drip.box((-1, 0, -1), (2, 4, 2), INK_LIGHT)

arcade_squid_bouncer = Shape("arcade_squid_bouncer", PALETTE, glow="yYcC")
for side, sign in (("right", -1), ("left", 1)):
    leg = arcade_squid_bouncer.part(side + "_leg", at=(sign * 5, 13, 0))
    leg.box((-3, -11, -3), (6, 12, 6), SUIT)
    leg.box((-3.5, -13, -5), (7, 3, 9), Skin("#0b0b10", "metal"), art={"front": [".sssss."]})
body = arcade_squid_bouncer.part("body", at=(0, 13, 0), turn=(5, 0, 0))
body.box((-7, 0, -4), (14, 6, 8), SUIT, art={"front": ["kkkkkkkggkkkkk"]})
body.box((-10, 6, -5), (20, 11, 10), SUIT, art={"front": [".......wwwwww.......", "K......wwrrww......K", ".K.....wwrrww.....K.", "..K.....wrrw.....K..", "...K....wrrw....K...", "....K...wrrw...K....", ".....K..wrrw..K.....", "......K..rr..K......", ".......K.rr.K.......", "........KggK........"]})
head = body.part("head", at=(0, 17, -0.5), turn=(-5, 0, 0))
head.box((-5.5, 0, -5), (11, 9, 10), MANTLE, art={"front": ["", "", "kkkkkkkkkkk", "kccck.kccck", ".kkk...kkk.", "", "...kkkkk..."], "left": ["", "", "", "..KK", "..KK", "...K"]})
head.box((-4, 9, -4), (8, 6, 8), MANTLE, art={"sides": ["", "", "..R", ".....R"]})
head.box((-2, 15, -2), (4, 3, 4), MANTLE)
for side, sign in (("right", -1), ("left", 1)):
    fin = head.part(side + "_ear", at=(sign * 4, 12, 0), turn=(0, 0, sign * -30))
    fin.box((0 if sign > 0 else -5, -2, -0.5), (5, 7, 1), SUCKERS)
for n, x in enumerate((-3.5, -0.5, 2.5)):
    beard = head.part(f"barbel_{n}", at=(x, 1, -5), turn=(-10, 0, (n - 1) * -10))
    beard.box((0, -6, -0.5), (1, 6, 2), SUCKERS)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 13, 15, 0), turn=(-14, 0, sign * -8))
    arm.box((-3.5, -11, -3.5), (7, 13, 7), SUIT, art={"sides": ["", "", "", "", "", "", "", "", "", "", "wwwwwww"]})
    arm.box((-3, -17, -3), (6, 6, 6), MANTLE, art={"front": ["", "", "pppppp", "", "pppppp"]})
    arm.box((-2, -21, -2), (4, 4, 4), SUCKERS)

arcade_ink_reader = Shape("arcade_ink_reader", PALETTE, glow="yYcCV")
for side, x in (("right", -2.5), ("left", 2.5)):
    leg = arcade_ink_reader.part(side + "_leg", at=(x, 7, 0))
    leg.box((-1.5, -7, -1.5), (3, 8, 3), SEER)
    leg.box((-2, -7, -3.5), (4, 1, 5), SUCKERS)
body = arcade_ink_reader.part("body", at=(0, 7, 0), turn=(6, 0, 0))
body.box((-6, -4, -4.5), (12, 7, 9), ROBE, art={"sides": ["", "", "", "", "g.g.g.g.g.g.", "gggggggggggg"]})
body.box((-5, 3, -4), (10, 12, 8), ROBE, art={"front": ["gg......gg", ".gg....gg.", "..gg..gg..", "...gggg...", "....VV....", "...VvvV...", "....VV...."]})
body.box((-5.5, 13, -4.5), (11, 3, 9), Skin("#46c3c9", "cloth"), art={"sides": [ring(11, "g", ".")]})
head = body.part("head", at=(0, 16, -0.5), turn=(-6, 0, 0))
head.box((-4.5, 0, -4), (9, 8, 8), SEER, art={"front": ["", "gggg.gggg", "gyygggyyg", "gykg.gkyg", "gggg.gggg", "", "...kkk..."]})
head.box((-3.5, 8, -3), (7, 5, 7), SEER, art={"sides": ["", "..V", ".....V"]})
head.box((-2, 13, -1), (4, 4, 5), SEER)
for side, sign in (("right", -1), ("left", 1)):
    tendril = head.part(side + "_ear", at=(sign * 4.5, 6, 0), turn=(0, 0, sign * -16))
    tendril.box((-0.5 + sign * 0.5, -12, -1), (1, 12, 2), SUCKERS)
    arm = body.part(side + "_arm", at=(sign * 6.5, 13, 0), turn=(-48, 0, sign * -4))
    arm.box((-2, -9, -2), (4, 10, 4), ROBE, art={"sides": ["", "", "", "", "", "", "", "gggg"]})
    arm.box((-1, -13, -1), (2, 4, 2), SEER)
    if sign > 0:
        book = arm.part("book", at=(-1, -13, -1), turn=(70, 8, 0))
        book.box((-5, -1, -4), (10, 1, 8), COVER)
        book.box((-4.5, 0, -3.5), (4, 1, 7), PAGE, art={"top": ["", ".kk.", "", ".kk.", ".k..", "", ".kk."]})
        book.box((0.5, 0, -3.5), (4, 1, 7), PAGE, art={"top": ["", "..v.", ".vvv", "vvVv", ".vv.", "..v."]})
    else:
        quill = arm.part("quill", at=(0, -12, -1), turn=(130, 0, -15))
        quill.box((-0.5, -2, -0.5), (1, 9, 1), Skin("#5a3a22", "wood"))
        quill.box((-1.5, 5, -0.5), (3, 8, 1), PEARL, art={"front": [".V.", "...", "V..", "...", "..V"]})
