"""The Area Bosses of Floor 8: the man who paid for it all, and the second part nobody asked for."""

from drawing import Skin
from .shape import Shape

SUIT = Skin("#2a2f52", "cloth")
SUIT_DARK = Skin("#1c2040", "cloth")
SHIRT = Skin("#f0ead8", "cloth", 0.4)
FUR = Skin("#e8dcc4", "wool")
FUR_DARK = Skin("#8a5a34", "wool")
GOLD = Skin("#f0bc30", "metal")
GOLD_DARK = Skin("#b8861c", "metal")
FACE = Skin("#e0946c")
BLACK = Skin("#1e1e24", "cloth")
PATENT = Skin("#17171c", "metal", 0.6)
CIGAR = Skin("#7a4820", "hide")
EMBER = Skin("#ff6a20", "plain")
SMOKE = Skin("#c8c8cc", "wool", 0.5)
SACK = Skin("#c2a566", "cloth")
NOTE = Skin("#7ac87a", "cloth", 0.5)
HIDE = Skin("#8a2f46", "hide")
HIDE_DARK = Skin("#5e1c34", "hide")
BELLY = Skin("#d8c47c", "cloth")
HORN = Skin("#f2e6c0", "metal", 0.5)
ORANGE = Skin("#e0802c", "cloth")
REEL = Skin("#59626d", "metal")
FILM = Skin("#22222a", "metal", 0.5)
TEAL = Skin("#3f8c7a", "hide")
TEAL_DARK = Skin("#2c6a5e", "hide")
RED = Skin("#c8322c", "cloth")

PALETTE = {"k": "#121218", "K": "#3a3a44", "w": "#ffffff", "W": "#e6e0d0", "y": "#ffd84a", "Y": "#fffbe0", "o": "#b8861c", "r": "#d8382c", "R": "#7c1c18",
           "g": "#59626d", "G": "#b8c0c8", "p": "#d86a86", "F": "#a85c3c", "n": "#2c7a3c", "N": "#7ac87a", "h": "#5a3a28", "l": "#8cff6a"}

stripes = ["." * 30] + ["..K" * 10] * 25

producer = Shape("backlot_producer", PALETTE, glow="yY")
for side, sign in (("right", -1), ("left", 1)):
    limb = producer.part(side + "_leg", at=(sign * 7.5, 23, 0))
    limb.box((-5, -23, -5), (10, 23, 10), SUIT, art={"sides": ["..K..K..K."] * 19})
    limb.box((-5.5, -23, -8), (11, 4, 14), PATENT, art={"front": ["yyyyyyyyyyy"], "sides": ["", "", "", "yyyyyyyyyyyyyy"], "top": ["", "...wwwww...", "...wwwww...", "...wwwww..."]})
body = producer.part("body", at=(0, 22, 0))
front = [row for row in stripes]
for index, row in enumerate(["wwwwwwwwwwww", "wwwwrrrrwwww", "wwwwwrrwwwww", "kwwwrrrrwwwk", "kkwwrrrrwwkk", ".kwwrrrrwwk.", ".kkwwrrwwkk.", "..kwwrrwwk..", "..kkwwwwkk..", "...kwwwwk...", "...kkwwkk...", "....kyyk....", ".....yy....."]):
    front[index] = front[index][:9] + row + front[index][21:]
front[14] = front[14][:4] + "yyyyyyyyyyyyyyyyyyyyyy" + front[14][26:]
front[16] = front[16][:13] + "kyyk" + front[16][17:]
front[20] = front[20][:13] + "kyyk" + front[20][17:]
body.box((-15, 0, -10), (30, 26, 20), SUIT, art={"front": front, "back": stripes, "left": ["..K..K..K..K..K..K.."] * 26, "right": ["..K..K..K..K..K..K.."] * 26})
body.box((-17, 22, -11), (34, 7, 22), FUR, art={"front": [".h....h....h....h....h....h....h.."] * 1 + [""] * 2 + ["...h....h....h....h....h....h....h"]})
body.box((-19, 24, -8), (4, 6, 16), FUR)
body.box((15, 24, -8), (4, 6, 16), FUR)
for x in (-18, -10, 10, 16):
    body.box((x, 19, -11.5), (2, 5, 2), FUR_DARK)
for index, (x, y, turn) in enumerate(((-8, 6, 16), (8, 10, -20))):
    sack = body.part(f"sack_{index}", at=(x, y, 11), turn=(8, 0, turn))
    sack.box((-6, -4, -1), (12, 12, 8), SACK, art={"back": ["", "", ".....nn.....", "...nnnnnn...", "...n.nn.....", "...nnnnnn...", ".....nn.n...", "...nnnnnn...", ".....nn....."]})
    sack.box((-3, 8, 1), (6, 2, 4), GOLD_DARK)
    sack.box((-4, 10, 0), (8, 3, 5), SACK)
head = body.part("head", at=(0, 28, -3))
head.box((-8, 0, -8), (16, 14, 15), FACE, art={"front": ["", "", "", ".kkkkk....kkkkk.", "..wkkw....wkkw..", "..wwww....yyyy..", "..........y..y..", "......FF..yyyy..", ".....FFFF....y..", "..hhhhhhhhhh.y..", ".hhwwwwwwwwhh...", "...wkwkwkwkw....", "....FFFFFF......"], "back": ["KKKKKKKKKKKKKKKK"] * 6, "left": ["KKKKKKKKKKKKKKK", "KKKKKKKKKKKKKKK", "......KKKKKKKKK", "........KKKKKKK"], "right": ["KKKKKKKKKKKKKKK", "KKKKKKKKKKKKKKK", "KKKKKKKKK", "KKKKKKK"]})
head.box((-6, -3, -7), (12, 4, 11), FACE)
head.box((-12, 13, -11), (24, 2, 21), BLACK)
head.box((-7.5, 15, -7.5), (15, 9, 14), BLACK, art={"sides": [""] * 5 + ["yyyyyyyyyyyyyyy", "yyyyyyyyyyyyyyy"], "front": [""] * 3 + ["......yYy......", "......YYY......", "yyyyyyyyyyyyyyy", "yyyyyyyyyyyyyyy"]})
cigar = head.part("cigar", at=(4, 2, -8), turn=(0, -24, 0))
cigar.box((-1.5, -1.5, -9), (3, 3, 9), CIGAR, art={"sides": ["......yy", "......yy"]})
cigar.box((-1.5, -1.5, -11), (3, 3, 2), EMBER, art={"front": ["ryr", "yYy", "ryr"], "sides": ["ry", "yr", "ry"], "top": ["ry", "yr"]})
for index, (dx, dy, size) in enumerate(((0, 2, 3), (1, 6, 4), (-1, 11, 5))):
    puff = cigar.part(f"puff_{index}", at=(dx, dy, -11))
    puff.box((-size / 2, 0, -size / 2), (size, size, size), SMOKE)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 19.5, 23, 0), turn=(-18 if sign < 0 else -30, 0, sign * -9))
    arm.box((-4.5, -20, -5), (9, 24, 10), SUIT, art={"sides": ["..K..K..K."] * 19 + ["", "wwwwwwwwww", "yyyyyyyyyy"]})
    arm.box((-4, -27, -4.5), (8, 7, 9), FACE, art={"front": ["", "", "yyyyyyyy"]})
    if sign < 0:
        award = arm.part("award", at=(0, -25, -3), turn=(74, 0, 0))
        award.box((-4, -6, -4), (8, 5, 8), PATENT, art={"front": ["", ".yyyyyy."]})
        award.box((-2.5, -1, -2.5), (5, 3, 5), GOLD_DARK)
        award.box((-2, 2, -2), (4, 14, 4), GOLD)
        award.box((-4, 13, -2.5), (8, 7, 5), GOLD)
        award.box((-2.5, 20, -2.5), (5, 5, 5), GOLD, art={"front": ["", ".o.o.", "", ".ooo."]})
        award.box((-8, 18, -1), (4, 2, 2), GOLD)
        award.box((4, 18, -1), (4, 2, 2), GOLD)
    else:
        contract = arm.part("contract", at=(0, -26, -5), turn=(48, 0, 0))
        contract.box((-7, -1, -3), (14, 3, 3), SHIRT)
        sheet = contract.part("sheet", at=(0, 0, -3), turn=(20, 0, 0))
        sheet.box((-6, -18, -0.5), (12, 18, 1), SHIRT, art={"front": ["", ".kkkkkkkkk.", "", ".gg.ggg.gg.", ".ggg.gg.gg.", "", ".gg.ggggg..", ".gggg.gg.g.", "", ".ggg.gg.gg.", "", "......rrr...", ".kkkk.rrr..", ".....rrrrr."]})

seq_front = ["." * 26] * 22
for index, row in enumerate(["yyyyyyyyyyyyyyyy", "y..yy......yy..y", "...yy......yy...", "...yy......yy...", "...yy......yy...", "...yy......yy...", "...yy......yy...", "y..yy......yy..y", "yyyyyyyyyyyyyyyy"]):
    seq_front[index + 3] = "....." + row + "....."

sequel = Shape("backlot_sequel", PALETTE, glow="ylY")
for side, sign in (("right", -1), ("left", 1)):
    limb = sequel.part(side + "_leg", at=(sign * 10, 22, 2))
    limb.box((-6.5, -10, -6.5), (13, 14, 13), HIDE, art={"sides": [""] * 6 + ["kkkkkkkkkkkkk"]})
    limb.box((-5.5, -22, -5.5), (11, 12, 11), TEAL)
    limb.box((-6.5, -22, -10), (13, 5, 16), PATENT, art={"front": ["rrrrrrrrrrrrr"], "sides": ["", "", "", "wwwwwwwwwwwwwwww"]})
    for x in (-5, -1, 3):
        limb.box((x, -22, -12), (2, 3, 3), HORN)
body = sequel.part("body", at=(0, 24, 1))
body.box((-13, -4, -9), (26, 22, 18), HIDE, art={"front": seq_front})
body.box((-17, 14, -10), (34, 13, 20), HIDE_DARK, art={"front": ["", "..yy..........................yy..", ".yyyy........................yyyy.", "..yy..........................yy..", "", "", "kk.kk.kk.kk.kk.kk.kk.kk.kk.kk.kk."]})
body.box((-9, -2, -10), (18, 6, 1), FILM, art={"front": ["kkkkkkkkkkkkkkkkkk", "kwkwkwkwkwkwkwkwkw", "kkkkkkkkkkkkkkkkkk", "kkkkkkkkkkkkkkkkkk", "kwkwkwkwkwkwkwkwkw", "kkkkkkkkkkkkkkkkkk"]})
for name, sign in (("right_reel", -1), ("left_reel", 1)):
    reel = body.part(name, at=(sign * 10, 21, 13))
    for turn in (0, 45):
        disc = reel.part(f"{name}_{turn}", turn=(0, 0, turn))
        disc.box((-8, -8, -2 + turn / 45), (16, 16, 4), REEL, art={"back": ["", "", "....kkkk....kkk.", "...kkkkkk..kkkk.", "...kkkkkk..kkkk.", "....kkkk....kk..", "", ".......yy.......", ".......yy.......", "", "....kkkk....kk..", "...kkkkkk..kkkk.", "...kkkkkk..kkkk.", "....kkkk....kkk."]} if not turn else {})
tail = body.part("tail", at=(0, 0, 9), turn=(-28, 0, 0))
tail.box((-6, -5, 0), (12, 10, 11), TEAL)
tail.box((-4, -4, 10), (8, 7, 10), TEAL_DARK)
tail.box((-2, -3, 19), (4, 4, 9), TEAL_DARK)
for z in (2, 8, 14):
    tail.box((-1, 3 if z > 9 else 5, z), (2, 5, 4), ORANGE)
for side, sign, skin, hide, top, eye in (("right", -1, TEAL, TEAL_DARK, "head", "l"), ("left", 1, HIDE, HIDE_DARK, "other_head", "y")):
    neck = body.part(side + "_neck", at=(sign * 9.5, 25, -4), turn=(8, 0, sign * 12))
    neck.box((-5, -2, -5), (10, 10, 10), skin)
    head = neck.part(top, at=(sign * 0.5, 7, -2), turn=(0, 0, sign * -10))
    head.box((-7.5, 0, -9), (15, 13, 15), skin, art={"front": ["", "", ".kkkk.....kkkk.", ".wwwwk...kwwww.", ".w" + eye + eye + "w.....w" + eye + eye + "w.", ".w" + eye + "kw.....wk" + eye + "w.", "..ww.......ww..", "", "......k.k......"]})
    snout = head.part(side + "_snout", at=(0, 3, -9))
    snout.box((-6, -1, -5), (12, 5, 6), skin, art={"front": ["", ".kk......kk."], "bottom": ["wwwwwwwwwwww"]})
    jaw = head.part(side + "_jaw", at=(0, 2, -4), turn=(14, 0, 0))
    jaw.box((-5.5, -4, -10), (11, 3, 11), hide, art={"front": ["w.w.w.w.w.w"], "top": ["wpppppppppw"] * 9})
    for x in (-5, 3):
        jaw.box((x, -1, -9.5), (2, 3, 2), HORN)
    for x, turn in ((-6, -18), (4, 18)):
        horn = head.part(f"{side}_horn_{x + 6}", at=(x + 1, 12, 0), turn=(-12, 0, turn))
        horn.box((-2, 0, -2), (4, 7, 4), ORANGE)
        horn.box((-1, 7, -1), (2, 5, 2), HORN)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 20, 23, 0), turn=(-14, 0, sign * -12))
    arm.box((-4, -15, -4.5), (8, 18, 9), TEAL if sign < 0 else HIDE)
    arm.box((-4.5, -24, -5), (9, 10, 10), HIDE_DARK if sign < 0 else TEAL_DARK, art={"front": ["yyyyyyyyy", "kkkkkkkkk"]})
    for x in (-4, -0.5, 2.5):
        arm.box((x, -28, -4), (2, 4, 3), HORN)
    low = body.part(side + "_low_arm", at=(sign * 14.5, 8, -5), turn=(-44, 0, sign * -16))
    low.box((-3, -11, -3), (6, 12, 6), HIDE_DARK)
    low.box((-3.5, -17, -3.5), (7, 6, 7), TEAL)
    for x in (-3, 1):
        low.box((x, -20, -3), (2, 3, 2), HORN)
for z, high in ((-6, 6), (0, 8), (6, 6)):
    plate = body.part(f"plate_{z + 6}", at=(0, 27, z))
    plate.box((-1, 0, -3), (2, high, 6), ORANGE)
