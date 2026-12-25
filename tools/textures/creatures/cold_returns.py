"""The Returns Department: everything that was sent back once too often. Cardboard, crates, tape and labels."""

from drawing import Skin
from .shape import Shape

CARD = Skin("#b98a56", "plain", 1.3)
DARK_CARD = Skin("#8d6339", "plain", 1.3)
TAPE = Skin("#dcc489", "plain")
INSIDE = Skin("#4a1420", "hide")
TONGUE = Skin("#d8566e", "hide")
CRATE = Skin("#c49a5e", "wood")
SLAT = Skin("#8a6236", "wood")
IRON = Skin("#5c6670", "metal")
STRAW = Skin("#e3c766", "wool")
PAPER = Skin("#f2eee0", "plain")
BLUE = Skin("#2f6fae", "plain")
RED = Skin("#c8352e", "plain")
GLOVE = Skin("#e08a2c", "cloth")

PALETTE = {"k": "#17120e", "w": "#fbf8ee", "r": "#e2362c", "R": "#ff7a5c", "e": "#ffe14d", "E": "#fffbd0", "t": "#dcc489", "d": "#6d4a28",
           "b": "#2f6fae", "n": "#4d3218", "g": "#58d66b", "p": "#f4a6b4", "l": "#b7b2a2"}

BARCODE = ["wwwwwww", "wkwkkww", "wkwkkww", "wkwkkww", "wwwwwww"]


def little_legs(shape, high, at, skin, wide=3):
    for front, z in (("front", -at[1]), ("hind", at[1])):
        for side, sign in (("right", -1), ("left", 1)):
            leg = shape.part(f"{side}_{front}_leg", at=(sign * at[0], high, z))
            leg.box((-wide / 2, -high, -wide / 2), (wide, high, wide), skin)
            leg.box((-wide / 2, -high, -wide / 2 - 1), (wide, 1, 1), skin)


cold_snapping_parcel = Shape("cold_snapping_parcel", PALETTE, glow="eE")
little_legs(cold_snapping_parcel, 4, (4.5, 4), DARK_CARD)
body = cold_snapping_parcel.part("body", at=(0, 4, 0))
body.box((-7, 0, -7), (14, 8, 14), CARD, art={"front": ["", "", "", ".wwwwwww", ".wkwkkww", ".wkwkkww", ".wwwwwww"], "left": ["......tt", "......tt", "......tt", "......tt", "......tt", "......tt", "......tt", "......tt"],
                                               "right": ["......tt", "......tt", ".rrr..tt", ".r.r..tt", ".rrr..tt", "......tt", "......tt", "......tt"], "back": ["", "..rrrrr", "..r.w.r", "..rrrrr"], "top": ["."]})
body.box((-6, 7.2, -6), (12, 1, 12), INSIDE)
tongue = body.part("tongue", at=(0, 8, 2), turn=(14, 0, 0))
tongue.box((-2.5, 0, -12), (5, 1, 12), TONGUE)
lid = body.part("cold_lid", at=(0, 8, 7), turn=(-38, 0, 0))
lid.box((-7, 0, -14), (14, 4, 14), CARD, art={"front": ["......tt", "......tt", "......tt", "......tt"], "top": ["......tt"] * 14, "back": ["......tt"] * 4})
lid.box((-6, -0.2, -13), (12, 1, 12), INSIDE)
glare = lid.part("glare", at=(0, 0, -14))
for x in (-5, 3):
    glare.box((x, 1, -0.6), (2, 2, 1), PAPER, art={"front": ["eE", "ek"]})
lower = body.part("lower_teeth", at=(0, 8, -6))
for x in range(-6, 7, 3):
    glare.box((x - 0.5, -2, 0.2), (1, 2, 1), PAPER)
    if x < 6:
        lower.box((x + 1, 0, -0.8), (1, 2, 1), PAPER)
flap = lid.part("flap", at=(7, 4, -7), turn=(0, 0, 40))
flap.box((0, -0.5, -6), (5, 1, 12), DARK_CARD)

cold_fragile_crate = Shape("cold_fragile_crate", PALETTE, glow="eErR")
for side, sign in (("right", -1), ("left", 1)):
    leg = cold_fragile_crate.part(side + "_leg", at=(sign * 6, 11, 0))
    leg.box((-3, -8, -3), (6, 9, 6), SLAT)
    leg.box((-4, -11, -5), (8, 3, 9), IRON)
body = cold_fragile_crate.part("body", at=(0, 11, 0), turn=(4, 0, 0))
body.box((-10, 0, -9), (20, 22, 18), CRATE)
for y in (0, 19):
    body.box((-10.5, y, -9.5), (21, 3, 19), SLAT)
for x in (-10.5, 7.5):
    for z in (-9.5, 6.5):
        body.box((x, 3, z), (3, 16, 3), SLAT)
label = body.part("label", at=(0, 9, -9))
label.box((-6, -5, -1), (12, 9, 1), PAPER, art={"front": ["rrrrrrrrrrrr", "r.RR....RR.r", "r..RR..RR..r", "r...R..R...r", "r....RR....r", "r....RR....r", "r....RR....r", "r...RRRR...r", "rrrrrrrrrrrr"]})
head = body.part("head", at=(0, 21, -2))
head.box((-6, 0, -6), (12, 7, 11), STRAW, art={"front": ["", "", ".kEk....kEk.", ".kek....kek.", "", "...kkkkkk...", "..k.k.k.k..."]})
for x, turn in ((-5, 24), (0, -8), (5, -22)):
    tuft = head.part(f"straw_{x + 5}", at=(x, 6, 0), turn=(turn, 0, turn))
    tuft.box((-1, 0, -1), (2, 6, 2), STRAW)
lid = body.part("cold_lid", at=(10, 22, 4), turn=(-20, 0, -62))
lid.box((-2, -1, -10), (20, 2, 16), CRATE, art={"top": ["nnnnnnnnnnnnnnnnnnnn"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 12, 18, 0), turn=(-30, 0, sign * -6))
    arm.box((-2, -14, -2), (4, 16, 4), IRON, art={"sides": ["k..k"] * 14})
    arm.box((-4, -20, -4), (8, 7, 8), SLAT)
    for x in (-3, 0, 3):
        arm.box((x - 0.5, -23, -4), (1, 3, 2), IRON)

cold_dispatch_clerk = Shape("cold_dispatch_clerk", PALETTE, glow="eErRg")
little_legs(cold_dispatch_clerk, 5, (3.5, 3), DARK_CARD)
body = cold_dispatch_clerk.part("body", at=(0, 5, 0))
body.box((-7, 0, -6), (14, 11, 12), CARD, art={"front": ["......tt", "......tt", ".wwwwwww", ".wkwkkww", ".wkwkkww", ".wkwkkww", ".wwwwwww"], "back": ["......tt"] * 11, "sides": [".....tt"] * 11})
middle = body.part("neck", at=(0, 11, 0), turn=(0, 14, 0))
middle.box((-6, 0, -5), (12, 10, 10), DARK_CARD, art={"front": [".....tt", ".....tt", "....btt", "....bbbb", "..bbbbbbbb", "....bbbb", "....b"], "sides": ["....tt"] * 10})
head = middle.part("head", at=(0, 10, 0), turn=(0, -8, 0))
head.box((-5, 0, -5), (10, 8, 9), CARD, art={"front": ["", "kkkkkkkkkk", "krrRRRRrrk", "kkkkkkkkkk", "", "..kkkkkk..", "..w.w.w.."]})
head.box((-5.5, 7, -8), (11, 2, 12), BLUE)
head.box((-4.5, 9, -4), (9, 3, 8), BLUE, art={"front": ["", "...wwww"]})
lamp = head.part("orbit", at=(0, 12, 0))
lamp.box((-1.5, 0, -1.5), (3, 3, 3), RED, art={"sides": ["RRR", "rRr", "rrr"]})
arm = middle.part("right_arm", at=(-7, 7, 0), turn=(-60, 0, 8))
arm.box((-2, -10, -2), (4, 12, 4), IRON)
scanner = arm.part("scanner", at=(0, -11, 0), turn=(70, 0, 0))
scanner.box((-1.5, -4, -1.5), (3, 7, 3), GLOVE)
scanner.box((-2.5, 2, -3), (5, 5, 7), IRON, art={"top": [".rrr.", ".RRR."]})
arm = middle.part("left_arm", at=(7, 7, 0), turn=(-40, 0, -10))
arm.box((-2, -10, -2), (4, 12, 4), IRON)
roll = arm.part("tape_roll", at=(0, -13, 0))
roll.box((-1.5, -5, -5), (3, 10, 10), TAPE, art={"left": ["", "", "...kkkk", "...k..k", "...k..k", "...kkkk"], "right": ["", "", "...kkkk", "...k..k", "...k..k", "...kkkk"]})
roll.box((-1, -13, -5), (2, 8, 1), TAPE)

cold_undeliverable = Shape("cold_undeliverable", PALETTE, glow="eErRE")
for side, sign, skin in (("right", -1, CARD), ("left", 1, CRATE)):
    leg = cold_undeliverable.part(side + "_leg", at=(sign * 9, 18, 0))
    leg.box((-6, -9, -6), (12, 10, 12), skin, art={"sides": ["", ".....tt"] + [".....tt"] * 8})
    leg.box((-7, -18, -8), (14, 9, 15), DARK_CARD, art={"front": ["......tt", "......tt", ".wwwwwww", ".wkwkkww", ".wkwkkww", ".wwwwwww", "......tt"], "sides": ["......tt"] * 9})
body = cold_undeliverable.part("body", at=(0, 18, 0), turn=(6, 0, 0))
body.box((-15, 0, -10), (30, 14, 20), CRATE, art={"front": ["nnnnnnnnnnnnnnnnnnnnnnnnnnnnnn", "", "", "", "nnnnnnnnnnnnnnnnnnnnnnnnnnnnnn", "", "", "", "nnnnnnnnnnnnnnnnnnnnnnnnnnnnnn", "", "", "", "", "nnnnnnnnnnnnnnnnnnnnnnnnnnnnnn"], "back": ["nnnnnnnnnnnnnnnnnnnnnnnnnnnnnn", "", "", "", "nnnnnnnnnnnnnnnnnnnnnnnnnnnnnn", "", "", "", "nnnnnnnnnnnnnnnnnnnnnnnnnnnnnn"]})
label = body.part("label", at=(-6, 7, -10), turn=(0, 0, 6))
label.box((-6, -4, -1), (12, 9, 1), PAPER, art={"front": ["rrrrrrrrrrrr", "", ".rr.r..r.rr.", ".r..rr.r.r.r", ".rr.r.rr.r.r", "............", ".kkkkkkkk...", ".kkkkk......", "rrrrrrrrrrrr"]})
chest = body.part("chest", at=(0, 14, 0), turn=(0, 6, 0))
chest.box((-18, 0, -11), (20, 15, 22), CARD, art={"front": [".........tt"] * 15, "back": [".........tt"] * 15, "top": [".........tt"] * 22, "right": ["", "", "...rrrrrrr", "...r..w..r", "...r.www.r", "...r..w..r", "...rrrrrrr"]})
chest.box((2, 0, -10), (17, 13, 19), DARK_CARD, art={"front": [".......tt"] * 3 + ["..bbbbbbbbbbbb", "..b....b.....b", "..b...bbb....b", "..b....b.....b", "..bbbbbbbbbbbb"], "top": [".......tt"] * 19, "back": [".......tt"] * 13})
chest.box((-19, 5, -12), (39, 2, 24), TAPE)
head = chest.part("head", at=(-1, 15, -2), turn=(0, -6, 0))
head.box((-9, 0, -9), (18, 6, 16), CARD, art={"front": ["w..w..w..w..w..w..", "", "......wwwwww", "......wkwkkw", "......wwwwww"]})
head.box((-8, 5, -8), (16, 1, 14), INSIDE)
jaw = head.part("cold_lid", at=(0, 6, 7), turn=(-24, 0, 0))
jaw.box((-9, 0, -16), (18, 9, 16), CARD, art={"front": ["........tt", ".kkkkk..tt.kkkkk", ".kEEek..tt.kEEek", ".keeek..tt.keeek", ".kkkkk..tt.kkkkk", "........tt", "........tt", "........tt", ".w..w..w..w..w..w."], "top": ["........tt"] * 16, "sides": ["........tt"] * 9})
jaw.box((-8, -0.2, -15), (16, 1, 14), INSIDE)
stamp = jaw.part("hat", at=(3, 9, -6), turn=(0, 20, 6))
stamp.box((-5, 0, -5), (10, 7, 10), CRATE, art={"sides": ["nnnnnnnnnn", "", "", "nnnnnnnnnn", "", "", "nnnnnnnnnn"]})
lamp = stamp.part("orbit", at=(0, 7, 0))
lamp.box((-2, 0, -2), (4, 4, 4), RED, art={"sides": ["RRRR", "REER", "rRRr", "rrrr"]})
arm = chest.part("right_arm", at=(-21, 12, 0), turn=(-28, 0, 6))
arm.box((-4, -10, -4), (8, 14, 8), CRATE, art={"sides": ["nnnnnnnn", "", "", "", "nnnnnnnn"]})
arm.box((-6, -24, -6), (12, 14, 12), CARD, art={"sides": [".....tt"] * 14})
hammer = arm.part("stamper", at=(0, -24, 0))
hammer.box((-2, -5, -2), (4, 5, 4), IRON)
hammer.box((-8, -11, -8), (16, 6, 16), SLAT, art={"bottom": ["rrrrrrrrrrrrrrrr", "r" + "." * 14 + "r"] + ["r..rr.rr.rr.r..r"] * 4 + ["rrrrrrrrrrrrrrrr"]})
hammer.box((-7, -12, -7), (14, 1, 14), RED)
arm = chest.part("left_arm", at=(21, 11, 0), turn=(-22, 0, -8))
arm.box((-4, -12, -4), (8, 16, 8), DARK_CARD, art={"sides": ["...tt"] * 16})
arm.box((-5, -22, -5), (10, 10, 10), CARD, art={"sides": ["....tt"] * 10})
arm.box((-7, -31, -6), (13, 9, 12), CRATE, art={"sides": ["nnnnnnnnnnnnn", "", "", "", "nnnnnnnnnnnn", "", "", "", "nnnnnnnnnnnn"]})
