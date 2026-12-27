"""The Night Welders: an imp of hot slag, a boiler on legs and the sister who keeps the seams shut."""

from drawing import Skin

from .shape import Shape

CRUST = Skin("#3a2b2e", "marble")
EMBER = Skin("#ff8a1e", "plain")
IRON = Skin("#555a66", "metal")
SOOT = Skin("#2a2730", "metal", 0.7)
BOILER = Skin("#7a4636", "metal")
BRASS = Skin("#cf9c3a", "metal")
LEATHER = Skin("#8a5a32", "hide", 0.8)
CANVAS = Skin("#4f6d78", "cloth")
STEEL = Skin("#a9afbc", "metal")
BOTTLE = Skin("#3f7a52", "metal")
MASK = Skin("#c9c2ae", "metal", 0.8)
FLAME = Skin("#7fe4ff", "plain")

PALETTE = {"k": "#17121a", "o": "#ff8a1e", "y": "#ffe07a", "r": "#d8481e", "c": "#59f0ff", "C": "#e4ffff", "b": "#7a5520",
           "w": "#f3efe0", "s": "#8d929c", "R": "#c42b20"}


def cracks(width, high, step=5):
    rows = []
    for y in range(high):
        rows.append("".join("y" if (x * 2 + y * 3) % (step * 3) == 0 else "o" if (x + y * 2) % step == 0 and y % 3 else "."
                            for x in range(width)))
    return rows


slag_imp = Shape("slag_imp", PALETTE, glow="oyc")
for side, sign in (("right", -1), ("left", 1)):
    leg = slag_imp.part(side + "_leg", at=(sign * 2, 5, 0))
    leg.box((-1, -5, -1), (2, 5, 2), CRUST)
    leg.box((-1.5, -5, -3), (3, 1, 3), SOOT)
body = slag_imp.part("body", at=(0, 5, 0), turn=(8, 0, 0))
body.box((-4, 0, -3), (8, 7, 6), CRUST, art={"front": cracks(8, 7, 4), "back": cracks(8, 7)})
head = body.part("head", at=(0, 7, -1))
head.box((-4, 0, -4), (8, 7, 7), CRUST, art={"front": [
    "", ".bb..bb.", "byybbyyb", ".bb..bb.", "........", ".oyyyyo.", "..kook.."], "top": cracks(8, 7)})
for side, sign in (("right", -1), ("left", 1)):
    horn = head.part(side + "_ear", at=(sign * 3, 6, -1), turn=(0, 0, sign * 28))
    horn.box((-1, 0, -1), (2, 4, 2), EMBER)
    horn.box((-0.5, 4, -0.5), (1, 2, 1), SOOT)
    arm = body.part(side + "_arm", at=(sign * 5, 6, 0), turn=(-25, 0, sign * -12))
    arm.box((-1, -6, -1), (2, 7, 2), CRUST, art={"sides": ["", "", "", "oo"]})
    if side == "right":
        ladle = arm.part("ladle", at=(0, -6, -1), turn=(25, 0, 0))
        ladle.box((-0.5, -0.5, -8), (1, 1, 9), IRON)
        ladle.box((-2.5, -2, -12), (5, 3, 5), SOOT, art={"top": [".....", ".oyo.", ".yyo.", ".ooy.", "....."]})
tail = body.part("tail", at=(0, 2, 3), turn=(35, 0, 0))
tail.box((-0.5, -0.5, 0), (1, 1, 6), CRUST)
tail.box((-1, -1, 6), (2, 2, 2), EMBER)

boiler_brute = Shape("boiler_brute", PALETTE, glow="oyr")
for side, sign in (("right", -1), ("left", 1)):
    leg = boiler_brute.part(side + "_leg", at=(sign * 6, 9, 0))
    leg.box((-3, -7, -3), (6, 8, 6), IRON)
    leg.box((-4, -9, -5), (8, 3, 9), SOOT, art={"front": ["s.s..s.s"]})
body = boiler_brute.part("body", at=(0, 9, 0))
rivets = ["b.b.b.b.b.b.b.b"]
body.box((-9, 0, -8), (18, 18, 16), BOILER, art={"front": rivets + [""] * 7 + [
    "...kkkkkkkkkkkk...", "...koyoyyoyoyok...", "...kykyokyoykok...", "...koykyoykyoyk...", "...kokoykokyoko...",
    "...koyoyoyoyoyk...", "...kkkkkkkkkkkk..."], "back": rivets, "left": rivets + [""] * 16 + rivets, "right": rivets})
for y in (3, 13):
    body.box((-9.5, y, -8.5), (19, 2, 17), IRON)
body.box((-7, 18, -6), (14, 3, 12), BOILER)
chimney = body.part("chimney", at=(4, 20, 3), turn=(-8, 0, 6))
chimney.box((-2.5, 0, -2.5), (5, 10, 5), SOOT)
chimney.box((-3.5, 10, -3.5), (7, 2, 7), IRON, art={"top": ["", ".ooooo.", ".oyyyo.", ".oyyyo.", ".oyyyo.", ".ooooo."]})
head = body.part("head", at=(0, 18, -6))
head.box((-4, 0, -4), (8, 7, 7), IRON, art={"front": ["", "kkkkkkkk", "kyykkyyk", "kyokkoyk", "kkkkkkkk", ".s.s.s.s", ""]})
head.box((-1, 7, -1), (2, 2, 2), BRASS)
head.box((-3, 9, -0.5), (6, 6, 2), BRASS, art={"front": [".wwww.", "wwwRww", "wwRwww", "wkwwww", "wwwwww", ".wwww."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 11, 15, 0), turn=(-8, 0, sign * -8))
    arm.box((-3, -4, -3), (6, 7, 6), BRASS)
    arm.box((-2, -13, -2), (4, 10, 4), IRON, art={"sides": ["", "", "bbbb", "", "", "bbbb"]})
    arm.box((-4, -19, -4), (8, 7, 8), SOOT, art={"front": ["", ".kkkkkk.", ".koooook"[:8], ".koyyyk.", ".kkkkkk.", "", ""]})

flux_sister = Shape("flux_sister", PALETTE, glow="cC")
for side, x in (("right", -2), ("left", 2)):
    leg = flux_sister.part(side + "_leg", at=(x, 6, 0))
    leg.box((-1.5, -6, -1.5), (3, 6, 3), SOOT)
    leg.box((-2, -6, -3), (4, 2, 5), LEATHER)
body = flux_sister.part("body", at=(0, 6, 0))
body.box((-6, -3, -4), (12, 8, 8), CANVAS)
body.box((-4.5, 5, -3), (9, 13, 6), CANVAS)
body.box((-4, -5, -5), (8, 20, 1), LEATHER, art={"front": ["k......k", "........", "........", "..kkkk..", "..k..k..", "..kkkk.."]})
for x in (-5, 1):
    body.box((x, 3, 3), (4, 14, 4), BOTTLE, art={"sides": ["", "ssss", "", "", "wwww"]})
    body.box((x + 1, 17, 4), (2, 2, 2), BRASS)
head = body.part("head", at=(0, 18, 0))
head.box((-3.5, 0, -3), (7, 7, 6), CRUST)
head.box((-5, -1, -5), (10, 10, 3), MASK, art={"front": [
    "..........", "..........", ".kkkkkkkk.", ".kcCccCck.", ".kccccccck"[:10], ".kkkkkkkk.", "..........", "...s..s...", "...s..s..."]})
head.box((-4.5, 7, -3), (9, 3, 7), LEATHER)
arm = body.part("right_arm", at=(-6, 16, 0), turn=(-55, 0, 4))
arm.box((-2, -10, -2), (3, 11, 3), CANVAS)
arm.box((-2.5, -13, -2.5), (4, 4, 4), LEATHER)
torch = arm.part("torch", at=(-0.5, -12, -1), turn=(55, 0, -4))
torch.box((-1, -1, -8), (2, 2, 9), BRASS)
torch.box((-0.5, -0.5, -10), (1, 1, 2), IRON)
torch.box((-1, -1, -13), (2, 2, 3), FLAME, art={"sides": ["CCc", "cCc"]})
arm = body.part("left_arm", at=(6, 16, 0), turn=(-20, 0, -6))
arm.box((-1, -10, -2), (3, 11, 3), CANVAS)
arm.box((-1.5, -13, -2.5), (4, 4, 4), LEATHER)
arm.box((0, -22, -1), (1, 10, 1), STEEL)
