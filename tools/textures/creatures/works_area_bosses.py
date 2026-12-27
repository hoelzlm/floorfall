"""The Area Bosses of the Works: the Still that rules the distillery and the Crusher that rules the scrapyard."""

from drawing import Skin

from .shape import Shape

COPPER = Skin("#c8713e", "metal")
BRIGHT = Skin("#e8965a", "metal")
VERDIGRIS = Skin("#4f9a86", "metal")
BRASS = Skin("#d9a93c", "metal")
IRON = Skin("#50545f", "metal")
SOOT = Skin("#2a2730", "metal", 0.7)
STEEL = Skin("#a5abb8", "metal")
CHROME = Skin("#dfe4ee", "metal")
MASH = Skin("#e59a22", "hide", 0.8)
FOAM = Skin("#f4ead0", "wool")
PRESS = Skin("#c9a21c", "metal")
HULL = Skin("#8a3a24", "metal")
TEAL = Skin("#2f7c8c", "metal")
RUBBER = Skin("#26232a", "hide", 0.6)

PALETTE = {"k": "#17121a", "o": "#ff8a1e", "y": "#ffe07a", "r": "#d8481e", "w": "#fff6dc", "s": "#8d929c", "b": "#7a5520",
           "a": "#ffb52e", "A": "#ffe58a", "g": "#4f9a86", "c": "#9fe8ff"}


def rivets(width, key="b"):
    return "".join(key if x % 3 == 1 else "." for x in range(width))


def stripes(width, high):
    return ["".join("k" if (x + y) % 8 < 4 else "." for x in range(width)) for y in range(high)]


def grate(width, high):
    rows = ["k" * width]
    for y in range(1, high - 1):
        rows.append("k" + "".join("k" if x % 4 == 3 else "y" if (x + y) % 5 == 0 else "o" for x in range(width - 2)) + "k")
    rows.append("k" * width)
    return rows


big_still = Shape("big_still", PALETTE, glow="oyaA")
for side, sign in (("right", -1), ("left", 1)):
    leg = big_still.part(side + "_leg", at=(sign * 11, 15, 0))
    leg.box((-4.5, -11, -4.5), (9, 12, 9), IRON)
    leg.box((-6.5, -15, -8), (13, 5, 14), SOOT, art={"front": [rivets(13, "s")]})
body = big_still.part("body", at=(0, 15, 0))
body.box((-13, -3, -11), (26, 6, 22), SOOT)
body.box((-17, 3, -14), (34, 24, 28), COPPER, art={
    "front": [rivets(34)] + [""] * 6 + ["." * 8 + row for row in grate(18, 14)] + ["", "", rivets(34)],
    "left": [rivets(28)] + [""] * 22 + [rivets(28)], "right": [rivets(28)] + [""] * 22 + [rivets(28)],
    "back": [rivets(34)] + [""] * 22 + [rivets(34)]})
body.box((-18, 25, -15), (36, 3, 30), BRASS)
body.box((-14, 28, -12), (28, 7, 24), BRIGHT)
body.box((-10, 35, -9), (20, 5, 18), BRIGHT, art={"front": [rivets(20)]})
head = body.part("head", at=(0, 40, -2))
head.box((-7, 0, -7), (14, 13, 13), COPPER, art={"front": [
    "", "..kkk....kkk..", ".kyyyk..kyyyk.", ".kyoyk..kyoyk.", ".kkkkk..kkkkk.", "", "", "...kkkkkkkk...", "...kAaAaAak...",
    "...kkkkkkkk..."]})
head.box((-8, 4, -9), (16, 2, 2), BRASS)
head.box((-5, 13, -5), (10, 4, 10), BRASS)
head.box((-3, 17, -3), (6, 5, 6), COPPER)
neck = head.part("swan", at=(0, 20, 0), turn=(0, 0, 0))
neck.box((-2.5, 0, -2.5), (16, 5, 5), COPPER)
neck.box((13, -4, -2.5), (5, 9, 5), COPPER)
coil = body.part("coil", at=(21, 24, 2))
for level in range(6):
    coil.box((-4 - level % 2, level * 5, -5), (9, 3, 10), BRASS)
    coil.box((-2, level * 5 + 3, -2), (4, 2, 4), VERDIGRIS)
coil.box((-5, -8, -6), (10, 8, 12), IRON, art={"front": ["", "..kkkkkk..", "..kaAaak..", "..kaaAak..", "..kkkkkk.."]})
chimney = body.part("chimney", at=(-10, 34, 8), turn=(-8, 0, 8))
chimney.box((-3.5, 0, -3.5), (7, 22, 7), SOOT)
chimney.box((-5, 22, -5), (10, 3, 10), IRON, art={"top": ["", ".oooooooo.", ".oyyooyyo.", ".oyooooyo.", ".oooyyooo.", ".oooyyooo.", ".oyooooyo.", ".oyyooyyo.", ".oooooooo."]})
arm = body.part("right_arm", at=(-20, 24, 0), turn=(-22, 0, 9))
arm.box((-5, -5, -5), (9, 9, 10), BRASS)
arm.box((-3.5, -20, -3.5), (7, 16, 7), COPPER, art={"sides": ["", "", "bbbbbbb", "", "", "", "", "bbbbbbb"]})
arm.box((-5, -26, -5), (10, 7, 10), STEEL)
mug = arm.part("mug", at=(0, -26, -4), turn=(22, 0, -9))
mug.box((-7, -13, -7), (14, 14, 14), Skin("#7d5530", "wood"), art={"sides": ["", "", "ssssssssssssss", "", "", "", "", "", "", "", "ssssssssssssss"]})
mug.box((-6, 1, -6), (12, 3, 12), FOAM)
arm = body.part("left_arm", at=(18, 16, -6), turn=(-48, 0, -10))
arm.box((-3, -4, -4), (8, 8, 8), BRASS)
arm.box((-1.5, -18, -3), (6, 15, 6), COPPER)
arm.box((-2.5, -23, -4), (8, 6, 8), IRON)
arm.box((0, -26, -7), (3, 3, 10), BRASS, art={"front": ["kkk", "kak", "kkk"]})
wheel = body.part("tap", at=(0, 8, -15))
wheel.box((-6, -1, -2), (12, 2, 2), Skin("#c42b20", "metal"))
wheel.box((-1, -6, -2), (2, 12, 2), Skin("#c42b20", "metal"))

king_crusher = Shape("king_crusher", PALETTE, glow="oyc")
for place, z in (("front", -10), ("hind", 11)):
    for side, sign in (("right", -1), ("left", 1)):
        leg = king_crusher.part(side + "_" + place + "_leg", at=(sign * 16, 18, z))
        leg.box((-4, -10, -4), (8, 11, 8), PRESS, art={"sides": stripes(8, 4)})
        leg.box((-2.5, -15, -2.5), (5, 6, 5), CHROME)
        leg.box((-6, -18, -7), (12, 4, 13), IRON, art={"front": ["s.ss.ss.ss.s"]})
body = king_crusher.part("body", at=(0, 18, 0))
body.box((-20, -3, -16), (40, 12, 33), HULL, art={"sides": ["", rivets(40, "s")] + [""] * 8 + [rivets(40, "s")]})
for side, sign in (("right", -1), ("left", 1)):
    body.box((sign * 17 - 3, 9, -5), (6, 29, 14), PRESS, art={"sides": [""] * 3 + stripes(14, 5)})
    body.box((sign * 17 - 2, 38, -2), (4, 8, 8), CHROME)
body.box((-14, 9, -13), (28, 3, 26), STEEL, art={"front": ["kwk.kwk.kwk.kwk.kwk.kwk.kwk."]})
for x in (-12, -6, 0, 6):
    body.box((x + 1, 12, -12), (4, 5, 4), CHROME)
jaw = body.part("jaw", at=(0, 27, 12), turn=(-4, 0, 0))
jaw.box((-14, 0, -28), (28, 13, 30), HULL, art={
    "front": ["", rivets(28, "s"), "", "..kkkkkk........kkkkkk..", "..kyyyyk........kyyyyk..", "..kyooyk........kyooyk..",
              "..kyooyk........kyooyk..", "..kkkkkk........kkkkkk.."],
    "left": ["", rivets(30, "s")], "right": ["", rivets(30, "s")], "top": stripes(28, 30)[:2]})
for x in (-12, -7, -2, 3, 8):
    jaw.box((x + 0.5, -5, -27), (3, 5, 3), CHROME)
for x in (-13, 10):
    for z in (-20, -12, -4):
        jaw.box((x, -4, z), (3, 4, 3), CHROME)
crown = jaw.part("crown", at=(0, 13, -13))
for x, z, wide, deep in ((-12, -11, 24, 3), (-12, 9, 24, 3), (-12, -8, 3, 17), (9, -8, 3, 17)):
    crown.box((x, 0, z), (wide, 4, deep), CHROME, art={"sides": ["", "s" * wide]})
for x, high in ((-12, 9), (-6.5, 6), (-2, 11), (3.5, 6), (9, 9)):
    crown.box((x, 4, -11), (4, high, 3), CHROME)
    crown.box((x, 4 + high, -11), (4, 3, 3), Skin("#ffb52e", "plain"), art={"sides": ["Aaaa", "aaaa", "aaaA"]})
for side, sign, skin in (("right", -1, TEAL), ("left", 1, PRESS)):
    arm = body.part(side + "_arm", at=(sign * 21, 12, -6), turn=(-22, 0, sign * -8))
    arm.box((-3, -4, -4), (6, 8, 8), IRON)
    arm.box((-2, -15, -2.5), (4, 12, 5), CHROME)
    arm.box((-4, -25, -6), (8, 11, 12), skin, art={"sides": ["", ".kkkk.", ".kcck.", ".kkkk."]})
    for x in (-4, 1):
        arm.box((x, -29, -6), (3, 4, 12), RUBBER)
