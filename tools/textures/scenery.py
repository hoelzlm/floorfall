"""The blocks of the Safe Room fronts and Stairwells, 16 texels a block."""

import json

from PIL import Image

from drawing import ASSETS, mix, random_for, save, shade, solid, sprite

SIZE = 16
WOOD = "#5b4028"
CREAM = "#ffe9b0"
AMBER = "#ffbf4d"
HOUSE = [
    ".....rr.....",
    "....rrrr....",
    "...rrrrrr...",
    "..rrrrrrrr..",
    ".rrrrrrrrrr.",
    "..wwwwwwww..",
    "..wyywwddw..",
    "..wyywwddw..",
    "..wwwwwddw..",
    "..wwwwwddw..",
]
HOUSE_COLOURS = {"r": "#d8452e", "w": "#fff4d6", "y": "#ffb52e", "d": "#7a4a24"}


def planks(colour, key, lines=(3, 7, 11, 15)):
    rnd = random_for("scenery", key)
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        tone = rnd.uniform(-0.05, 0.05)
        for x in range(SIZE):
            amount = -0.35 if y in lines else tone + rnd.uniform(-0.06, 0.06)
            image.putpixel((x, y), solid(shade(colour, amount)))
    return image


def frame(image, colour, width=1):
    for i in range(width):
        for at in range(i, SIZE - i):
            for spot, tone in (((at, i), 0.12), ((i, at), 0.05), ((at, SIZE - 1 - i), -0.3), ((SIZE - 1 - i, at), -0.2)):
                image.putpixel(spot, solid(shade(colour, tone)))
    return image


def signal(is_open):
    image = Image.new("RGBA", (SIZE, SIZE), solid("#23262d"))
    glass = "#4dff8a" if is_open else "#e02a22"
    for y in range(2, 14):
        for x in range(2, 14):
            far = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            image.putpixel((x, y), solid(mix("#f4ffe8" if is_open else "#ff9a7a", glass, min(1, far / 4.5)) if far < 6 else shade("#23262d", -0.2)))
    if is_open:
        chevrons = [(4 + i, 5 + i) for i in range(4)] + [(11 - i, 5 + i) for i in range(4)]
        marks = chevrons + [(x, y + 3) for x, y in chevrons]
    else:
        marks = [(x, y) for x in range(4, 12) for y in (7, 8)]
    for spot in marks:
        image.putpixel(spot, solid("#0c5a2c" if is_open else "#5a0705"))
    return frame(image, "#4a4f5a")


def hearth():
    """The hallway behind the door, two blocks high: wallpaper, a lamp, a rug running away from the one who looks."""
    image = Image.new("RGBA", (SIZE, 2 * SIZE))
    for y in range(2 * SIZE):
        for x in range(SIZE):
            side = min(x, SIZE - 1 - x)
            if y < 4 and side >= y:
                colour = shade("#8a5a30", 0.1 * y / 4)
            elif y >= 24 and side >= (31 - y) * 0.7:
                colour = "#c23b2c" if side > 3 + (31 - y) * 0.35 else "#a9713a"
            elif side < 4:
                colour = shade("#e8b765", -0.22 + side * 0.05 + (0.06 if y % 4 == 0 else 0))
            else:
                colour = shade("#ffdf94", 0.25 - abs(y - 10) * 0.015)
            image.putpixel((x, y), solid(colour))
    for y, row in enumerate(["..kk..", "..kk..", ".kyyk.", ".ywwy.", "ywwwwy", ".yyyy."]):
        for x, key in enumerate(row):
            if key != ".":
                image.putpixel((5 + x, y + 2), solid({"k": "#4a2f18", "y": "#ffc94a", "w": "#fffbe6"}[key]))
    for x in range(5, 11):
        for y in range(12, 23):
            edge = x in (5, 10) or y == 12
            image.putpixel((x, y), solid("#6b4322" if edge else shade("#ff9f3c", 0.35 - abs(y - 17) * 0.05)))
    for spot in ((9, 17), (9, 18)):
        image.putpixel(spot, solid("#5a3417"))
    return image


def window():
    rnd = random_for("scenery", "window")
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            near = ((x - 7.5) ** 2 + (y - 9) ** 2) ** 0.5 / 10
            image.putpixel((x, y), solid(mix("#fff6cf", AMBER, min(1, near + rnd.uniform(0, 0.1)))))
    for y in range(2, 14):
        for x in (2, 3, 12, 13):
            if (x in (2, 13)) or y < 9:
                image.putpixel((x, y), solid(shade("#c9402c", -0.12 if y % 3 == 0 else 0.05)))
    for at in range(SIZE):
        image.putpixel((at, 7), solid(WOOD))
        image.putpixel((7, at), solid(WOOD))
        image.putpixel((8, at), solid(shade(WOOD, -0.2)))
    return frame(image, WOOD, 2)


def emblem():
    image = frame(planks("#3f6b4a", "emblem", ()), "#d9b25a")
    image.alpha_composite(sprite(HOUSE, HOUSE_COLOURS), (2, 3))
    return image


def sign():
    image = frame(planks("#7a5230", "sign"), "#4b3019")
    image.alpha_composite(sprite(HOUSE, HOUSE_COLOURS), (2, 3))
    return image


def awning():
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            fold = x % 4
            colour = "#d63a2c" if (x // 4) % 2 == 0 else "#fff3dc"
            image.putpixel((x, y), solid(shade(colour, (0.08, 0, -0.03, -0.12)[fold] - y * 0.008)))
    return image


def valance():
    image = awning()
    for x in range(SIZE):
        for y in range(4 if x % 4 in (1, 2) else 3, SIZE):
            image.putpixel((x, y), (0, 0, 0, 0))
    return image


def doormat():
    rnd = random_for("scenery", "doormat")
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            edge = x in (0, 15) or y in (2, 13)
            colour = "#6e4423" if edge else "#c08a4a"
            inside = 2 <= y <= 13
            image.putpixel((x, y), solid(shade(colour, rnd.uniform(-0.12, 0.08))) if inside else (0, 0, 0, 0))
    heart = [".rr.rr.", "rrrrrrr", "rrrrrrr", ".rrrrr.", "..rrr..", "...r..."]
    image.alpha_composite(sprite(heart, {"r": "#a32a20"}), (4, 5))
    return image


def write(kind, name, content):
    path = ASSETS / kind / (name + ".json")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent=2) + "\n")


def element(start, end, texture, faces, **more):
    return {"from": start, "to": end, **more, "faces": {side: {"texture": texture, "uv": uv} for side, uv in faces.items()}}


def facing(model):
    turns = {"south": 0, "west": 90, "north": 180, "east": 270}
    return {"variants": {f"facing={side}": {"model": model, **({"y": turn} if turn else {})} for side, turn in turns.items()}}


def cube(name, texture=None):
    write("models/block", name, {"parent": "minecraft:block/cube_all", "textures": {"all": f"crawlmode:block/{texture or name}"}})


def models():
    for state in ("closed", "open"):
        cube(f"signal_lamp_{state}")
    write("blockstates", "signal_lamp", {"variants": {f"open={value}": {"model": f"crawlmode:block/signal_lamp_{state}"}
                                                      for value, state in (("false", "closed"), ("true", "open"))}})
    for half in ("lower", "upper"):
        cube(f"hearth_{half}")
    write("blockstates", "hearth", {"variants": {f"half={half}": {"model": f"crawlmode:block/hearth_{half}"} for half in ("lower", "upper")}})
    cube("lit_window")
    write("blockstates", "lit_window", {"variants": {"": {"model": "crawlmode:block/lit_window"}}})
    write("models/block", "house_emblem", {"parent": "minecraft:block/cube", "textures": {
        "particle": "crawlmode:block/house_emblem", "south": "crawlmode:block/house_emblem",
        **{side: "minecraft:block/stripped_dark_oak_log" for side in ("up", "down", "north", "east", "west")}}})
    write("blockstates", "house_emblem", facing("crawlmode:block/house_emblem"))
    whole = [0, 0, 16, 16]
    slope = {"origin": [8, 8, 0], "axis": "x", "angle": 22.5}
    write("models/block", "awning", {"ambientocclusion": False, "textures": {
        "particle": "crawlmode:block/awning", "cloth": "crawlmode:block/awning", "hem": "crawlmode:block/valance"}, "elements": [
        element([0, 8, 0], [16, 9, 16], "#cloth", {"up": whole, "down": whole, "east": [0, 0, 16, 1], "west": [0, 0, 16, 1]}, rotation=slope),
        element([0, -2.5, 14.9], [16, 2.5, 14.9], "#hem", {"south": [0, 0, 16, 5], "north": [0, 0, 16, 5]})]})
    write("blockstates", "awning", facing("crawlmode:block/awning"))
    write("models/block", "house_sign", {"ambientocclusion": False, "textures": {
        "particle": "crawlmode:block/house_sign", "board": "crawlmode:block/house_sign", "iron": "minecraft:block/anvil"}, "elements": [
        element([7, 1, 1], [9, 13, 13], "#board", {"east": whole, "west": whole, "north": [0, 0, 2, 16], "south": [0, 0, 2, 16], "up": [0, 0, 2, 12], "down": [0, 14, 2, 16]}),
        element([7.5, 14, 0], [8.5, 15, 14], "#iron", {side: [0, 0, 14, 1] for side in ("east", "west", "up", "down", "south")}),
        *[element([7.5, 13, z], [8.5, 14, z + 1], "#iron", {side: [0, 0, 1, 1] for side in ("east", "west", "north", "south")}) for z in (3, 10)]]})
    write("blockstates", "house_sign", facing("crawlmode:block/house_sign"))
    write("models/block", "doormat", {"textures": {"particle": "crawlmode:block/doormat", "mat": "crawlmode:block/doormat"}, "elements": [
        element([0, 0, 2], [16, 1, 14], "#mat", {"up": [0, 2, 16, 14], "north": [0, 2, 16, 3], "south": [0, 13, 16, 14], "east": [0, 2, 12, 3], "west": [0, 2, 12, 3]})]})
    write("blockstates", "doormat", facing("crawlmode:block/doormat"))


def build():
    save(signal(False), "block/signal_lamp_closed")
    save(signal(True), "block/signal_lamp_open")
    hall = hearth()
    save(hall.crop((0, 0, SIZE, SIZE)), "block/hearth_upper")
    save(hall.crop((0, SIZE, SIZE, 2 * SIZE)), "block/hearth_lower")
    for draw, name in ((window, "lit_window"), (emblem, "house_emblem"), (sign, "house_sign"), (awning, "awning"), (valance, "valance"), (doormat, "doormat")):
        save(draw(), "block/" + name)
    models()
