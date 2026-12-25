"""The Footlight Fire: the flames under the stage have been listening for eight seasons, and now they want a part."""

from drawing import Skin

from .shape import Shape

FLAME = Skin("#ff8a1e", "wool")
BLAZE = Skin("#ffc53a", "wool")
CORE = Skin("#fff0b0", "plain")
EMBER = Skin("#c8391a", "marble")
SOOT = Skin("#2a2226", "marble")
TIN = Skin("#b7a27a", "metal")
COPPER = Skin("#c06a35", "metal")
IRON = Skin("#4a4650", "metal")
WAX = Skin("#efe2c4", "plain")
DRIP = Skin("#fbf3df", "plain")
GLASS = Skin("#fff2b8", "plain")
BOOK = Skin("#7a1f2c", "cloth")
PAPER = Skin("#f6eeda", "plain")
GOLD = Skin("#e6b33c", "metal")
SATIN = Skin("#d8306a", "cloth")
STARS = Skin("#3a2a6b", "cloth")

PALETTE = {"k": "#1c1012", "o": "#ff8a1e", "y": "#ffd23f", "Y": "#fff6c8", "r": "#e0401a", "R": "#8f1d12", "w": "#ffffff", "g": "#e6b33c", "G": "#8f6320", "b": "#4fb8ff", "p": "#ff7fb0",
           "s": "#d8306a", "n": "#6b4a2a", "d": "#cbb98f"}
GLOW = "oyYrbp"


def licks(wide, high, seed=0):
    """Tongues of fire that thin out towards the top of a face."""
    rows = []
    for y in range(high):
        row = ""
        for x in range(wide):
            tongue = (x * 5 + seed) % 7 * high / 9
            row += "Y" if y > tongue + high * 0.55 else "y" if y > tongue + high * 0.3 else "o" if y > tongue else "r"
        rows.append(row)
    return rows


def fire(part, at, size, seed=0, turn=(0, 0, 0), name="tongue"):
    tongue = part.part(name, at=at, turn=turn)
    w, h, d = size
    tongue.box((-w / 2, 0, -d / 2), size, FLAME, art={"front": licks(w, h, seed), "back": licks(w, h, seed + 2), "left": licks(d, h, seed + 1), "right": licks(d, h, seed + 3), "top": ["r" * w] * d})
    return tongue


finale_footlight_imp = Shape("finale_footlight_imp", PALETTE, glow=GLOW)
for side, sign in (("right", -1), ("left", 1)):
    leg = finale_footlight_imp.part(side + "_leg", at=(sign * 3, 5, 0))
    leg.box((-1, -4, -1), (2, 5, 2), IRON)
    leg.box((-1.5, -5, -3), (3, 1, 4), IRON)
body = finale_footlight_imp.part("body", at=(0, 5, 0), turn=(8, 0, 0))
body.box((-6, 0, -5), (12, 3, 10), COPPER, art={"front": ["gggggggggggg", ".k.k.k.k.k.k"]})
shell = body.part("shell", at=(0, 2, 4), turn=(12, 0, 0))
shell.box((-7, 0, 0), (14, 9, 2), TIN, art={"front": ["g" * 14] + ["yoyoyoyoyoyoyo"] * 8, "back": [".G.G.G.G.G.G.G"] * 9})
shell.box((-5.5, 9, 0), (11, 3, 2), TIN, art={"front": ["g" * 11, "oyoyoyoyoyo"], "back": ["G.G.G.G.G.G"] * 3})
shell.box((-3, 12, 0), (6, 2, 2), TIN)
head = body.part("head", at=(0, 3, -0.5))
head.box((-4, 0, -4), (8, 8, 7), BLAZE, art={"front": ["r.oo.oor", "oooooooo", "okkookko", "okYkkYko", "oyyyyyyo", "okykykyo", "oykykyko", "yYYYYYYy"], "sides": licks(8, 8, 3)})
flames = head.part("flames", at=(0, 7, 0))
fire(flames, (-2, 0, -1), (3, 5, 3), 1, (0, 0, 14), "lick_a")
fire(flames, (1.5, 0, 0), (4, 8, 4), 4, (0, 0, -6), "lick_b")
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 5.5, 6, -1), turn=(-50, 0, sign * 14))
    arm.box((-1, -6, -1), (2, 7, 2), FLAME, art={"sides": licks(2, 7, 2)})
    arm.box((-1.5, -9, -1.5), (3, 3, 3), BLAZE, art={"sides": ["YYY", "yYy", "oyo"]})

finale_burning_glass = Shape("finale_burning_glass", PALETTE, glow=GLOW)
for name, x, z in (("right_front_leg", -4, -3), ("left_front_leg", 4, -3), ("right_hind_leg", -3, 5), ("left_hind_leg", 3, 5)):
    leg = finale_burning_glass.part(name, at=(x, 14, z), turn=(-10 if z < 0 else 14, 0, x * -2.5))
    leg.box((-1, -14, -1), (2, 15, 2), IRON)
    leg.box((-1.5, -7, -1.5), (3, 2, 3), GOLD)
    leg.box((-2, -15, -2), (4, 2, 4), SOOT)
body = finale_burning_glass.part("body", at=(0, 14, 0))
body.box((-5, -2, -4), (10, 5, 10), IRON, art={"sides": ["gggggggggg", "", ".g.g..g.g.", "", "gggggggggg"]})
body.box((-2, 3, -1), (4, 5, 4), GOLD)
head = body.part("head", at=(0, 8, 1))
for x in (-9, 7):
    head.box((x, 0, -1), (2, 12, 3), IRON)
lamp = head.part("lamp", at=(0, 7, 0), turn=(6, 0, 0))
lamp.box((-7, -6, -8), (14, 13, 16), COPPER, art={"sides": ["g" * 16, "", "", "...kkkkkkkk.....", "...oyoyoyoy.....", "...kkkkkkkk.....", "...oyoyoyoy.....", "...kkkkkkkk.....", "", "", "", "", "g" * 16], "front": ["g" * 14] * 13})
lens = ["...ooooooo..", ".ooyyyyyyoo.", ".oyyYYYYyyo.", "oyyYYYYYYyyo", "oyYYkYYkYYyo", "oyYYkYYkYYyo", "oyYYYYYYYYyo", "oyyYkkkkYyyo", ".oyyYYYYyyo.", ".ooyyyyyyoo.", "...oooooo..."]
lamp.box((-6, -5, -10), (12, 11, 2), GLASS, art={"front": lens})
for i, (at, turn, corner, size) in enumerate((((0, 7, -8), (28, 0, 0), (-7, 0, -8), (14, 1, 8)), ((0, -6, -8), (-28, 0, 0), (-7, -1, -8), (14, 1, 8)), ((-7, 0, -8), (0, 32, 0), (-1, -6, -8), (1, 13, 8)), ((7, 0, -8), (0, -32, 0), (0, -6, -8), (1, 13, 8)))):
    lamp.part(f"door_{i}", at=at, turn=turn).box(corner, size, SOOT, art={"top": ["g" * 14]} if i < 2 else {})
chimney = lamp.part("chimney", at=(0, 7, 3))
chimney.box((-3, 0, -3), (6, 3, 6), IRON)
flames = chimney.part("flames", at=(0, 3, 0))
fire(flames, (0, 0, 0), (5, 7, 5), 2, name="lick_a")
fire(flames, (1, 4, 0), (3, 6, 3), 5, (0, 0, -10), "lick_b")

finale_prompter = Shape("finale_prompter", PALETTE, glow=GLOW)
body = finale_prompter.part("body", at=(0, 0, 0))
body.box((-8, 0, -8), (16, 2, 16), GOLD, art={"top": ["g" * 16] + ["g" + "." * 14 + "g"] * 14 + ["g" * 16]})
body.box((-7, 2, -7), (14, 3, 14), WAX, art={"top": ["w.w.w.w.w.w.w."] * 14})
body.box((-5, 5, -4.5), (10, 9, 9), WAX, art={"sides": ["d.d..d..d.", "d....d....", ".....d....", "..d.....d."]})
body.box((-4, 14, -3.5), (8, 13, 7), WAX, art={"front": ["d..d...d", "...d....", "", ".n....n.", "", "", "", "", "", "ssssssss", "ssssssss", ".ss....."], "sides": ["d..d..d", "...d...", "", "", "", "", "", "", "", "sssssss", "sssssss"]})
for x, y, z, high in ((-5, 6, -5.5, 7), (3, 9, -5, 9), (4.5, 5, 1, 6), (-1, 15, 3, 8), (-5, 17, 0, 8)):
    body.box((x, y, z), (2, high, 2), DRIP)
head = body.part("head", at=(0, 27, 0))
head.box((-4, 0, -4), (8, 8, 8), WAX, art={"front": ["d..dd..d", "", ".gggggg.", "gkoggokg", ".gg..gg.", "", "..kkkk..", "...rr..."], "sides": ["d.d..d.d", "", "gggggggg"]})
head.box((-4.5, 6.5, -4.5), (9, 2, 9), DRIP, art={"sides": ["", "w.w..w.ww"]})
head.box((-0.5, 8.5, -0.5), (1, 3, 1), SOOT)
flames = head.part("flames", at=(0, 10, 0))
fire(flames, (0, 0, 0), (5, 6, 5), 2, name="lick_a")
fire(flames, (0, 5, 0), (3, 6, 3), 6, (0, 0, 6), "lick_b")
arm = body.part("right_arm", at=(-5, 24, 0), turn=(-55, 0, 8))
arm.box((-2.5, -9, -1.5), (3, 11, 3), WAX)
arm.box((-3, -12, -2), (4, 3, 4), DRIP)
held = arm.part("held", at=(-1, -12, 0), turn=(55, 0, 0))
held.box((-1, 0, -1), (2, 6, 2), Skin("#d8303a", "plain"))
fire(held, (0, 6, 0), (2, 4, 2), 3, name="lick_c")
arm = body.part("left_arm", at=(5, 24, 0), turn=(-65, 0, -14))
arm.box((-0.5, -9, -1.5), (3, 11, 3), WAX)
arm.box((-1, -12, -2), (4, 3, 4), DRIP)
script = arm.part("script", at=(0, -12, 0), turn=(25, 0, 0))
script.box((-6, -1, -4), (12, 1, 8), BOOK)
script.box((-5.5, 0, -3.5), (11, 1, 7), PAPER, art={"top": [".kkkk.kkkk.", "", ".kkk..kkkk.", "", ".kkkk.kk...", "", ".kk...kkkk."]})

finale_madame_flashpoint = Shape("finale_madame_flashpoint", PALETTE, glow=GLOW)
body = finale_madame_flashpoint.part("body", at=(0, 0, 0))
for i, (wide, y, high) in enumerate(((44, 0, 5), (39, 5, 6), (33, 11, 6), (26, 17, 5), (19, 22, 4))):
    skin = SATIN if i % 2 else STARS
    body.box((-wide / 2, y, -wide / 2), (wide, high, wide), skin, art={"sides": ["g" * wide] + [("." * 4 + "y" + "." * 3) * 6 if y2 == high // 2 else "" for y2 in range(high - 2)] + [("oy" * 30)[:wide]]})
for i in range(8):
    turn = i * 45 + 22
    rocket = body.part(f"rocket_{i}", at=(0, 9, 0), turn=(0, turn, 0))
    tube = rocket.part(f"tube_{i}", at=(0, 0, -20), turn=(-16, 0, 0))
    tube.box((-2.5, -3, -2.5), (5, 13, 5), Skin(("#d8303a", "#f2e6c8", "#3f6fd0", "#e6b33c")[i % 4], "plain"), art={"sides": ["", "wwwww", "", "", "", "wwwww", "", "", "", "wwwww"]})
    tube.box((-1.5, 10, -1.5), (3, 3, 3), GOLD)
    tube.box((-0.5, 13, -0.5), (1, 2, 1), BLAZE, art={"sides": ["Y", "y"]})
chest = body.part("chest", at=(0, 26, 0), turn=(-4, 0, 0))
chest.box((-7, 0, -5), (14, 15, 10), SATIN, art={"front": ["YyYYYYYYYYYYyY", "oyyYYYYYYYYyyo", ".oyyYYYYYYyyo.", "..oyyYYYYyyo..", "g..oyyyyyyo..g", ".g..oyyyyo..g.", "..g..oyyo..g..", "...g..oo..g...", "....gg..gg....", "......gg......", "......gg......"]})
head = chest.part("head", at=(0, 15, 0))
head.box((-2, 0, -2), (4, 3, 4), BLAZE)
head.box((-6, 3, -6), (12, 12, 12), BLAZE, art={"front": ["oooooooooooo", "oyyyyyyyyyyo", "oykkkyykkkyo", "oyyyyyyyyyyo", "yykbkyykbkyy", "yykkkyykkkyy", "yYYYYYYYYYYy", "yYpYYYYYYpYy", "yYYRRRRRRYYy", "yYYYRwwRYYYy", "yYYYYRRYYYYy", ".yYYYYYYYYy."], "sides": licks(12, 12, 2)})
flames = head.part("flames", at=(0, 14, 1))
fire(flames, (0, 0, 0), (14, 9, 13), 1, name="mane")
fire(flames, (-5, 7, 0), (6, 9, 6), 3, (0, 0, 16), "lick_a")
fire(flames, (5, 6, 1), (6, 11, 6), 5, (0, 0, -14), "lick_b")
fire(flames, (0, 8, -1), (7, 14, 7), 2, name="lick_c")
tiara = head.part("tiara", at=(0, 14, -6.5), turn=(-8, 0, 0))
tiara.box((-7, 0, -1), (14, 2, 2), GOLD)
for x in (-6, -1.5, 3):
    tiara.box((x, 2, -1), (3, 4, 2), GOLD, art={"front": [".b.", "bwb", ".b."]})
for side, sign in (("right", -1), ("left", 1)):
    sleeve = chest.part(side + "_arm", at=(sign * 9, 13, 0), turn=(-30, 0, sign * 18))
    sleeve.box((-4, -5, -4), (8, 8, 8), SATIN, art={"sides": ["gggggggg", "", "", "", "", "", "", "gggggggg"]})
    sleeve.box((-2, -17, -2), (4, 12, 4), BLAZE, art={"sides": licks(4, 12, 1)})
    sleeve.box((-2.5, -21, -2.5), (5, 4, 5), BLAZE, art={"sides": ["YYYYY", "yYYYy", "oyYyo", "ooyoo"]})
    if sign < 0:
        fan = sleeve.part("fan", at=(0, -20, 0), turn=(70, 0, 0))
        for n in range(5):
            slat = fan.part(f"slat_{n}", at=(0, 0, 0), turn=(0, 0, (n - 2) * 24))
            slat.box((-1.5, 0, -0.5), (3, 15, 1), STARS if n % 2 else SATIN, art={"front": ["ooo", "yyy", "yYy"], "back": ["ooo", "yyy", "yYy"]})
    else:
        match = sleeve.part("match", at=(0, -20, 0), turn=(80, 0, 0))
        match.box((-0.5, -2, -0.5), (1, 18, 1), Skin("#d9b98a", "wood"))
        match.box((-1.5, 16, -1.5), (3, 3, 3), EMBER)
        fire(match, (0, 18, 0), (4, 7, 4), 4, name="lick_d")
