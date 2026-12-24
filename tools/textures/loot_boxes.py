"""The six Loot Boxes, from a crooked crate to a slot machine. Each is one Shape with a base and a lid: the client opens it as
an entity, and the same boxes and the same picture make the model in the hand. In a slot a drawn 16x16 picture stands for it,
because no tilted box is readable that small."""

import json

from creatures.shape import Shape
from drawing import ASSETS, Skin, save, sprite

ITEM_CENTRE = 8
FULL_UV = 16
GLOW = 15
FACES = {"front": "north", "back": "south", "left": "west", "right": "east", "top": "up", "bottom": "down"}
IN_A_FRAME = 14
MOST_IN_A_FRAME = 0.72
HAND = 0.28


class LootBox(Shape):
    """A Shape whose parts are turned at most once on the way to the root, which an item model can follow."""

    def item_model(self):
        texture, _ = self.paint()
        elements = [self.element(box, texture.size, *self.standing(part)) for part in self.walk() for box in part.boxes]
        name = f"crawlmode:item/{self.name}"
        return {"gui_light": "side", "textures": {"box": name + "_box", "particle": name + "_box"}, "display": self.display(),
                "elements": elements}

    def display(self):
        """How it is held and shown. In a frame or on a shelf the tall ones are made smaller, and all are centred."""
        height = max(at[1] + box.corner[1] + box.size[1] for part in self.walk() for box in part.boxes for at in [self.standing(part)[0]])
        size = round(min(MOST_IN_A_FRAME, IN_A_FRAME / height), 3)
        middle = round((ITEM_CENTRE - height / 2) * size, 3)
        flat = {"translation": [0, middle, -2], "scale": [size, size, size]}
        hand = {"translation": [0, 2.2, 0], "scale": [HAND] * 3}
        return {
            "gui": {"rotation": [20, 205, 0], "translation": [0, middle, 0], "scale": [size, size, size]},
            "ground": {"translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]},
            "fixed": flat,
            "on_shelf": {"rotation": [0, 180, 0], "translation": [0, middle, 0], "scale": [size, size, size]},
            "head": {"translation": [0, 14, 0]},
            "thirdperson_righthand": {"rotation": [75, 20, 0], "translation": [0, 3, 1], "scale": [0.42, 0.42, 0.42]},
            "thirdperson_lefthand": {"rotation": [75, -20, 0], "translation": [0, 3, 1], "scale": [0.42, 0.42, 0.42]},
            "firstperson_righthand": {"rotation": [0, 160, 0], **hand},
            "firstperson_lefthand": {"rotation": [0, 200, 0], **hand},
        }

    @staticmethod
    def standing(part):
        """Where the pivot of a part is, and its turn about a point if it or a part above has one."""
        chain = []
        while part.parent is not None:
            chain.append(part)
            part = part.parent
        at, turn = (0, 0, 0), None
        for link in reversed(chain):
            at = tuple(a + b for a, b in zip(at, link.at))
            if any(link.turn):
                if turn:
                    raise ValueError("a turned part in a turned part")
                turn = (at, link.turn)
        return at, turn

    def element(self, box, sheet, at, turn):
        low = [a + c - box.inflate for a, c in zip(at, box.corner)]
        high = [a + c + s + box.inflate for a, c, s in zip(at, box.corner, box.size)]
        element = {"from": [ITEM_CENTRE - high[0], low[1], ITEM_CENTRE + low[2]],
                   "to": [ITEM_CENTRE - low[0], high[1], ITEM_CENTRE + high[2]], "faces": {}}
        for side, face in FACES.items():
            left, top, width, height = box.face_rect(side)
            uv = [left / sheet[0], top / sheet[1], (left + width) / sheet[0], (top + height) / sheet[1]]
            if side in ("top", "bottom"):
                uv[0], uv[2] = uv[2], uv[0]
            if side == "top":
                uv[1], uv[3] = uv[3], uv[1]
            element["faces"][face] = {"uv": [round(part * FULL_UV, 4) for part in uv], "texture": "#box"}
        if box.skin.glows:
            element["light_emission"] = GLOW
        if turn:
            (x, y, z), (a, b, c) = turn
            element["rotation"] = {"origin": [ITEM_CENTRE - x, y, ITEM_CENTRE + z], "x": -a, "y": -b, "z": c}
        return element

    def write(self):
        texture, _ = self.paint()
        save(texture, f"item/{self.name}_box")
        write_json("creature", self.name, self.document(texture.size))
        write_json("models/item", self.name + "_box", self.item_model())
        write_json("models/item", self.name, {"parent": "minecraft:item/generated", "textures": {"layer0": f"crawlmode:item/{self.name}"}})
        write_json("items", self.name, {"model": {
            "type": "minecraft:select", "property": "minecraft:display_context",
            "cases": [{"when": "gui", "model": {"type": "minecraft:model", "model": f"crawlmode:item/{self.name}"}}],
            "fallback": {"type": "minecraft:model", "model": f"crawlmode:item/{self.name}_box"}}})
        image = sprite(SPRITES[self.name].strip("\n").split("\n"), self.palette)
        assert image.size == (16, 16), self.name
        save(image, f"item/{self.name}")


def write_json(folder, name, document):
    path = ASSETS / folder / (name + ".json")
    path.parent.mkdir(parents=True, exist_ok=True)
    text = json.dumps(document).replace('{"name"', '\n  {"name"').replace('{"from"', '\n  {"from"')
    path.write_text(text + "\n")


class Stuff(Skin):
    """A material that may shine by itself."""

    def __init__(self, base, kind="hide", contrast=1.0, glows=False):
        super().__init__(base, kind, contrast)
        self.glows = glows

    def _lacquer(self, x, y, w, h):
        if x == 0 or y == 0:
            return 0.30
        if x == w - 1 or y == h - 1:
            return -0.38
        return 0.24 if x + y in (3, 4) else 0

    def _gem(self, x, y, w, h):
        facet = (x * 2 // max(1, w)) + (y * 2 // max(1, h))
        return (0.45, 0.05, -0.22)[facet] + (0.3 if x == y else 0)

    def _velvet(self, x, y, w, h):
        return (self.grain[y][x] - 0.5) * 0.16 - (0.2 if y == h - 1 else 0) + (0.12 if (x + y) % 6 == 0 else 0)


def stamp(rows, x=0, y=0):
    """Art moved right by x and down by y."""
    return [""] * y + ["." * x + row for row in rows]


def copper():
    """A crooked crate: planks, copper straps, one patch and a question mark on a scrap of paper."""
    box = LootBox("copper_loot_box", {"k": "#2a170f", "d": "#4e2f1c", "w": "#7d5230", "W": "#a06f42", "c": "#e07b3c", "C": "#ffab6b",
                                      "o": "#a84e22", "p": "#f0e0b8", "P": "#cdb588", "q": "#b8322a", "n": "#c9ccd4", "g": "#5fae93"})
    wood, dark = Stuff("#7d5230", "wood"), Stuff("#5e3b22", "wood")
    strap = Stuff("#dd7638", "metal")
    base = box.part("base")
    base.box((-7, 0, -6), (14, 8, 12), wood, art={"sides": ["", "", "k" * 14, "", "", "k" * 14]})
    for x in (-7.5, 4.5):
        for z in (-6.5, 3.5):
            base.box((x, 0, z), (3, 8, 3), strap, art={"front": ["", ".n", "", "", "", "", ".n"], "left": ["", ".n", "", "g", "gg", "", ".n"]})
    base.box((-3.5, 0.5, -6.8), (7, 7, 1), Stuff("#f0e0b8", "plain"),
             art={"front": ["..qqq..", ".q..qq.", "....qq.", "...qq..", "...q...", ".......", "P..q..P"]})
    lid = box.part("lid", at=(0, 8, 6), turn=(0, 0, 5))
    lid.box((-7.5, 0, -12.5), (15, 3, 13), dark, art={"top": ["", "", "k" * 15, "", "", "", "k" * 15, "", "", "", "k" * 15]})
    lid.box((-8, 0, -13), (3, 3, 14), strap, inflate=0.1, art={"top": ["", ".n", "", "", "g", "gg", "g"], "front": ["", ".n"]})
    lid.box((5, 0, -13), (3, 3, 14), strap, inflate=0.1, art={"top": ["", ".n"], "front": ["", ".n"]})
    lid.box((-3, 2.6, -8), (7, 1, 3), wood, art={"top": ["n.....n"]})
    return box


def silver():
    """A tall gift box with a blue ribbon and a bow like two ears."""
    box = LootBox("silver_loot_box", {"k": "#1c2234", "a": "#ffffff", "s": "#cfd8e6", "S": "#a5b1c6", "d": "#717d98", "b": "#2f6bff",
                                      "B": "#7fb0ff", "n": "#1b3fae", "y": "#ffffff"})
    metal, rim = Stuff("#bfcadb", "lacquer", 0.9), Stuff("#d5deea", "lacquer")
    ribbon, knot = Stuff("#2f6bff", "cloth", 0.9), Stuff("#5c93ff", "lacquer")
    mark = [".aaa.", "aa.aa", "...aa", "..aa.", "..aa.", ".....", "..aa."]
    base = box.part("base")
    base.box((-5.5, 0, -5.5), (11, 11, 11), metal)
    base.box((-1.5, 0, -5.5), (3, 11, 11), ribbon, inflate=0.3)
    base.box((-5.5, 0, -1.5), (11, 11, 3), ribbon, inflate=0.25)
    base.box((-3.5, 1, -6.5), (7, 9, 1), Stuff("#1b3fae", "lacquer", 0.7), art={"front": stamp(mark, 1, 1)})
    lid = box.part("lid", at=(0, 11, 6))
    lid.box((-6.5, 0, -12.5), (13, 3, 13), rim)
    lid.box((-1.5, 0, -12.5), (3, 3, 13), ribbon, inflate=0.3)
    lid.box((-6.5, 0, -7.5), (13, 3, 3), ribbon, inflate=0.25)
    for name, x, lean in (("right_ear", -1, 32), ("left_ear", 1, -32)):
        ear = lid.part(name, at=(x, 3, -6), turn=(0, 0, lean))
        ear.box((-6 if x < 0 else 0, 0, -1.5), (6, 4, 3), ribbon,
                art={"front": ["BBBBBB", "B.nn.B", "B.nn.B", "BBBBBB"], "back": ["BBBBBB", "B.nn.B", "B.nn.B", "BBBBBB"]})
    lid.box((-1.5, 2.5, -8), (3, 3, 4), knot)
    return box


def gold():
    """A fat treasure chest with a rounded lid, a star for a lock and coins that do not fit."""
    box = LootBox("gold_loot_box", {"k": "#3a1d08", "y": "#ffd23f", "Y": "#fff3a6", "o": "#e39a1c", "O": "#a8620f", "r": "#b3202e", "R": "#e0434a",
                                    "D": "#74101f", "w": "#fffbe0"})
    red, trim = Stuff("#b3202e", "lacquer", 0.8), Stuff("#f2b62c", "metal", 0.9)
    base = box.part("base")
    base.box((-7, 1, -5), (14, 7, 10), red)
    for x in (-7.5, 4.5):
        base.box((x, 0, -5.5), (3, 8, 11), trim, inflate=0.05)
    base.box((-7, 1, -5), (14, 2, 10), trim, inflate=0.3)
    base.box((-5.5, 7.4, -4), (11, 1, 8), Stuff("#ffd23f", "gem"), art={"top": ["YyoYyyoYyyo", "yoYyoYyyoYy"] * 4})
    lid = box.part("lid", at=(0, 8, 5))
    lid.box((-7, 0, -10), (14, 3, 10), red)
    lid.box((-7, 3, -9), (14, 2, 8), red)
    lid.box((-7, 5, -7), (14, 1, 4), red)
    lid.box((-7, 0, -10), (14, 1, 10), trim, inflate=0.35)
    for x in (-7.5, 4.5):
        lid.box((x, 0, -10.5), (3, 3, 11), trim, inflate=0.1)
        lid.box((x, 3, -9.5), (3, 2, 9), trim, inflate=0.1)
        lid.box((x, 5, -7.5), (3, 1, 5), trim, inflate=0.1)
    star = [".........", "....Y....", "...YYy...", ".YYYyyyo.", "..yykyy..", "...yky...", "..yyoyy..", "..y...o..", "........."]
    lid.box((-4.5, -5, -11.5), (9, 9, 1), Stuff("#74101f", "lacquer", 0.8), art={"front": star})
    return box


def radiant():
    """A crystal in front of a burst of rays."""
    box = LootBox("radiant_loot_box", {"k": "#0d3a52", "a": "#ffffff", "c": "#7deeff", "C": "#c9fbff", "d": "#2fb4dc", "D": "#1a7ba6",
                                       "y": "#fff2a8", "o": "#ffc23a", "A": "#b9d6ea"})
    crystal, bright = Stuff("#4fd6f5", "gem"), Stuff("#a5f6ff", "gem", glows=True)
    ray, short = Stuff("#fff0a0", "plain", glows=True), Stuff("#ffffff", "plain", glows=True)
    white = Stuff("#eef6ff", "metal", 0.8)
    mark = [".aaaa.", "aa..aa", "....aa", "...aa.", "..aa..", "......", "..aa.."]
    base = box.part("base")
    base.box((-5, 0, -4), (10, 2, 8), white)
    base.box((-6.5, 2, -5.5), (13, 7, 11), crystal, art={"front": stamp(mark, 3)})
    for x in (-7, 5):
        base.box((x, 1, -6), (2, 4, 12), white)
    for step in range(9):
        burst = base.part(f"ray_{step}", at=(0, 7, 3), turn=(0, 0, -22.5 * step))
        if step % 2:
            burst.box((4, -0.5, -0.5), (7, 1, 1), short)
        else:
            burst.box((4, -1, -0.6), (9, 2, 1), ray, art={"sides": ["......ooo"] * 2})
    lid = box.part("lid", at=(0, 9, 5))
    lid.box((-6.5, 0, -10.5), (13, 2, 11), crystal)
    lid.box((-4.5, 2, -8.5), (9, 2, 7), crystal)
    lid.box((-2.5, 4, -6.5), (5, 2, 3), bright)
    return box


def midnight():
    """A horned black coffer with teeth, two lit eyes and a bow tie: the Host's own cousin."""
    box = LootBox("midnight_loot_box", {"k": "#0c0614", "v": "#3b1a58", "V": "#6a35a0", "p": "#b04dff", "P": "#e3b3ff", "t": "#fff6e0",
                                        "T": "#cdb9a0", "r": "#ff2d55", "R": "#a3122f", "e": "#ff5cf0", "E": "#ffe0ff", "h": "#e8dcc8"})
    velvet, trim = Stuff("#2c1440", "velvet"), Stuff("#8a3be0", "metal", 0.9)
    horn, tip = Stuff("#d9cbb4", "plain"), Stuff("#5b3a78", "plain")
    base = box.part("base")
    base.box((-7, 1, -6), (14, 7, 12), velvet, art={"front": ["k" * 14, "kkkTkkkTkkkTkk", "k" * 14]})
    base.box((-7, 1, -6), (14, 1, 12), trim, inflate=0.4)
    for x in (-7.5, 5.5):
        for z in (-6.5, 4.5):
            base.box((x, 0, z), (2, 5, 2), trim)
    base.box((-4.5, 1.5, -7.2), (3, 4, 1), Stuff("#ff2d55", "cloth"), art={"front": ["r..", "rr.", "rr.", "r.."]})
    base.box((1.5, 1.5, -7.2), (3, 4, 1), Stuff("#ff2d55", "cloth"), art={"front": ["..r", ".rr", ".rr", "..r"]})
    base.box((-1.5, 2, -7.5), (3, 3, 1), Stuff("#a3122f", "lacquer"))
    lid = box.part("lid", at=(0, 8, 6))
    lid.box((-7.5, 0, -12.5), (15, 6, 13), velvet, art={"front": ["", "", "", "k" * 15, "tttktttktttkttt", "ktkkktkkktkkktk"]})
    lid.box((-7.5, 5, -12.5), (15, 1, 13), trim, inflate=0.3, art={"top": stamp(["k" * 11, *["kvvvvvvvvvk"] * 7, "k" * 11], 2, 2)})
    for x, art in ((-6, ["ee..", "eEee", ".eEe"]), (2, ["..ee", "eeEe", "eEe."])):
        lid.box((x, 1.7, -12.8), (4, 3, 1), Stuff("#0c0614", "plain", glows=True), art={"front": art})
    for name, side in (("right", -1), ("left", 1)):
        low = lid.part(name + "_horn", at=(5.5 * side, 5.5, -7), turn=(0, 0, side * 40))
        low.box((-1.5, 0, -1.5), (3, 4, 3), horn)
        high = lid.part(name + "_tip", at=(8.2 * side, 8, -7), turn=(0, 0, side * -12))
        high.box((-1, 0, -1), (2, 5, 2), horn, art={"sides": ["pp", "pp"], "top": ["pp", "pp"]})
    return box


def jackpot():
    """A slot machine under a marquee: three sevens, a lever, a tray of coins and more bulbs than the wiring allows."""
    box = LootBox("jackpot_loot_box", {"k": "#2b0a26", "m": "#ff2f86", "M": "#ff8fc0", "D": "#9c1257", "y": "#ffd23f", "Y": "#fff3a6",
                                       "o": "#e39a1c", "O": "#8f560e", "a": "#ffffff", "A": "#d8d3e6", "r": "#e3123c", "g": "#4dff88",
                                       "b": "#4db8ff", "v": "#b36bff", "n": "#ff9a3d"})
    pink, trim = Stuff("#ee2478", "lacquer", 0.9), Stuff("#f5b92e", "metal", 0.9)
    bulbs = "mYgYbYvYnYmYgYbYvYnY"
    seven = ("AAA", "rrr", "aar", "ara", "ara", "AAA")
    reels = ["y" * 13, *(f"y{row}k{row}k{row}y" for row in seven), "y" * 13]
    base = box.part("base")
    base.box((-7, 0, -6), (14, 12, 12), pink)
    base.box((-7, 0, -6), (14, 1, 12), trim, inflate=0.5)
    base.box((-6.5, 3.5, -6.6), (13, 8, 1), trim, art={"front": reels})
    base.box((-4.5, 1, -8), (9, 2, 3), trim, art={"top": ["yYyoYyyYo", "oyYyyoYyy", "yoyyYyoyY"], "front": ["OOOOOOOOO"]})
    arm = base.part("arm", at=(7, 4, -1))
    arm.box((0, 0, -1.5), (2, 3, 3), trim)
    arm.box((1, 2, -0.5), (1, 8, 1), Stuff("#c9ccd8", "metal"))
    arm.box((0, 9, -1.5), (3, 3, 3), Stuff("#ff2038", "lacquer", glows=True))
    lid = box.part("lid", at=(0, 12, 6))
    rim = [bulbs[:15], "O" * 15]
    lid.box((-7.5, 0, -12.5), (15, 2, 13), trim, art={"front": rim, "back": rim, "left": [bulbs[:13], "O" * 13], "right": [bulbs[:13], "O" * 13]})
    sign = ["YgYbYvYnYmY", "mkkkaaakkkg", "YkkaakaakkY", "bkkkkkaakkv", "YkkkkaakkkY", "vkkkkkkkkkb", "YkkkkaakkkY"]
    lid.box((-5.5, 2, -10), (11, 7, 3), Stuff("#7a1fb0", "lacquer", glows=True), art={"front": sign, "back": sign})
    for x, high in ((-5.5, 2), (-1.5, 3), (2.5, 2)):
        lid.box((x, 9, -9.5), (3, 1, 2), trim)
        lid.box((x + 1, 10, -9), (1, high, 1), trim)
    return box


SPRITES = {
    "copper_loot_box": """
................
................
..........kkkkk.
.....kkkkkkcCok.
kkkkkkWWwwwccok.
kcCckwwwwwdkkkk.
kccokddkkkkkkkk.
kkkkkkpppppkcCok
.kcCWkpqqqpkcook
.kcowkpppqpwccok
.kkkkkppqqpkkkkk
.kcCWkppqppWcCok
.kcowkpppppwccok
.kcodkppqppdcook
.kkkkkkkkkkkkkkk
................
""",
    "silver_loot_box": """
..kkk......kkk..
.kBBbk....kBBbk.
.kBnbbk..kBbnbk.
..kbbbbkkbbbbk..
.kkkkkkBbkkkkkk.
.kaassabnssSSdk.
.kSSSSdbnSSdddk.
.kkkkkkkkkkkkkk.
..kasnnnnnnSdk..
..kasnaaaanSdk..
..kasnnnaanSdk..
..kssnnaannSdk..
..kssnnnnnnSdk..
..kSSnnaannddk..
..kkkkkkkkkkkk..
................
""",
    "gold_loot_box": """
................
...kkkkkkkkkk...
..kYyRRRRRRYyk..
.kYyRRrrrrrrYok.
.kyoRrrrrrrryok.
kYyrrrrkkrrrryok
kyorrrkYykrrryok
kYYYYkYyyokYYyok
kyyykYyyyyokoook
kooookyyyokoooOk
kYyrrkyokokrryok
kyorrkkkkkkrryok
kyorrrrrrrrDDyok
kYYyyyyyyyyyyyok
kkkkkkkkkkkkkkkk
................
""",
    "radiant_loot_box": """
.......kk.......
.kk....kyk...kk.
kyyk...kyk..kyyk
.koyk..kok.kyok.
..kokkkkkkkkok..
...kaaCCccddk...
kkkCaCCcccddkkkk
yykDDDDDDDDDDkyy
kkkaCaaaaccddkkk
..kCaaccaacddk..
..kCcccaaccddk..
..kCccaacccddk..
.kkkcccccccdkkk.
.kakkccaaddkkak.
.kaAAAAAAAAAAak.
.kkkkkkkkkkkkkk.
""",
    "midnight_loot_box": """
.kk..........kk.
kpk..........kpk
kPpk........kPpk
khhk........khhk
.khhkkkkkkkkhhk.
.kkpPppppppppkk.
kpvvvvvvvvvvvvpk
kpveevvvvvveevpk
kpvEeevvvveeEvpk
kvvvEevvvveEvvvk
kktkttkttkttktkk
kkkktkktkktkkkkk
kvvvrrkRRkrrvvvk
kpvvrrrRRrrrvvpk
kpppkkkkkkkkpppk
.kk..........kk.
""",
    "jackpot_loot_box": """
.....kykykyk....
..kkkkyyyyykkkk.
..kYgYbYvYnYmYk.
..kmkkaaaakkkgk.
..kYkkkkaakkkYk.
..kbkkkaakkkkvk.
..kYkkkkkkkkkYkk
..kvkkkaakkkkbrr
.kkYgYbYmYvYnkrr
.koooooooooookkk
.kMmmmmmmmmmmkA.
.kmYYYYYYYYYykA.
.kmYrrkrrkrrykA.
.kmYarkarkarykk.
.kDyyoyYoyYyDk..
.kkkkkkkkkkkkk..
""",
}


SHAPES = (copper(), silver(), gold(), radiant(), midnight(), jackpot())


def build():
    for shape in SHAPES:
        shape.write()
