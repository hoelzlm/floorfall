"""The newer Bosses of Floor 1: the Matron, the Old Master, and the two Area Bosses who rule their wings."""

from drawing import Skin

from .shape import Shape

GOWN = Skin("#3f5f8a", "cloth")
APRON = Skin("#e9e6dc", "cloth")
SKIN = Skin("#d9a98a")
ROSY = Skin("#cf8a78")
RUBBER = Skin("#e3b21e", "hide", 0.6)
SCARF = Skin("#b3342e", "cloth")
WOOD = Skin("#8a6238", "wood")
MOP = Skin("#cfcabb", "wool")
TIN = Skin("#8b8f99", "metal")
WATER = Skin("#7fc4e8", "hide", 0.5)
ROBE = Skin("#2e2440", "cloth")
LINING = Skin("#7a2433", "cloth")
BEARD = Skin("#e8e4da", "wool")
GILT = Skin("#d9a531", "metal")
BERET = Skin("#16121c", "wool")
BLACK = Skin("#1d1a26", "cloth")
WHITE = Skin("#efeae0", "cloth")
PALLOR = Skin("#c9c2b4")
SILVER = Skin("#cfd4de", "metal")
WAX = Skin("#efe3bd", "hide", 0.5)
FLAME = Skin("#ffb02e", "hide", 0.4)
MARBLE = Skin("#d9d6cd", "marble")
MARBLE_DEEP = Skin("#b7b2a8", "marble")
COAL = Skin("#241a20", "metal")

PALETTE = {"k": "#171220", "w": "#fff6dc", "r": "#8c2a2a", "p": "#d77a7a", "b": "#4d7fb8", "s": "#8a6a22", "y": "#ffd83a",
           "o": "#a87414", "g": "#8c8894", "d": "#7c776e", "f": "#ffb02e", "F": "#ffe9a0", "c": "#9fe8ff", "n": "#3fae6a",
           "v": "#a14fc4"}


def spread(width, *keys):
    return "".join(keys[x % len(keys)] for x in range(width))


matron_mop = Shape("matron_mop", PALETTE, glow="c")
for side, sign in (("right", -1), ("left", 1)):
    leg = matron_mop.part(side + "_leg", at=(sign * 6, 14, 0))
    leg.box((-3, -11, -3), (6, 11, 6), SKIN, art={"sides": ["", "", "", "gggggg", "", "gggggg"]})
    leg.box((-4.5, -14, -7), (9, 4, 12), BLACK)
body = matron_mop.part("body", at=(0, 14, 0), turn=(5, 0, 0))
body.box((-13, -4, -10), (26, 12, 19), GOWN, art={"sides": [""] * 9 + [spread(26, "w", "w", "."), spread(26, ".", "w", "w")]})
body.box((-11, 8, -8), (22, 16, 15), GOWN)
body.box((-8, -3, -11.5), (16, 24, 2), APRON, art={"front": ["", "..kkkkkkkkkkkk..", "..k..........k..", "..k...bbbb...k..", "..k..........k..",
                                                           "..kkkkkkkkkkkk.."] + [""] * 14 + [spread(16, "b", "."), "", spread(16, "b")]})
body.box((-12, 7, -9), (24, 3, 17), APRON)
head = body.part("head", at=(0, 24, -3), turn=(-6, 0, 0))
head.box((-7, 0, -7), (14, 12, 12), SKIN, art={"front": [
    "", "", "..kkkk..kkkk..", "..kwwk..kwwk..", "..kwck..kcwk..", "...kk....kk...", ".pp........pp.", ".pp........pp.", "....kkkkkk....",
    "...krrrrrrk...", "....kkkkkk...."]})
head.box((-2, 3, -10), (4, 4, 4), ROSY)
head.box((-8, 8, -8), (16, 6, 14), SCARF, art={"sides": ["", "..w...w...w...w.", "", "w...w...w...w..."]})
head.box((-2, 14, -4), (4, 4, 4), SCARF)
for x in (-6, 2):
    head.box((x, 16, -3), (4, 2, 2), SCARF)
for x in (-8.5, 6.5):
    head.box((x, 2, -5), (2, 6, 6), Skin("#8f8a86", "wool"))
arm = body.part("right_arm", at=(-13, 21, -1), turn=(-35, 0, 6))
arm.box((-6, -10, -4), (7, 12, 8), GOWN)
arm.box((-5.5, -18, -3.5), (6, 9, 7), SKIN)
arm.box((-6, -22, -4), (7, 6, 8), RUBBER)
mop = arm.part("mop", at=(-2.5, -19, -2), turn=(35, 0, -6))
mop.box((-1, -12, -1), (2, 52, 2), WOOD)
mop.box((-4, -15, -3), (8, 4, 6), TIN)
for x in (-8, -4, 0, 4):
    for z, high in ((-4, 13), (0, 11)):
        mop.box((x + (0.5 if z else 0), -15 - high, z), (4, high, 4), MOP, art={"sides": [".g.."] * high})
arm = body.part("left_arm", at=(13, 21, -1), turn=(-12, 0, -8))
arm.box((-1, -10, -4), (7, 12, 8), GOWN)
arm.box((-0.5, -18, -3.5), (6, 9, 7), SKIN)
arm.box((-1, -22, -4), (7, 6, 8), RUBBER)
bucket = arm.part("bucket", at=(3, -22, 0), turn=(12, 0, 8))
bucket.box((-0.5, -3, -0.5), (1, 4, 1), TIN)
bucket.box((-6, -14, -6), (12, 11, 12), TIN, art={"sides": ["", "kkkkkkkkkkkk", "", "", "", "", "", "kkkkkkkkkkkk"]})
bucket.box((-5, -4, -5), (10, 2, 10), WATER, art={"top": ["..ww......", ".w...ww...", "......w...", "", "..w.......", "......ww.."]})

old_master = Shape("old_master", PALETTE, glow="cy")
for side, sign in (("right", -1), ("left", 1)):
    leg = old_master.part(side + "_leg", at=(sign * 5, 18, 0))
    leg.box((-2.5, -15, -2.5), (5, 15, 5), BLACK)
    leg.box((-3, -18, -7), (6, 4, 10), LINING)
body = old_master.part("body", at=(0, 18, 0), turn=(3, 0, 0))
body.box((-10, -10, -7), (20, 12, 14), ROBE, art={"sides": [""] * 9 + [spread(20, "o", "."), spread(20, "y")]})
body.box((-9, 2, -6), (18, 14, 12), ROBE, art={"front": ["", "", "..r.......bb......", ".rrr.......b......", "..r.....y.........",
                                                       "........yyy.......", "..nn...........v..", ".................."]})
body.box((-8, 16, -5), (16, 10, 10), ROBE)
body.box((-10, 24, -6), (20, 4, 12), LINING)
body.box((-10.5, 9, -7), (21, 3, 14), Skin("#6b4a2c", "cloth"), art={"front": ["..........yyy........"]})
head = body.part("head", at=(0, 27, -2), turn=(-4, 0, 0))
head.box((-6, 0, -6), (12, 12, 11), PALLOR, art={"front": [
    "", "", "gggg....gggg", ".kkkk..kkkk.", ".kcwk..kwck.", ".kkkk..kkkk."]})
head.box((-1.5, 2, -9), (3, 6, 4), PALLOR)
head.box((-6.5, -2, -7.5), (13, 5, 3), BEARD)
head.box((-5, -10, -7), (10, 9, 3), BEARD, art={"front": ["..g....g..", "..g....g..", "...g..g..."]})
head.box((-3, -16, -6.5), (6, 7, 2), BEARD)
head.box((-9, 10, -9), (18, 4, 17), BERET)
head.box((-7, 14, -7), (14, 3, 13), BERET)
head.box((-1, 17, -1), (2, 3, 2), BERET)
head.box((-8, 0, 2), (16, 9, 5), BEARD)
arm = body.part("right_arm", at=(-10, 24, 0), turn=(-28, 0, 5))
arm.box((-6, -18, -3.5), (6, 20, 7), ROBE, art={"sides": [""] * 17 + ["yyyyyyy"]})
arm.box((-4.5, -23, -2.5), (4, 5, 5), PALLOR)
brush = arm.part("brush", at=(-2.5, -21, -1), turn=(28, 0, -5))
brush.box((-1.5, -18, -1.5), (3, 56, 3), WOOD)
brush.box((-2.5, 38, -2.5), (5, 5, 5), SILVER)
brush.box((-3, 43, -3), (6, 6, 6), Skin("#c23a8b", "wool"))
brush.box((-2, 49, -2), (4, 5, 4), Skin("#c23a8b", "wool"))
brush.box((-1, 54, -1), (2, 3, 2), Skin("#ffcf3a", "wool"))
arm = body.part("left_arm", at=(10, 24, 0), turn=(-48, 0, -6))
arm.box((0, -15, -3.5), (6, 17, 7), ROBE, art={"sides": [""] * 14 + ["yyyyyyy"]})
arm.box((0.5, -20, -2.5), (4, 5, 5), PALLOR)
palette = arm.part("palette", at=(3, -19, -3), turn=(48, -20, 0))
palette.box((-9, -1, -16), (18, 2, 16), WOOD, art={"top": [
    "", "..rrr.....bbb.....", "..rrr.....bbb.....", "..................", ".......www........", ".yyy...www....nnn.", ".yyy..........nnn.",
    "..................", "......vvv.........", "......vvv...kk....", "............kk...."]})
ring = body.part("orbit", at=(0, 26, 0))
for x, z, turn in ((-21, 0, 90), (21, 0, -90), (0, 19, 0)):
    frame = ring.part("frame_%d_%d" % (x + 30, z), at=(x, 0, z), turn=(0, turn, 0))
    frame.box((-6, -7, -1), (12, 2, 2), GILT)
    frame.box((-6, 5, -1), (12, 2, 2), GILT)
    frame.box((-6, -5, -1), (2, 10, 2), GILT)
    frame.box((4, -5, -1), (2, 10, 2), GILT)
    frame.box((-4, -5, 0), (8, 10, 1), LINING, art={side: ["", "..wwww..", "..wkkw..", "..wwww..", "...ww...", ".gggggg.", ".gggggg."] for side in ("front", "back")})

butler_below = Shape("butler_below", PALETTE, glow="fFc")
for side, sign in (("right", -1), ("left", 1)):
    leg = butler_below.part(side + "_leg", at=(sign * 9, 30, 2))
    leg.box((-5, -26, -5), (10, 28, 10), BLACK, art={"front": [""] + ["....gg...."] * 24})
    leg.box((-6, -30, -12), (12, 5, 18), Skin("#16121c", "metal"))
body = butler_below.part("body", at=(0, 30, 2), turn=(20, 0, 0))
body.box((-13, -1, -8), (26, 14, 16), BLACK)
body.box((-17, 13, -10), (34, 24, 19), BLACK)
body.box((-7, 10, -11.5), (14, 26, 2), WHITE, art={"front": ["", "", "", "", "......kk......", "", "", "", "......kk......", "", "", "",
                                                          "......kk......", "", "", "", "......kk......"]})
body.box((-6, 33, -12.5), (12, 4, 2), BLACK, art={"front": ["rr........rr", "rrrr....rrrr", "rrrr.kk.rrrr", "rr........rr"]})
for x in (-10, 7):
    body.box((x, 14, -11), (3, 22, 1), LINING)
for side, sign in (("right", -1), ("left", 1)):
    tails = body.part(side + "_tail", at=(sign * 7, 1, 8), turn=(2, 0, sign * -4))
    tails.box((-6, -30, 0), (12, 31, 2), BLACK)
    body.box((sign * 17 - 4, 32, -8), (8, 7, 16), BLACK)
head = body.part("head", at=(0, 37, -9), turn=(-18, 0, 0))
head.box((-8, -1, -9), (16, 17, 15), PALLOR, art={"front": [
    "", "", "", "kkkkk......kkkkk", "..kkkk....kkkk..", "..kcck....kwkyyy", "..kkkk....ykkk.y", "..........y....y", "..........yyyyyy",
    "...............y", "....kkkkkkkk....", "...kk......kk..."]})
head.box((-2, 3, -13), (4, 8, 5), PALLOR)
for x in (-11, 8):
    head.box((x, 0, -6), (3, 11, 10), BEARD)
head.box((-8.5, 8, 2), (17, 9, 6), BEARD)
arm = body.part("right_arm", at=(-19, 33, 0), turn=(-48, 0, 8))
arm.box((-8, -17, -5), (9, 20, 10), BLACK)
arm.box((-7, -30, -4), (7, 14, 8), BLACK, art={"sides": [""] * 12 + [spread(8, "w")]})
arm.box((-7.5, -36, -4.5), (8, 7, 9), Skin("#f2ecdf", "cloth"))
stick = arm.part("candelabrum", at=(-3.5, -33, -3), turn=(28, 0, -8))
stick.box((-1.5, -10, -1.5), (3, 30, 3), SILVER)
stick.box((-4, -13, -4), (8, 3, 8), SILVER)
stick.box((-13, 16, -1.5), (26, 3, 3), SILVER)
for x, base in ((-13, 19), (-1.5, 23), (10, 19)):
    if base > 19:
        stick.box((x, 19, -1.5), (3, 4, 3), SILVER)
    stick.box((x - 1, base, -2.5), (5, 2, 5), SILVER)
    stick.box((x, base + 2, -1.5), (3, 8, 3), WAX)
    stick.box((x + 0.5, base + 10, -1), (2, 4, 2), FLAME, art={"sides": ["FF", "Ff", "ff", "ff"], "top": ["FF", "FF"]})
arm = body.part("left_arm", at=(19, 33, 0), turn=(-30, 0, -8))
arm.box((-1, -17, -5), (9, 20, 10), BLACK)
arm.box((0, -30, -4), (7, 14, 8), BLACK, art={"sides": [""] * 12 + [spread(8, "w")]})
arm.box((-0.5, -35, -4.5), (8, 6, 9), Skin("#f2ecdf", "cloth"))
tray = arm.part("tray", at=(4, -30, -9), turn=(10, -12, 0))
tray.box((-13, -16, -2), (26, 32, 2), SILVER, art={"front": [
    "", "..kkkkkkkkkkkkkkkkkkkkkk..", ".k......................k.", ".k.wwww.................k.", ".k.ww...................k.",
    ".k.w....................k."] + [".k......................k."] * 4 + [
    ".k........kkkkkk........k.", ".k.......k......k.......k.", ".k.......k.oooo.k.......k.", ".k.......k.o..o.k.......k.",
    ".k.......k.oooo.k.......k.", ".k.......k......k.......k.", ".k........kkkkkk........k."] + [".k......................k."] * 12 + [
    "..kkkkkkkkkkkkkkkkkkkkkk.."]})
tray.box((-9, -20, -2), (18, 4, 2), SILVER)
tray.box((-9, 16, -2), (18, 4, 2), SILVER)

baron_bust = Shape("baron_bust", PALETTE, glow="fFc")
for row, z in (("front", -11), ("hind", 11)):
    for side, sign in (("right", -1), ("left", 1)):
        leg = baron_bust.part(side + "_" + row + "_leg", at=(sign * 15, 14, z))
        leg.box((-4, -10, -4), (8, 11, 8), MARBLE_DEEP, art={"sides": [".d..d..."] * 11})
        leg.box((-6, -14, -6), (12, 5, 12), MARBLE, art={"sides": ["", "dddddddddddd"]})
body = baron_bust.part("body", at=(0, 14, 0))
body.box((-22, 0, -17), (44, 7, 34), MARBLE_DEEP, art={"sides": [spread(44, "d"), "", spread(44, ".", ".", "d"), "", "", spread(44, "d")]})
body.box((-6, 1, -18), (12, 5, 1), GILT, art={"front": ["oooooooooooo", "o.kk.kk.kk.o", "o..........o", "o.kkkkkkkk.o", "oooooooooooo"]})
body.box((-11, 7, -9), (22, 6, 18), MARBLE)
body.box((-22, 13, -11), (44, 18, 22), MARBLE)
body.box((-24, 26, -12), (48, 7, 24), MARBLE_DEEP)
heart = body.part("heart", at=(0, 19, -11))
heart.box((-7, -7, -1), (14, 14, 1), COAL, art={"front": ["kkkkkkkkkkkkkk", "kffffffffffffk", "kfFFFFFFFFFFfk", "kfFFffFFffFFfk",
                                                        "kfFFfkkkkfFFfk", "kfFffkFFkffFfk", "kfFFfkFFkfFFfk", "kfFFfkkkkfFFfk",
                                                        "kfFFffFFffFFfk", "kfFFFFFFFFFFfk", "kffffffffffffk", "kkkkkkkkkkkkkk"]})
for side, sign in (("right", -1), ("left", 1)):
    door = body.part(side + "_door", at=(sign * 8, 19, -12))
    x = 0 if sign < 0 else -8
    door.box((x, -8, -1), (8, 16, 2), MARBLE, art={"front": ["dddddddd", "d......d", "d......d", "d......d", "d..dd..d", "d.d..d.d",
                                                         "d..dd..d", "d......d", "d......d", "d......d", "d......d", "d......d",
                                                         "d......d", "d......d", "d......d", "dddddddd"]})
    body.box((sign * 16 - 3, 24, -13), (6, 9, 2), GILT, art={"front": ["oooooo", "oyyyyo", "oykkyo", "oyyyyo", "oooooo"]})
head = body.part("head", at=(0, 31, 0))
head.box((-7, 0, -7), (14, 6, 13), MARBLE)
head.box((-13, 4, -12), (26, 26, 22), MARBLE, art={"front": [
    "", "", "", "", "", "..dddddddd......dddddddd..", "..kkkkkkk........kkkkkkk..", "...kcwwck........kcwwck...", "...kkkkkk........kkkkkk..."]})
head.box((-3, 10, -17), (6, 11, 6), MARBLE)
head.box((-11, 8, -14), (8, 4, 3), MARBLE_DEEP)
head.box((3, 8, -14), (8, 4, 3), MARBLE_DEEP)
head.box((-13, 9, -13), (3, 3, 2), MARBLE_DEEP)
head.box((10, 9, -13), (3, 3, 2), MARBLE_DEEP)
head.box((-4, 3, -13), (8, 2, 1), COAL)
for x in (-11, 1):
    head.box((x, 5, -16), (10, 4, 4), Skin("#6f6a62", "marble"))
for x in (-14, 10):
    head.box((x, 7, -15), (4, 4, 3), Skin("#6f6a62", "marble"))
for side, sign in (("right", -1), ("left", 1)):
    for level, y in enumerate((6, 13, 20)):
        head.box((sign * 16 - 4, y, -8), (8, 6, 14), MARBLE_DEEP, art={"front": ["", "..dddd..", "..d..d..", "..dd.d.."],
                                                                        "sides": ["", "..ddd.....ddd.", "..d.d.....d.d."]})
head.box((-14, 28, -12), (28, 5, 24), MARBLE_DEEP)
head.box((-10, 33, -9), (20, 4, 18), MARBLE_DEEP)
for x in (-14, -9, -4, 1, 6, 11):
    head.box((x, 27, -14), (3, 5, 2), GILT, art={"front": [".y.", "yoy", ".y.", ".o.", ".o."]})
