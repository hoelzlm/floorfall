"""The Bosses of the Works' newer Factions: the Foreman of the night shift and the Madam of the scrap magnets."""

from drawing import Skin

from .shape import Shape
from .works_magnets import BLUE, COPPER, IRON, NAIL, PALETTE as MAGNET_PALETTE, RED, SKIN, SOOT, SPARK, nail
from .works_welders import BRASS, CRUST, EMBER, LEATHER, PALETTE as WELDER_PALETTE, STEEL, cracks

HAT = Skin("#f0b81e", "metal", 0.6)
VEST = Skin("#e4701c", "cloth")
SHIRT = Skin("#4a5058", "cloth")
BEARD = Skin("#4a3426", "wool")
GOWN_RED = Skin("#a8242c", "cloth")
GOWN_BLUE = Skin("#24408c", "cloth")
PALE = Skin("#e6d6cc")
HAIR = Skin("#d9dbe4", "wool")

foreman_slag = Shape("foreman_slag", WELDER_PALETTE, glow="oyrc")
for side, sign in (("right", -1), ("left", 1)):
    leg = foreman_slag.part(side + "_leg", at=(sign * 7, 15, 0))
    leg.box((-3.5, -11, -3.5), (7, 11, 7), SHIRT)
    leg.box((-4.5, -15, -6), (9, 5, 11), SOOT, art={"front": ["sssssssss"]})
body = foreman_slag.part("body", at=(0, 15, 0), turn=(5, 0, 0))
body.box((-10, -2, -8), (20, 8, 16), LEATHER, art={"front": ["kkkkkkkkkkkkkkkkkkkk", "kkkkkkkkbbbbkkkkkkkk"]})
body.box((-13, 6, -9), (26, 20, 18), VEST, art={
    "front": [""] * 6 + ["wwwwwwwwwwwwwwwwwwwwwwwwww", "wwwwwwwwwwwwwwwwwwwwwwwwww"] + [""] * 6 + ["wwwwwwwwwwwwwwwwwwwwwwwwww"],
    "back": [""] * 6 + ["wwwwwwwwwwwwwwwwwwwwwwwwww", "wwwwwwwwwwwwwwwwwwwwwwwwww"],
    "left": [""] * 14 + ["wwwwwwwwwwwwwwwwww"], "right": [""] * 14 + ["wwwwwwwwwwwwwwwwww"]})
body.box((-5, 7, -10), (10, 18, 1), SHIRT, art={"front": ["", "....kk....", "....kk....", "....ky....", "....kk...."]})
body.box((2, 16, -11), (7, 7, 2), STEEL, art={"front": [".......", ".kkkkk.", ".kRRRk.", ".kRwRk.", ".kRRRk.", ".kkkkk."]})
head = body.part("head", at=(0, 26, -3), turn=(-5, 0, 0))
head.box((-6, 0, -6), (12, 11, 11), CRUST, art={"front": [
    "", "", "kkkk....kkkk", ".oyk....kyo.", "..k......k..", "", "", "..kkkkkkkk..", "..kwkwkwkk.."], "left": cracks(11, 11)})
head.box((-7, -4, -7), (14, 6, 5), BEARD, art={"front": ["", "...kkkkkkkk...", "...okykoykk..."]})
head.box((1.5, -1, -11), (2, 2, 5), LEATHER, art={"front": ["yo", "or"]})
head.box((-7, 9, -7), (14, 5, 13), HAT)
head.box((-8, 9, -10), (16, 1, 18), HAT)
head.box((-1.5, 14, -6), (3, 1, 11), HAT)
head.box((-2.5, 10, -9), (5, 4, 2), STEEL, art={"front": [".....", ".CCC.", ".CCC."]})
arm = body.part("right_arm", at=(-17, 23, 0), turn=(-28, 0, 7))
arm.box((-4, -6, -4.5), (9, 9, 9), SHIRT)
arm.box((-3, -18, -3.5), (7, 13, 7), CRUST, art={"sides": cracks(7, 13)})
arm.box((-3.5, -22, -4), (8, 6, 8), LEATHER)
wrench = arm.part("wrench", at=(0.5, -19, -1), turn=(100, 0, -7))
wrench.box((-1.5, -10, -1.5), (3, 34, 3), STEEL)
wrench.box((-7, 24, -2), (14, 6, 4), STEEL)
wrench.box((-7, 30, -2), (4, 9, 4), STEEL)
wrench.box((3, 30, -2), (4, 9, 4), STEEL)
arm = body.part("left_arm", at=(17, 23, 0), turn=(-22, 0, -8))
arm.box((-5, -6, -4.5), (9, 9, 9), SHIRT)
arm.box((-4, -18, -3.5), (7, 13, 7), CRUST, art={"sides": cracks(7, 13)})
arm.box((-4.5, -22, -4), (8, 6, 8), LEATHER)
press = arm.part("control", at=(-0.5, -24, -2), turn=(22, 0, 8))
press.box((-5, -6, -5), (10, 6, 10), HAT, art={"sides": ["kkkkkkkkkk", "", "", "", "kkkkkkkkkk"]})
press.box((-3, 0, -3), (6, 3, 6), Skin("#d8261e", "plain"))
tank = body.part("tank", at=(0, 12, 9))
for x in (-9, 1):
    tank.box((x, 0, 0), (8, 18, 7), Skin("#7a4636", "metal"), art={"back": ["", "bbbbbbbb", "", "", "", "", "", "", "", "", "", "", "", "", "bbbbbbbb"]})
    tank.box((x + 2, 18, 1), (4, 10, 4), SOOT)
    tank.box((x + 1, 28, 0), (6, 2, 6), IRON, art={"top": ["", ".oooo.", ".oyyo.", ".oyyo.", ".oooo."]})

madam_magnet = Shape("madam_magnet", MAGNET_PALETTE, glow="cCr")
for side, sign in (("right", -1), ("left", 1)):
    leg = madam_magnet.part(side + "_leg", at=(sign * 5, 12, 0))
    leg.box((-2, -12, -2), (4, 12, 4), SOOT)
body = madam_magnet.part("body", at=(0, 12, 0))
for y, wide, deep in ((-9, 26, 22), (-3, 23, 19), (3, 19, 16), (9, 14, 12)):
    half = wide // 2
    for x, skin in ((-half, GOWN_RED), (0, GOWN_BLUE)):
        body.box((x, y, -deep / 2), (half, 6, deep), skin, art={"sides": ["", "", "", "", "y" * deep]})
body.box((-6, 15, -4), (6, 14, 8), RED, art={"front": ["", "", "..ww..", "..ww..", "..ww..", "..ww.."]})
body.box((0, 15, -4), (6, 14, 8), BLUE, art={"front": ["", "", "", ".wwww.", ".wwww."]})
body.box((-7, 27, -5), (14, 3, 10), IRON)
head = body.part("head", at=(0, 30, 0))
head.box((-5, 0, -5), (10, 11, 9), PALE, art={"front": [
    "", "", ".kkk..kkk.", ".krk..kck.", "..k....k..", "", "..........", "...rrrr...", "....rr...."]})
head.box((-6, 8, -6), (12, 5, 11), HAIR)
head.box((-6, 1, 0), (12, 8, 5), HAIR)
head.box((-8, 13, -3), (16, 5, 6), IRON)
for x, skin in ((-12, RED), (5, BLUE)):
    head.box((x, 15, -3), (7, 14, 6), skin)
    head.box((x, 29, -3), (7, 5, 6), NAIL)
head.box((-5, 13, -3.5), (10, 3, 7), RED)
for side, sign, skin in (("right", -1, RED), ("left", 1, BLUE)):
    arm = body.part(side + "_arm", at=(sign * 9, 27, 0), turn=(-20, 0, sign * -18))
    arm.box((-3, -4, -3), (6, 7, 6), skin)
    arm.box((-1.5, -12, -1.5), (3, 9, 3), PALE)
    arm.box((-2, -23, -2), (4, 12, 4), skin)
    arm.box((-3, -27, -3), (6, 4, 6), skin)
    for x, z in ((-2.5, -2), (0, 1.5), (2, -1)):
        arm.box((x, -30, z), (1, 3, 1), NAIL)
ring = body.part("orbit", at=(0, 26, 0))
for x, z, turn in ((-20, 0, (0, 0, 20)), (20, 0, (0, 0, -20)), (0, 17, (25, 0, 0)), (-14, -12, (-30, 0, 40)), (14, -12, (-30, 0, -40))):
    nail(ring, (x, 0, z), turn, 9)
