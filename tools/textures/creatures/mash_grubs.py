"""Mash Grubs: the vermin of the Floor's breweries. Pale larvae fattened on spilled mash, hooped, corked and tapped."""

from drawing import Skin
from .shape import Shape

LARD = Skin("#e6cf9a", "hide", 0.9)
FAT = Skin("#d9b878", "hide", 0.9)
BAND = Skin("#b98a4e", "hide", 0.8)
CHITIN = Skin("#7c3f22", "metal", 0.6)
SHELL = Skin("#4c2a22", "metal", 0.7)
MASH = Skin("#e59a22", "hide", 0.8)
HOOP = Skin("#5c5f69", "metal")
STAVE = Skin("#7d5530", "wood")
CORK = Skin("#c99a62", "hide")
COPPER = Skin("#c06a3c", "metal")
BRASS = Skin("#cf9c3a", "metal")
SILK = Skin("#e9dfc2", "wool")
APRON = Skin("#6d4a30", "cloth")

PALETTE = {"k": "#1d1117", "w": "#fff3d6", "a": "#ffb52e", "A": "#ffe58a", "o": "#d9741a", "d": "#a0713a", "l": "#f6e6bb",
           "r": "#8e2f22", "n": "#4c2a1a", "g": "#6b6f7a", "s": "#c8b98c", "p": "#e7b89a"}


def mandibles(part, x, y, z, long, skin=CHITIN):
    for side, sign in (("right", -1), ("left", 1)):
        fang = part.part(side + "_fang", at=(sign * x, y, z), turn=(0, sign * 24, 0))
        fang.box((-0.5, -1, -long), (1, 2, long), skin)
        fang.box((-0.5 - sign, -1, -long - 1), (1, 1, 2), skin)


def bands(width, high, rows=("d", "l")):
    return ["".join("d" if (x + y) % 5 == 0 else "." for x in range(width)) if y % 4 == 3 else "" for y in range(high)]


def cocoon(shape, high, wide):
    """Shown by the client only while the creature hatches."""
    shell = shape.part("cocoon", at=(0, 0, 0))
    art = {"sides": ["s" * 2 + "." * 3 + "s" * 3 + "." * 4 + "s" * 6, "." * 6 + "a" * 3, "", "ss....ssss....ssss", "", ".....aAa...ss...",
                     "...ss.aa....sss", "", "sss...ssss....sssss", "", "....ss....aa..s"]}
    shell.box((-wide / 2, 0, -wide / 2), (wide, high, wide), SILK, art=art)
    shell.box((-wide / 2 + 2, high, -wide / 2 + 2), (wide - 4, 3, wide - 4), SILK)
    for x in (-1, 1):
        shell.box((x * (wide / 2) - 0.5, 2, -wide / 2 + 2), (1, high - 5, wide - 4), SILK)
        shell.box((-wide / 2 + 2, 2, x * (wide / 2) - 0.5), (wide - 4, high - 5, 1), SILK)


vat_grub = Shape("vat_grub", PALETTE, glow="aA")
one = vat_grub.part("segment_1", at=(0, 0, -3))
one.box((-4, 0, -4), (8, 7, 6), LARD, art={"sides": bands(8, 7), "top": ["........", ".d....d.", "..dddd.."]})
for x in (-4, 3):
    one.box((x, -0.5, -3), (1, 2, 1), CHITIN)
    one.box((x, -0.5, 0), (1, 2, 1), CHITIN)
head = one.part("head", at=(0, 4, -4))
head.box((-3, -3, -3), (6, 6, 4), CHITIN, art={"front": [".k..k.", "kakkak", ".k..k.", "......", ".wkkw.", "..kk.."]})
head.box((-1, 3, -2), (2, 1, 2), SHELL)
mandibles(head, 2, -2, -3, 2)
for side, sign in (("right", -1), ("left", 1)):
    feeler = head.part(side + "_ear", at=(sign * 2, 3, -2), turn=(-25, 0, sign * -28))
    feeler.box((-0.5, 0, -0.5), (1, 4, 1), SHELL, art={"sides": ["a"]})
two = one.part("segment_2", at=(0, 0, 2))
two.box((-5, 0, 0), (10, 9, 6), FAT, art={"sides": bands(10, 9), "top": ["..........", ".l......l.", "..........", "..dddddd.."]})
two.box((-5, 0, 2), (10, 9, 2), HOOP, art={"sides": ["", "", "", ".g......g."]}, inflate=0.4)
tap = two.part("tap", at=(0, 9, 3), turn=(-18, 0, 0))
tap.box((-1, 0, -1), (2, 3, 2), BRASS)
tap.box((-1, 2, -4), (2, 2, 4), BRASS, art={"front": ["kk", "ao"]})
tap.box((-2, 4, -0.5), (4, 1, 1), STAVE)
three = two.part("segment_3", at=(0, 0, 6))
three.box((-4.5, 0, 0), (9, 8, 5), LARD, art={"sides": bands(9, 8)}, inflate=-0.05)
four = three.part("segment_4", at=(0, 0, 5), turn=(-14, 0, 0))
four.box((-3, 0, 0), (6, 6, 4), FAT, art={"sides": bands(6, 6)})
four.box((-1.5, 1.5, 4), (3, 3, 2), CORK, art={"back": ["...", ".k."]})
cocoon(vat_grub, 15, 14)

bloated_grub = Shape("bloated_grub", PALETTE, glow="aA")
body = bloated_grub.part("body", at=(0, 15, 1))
window = ["....oaaaao....", "..oaaaaaaaao..", ".oaaAAaaaaaao.", ".aalllaaaaaaa.", "oaalkllaaaaaao", "aaaallaaalllaa", "aAaaaaaallklaa",
          "aAaaaaaaalllaa", "aaaaalllaaaaaa", "oaaalklaaaaAao", ".aaallaaaaAAa.", ".oaaaaaaaaaao.", "..oaaaaaaaao..", "....oaaaao...."]
body.box((-12, -7, -7), (24, 14, 14), MASH, art={"left": window, "right": window})
body.box((-7, -7, -12), (14, 14, 24), MASH, art={"back": window, "front": bands(14, 14)})
body.box((-7, -12, -7), (14, 24, 14), LARD, art={"sides": bands(14, 24), "top": bands(14, 14)})
body.box((-10, -10, -6), (20, 20, 12), FAT, art={"sides": bands(20, 20), "top": bands(20, 12)})
body.box((-10, -6, -10), (20, 12, 20), FAT, art={"sides": bands(20, 12)})
body.box((-6, -10, -10), (12, 20, 20), FAT, art={"sides": bands(20, 20), "top": bands(12, 20)})
body.box((-10, -10, -1), (20, 20, 2), HOOP, art={"front": ["g..g..g..g..g..g..g."]}, inflate=0.7)
bung = body.part("bung", at=(0, 12, 0), turn=(8, 0, 6))
bung.box((-2, -1, -2), (4, 3, 4), CORK, art={"top": ["", ".nn.", ".nn."]})
head = body.part("head", at=(0, -3, -12))
head.box((-4, -3, -4), (8, 7, 5), CHITIN, art={"front": [".kk..kk.", "kAakkAak", "kaakkaak", ".kk..kk.", "........", ".wkwkkw.", "..kkkk.."]})
head.box((-5, 3, -3), (10, 2, 4), SHELL)
mandibles(head, 3, -2, -4, 4)
for side, sign in (("right", -1), ("left", 1)):
    nub = body.part(side + "_nub", at=(sign * 6, -6, -9), turn=(-40, sign * -20, 0))
    nub.box((-1.5, -5, -1.5), (3, 6, 3), CHITIN)
    leg = bloated_grub.part(side + "_leg", at=(sign * 5, 6, 0))
    leg.box((-3, -6, -4), (6, 7, 7), LARD, art={"sides": bands(7, 7)})
    leg.box((-3, -6, -6), (6, 2, 2), CHITIN, art={"front": ["", "w.ww.w"]})
tail = body.part("tail", at=(0, -6, 11), turn=(-18, 0, 0))
tail.box((-3, -3, 0), (6, 6, 5), FAT, art={"sides": bands(6, 6)})
tail.box((-1.5, -1.5, 5), (3, 3, 2), CHITIN)

pupa_brewer = Shape("pupa_brewer", PALETTE, glow="aA")
base = pupa_brewer.part("body", at=(0, 0, 0))
for y, wide, high, skin in ((0, 6, 3, SHELL), (2, 10, 4, CHITIN), (6, 12, 5, CHITIN), (10, 11, 4, SHELL)):
    base.box((-wide / 2, y, -wide / 2 + 0.5), (wide, high, wide - 1), skin, art={"sides": ["d" * wide, "", "." * (wide // 2 - 1) + "aa"]})
for x, z, lean in ((-5, -4, 14), (0, -5, 0), (4, -4, -14)):
    flap = base.part(f"flap_{x + 5}", at=(x, 13, z), turn=(12, 0, lean))
    flap.box((-2, 0, -0.5), (4, 4, 1), CHITIN, art={"front": [".d..", "...d"]})
torso = base.part("torso", at=(0, 13, 1), turn=(8, 0, 0))
torso.box((-4, 0, -3), (8, 9, 6), LARD, art={"sides": bands(8, 9)})
torso.box((-4, 0, -4), (8, 8, 1), APRON, art={"front": ["n.nnnn.n", "", "..nnnn..", "..n..n..", "..nnnn..", ".....oo.", "..o....."]})
still = torso.part("still", at=(0, 2, 3))
still.box((-4, 0, 0), (8, 9, 6), COPPER, art={"back": ["", "..kkkk..", ".kaAaak.", ".kaaaAk.", ".kaAaak.", "..kkkk..", "", "oooooooo"],
                                            "left": ["", "", "", "oooooo"], "right": ["", "", "", "oooooo"]})
still.box((-3, 9, 1), (6, 3, 4), COPPER)
still.box((-1, 12, 2), (2, 6, 2), COPPER, art={"sides": ["oo", "", "", "oo"]})
still.box((-1, 16, -2), (2, 2, 4), COPPER)
still.box((4, 3, 2), (2, 2, 2), BRASS)
still.box((5, 5, 2), (1, 7, 1), BRASS)
head = torso.part("head", at=(0, 9, -1), turn=(-8, 0, 0))
head.box((-4, 0, -4), (8, 7, 7), LARD, art={"front": ["........", ".kk..kk.", "kaAkkAak", "kaakkaak", ".kk..kk.", "..pkkp..", "...kk..."]})
head.box((-5, 6, -5), (10, 1, 9), STAVE)
head.box((-3.5, 7, -3.5), (7, 4, 6), STAVE, art={"sides": ["", "ggggggg", "", ""]})
mandibles(head, 2, 1, -4, 2)
arm = torso.part("right_arm", at=(-4, 7, -1), turn=(-48, 0, 8))
arm.box((-2, -8, -1), (2, 9, 2), CHITIN)
ladle = arm.part("ladle", at=(-1, -8, 0), turn=(-32, 0, 0))
ladle.box((-0.5, -11, -0.5), (1, 15, 1), STAVE)
ladle.box((-2, -14, -2), (4, 3, 4), COPPER, art={"top": ["oooo", "oaAo", "oaao", "oooo"], "bottom": ["oooo"] * 4})
arm = torso.part("left_arm", at=(4, 7, -1), turn=(-55, 0, -10))
arm.box((0, -8, -1), (2, 9, 2), CHITIN)
mug = arm.part("mug", at=(1, -8, 0), turn=(55, 0, 0))
mug.box((-2, -1, -3), (4, 5, 4), STAVE, art={"sides": ["wwww", "gggg", "", "gggg"], "top": ["wwww", "wwAw", "wAww", "wwww"]})
for side, sign in (("right", -1), ("left", 1)):
    small = torso.part(side + "_claw", at=(sign * 4, 3, -2), turn=(-70, 0, sign * 20))
    small.box((-0.5, -5, -0.5), (1, 6, 1), CHITIN)

vatborn = Shape("vatborn", PALETTE, glow="aA")
body = vatborn.part("body", at=(0, 15, 1), turn=(28, 0, 0))
body.box((-3, -2, -3), (6, 5, 6), MASH, art={"sides": bands(6, 5)})
body.box((-4, 3, -3), (8, 10, 6), SHELL, art={"front": ["n..aa..n", "...aa...", ".n.aA.n.", "...aa...", "..naan..", "...Aa...", ".n.aa.n.", "...aa..."],
                                            "back": ["d......d", "", ".d....d.", "", "..d..d..", "", "...dd..."]})
for side, sign in (("right", -1), ("left", 1)):
    case = body.part(side + "_ear", at=(sign * 2, 12, 3), turn=(20, sign * 12, sign * 16))
    case.box((-2 if sign > 0 else -2, -13, 0), (4, 14, 1), CHITIN, art={"back": ["....", ".dd.", ".d..", "..d.", ".dd.", "", ".d..", "", "..d."]})
for y, z in ((4, 3), (8, 3)):
    body.box((-1, y, z), (2, 2, 3), CHITIN)
neck = body.part("neck", at=(0, 13, -1), turn=(20, 0, 0))
neck.box((-1.5, -1, -1.5), (3, 6, 3), SHELL, art={"sides": ["", "nnn", "", "nnn"]})
head = neck.part("head", at=(0, 5, 0), turn=(-44, 0, 0))
head.box((-4, -1, -5), (8, 5, 7), CHITIN, art={"front": ["kk....kk", "AakkkkaA", "kaak.kaa", ".kk..kk.", ""], "top": ["", "a......a", "", "..d..d.."]})
head.box((-2, 4, -3), (4, 2, 6), SHELL)
head.box((-1, 6, 0), (2, 1, 5), SHELL)
mandibles(head, 3, -1, -5, 4, SHELL)
jaw = head.part("jaw", at=(0, -1, -1), turn=(14, 0, 0))
jaw.box((-3, -1, -4), (6, 1, 5), CHITIN, art={"top": ["w.ww.w", "", "..oo.."]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5, 11, -1), turn=(-104, 0, sign * 16))
    arm.box((-1.5, -9, -1.5), (3, 10, 3), CHITIN, art={"sides": ["", "", "d.d"]})
    arm.box((-2, -1, -2), (4, 3, 4), SHELL)
    scythe = arm.part(side + "_scythe", at=(0, -9, 0), turn=(-142, 0, 0))
    scythe.box((-1, -1, -1), (2, 14, 3), SHELL, art={"front": ["ww", "w.", "ww", ".w"]})
    scythe.box((-0.5, 12, -2), (1, 6, 2), Skin("#e9d8a8", "hide", 0.7))
    scythe.box((-0.5, 1, -3), (1, 13, 2), Skin("#e9d8a8", "hide", 0.7))
    leg = vatborn.part(side + "_leg", at=(sign * 3, 15, 1))
    thigh = leg.part(side + "_thigh", turn=(-34, 0, sign * 6))
    thigh.box((-1.5, -8, -1.5), (3, 9, 4), CHITIN)
    shin = thigh.part(side + "_shin", at=(0, -8, 1), turn=(74, 0, 0))
    shin.box((-1, -8, -1), (2, 9, 2), SHELL)
    foot = shin.part(side + "_foot", at=(0, -7.5, 0), turn=(-40, 0, 0))
    foot.box((-1, -2.3, -4), (2, 2, 5), CHITIN)
    foot.box((-2, -2.3, -5), (1, 1, 3), SHELL)
    foot.box((1, -2.3, -5), (1, 1, 3), SHELL)
