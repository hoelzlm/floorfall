"""Sour Llama Gang: llamas gone bad. Wool, gold chains, bandanas and a grudge."""

from drawing import Skin
from .shape import Shape

CREAM = Skin("#e8dcc0", "wool")
CREAM_FACE = Skin("#efe5cd", "hide", 0.8)
BROWN = Skin("#8a5a38", "wool")
BROWN_FACE = Skin("#a06c46", "hide", 0.8)
GREY = Skin("#b9b4bd", "wool")
GREY_FACE = Skin("#cbc6cc", "hide", 0.8)
MUZZLE = Skin("#d9b99a", "hide", 0.7)
HOOF = Skin("#33272a", "metal", 0.7)
RED = Skin("#b8262b", "cloth")
BLACK = Skin("#26232b", "cloth")
JEANS = Skin("#34486b", "cloth")
COAT = Skin("#4f6a34", "cloth")
GOLD = Skin("#f0b92c", "metal")
LEATHER = Skin("#6b4226", "cloth")
SHADES = Skin("#141218", "metal", 0.6)
TANK = Skin("#6f7a7f", "metal")

PALETTE = {"k": "#17131a", "w": "#f6f0e2", "y": "#ffd34d", "Y": "#a87414", "r": "#b8262b", "R": "#7c1519", "n": "#6b4a3a",
           "a": "#a6ff3d", "A": "#e6ffab", "s": "#8f93a0", "p": "#c98a7e", "b": "#3c3440", "g": "#38502a", "t": "#d8c8a0"}


def face(head, wool, skin, eyes, droop=10):
    """Long muzzle, split lip, big nostrils. eyes are the rows of art over the front of the skull."""
    head.box((-3, -2, -4), (6, 6, 6), skin, art={"front": eyes})
    head.box((-2, -2, -8), (4, 3, 4), MUZZLE, art={"front": ["n..n", ".kk.", "k..k"], "left": ["", "", "kk.."], "right": ["", "", "..kk"]})
    head.box((-3, 3, -2), (6, 2, 4), wool, inflate=0.2)
    for side, x in (("right", -3), ("left", 1)):
        ear = head.part(side + "_ear", at=(x + 1, 4, 0), turn=(0, 0, -droop if x < 0 else droop))
        ear.box((-1, 0, -0.5), (2, 5, 1), skin, art={"front": [".", "pp", "pp", "pp"]})


def shades(head):
    head.box((-3, 1, -5), (6, 2, 1), SHADES, art={"front": ["kswkks", ".kk.kk"]}, inflate=0.15)
    head.box((-4, 2, -4), (1, 1, 5), SHADES)
    head.box((3, 2, -4), (1, 1, 5), SHADES)


llama_rustler = Shape("llama_rustler", PALETTE)
body = llama_rustler.part("body", at=(0, 11, 0))
body.box((-5, 0, -7), (10, 9, 15), CREAM)
body.box((-5, 8, -4), (10, 2, 8), RED, art={"sides": ["y.y.y.y.", ""]}, inflate=0.3)
for side, x in (("right", -8), ("left", 5)):
    body.box((x, 2, -2), (3, 6, 6), LEATHER, art={"left": ["kkkkkk", "..yy..", "", "", ""],
                                                 "right": ["kkkkkk", "..yy..", "", "", ""]})
neck = body.part("neck", at=(0, 6, -6), turn=(8, 0, 0))
neck.box((-3, -2, -3), (6, 13, 5), CREAM)
neck.box((-3, 4, -3), (6, 3, 5), RED, art={"sides": ["", "w.w.w"], "front": ["", "w.w.w.", ".w.w.w"], "back": ["", "w.w.w.", ".w.w.w"]}, inflate=0.5)
neck.box((-2, 2, -4), (4, 3, 1), RED, art={"front": [".w.w", "w.w.", ".ww."]}, inflate=0.2)
neck.box((-3, -1, -3), (6, 1, 5), GOLD, inflate=0.6)
neck.box((-1, -4, -4), (2, 3, 1), GOLD, art={"front": ["yy", "Yy", "yY"]})
head = neck.part("head", at=(0, 11, -1), turn=(-8, 0, 0))
face(head, CREAM, CREAM_FACE, ["......", "", "", "", ""])
shades(head)
tail = body.part("tail", at=(0, 7, 8), turn=(30, 0, 0))
tail.box((-1.5, -5, -1), (3, 6, 3), CREAM)
for place, z in (("front", -5), ("hind", 5)):
    for side, x in (("right", -3), ("left", 3)):
        leg = llama_rustler.part(f"{side}_{place}_leg", at=(x, 11, z))
        leg.box((-2, -5, -2), (4, 6, 4), CREAM)
        leg.box((-1.5, -9, -1.5), (3, 5, 3), CREAM_FACE)
        leg.box((-2, -11, -2), (4, 2, 4), HOOF)

llama_enforcer = Shape("llama_enforcer", PALETTE)
body = llama_enforcer.part("body", at=(0, 13, 0), turn=(6, 0, 0))
body.box((-5, 0, -3), (10, 5, 7), BLACK, art={"front": ["", "", "", "ssssyyssss", "ssssyyssss"]})
body.box((-7, 5, -4), (14, 11, 9), BROWN, art={"front": ["", "", "", "", "", "..............", "......nn......", "", "......nn......"]})
for x in (-7, 3):
    body.box((x, 4, -5), (4, 12, 1), BLACK, art={"front": ["s..s", "", "", "", ".s..", "", "", "", ".s.."]}, inflate=0.2)
body.box((-7, 4, 5), (14, 12, 1), BLACK, art={"back": ["", "", ".....wwww.....", "....wwwwww....", "....wkwwkw....", "....wwwwww....",
                                                    ".....wkkw.....", ".....wwww.....", "", "..w.w.ww.w.w.."]}, inflate=0.2)
for x in (-8, 7):
    body.box((x, 4, -4), (1, 6, 9), BLACK, inflate=0.1)
body.box((-4, 12, -6), (8, 1, 1), GOLD)
body.box((-2, 8, -6), (4, 4, 1), GOLD, art={"front": [".yy.", "yYYy", "yYYy", ".yy."]})
neck = body.part("neck", at=(0, 15, -1), turn=(12, 0, 0))
neck.box((-3.5, -1, -3), (7, 8, 6), BROWN)
head = neck.part("head", at=(0, 7, 0), turn=(-18, 0, 0))
face(head, BROWN, BROWN_FACE, ["", "kkkkkk", "kw..wk", "", ""])
head.box((-1, 5, -4), (2, 3, 8), Skin("#c22a2a", "wool"))
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 7, 14, 0), turn=(-10, 0, sign * -6))
    x = 0 if sign > 0 else -6
    arm.box((x, -7, -3), (6, 9, 6), BROWN, inflate=0.2)
    arm.box((x, -1, -3), (6, 3, 6), BLACK, art={"sides": ["s.ss.s"]}, inflate=0.5)
    arm.box((x + 0.5, -14, -2.5), (5, 7, 5), BROWN_FACE, art={"sides": ["", "", "", "sksks"]})
    arm.box((x, -17, -3), (6, 3, 6), HOOF)
    arm.box((x, -16, -4), (6, 2, 1), GOLD)
    leg = llama_enforcer.part(side + "_leg", at=(sign * 3, 13, 0))
    leg.box((-2.5, -10, -2.5), (5, 10, 5), JEANS, art={"front": ["", "", "", "", ".ww", ".w.w"]})
    leg.box((-3, -13, -4), (6, 3, 7), HOOF)

llama_alchemist = Shape("llama_alchemist", PALETTE, glow="aA")
body = llama_alchemist.part("body", at=(0, 11, 0), turn=(4, 0, 0))
body.box((-5, -7, -4), (10, 7, 8), COAT, art={"front": ["....gg....", "....gg....", "....gg....", "....kk....", "...kkkk...", "...kkkk..."]})
body.box((-4, 0, -3), (8, 11, 6), COAT, art={"front": ["kkkyykkk", "...gg...", ".y.gg.y.", "...gg...", "...gg...", ".y.gg.y.", "...gg...", "..gttg..", "..tttt..", ".gttttg."][::-1]})
body.box((-4, 9, -3), (8, 3, 6), LEATHER, inflate=0.5)
body.box((-3, 1, 3), (6, 9, 4), TANK, art={"back": ["......", ".kkkk.", ".kaak.", ".kAak.", ".kaAk.", ".kaak.", ".kkkk."],
                                       "left": ["", "kkkk"], "right": ["", "kkkk"]})
body.box((1, 10, 4), (1, 4, 1), Skin("#a6ff3d", "plain"), art={"sides": ["a", "A", "a", "a"]})
for x, colour in ((-3, "#d8456a"), (0, "#54c7e0"), (2, "#e8a13a")):
    body.box((x, -1, -5), (1, 3, 1), Skin(colour, "plain"), art={"sides": ["t"]})
neck = body.part("neck", at=(0, 11, 0), turn=(6, 0, 0))
neck.box((-2.5, -1, -2.5), (5, 9, 5), GREY)
head = neck.part("head", at=(0, 8, 0), turn=(-10, 0, 0))
face(head, GREY, GREY_FACE, [], droop=75)
head.box((-3, 1, -5), (6, 3, 1), Skin("#c98d2e", "metal"), art={"front": [".kkkk.", "kaAaAk", ".kkkk."]}, inflate=0.2)
head.box((-5, 5, -5), (10, 1, 10), LEATHER)
hat = head.part("hat", at=(0, 6, 0), turn=(-8, 0, 0))
hat.box((-3, 0, -3), (6, 4, 6), LEATHER, art={"sides": ["", "", "yyyyyy", "yyyyyy"]})
hat.box((-2, 4, -1), (4, 3, 4), LEATHER)
arm = body.part("right_arm", at=(-4, 10, 0), turn=(-55, 0, 0))
arm.box((-4, -8, -2), (4, 10, 4), COAT, art={"sides": [""] * 8 + ["yyyy"]})
arm.box((-3.5, -10, -1.5), (3, 2, 3), HOOF)
flask = arm.part("flask", at=(-2, -10, -1), turn=(55, 0, 0))
flask.box((-1.5, -1, -3), (3, 3, 3), Skin("#a6ff3d", "plain"), art={"sides": ["AaA", "aAa", "aaa"], "top": ["aaa", "akA", "aaa"], "bottom": ["aaa"] * 3})
flask.box((-0.5, 2, -2), (1, 2, 1), Skin("#e6ffff", "plain"), art={"top": ["n"]})
arm = body.part("left_arm", at=(4, 10, 0), turn=(-14, 0, -6))
arm.box((0, -8, -2), (4, 10, 4), COAT, art={"sides": [""] * 8 + ["yyyy"]})
arm.box((0.5, -10, -1.5), (3, 2, 3), HOOF)
for side, x in (("right", -2), ("left", 2)):
    leg = llama_alchemist.part(side + "_leg", at=(x, 11, 0))
    leg.box((-1.5, -9, -1.5), (3, 9, 3), GREY)
    leg.box((-2, -11, -2.5), (4, 2, 4), HOOF)
