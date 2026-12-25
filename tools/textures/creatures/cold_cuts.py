"""The Cold Cuts: walrus butchers who took the job because of the temperature. Striped aprons, blue hide, icicle tusks."""

from drawing import Skin
from .shape import Shape

HIDE = Skin("#6f8396", "hide")
PALE = Skin("#a9bcc8", "hide")
APRON = Skin("#dfe6ea", "cloth")
STRIPE = Skin("#b8404a", "cloth")
SHIRT = Skin("#3d5470", "cloth")
BOOT = Skin("#e9ecec", "plain")
STEEL = Skin("#b9c6d0", "metal")
IRON = Skin("#59636e", "metal")
WOOD = Skin("#7a5230", "wood")
ICE = Skin("#7fd6f0", "marble")
MEAT = Skin("#b5414c", "marble")
FAT = Skin("#efd9cc", "plain")
SALT = Skin("#d9d2bd", "cloth")

PALETTE = {"k": "#141a22", "e": "#8ff3ff", "E": "#f2ffff", "w": "#f6fafc", "r": "#b8303c", "R": "#7d1c28", "b": "#3c5068", "i": "#d6f7ff", "I": "#86d9f2",
           "s": "#8fa0ae", "p": "#d98a8f", "g": "#e4bb4b", "d": "#2f3b4a", "n": "#4c3019", "o": "#ffb14a"}

def stripes(width, rows, blood=()):
    lines = []
    for y in range(rows):
        line = ["r" if x % 4 == 1 else "." for x in range(width)]
        for bx, by in blood:
            if abs(by - y) < 2 and bx + (y - by) < width:
                line[bx + (y - by)] = "R"
        lines.append("".join(line))
    return lines


def feet(shape, high, wide, apart, skin):
    for side, sign in (("right", -1), ("left", 1)):
        leg = shape.part(side + "_leg", at=(sign * apart, high, 0))
        leg.box((-wide / 2, -high + 3, -wide / 2), (wide, high - 2, wide), skin)
        leg.box((-wide / 2 - 0.5, -high, -wide / 2 - 2), (wide + 1, 4, wide + 2), BOOT, art={"sides": ["", "", "", "s" * 9]})


def walrus(body, at, size, tusk, turn=(0, 0, 0)):
    """A broad head with a whiskered muzzle; the tusks are icicles and belong to the jaw."""
    head = body.part("head", at=at, turn=turn)
    head.box((-size / 2, 0, -size / 2), (size, size - 1, size), HIDE, art={"front": ["", "", ".kEk" + "." * (size - 8) + "kEk.", ".kek" + "." * (size - 8) + "kek."]})
    jaw = head.part("jaw", at=(0, 3, -size / 2))
    jaw.box((-size / 2 - 0.5, -3, -3), (size + 1, 5, 4), PALE, art={"front": ["." * (size // 2) + "k", "d.d" + "." * (size - 5) + "d.d", ".d." + "." * (size - 5) + ".d.", "d.d" + "." * (size - 5) + "d.d"]})
    for side in (-1, 1):
        jaw.box((side * (size / 2 - 2) - 1, -3 - tusk, -2.5), (2, tusk, 2), ICE)
    return head


def paper_hat(head, size, high):
    hat = head.part("hat", at=(0, size - 1.5, 0), turn=(0, 0, 4))
    hat.box((-size / 2 - 0.5, 0, -size / 2 - 0.5), (size + 1, 2, size + 1), APRON, art={"sides": ["", "r" * (size + 1)]})
    hat.box((-size / 2 + 1, 2, -size / 2 + 1), (size - 2, high, size - 2), APRON)
    return hat


def cleaver(hand, long, high):
    tool = hand.part("cleaver", turn=(80, 0, 0))
    tool.box((-1, -3, -1), (2, 9, 2), WOOD)
    tool.box((-0.5, 6, -high + 3), (1, long, high), STEEL, art={"left": ["w" + "." * (high - 1)] * long, "right": ["." * (high - 1) + "w"] * long})
    return tool


cold_block_hand = Shape("cold_block_hand", PALETTE, glow="eE")
feet(cold_block_hand, 7, 5, 3, SHIRT)
body = cold_block_hand.part("body", at=(0, 7, 0), turn=(6, 0, 0))
body.box((-7, 0, -5), (14, 13, 10), SHIRT)
body.box((-6, -3, -6), (12, 14, 1), APRON, art={"front": stripes(12, 14, ((3, 8), (6, 11)))})
body.box((-7.5, 3, -5.5), (15, 2, 11), APRON)
walrus(body, (0, 12, -1), 10, 5)
paper_hat(body.children[-1], 10, 3)
arm = body.part("right_arm", at=(-8, 11, 0), turn=(-35, 0, 6))
arm.box((-3, -9, -2.5), (5, 11, 5), SHIRT)
arm.box((-3, -13, -2.5), (5, 4, 5), HIDE)
cleaver(arm.part("hand", at=(-0.5, -12, 0)), 11, 9)
arm = body.part("left_arm", at=(8, 11, 0), turn=(-15, 0, -8))
arm.box((-2, -9, -2.5), (5, 11, 5), SHIRT)
arm.box((-2, -13, -2.5), (5, 4, 5), HIDE)

cold_carver = Shape("cold_carver", PALETTE, glow="eE")
feet(cold_carver, 14, 6, 4, SHIRT)
body = cold_carver.part("body", at=(0, 14, 0), turn=(12, 0, 0))
body.box((-7, 0, -4.5), (14, 9, 9), SHIRT)
body.box((-10, 8, -6), (20, 11, 12), HIDE)
body.box((-7, -9, -6), (14, 18, 1), APRON, art={"front": stripes(14, 18, ((4, 6), (9, 11), (5, 14)))})
body.box((-10.5, 14, -6.5), (21, 3, 13), IRON, art={"sides": ["s.s.s.s.s.s.s.s.s.s.s"]})
walrus(body, (0, 17, -4), 9, 9, turn=(-10, 0, 0))
side_of_meat = body.part("load", at=(3, 18, 7), turn=(-8, 0, -14))
side_of_meat.box((-4, -16, -2), (8, 20, 5), MEAT, art={"back": ["..wwww..", ".wp..pw.", "", ".wwwwww.", "", ".wwwwww.", "", ".wwwwww.", "", "..wwww.."]})
side_of_meat.box((-1, 4, 0), (2, 5, 1), IRON)
side_of_meat.box((-3, -19, -1), (4, 3, 3), FAT)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 12, 16, 0), turn=(-40, 0, sign * -8))
    arm.box((-3, -13, -3), (6, 16, 6), HIDE)
    arm.box((-3.5, -9, -3.5), (7, 3, 7), IRON)
    arm.box((-2.5, -17, -2.5), (5, 4, 5), PALE)
    knife = arm.part(side + "_knife", at=(0, -16, 0), turn=(82, 0, 0))
    knife.box((-1, -3, -1.5), (2, 7, 3), WOOD)
    knife.box((-0.5, 4, -2), (1, 22, 4), STEEL, art={"left": ["w..."] * 22, "right": ["...w"] * 22})
    knife.box((-0.5, 26, -1), (1, 3, 3), STEEL)

cold_curer = Shape("cold_curer", PALETTE, glow="eEoiI")
robe = cold_curer.part("body", at=(0, 12, 0), turn=(5, 0, 0))
robe.box((-5, -10, -4), (10, 14, 8), SALT, art={"front": [""] * 10 + ["n..n..n..n", ".nn.nn.nn."], "sides": [""] * 11 + ["n..n..n."]})
robe.box((-4, 4, -3), (8, 11, 6), SALT, art={"front": ["", "..bbbb..", ".b....b.", ".b.ii.b.", ".b.ii.b.", ".b....b.", "..bbbb.."]})
robe.box((-5.5, 2, -4.5), (11, 2, 9), IRON)
feet(cold_curer, 5, 4, 2.5, HIDE)
head = walrus(robe, (0, 14, -1), 8, 8)
head.box((-5, 2, -3), (10, 8, 8), SALT, art={"front": ["n........n", "", "kkkkkkkkkk", "kkEk..kEkk", "kkek..kekk", "kkkkkkkkkk"]}, inflate=0.3)
peak = head.part("hat", at=(0, 9, 2), turn=(-28, 0, 0))
peak.box((-3, 0, -3), (6, 6, 6), SALT)
peak.box((-1.5, 6, -1.5), (3, 5, 3), SALT, art={"sides": ["", "", "nnn"]})
arm = robe.part("right_arm", at=(-5.5, 13, 0), turn=(-55, 0, 6))
arm.box((-3, -10, -2), (4, 12, 4), SALT)
arm.box((-2.5, -13, -1.5), (3, 3, 3), HIDE)
tongs = arm.part("tongs", at=(-1, -12, 0), turn=(75, 0, 0))
tongs.box((-1, -4, -0.5), (2, 8, 1), IRON)
for sign in (-1, 1):
    claw = tongs.part("tong_" + ("a" if sign < 0 else "b"), at=(sign * 0.5, 4, 0), turn=(0, 0, -sign * 24))
    claw.box((-0.5, 0, -0.5), (1, 9, 1), IRON)
    claw.box((-0.5 - (sign > 0) * 3, 8, -0.5), (4, 1, 1), IRON)
tongs.box((-3, 11, -3), (6, 6, 6), ICE, art={"sides": ["iiiiii", "iIIIIi", "iIiIIi", "iIIiIi", "iIIIIi", "iiiiii"], "top": ["iiiiii", "iIIIIi", "iIiIIi", "iIIiIi", "iIIIIi", "iiiiii"]})
arm = robe.part("left_arm", at=(5.5, 13, 0), turn=(-30, 0, -10))
arm.box((-1, -10, -2), (4, 12, 4), SALT)
arm.box((-0.5, -13, -1.5), (3, 3, 3), HIDE)
barrel = arm.part("censer", at=(1, -13, 0), turn=(30, 0, 0))
barrel.box((-0.5, -5, -0.5), (1, 5, 1), IRON)
barrel.box((-2.5, -11, -2.5), (5, 6, 5), WOOD, art={"sides": ["sssss", "", "wwwww", "w.w.w", "", "sssss"]})

cold_big_brisket = Shape("cold_big_brisket", PALETTE, glow="eEi")
feet(cold_big_brisket, 13, 10, 8.5, SHIRT)
body = cold_big_brisket.part("body", at=(0, 13, 0), turn=(8, 0, 0))
body.box((-16, 0, -12), (32, 20, 24), HIDE)
body.box((-14, 19, -10), (28, 12, 20), HIDE)
body.box((-13, -6, -13), (26, 30, 1), APRON, art={"front": stripes(26, 30, ((4, 8), (9, 13), (15, 6), (18, 18), (7, 22)))})
body.box((-16.5, 6, -12.5), (33, 4, 25), IRON, art={"front": ["", ".............ggggggg", ".............g.....g", ".............ggggggg"]})
for x in (-14, -7, 7, 14):
    body.box((x - 1, 1, 12), (2, 8, 1), STEEL)
head = walrus(body, (0, 27, -8), 18, 15, turn=(-8, 0, 0))
block = head.part("hat", at=(0, 16, 1), turn=(0, 0, -3))
block.box((-13, 0, -11), (26, 7, 22), WOOD, art={"sides": ["nnnnnnnnnnnnnnnnnnnnnnnnnn", "", "", "", "", "", "n.n.n.n.n.n.n.n.n.n.n.n.n."], "top": ["", "", "....nn.....n....", "...n....rr......n", "......rrrr...n", "....n..rr....n", "", "...........nn", "..rr......n", "...r....."]})
stuck = block.part("stuck", at=(6, 7, 0), turn=(0, 20, -24))
stuck.box((-0.5, -2, -5), (1, 9, 10), STEEL)
stuck.box((-1, 3, 5), (2, 2, 7), WOOD)
roast = block.part("roast", at=(-6, 7, -1))
roast.box((-4, 0, -4), (8, 5, 8), MEAT, art={"top": ["", "..wwww", "..w..w", "..wwww"]})
roast.box((-1, 1, -8), (2, 2, 4), FAT)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 18, 25, -1), turn=(-32, 0, sign * -9))
    arm.box((-5, -20, -5), (10, 24, 10), HIDE)
    arm.box((-5.5, -14, -5.5), (11, 4, 11), IRON, art={"sides": ["", "s..s..s..s", ""]})
    arm.box((-5, -26, -5), (10, 6, 10), PALE)
    cleaver(arm.part(side + "_hand", at=(0, -23, 0)), 24, 18) if sign < 0 else None
hook = body.children[-1].part("hook", at=(0, -25, 0))
hook.box((-1, -6, -1), (2, 7, 2), IRON)
hook.box((-1, -8, -7), (2, 2, 8), IRON)
hook.box((-1, -6, -7), (2, 6, 2), IRON)
hook.box((-5, -26, -4), (10, 18, 8), MEAT, art={"front": ["wwwwwwwwww", "", ".wwwwwwww.", "", ".wwwwwwww.", "", ".wwwwwwww.", "", "..wwwwww..", "", "..wwwwww.."]})
hook.box((-2, -30, -2), (4, 4, 4), FAT)
