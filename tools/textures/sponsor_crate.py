"""The sponsor crate: a wooden crate on a parachute. Ribbon, bow and canopy are a shape of their own in greys, because the
client tints them in the colour of the sponsor."""

from creatures.shape import Shape
from drawing import Skin

WOOD = Skin("#a8763f", "wood")
DARK_WOOD = Skin("#6f4a26", "wood")
IRON = Skin("#5a5e69", "metal")
ROPE = Skin("#d9c79c", "cloth")
RIBBON = Skin("#e6e6e6", "cloth", 0.8)
SILK = Skin("#f0f0f0", "plain")
PALETTE = {"d": "#5b3b1d", "k": "#3a2614", "n": "#c9ccd4", "g": "#a9a9a9", "s": "#8a8a8a", "w": "#ffffff"}

PLANKS = ["k" * 14, "." * 14, "." * 14, "d" * 14, "." * 14, "." * 14, "d" * 14, "." * 14, "." * 14, "k" * 14]


def stripes(size, dark):
    return ["".join("g" if ((x // 4) + (z // 4)) % 2 == dark else "." for x in range(size)) for z in range(size)]


def base():
    shape = Shape("sponsor_crate", PALETTE)
    crate = shape.part("crate")
    crate.box((-7, 0, -7), (14, 10, 14), WOOD, art={"sides": PLANKS})
    crate.box((-7.5, 10, -7.5), (15, 3, 15), DARK_WOOD, art={"sides": ["", "." * 7 + "n" + "." * 7, ""]})
    for x in (-7.5, 5.5):
        for z in (-7.5, 5.5):
            crate.box((x, 0, z), (2, 10, 2), IRON)
    canopy = shape.part("canopy")
    for x, side in ((-7, 1), (7, -1)):
        for z, end in ((-7, 1), (7, -1)):
            cord = canopy.part(f"cord_{x}_{z}", at=(x, 12, z), turn=(-end * 9, 0, -side * 9))
            cord.box((-0.5, 0, -0.5), (1, 21, 1), ROPE)
    return shape


def trim():
    shape = Shape("sponsor_crate_trim", PALETTE)
    crate = shape.part("crate")
    crate.box((-2, 0, -7), (4, 13, 14), RIBBON, art={"sides": ["g..g"] * 13, "top": ["g..g"] * 14}, inflate=0.8)
    crate.box((-7, 0, -2), (14, 13, 4), RIBBON, inflate=0.75)
    for name, x, lean in (("right_loop", -1, 24), ("left_loop", 1, -24)):
        loop = crate.part(name, at=(x, 14, 0), turn=(0, 0, lean))
        loop.box((-5 if x < 0 else 0, 0, -1.5), (5, 3, 3), RIBBON, art={"front": ["", ".sss.", ""], "back": ["", ".sss.", ""]})
    crate.box((-1.5, 13.5, -2), (3, 3, 4), SILK)
    canopy = shape.part("canopy")
    canopy.box((-12, 32, -12), (24, 3, 24), SILK, art={"sides": ["....gggg" * 3] * 3, "top": stripes(24, 1), "bottom": ["s" * 24] * 24})
    canopy.box((-9, 35, -9), (18, 2, 18), SILK, art={"sides": ["..gggg...gggg....."] * 2, "top": stripes(18, 1)})
    canopy.box((-5, 37, -5), (10, 1, 10), SILK, art={"top": stripes(10, 1)})
    return shape


SHAPES = (base(), trim())


def build():
    for shape in SHAPES:
        shape.write()
