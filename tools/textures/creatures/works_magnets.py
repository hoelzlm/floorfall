"""The Scrap Magnets: an urchin of bent nails, a hulk built round a horseshoe magnet and the witch wound in copper."""

from drawing import Skin

from .shape import Shape

IRON = Skin("#555a66", "metal")
SOOT = Skin("#2a2730", "metal", 0.7)
NAIL = Skin("#b9bfca", "metal")
RUST = Skin("#9a5430", "metal")
RED = Skin("#c8342c", "metal")
BLUE = Skin("#2f62c8", "metal")
COPPER = Skin("#c8733c", "metal")
DEEP = Skin("#3b2c58", "cloth")
SKIN = Skin("#a9c49a")
SPARK = Skin("#8ff4ff", "plain")

PALETTE = {"k": "#17121a", "c": "#59f0ff", "C": "#e4ffff", "r": "#ff4632", "y": "#ffd83a", "w": "#f3efe0", "s": "#8d929c",
           "n": "#5a2e1a"}


def nail(part, at, turn, long, skin=NAIL):
    spike = part.part("nail_%d_%d_%d" % tuple(int(v * 2) + 60 for v in at), at=at, turn=turn)
    spike.box((-0.5, 0, -0.5), (1, long, 1), skin)
    spike.box((-1, long, -1), (2, 1, 2), skin)


nail_urchin = Shape("nail_urchin", PALETTE, glow="rc")
for side, sign in (("right", -1), ("left", 1)):
    leg = nail_urchin.part(side + "_leg", at=(sign * 2.5, 4, 0))
    leg.box((-1, -4, -1), (2, 4, 2), IRON)
    leg.box((-1.5, -4, -3), (3, 1, 4), RUST)
body = nail_urchin.part("body", at=(0, 9, 0))
body.box((-5, -5, -5), (10, 10, 10), SOOT, art={"front": [
    "", "", "..rr..rr..", ".rrr..rrr.", "..kk..kk..", "..........", "..kwkwkk..", "..kkkkkk.."]})
body.box((-5.5, -5.5, -5.5), (11, 2, 11), RED, inflate=-0.1)
for at, turn in (((0, 5, 0), (0, 0, 0)), ((-4, 4, -2), (20, 0, -45)), ((4, 4, -2), (20, 0, 45)), ((-3, 4, 4), (-42, 0, -30)),
                 ((3, 4, 4), (-42, 0, 30)), ((-5, 0, 0), (0, 0, -90)), ((5, 0, 0), (0, 0, 90)), ((-5, -2, -3), (0, 0, -112)),
                 ((5, -2, -3), (0, 0, 112)), ((0, 1, 5), (-90, 0, 0)), ((0, 4, -4), (42, 0, 0)), ((-4, 0, 5), (-90, 0, -32)),
                 ((4, 0, 5), (-90, 0, 32))):
    nail(body, at, turn, 6, RUST if at[1] == 0 else NAIL)

magnet_hulk = Shape("magnet_hulk", PALETTE, glow="y")
for side, sign in (("right", -1), ("left", 1)):
    leg = magnet_hulk.part(side + "_leg", at=(sign * 5, 13, 0))
    leg.box((-2.5, -10, -2.5), (5, 11, 5), IRON)
    leg.box((-3.5, -13, -4), (7, 4, 8), SOOT)
body = magnet_hulk.part("body", at=(0, 13, 0))
body.box((-5, 0, -4), (10, 8, 8), SOOT, art={"front": ["", "s..ss..s.."]})
body.box((-8, 8, -5), (16, 9, 10), IRON, art={"front": ["", "....kkkkkkkk....", "....kyykkyyk....", "....kkkkkkkk....", "",
                                                       ".....kwkwkw.....", ".....kkkkkk....."]})
body.box((-13, 17, -4), (26, 8, 8), RED)
body.box((-9, 25, -3.5), (18, 4, 7), RED)
for x in (-13, 6):
    body.box((x, 14, -4.5), (7, 3, 9), RED)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 11.5, 15, 0), turn=(-6, 0, sign * -6))
    arm.box((-3, -10, -3.5), (6, 10, 7), RED)
    arm.box((-3.5, -19, -4), (7, 9, 8), NAIL, art={"sides": ["", "", "kkkkkkk", "", "", "kkkkkkk"]})
    for x, z in ((-2, -3), (1, 1), (-1, 3)):
        arm.box((x, -22, z), (1, 3, 1), RUST)

coil_witch = Shape("coil_witch", PALETTE, glow="cC")
for side, x in (("right", -2), ("left", 2)):
    leg = coil_witch.part(side + "_leg", at=(x, 5, 0))
    leg.box((-1, -5, -1), (2, 5, 2), SOOT)
    leg.box((-1.5, -5, -3), (3, 2, 4), IRON)
body = coil_witch.part("body", at=(0, 5, 0))
for level, wide in enumerate((12, 11, 10, 8, 7)):
    body.box((-wide / 2, level * 3, -wide / 2), (wide, 2, wide), COPPER)
    body.box((-wide / 2 + 1, level * 3 + 2, -wide / 2 + 1), (wide - 2, 1, wide - 2), SOOT)
body.box((-3.5, 15, -2.5), (7, 7, 5), DEEP, art={"front": ["", "...c...", "..cc...", ".ccccc.", "...cc..", "...c..."]})
head = body.part("head", at=(0, 22, 0))
head.box((-3, 0, -3), (6, 6, 6), SKIN, art={"front": ["", ".kk.kk", ".Cc.cC", "......", ".kkkk.", ""]})
head.box((-1, 1, -5), (2, 3, 2), SKIN)
head.box((-6, 6, -6), (12, 1, 12), DEEP)
for level, wide in enumerate((8, 6, 4, 2)):
    head.box((-wide / 2, 7 + level * 3, -wide / 2 + level * 0.7), (wide, 2, wide), DEEP)
    head.box((-wide / 2 - 0.5, 9 + level * 3, -wide / 2 + level * 0.7 - 0.5), (wide + 1, 1, wide + 1), COPPER)
head.box((-1, 19, 1.5), (2, 2, 2), SPARK)
arm = body.part("right_arm", at=(-5, 21, 0), turn=(-40, 0, 8))
arm.box((-2, -9, -1.5), (3, 10, 3), DEEP)
arm.box((-1.5, -11, -1), (2, 2, 2), SKIN)
rod = arm.part("rod", at=(-0.5, -10, -1), turn=(40, 0, -8))
rod.box((-0.5, -12, -0.5), (1, 28, 1), IRON)
rod.box((-2.5, 16, -2.5), (5, 5, 5), SPARK, art={"sides": ["cCccc", "ccCcc", "cCcCc", "cccCc", "ccccC"]})
rod.box((-1.5, 13, -1.5), (3, 3, 3), COPPER)
arm = body.part("left_arm", at=(5, 21, 0), turn=(-20, 0, -14))
arm.box((-1, -9, -1.5), (3, 10, 3), DEEP)
arm.box((-0.5, -11, -1), (2, 2, 2), SKIN)
ring = body.part("orbit", at=(0, 17, 0))
for x, z in ((-12, 0), (12, 0), (0, 11), (0, -11)):
    ring.box((x - 1, -1, z - 1), (2, 2, 2), SPARK)
