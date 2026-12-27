"""The Weather Department: a prop cloud on legs, the wind machine, the rainmaker and the storm that runs them."""

from drawing import Skin
from .shape import Shape

CLOUD = Skin("#cdd6e2", "wool", 0.6)
CLOUD_LIGHT = Skin("#eef3fa", "wool", 0.5)
CLOUD_DARK = Skin("#8d9ab0", "wool", 0.7)
STORM = Skin("#4a5270", "wool")
STORM_DARK = Skin("#2f3552", "wool")
STORM_PALE = Skin("#69728f", "wool")
BLACK = Skin("#25262c", "cloth")
BOOT = Skin("#2e211a", "metal", 0.6)
IRON = Skin("#59626d", "metal")
IRON_DARK = Skin("#333a42", "metal")
COPPER = Skin("#c8663c", "metal")
RUBBER = Skin("#26262b", "hide", 0.7)
OILSKIN = Skin("#f2c118", "metal", 0.5)
OILSKIN_DARK = Skin("#c28f0c", "metal", 0.6)
BOOT_GREEN = Skin("#3c6a3a", "metal", 0.6)
FACE = Skin("#d8a07a")
BEARD = Skin("#d8dade", "wool")
WOOD = Skin("#9a7040", "wood")
TIN = Skin("#8fa4b4", "metal")
WATER = Skin("#3c8fd0", "plain")
BOLT = Skin("#ffe14a", "plain")
RED = Skin("#c8382c", "metal", 0.6)

PALETTE = {"k": "#14161e", "w": "#ffffff", "y": "#ffe14a", "Y": "#fffbe0", "b": "#3c8fd0", "B": "#a8dcff", "c": "#7df0ff", "r": "#c8382c",
           "g": "#8d9ab0", "G": "#59626d", "p": "#d86a86", "F": "#8a5a3c", "o": "#c28f0c"}

cloudling = Shape("backlot_cloudling", PALETTE, glow="cY")
for side, sign in (("right", -1), ("left", 1)):
    limb = cloudling.part(side + "_leg", at=(sign * 2.5, 8, 0))
    limb.box((-1, -8, -1), (2, 8, 2), BLACK)
    limb.box((-1.5, -8, -3), (3, 2, 5), BOOT)
body = cloudling.part("body", at=(0, 8, 0))
body.box((-7, 2, -5), (14, 9, 10), CLOUD, art={"front": ["", "", "..kkk....kkk..", "...wkw..wkw...", "...wkw..wkw...", "..............", ".....kkkk.....", "....k....k...."], "bottom": ["gggggggggggggg"] * 10})
body.box((-5, 9, -4), (8, 6, 8), CLOUD_LIGHT)
body.box((1, 10, -3), (6, 4, 7), CLOUD_LIGHT)
body.box((-9, 3, -3), (3, 6, 7), CLOUD_DARK)
body.box((6, 4, -4), (3, 6, 7), CLOUD_DARK)
body.box((-4, 3, 4), (9, 7, 3), CLOUD_DARK)
for index, (x, z, long) in enumerate(((-5, -3, 3), (0, -4, 4), (5, -2, 3), (-2, 2, 4), (4, 3, 3))):
    drop = body.part(f"drop_{index}", at=(x, 2, z))
    drop.box((-0.5, -long - 1, -0.5), (1, long, 1), WATER, art={"sides": ["", "B"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 9, 8, 0), turn=(0, 0, sign * -30))
    arm.box((-1.5, -6, -1.5), (3, 6, 3), CLOUD)
    arm.box((-2, -9, -2), (4, 3, 4), CLOUD_LIGHT)
crank = body.part("key", at=(0, 16, 0))
crank.box((-0.5, -2, -0.5), (1, 4, 1), IRON)
crank.box((-3, 2, -0.5), (6, 1, 1), BOLT)

wind = Shape("backlot_wind_machine", PALETTE, glow="y")
body = wind.part("body", at=(0, 6, 0))
body.box((-9, 0, -8), (18, 4, 17), IRON, art={"sides": ["yykkyykkyykkyykkyy", "kkyykkyykkyykkyykk"]})
body.box((-4, 4, -2), (8, 8, 8), IRON_DARK, art={"front": ["GGGGGGGG", "", ".rr..yy.", ".rr..yy.", "", ".kkkkkk."]})
body.box((-2, 12, 0), (4, 5, 4), IRON)
body.box((-5, 16, 2), (10, 9, 8), RED, art={"back": ["", "", ".kkkkkkkk.", "", ".kkkkkkkk.", "", ".kkkkkkkk."]})
head = body.part("head", at=(0, 21, 0))
for x, y, w, h in ((-12, 10, 24, 2), (-12, -12, 24, 2), (-12, -10, 2, 20), (10, -10, 2, 20)):
    head.box((x, y, -5), (w, h, 6), IRON)
for x in (-6.5, 5.5):
    head.box((x, -10, -5), (1, 20, 1), IRON_DARK)
for y in (-6.5, 5.5):
    head.box((-10, y, -5), (20, 1, 1), IRON_DARK)
fan = head.part("fan", at=(0, 0, -2))
fan.box((-2.5, -2.5, -2.5), (5, 5, 4), COPPER, art={"front": [".....", ".y.y.", ".....", ".kkk.", "....."]})
for turn in (0, 90, 180, 270):
    blade = fan.part(f"blade_{turn}", turn=(0, 0, turn))
    blade.box((-2.5, 2, -1), (6, 8, 1), TIN, art={"front": ["rrrrrr", "rrrrrr"]})
for side, sign in (("right", -1), ("left", 1)):
    streamer = head.part(side + "_ear", at=(sign * 12, 9, -4), turn=(0, sign * 20, 0))
    streamer.box((-0.5, -9, 0), (1, 9, 1), Skin("#e9e9f0", "cloth"), art={"sides": ["r", "r", "", "", "r", "r"]})
for name, z in (("wheel", -6), ("rear_wheels", 7)):
    axle = wind.part(name, at=(0, 4, z))
    axle.box((-10, -0.5, -0.5), (20, 1, 1), IRON)
    for x in (-12, 9):
        axle.box((x, -4, -4), (3, 8, 8), RUBBER, art={"left": ["", "..gggg..", ".g....g.", ".g.GG.g.", ".g.GG.g.", ".g....g.", "..gggg.."], "right": ["", "..gggg..", ".g....g.", ".g.GG.g.", ".g.GG.g.", ".g....g.", "..gggg.."]})

rain = Shape("backlot_rainmaker", PALETTE, glow="cBb")
for side, sign in (("right", -1), ("left", 1)):
    limb = rain.part(side + "_leg", at=(sign * 2.5, 9, 0))
    limb.box((-2, -9, -2), (4, 9, 4), BOOT_GREEN, art={"sides": ["wwww"]})
    limb.box((-2.3, -9, -4), (5, 3, 7), BOOT_GREEN)
body = rain.part("body", at=(0, 9, 0))
body.box((-6, -4, -4), (12, 9, 8), OILSKIN, art={"front": [".....oo.....", "............", ".....kk.....", "", ".....kk.....", ".ooo....ooo.", ".o........o."]})
body.box((-5, 5, -3), (10, 9, 6), OILSKIN, art={"front": ["ooo....ooo", "", "....kk....", "", "....kk....", "", "....kk...."]})
head = body.part("head", at=(0, 14, -0.5))
head.box((-3.5, 0, -3), (7, 7, 7), FACE, art={"front": ["", "", ".k...k.", "", "..ppp.."]})
beard = head.part("jaw", at=(0, 2, -3.2))
beard.box((-3.5, -5, -0.8), (7, 5, 2), BEARD, art={"front": [".wwwww.", "", "", "w.w.w.w"]})
head.box((-5, 5.5, -5), (10, 2, 11), OILSKIN_DARK)
head.box((-4, 7.5, -3.5), (8, 3, 8), OILSKIN_DARK)
head.box((-4, 2, 4), (8, 4, 2), OILSKIN_DARK)
right = body.part("right_arm", at=(-6.5, 12, 0), turn=(-48, -8, 0))
right.box((-1.5, -10, -1.5), (3, 11, 3), OILSKIN, art={"sides": [""] * 8 + ["ooo"]})
right.box((-1.4, -12, -1.4), (3, 2, 3), FACE)
can = right.part("can", at=(1, -13, -1), turn=(48, 0, 0))
can.box((-3.5, -5, -4), (7, 7, 8), TIN, art={"sides": ["GGGGGGGG", "", "bbbbbbbb"], "top": ["", ".kkkkk.", ".kbbbk.", ".kbbbk.", ".kkkkk."]})
can.box((-1, -3, -10), (2, 2, 6), TIN)
can.box((-2, -4, -12), (4, 4, 2), IRON, art={"front": ["kBkB", "BkBk", "kBkB", "BkBk"]})
can.box((-0.5, 2, -2), (1, 2, 5), IRON)
left = body.part("left_arm", at=(6.5, 12, 0), turn=(-10, 0, 12))
left.box((-1.5, -10, -1.5), (3, 11, 3), OILSKIN, art={"sides": [""] * 8 + ["ooo"]})
left.box((-1.4, -12, -1.4), (3, 2, 3), FACE)
pole = left.part("pole", at=(0, -11, -1.5), turn=(10, 0, -12))
pole.box((-0.5, -12, -0.5), (1, 30, 1), WOOD)
pole.box((-2.5, 18, -0.5), (5, 1, 1), COPPER)
for x in (-2.5, -0.5, 1.5):
    pole.box((x, 19, -0.5), (1, 3, 1), COPPER)
halo = body.part("orbit", at=(0, 26, 0))
for index, (x, z) in enumerate(((7, 0), (-7, 2), (0, -8))):
    puff = halo.part(f"puff_{index}", at=(x, index, z))
    puff.box((-2.5, 0, -2), (5, 3, 4), CLOUD_DARK)
    puff.box((-1.5, 2, -1), (3, 2, 3), CLOUD)
    puff.box((-0.5, -4, -0.5), (1, 3, 1), WATER)

head_art = ["", "..kk..............kk..", "..kkkk..........kkkk..", "....kkk........kkk....", "....cccc......cccc....", "....cYYc......cYYc....", ".....cc........cc.....", "", "", "......kkkkkkkkkk......", "....kkkwkwkwkwkkk.....", "....kk..........kk....", "...kk............kk..."]
thunder = Shape("backlot_thunderhead", PALETTE, glow="cYy")
for side, sign in (("right", -1), ("left", 1)):
    limb = thunder.part(side + "_leg", at=(sign * 9, 18, 0))
    limb.box((-2, -18, -2), (4, 18, 4), IRON_DARK, art={"sides": ["GGGG", "", "", "", "", "", "yyyy"]})
    limb.box((-4, -18, -6), (8, 3, 11), IRON, art={"sides": ["yykkyykk"]})
    for z in (-7, 5):
        limb.box((-1.5, -18, z), (3, 2, 2), RUBBER)
body = thunder.part("body", at=(0, 16, 0))
body.box((-8, 0, -5), (16, 6, 11), STORM_DARK)
body.box((-16, 5, -10), (32, 17, 20), STORM, art={"front": ["", "...............yy...............", "..............yy................", ".............yyyyy..............", "...............yy...............", "..............yy................", ".............y.................."]})
body.box((-19, 9, -7), (4, 10, 14), STORM_DARK)
body.box((15, 9, -7), (4, 10, 14), STORM_DARK)
body.box((-12, 3, 8), (24, 15, 4), STORM_DARK)
for index, (x, long) in enumerate(((-12, 7), (-7, 10), (-1, 6), (5, 11), (11, 8))):
    drop = body.part(f"drop_{index}", at=(x, 5, -7 + index % 3 * 6))
    drop.box((-0.5, -long, -0.5), (1, long, 1), WATER, art={"sides": ["", "B", "B"]})
head = body.part("head", at=(0, 22, -2))
head.box((-11, 0, -9), (22, 16, 17), STORM_PALE, art={"front": head_art})
head.box((-13, 9, -10), (10, 4, 6), STORM_DARK)
head.box((3, 9, -10), (10, 4, 6), STORM_DARK)
head.box((-14, 2, -5), (4, 9, 10), STORM)
head.box((10, 2, -5), (4, 9, 10), STORM)
head.box((-8, 15, -6), (10, 4, 11), STORM)
head.box((0, 15, -4), (8, 3, 10), STORM_DARK)
for x, high in ((-8, 6), (0, 4), (8, 6)):
    spike = head.part(f"rod_{x + 8}", at=(x, 16, 1))
    spike.box((-0.5, 0, -0.5), (1, high + 2, 1), COPPER)
    spike.box((-1.5, high + 2, -1.5), (3, 3, 3), Skin("#9fe8ff", "plain"), art={"sides": ["ccc", "cYc", "ccc"], "top": ["ccc", "cYc", "ccc"]})
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 19, 17, 0), turn=(0, 0, sign * -22))
    arm.box((-3, -9, -3.5), (6, 10, 7), STORM_PALE)
    arm.box((-4, -17, -4.5), (8, 8, 9), CLOUD_DARK)
    bolt = arm.part(side + "_bolt", at=(0, -15, -5), turn=(20, 0, sign * 14))
    bolt.box((-1, -3, -1), (3, 9, 2), BOLT, art={"sides": ["yy", "yy"], "front": ["yyy"] * 9})
    bolt.box((-3, -9, -1), (4, 7, 2), BOLT, art={"front": ["yyyy"] * 7})
    bolt.box((-2, -15, -1), (2, 6, 2), BOLT, art={"front": ["yy"] * 6})
for name, sign in (("right_spot", -1), ("left_spot", 1)):
    lamp = body.part(name, at=(sign * 15, 25, 4), turn=(14, sign * -10, 0))
    lamp.box((-3, -3, -5), (6, 6, 7), IRON, art={"front": ["GGGGGG", "GYYYYG", "GYyyYG", "GYyyYG", "GYYYYG", "GGGGGG"]})
    lamp.box((-0.5, -7, -1), (1, 4, 1), IRON)
