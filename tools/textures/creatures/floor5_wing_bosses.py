"""The Grand Claw and Auntie Eight, and the two who rule over them and the rest of the Drowned Arcade: Captain Highscore
and the Escalator."""

from drawing import Skin

from .arcade import BRASS, COPPER, IRON, LEAD, PALETTE, PEARL, RUBBER, TEAL_CRAB, ring
from .arcade_claws import AQUA, CANDY, CHROME, COIN, PANE, PLUSH, YELLOW
from .arcade_ink import INK, MANTLE, SEER, SUCKERS
from .shape import Shape

PURPLE = Skin("#5b2f8f", "metal")
BLUE = Skin("#24408f", "metal")
NAVY = Skin("#17235c", "cloth")
RED = Skin("#b3242e", "cloth")
GOLD = Skin("#f0bc3c", "metal")
SCREEN = Skin("#07131f", "plain")
SHAWL = Skin("#1f6f7a", "cloth")
GREY = Skin("#d9d2e6", "wool")
CHINA = Skin("#eef2f5", "marble")
STEEL = Skin("#8d99a3", "metal")
DARKSTEEL = Skin("#48515c", "metal")
HAZARD = Skin("#ffd21f", "plain")

BULBS = ring(40, "Y", "o")

arcade_grand_claw = Shape("arcade_grand_claw", PALETTE, glow="yYoOcC")
for side, sign in (("right", -1), ("left", 1)):
    leg = arcade_grand_claw.part(side + "_leg", at=(sign * 11, 13, 0))
    leg.box((-4, -10, -4), (8, 11, 8), CHROME, art={"sides": ["", "", "kkkkkkkk", "", "", "kkkkkkkk"]})
    leg.box((-6, -13, -8), (12, 4, 15), CANDY, art={"front": ["", "gggggggggggg"]})
body = arcade_grand_claw.part("body", at=(0, 13, 0))
body.box((-18, 0, -11), (36, 9, 22), CANDY, art={"front": [ring(36, "g", "."), "", "....gggggg........yy..yy..rr........", "....gkkkkg.......yYYyyYYy.rr........", "....gkGGkg........yy..yy............", "....gkkkkg..........................", "....gggggg..........................", "", ring(36, "g", ".")],
                                                 "sides": [ring(22, "g", "."), "", "", "", "", "", "", "", ring(22, "g", ".")]})
heap = ["cC................................", "c.c...............................", "..c...............................", "", "", "", "", "",
        "..........................mm......", ".......OO................mmmm.....", "......OOOO......lll......mkmkm....", "......OkOkO....lllll......mmm.....", "...mm..OOOO....lklkl..OO.mmmmm....", "..mmmm..OO..rr..lll..OkOkOmmm..ll.", ".mkmmkm.OOOrkrkr.llllOOOOOmm..lkkl", ".mmmmmmmOOOrrrrrlllllOOOO.pppppllll", "ppmmmmmppOOprrrpppllppOOpppppppppp"]
body.box((-17, 9, -10), (34, 19, 20), PANE, art={"front": [row[:34] for row in heap[:19]], "back": [row[:34] for row in heap[:19]], "left": [row[14:34] for row in heap[:19]], "right": [row[:20] for row in heap[:19]]})
for x in (-18, 16):
    for z in (-11, 9):
        body.box((x, 9, z), (2, 19, 2), GOLD)
body.box((-19, 28, -12), (38, 4, 24), AQUA, art={"front": ["", BULBS[:38], BULBS[1:39]], "sides": ["", BULBS[:24], BULBS[1:25]]})
for name, x, z, turn in (("plush_0", -9, -4, (0, 20, 12)), ("plush_1", 8, 2, (0, -25, -10))):
    toy = body.part(name, at=(x, 32, z), turn=turn)
    toy.box((-3, 0, -2.5), (6, 5, 5), PLUSH if x < 0 else YELLOW)
    toy.box((-3.5, 5, -3), (7, 6, 6), PLUSH if x < 0 else YELLOW, art={"front": ["", ".k...k.", "", "...k...", "..k.k.."]})
    for ear in (-3.5, 1.5):
        toy.box((ear, 11, -1), (2, 2, 2), PLUSH if x < 0 else YELLOW)
head = body.part("head", at=(0, 32, -8))
head.box((-10, 0, -4), (20, 10, 7), PURPLE, art={"front": [BULBS[:20], "Y..................o", "o..kkkk......kkkk..Y", "Y.kyyYYk....kYYyyk.o", "o..kyyk......kyyk..Y", "Y...kk........kk...o", "o..w.w.w.w.w.w.w...Y", "Y..kkkkkkkkkkkkk...o", "o..wkwkwkwkwkwkw...Y", BULBS[1:21]]})
crown = head.part("crown", at=(0, 10, -1))
crown.box((-7, 0, -3), (14, 2, 6), GOLD, art={"front": ["r..c..r..c..r."]})
for x in (-7, -2, 3):
    crown.box((x + 0.5, 2, -1), (3, 3, 2), GOLD)
crane = body.part("crane", at=(0, 32, 6))
crane.box((-2.5, 0, -2.5), (5, 28, 5), CHROME, art={"sides": ["", "rrrrr", "", "", "", "rrrrr", "", "", "", "", "rrrrr"]})
crane.box((-3.5, 26, -26), (7, 5, 29), CANDY, art={"sides": [ring(29, "g", ".")]})
hook = crane.part("hook", at=(0, 26, -22))
hook.box((-0.5, -3, -0.5), (1, 3, 1), IRON)
hook.box((-4, -7, -4), (8, 5, 8), GOLD, art={"sides": ["yyyyyyyy", "", "kkkkkkkk"]})
for name, at, turn in (("right_prong", (-4, -6, 0), (0, 0, -40)), ("left_prong", (4, -6, 0), (0, 0, 40)), ("back_prong", (0, -6, 4), (40, 0, 0))):
    prong = hook.part(name, at=at, turn=turn)
    prong.box((-1.5, -6, -1.5), (3, 7, 3), CHROME)
    tip = prong.part(name + "_tip", at=(0, -6, 0), turn=(-turn[0] * 2, 0, -turn[2] * 2))
    tip.box((-1, -5, -1), (2, 5, 2), CHROME)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 21, 24, 0), turn=(-20, 0, sign * -10))
    arm.box((-3, -14, -3), (6, 17, 6), CHROME, art={"sides": ["", "", "", "kkkkkk", "", "", "", "kkkkkk"]})
    arm.box((-4, -20, -4), (8, 7, 8), CANDY)
    for x in (-4, 2):
        arm.box((x, -26, -2), (2, 6, 4), CHROME)

arcade_auntie_eight = Shape("arcade_auntie_eight", PALETTE, glow="yYcC")
for name, x, z, turn in (("right_front", -7, -8, (0, 40, 0)), ("right_mid", -10, 0, (0, 0, 0)), ("right_hind", -7, 8, (0, -40, 0)),
                         ("left_front", 7, -8, (0, -40, 0)), ("left_mid", 10, 0, (0, 0, 0)), ("left_hind", 7, 8, (0, 40, 0))):
    out = -1 if name.startswith("right") else 1
    leg = arcade_auntie_eight.part(name + "_leg", at=(x, 17, z), turn=turn)
    root = leg.part(name + "_root", turn=(0, 0, out * -38))
    root.box((-3.5, -14, -3.5), (7, 16, 7), MANTLE, art={"front": ["", "", "..pp...", "", "", "..pp...", "", "", "..pp...."[:7]]})
    mid = root.part(name + "_bend", at=(0, -13, 0), turn=(0, 0, out * -36))
    mid.box((-2.5, -11, -2.5), (5, 12, 5), MANTLE, art={"sides": ["", "", ".pp", "", "", ".pp", "", "", ".pp"]})
    tip = mid.part(name + "_tip", at=(0, -10, 0), turn=(0, 0, out * -44))
    tip.box((-1.5, -10, -1.5), (3, 11, 3), SUCKERS)
body = arcade_auntie_eight.part("body", at=(0, 14, 0), turn=(4, 0, 0))
body.box((-13, 0, -10), (26, 9, 20), MANTLE)
body.box((-12, 9, -9), (24, 15, 18), SHAWL, art={"front": ["g......................g", ".gg..................gg.", "...gg..............gg...", ".....gg..........gg.....", ".......gg......gg.......", ".........gg..gg.........", "...........gg...........", "..........gyyg..........", "..........gyYg..........", "...........gg...........", "", "", "g.g.g.g.g.g.g.g.g.g.g.g."],
                                                 "back": ["", "..c....c....c....c....c.", "", "c....c....c....c....c...", "", "..c....c....c....c....c.", "", "", "", "", "", "", "g.g.g.g.g.g.g.g.g.g.g.g."]})
body.box((-13, 22, -10), (26, 3, 20), PEARL, art={"sides": [ring(26, "w", "s"), ring(26, "s", "w")]})
head = body.part("head", at=(0, 25, -1), turn=(-6, 0, 0))
head.box((-11, 0, -10), (22, 17, 20), MANTLE, art={"front": ["", "", "..kkkkkk......kkkkkk..", "..gggggggg..gggggggg..", "..gwwwwwwg..gwwwwwwg..", "..gwwkkwwggggwwkkwwg..", "..gwwkywwg..gwwykwwg..", "..gwwwwwwg..gwwwwwwg..", "..gggggggg..gggggggg..", ".pp................pp.", ".pp....rrrrrrrr....pp.", ".......rmmmmmmr.......", "........rrrrrr........"],
                                                  "sides": ["", "", "...R....", "......R.", "..R.....", "", ".....R.."]})
head.box((-10, 17, -9), (20, 4, 18), GREY, art={"sides": [ring(20, "s", ".")]})
head.box((-7, 21, -5), (14, 6, 11), GREY, art={"sides": ["s.s.s.s.s.s.s.", "", ".s.s.s.s.s.s.s"]})
pin = head.part("pin", at=(0, 25, 1), turn=(0, 0, 28))
pin.box((-12, -0.5, -0.5), (24, 1, 1), GOLD)
pin.box((-13, -1, -1), (2, 2, 2), PEARL)
cup = head.part("cup", at=(1, 27, -1), turn=(-6, 0, -9))
cup.box((-5, 0, -5), (10, 1, 10), CHINA)
cup.box((-3.5, 1, -3.5), (7, 6, 7), CHINA, art={"sides": ["ggggggg", "", ".c.c.c.", "..c.c.."], "top": ["", ".BBBBB.", ".BBBBB.", ".BBBBB.", ".BBBBB.", ".BBBBB."]})
cup.box((3.5, 2, -1), (2, 4, 2), CHINA)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 13, 19, -3), turn=(-30, 0, sign * -34))
    arm.box((-3.5, -13, -3.5), (7, 15, 7), MANTLE, art={"sides": ["", "", "", "", "", "", "", "", "", "ggggggg", "wwwwwww"]})
    elbow = arm.part(side + "_elbow", at=(0, -13, 0), turn=(-36, 0, sign * 18))
    elbow.box((-2.5, -11, -2.5), (5, 12, 5), MANTLE, art={"front": ["", "..pp", "", "", "..pp", "", "", "..pp"]})
    elbow.box((-1.5, -18, -1.5), (3, 8, 3), SUCKERS)

arcade_captain_highscore = Shape("arcade_captain_highscore", PALETTE, glow="yYcCoOg")
for side, sign in (("right", -1), ("left", 1)):
    leg = arcade_captain_highscore.part(side + "_leg", at=(sign * 8, 14, 0))
    if sign < 0:
        leg.box((-4, -9, -4), (8, 10, 8), NAVY, art={"front": ["...gg..."] * 3})
        leg.box((-5, -14, -7), (10, 8, 12), Skin("#15110f", "metal"), art={"sides": ["gggggggggggg", "", "", "", "", "", "", "ssssssssssss"]})
    else:
        leg.box((-4, -5, -4), (8, 6, 8), NAVY)
        leg.box((-2, -14, -2), (4, 10, 4), Skin("#8a5a2e", "wood"), art={"sides": ["", "", "GGGG", "", "", "", "", "GGGG"]})
body = arcade_captain_highscore.part("body", at=(0, 14, 0))
body.box((-14, 0, -9), (28, 14, 18), PURPLE, art={"front": ["", "", "....gggggggg....gggggggg....", "....gKKKKKKg....gKKKKKKg....", "....gKKyyKKg....gKKyyKKg....", "....gKKyyKKg....gKKyyKKg....", "....gKKKKKKg....gKKKKKKg....", "....gggggggg....gggggggg....", "", ".oo.......................oo", "..oo.....................oo.", "...oo...................oo.."],
                                                  "sides": ["", "cc", "", "...cc", "", "......cc", "", ".........cc", "", "............cc"]})
body.box((-16, 14, -15), (32, 4, 8), BLUE, art={"top": ["", "..............................", ".....kk......rr...yy...cc......", "....kkkk....rrrr.yyyy.cccc.....", ".....kk......rr...yy...cc......"], "front": [ring(32, "Y", "o")]})
panel = body.part("joystick", at=(-12, 17, -11), turn=(8, 0, -16))
panel.box((-1, 0, -1), (2, 6, 2), CHROME)
panel.box((-2.5, 6, -2.5), (5, 5, 5), Skin("#e0312e", "plain"), art={"front": ["ww...", "w...."]})
body.box((-14, 17, -8), (28, 19, 17), PURPLE, art={"sides": ["gg", "gg", "cc", "gg", "gg", "cc", "gg", "gg", "cc", "gg", "gg"]})
body.box((-11, 18, -10), (22, 17, 2), SCREEN, art={"front": ["GGGGGGGGGGGGGGGGGGGGGG", "G....................G", "G.y.y.yyy.yyy.yyy....G", "G.yyy..y..y.y.y.y....G", "G.y.y.yyy.yyy.yyy....G", "G....................G", "G..cccc........cccc..G", "G.cCCCCc......cCCCCc.G", "G.cCkkCc......cCkkCc.G", "G..cccc........cccc..G", "G....................G", "G....................G", "G...oo..........oo...G", "G....oo........oo....G", "G.....oooooooooo.....G", "G......owowowowo.....G", "GGGGGGGGGGGGGGGGGGGGGG"]})
body.box((-15, 35, -10), (30, 6, 20), NAVY, art={"front": [ring(30, "g", "G"), "", ".Y.o.Y.o.Y.o.Y.o.Y.o.Y.o.Y.o.", "", "", ring(30, "g", "G")], "sides": [ring(20, "g", "G"), "", "", "", "", ring(20, "g", "G")]})
head = body.part("head", at=(0, 41, -1))
head.box((-14, 0, -6), (28, 7, 12), NAVY, art={"front": ["gggggggggggggggggggggggggggg", "", "...........wwwwww...........", "..........wwkwwkww..........", "..........wwwwwwww..........", "...........wkwwkw...........", "gggggggggggggggggggggggggggg"], "back": ["gggggggggggggggggggggggggggg", "", "", "", "", "", "gggggggggggggggggggggggggggg"]})
head.box((-10, 7, -5), (20, 5, 10), NAVY, art={"sides": ["gggggggggggggggggggg"]})
head.box((-5, 12, -3), (10, 3, 6), NAVY, art={"sides": ["gggggggggg"]})
for side, sign in (("right", -1), ("left", 1)):
    tip = head.part(side + "_ear", at=(sign * 14, 2, 0), turn=(0, 0, sign * -22))
    tip.box((-1 if sign < 0 else -4, -1, -4), (5, 4, 8), NAVY, art={"sides": ["gggggggg"]})
plume = head.part("plume", at=(7, 12, 0), turn=(-10, 0, -24))
plume.box((-2, 0, -1), (4, 13, 2), RED, art={"front": [".rr.", "r..r"] * 6})
for side, sign in (("right", -1), ("left", 1)):
    body.box((sign * 18 - 6, 30, -7), (12, 4, 14), GOLD, art={"sides": [ring(14, "g", "G")]})
    for z in (-6, -2, 2, 5):
        body.box((sign * 23.5 - 0.5, 23, z), (1, 7, 1), GOLD)
    arm = body.part(side + "_arm", at=(sign * 19, 30, 0), turn=(-24, 0, sign * -12))
    arm.box((-4.5, -15, -4.5), (9, 17, 9), NAVY, art={"sides": ["", "", "", "", "", "", "", "", "", "", "", "ggggggggg", "rrrrrrrrr", "ggggggggg"]})
    arm.box((-3.5, -20, -3.5), (7, 5, 7), CHINA)
    if sign < 0:
        sabre = arm.part("sabre", at=(0, -20, -1), turn=(-62, 0, 0))
        sabre.box((-1.5, -3, -1.5), (3, 7, 3), Skin("#15110f", "wood"))
        sabre.box((-5, -5, -2.5), (10, 2, 5), GOLD)
        sabre.box((-2, -27, -0.5), (4, 22, 1), CHROME, art={side: ["c", "", "c", "", "c", "", "c", "", "c", "", "c", "", "c"] for side in ("front", "back")})
    else:
        arm.box((-1, -25, -1), (2, 5, 2), GOLD)
        arm.box((-1, -27, -5), (2, 2, 6), GOLD)
        arm.box((-1, -25, -5), (2, 4, 2), GOLD)
    coat = body.part(side + "_tail", at=(sign * 8, 14, 9), turn=(12, 0, sign * -5))
    coat.box((-6, -24, 0), (12, 25, 2), NAVY, art={"back": [""] * 22 + ["gggggggggggg", "rrrrrrrrrrrr"]})

arcade_escalator = Shape("arcade_escalator", PALETTE, glow="yYoOcC")


def step(part, corner, width, tall, deep):
    x, y, z = corner
    part.box((x, y, z), (width, tall, deep), DARKSTEEL, art={"front": [ring(width, "K", ".")] * tall})
    part.box((x, y + tall, z), (width, 2, deep), STEEL, art={"top": [ring(width, "S", "s")] * deep, "front": [ring(width, "y", "y"), ring(width, "k", "y")], "sides": ["s"]})


def rails(part, width, high, deep, z, lean):
    for side, sign in (("right", -1), ("left", 1)):
        rail = part.part(f"{side}_rail_{part.name}", at=(sign * (width / 2 + 1.5), high, z), turn=(lean, 0, 0))
        rail.box((-1.5, -3, -deep / 2), (3, 3, deep), RUBBER)
        rail.box((-1, -6, -deep / 2), (2, 3, deep), CHROME)


body = arcade_escalator.part("body", at=(0, 0, 0))
step(body, (-15, 0, -12), 30, 8, 10)
step(body, (-14, 10, -8), 28, 9, 10)
step(body, (-13, 21, -4), 26, 9, 10)
step(body, (-12, 32, 0), 24, 8, 10)
rails(body, 29, 30, 34, -1, 46)
behind = body
for number, (width, tall, z) in enumerate(((28, 22, 6), (24, 16, 11), (20, 11, 11), (16, 7, 11)), start=1):
    link = behind.part(f"segment_{number}", at=(0, 0, z if number > 1 else 2))
    step(link, (-width / 2, 0, -1), width, tall, 12)
    rails(link, width, tall + 7, 13, 5, 26)
    behind = link
fluke = behind.part("tail", at=(0, 4, 11))
fluke.box((-1, -3, 0), (2, 14, 12), TEAL_CRAB, art={side: ["", "c.c.c.c.c.c.", "", ".c.c.c.c.c.c"] for side in ("left", "right")})
head = body.part("head", at=(0, 42, 1), turn=(8, 0, 0))
head.box((-12, 0, -16), (24, 14, 20), STEEL, art={"front": ["", "..kkkkk........kkkkk..", ".kyYYyyk......kyyYYyk.", ".kyYkkyk......kykkYyk.", ".kyyyyyk......kyyyyyk.", "..kkkkk........kkkkk..", "", "", "......K.K..K.K......", "", "yyyyyyyyyyyyyyyyyyyyyyyy", "kykykykykykykykykykykyky"],
                                                 "sides": [ring(20, "S", "."), "", "....kkkk", "...kyyk", "....kk", "", "", "", "", "", "yyyyyyyyyyyyyyyyyyyy"],
                                                 "top": [ring(24, "S", "s")] * 20})
for x in (-10, -6, -2, 2, 6):
    head.box((x + 1, -4, -16), (2, 4, 2), CHINA)
jaw = head.part("jaw", at=(0, -3, 0), turn=(14, 0, 0))
jaw.box((-11, -5, -16), (22, 4, 18), DARKSTEEL, art={"front": [ring(22, "y", "k")], "top": ["", "..rrrrrrrrrrrrrrrrrr..", "..rRrRrRrRrRrRrRrRrR.."] + ["..rrrrrrrrrrrrrrrrrr.."] * 12})
for x in (-9, -4, 2, 7):
    jaw.box((x, -1, -16), (2, 3, 2), CHINA)
lamp = head.part("lamp", at=(0, 14, -10), turn=(14, 0, 0))
lamp.box((-1, 0, -1), (2, 7, 2), CHROME)
lamp.box((-3.5, 7, -3.5), (7, 6, 7), Skin("#ff9d3c", "plain"), art={"sides": ["", ".YYYYY.", ".YOOOY.", ".YYYYY."]})
for side, sign in (("right", -1), ("left", 1)):
    fin = head.part(side + "_ear", at=(sign * 12, 8, -2), turn=(0, sign * 28, sign * -14))
    fin.box((0 if sign > 0 else -12, -8, 0), (12, 16, 1), TEAL_CRAB, art={face: ["c..c..c..c..", "", ".C..C..C..C.", "", "..c..c..c..c", "", "...C..C..C..", "", "....c..c..c."] for face in ("front", "back")})
sign = head.part("crest", at=(0, 14, 3))
sign.box((-8, 0, -1), (2, 5, 2), CHROME)
sign.box((6, 0, -1), (2, 5, 2), CHROME)
arrows = ["gggggggggggggggggggggg", "g....................g", "g....cc........rrrr..g", "g...cccc.......rrrr..g", "g..cccccc......rrrr..g", "g.cccccccc...rrrrrrrrg", "g...cccc......rrrrrr.g", "g...cccc.......rrrr..g", "g...cccc........rr...g", "g....................g", "gggggggggggggggggggggg"]
sign.box((-11, 5, -1.5), (22, 11, 3), Skin("#0b0b14", "plain"), art={"front": arrows, "back": arrows})
sign.box((-12, 16, -2), (24, 2, 4), GOLD)
