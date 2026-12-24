"""Draws creatures and Loot Boxes at rest without starting the game. Run: python3 tools/textures/preview.py OUT.png [creature ...]"""

import math
import sys

from PIL import Image, ImageDraw

import loot_boxes
from creatures import shapes

SCALE = 7
ROOM = 240
HIDDEN = "cocoon"
VIEWS = (25, 90, 205)
TILE = (330, 330)
LIGHTS = {"top": 1.0, "bottom": 0.5, "front": 0.85, "back": 0.85, "left": 0.65, "right": 0.65}


def turned(point, turn):
    x, y, z = point
    a, b, c = (math.radians(t) for t in turn)
    y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
    x, z = x * math.cos(b) + z * math.sin(b), -x * math.sin(b) + z * math.cos(b)
    x, y = x * math.cos(c) - y * math.sin(c), x * math.sin(c) + y * math.cos(c)
    return x, y, z


def to_world(part, point):
    while part.parent is not None:
        x, y, z = turned(point, part.turn)
        px, py, pz = part.at
        point = (x + px, y - py, z + pz)
        part = part.parent
    return point


def corners(box, side):
    """Three corners of a face in y-down model space: texture origin, end of its u axis, end of its v axis."""
    g = box.inflate
    x0, z0 = box.corner[0] - g, box.corner[2] - g
    x1, z1 = x0 + box.size[0] + 2 * g, z0 + box.size[2] + 2 * g
    y1 = -box.corner[1] + g
    y0 = y1 - box.size[1] - 2 * g
    return {"front": ((x0, y0, z0), (x1, y0, z0), (x0, y1, z0)), "back": ((x1, y0, z1), (x0, y0, z1), (x1, y1, z1)),
            "right": ((x0, y0, z1), (x0, y0, z0), (x0, y1, z1)), "left": ((x1, y0, z0), (x1, y0, z1), (x1, y1, z0)),
            "top": ((x0, y0, z1), (x1, y0, z1), (x0, y0, z0)), "bottom": ((x0, y1, z1), (x1, y1, z1), (x0, y1, z0))}[side]


def draw(shape, yaw):
    texture, _ = shape.paint()
    ends = [to_world(part, corner) for part in shape.walk() for box in part.boxes for corner in corners(box, "front") + corners(box, "back")]
    scale = min(SCALE, ROOM / max(max(-y for _, y, _ in ends), 1.7 * max(math.hypot(x, z) for x, _, z in ends)))
    tile = Image.new("RGB", TILE, (128, 134, 140))
    depth = {}
    lean = math.radians(18)
    turn = math.radians(yaw)

    def project(point):
        x, y, z = point
        x, z = x * math.cos(turn) - z * math.sin(turn), x * math.sin(turn) + z * math.cos(turn)
        y, z = y * math.cos(lean) + z * math.sin(lean) * -1, y * math.sin(lean) + z * math.cos(lean)
        return TILE[0] / 2 + x * scale, TILE[1] - 30 + y * scale, z

    for part in shape.walk():
        if part.name == HIDDEN:
            continue
        for box in part.boxes:
            for side, light in LIGHTS.items():
                left, top, width, height = box.face_rect(side)
                origin, u_end, v_end = (project(to_world(part, corner)) for corner in corners(box, side))
                du = [(b - a) / width for a, b in zip(origin, u_end)]
                dv = [(b - a) / height for a, b in zip(origin, v_end)]
                det = du[0] * dv[1] - du[1] * dv[0]
                if abs(det) < 1e-6:
                    continue
                xs = [origin[0] + du[0] * i + dv[0] * j for i in (0, width) for j in (0, height)]
                ys = [origin[1] + du[1] * i + dv[1] * j for i in (0, width) for j in (0, height)]
                for py in range(max(0, int(min(ys))), min(TILE[1], int(max(ys)) + 2)):
                    for px in range(max(0, int(min(xs))), min(TILE[0], int(max(xs)) + 2)):
                        ox, oy = px + 0.5 - origin[0], py + 0.5 - origin[1]
                        u = (ox * dv[1] - oy * dv[0]) / det
                        v = (oy * du[0] - ox * du[1]) / det
                        if not (0 <= u < width and 0 <= v < height):
                            continue
                        far = origin[2] + du[2] * u + dv[2] * v
                        if far >= depth.get((px, py), 1e9):
                            continue
                        r, g, b, a = texture.getpixel((left + int(u), top + int(v)))
                        if a:
                            depth[px, py] = far
                            tile.putpixel((px, py), (int(r * light), int(g * light), int(b * light)))
    ImageDraw.Draw(tile).text((6, 6), shape.name, fill=(255, 255, 255))
    return tile


def main(out, names):
    wanted = [shape for shape in (*shapes(), *loot_boxes.SHAPES) if not names or shape.name in names]
    sheet = Image.new("RGB", (TILE[0] * len(VIEWS), TILE[1] * len(wanted)))
    for row, shape in enumerate(wanted):
        for column, yaw in enumerate(VIEWS):
            sheet.paste(draw(shape, yaw), (column * TILE[0], row * TILE[1]))
    sheet.save(out)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:])
