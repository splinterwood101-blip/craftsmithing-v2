"""Paints the summoner menus from the melee station menu (art/): the summon staff station in slate planks with purple
seams like its tabletop, and the summoning altar (both tabs) in dark stone with glowing cyan rune edges."""
import random
from PIL import Image
W, LINE = 176, 80

def base(planks, seam, light, dark, seed, border=None):
    border = border or light
    im = Image.open('art/melee_station_menu.png').convert('RGBA'); px = im.load(); r = random.Random(seed)
    for y in range(3, LINE):
        row = (y - 3) // 6; ry = (y - 3) % 6
        for x in range(3, W - 3):
            v = r.choice([0, 3, 6, 8, 10])
            c = (planks[0] + v, planks[1] + v, planks[2] + v, 255)
            if ry == 5 or (x + (row * 37) % 48) % 48 == 0: c = seam
            elif ry == 0: c = light
            px[x, y] = c
    for x in range(2, W - 2):
        for y in (1, 2): px[x, y] = border
    for y in range(2, LINE):
        for x in (1, 2): px[x, y] = border
        for x in (W - 3, W - 2): px[x, y] = dark
    return im, px

def inset(px, x0, y0, w, h, dark, light, fill, checker=None):
    for x in range(x0, x0 + w):
        for y in range(y0, y0 + h):
            if x == x0 or y == y0: px[x, y] = dark
            elif x == x0 + w - 1 or y == y0 + h - 1: px[x, y] = light
            elif checker: px[x, y] = checker[0] if ((x - x0) // 3 + (y - y0) // 3) % 2 else checker[1]
            else: px[x, y] = fill

def arrow(px, x0, y, colour):
    for x in range(x0, x0 + 10):
        for yy in range(y, y + 4): px[x, yy] = colour
    for i in range(6):
        for yy in range(y - 3 + i, y + 7 - i): px[x0 + 10 + i, yy] = colour

def station(px, dark, light, fill, checker, arrow_c):
    inset(px, 19, 16, 18, 18, dark, light, fill); inset(px, 19, 47, 18, 18, dark, light, fill)
    inset(px, 47, 13, 74, 56, dark, light, fill, checker); inset(px, 138, 28, 26, 26, dark, light, fill)
    arrow(px, 120, 40, arrow_c)

# summon staff station: slate grey-purple planks, dark violet seams
im, px = base((0x5c, 0x5a, 0x67), (0x3a, 0x2e, 0x4a, 255), (0x82, 0x7f, 0x8f, 255), (0x2c, 0x28, 0x34, 255), 11)
station(px, (0x2c, 0x28, 0x34, 255), (0x82, 0x7f, 0x8f, 255), (0x47, 0x43, 0x52, 255), ((0x55, 0x4f, 0x63, 255), (0x45, 0x40, 0x52, 255)), (0x2c, 0x28, 0x34, 255))
im.save('art/summon_station_menu.png'); im.save('src/main/resources/assets/craftsmithing/textures/gui/summon_station.png')

# summoning altar: near-black stone, cyan rune edges
CY, CYD, ST = (0x13, 0xF4, 0xEF, 255), (0x0b, 0x7a, 0x78, 255), (0x1a, 0x19, 0x13, 255)
im, px = base((0x22, 0x21, 0x1b), (0x12, 0x11, 0x0d, 255), (0x33, 0x32, 0x2a, 255), ST, 23, CY)
station(px, ST, CY, (0x2a, 0x29, 0x22, 255), ((0x2e, 0x2d, 0x26, 255), (0x24, 0x23, 0x1d, 255)), CYD)
im.save('art/summoning_altar_menu.png'); im.save('src/main/resources/assets/craftsmithing/textures/gui/summoning_altar.png')

# bind tab: staff on the left, mind / foundation / limbs in a column, the bound staff out, stats on the right
im, px = base((0x22, 0x21, 0x1b), (0x12, 0x11, 0x0d, 255), (0x33, 0x32, 0x2a, 255), ST, 23, CY)
inset(px, 11, 34, 18, 18, ST, CY, (0x2a, 0x29, 0x22, 255))
for y in (16, 34, 52): inset(px, 39, y, 18, 18, ST, CY, (0x2a, 0x29, 0x22, 255))
arrow(px, 62, 40, CYD)
inset(px, 84, 30, 26, 26, ST, CY, (0x2a, 0x29, 0x22, 255))
inset(px, 113, 13, 58, 56, ST, CY, (0x2a, 0x29, 0x22, 255), ((0x2e, 0x2d, 0x26, 255), (0x24, 0x23, 0x1d, 255)))
for y in range(25, 44): px[30, y] = CYD  # rune line from the staff to the parts
for x in range(30, 39): px[x, 43] = CYD
im.save('art/summoning_altar_bind_menu.png'); im.save('src/main/resources/assets/craftsmithing/textures/gui/summoning_altar_bind.png')
