"""The Bosses of Floor 4: a stationmaster who is the clock, a grandmother with a railway on her back, and a man in a carriage."""

from drawing import Skin

from . import night_burrowers as dug
from . import night_couplers as gang
from . import night_shift as staff
from .shape import Shape

CLOCK = Skin("#f3ecd2", "plain")
VELOUR = Skin("#141c33", "cloth")
STONE = Skin("#7d7a78", "marble")
GRIME = Skin("#3c4a50", "metal")


def dial(size, hand):
    """A round clock face in a brass rim, `size` pixels across."""
    middle = (size - 1) / 2
    rows = []
    for y in range(size):
        row = ""
        for x in range(size):
            far = ((x - middle) ** 2 + (y - middle) ** 2) ** 0.5
            if far > middle + 0.4:
                row += "."
            elif far > middle - 0.8:
                row += "g"
            elif size >= 12 and far > middle - 2.4 and (x + y) % 3 == 0 and min(abs(x - middle), abs(y - middle)) < 1.2:
                row += "t"
            elif abs(x - middle) < 0.6 and y <= middle and far < hand or abs(x - y) < 1 and x > middle and far < hand - 0.6:
                row += "k"
            else:
                row += "E"
        rows.append(row)
    return rows


night_stationmaster = Shape("night_stationmaster", staff.PALETTE, glow="eErR")
staff.legs(night_stationmaster, 28, 5, 4, VELOUR)
body = night_stationmaster.part("body", at=(0, 28, 0), turn=(6, 0, 0))
body.box((-9, 0, -5), (18, 24, 10), VELOUR, art={"front": ["g.g............g.g", ".g.g..........g.g.", "..gg..wwwwww..gg..", "....w.wwttww.w....", "......wwttww......", ".g.....wttw.....g.", "", "", "", "", "", "", "", "", "", "", "", ".g......kk......g.", "........kk........", "gggggggggggggggggg", "GGGGGGGggggGGGGGGG"],
                                                 "back": [""] * 19 + ["g" * 18, "G" * 18]})
clock = body.part("heart", at=(0, 11, -5.5))
clock.box((-6, -6, -1), (12, 12, 2), staff.BRASS, art={"front": dial(12, 4.5)})
for side, sign in (("right", -1), ("left", 1)):
    tails = body.part(side + "_coat", at=(sign * 5.5, 1, 1), turn=(5, 0, sign * 7))
    tails.box((-5, -23, -5.5), (10, 25, 11), VELOUR, art={"front": ["g........."] * 19 + ["d.d.d.d.d.", ".dd.dd.dd.", "d..d.d...d"], "sides": [""] * 21 + ["d..d.d..d.d", "dd.ddd.d.dd", "d.d.d..d..d"]}, inflate=-0.1 * sign)
    shoulder = body.part(side + "_shoulder", at=(sign * 11, 21, 0), turn=(0, 0, sign * -10))
    shoulder.box((-5, 0, -6), (10, 4, 12), staff.BRASS, art={"top": ["GgGgGgGgGg"] * 12})
    for z in (-6, -3, 0, 3):
        shoulder.box((-5 if sign < 0 else 3, -4, z + 0.5), (2, 4, 2), staff.BRASS)
    lamp = shoulder.part(side + "_lamp", at=(0, 4, 0))
    lamp.box((-2.5, 0, -2.5), (5, 6, 5), staff.RED_GLASS, art={"sides": ["kkkkk", "rrRrr", "rRwRr", "rRwRr", "rrRrr", "kkkkk"]})
head = body.part("head", at=(0, 24, -2), turn=(-6, 0, 0))
head.box((-2, 0, -2), (4, 3, 4), staff.BONE)
staff.skull(head, (-5, 2, -5), (10, 11, 10), ["", "", "", "kkkk..kkkk", "keEk..kEek", "kEEk..kEEk", "kkkk..kkkk", "....kk....", "bbbbbbbbbb", "kbkbkbkbkb", "b.b.b.b.b."])
head.box((-7, 3, -6), (14, 3, 3), Skin("#c9c6bd", "wool"))
for x in (-7.5, 4.5):
    head.box((x, 0, -5.8), (3, 4, 3), Skin("#c9c6bd", "wool"))
hat = head.part("hat", at=(0, 12, 0), turn=(-4, 0, 3))
hat.box((-8, 0, -8), (16, 2, 16), VELOUR, art={"sides": ["g" * 16]})
hat.box((-6, 2, -6), (12, 14, 12), VELOUR, art={"sides": ["g" * 12] + [""] * 9 + ["t" * 12, "t" * 12, "t" * 12]})
hat.box((-4, 4, -7.2), (8, 8, 1), staff.BRASS, art={"front": dial(8, 2.8)})
arm = body.part("right_arm", at=(-12, 20, 0), turn=(-34, 0, 6))
arm.box((-3, -14, -3), (6, 16, 6), VELOUR, art={"sides": [""] * 11 + ["gggggg", "", "gggggg"]})
arm.box((-2, -21, -2), (4, 7, 4), staff.BONE)
paddle = arm.part("paddle", at=(0, -20, 0), turn=(64, 0, 0))
paddle.box((-1, -8, -1), (2, 20, 2), staff.LEATHER)
paddle.box((-7, 12, -1), (14, 14, 2), Skin("#efe9d6", "metal"), art={"front": ["....rrrrrr....", "..rrrrrrrrrr..", ".rrrwwwwwwrrr.", ".rrwwwwwwwwrr.", "rrwwwwwwwwwwrr", "rrwwwwwwwwwwrr", "rrRRRRRRRRRRrr", "rrRRRRRRRRRRrr", "rrwwwwwwwwwwrr", "rrwwwwwwwwwwrr", ".rrwwwwwwwwrr.", ".rrrwwwwwwrrr.", "..rrrrrrrrrr..", "....rrrrrr...."],
                                                                              "back": ["r" * 14] + ["r............r"] * 12 + ["r" * 14]})
arm = body.part("left_arm", at=(12, 20, 0), turn=(-52, 0, -8))
arm.box((-3, -14, -3), (6, 16, 6), VELOUR, art={"sides": [""] * 11 + ["gggggg", "", "gggggg"]})
arm.box((-2, -20, -2), (4, 6, 4), staff.BONE)
watch = arm.part("bell", at=(0, -20, 0), turn=(52, 0, 0))
watch.box((-0.5, -9, -0.5), (1, 9, 1), staff.BRASS)
watch.box((-3.5, -16, -1), (7, 7, 2), staff.BRASS, art={"front": dial(7, 2.6), "back": dial(7, 2.6)})

night_gravel_mother = Shape("night_gravel_mother", dug.PALETTE, glow="eE")
body = night_gravel_mother.part("body", at=(0, 20, 0), turn=(-4, 0, 0))
fur = [""] * 17 + ["K.K..K.K.K..K.K..K.K.K..K.K.", "KKKKKKKKKKKKKKKKKKKKKKKKKKKK", ".K.KK.K.KK.K.KK.K.KK.K.KK.K."]
body.box((-15, -6, -14), (30, 22, 28), dug.DUSK, art={"left": fur, "right": fur, "back": fur})
body.box((-12, -8, -11), (24, 3, 23), dug.VELVET)
for n, (x, z, wide, high, deep) in enumerate(((-13, -12, 11, 6, 10), (1, -11, 12, 8, 9), (-11, 0, 9, 9, 11), (0, 0, 13, 6, 12), (-6, -6, 10, 11, 9))):
    body.box((x, 15, z), (wide, high, deep), STONE, art={"top": ["", ".b..b...b", "", "...b..b"], "sides": ["b..b...b.b..b", "", "..b...b....b"]})
for n, (x, turn) in enumerate(((-7, -16), (6, 12))):
    rail = body.part(f"rail_{n}", at=(x, 16, 4), turn=(-24, 0, turn))
    rail.box((-1.5, 0, -1), (3, 26, 1), dug.RUST)
    rail.box((-0.5, 0, 0), (1, 26, 2), dug.RUST)
    rail.box((-1, 0, 2), (2, 26, 1), dug.RUST)
for n, y in enumerate((9, 17)):
    tie = body.part(f"sleeper_{n}", at=(0, 16 + y, 0 + 5 * n), turn=(-24, 0, -8 + 14 * n))
    tie.box((-13, -2, 0), (26, 4, 3), dug.TIMBER, art={"front": ["r........................r"] * 2, "back": ["r........................r"] * 2})
for x, z, high in ((-12, -9, 5), (9, -9, 6), (11, 3, 4), (-3, 9, 6)):
    body.box((x, 21, z), (1, high, 1), dug.PALE)
    body.box((x - 2, 21 + high - 2, z - 2), (5, 2, 5), dug.MUSHROOM, art={"sides": ["eEeEe", ".e.e."], "top": ["eEe.e", "EeeE.", ".eEee"]})
head = body.part("head", at=(0, 3, -14), turn=(8, 0, 0))
head.box((-10, -8, -10), (20, 17, 11), dug.VELVET, art={"front": ["s.ss.ss..ss.ss.ss.s.", ".s..s......s..s...s.", "", "..ss............ss..", "...sss........sss...", ".....s........s....."]})
head.box((-10.5, 6, -9), (21, 6, 10), Skin("#b9b1ac", "wool"))
bun = head.part("bun", at=(0, 11, -2), turn=(-16, 0, 0))
bun.box((-4.5, 0, -4), (9, 7, 8), Skin("#c9c2bd", "wool"))
bun.box((-9, 3, -0.5), (18, 1, 1), dug.CLAW)
glasses = head.part("goggles", at=(0, 2.5, -10.6))
for x in (-9, 3):
    glasses.box((x, -3, -0.5), (6, 6, 1), dug.RUST, art={"front": ["rrrrrr", "rKKwKr", "rKwKKr", "rwKwKr", "rKKKwr", "rrrrrr"]})
glasses.box((-3, 0, -0.5), (6, 1, 1), dug.RUST)
jaw = head.part("jaw", at=(0, -7, -3), turn=(10, 0, 0))
jaw.box((-8, -4, -8), (16, 4, 10), dug.PALE, art={"front": ["wwk.wwkkww.kwwkw", ".w..w....w..w.w."]})
dug.snout(head.part("face", at=(0, -3, 0)), -11, 9, 13)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 15, 3, -8), turn=(-36, sign * -10, sign * 10))
    arm.box((-5, -14, -5), (10, 18, 10), dug.DUSK, art={"sides": [""] * 15 + ["K.K.K.K.K.", "KKKKKKKKKK"]})
    hand = arm.part(side + "_hand", at=(0, -12, 0), turn=(-20, sign * -10, 0))
    dug.claw(hand, side, sign, 12)
    leg = night_gravel_mother.part(side + "_hind_leg", at=(sign * 10, 15, 9))
    leg.box((-5, -15, -5), (10, 17, 10), dug.DUSK)
    leg.box((-4.5, -15, -9), (9, 3, 5), dug.PINK)
tail = body.part("tail", at=(0, -1, 14), turn=(52, 0, 0))
tail.box((-2, -14, -2), (4, 16, 4), dug.PINK)

night_big_shunt = Shape("night_big_shunt", gang.PALETTE, glow="oOcC")
for side, sign in (("right", -1), ("left", 1)):
    leg = night_big_shunt.part(side + "_leg", at=(sign * 8, 20, 1))
    leg.box((-5, -16, -5), (10, 18, 10), gang.JACKET, art={"front": ["", "", "", ".SSSSSSSS.", ".S......S.", ".SSSSSSSS."]})
    leg.box((-6, -20, -8), (12, 6, 14), gang.RUBBER, art={"front": ["", "SSSSSSSSSSSS", "SkSkSkSkSkSk", "SSSSSSSSSSSS"]})
body = night_big_shunt.part("body", at=(0, 20, 0), turn=(4, 0, 0))
cab = ["s" * 30, "s" + "." * 28 + "s", "s.SSSSSSSSSSSSSSSSSSSSSSSSSS.s"] + ["s.SccccccccccSSSSccccccccccS.s"] * 2 + ["s.ScCcccccCccSkkSccCcccccCcS.s", "s.SCccccccccCSkkSCccccccccCS.s"] + ["s.SccccccccccSSSSccccccccccS.s"] * 2 + ["s.SSSSSSSSSSSSSSSSSSSSSSSSSS.s", "s" + "." * 28 + "s", "w" * 30, "w" * 30, "s" + "." * 28 + "s",
       "s..KKKKK....mm..l.....KKKKK..s", "s.KOOOOOK..m..m.l....KOOOOOK.s", "s.KOwwwOK....m..l....KOwwwOK.s", "s.KOwwwOK...m...l....KOwwwOK.s", "s.KOOOOOK..mmmm.lll..KOOOOOK.s", "s..KKKKK..............KKKKK..s", "s" + "." * 28 + "s", ("gk" * 15), ("kg" * 15), "s" * 30]
body.box((-15, 0, -10), (30, 24, 18), gang.PANEL, art={"front": cab, "sides": ["s" * 18, "", "", "SSSSSSSSSSSSSSSSSS"] + ["Sccc.cccS.Sccc.ccS"] * 5 + ["SSSSSSSSSSSSSSSSSS", "", "w" * 18, "w" * 18]})
body.box((-12, 24, -8), (24, 4, 14), GRIME, art={"sides": ["S.S.S.S.S.S.S.S.S.S.S.S."]})
body.box((-14, -4, -9), (28, 5, 16), GRIME)
for x in (-11, 5):
    body.box((x, 0, -14), (6, 6, 5), gang.STEEL, art={"front": [".SSSS.", "SssssS", "SskksS", "SskksS", "SssssS", ".SSSS."]})
hook = body.part("coupling", at=(0, 2, -11))
hook.box((-1.5, -6, -3), (3, 8, 3), gang.STEEL)
hook.box((-1.5, -7, -5), (3, 3, 4), gang.STEEL)
for x, high in ((-10, 12), (8, 9)):
    pipe = body.part(f"pipe_{high}", at=(x + 1, 24, 7), turn=(-8, 0, 0))
    pipe.box((-2, -8, -1), (4, high + 8, 4), gang.COPPER, art={"sides": ["kkkk", "SSSS"]})
head = body.part("head", at=(0, 27, -2), turn=(-4, 0, 0))
head.box((-5.5, 0, -5.5), (11, 11, 11), gang.SKIN, art={"front": ["", "", "", "KKKKKKKKKKK", "KKooKKKooKK", "KKoOKKKOoKK", "KKKKKKKKKKK", "....ppp....", ".kkkkkkkkk.", ".kwkgkwkwk.", "..k.....k.."]})
head.box((-6.5, -1, -6.5), (13, 5, 3), Skin("#7a3a1c", "wool"), art={"front": ["....kkkk....."]})
cap = head.part("cap", at=(0, 9, 0), turn=(-6, 0, -8))
cap.box((-6.5, 0, -6.5), (13, 5, 13), gang.CLOTH, art={"front": [".....ggg.....", "....gGgGg....", "ggggggggggggg"], "sides": ["", "", "ggggggggggggg"]})
cap.box((-5.5, 0, -10), (11, 1, 4), gang.RUBBER)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 17, 20, 0), turn=(-16, 0, sign * 8))
    arm.box((-4.5, -4, -6), (9, 9, 12), gang.RUBBER, art={"sides": ["", "SSSSSSSSSSSS", "", "SSSSSSSSSSSS"]})
    arm.box((-4, -20, -4), (8, 17, 8), gang.SKIN, art={"sides": ["", "", "", ".mmm.l..", "m..m.ll.", "..m..l.l", ".mmm.ll.", "", "", "KKKKKKKK", "KKKKKKKK"]})
    arm.box((-4.5, -24, -4.5), (9, 5, 9), gang.RUBBER)
    beam = arm.part(side + "_beam", at=(0, -22, 0), turn=(0, 0, 0))
    beam.box((-1.5, -14, -2.5), (3, 20, 1), gang.STEEL)
    beam.box((-0.5, -14, -1.5), (1, 20, 3), gang.STEEL)
    beam.box((-1, -14, 1.5), (2, 20, 1), gang.STEEL)
