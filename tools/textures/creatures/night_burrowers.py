"""The Undertrack: what dug its way into the tunnels and never needed eyes. Velvet fur, pink claws, chalky scars."""

from drawing import Skin
from .shape import Shape

VELVET = Skin("#4a4048", "wool")
DUSK = Skin("#352d36", "wool")
PALE = Skin("#cbb5a8", "hide", 0.8)
PINK = Skin("#d98a86", "hide")
CLAW = Skin("#e9dcc0", "plain")
SHELL = Skin("#6a5d58", "marble")
RUST = Skin("#8d4f30", "metal")
MUSHROOM = Skin("#5ad0c0", "plain")
TIMBER = Skin("#5b4330", "wood")

PALETTE = {"k": "#171216", "K": "#2a2229", "p": "#f0b0a8", "P": "#a95c5c", "w": "#fff3dc", "e": "#6ff0dc", "E": "#e2fffa", "b": "#8c7f76",
           "r": "#c76b3a", "s": "#e8ddcc", "n": "#3a2a1e"}


def snout(part, z, wide, rays):
    """A star of feelers around the nose: what they have for a face."""
    nose = part.part("nose", at=(0, 0, z))
    nose.box((-1.5, -1.5, -2), (3, 3, 3), PINK, art={"front": ["PpP", "pkp", "PpP"]})
    for n in range(rays):
        ray = nose.part(f"feeler_{n}", at=(0, 0, -1.5), turn=(0, 0, 360 / rays * n))
        tip = ray.part(f"feeler_tip_{n}", at=(0, 1, 0), turn=(-34, 0, 0))
        tip.box((-0.75, 0, -0.5), (2, wide, 1), PINK, art={"front": ["pp"] * wide})


def claw(part, side, sign, size):
    """A digging hand: broad, pink, with claws as long as the palm."""
    part.box((-size / 2, -size, -1), (size, size, 3), PINK)
    for n in range(size // 2):
        part.box((-size / 2 + 2 * n + 0.25, -size - size // 2 - 1, -0.5), (1, size // 2 + 1, 2), CLAW)


night_ballast_mole = Shape("night_ballast_mole", PALETTE)
body = night_ballast_mole.part("body", at=(0, 7, 0), turn=(-8, 0, 0))
body.box((-6, -5, -6), (12, 11, 14), VELVET, art={"sides": [""] * 9 + ["K.K..K.K..K.K.", "KKKKKKKKKKKKKK"]})
body.box((-5, -4, -9), (10, 9, 4), VELVET)
for n, (x, y, z, s) in enumerate(((-4, 5, -2, 3), (1, 5, 2, 4), (-3, 5, 4, 3), (3, 4, -4, 3))):
    body.box((x, y, z), (s, 2, s), SHELL)
head = body.part("head", at=(0, 1, -8), turn=(8, 0, 0))
head.box((-4, -3, -5), (8, 7, 6), VELVET, art={"front": ["", ".s....s.", "..s..s..", "", "PPPPPPPP", ".w.ww.w."]})
snout(head, -5.5, 3, 9)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 6, 0, -5), turn=(-52, sign * -24, sign * 24))
    arm.box((-2, -4, -2), (4, 5, 4), DUSK)
    hand = arm.part(side + "_hand", at=(0, -4, 0), turn=(0, sign * -20, 0))
    claw(hand, side, sign, 6)
    leg = night_ballast_mole.part(side + "_hind_leg", at=(sign * 4, 4, 6))
    leg.box((-1.5, -4, -2), (3, 5, 4), DUSK)
    leg.box((-1.5, -4, -4), (3, 1, 3), PINK)
tail = body.part("tail", at=(0, -1, 8), turn=(70, 0, 0))
tail.box((-1, -5, -1), (2, 6, 2), PINK)

night_sleeper_crusher = Shape("night_sleeper_crusher", PALETTE)
body = night_sleeper_crusher.part("body", at=(0, 16, 0), turn=(24, 0, 0))
body.box((-11, -4, -7), (22, 19, 14), DUSK, art={"sides": [""] * 15 + ["K.K..K.K.K..K.K.K..K.K", "KKKKKKKKKKKKKKKKKKKKKK"]})
for n, y in enumerate((0, 5, 10)):
    body.box((-9 + n, y, 5), (18 - 2 * n, 4, 5), SHELL, art={"back": ["", "", "b" * (18 - 2 * n)]})
for n, (x, y, turn) in enumerate(((-5, 13, 14), (3, 14, -10))):
    plank = body.part(f"sleeper_{n}", at=(x, y, 6), turn=(-20, 0, turn))
    plank.box((-2, -10, 0), (4, 22, 3), TIMBER, art={"back": ["", "rr.", "rr.", ""] + [""] * 13 + ["rr.", "rr."]})
head = body.part("head", at=(0, 8, -7), turn=(-20, 0, 0))
head.box((-6, -6, -7), (12, 12, 8), DUSK, art={"front": ["", "..s......s..", "...s....s...", "", "", "", "", "PPPPPPPPPPPP", "wkwwkkwwkkww", "kkkkkkkkkkkk"]})
jaw = head.part("jaw", at=(0, -5, -2), turn=(14, 0, 0))
jaw.box((-5.5, -3, -6), (11, 3, 7), PALE, art={"top": ["wkwkwkwkwkw"], "front": ["w.ww.w.ww.w"]})
snout(head, -7.5, 5, 11)
for side, sign in (("right", -1), ("left", 1)):
    arm = body.part(side + "_arm", at=(sign * 11, 9, -3), turn=(-44, 0, sign * 8))
    arm.box((-4, -13, -4), (8, 15, 8), DUSK, art={"sides": [""] * 12 + ["K.K.K.K.", "KKKKKKKK"]})
    hand = arm.part(side + "_hand", at=(0, -12, 0), turn=(-10, sign * -16, 0))
    claw(hand, side, sign, 10)
    leg = night_sleeper_crusher.part(side + "_leg", at=(sign * 6, 11, 4))
    leg.box((-3.5, -11, -3.5), (7, 12, 7), DUSK)
    leg.box((-3.5, -11, -6.5), (7, 3, 4), PINK)
tail = body.part("tail", at=(0, -2, 7), turn=(40, 0, 0))
tail.box((-1.5, -9, -1.5), (3, 10, 3), PINK)

night_echo_matron = Shape("night_echo_matron", PALETTE, glow="eE")
body = night_echo_matron.part("body", at=(0, 12, 0), turn=(8, 0, 0))
body.box((-5, 0, -3), (10, 14, 7), VELVET, art={"front": ["ss......ss", ".s.ssss.s.", "..ssssss..", "..ssssss..", "..ssssss..", "...ssss..."]})
gown = body.part("shawl", at=(0, 1, 0))
gown.box((-7, -13, -5), (14, 13, 10), DUSK, art={"sides": [""] * 10 + ["s..s..s..s..s.", ".ss.ss.ss.ss.s", "s.s.s.s.s.s.s."]})
for x, y, z, high in ((-5, 14, 1, 5), (-3, 15, 3, 7), (4, 14, 2, 6), (1, 15, 4, 4)):
    body.box((x, y - 1, z), (1, high, 1), PALE)
    body.box((x - 1.5, y + high - 2, z - 1.5), (4, 2, 4), MUSHROOM, art={"sides": ["eEee", "e..e"], "top": ["eEe.", "EeeE", ".eEe"]})
head = body.part("head", at=(0, 14, -2), turn=(-4, 0, 0))
head.box((-3.5, 0, -4), (7, 7, 7), PALE, art={"front": ["", ".P...P.", "..P.P..", "", "", "Pw.w.wP", "PPPPPPP"]})
snout(head.part("face", at=(0, 3, 0)), -4.5, 3, 9)
for side, sign in (("right", -1), ("left", 1)):
    ear = head.part(side + "_ear", at=(sign * 3.5, 5, 0), turn=(-12, sign * -24, sign * 16))
    ear.box((0 if sign > 0 else -12, -3, 0), (12, 14, 1), PINK, art={"front": ["..KKKKKKKK..", ".KppppppppK.", "KpPppppppPpK"] + ["KppPppppPppK"] * 7 + [".KpppPPpppK.", "..KppppppK..", "...KKKKKK..."],
                                                                 "back": ["KKKKKKKKKKKK"] * 14})
    arm = body.part(side + "_arm", at=(sign * 6, 12, 0), turn=(-58, 0, sign * 6))
    arm.box((-1.5, -9, -1.5), (3, 10, 3), VELVET)
    hand = arm.part(side + "_hand", at=(0, -9, 0))
    claw(hand, side, sign, 4)
rattle = body.part("rattle", at=(-7, 4, -11), turn=(14, 0, 0))
rattle.box((-0.5, -14, -0.5), (1, 30, 1), TIMBER)
rattle.box((-2.5, 14, -2.5), (5, 5, 5), MUSHROOM, art={"sides": ["eEeEe", "E...E", "e.E.e", "E...E", "eEeEe"]})
for n in range(4):
    chime = rattle.part(f"chime_{n}", at=(0, 13, 0), turn=(0, 90 * n + 45, 0))
    chime.box((-0.5, -5, 2), (1, 5, 1), CLAW)
