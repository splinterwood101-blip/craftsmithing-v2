"""Bestiary and enemy data: mob kind tags, weapon damage type tags, the living rock's drops and spawns, the book's
pages and words, and a stand-in picture for the book's menu (replace textures/gui/bestiary.png with your own 256x180)."""
import json, os, random
from PIL import Image, ImageDraw

A = 'src/main/resources/assets/craftsmithing'
D = 'src/main/resources/data/craftsmithing'

def put(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, 'w'), indent=2)

opt = lambda i: {'id': i, 'required': False}
# ---------- mob kinds (entity tags): add any mob with a data pack ----------
put(f'{D}/tags/entity_type/concrete.json', {'values': ['craftsmithing:living_rock']})
put(f'{D}/tags/entity_type/organic.json', {'values': []})
put(f'{D}/tags/entity_type/non_physical.json', {'values': []})
# ---------- physical damage types (item tags) ----------
put(f'{D}/tags/item/pierce_weapons.json', {'values': ['craftsmithing:crafted_pickaxe', opt('#minecraft:pickaxes'), 'minecraft:trident']})
put(f'{D}/tags/item/slash_weapons.json', {'values': ['craftsmithing:crafted_sword', 'craftsmithing:crafted_axe', 'craftsmithing:crafted_hoe',
                                                     opt('#minecraft:swords'), opt('#minecraft:axes'), opt('#minecraft:hoes')]})
put(f'{D}/tags/item/blunt_weapons.json', {'values': ['craftsmithing:crafted_shovel', 'craftsmithing:repair_hammer', opt('#minecraft:shovels'), 'minecraft:mace']})

# ---------- the living rock ----------
def chance(item, p, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': item}
    if hi > 1: e['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return {'rolls': 1, 'entries': [e], 'conditions': [{'condition': 'minecraft:random_chance_with_enchanted_bonus',
             'enchantment': 'minecraft:looting', 'unenchanted_chance': p, 'enchanted_chance': {'type': 'minecraft:linear', 'base': p + 0.05, 'per_level_above_first': 0.05}}]}
GEM_DROPS = [('craftsmithing:amber', 0.25), ('minecraft:emerald', 0.05), ('minecraft:amethyst_shard', 0.12), ('minecraft:lapis_lazuli', 0.12),
             ('minecraft:quartz', 0.08), ('craftsmithing:ruby', 0.04), ('craftsmithing:topaz', 0.04), ('craftsmithing:sapphire', 0.04)]
put(f'{D}/loot_table/entities/living_rock.json', {'type': 'minecraft:entity', 'pools': [
    {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:cobblestone', 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 3}},
        {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]}]}]
    + [chance(i, p) for i, p in GEM_DROPS]})
put(f'{D}/neoforge/biome_modifier/living_rock_spawns.json', {'type': 'neoforge:add_spawns', 'biomes': '#minecraft:is_overworld',
    'spawners': {'type': 'craftsmithing:living_rock', 'weight': 40, 'minCount': 1, 'maxCount': 2}})
put(f'{A}/models/item/living_rock_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})

# ---------- the book's pages ----------
put(f'{A}/bestiary/living_rock.json', {'entity': 'craftsmithing:living_rock', 'faction': 'corrupted_amber',
    'drops': ['minecraft:cobblestone'] + [i for i, _ in GEM_DROPS]})

lang_path = f'{A}/lang/en_us.json'
lang = json.load(open(lang_path))
lang.update({
    'entity.craftsmithing.living_rock': 'Living Rock',
    'item.craftsmithing.living_rock_spawn_egg': 'Living Rock Spawn Egg',
    'item.craftsmithing.bestiary_book': 'Bestiary',
    'faction.craftsmithing.corrupted_amber': 'Corrupted Amber',
    'faction.craftsmithing.unknown': 'Unknown',
    'mob_kind.craftsmithing.concrete': 'Concrete', 'mob_kind.craftsmithing.organic': 'Organic',
    'mob_kind.craftsmithing.non_physical': 'Non-physical', 'mob_kind.craftsmithing.unknown': 'Unknown',
    'damage_type.craftsmithing.tooltip': 'Damage type: %s',
    'damage_type.craftsmithing.slash': 'Slash', 'damage_type.craftsmithing.blunt': 'Blunt', 'damage_type.craftsmithing.pierce': 'Pierce',
    'bestiary.craftsmithing.new': 'New bestiary page: %s',
    'bestiary.craftsmithing.empty': 'This book has no pages yet.',
    'bestiary.craftsmithing.unseen': 'You haven\'t seen any of these creatures yet. Go exploring!',
    'bestiary.craftsmithing.health': 'Health', 'bestiary.craftsmithing.hp': '%s (%s hearts)',
    'bestiary.craftsmithing.weak': 'Weak to', 'bestiary.craftsmithing.resists': 'Resists',
    'bestiary.craftsmithing.drops': 'Drops', 'bestiary.craftsmithing.lives': 'Lives in',
    'bestiary.craftsmithing.read_lore': 'Read lore >', 'bestiary.craftsmithing.back': '< Back',
    'bestiary.craftsmithing.weak.concrete': 'Blunt, pierce, gold', 'bestiary.craftsmithing.resists.concrete': 'Slash',
    'bestiary.craftsmithing.weak.organic': 'Slash, rot', 'bestiary.craftsmithing.resists.organic': 'Nothing',
    'bestiary.craftsmithing.weak.non_physical': 'Blunt, silver, magic', 'bestiary.craftsmithing.resists.non_physical': 'Physical hits',
    'bestiary.craftsmithing.weak.unknown': 'Unknown', 'bestiary.craftsmithing.resists.unknown': 'Unknown',
    'bestiary.craftsmithing.living_rock.habitat': 'Caves, above the deepslate',
    'bestiary.craftsmithing.living_rock.lore': 'Once an endangered species, hunted down for the gems inside them. Over the years they fell victim '
        'to corrupted amber jelly, which seeped into their minds. Now only a few uninfected Living Rocks remain, and the rest attack '
        'anything that comes near.',
})
json.dump(lang, open(lang_path, 'w'), indent=2, ensure_ascii=False)

# ---------- stand-in menu picture: dark stone cover with gold trim (like the book), two cream pages ----------
random.seed(4)
img = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
d = ImageDraw.Draw(img)
for x in range(256):
    for y in range(180):
        v = random.choice((52, 58, 61, 66, 72))
        img.putpixel((x, y), (v, v, v + 2, 255))
GOLD, GOLD2 = (231, 186, 52, 255), (176, 128, 30, 255)
d.rectangle([0, 0, 255, 179], outline=GOLD2); d.rectangle([2, 2, 253, 177], outline=GOLD)
for cx, cy in ((4, 4), (251, 4), (4, 175), (251, 175)): d.rectangle([cx - 3, cy - 3, cx + 3, cy + 3], fill=GOLD)
for (x0, x1) in ((10, 126), (130, 246)):
    for x in range(x0, x1 + 1):
        for y in range(10, 171):
            v = random.choice((0, 0, 0, -6, 4))
            img.putpixel((x, y), (244 + min(v, 4) - 4, 236 + v - 4, 214 + v - 4, 255))
    d.rectangle([x0, 10, x1, 170], outline=(196, 180, 150, 255))
d.line([(127, 8), (127, 172)], fill=(40, 40, 42, 255), width=1); d.line([(128, 8), (128, 172)], fill=GOLD2, width=1)
d.line([(129, 8), (129, 172)], fill=(40, 40, 42, 255), width=1)
for x in (124, 125): d.line([(x, 11), (x, 169)], fill=(222, 210, 184, 255))
for x in (131, 132): d.line([(x, 11), (x, 169)], fill=(222, 210, 184, 255))
os.makedirs(f'{A}/textures/gui', exist_ok=True)
img.save(f'{A}/textures/gui/bestiary.png')
print('bestiary done')
