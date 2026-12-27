"""The Claw Machines: a prize that got out, the walking crane that wants it back and the witch who sells the tokens."""

from drawing import Skin

from .arcade import BRASS, IRON, PALETTE, ring
from .shape import Shape

PLUSH = Skin("#f08fb6", "wool")
PLUSH_LIGHT = Skin("#ffd9e6", "wool")
YELLOW = Skin("#ffc93a", "wool")
CHROME = Skin("#b9c6cf", "metal")
CANDY = Skin("#e0455c", "metal")
AQUA = Skin("#46c3c9", "metal")
PANE = Skin("#2a6f85", "plain")
DRESS = Skin("#4a2a78", "cloth")
APRON = Skin("#2f8f9a", "cloth")
FACE = Skin("#c9e6a4", "plain")
HAIR = Skin("#e8e2f4", "wool")
COIN = Skin("#e9b437", "metal")

arcade_prize_plush = Shape("arcade_prize_plush", PALETTE, glow="y")
for side, sign in (("right", -1), ("left", 1)):
    leg = arcade_prize_plush.part(side + "_leg", at=(sign * 3, 5, 0))
    leg.box((-2.5, -5, -3), (5, 6, 6), PLUSH, art={"front": ["", "", "", ".www.", ".www."]})
body = arcade_prize_plush.part("body", at=(0, 5, 0), turn=(4, 0, 0))
body.box((-5.5, 0, -4), (11, 10, 8), PLUSH, art={"front": ["", "...wwwww...", "..wwwwwww..", ".wwwwbwwww.", ".wwwwbwwww.", ".wwbbbbbww.", "..wwwbwww..", "...wwwww..."],
                                                 "back": ["", ".....b.....", "", ".....b.....", "", ".....b.....", "", ".....b....."]})
tag = body.part("tag", at=(5.5, 8, -2), turn=(0, 0, -25))
tag.box((0, -6, -1), (1, 6, 4), Skin("#fff6dc", "plain"), art={"left": ["", "rrr.", "", "rrr.", "rr.."]})
head = body.part("head", at=(0, 10, -0.5))
head.box((-6, 0, -4.5), (12, 10, 9), PLUSH, art={"front": ["", "", "..kk....kk..", ".kwkk..kyyk.", "..kk....kk..", "....wwww....", "...wwkkww...", "...wkwwkw...", "....wwww....", ".....b.b.b.."]})
head.box((-2.5, 1, -6), (5, 4, 2), PLUSH_LIGHT, art={"front": [".kkk.", "..k..", "k.k.k", ".k.k."]})
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 5, 9, 0), turn=(0, 0, sign * 18 + (22 if sign > 0 else 0)))
    ear.box((-3, -1, -1.5), (6, 6, 3), PLUSH if sign < 0 else YELLOW, art={"front": ["", ".wwww.", ".wwww.", ".wwww.", "..ww.."]})
    arm = body.part(side + "_arm", at=(sign * 6.5, 8, 0), turn=(-35, 0, sign * -28))
    arm.box((-2, -7, -2), (4, 8, 4), PLUSH if sign < 0 else YELLOW, art={"sides": ["", "", "", "", "", "", "wwww"]})

arcade_claw_walker = Shape("arcade_claw_walker", PALETTE, glow="yYcC")
for side, sign in (("right", -1), ("left", 1)):
    leg = arcade_claw_walker.part(side + "_leg", at=(sign * 6, 17, 0))
    leg.box((-2, -9, -2), (4, 10, 4), CHROME)
    leg.box((-2.5, -11, -2.5), (5, 3, 5), CANDY)
    leg.box((-1.5, -16, -1.5), (3, 6, 3), IRON)
    leg.box((-4, -17, -5), (8, 2, 9), CANDY, art={"front": ["sssssss."]})
body = arcade_claw_walker.part("body", at=(0, 17, 0), turn=(7, 0, 0))
body.box((-9, 0, -7), (18, 4, 14), CANDY, art={"front": ["", ".yy..gggggg..yy..", ".yy..gkkkkg..yy..", ""]})
body.box((-8, 4, -6), (16, 13, 12), PANE, art={"front": ["cC..............", ".c..............", "................", "................", "................", "...mm...........", "..mkkm....OOO...", "..mmmm...OkOkO..", "...mm.....OOO...", ".mmmmmm..OOOOO..", ".m.mm.m.llOOOll.", "..llll.lllllllll", "llllllllllllllll"],
                                               "sides": ["cc..........", "c...........", "", "", "", "", "", "", "....rrr.....", "...rkrkr....", "..rrrrrrr.mm", ".rrrrrrrmmmm", "llllllllllll"]})
for x in (-9, 8):
    for z in (-7, 6):
        body.box((x, 4, z), (1, 13, 1), CHROME)
body.box((-9, 17, -7), (18, 3, 14), AQUA, art={"front": ["", "yyg.gyy.gyy.g.yy", ""], "sides": [ring(14, "g", ".")]})
head = body.part("head", at=(0, 20, -2))
head.box((-4, 0, -4), (8, 5, 8), CHROME, art={"front": ["", ".kkkkkk.", ".kyYkyk.", ".kkkkkk."]})
head.box((-1.5, 5, -1.5), (3, 3, 3), Skin("#ffd83a", "plain"), art={"sides": ["YYY", "yyy"]})
arm = body.part("right_arm", at=(-11, 15, 0), turn=(-55, 0, 8))
arm.box((-2, -9, -2), (4, 11, 4), CHROME, art={"sides": ["", "", "", "kkkk"]})
fore = arm.part("forearm", at=(0, -9, 0), turn=(-20, 0, 0))
fore.box((-1.5, -8, -1.5), (3, 9, 3), IRON)
fore.box((-3, -10, -3), (6, 3, 6), CANDY)
for name, at, turn in (("right_prong", (-2.5, -10, 0), (0, 0, -28)), ("left_prong", (2.5, -10, 0), (0, 0, 28)), ("back_prong", (0, -10, 2.5), (28, 0, 0))):
    prong = fore.part(name, at=at, turn=turn)
    prong.box((-1, -7, -1), (2, 7, 2), CHROME)
    tip = prong.part(name + "_tip", at=(0, -7, 0), turn=(-turn[0] * 2, 0, -turn[2] * 2))
    tip.box((-1, -5, -1), (2, 5, 2), CHROME)
other = body.part("left_arm", at=(11, 15, 0), turn=(-20, 0, -8))
other.box((-2, -12, -2), (4, 14, 4), CHROME, art={"sides": ["", "", "", "", "kkkk"]})
other.box((-3, -17, -3), (6, 6, 6), AQUA, art={"front": ["", ".kkkk.", ".kyyk.", ".kkkk."]})

arcade_token_witch = Shape("arcade_token_witch", PALETTE, glow="yYg")
for side, x in (("right", -2.5), ("left", 2.5)):
    leg = arcade_token_witch.part(side + "_leg", at=(x, 7, 0))
    leg.box((-1.5, -7, -1.5), (3, 7, 3), Skin("#1b1c2b", "cloth"))
    leg.box((-2, -7, -4), (4, 2, 6), CANDY, art={"front": ["gggg"]})
body = arcade_token_witch.part("body", at=(0, 7, 0), turn=(7, 0, 0))
body.box((-6, -3, -4.5), (12, 6, 9), DRESS, art={"sides": ["", "", "", "g..g..g..g..", ".gg.gg.gg.gg"]})
body.box((-4.5, 3, -3.5), (9, 11, 7), DRESS, art={"front": ["...ggg...", "....g....", ".........", "...yyy...", "...yGy...", "...yyy..."]})
body.box((-4, 1, -4.5), (8, 8, 1), APRON, art={"front": ["gggggggg", "", "..yy....", "..yy.yy.", ".....yy."]})
head = body.part("head", at=(0, 14, -0.5), turn=(-7, 0, 0))
head.box((-4, 0, -4), (8, 7, 8), FACE, art={"front": ["", "", ".kk..kk.", ".yk..ky.", "", "..kwkw..", "..kkkk.."]})
head.box((-1, 2, -6), (2, 2, 3), FACE)
head.box((-5, 1, -1), (10, 6, 6), HAIR, inflate=-0.2)
head.box((-7, 6, -7), (14, 2, 14), COIN, art={"sides": [ring(14, "G", ".")]})
hat = head.part("hat", at=(0, 8, 0), turn=(-8, 0, 6))
for level, (width, shift) in enumerate(((10, 0), (8, 0.5), (7, -0.5), (5, 0.5), (3, 0))):
    hat.box((-width / 2 + shift, level * 2, -width / 2), (width, 2, width), COIN, art={"sides": [ring(width, "y", "G"), ring(width, "G", ".")]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 6, 12, 0), turn=(-40, 0, sign * -12))
    arm.box((-2, -9, -2), (4, 10, 4), DRESS, art={"sides": ["", "", "", "", "", "", "", "gggg"]})
    arm.box((-1, -13, -1), (2, 4, 2), FACE)
    if sign < 0:
        staff = arm.part("staff", at=(0, -12, -1), turn=(40, 0, 0))
        staff.box((-0.5, -12, -0.5), (1, 24, 1), Skin("#8a6238", "wood"))
        staff.box((-4, 12, -0.5), (8, 8, 1), COIN, art={side: ["...yy...", ".yGGGGy.", ".GyyyyG.", "yGyGGyGy", "yGyGGyGy", ".GyyyyG.", ".yGGGGy.", "...yy..."] for side in ("front", "back")})
