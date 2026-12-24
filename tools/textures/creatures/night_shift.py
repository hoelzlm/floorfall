"""The Last Shift: railway staff whom nobody ever told that the line had closed. Bone, moth-eaten uniforms, brass."""

from drawing import Skin
from .shape import Shape

BONE = Skin("#d9d6bd", "hide", 0.8)
UNIFORM = Skin("#27405e", "cloth")
DARKER = Skin("#1a2c43", "cloth")
WAISTCOAT = Skin("#7a2f36", "cloth")
SHIRT = Skin("#c9c4ae", "cloth")
BRASS = Skin("#d9a93f", "metal")
IRON = Skin("#5a626b", "metal")
LEATHER = Skin("#5b3b28", "cloth")
HIGH_VIS = Skin("#e0751f", "cloth")
PAPER = Skin("#efe7c8", "plain")
RED_GLASS = Skin("#c92a1e", "plain")

PALETTE = {"k": "#10161d", "K": "#0c1f2e", "e": "#7dffd0", "E": "#eafff6", "g": "#f0c95c", "G": "#94701f", "b": "#8f8c74", "w": "#fbf6e0",
           "r": "#ff4a30", "R": "#ffd0b8", "y": "#f6e23c", "s": "#d5dbe0", "n": "#3b2519", "d": "#14253a", "t": "#a33d45", "p": "#9c9478"}


def skull(part, corner, size, eyes):
    x, y, z = corner
    w, h, d = size
    return part.box(corner, size, BONE, art={"front": eyes})


def legs(shape, high, wide, apart, skin):
    for side, sign in (("right", -1), ("left", 1)):
        leg = shape.part(side + "_leg", at=(sign * apart, high, 0))
        leg.box((-wide / 2, -high + 2, -wide / 2), (wide, high - 1, wide), skin)
        leg.box((-wide / 2, -high, -wide / 2 - 1), (wide, 2, wide + 1), Skin("#1c1a1c", "plain"))


night_fare_warden = Shape("night_fare_warden", PALETTE, glow="eE")
legs(night_fare_warden, 12, 3, 2, UNIFORM)
body = night_fare_warden.part("body", at=(0, 12, 0), turn=(8, 0, 0))
body.box((-4, 0, -2), (8, 11, 4), UNIFORM, art={"front": ["g..ww..g", "..wtw...", "..gwt.g.", "...tw...", "..gwt.g.", "...ww...", "..g..g..", "nnnggnnn", "", "", "d......d"], "back": ["", "...dd...", "..d..d.."]})
strap = body.part("strap", at=(0, 6, -2.3), turn=(0, 0, 42))
strap.box((-7, -0.5, 0), (13, 1, 1), LEATHER)
machine = body.part("machine", at=(2.5, 1, -3.2))
machine.box((-2.5, -2, -2), (5, 5, 4), BRASS, art={"front": ["GGGGG", "GkkkG", "GwwwG", ".www.", ".wpw."]})
machine.box((-1.5, -9, -2.2), (3, 7, 0.0 or 1), PAPER, art={"front": ["ppp", "", "pp.", "", ".pp", "", "p.p"]})
head = body.part("head", at=(0, 11, -0.5), turn=(-8, 0, 0))
skull(head, (-3.5, 0, -3.5), (7, 8, 7), ["", "", "kkk.kkk", "kek.kek", "kkk.kkk", "...k...", "bkbkbkb", ".b.b.b."])
cap = head.part("cap", at=(0, 7, 0), turn=(-6, 0, 4))
cap.box((-4.5, 0, -4.5), (9, 3, 9), UNIFORM, art={"sides": ["", "", "ggggggggg"], "front": ["...ggg...", "...gGg...", "ggggggggg"]})
cap.box((-5, 3, -5), (10, 2, 10), UNIFORM)
cap.box((-4, 0, -7), (8, 1, 3), Skin("#10161d", "plain"))
arm = body.part("right_arm", at=(-5, 9.5, 0), turn=(-62, -14, 0))
arm.box((-1.5, -7, -1.5), (3, 8, 3), UNIFORM, art={"sides": ["", "", "", "", "", "", "ggg"]})
arm.box((-1, -11, -1), (2, 4, 2), BONE)
punch = arm.part("punch", at=(0, -11, 0), turn=(12, 0, 0))
punch.box((-1, -5, -1), (1, 6, 2), IRON)
punch.box((0.5, -5, -1), (1, 6, 2), IRON)
punch.box((-1.5, -7, -1.5), (3, 3, 3), BRASS)
arm = body.part("left_arm", at=(5, 9.5, 0), turn=(-48, 10, 0))
arm.box((-1.5, -7, -1.5), (3, 8, 3), UNIFORM, art={"sides": ["", "", "", "", "", "", "ggg"]})
arm.box((-1, -10, -1), (2, 3, 2), BONE)
book = arm.part("book", at=(0, -10, -1), turn=(80, 0, 0))
book.box((-3, 0, -1), (6, 8, 1), PAPER, art={"front": ["tttttt", "p.pp.p", "", "ppp.pp", "", "p.ppp.", "", "rr..rr"], "back": ["tttttt"] * 8})

night_signal_guard = Shape("night_signal_guard", PALETTE, glow="eErR")
legs(night_signal_guard, 15, 5, 3.5, DARKER)
body = night_signal_guard.part("body", at=(0, 15, 0), turn=(10, 0, 0))
body.box((-7, 0, -4), (14, 15, 8), DARKER)
body.box((-7.5, 2, -4.5), (15, 13, 9), HIGH_VIS, art={"front": ["yy...........yy", ".yy..kkkkk..yy.", "..yy..kkk..yy..", "...yy..k..yy...", "", "sssssssssssssss", "yyyyyyyyyyyyyyy", "sssssssssssssss", "", "...kk.....k....", "sssssssssssssss", "yyyyyyyyyyyyyyy", "sssssssssssssss"],
                                                     "back": ["yy...........yy", ".yy.........yy.", "..yy.......yy..", "...yy.....yy...", "....yy...yy....", "sssssssssssssss", "yyyyyyyyyyyyyyy", "sssssssssssssss", "", "", "sssssssssssssss", "yyyyyyyyyyyyyyy", "sssssssssssssss"],
                                                     "left": [""] * 5 + ["sssssssss", "yyyyyyyyy", "sssssssss"], "right": [""] * 5 + ["sssssssss", "yyyyyyyyy", "sssssssss"]})
body.box((-9, 12, -5), (18, 5, 10), DARKER, art={"sides": ["", "", "", "gggggggggggggggggg"]})
post = body.part("tail", at=(3, 2, 5), turn=(-6, 0, -10))
post.box((-1, -6, -1), (2, 34, 2), IRON)
post.box((-1, 26, -9), (2, 3, 10), RED_GLASS, art={"left": ["r" * 10, "wwwwwwwwww", "r" * 10], "right": ["r" * 10, "wwwwwwwwww", "r" * 10]})
post.box((-2, 28, -2), (4, 5, 4), IRON, art={"sides": ["", ".rr.", "rRRr", ".rr."]})
head = body.part("head", at=(0, 16, -3), turn=(-10, 0, 0))
skull(head, (-4, 0, -4), (8, 8, 8), ["", "", "kkk..kkk", "kEk..kEk", "kkk..kkk", "...kk...", "bkbkbkbk", "b.b.b.b."])
head.box((-4.5, -2, -4), (9, 3, 7), BONE, art={"front": ["", "kbkbkbkbk", ""]})
head.box((-5, 6, -5), (10, 4, 10), HIGH_VIS, art={"sides": ["", "yyyyyyyyyy"]}, inflate=0.2)
head.box((-6, 6, -7), (12, 1, 13), HIGH_VIS)
arm = body.part("right_arm", at=(-9, 13, 0), turn=(-40, 0, 4))
arm.box((-3, -11, -3), (6, 13, 6), HIGH_VIS, art={"sides": [""] * 7 + ["ssssss", "yyyyyy", "ssssss"]})
arm.box((-2, -16, -2), (4, 5, 4), BONE)
lamp = arm.part("lamp", at=(0, -16, 0), turn=(40, 0, 0))
lamp.box((-0.5, -3, -0.5), (1, 3, 1), IRON)
lamp.box((-3.5, -5, -3.5), (7, 2, 7), IRON)
lamp.box((-3, -11, -3), (6, 6, 6), RED_GLASS, art={"sides": ["rrrrrr", "rRRRRr", "rRwwRr", "rRwwRr", "rRRRRr", "rrrrrr"]})
lamp.box((-3.5, -13, -3.5), (7, 2, 7), IRON)
arm = body.part("left_arm", at=(9, 13, 0), turn=(-18, 0, -6))
arm.box((-3, -11, -3), (6, 13, 6), HIGH_VIS, art={"sides": [""] * 7 + ["ssssss", "yyyyyy", "ssssss"]})
arm.box((-2, -15, -2), (4, 4, 4), BONE)
bar = arm.part("bar", at=(0, -14, 0), turn=(70, 0, 0))
bar.box((-1, -14, -1), (2, 22, 2), IRON)
bar.box((-1, -16, -3), (2, 3, 4), IRON)

night_announcer = Shape("night_announcer", PALETTE, glow="eEgw")
body = night_announcer.part("body", at=(0, 14, 0), turn=(6, 0, 0))
body.box((-3.5, 0, -2), (7, 14, 4), WAISTCOAT, art={"front": ["..www..", "..wkw..", "g.wkw.g", "..wkw..", "g.wkw.g", "...k...", "g..g..g", "...g...", "...g...", "....gg.", "", "", "kkkkkkk", "kkkkkkk"]})
gown = body.part("skirt", at=(0, 0, 0), turn=(-6, 0, 0))
gown.box((-4.5, -14, -3), (9, 14, 6), UNIFORM, art={"front": ["g...k...g"] * 13 + ["d.d.d.d.d"], "sides": [""] * 12 + ["d..d..d..", "dd.dd.dd."]})
for side, sign in (("right", -1), ("left", 1)):
    coat = body.part(side + "_coat", at=(sign * 3.5, 13, 0), turn=(4, 0, sign * 10))
    coat.box((-2, -25, -3), (4, 26, 7), UNIFORM, art={"front": ["g..."] * 8 + [""] * 15 + ["d.d.", ".d.d"]})
head = body.part("head", at=(0, 14, 0))
head.box((-1.5, 0, -1.5), (3, 5, 3), BONE)
horn = head.part("jaw", at=(0, 6, 1), turn=(0, 0, 0))
horn.box((-2, -1.5, -4), (4, 4, 6), BONE)
horn.box((-2.5, -2, -7), (5, 5, 3), BRASS)
horn.box((-4, -3.5, -10), (8, 8, 3), BRASS, art={"front": ["gggggggg", "gkkkkkkg", "gkkkkkkg", "gkkeekkg", "gkkeekkg", "gkkkkkkg", "gkkkkkkg", "gggggggg"]})
horn.box((-6, -5.5, -12), (12, 12, 2), BRASS, art={"front": ["gggggggggggg"] + ["gkkkkkkkkkkg"] * 4 + ["gkkkkeekkkkg"] * 2 + ["gkkkkkkkkkkg"] * 4 + ["gggggggggggg"]})
hat = head.part("hat", at=(0, 9, 1), turn=(-10, 0, 0))
hat.box((-4, 0, -4), (8, 2, 8), UNIFORM, art={"sides": ["", "gggggggg"]})
hat.box((-3, 2, -3), (6, 4, 6), UNIFORM, art={"front": ["", "..gg..", "..gg.."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5, 12, 0), turn=(-50 if sign < 0 else -30, 0, sign * -10))
    arm.box((-1.5, -10, -1.5), (3, 11, 3), UNIFORM, art={"sides": [""] * 9 + ["ggg"]})
    arm.box((-1, -14, -1), (2, 4, 2), BONE)
bell = body.part("bell", at=(6, 1, -7))
bell.box((-0.5, 0, -0.5), (1, 3, 1), LEATHER)
bell.box((-2, -4, -2), (4, 4, 4), BRASS, art={"sides": ["", "", "", "GGGG"]})
watch = body.part("orbit", at=(0, 20, 0))
for n in range(3):
    board = watch.part(f"board_{n}", turn=(0, 120 * n, 0))
    board.box((-4, -2, -13), (8, 4, 1), Skin("#14181c", "plain"), art={"front": ["gg.ggg.g", "", "g.gg..gg", ""], "back": ["g.ggg.gg", "", "gg..gg.g", ""]})
