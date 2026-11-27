"""Paints the tool station menu (art/tool_station_menu.png) from the melee station menu: above the black line it gets
stone bricks with oak-framed slots and an iron-checker parts panel, like the tool station block (oak top, stone legs)."""
import random
from PIL import Image
W, LINE = 176, 80
im = Image.open('art/melee_station_menu.png').convert('RGBA'); px = im.load(); r = random.Random(5)
for y in range(3, LINE):
    row = (y - 3) // 8; ry = (y - 3) % 8
    for x in range(3, W - 3):
        off = 8 if row % 2 else 0
        v = r.choice([0x7a, 0x80, 0x84, 0x88, 0x8c])
        c = (v, v, v + 3, 255)
        if ry == 7 or (x + off) % 16 == 0: c = (0x5a, 0x5a, 0x5e, 255)
        elif ry == 0: c = (v + 18, v + 18, v + 20, 255)
        px[x, y] = c
for x in range(2, W - 2):
    for y in (1, 2): px[x, y] = (0xc8, 0xa4, 0x6a, 255)
for y in range(2, LINE):
    for x in (1, 2): px[x, y] = (0xc8, 0xa4, 0x6a, 255)
    for x in (W - 3, W - 2): px[x, y] = (0x5a, 0x3d, 0x22, 255)
def inset(x0, y0, w, h, checker=False):
    for x in range(x0, x0 + w):
        for y in range(y0, y0 + h):
            if x == x0 or y == y0: px[x, y] = (0x5a, 0x3d, 0x22, 255)          # oak frame
            elif x == x0 + w - 1 or y == y0 + h - 1: px[x, y] = (0xc8, 0xa4, 0x6a, 255)
            elif checker: px[x, y] = (0xd8, 0xd8, 0xdc, 255) if ((x - x0) // 3 + (y - y0) // 3) % 2 else (0xa8, 0xa8, 0xb0, 255)
            else: px[x, y] = (0x6b, 0x6b, 0x70, 255)
inset(19, 16, 18, 18); inset(19, 47, 18, 18); inset(47, 13, 74, 56, True); inset(138, 28, 26, 26)
for x in range(120, 130):
    for y in range(40, 44): px[x, y] = (0x3a, 0x26, 0x14, 255)
for i in range(6):
    for y in range(37 + i, 47 - i): px[130 + i, y] = (0x3a, 0x26, 0x14, 255)
im.save('art/tool_station_menu.png')
im.save('src/main/resources/assets/craftsmithing/textures/gui/tool_station.png')
