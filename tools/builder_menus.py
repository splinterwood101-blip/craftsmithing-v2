"""Paints the smithing station menu and the builder menus from the melee station menu (art/): the builder station in slate planks with yellow
seams (the builder colour), and the golem workshop (four part slots, a build button and a stats panel)."""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from summoner_menus import base, inset, station  # noqa: E402  (re-running it also repaints the summoner menus)

GUI = 'src/main/resources/assets/craftsmithing/textures/gui'
DARK, LIGHT, FILL = (0x2a, 0x29, 0x30, 255), (0x8a, 0x89, 0x93, 255), (0x45, 0x44, 0x4d, 255)
CHECK = ((0x50, 0x4f, 0x58, 255), (0x42, 0x41, 0x4a, 255))
YEL, YELD = (0xE8, 0xD2, 0x2E, 255), (0x8a, 0x7a, 0x14, 255)

# the smithing station (every class's parts): dark slate like its model, black seams, light grey edge
SL, SLD = (0x9a, 0x99, 0xa3, 255), (0x1e, 0x1d, 0x22, 255)
im, px = base((0x52, 0x51, 0x59), (0x14, 0x13, 0x17, 255), (0x6c, 0x6b, 0x74, 255), SLD, 41, SL)
station(px, SLD, SL, (0x3c, 0x3b, 0x42, 255), ((0x46, 0x45, 0x4d, 255), (0x3a, 0x39, 0x40, 255)), (0xd8, 0x8a, 0x2a, 255))
im.save('art/smithing_station_menu.png'); im.save(f'{GUI}/smithing_station.png')

im, px = base((0x5a, 0x59, 0x62), YELD, (0x7e, 0x7d, 0x87, 255), DARK, 37, YEL)
for x, y in ((19, 19), (37, 19), (19, 41), (37, 41)): inset(px, x, y, 18, 18, DARK, LIGHT, FILL)
inset(px, 113, 13, 58, 56, DARK, LIGHT, FILL, CHECK)
im.save('art/golem_workshop_menu.png'); im.save(f'{GUI}/golem_workshop.png')

# psyco-netic: deep purple stone with light purple edges
PD, PL, PF = (0x1c, 0x10, 0x26, 255), (0xB2, 0x5C, 0xF0, 255), (0x2c, 0x1c, 0x3a, 255)
PCHK = ((0x34, 0x22, 0x44, 255), (0x2a, 0x1a, 0x38, 255))
from summoner_menus import arrow  # noqa: E402
# spell station: base + concept on the left, the spell out on the right
im, px = base((0x3a, 0x2a, 0x48), (0x22, 0x14, 0x2e, 255), (0x52, 0x3e, 0x63, 255), PD, 53, PL)
inset(px, 43, 25, 18, 18, PD, PL, PF); inset(px, 43, 45, 18, 18, PD, PL, PF, PCHK)
arrow(px, 78, 36, PL)
inset(px, 111, 31, 26, 26, PD, PL, PF)
im.save('art/spell_station_menu.png'); im.save(f'{GUI}/spell_station.png')
# skill station: the casting tool on the left, its 4 spell slots in a row
im, px = base((0x3a, 0x2a, 0x48), (0x22, 0x14, 0x2e, 255), (0x52, 0x3e, 0x63, 255), PD, 59, PL)
inset(px, 21, 30, 26, 26, PD, PL, PF)
for i in range(4): inset(px, 70 + i * 22, 34, 18, 18, PD, PL, PF, PCHK)
im.save('art/skill_station_menu.png'); im.save(f'{GUI}/skill_station.png')

# concept research station: grey stone like its model, made 34 pixels taller for the concept list and details.
# Top: list (left) and details (right); under them the two material slots and the Research button; then the inventory.
from summoner_menus import LINE, W  # noqa: E402
from PIL import Image  # noqa: E402
EXTRA = 34
RD, RL, RF = (0x1e, 0x1e, 0x22, 255), (0xB9, 0xB9, 0xB9, 255), (0x31, 0x31, 0x36, 255)
short, _ = base((0x45, 0x45, 0x4a), (0x2d, 0x2d, 0x31, 255), (0x5c, 0x5c, 0x62, 255), RD, 61, RL)
im = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
tall = short.crop((0, 0, 176, LINE))
for k in range(0, LINE + EXTRA, LINE - 6):  # repeat the plank rows to fill the taller top
    piece = short.crop((0, 3, 176, LINE)); im.paste(piece, (0, 3 + k))
im.paste(short.crop((0, 0, 176, 3)), (0, 0))
im.paste(short.crop((0, LINE, 176, 166)), (0, LINE + EXTRA))  # the inventory part, moved down
px = im.load()
for y in range(LINE, LINE + EXTRA):  # keep the side borders going
    for x in (0,): px[x, y] = short.getpixel((0, LINE - 1))
    for x in (1, 2): px[x, y] = RL
    for x in (W - 3, W - 2): px[x, y] = RD
    px[W - 1, y] = short.getpixel((W - 1, LINE - 1))
inset(px, 7, 15, 60, 62, RD, RL, RF)                 # concept list
inset(px, 70, 15, 99, 62, RD, RL, RF)                # details
for i in range(2): inset(px, 7 + i * 18, 83, 18, 18, RD, RL, RF)   # material slots
im.save('art/concept_research_menu.png'); im.save(f'{GUI}/concept_research_station.png')
