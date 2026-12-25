"""The Bosses of the Drowned Arcade: a diver older than the arcade, a crab under a stolen carousel, and a diva who never left the stage."""

from drawing import Skin

from .arcade import (BRASS, CLAW, COPPER, CORAL, EEL_BELLY, FIN, GHOST, IRON, LEAD, PALETTE, PEARL, RUBBER, SHIRT, SILK, VERDIGRIS,
                     claw, crab_legs, eyes, ring)
from .shape import Shape

HULL = Skin("#3f7f74", "metal")
RUST = Skin("#8b4a2c", "metal")
VELVET = Skin("#8e1f4a", "cloth")
GOLD = Skin("#e8b53a", "metal")
CREAM = Skin("#f3e6c4", "wood")
STRIPE = Skin("#e4e9ea", "cloth")
SEAWEED = Skin("#3c7a3f", "wool")

arcade_old_ballast = Shape("arcade_old_ballast", PALETTE, glow="yYcCoO")
for side, sign in (("right", -1), ("left", 1)):
    leg = arcade_old_ballast.part(side + "_leg", at=(sign * 8, 20, 0))
    leg.box((-5, -12, -5), (10, 14, 10), RUBBER, art={"sides": ["", "GGGGGGGGGG", "", "", "GGGGGGGGGG", "", "", "GGGGGGGGGG"]})
    leg.box((-6, -20, -8), (12, 9, 15), LEAD, art={"front": ["ssssssssssss", "", "..kk....kk..", "", "RR.R..RR.R.R"], "sides": ["sssssssssssssss"]}, inflate=0.2)
body = arcade_old_ballast.part("body", at=(0, 20, 0), turn=(5, 0, 0))
body.box((-13, 0, -9), (26, 24, 18), HULL, art={"front": [
    ring(26, "G", "."), "", "..RR..................RR..", "...R....GGGGGGGGGG.....R..", ".......GkkkkkkkkkkG.......", "......GkkyykkkkyykkG......", "......GkyYYykkyYYykG......", "......GkkyykkkkyykkG......",
    "......GkkkkkkkkkkkkG......", "......GkkkyyyyyykkkG......", ".......GkkkkkkkkkkG.......", "........GGGGGGGGGG........", "", ".R....................R...", ".RR..gggggggggggggg..RR...", "..R..gKKKKKKKKKKKKg...R...", ".....gKcCcKcKcCcKKg.......", ".....gKKKKKKKKKKKKg.......", ".....gggggggggggggg.......", "", "..RRR..............RR.....", "R...R.......RR......RR..R.", "", ring(26, "G", ".")],
    "back": [ring(26, "G", "."), "", "", "", "....SSSS..........SSSS....", "....SkkS..........SkkS....", "....SSSS..........SSSS...."]})
body.box((-14, -3, -10), (28, 5, 20), VERDIGRIS, art={"sides": [ring(28, "G", "."), "", "", "", ring(28, "G", ".")]})
body.box((-10, 24, -7), (20, 3, 14), COPPER, art={"sides": ["", ring(20, "g", ".")]})
head = body.part("head", at=(0, 27, -1), turn=(-4, 0, 0))
head.box((-7, 0, -7), (14, 12, 14), COPPER, art={"front": ["", "...GGGGGGGG...", "..GkkkkkkkkG..", ".GkkoOkkOokkG.", ".GkkOOkkOOkkG.", ".GkkkkkkkkkkG.", ".GkkkkkkkkkkG.", ".GkkkcCcCkkkG.", "..GkkkkkkkkG..", "...GGGGGGGG..."],
                                                   "sides": ["", "", "....GGGGGG....", "...GkkcckkG...", "...GkckkkkG...", "...GkkkkkkG...", "....GGGGGG...."]})
head.box((-5, 12, -5), (10, 2, 10), COPPER)
head.box((-2, 14, -2), (4, 3, 4), BRASS)
lamp = head.part("lamp", at=(0, 12, -5), turn=(-14, 0, 0))
lamp.box((-3, 0, -4), (6, 5, 5), BRASS, art={"front": ["gggggg", "gyYYyg", "gYYYYg", "gyYYyg", "gggggg"]})
for side, sign in (("right", -1), ("left", 1)):
    body.box((sign * 9 - 3, 22, 4), (6, 12, 6), VERDIGRIS, art={"sides": ["GGGGGG", "", "", "GGGGGG", "", "", "", "", "GGGGGG"]})
    arm = body.part(side + "_arm", at=(sign * 17, 20, 0), turn=(-26, 0, sign * 5))
    arm.box((-4.5, -14, -4.5), (9, 17, 9), RUBBER, art={"sides": ["", "GGGGGGGGG", "", "", "", "GGGGGGGGG", "", "", "", "GGGGGGGGG"]})
    arm.box((-6, 0, -6), (12, 5, 12), HULL, art={"sides": [ring(12, "G", ".")]})
    arm.box((-5.5, -21, -5.5), (11, 8, 11), LEAD, art={"sides": ["sssssssssss", "", "R..RR...R.."]})
    if sign < 0:
        chain = arm.part("chain", at=(0, -20, 0), turn=(20, 0, 0))
        for link in range(2):
            wide = link % 2 == 0
            chain.box((-2 if wide else -1, -4 * link - 5, -1 if wide else -2), (4 if wide else 2, 5, 2 if wide else 4), IRON, art={"front": ["", ".kk.", ".kk."] if wide else []})
        anchor = chain.part("anchor", at=(0, -9, 0), turn=(-40, 0, 0))
        anchor.box((-1.5, -13, -1.5), (3, 14, 3), RUST)
        anchor.box((-6, -4, -1), (12, 2, 2), RUST)
        anchor.box((-9, -15, -1.5), (18, 3, 3), RUST)
        for x in (-9, 6):
            anchor.box((x, -12, -1.5), (3, 5, 3), RUST)
    else:
        for x in (-4, 1):
            arm.box((x, -27, -4), (3, 7, 4), LEAD, art={"front": ["", "sss"]})
        arm.box((-1.5, -26, 2), (3, 6, 3), LEAD)
for n, (x, y, z, long) in enumerate(((-11, 23, -8, 9), (9, 3, -9, 8), (12, 24, 2, 12))):
    weed = body.part(f"weed_{n}", at=(x, y, z), turn=(-4, 0, 5 * (n - 1)))
    weed.box((-1.5, -long, -1), (3, long, 1), SEAWEED)

arcade_carousel_crab = Shape("arcade_carousel_crab", PALETTE, glow="yYoOV")
crab_legs(arcade_carousel_crab, CORAL, 11, 11, 10, 5)
body = arcade_carousel_crab.part("body", at=(0, 10, 0))
body.box((-15, -3, -13), (30, 10, 24), CORAL, art={"front": ["", "...kkkkk..............kkkkk...", "...kYYkk..............kkYYk...", "....kkk................kkk....", "", ".......bbbbbbbbbbbbbbbb.......", "......bbwwbbwwbbwwbbwwbb......", ".......bbbbbbbbbbbbbbbb......."],
                                                     "sides": ["", "..R....R....R....R....R.", "", "....R....R....R....R...."]})
body.box((-13, -4, -11), (26, 2, 20), Skin("#f3d3a0", "hide"))
stage = body.part("stage", at=(0, 7, -1))
stage.box((-14, 0, -12), (28, 3, 24), CREAM, art={"sides": ["gggggggggggggggggggggggggggg", "r..y..r..y..r..y..r..y..r..y", "gggggggggggggggggggggggggggg"]})
turning = stage.part("carousel", at=(0, 3, 0))
turning.box((-2.5, 0, -2.5), (5, 20, 5), GOLD, art={"sides": ["r.y.r", ".y.r.", "y.r.y"] * 6})
for n in range(4):
    spoke = turning.part(f"spoke_{n}", turn=(0, 90 * n + 45, 0))
    spoke.box((-0.5, 0, -11.5), (1, 20, 1), GOLD)
    horse = spoke.part(f"horse_{n}", at=(0, 6 + 3 * (n % 2), -11), turn=(0, 90, 0))
    skin = (PEARL, Skin("#7fc9d6", "plain"), PEARL, Skin("#f0a3b8", "plain"))[n]
    horse.box((-2, 0, -4), (4, 5, 8), skin, art={"sides": ["", "..rrr..", "..ggg.."]})
    horse.box((-1.5, 3, -7), (3, 6, 4), skin, art={"sides": ["", ".k..", ".", "g..."]})
    horse.box((-1.5, 6, -9), (3, 3, 3), skin)
    for z in (-3.5, 2):
        horse.box((-1.5, -4, z), (3, 4, 1), skin)
roof = turning.part("roof", at=(0, 20, 0))
stripes = "rrrWWW" * 6
roof.box((-16, 0, -16), (32, 4, 32), STRIPE, art={"sides": [stripes[:32], stripes[:32], "yYoOyYoOyYoOyYoOyYoOyYoOyYoOyYoO", "gggggggggggggggggggggggggggggggg"], "top": [stripes[:32]] * 32})
roof.box((-11, 4, -11), (22, 4, 22), STRIPE, art={"sides": [stripes[:22]] * 4, "top": [stripes[:22]] * 22})
roof.box((-6, 8, -6), (12, 4, 12), STRIPE, art={"sides": [stripes[:12]] * 4, "top": [stripes[:12]] * 12})
roof.box((-1.5, 12, -1.5), (3, 5, 3), GOLD, art={"sides": ["yYy", "YYY", "yYy"]})
head = body.part("head", at=(0, 5, -13))
eyes(head, 6, 7, CORAL)
hat = head.part("hat", at=(0, 3, 0))
hat.box((-3, -2, -1.5), (6, 3, 2), GOLD, art={"front": ["RRRRRR", "RyyyyR", "RRRRRR"]})
claw(body, "right", -1, (-15, 1, -11), (0, 14, 0), 7, CLAW, CORAL)
claw(body, "left", 1, (15, 1, -11), (0, -14, 0), 6, CLAW, CORAL)

arcade_prima_donna = Shape("arcade_prima_donna", PALETTE, glow="cCyYlVoO")
body = arcade_prima_donna.part("body", at=(0, 38, 0), turn=(5, 0, 0))
body.box((-6, 0, -4.5), (12, 15, 9), VELVET, art={"front": ["g..llllll..g", ".g.lTTTTl.g.", "..gllllllg..", "...glTTlg...", "....gVVg....", ".....gg.....", "....gVVg....", ".....gg.....", "....gVVg....", ".....gg.....", "....gVVg....", "", "gggggggggggg", "oOooOooOooOo"]})
body.box((-7, 11, -5), (14, 3, 10), PEARL, art={"sides": ["V.V.V.V.V.V.V."]}, inflate=0.2)
gown = body.part("wisp", at=(0, 1, 0), turn=(2, 0, 0))
gown.box((-8, -13, -6.5), (16, 14, 13), VELVET, art={"sides": ["", "g......gg......g", ".g....g..g....g.", "..gggg....gggg..", "", "", "", "V..V..V..V..V..V", "", "g......gg......g", ".g....g..g....g.", "..gggg....gggg..", "", "wWwWwWwWwWwWwWwW"]})
low = gown.part("wisp_middle", at=(0, -12, 0), turn=(6, 0, 0))
low.box((-11, -13, -9), (22, 13, 18), VELVET, art={"sides": ["", "", "g......gg......gg.....", ".g....g..g....g..g...g", "..gggg....gggg....ggg.", "", "V..V..V..V..V..V..V..V", "", "", "cC.cC.cC.cC.cC.cC.cC.c", "wWwWwWwWwWwWwWwWwWwWwW", "lwllwllwllwllwllwllwll", "l.ll.ll.ll.ll.ll.ll.ll"]})
tip = low.part("wisp_tip", at=(0, -11, 2), turn=(30, 0, 0))
tip.box((-4, -14, -3), (8, 14, 6), GHOST, art={"front": [".llllll.", ".TTTTTT."] * 7})
tip.box((-9, -19, 0), (18, 8, 1), FIN, art={side: ["V...V...VV...V...V", "", ".v...v..vv..v...v."] for side in ("front", "back")})
train = body.part("tail", at=(0, 12, 5), turn=(16, 0, 0))
train.box((-9, -33, 0), (18, 34, 1), Skin("#5a1838", "cloth"), art={"back": ["", "", "....V........V...."] + ["", "..g............g..", "", "......V....V......", ""] * 5 + ["", "cC.cC.cC.cC.cC.cC.", "wWwWwWwWwWwWwWwWwW", "l.ll.ll.ll.ll.ll.l"]})
head = body.part("head", at=(0, 15, -1), turn=(-6, 0, 0))
head.box((-6, 0, -8), (12, 11, 14), GHOST, art={"front": ["", "", ".vvvv..vvvv.", ".vYYk..kYYv.", "..yyk..kyy..", "", "", "", "............"], "left": ["", "...c...c...c", "", ".c...c...c..", "", "...c...c...c"], "right": ["", "...c...c...c", "", ".c...c...c..", "", "...c...c...c"]})
head.box((-4.5, 1, -13), (9, 5, 6), GHOST, art={"front": ["..kk.kk..", "", "mmmmmmmmm", "", "w.w.w.w.w"], "sides": ["", "", "mmmmmm", "", "w.w.w."]})
jaw = head.part("jaw", at=(0, 1, -2), turn=(12, 0, 0))
jaw.box((-4.5, -3, -10), (9, 3, 11), EEL_BELLY, art={"front": ["mmmmmmmmm"], "sides": ["mmmmmmmmmmm"], "top": ["", "..RRRRR..", "..RRRRR..", "..RRRRR..", "..RRRRR..", "..RRRRR..", "..RRRRR.."]})
crown = head.part("crown", at=(0, 11, -1))
crown.box((-5, 0, -5), (10, 3, 10), GOLD, art={"sides": ["", ".oO.VV.Oo.", ""]})
for n, x in enumerate((-8, -4, 0, 4, 8)):
    feather = crown.part(f"plume_{n}", at=(x * 0.5, 2, 1), turn=(-14, 0, x * 4.5))
    feather.box((-1.5, 0, -0.5), (3, 12 - abs(x) // 2, 1), SILK if n % 2 else FIN, art={side: ["cCc", ".c.", "", "m..", "..m", "m..", "..m"] for side in ("front", "back")})
for side, sign in (("right", -1), ("left", 1)):
    fin = head.part(side + "_ear", at=(sign * 6, 5, 0), turn=(0, sign * 32, sign * -12))
    fin.box((0 if sign > 0 else -9, -5, 0), (9, 12, 1), FIN, art={face: ["V...V...V", "", ".v..v..v.", "", "..v.v.v..", "", "...VvV..."] for face in ("front", "back")})
    fin.box((-1 + sign * 1, -8, -1), (2, 3, 2), GOLD, art={"sides": ["oO", "Oo"]})
    arm = body.part(side + "_arm", at=(sign * 7.5, 12, 0), turn=(-34, 0, sign * 26))
    arm.box((-2, -10, -2), (4, 11, 4), GHOST, art={"sides": ["", ".l.l", "", "l.l."]})
    arm.box((-2.5, -19, -2.5), (5, 10, 5), SHIRT, art={"sides": ["gggg.", "", "", "W.W.W"]})
    for x in (-2.5, -0.5, 1.5):
        arm.box((x, -23, -1), (1, 5, 1), SHIRT)
