"""Paints the ranged station menu (art/ranged_station_menu.png) from the melee station menu: above the black line it gets
the ranged station's pale birch-like planks, dark wood frames round the slots and a slate-grey parts panel like the
station's tabletop."""
import random
from PIL import Image
W, LINE = 176, 80
im = Image.open('art/melee_station_menu.png').convert('RGBA'); px = im.load(); r = random.Random(7)
for y in range(3, LINE):
    row = (y - 3) // 6; ry = (y - 3) % 6
    for x in range(3, W - 3):
        off = (row * 37) % 48
        v = r.choice([0, 3, 6, 8, 10])
        c = (0xC4 + v, 0xAF + v, 0x76 + v, 255)
        if ry == 5 or (x + off) % 48 == 0: c = (0x8a, 0x6e, 0x40, 255)
        elif ry == 0: c = (0xDC, 0xC8, 0x8E, 255)
        px[x, y] = c
for x in range(2, W - 2):
    for y in (1, 2): px[x, y] = (0xDE, 0xC9, 0x90, 255)
for y in range(2, LINE):
    for x in (1, 2): px[x, y] = (0xDE, 0xC9, 0x90, 255)
    for x in (W - 3, W - 2): px[x, y] = (0x50, 0x44, 0x2C, 255)
def inset(x0, y0, w, h, checker=False):
    for x in range(x0, x0 + w):
        for y in range(y0, y0 + h):
            if x == x0 or y == y0: px[x, y] = (0x4C, 0x40, 0x28, 255)
            elif x == x0 + w - 1 or y == y0 + h - 1: px[x, y] = (0xDE, 0xC9, 0x90, 255)
            elif checker: px[x, y] = (0x64, 0x62, 0x6F, 255) if ((x - x0) // 3 + (y - y0) // 3) % 2 else (0x4E, 0x4C, 0x59, 255)
            else: px[x, y] = (0x6b, 0x60, 0x48, 255)
inset(19, 16, 18, 18); inset(19, 47, 18, 18); inset(47, 13, 74, 56, True); inset(138, 28, 26, 26)
for x in range(120, 130):
    for y in range(40, 44): px[x, y] = (0x3a, 0x30, 0x1c, 255)
for i in range(6):
    for y in range(37 + i, 47 - i): px[130 + i, y] = (0x3a, 0x30, 0x1c, 255)
im.save('art/ranged_station_menu.png')
im.save('src/main/resources/assets/craftsmithing/textures/gui/ranged_station.png')
