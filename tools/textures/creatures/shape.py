"""A creature's box model and its texture, described together.

Coordinates are in texels (16 to a block): x grows to the creature's left, y grows up from the floor, z grows to its
back, so its face looks along -z. A part sits `at` a pivot relative to its parent and may be `turn`ed (degrees; x above
0 nods forward, so an arm raised to the front has x = -90). Boxes are given by their lowest corner relative to the pivot
and their size. The texture layout is packed here and written into the shape file, so nobody places UVs by hand.

The client animates parts by name (CreatureModel): head, neck, jaw, body, right_arm/left_arm, *_leg (right_, left_ and
optionally front_, mid_, hind_), *_ear, tail, key (winds), wheel (rolls), orbit (circles), right_wing/left_wing and
right_rear_wing/left_rear_wing (flap), abdomen (curls), segment_1 to segment_4 (crawl), cocoon (seen only while hatching),
rider, rider_head, lance, banner, scarf and coil (ride). Other names just follow
their parent.
"""

import json

from PIL import Image

from drawing import ASSETS, CLEAR, random_for, save, solid

SIDES = ("right", "front", "left", "back", "top", "bottom")


class Box:
    def __init__(self, corner, size, skin, art, inflate):
        self.corner, self.size, self.skin, self.art, self.inflate = corner, size, skin, art, inflate
        self.uv = (0, 0)

    @property
    def sheet_size(self):
        w, h, d = self.size
        return 2 * (w + d), h + d

    def face_rect(self, side):
        """left, top, width, height of a face on the texture."""
        w, h, d = self.size
        u, v = self.uv
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}[side]


class Part:
    def __init__(self, name, parent, at, turn):
        self.name, self.parent, self.at, self.turn = name, parent, at, turn
        self.boxes, self.children = [], []

    def part(self, name, at=(0, 0, 0), turn=(0, 0, 0)):
        child = Part(name, self, at, turn)
        self.children.append(child)
        return child

    def box(self, corner, size, skin, art=None, inflate=0.0):
        """art maps a side of the box (front, back, left, right, top, bottom, or sides for all four) to rows of
        palette characters drawn over the skin from its top left corner. '.' keeps the skin. The rows of sides are cut
        to fit each of the four, rows for a single side must fit."""
        self.boxes.append(Box(corner, size, skin, art or {}, inflate))
        return self

    def walk(self):
        for child in self.children:
            yield child
            yield from child.walk()


class Shape(Part):
    """palette: the characters art may use. glow: those that shine in the dark."""

    def __init__(self, name, palette=None, glow=""):
        super().__init__(name, None, (0, 0, 0), (0, 0, 0))
        self.palette, self.glow = palette or {}, glow

    def all_boxes(self):
        return [box for part in self.walk() for box in part.boxes]

    def pack(self):
        """Shelf packing, tallest first, on the smallest sheet that fits."""
        order = sorted(self.all_boxes(), key=lambda box: (-box.sheet_size[1], -box.sheet_size[0]))
        for sheet in ((64, 32), (64, 64), (128, 64), (128, 128), (256, 128), (256, 256), (512, 256)):
            x = y = shelf = 0
            fits = True
            for box in order:
                w, h = box.sheet_size
                if x + w > sheet[0]:
                    x, y, shelf = 0, y + shelf, 0
                if x + w > sheet[0] or y + h > sheet[1]:
                    fits = False
                    break
                box.uv = (x, y)
                x, shelf = x + w, max(shelf, h)
            if fits:
                return sheet
        raise ValueError(self.name + " does not fit on a sheet")

    def paint(self):
        sheet = self.pack()
        texture, glow = Image.new("RGBA", sheet, CLEAR), Image.new("RGBA", sheet, CLEAR)
        for index, box in enumerate(self.all_boxes()):
            for side in SIDES:
                left, top, width, height = box.face_rect(side)
                for (x, y), colour in box.skin.face(side, width, height, random_for(self.name, index, side)).items():
                    texture.putpixel((left + x, top + y), solid(colour))
                self._draw_art(box, side, (left, top, width, height), texture, glow)
        return texture, glow

    def _draw_art(self, box, side, rect, texture, glow):
        left, top, width, height = rect
        rows = box.art.get(side)
        if rows is None:
            wrapped = box.art.get("sides", []) if side not in ("top", "bottom") else []
            rows = [row[:width] for row in wrapped[:height]]
        if len(rows) > height or any(len(row) > width for row in rows):
            raise ValueError(f"{self.name}: art on {side} of a {box.size} box is larger than {width}x{height}")
        for y, row in enumerate(rows):
            for x, key in enumerate(row):
                if key in ". ":
                    continue
                texture.putpixel((left + x, top + y), solid(self.palette[key]))
                if key in self.glow:
                    glow.putpixel((left + x, top + y), solid(self.palette[key]))

    def document(self, sheet):
        parts = []
        for part in self.walk():
            x, y, z = part.at
            root = part.parent is self
            parts.append({"name": part.name, "parent": None if root else part.parent.name,
                          "pivot": [x, 24 - y if root else -y, z], "turn": list(part.turn),
                          "boxes": [{"uv": list(box.uv), "from": [box.corner[0], -box.corner[1] - box.size[1], box.corner[2]],
                                     "size": list(box.size), "inflate": box.inflate} for box in part.boxes]})
        names = [part["name"] for part in parts]
        if len(set(names)) != len(names):
            raise ValueError(self.name + " has two parts of one name")
        return {"sheet": list(sheet), "glow": bool(self.glow), "parts": parts}

    def write(self):
        texture, glow = self.paint()
        save(texture, "entity/" + self.name)
        if self.glow:
            save(glow, "entity/" + self.name + "_glow")
        path = ASSETS / "creature" / (self.name + ".json")
        path.parent.mkdir(parents=True, exist_ok=True)
        lines = json.dumps(self.document(texture.size)).replace('{"name"', '\n  {"name"')
        path.write_text(lines + "\n")
