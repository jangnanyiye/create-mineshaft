"""Generates the addon's pixel-art textures and dynamic-height GUI panels.

Run from the project root with any Python that has Pillow installed:
    python scripts/generate_assets.py
"""
from pathlib import Path
from PIL import Image, ImageDraw
import math
import random

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "create_mineshaft"
BLOCK_TEX = ASSETS / "textures" / "block"
GUI_TEX = ASSETS / "textures" / "gui"
BLOCK_TEX.mkdir(parents=True, exist_ok=True)
GUI_TEX.mkdir(parents=True, exist_ok=True)


def img(size=32):
    return Image.new("RGBA", (size, size), (0, 0, 0, 255))


def rect(d, box, fill, outline=None):
    d.rectangle(box, fill=fill, outline=outline)


def rivet(d, x, y, light, dark):
    rect(d, (x, y, x + 1, y + 1), light)
    rect(d, (x + 1, y + 1, x + 1, y + 1), dark)


def gear(d, cx, cy, radius, teeth, outer, inner, hole, phase=0.0):
    points = []
    for i in range(teeth * 4):
        a = phase + i * (math.tau / (teeth * 4))
        r = radius if (i % 4) in (1, 2) else radius - 2.2
        points.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
    d.polygon(points, fill=outer)
    d.ellipse((cx - radius + 3, cy - radius + 3, cx + radius - 3, cy + radius - 3), fill=inner)
    d.ellipse((cx - radius + 6, cy - radius + 6, cx + radius - 6, cy + radius - 6), fill=hole)
    d.ellipse((cx - 2, cy - 2, cx + 2, cy + 2), fill=outer)


def base_casing(d, base, light, dark, outline):
    rect(d, (0, 0, 31, 31), outline)
    rect(d, (1, 1, 30, 30), base)
    rect(d, (1, 1, 30, 2), light)
    rect(d, (1, 1, 2, 30), light)
    rect(d, (1, 30, 30, 30), dark)
    rect(d, (30, 1, 30, 30), dark)
    rect(d, (3, 3, 28, 28), base, outline=dark)
    rect(d, (4, 4, 27, 4), light)
    rect(d, (4, 4, 4, 27), light)


def mechanical_side():
    im = img()
    d = ImageDraw.Draw(im)
    base, light, dark, outline = (70, 67, 57), (116, 110, 92), (35, 33, 28), (19, 18, 15)
    brass, brass_hi, brass_lo = (183, 137, 61), (222, 178, 92), (108, 76, 32)
    base_casing(d, base, light, dark, outline)
    # Horizontal brass bands and rivets.
    for y in (5, 24):
        rect(d, (3, y, 28, y + 2), brass)
        rect(d, (3, y, 28, y), brass_hi)
        rect(d, (3, y + 2, 28, y + 2), brass_lo)
    for x, y in ((5, 6), (26, 6), (5, 25), (26, 25)):
        rivet(d, x, y, brass_hi, brass_lo)
    # Twin side vents.
    for x in (7, 11, 19, 23):
        rect(d, (x, 10, x + 1, 20), dark)
        rect(d, (x + 1, 10, x + 1, 20), light)
    gear(d, 16, 16, 8.5, 8, brass_lo, brass, dark, math.pi / 8)
    rect(d, (14, 14, 17, 17), (171, 176, 169))
    rect(d, (15, 15, 16, 16), (77, 82, 79))
    return im


def mechanical_top():
    im = img()
    d = ImageDraw.Draw(im)
    base, light, dark, outline = (65, 62, 54), (108, 102, 86), (32, 30, 25), (18, 17, 14)
    brass, brass_hi, brass_lo = (183, 137, 61), (222, 178, 92), (108, 76, 32)
    base_casing(d, base, light, dark, outline)
    gear(d, 16, 16, 13, 12, brass_lo, brass, dark, 0.0)
    d.ellipse((10, 10, 22, 22), fill=(95, 91, 77), outline=brass_hi)
    d.ellipse((12, 12, 20, 20), fill=(42, 40, 34))
    rect(d, (15, 7, 16, 12), (164, 168, 160))
    rect(d, (15, 20, 16, 25), (82, 86, 81))
    rect(d, (7, 15, 12, 15), (164, 168, 160))
    rect(d, (19, 16, 24, 16), (82, 86, 81))
    rect(d, (15, 15, 16, 16), (202, 204, 192))
    for x, y in ((3, 3), (27, 3), (3, 27), (27, 27)):
        rivet(d, x, y, brass_hi, brass_lo)
    return im


def mechanical_front():
    im = img()
    d = ImageDraw.Draw(im)
    base, light, dark, outline = (66, 63, 54), (114, 107, 89), (33, 31, 26), (18, 17, 14)
    brass, brass_hi, brass_lo = (183, 137, 61), (222, 178, 92), (108, 76, 32)
    base_casing(d, base, light, dark, outline)
    # Heavy circular output flange.
    d.ellipse((5, 5, 26, 26), fill=dark, outline=brass_hi)
    d.ellipse((7, 7, 24, 24), fill=brass, outline=brass_lo)
    d.ellipse((10, 10, 21, 21), fill=(34, 32, 28))
    d.ellipse((12, 12, 19, 19), fill=(88, 84, 73))
    # Four pick/drill teeth crossing the mouth.
    for a in (0, math.pi / 2, math.pi, 3 * math.pi / 2):
        x1, y1 = 16 + math.cos(a) * 4, 16 + math.sin(a) * 4
        x2, y2 = 16 + math.cos(a) * 14, 16 + math.sin(a) * 14
        d.line((x1, y1, x2, y2), fill=(203, 207, 199), width=2)
    d.ellipse((14, 14, 17, 17), fill=(36, 34, 30), outline=(219, 180, 90))
    for x, y in ((3, 3), (27, 3), (3, 27), (27, 27)):
        rivet(d, x, y, brass_hi, brass_lo)
    return im


def electrical_side():
    im = img()
    d = ImageDraw.Draw(im)
    base, light, dark, outline = (36, 52, 59), (67, 99, 111), (16, 24, 28), (8, 12, 14)
    copper, copper_hi, copper_lo = (176, 99, 53), (232, 151, 85), (105, 54, 27)
    cyan, cyan_hi = (63, 156, 195), (146, 224, 248)
    base_casing(d, base, light, dark, outline)
    # Porcelain insulators and copper bus bars.
    for x in (7, 23):
        rect(d, (x, 7, x + 2, 24), copper)
        rect(d, (x, 7, x, 24), copper_hi)
        rect(d, (x + 2, 7, x + 2, 24), copper_lo)
        for y in (9, 14, 19):
            rect(d, (x - 1, y, x + 3, y + 1), (171, 186, 188))
            rect(d, (x - 1, y, x + 3, y), (220, 231, 231))
    # Central coil and lightning glyph.
    d.ellipse((10, 9, 21, 22), fill=(20, 34, 40), outline=copper)
    for y in range(11, 21, 2):
        rect(d, (12, y, 19, y), copper_lo)
        rect(d, (13, y, 17, y), copper_hi)
    bolt = [(16, 8), (12, 16), (15, 16), (13, 24), (20, 14), (17, 14), (19, 8)]
    d.polygon(bolt, fill=cyan_hi)
    for i in range(len(bolt)):
        d.line(bolt[i] + bolt[(i + 1) % len(bolt)], fill=cyan)
    for x, y in ((3, 3), (27, 3), (3, 27), (27, 27)):
        rivet(d, x, y, (197, 208, 206), (90, 102, 102))
    return im


def electrical_top():
    im = img()
    d = ImageDraw.Draw(im)
    base, light, dark, outline = (32, 47, 54), (64, 95, 106), (15, 22, 26), (7, 11, 13)
    copper, copper_hi, copper_lo = (176, 99, 53), (232, 151, 85), (105, 54, 27)
    porcelain, porcelain_hi = (183, 199, 200), (238, 246, 243)
    base_casing(d, base, light, dark, outline)
    # Two top terminals matching the node positions.
    for cx in (8, 24):
        d.ellipse((cx - 4, 11, cx + 4, 21), fill=copper_lo)
        d.ellipse((cx - 3, 10, cx + 3, 20), fill=porcelain, outline=porcelain_hi)
        d.ellipse((cx - 2, 12, cx + 2, 18), fill=copper, outline=copper_hi)
        d.ellipse((cx - 1, 14, cx + 1, 16), fill=(60, 30, 16))
        rect(d, (cx - 1, 6, cx, 11), copper_hi)
        rect(d, (cx, 6, cx, 11), copper_lo)
    # Ceramic center band and copper coil.
    rect(d, (12, 4, 20, 27), (25, 35, 39), outline=copper_lo)
    for y in range(7, 26, 3):
        rect(d, (13, y, 19, y + 1), copper)
        rect(d, (13, y, 18, y), copper_hi)
    for x, y in ((3, 3), (27, 3), (3, 27), (27, 27)):
        rivet(d, x, y, porcelain_hi, (89, 104, 106))
    return im


def electrical_front():
    im = img()
    d = ImageDraw.Draw(im)
    base, light, dark, outline = (34, 50, 57), (66, 97, 108), (15, 22, 26), (7, 11, 13)
    copper, copper_hi, copper_lo = (176, 99, 53), (232, 151, 85), (105, 54, 27)
    cyan, cyan_hi, cyan_lo = (53, 142, 180), (142, 225, 248), (28, 82, 108)
    base_casing(d, base, light, dark, outline)
    # Meter screen.
    rect(d, (6, 7, 25, 24), (8, 15, 18), outline=copper_hi)
    rect(d, (8, 9, 23, 22), (13, 31, 39))
    # Mini bar graph and lightning bolt.
    for i, h in enumerate((4, 7, 5, 9, 6, 11, 8)):
        x = 9 + i * 2
        rect(d, (x, 21 - h, x, 21), cyan_hi if i in (3, 5) else cyan)
    bolt = [(17, 9), (13, 16), (16, 16), (14, 22), (20, 14), (17, 14), (20, 9)]
    d.polygon(bolt, fill=(245, 251, 235))
    for y in range(26, 30):
        rect(d, (7, y, 24, y), copper_lo if y % 2 else copper)
    for x, y in ((3, 3), (27, 3), (3, 27), (27, 27)):
        rivet(d, x, y, cyan_hi, cyan_lo)
    return im


def draw_slot(d, x, y):
    """A dark inset well behind a 16x16 item slot at (x, y)."""
    rect(d, (x - 1, y - 1, x + 16, y + 16), (72, 57, 39))
    rect(d, (x, y, x + 15, y + 15), (24, 22, 20))
    rect(d, (x, y, x + 15, y), (46, 39, 31))
    rect(d, (x, y, x, y + 15), (46, 39, 31))
    rect(d, (x, y + 15, x + 15, y + 15), (10, 10, 9))
    rect(d, (x + 15, y, x + 15, y + 15), (10, 10, 9))


def gui_texture(rows):
    height = 52 + rows * 18 + 92
    width = 176
    im = Image.new("RGBA", (width, height), (198, 178, 139, 255))
    d = ImageDraw.Draw(im)
    rng = random.Random(1400 + rows)
    # Parchment/brass panel with subtle grain.
    for y in range(height):
        t = y / max(1, height - 1)
        c = (int(202 - 14 * t), int(183 - 15 * t), int(146 - 15 * t), 255)
        d.line((0, y, width - 1, y), fill=c)
    for _ in range(width * height // 28):
        x, y = rng.randrange(4, width - 4), rng.randrange(4, height - 4)
        c = rng.choice(((188, 169, 130, 55), (220, 202, 163, 45), (141, 120, 86, 38)))
        im.putpixel((x, y), c)
    d.rounded_rectangle((0, 0, width - 1, height - 1), radius=5, outline=(38, 29, 19, 255), width=2)
    d.rounded_rectangle((2, 2, width - 3, height - 3), radius=4, outline=(232, 215, 176, 255), width=1)
    d.rounded_rectangle((3, 3, width - 4, height - 4), radius=3, outline=(128, 104, 67, 255), width=1)
    # Header band.
    d.rectangle((5, 5, width - 6, 48), fill=(208, 189, 151, 255))
    d.line((7, 4, width - 8, 4), fill=(235, 220, 185, 255))
    d.line((7, 49, width - 8, 49), fill=(110, 88, 58, 255))
    # Corner brass bolts.
    for x, y in ((6, 6), (width - 9, 6), (6, height - 9), (width - 9, height - 9)):
        d.ellipse((x, y, x + 3, y + 3), fill=(177, 129, 58, 255), outline=(76, 53, 25, 255))
        im.putpixel((x + 1, y + 1), (231, 194, 112, 255))

    draw_slot(d, 80, 20)  # filler
    for i in range(rows * 5):
        draw_slot(d, 43 + (i % 5) * 18, 52 + (i // 5) * 18)

    inventory_y = 52 + rows * 18 + 8
    # Slightly darker inventory plate.
    d.rounded_rectangle((5, inventory_y - 5, width - 6, height - 6), radius=4,
                        fill=(190, 170, 132, 255), outline=(122, 98, 64, 255))
    for r in range(3):
        for c in range(9):
            draw_slot(d, 8 + c * 18, inventory_y + r * 18)
    for c in range(9):
        draw_slot(d, 8 + c * 18, inventory_y + 58)

    return im


def main():
    for name, fn in {
        "mechanical_mine_side.png": mechanical_side,
        "mechanical_mine_top.png": mechanical_top,
        "mechanical_mine_front.png": mechanical_front,
        "electrified_mine_side.png": electrical_side,
        "electrified_mine_top.png": electrical_top,
        "electrified_mine_front.png": electrical_front,
    }.items():
        fn().save(BLOCK_TEX / name)
    # The machine UI has a fixed two-row (ten-slot) ore area.
    gui_texture(2).save(GUI_TEX / "mine_2.png")
    # A 128px mod icon composited from the two fronts for the README and gallery.
    preview = Image.new("RGBA", (32, 32), (0, 0, 0, 255))
    preview.paste(mechanical_front(), (0, 0))
    preview.resize((256, 256), Image.Resampling.NEAREST).save(ROOT / "docs" / "block-preview.png")


if __name__ == "__main__":
    (ROOT / "docs").mkdir(exist_ok=True)
    main()
