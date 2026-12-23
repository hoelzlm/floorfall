"""Marble Goblins: green, big-eared looters of the marble halls, dressed in leather, rope and broken masonry."""

from drawing import Skin
from .shape import Shape

GREEN = Skin("#6f9a3c")
PALE = Skin("#8fb552")
DEEP = Skin("#557d38")
LEATHER = Skin("#7a4e2b", "cloth")
STRAP = Skin("#4d301c", "cloth")
WOOD = Skin("#8a6238", "wood")
IRON = Skin("#5a5d66", "metal")
MARBLE = Skin("#d9d6cd", "marble")
ROBE = Skin("#5b3470", "cloth")
HOOD = Skin("#6d3f86", "cloth")
BONE = Skin("#dccfae", "hide", 0.8)

PALETTE = {"k": "#1c1420", "y": "#ffd83a", "o": "#e08a1e", "w": "#f4ecd2", "d": "#3f5e28", "g": "#4d7030", "r": "#8c2a2a",
           "n": "#33200f", "s": "#c9a25a", "p": "#d07cff", "P": "#f3d1ff", "v": "#7b2fb0", "m": "#5f7f3a", "t": "#c23a2b",
           "l": "#a7c96a", "f": "#ffb02e", "i": "#8d919c"}


def ears(head, length, y, skin=GREEN):
    for side, sign in (("right", -1), ("left", 1)):
        ear = head.part(side + "_ear", at=(sign * 3.5, y, 0), turn=(0, sign * -18, sign * -16))
        x = 0 if sign > 0 else -length
        inner = ["." + "r" * (length - 2) + "."] if length > 2 else []
        ear.box((x, -1, 0), (length, 3, 1), skin, art={"front": ["." * length] + inner})
        ear.box((length if sign > 0 else -length - 2, 0, 0), (2, 1, 1), skin)


hall_goblin = Shape("hall_goblin", PALETTE, glow="f")
body = hall_goblin.part("body", at=(0, 5, 0), turn=(14, 0, 0))
body.box((-3, 0, -2), (6, 7, 5), GREEN, art={"front": [".n....", "..n...", "..nn..", "...n..", "nnnnsn", "......"],
                                             "back": ["....n.", "...n..", "...n..", "..n...", "nnnnnn"]})
body.box((-3, -2, -2), (6, 3, 5), LEATHER, inflate=0.3)
body.box((-5, 5, -2), (4, 3, 5), MARBLE, inflate=0.1)
body.box((2, 0, -4), (3, 3, 3), Skin("#2c2c34"), art={"front": [".i.", "...", "..."], "top": ["...", ".f.", "..."]})
head = body.part("head", at=(0, 7, -1), turn=(-14, 0, 0))
head.box((-4, 0, -5), (8, 7, 7), GREEN, art={
    "front": ["........", ".dd..dd.", "dyyddyyd", ".kyddyk.", "........", ".kwkkwk.", "..kkkk.."]})
head.box((-1, 2, -8), (2, 2, 3), PALE, art={"bottom": ["kk", "..", ".."]})
head.box((-3, 7, -3), (3, 1, 4), STRAP)
head.box((-1, 7, -2), (2, 3, 2), Skin("#9c3b26", "wool"))
ears(head, 5, 3)
arm = body.part("right_arm", at=(-4, 6, 0), turn=(-18, 0, 6))
arm.box((-2, -8, -1), (3, 9, 3), GREEN, art={"sides": ["...", "...", "...", "...", "...", "nnn", "sns"]})
club = arm.part("club", at=(-0.5, -7, 0), turn=(-105, 0, 0))
club.box((-0.5, -9, -0.5), (1, 11, 1), WOOD)
club.box((-1.5, -13, -1.5), (3, 6, 3), WOOD, art={"sides": ["i..", "..i", "...", ".i.", "nnn"]}, inflate=0.2)
arm = body.part("left_arm", at=(4, 6, 0), turn=(-18, 0, -6))
arm.box((-1, -8, -1), (3, 9, 3), GREEN, art={"sides": ["...", "...", "...", "...", "...", "nnn", "sns"]})
for side, x in (("right", -2), ("left", 2)):
    leg = hall_goblin.part(side + "_leg", at=(x, 5, 1))
    leg.box((-1.5, -4, -1.5), (3, 4, 3), GREEN)
    leg.box((-1.5, -5, -3.5), (3, 1, 5), DEEP, art={"top": ["w.w"]})

goblin_brute = Shape("goblin_brute", PALETTE)
body = goblin_brute.part("body", at=(0, 10, 0), turn=(10, 0, 0))
body.box((-5, 0, -4), (10, 6, 8), DEEP, art={"front": ["..........", "..g....g..", "....kk....", "..g....g..", "nnnnssnnnn", "nnnnssnnnn"],
                                             "back": [""] * 4 + ["nnnnnnnnnn"] * 2, "left": [""] * 4 + ["nnnnnnnn"] * 2,
                                             "right": [""] * 4 + ["nnnnnnnn"] * 2})
body.box((-7, 6, -5), (14, 9, 10), DEEP, art={"back": [".......g......"] * 7})
body.box((-6, 7, -6), (12, 7, 1), MARBLE, art={"front": ["m..........m", "mm..........", "............", "....k.......", "...k.....m..", "..kk....mm.."]})
body.box((-5, -4, -4), (10, 4, 8), LEATHER, inflate=0.4)
head = body.part("head", at=(0, 12, -5), turn=(-10, 0, 0))
head.box((-4, -2, -6), (8, 7, 7), GREEN, art={
    "front": ["dddddddd", "dddddddd", ".okddko.", "........", ".k.kk.k.", "........", "........"]})
head.box((-4, -4, -7), (8, 3, 6), PALE, art={"front": ["kkkkkkkk", "........", "........"]})
head.box((-4, -2, -8), (1, 3, 1), BONE)
head.box((3, -2, -8), (1, 3, 1), BONE)
head.box((-4, 5, -5), (8, 2, 6), IRON, inflate=0.3)
head.box((-1, 7, -4), (2, 2, 4), IRON)
ears(head, 4, 2)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 7, 12, -1), turn=(-14, 0, sign * -7))
    x = -6 if sign < 0 else 0
    arm.box((x, -8, -3), (6, 10, 6), DEEP)
    arm.box((x + (-1 if sign < 0 else 0), 0, -4), (7, 4, 8), MARBLE, art={"top": ["mm.....", "m......"], "front": ["m......"]})
    arm.box((x, -16, -3), (6, 9, 6), GREEN, art={"sides": ["......", "nnnnnn", "......", "nnnnnn", "......", "d.dd.d", "d.dd.d"]}, inflate=0.4)
    leg = goblin_brute.part(side + "_leg", at=(sign * 3.5, 10, 0))
    leg.box((-3, -7, -3), (6, 7, 6), DEEP)
    leg.box((-3, -10, -4), (6, 3, 8), STRAP, art={"front": ["......", "w.ww.w"]}, inflate=0.2)

goblin_hexer = Shape("goblin_hexer", PALETTE, glow="pP")
body = goblin_hexer.part("body", at=(0, 2, 0), turn=(6, 0, 0))
body.box((-5, -1, -4), (10, 5, 8), ROBE, art={
    "front": ["", "", "s.s.s.s.s.", ".s.s.s.s.s"], "back": ["", "", "s.s.s.s.s.", ".s.s.s.s.s"],
    "left": ["", "", "s.s.s.s.", ".s.s.s.s"], "right": ["", "", "s.s.s.s.", ".s.s.s.s"]})
body.box((-4, 4, -3), (8, 5, 6), ROBE)
body.box((-3, 9, -3), (6, 6, 5), ROBE, art={"front": [".s..s.", "..ss..", "..tt..", "", "nnnnnn", "..s.n."]})
body.box((-4, 12, -3), (8, 3, 6), HOOD, inflate=0.4)
head = body.part("head", at=(0, 15, -1), turn=(-6, 0, 0))
head.box((-4, 0, -4), (8, 8, 7), HOOD)
head.box((-2, 8, -1), (4, 2, 4), HOOD)
head.box((-1, 9, 1), (2, 2, 4), HOOD)
mask = head.part("mask", at=(0, 0, -4))
mask.box((-3, -1, -1), (6, 9, 1), BONE, art={"front": ["..tt..", ".tppt.", "..PP..", "......", "ppttpp", "kPttPk", "..tt..", ".kkkk.", ".w..w."]})
mask.box((-5, 6, 0), (2, 5, 1), Skin("#c23a2b", "wool"))
mask.box((3, 6, 0), (2, 5, 1), Skin("#e0a030", "wool"))
ears(head, 5, 3)
arm = body.part("right_arm", at=(-4, 13, 0), turn=(-50, 0, 0))
arm.box((-3, -7, -2), (4, 8, 4), ROBE, art={"sides": [""] * 7 + ["ssss"]})
arm.box((-2, -9, -1), (2, 2, 2), GREEN)
staff = arm.part("staff", at=(-1, -8, 0), turn=(50, 0, 0))
staff.box((-0.5, -8, -0.5), (1, 24, 1), WOOD)
staff.box((-1.5, 15, -1.5), (3, 2, 3), BONE)
crystal = staff.part("crystal", at=(0, 19, 0), turn=(0, 45, 0))
crystal.box((-1.5, -2, -1.5), (3, 5, 3), Skin("#a04be0"), art={"sides": [".p.", "pP.", "pPp", ".pp", ".p."], "top": ["ppp", "pPp", "ppp"]})
arm = body.part("left_arm", at=(4, 13, 0), turn=(-28, 0, 0))
arm.box((-1, -7, -2), (4, 8, 4), ROBE, art={"sides": [""] * 7 + ["ssss"]})
arm.box((0, -9, -1), (2, 2, 2), GREEN)
for side, x in (("right", -2), ("left", 2)):
    leg = goblin_hexer.part(side + "_leg", at=(x, 3, 0))
    leg.box((-1.5, -3, -3), (3, 3, 5), DEEP, art={"front": ["", "", "w.w"]})
