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
put(f'{D}/tags/entity_type/organic.json', {'values': ['craftsmithing:lesser_cactoid', 'craftsmithing:lurker', 'craftsmithing:sludge', 'craftsmithing:dreep', 'craftsmithing:terra_tortoise']})
put(f'{D}/tags/entity_type/non_physical.json', {'values': ['craftsmithing:ghosty']})
# undead too, so Smite works on it and healing/harming potions swap like on zombies
put('src/main/resources/data/minecraft/tags/entity_type/undead.json', {'replace': False, 'values': ['craftsmithing:ghosty']})
# ---------- physical damage types (item tags) ----------
put(f'{D}/tags/item/pierce_weapons.json', {'values': ['craftsmithing:crafted_pickaxe', opt('#minecraft:pickaxes'), 'minecraft:trident']})
put(f'{D}/tags/item/slash_weapons.json', {'values': ['craftsmithing:crafted_sword', 'craftsmithing:crafted_axe', 'craftsmithing:crafted_hoe',
                                                     opt('#minecraft:swords'), opt('#minecraft:axes'), opt('#minecraft:hoes')]})
put(f'{D}/tags/item/blunt_weapons.json', {'values': ['craftsmithing:crafted_shovel', 'craftsmithing:crafted_sledgehammer', 'craftsmithing:crafted_cane', 'craftsmithing:repair_hammer', opt('#minecraft:shovels'), 'minecraft:mace']})

# ---------- the living rock ----------
def chance(item, p, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': item}
    if hi > 1: e['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return {'rolls': 1, 'entries': [e], 'conditions': [{'condition': 'minecraft:random_chance_with_enchanted_bonus',
             'enchantment': 'minecraft:looting', 'unenchanted_chance': p, 'enchanted_chance': {'type': 'minecraft:linear', 'base': p + 0.05, 'per_level_above_first': 0.05}}]}
GEM_DROPS = [('craftsmithing:amber', 0.25), ('minecraft:emerald', 0.05), ('minecraft:amethyst_shard', 0.12),
             ('craftsmithing:ruby', 0.04), ('craftsmithing:topaz', 0.04), ('craftsmithing:sapphire', 0.04)]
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

# ---------- the lesser cactoid ----------
put(f'{D}/loot_table/entities/lesser_cactoid.json', {'type': 'minecraft:entity', 'pools': [
    {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'craftsmithing:cactoid_meat', 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}},
        {'function': 'minecraft:furnace_smelt', 'conditions': [{'condition': 'minecraft:entity_properties', 'entity': 'this',
            'predicate': {'flags': {'is_on_fire': True}}}]},
        {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]}]}]})
put(f'{D}/neoforge/biome_modifier/lesser_cactoid_spawns.json', {'type': 'neoforge:add_spawns', 'biomes': ['minecraft:plains', 'minecraft:sunflower_plains'],
    'spawners': {'type': 'craftsmithing:lesser_cactoid', 'weight': 8, 'minCount': 3, 'maxCount': 3}})
put(f'{A}/models/item/lesser_cactoid_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
for kind, time in (('smelting', 200), ('smoking', 100), ('campfire_cooking', 600)):
    put(f'{D}/recipe/cooked_cactoid_meat_from_{kind}.json', {'type': f'minecraft:{kind}', 'category': 'food',
        'ingredient': {'item': 'craftsmithing:cactoid_meat'}, 'result': {'id': 'craftsmithing:cooked_cactoid_meat'}, 'experience': 0.35, 'cookingtime': time})
put(f'{A}/bestiary/lesser_cactoid.json', {'entity': 'craftsmithing:lesser_cactoid', 'faction': 'corrupted_amber', 'drops': ['craftsmithing:cactoid_meat']})

# ---------- the sludge ----------
put(f'{D}/tags/entity_type/sludge_food.json', {'values': ['minecraft:chicken', 'minecraft:pig', 'minecraft:sheep', 'minecraft:cow', 'minecraft:rabbit']})
put(f'{D}/loot_table/entities/sludge.json', {'type': 'minecraft:entity', 'pools': [
    {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:slime_ball', 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 3}},
        {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]}]}]})
put(f'{D}/neoforge/biome_modifier/sludge_spawns.json', {'type': 'neoforge:add_spawns', 'biomes': '#minecraft:is_overworld',
    'spawners': {'type': 'craftsmithing:sludge', 'weight': 2, 'minCount': 1, 'maxCount': 2}})
put(f'{A}/models/item/sludge_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
put(f'{A}/bestiary/sludge.json', {'entity': 'craftsmithing:sludge', 'faction': 'corrupted_amber', 'drops': ['minecraft:slime_ball']})

# ---------- the dreep: 16 colours of wool and fall-proof wool blocks ----------
DYE_NAMES = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple', 'blue',
             'brown', 'green', 'red', 'black']
title = lambda c: c.replace('_', ' ').title()
put(f'{A}/models/item/dreep_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
put(f'{A}/bestiary/dreep.json', {'entity': 'craftsmithing:dreep', 'faction': 'farm_animals', 'drops': ['craftsmithing:dreep_wool_white']})
put(f'{D}/tags/item/dreep_wool.json', {'values': [f'craftsmithing:dreep_wool_{c}' for c in DYE_NAMES]})
put(f'{D}/tags/item/dreep_wool_blocks.json', {'values': [f'craftsmithing:dreep_wool_block_{c}' for c in DYE_NAMES]})
put('src/main/resources/data/minecraft/tags/block/wool.json', {'replace': False, 'values': [f'craftsmithing:dreep_wool_block_{c}' for c in DYE_NAMES]})
for c in DYE_NAMES:
    b = f'dreep_wool_block_{c}'
    put(f'{A}/blockstates/{b}.json', {'variants': {'': {'model': f'craftsmithing:block/{b}'}}})
    put(f'{A}/models/block/{b}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'minecraft:block/{c}_wool'}})
    put(f'{A}/models/item/{b}.json', {'parent': f'craftsmithing:block/{b}'})
    put(f'{D}/loot_table/blocks/{b}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'craftsmithing:{b}'}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    put(f'{D}/recipe/{b}.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'group': 'dreep_wool_block',
        'pattern': ['##', '##'], 'key': {'#': {'item': f'craftsmithing:dreep_wool_{c}'}}, 'result': {'id': f'craftsmithing:{b}', 'count': 1}})
    put(f'{D}/recipe/dye_dreep_wool_{c}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': 'dye_dreep_wool',
        'ingredients': [{'item': f'minecraft:{c}_dye'}, {'tag': 'craftsmithing:dreep_wool'}], 'result': {'id': f'craftsmithing:dreep_wool_{c}', 'count': 1}})
    put(f'{D}/recipe/dye_{b}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'group': 'dye_dreep_wool_block',
        'ingredients': [{'item': f'minecraft:{c}_dye'}, {'tag': 'craftsmithing:dreep_wool_blocks'}], 'result': {'id': f'craftsmithing:{b}', 'count': 1}})
LANG_DREEP = {'entity.craftsmithing.dreep': 'Dreep', 'item.craftsmithing.dreep_spawn_egg': 'Dreep Spawn Egg',
    'faction.craftsmithing.farm_animals': 'Farm Animals',
    'bestiary.craftsmithing.dreep.habitat': 'With flocks of sheep',
    'bestiary.craftsmithing.dreep.lore': 'The dreep is not actually a sheep, but a different mammal entirely. Dreeps tend to be found in flocks '
        'of sheep, and unlike sheep they are carnivores. It seems symbiotic in nature: the sheep get protection from predators and the dreep '
        'gets food. A wolf is all teeth until it mistakes a dreep for prey; oh, how the tables have turned. They come in many colours like '
        'sheep, and many ranchers keep them around as guards for the flock, but also for their soft wool. Note that shearing a dreep will '
        'hurt it and anger the beast, as the wool seems to actually be its body and stomach. Organic by nature, but some anomalies are best '
        'left unknown. Feeding them meat will make them shake off any extra wool without angering the beast. Their wool can be made into '
        'blocks that look like normal sheep wool but negate all fall damage.'}
for c in DYE_NAMES:
    LANG_DREEP[f'item.craftsmithing.dreep_wool_{c}'] = f'{title(c)} Dreep Wool'
    LANG_DREEP[f'block.craftsmithing.dreep_wool_block_{c}'] = f'{title(c)} Dreep Wool Block'

# ---------- the terra tortoise ----------
put(f'{D}/tags/item/terra_tortoise_food.json', {'values': ['minecraft:apple', 'minecraft:sweet_berries', 'minecraft:glow_berries',
    'minecraft:melon_slice', 'minecraft:chorus_fruit']})
put(f'{D}/neoforge/biome_modifier/terra_tortoise_spawns.json', {'type': 'neoforge:add_spawns',
    'biomes': ['minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:river'],
    'spawners': {'type': 'craftsmithing:terra_tortoise', 'weight': 3, 'minCount': 1, 'maxCount': 3}})
put('src/main/resources/data/minecraft/tags/entity_type/can_breathe_under_water.json', {'replace': False, 'values': ['craftsmithing:terra_tortoise']})  # never drowns
put(f'{A}/models/item/terra_tortoise_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
put(f'{A}/bestiary/terra_tortoise.json', {'entity': 'craftsmithing:terra_tortoise', 'faction': 'dragons', 'drops': ['craftsmithing:terra_tortoise_shell_piece']})
LANG_DREEP.update({'entity.craftsmithing.terra_tortoise': 'Terra Tortoise', 'item.craftsmithing.terra_tortoise_spawn_egg': 'Terra Tortoise Spawn Egg',
    'item.craftsmithing.terra_tortoise_shell_piece': 'Terra Tortoise Shell Piece', 'faction.craftsmithing.dragons': 'Dragons',
    'bestiary.craftsmithing.terra_tortoise.habitat': 'Plains, near rivers and ponds',
    'bestiary.craftsmithing.terra_tortoise.lore': 'Like the cactoids, these shelled reptiles have been displaced from a different dimension, '
        'and by all accounts the same one. Oddly, terra tortoises are not related to tortoises at all, but are a subspecies of dragon known '
        'as drakes. That is funny when you compare a terra tortoise to a massive, terrifying ground dragon that can breathe destructive '
        'breath and crush most other dragons, but the signs are there: the long neck, the fact that they have biome subspecies, and the fact '
        'that they love to hoard gold if given the chance. The similarity ends there, though: for one, the shell; two, they only eat fruit; '
        'and three, they are dumber than a sludge, and their heads can fit inside their own shells. These beasts are adorable and can often '
        'be seen around plains near rivers and ponds. They can\'t swim, but they can float if most of the body is in the shell, they can '
        'crawl along the bottom of the water, and they can breathe in water. Their shells are hard and often used for armour, though metal '
        'is still better. They love to be brushed, and will often scrape off some loose shell over time, so keep them alive!'})

# ---------- the ghosty ----------
put(f'{D}/loot_table/entities/ghosty.json', {'type': 'minecraft:entity', 'pools': [
    {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'craftsmithing:ghosty_cloth', 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}},
        {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]}]}]})
put(f'{D}/neoforge/biome_modifier/ghosty_spawns.json', {'type': 'neoforge:add_spawns', 'biomes': '#minecraft:is_overworld',
    'spawners': {'type': 'craftsmithing:ghosty', 'weight': 15, 'minCount': 1, 'maxCount': 3}})
put(f'{A}/models/item/ghosty_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
put(f'{A}/bestiary/ghosty.json', {'entity': 'craftsmithing:ghosty', 'faction': 'unorganized_undead', 'drops': ['craftsmithing:ghosty_cloth']})

# ---------- demolitionist: blast damage and the primitive grenade ----------
put(f'{D}/damage_type/blast.json', {'exhaustion': 0.1, 'message_id': 'craftsmithing.blast', 'scaling': 'when_caused_by_living_non_player'})
put('src/main/resources/data/minecraft/tags/damage_type/is_explosion.json', {'replace': False, 'values': ['craftsmithing:blast']})
put(f'{D}/tags/block/mineable/sledgehammer.json', {'values': ['#minecraft:mineable/pickaxe', '#minecraft:mineable/axe']})
put(f'{D}/weapon_attributes/crafted_sledgehammer.json', {'parent': 'bettercombat:hammer'})
put(f'{D}/tags/entity_type/slimes.json', {'values': ['minecraft:slime', 'minecraft:magma_cube', 'craftsmithing:lesser_cactoid', 'craftsmithing:sludge']})
put(f'{D}/weapon_attributes/crafted_cane.json', {'parent': 'bettercombat:mace'})
put(f'{D}/tags/item/blast_weapons.json', {'values': ['craftsmithing:primitive_grenade']})

# ---------- the lurker ----------
def drop(item, hi):
    return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item, 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': hi}},
        {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]}]}
put(f'{D}/loot_table/entities/lurker.json', {'type': 'minecraft:entity', 'pools': [drop('craftsmithing:lurker_horn', 2), drop('minecraft:gunpowder', 2)]})
put(f'{D}/neoforge/biome_modifier/lurker_spawns.json', {'type': 'neoforge:add_spawns', 'biomes': '#minecraft:is_overworld',
    'spawners': {'type': 'craftsmithing:lurker', 'weight': 40, 'minCount': 1, 'maxCount': 1}})
put(f'{A}/models/item/lurker_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
put(f'{A}/bestiary/lurker.json', {'entity': 'craftsmithing:lurker', 'faction': 'unorganized_monsters', 'drops': ['craftsmithing:lurker_horn', 'minecraft:gunpowder']})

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
    'bestiary.craftsmithing.read_lore': 'Read lore >', 'bestiary.craftsmithing.factions': 'Factions', 'bestiary.craftsmithing.unseen_page': "You haven't seen this creature yet.", 'bestiary.craftsmithing.back': '< Back',
    'bestiary.craftsmithing.weak.concrete': 'Blunt, pierce, gold', 'bestiary.craftsmithing.resists.concrete': 'Slash',
    'bestiary.craftsmithing.weak.organic': 'Slash, rot', 'bestiary.craftsmithing.resists.organic': 'Nothing',
    'bestiary.craftsmithing.weak.non_physical': 'Blunt, silver, magic', 'bestiary.craftsmithing.resists.non_physical': 'Physical hits',
    'bestiary.craftsmithing.weak.unknown': 'Unknown', 'bestiary.craftsmithing.resists.unknown': 'Unknown',
    'entity.craftsmithing.lesser_cactoid': 'Lesser Cactoid',
    'item.craftsmithing.lesser_cactoid_spawn_egg': 'Lesser Cactoid Spawn Egg',
    'item.craftsmithing.cactoid_meat': 'Cactoid Meat', 'item.craftsmithing.cooked_cactoid_meat': 'Cooked Cactoid Meat',
    'bestiary.craftsmithing.lesser_cactoid.habitat': 'Plains, by day, in groups of three',
    'bestiary.craftsmithing.lesser_cactoid.lore': 'A creature from a completely different dimension. Although they look like plants, cactoids are more '
        'closely related to slimes: they reproduce the same way, by eating and then splitting, and like slimes they come in many different types. '
        'It is unknown what displaced them so far; some types have even been seen in the Nether. What is known is that they are related to other '
        'slimes and to the corrupted amber jelly. But unlike most creatures the amber corrupts, slimes seem immune to the hostility it causes. '
        'Like all slimes, alchemists tend to keep them as pets and as cattle, for the prickles they produce when eating. There are many types of '
        'cactoid in the world, so explore to find more.',
    'entity.craftsmithing.ghosty': 'Ghosty', 'item.craftsmithing.ghosty_spawn_egg': 'Ghosty Spawn Egg',
    'item.craftsmithing.ghosty_cloth': 'Ghosty Cloth',
    'faction.craftsmithing.unorganized_undead': 'Unorganized Undead',
    'bestiary.craftsmithing.ghosty.habitat': 'Anywhere under the night sky, in ones to threes. Burns in sunlight',
    'bestiary.craftsmithing.ghosty.lore': 'Ghosties are nothing more than an annoyance, often attacking from above, and right while you are '
        'being attacked by other hostiles. A ghosty drifts through walls, rises high above its target, giggles, then dives head first. '
        'But oh, does it feel good when one misses and face-plants into a wall or even the floor... who\'s laughing now!! '
        'A raised shield works just as well, and a dizzy ghosty takes extra damage. Shovels and silver hit them hardest.',
    'item.craftsmithing.grenade_base': 'Grenade Base', 'item.craftsmithing.grenade_trigger': 'Grenade Trigger',
    'part.craftsmithing.grenade_base': 'Grenade Base', 'part.craftsmithing.grenade_trigger': 'Grenade Trigger',
    'item.craftsmithing.primitive_grenade': 'Primitive Grenade',
    'entity.craftsmithing.primitive_grenade': 'Primitive Grenade',
    'item.craftsmithing.demolition_kit_blueprint': 'Demolition Kit Blueprint',
    'tooltip.craftsmithing.grenade_stats': 'Blast: %s damage, %s block radius',
    'tooltip.craftsmithing.grenade_fuse': 'Fuse: %s seconds. Breaks no blocks',
    'tooltip.craftsmithing.grenade_base': 'Base: %s', 'tooltip.craftsmithing.grenade_trigger': 'Trigger: %s',
    'tooltip.craftsmithing.grenade_filling': 'Filling: %s',
    'screen.craftsmithing.base': 'Base', 'screen.craftsmithing.trigger': 'Trigger', 'screen.craftsmithing.filling': 'Filling',
    'screen.craftsmithing.radius': 'Radius: %s blocks',
    'damage_type.craftsmithing.blast': 'Blast',
    'death.attack.craftsmithing.blast': '%1$s was blown up',
    'death.attack.craftsmithing.blast.player': '%1$s was blown up by %2$s',
    'death.attack.craftsmithing.blast.item': '%1$s was blown up by %2$s using %3$s',
    'bestiary.craftsmithing.weapons': 'Weapons',
    'bestiary.craftsmithing.strong_vs': 'Strong against', 'bestiary.craftsmithing.weak_vs': 'Weak against',
    'bestiary.craftsmithing.nothing': 'Nothing in particular',
    'bestiary.craftsmithing.weapon.crafted_sword': 'Slashes cut living things deep, but barely scratch stone.',
    'bestiary.craftsmithing.weapon.crafted_pickaxe': 'A pick\'s point cracks stone and constructs open.',
    'bestiary.craftsmithing.weapon.crafted_axe': 'A heavy slash: great on the living, poor on stone.',
    'bestiary.craftsmithing.weapon.crafted_shovel': 'A flat, blunt whack. Even ghosts feel it.',
    'bestiary.craftsmithing.weapon.crafted_hoe': 'A quick slash, best on things that grow and breathe.',
    'bestiary.craftsmithing.weapon.repair_hammer': 'Made for mending golems, but a blunt hit cracks stone all the same.',
    'bestiary.craftsmithing.weapon.primitive_grenade': 'Throw it and step back: a 3 second fuse, then a blast that shatters stone. Ghosts mostly shrug it off.',
    'item.craftsmithing.sledgehammer_head': 'Sledgehammer Head', 'item.craftsmithing.sledgehammer_head.named': '%s Sledgehammer Head',
    'part.craftsmithing.sledgehammer_head': 'Sledgehammer Head',
    'item.craftsmithing.crafted_sledgehammer': 'Sledgehammer', 'item.craftsmithing.crafted_sledgehammer.named': '%s Sledgehammer',
    'item.craftsmithing.crafted_sledgehammer.mixed': '%s-Headed Sledgehammer',
    'tooltip.craftsmithing.upper_rod': 'Upper rod: %s', 'screen.craftsmithing.upper_rod': 'Upper Rod',
    'message.craftsmithing.harvest.smashed': 'Smashed! Tool XP: %s', 'message.craftsmithing.harvest.perfect_smash': 'Perfect smash! Tool XP: %s',
    'bestiary.craftsmithing.weapon.crafted_sledgehammer': 'Slow, heavy and two-handed. Cracks stone and ghosts alike, and smashes a plus of five blocks at once, leaving nothing behind.',
    'entity.craftsmithing.lurker': 'Lurker', 'item.craftsmithing.lurker_spawn_egg': 'Lurker Spawn Egg',
    'item.craftsmithing.lurker_horn': 'Lurker Horn', 'material.craftsmithing.horn': 'Horn',
    'faction.craftsmithing.unorganized_monsters': 'Unorganized Monsters',
    'bestiary.craftsmithing.lurker.habitat': 'Anywhere dark in the Overworld, alone, like creepers',
    'bestiary.craftsmithing.lurker.lore': 'Lurkers are the angry cousins of the creeper, and unlike creepers they don\'t explode. Even odder, they '
        'seem hostile to all other mobs except creepers, animals, villagers and their iron golems, and so iron golems don\'t attack them. '
        'Cats still scare them off. Oddly, lurkers are still hostile to the master builder race: players. They often charge after their '
        'targets, knocking them back and off of cliffs. Their sturdy hide gives them natural armor. Their horns are sturdy too, and often '
        'used for tool shafts for some extra durability. When used for explosives, horn seems immune to breaking in the blast, so the parts '
        'can be gotten back, all but the explosive powders; and any tool made with horn is also immune to explosions while dropped.',
    'item.craftsmithing.cane_grip': 'Cane Grip', 'item.craftsmithing.cane_grip.named': '%s Cane Grip', 'part.craftsmithing.cane_grip': 'Cane Grip',
    'item.craftsmithing.crafted_cane': 'Cane', 'item.craftsmithing.crafted_cane.named': '%s Cane', 'item.craftsmithing.crafted_cane.mixed': '%s-Gripped Cane',
    'item.craftsmithing.alchemist_kit_blueprint': 'Alchemist Kit Blueprint',
    'tooltip.craftsmithing.cane_grip': 'Grip: %s',
    'tooltip.craftsmithing.cane_slimes': 'Pushes slimes away without hurting them',
    'tooltip.craftsmithing.cane_walk': 'In the off hand: %s%% faster walking',
    'bestiary.craftsmithing.weapon.crafted_cane': 'A tool most alchemists use to safely push slimes away without hurting them or making them mad (they also think it is fun). It keeps other mobs away and makes a fine walking stick. Truly a versatile tool... though not one to recommend for battle.',
    'item.craftsmithing.spewer_body': 'Spewer Body', 'item.craftsmithing.spewer_body.named': '%s Spewer Body', 'part.craftsmithing.spewer_body': 'Spewer Body',
    'item.craftsmithing.spewer_fan': 'Spewer Fan', 'item.craftsmithing.spewer_fan.named': '%s Spewer Fan', 'part.craftsmithing.spewer_fan': 'Spewer Fan',
    'item.craftsmithing.spewer_tank': 'Spewer Tank', 'item.craftsmithing.spewer_tank.named': '%s Spewer Tank', 'part.craftsmithing.spewer_tank': 'Spewer Tank',
    'item.craftsmithing.primitive_spewer': 'Primitive Spewer', 'entity.craftsmithing.spewer_shot': 'Spewed Liquid',
    'screen.craftsmithing.fan': 'Fan', 'screen.craftsmithing.body': 'Body', 'screen.craftsmithing.tank': 'Tank',
    'tooltip.craftsmithing.spewer_fan': 'Fan: %s', 'tooltip.craftsmithing.spewer_body': 'Body: %s', 'tooltip.craftsmithing.spewer_tank': 'Tank: %s',
    'tooltip.craftsmithing.spewer_capacity': 'Tank: %s shots',
    'tooltip.craftsmithing.spewer_rate': '%s shots a second',
    'tooltip.craftsmithing.spewer_lava': 'Can suck up water and lava',
    'tooltip.craftsmithing.spewer_water_only': 'Water only (lava needs all iron, lead or silver parts)',
    'tooltip.craftsmithing.spewer_mode_suck': 'Mode: Suck', 'tooltip.craftsmithing.spewer_mode_fire': 'Mode: Fire',
    'tooltip.craftsmithing.spewer_contents': '%s: %s / %s', 'tooltip.craftsmithing.spewer_tank_empty': 'Empty (holds %s)',
    'tooltip.craftsmithing.spewer_keys': 'Hold right-click to use, R to swap modes',
    'tooltip.craftsmithing.spewer_empty': 'The tank is empty: press R and suck some up',
    'tooltip.craftsmithing.spewer_full': 'The tank is full',
    'tooltip.craftsmithing.spewer_broken': 'This spewer is worn out',
    'tooltip.craftsmithing.spewer_too_weak': 'Too weak for lava: every part must be iron, lead or silver',
    'tooltip.craftsmithing.spewer_mixed': 'Fire off what\'s in the tank before sucking up something else',
    'fluid.craftsmithing.water': 'Water', 'fluid.craftsmithing.lava': 'Lava',
    'key.craftsmithing.swap_spell': 'Swap spell (tap) / spell wheel (hold) / spewer mode',
    'entity.craftsmithing.sludge': 'Sludge', 'item.craftsmithing.sludge_spawn_egg': 'Sludge Spawn Egg', 'effect.craftsmithing.acid': 'Acid',
    'bestiary.craftsmithing.sludge.habitat': 'Rarely, anywhere in the Overworld',
    'bestiary.craftsmithing.sludge.lore': 'The sludge is a race of slimes that knows only one thing: "eat?" Green sludges tend to live in sewers '
        'and ruins, and can be seen at sunrise as they come out to eat the remains of the undead that failed to hide from the sun. They are '
        'known for eating farm animals whole, and they can eat and digest anything given to them. They are full of acid, so whatever they eat '
        'only lasts a second or two. Ranchers keep them around because they are really easy to feed, and they produce "green plots", which '
        'are used in the alchemical engine to make green things.',
    'bestiary.craftsmithing.living_rock.habitat': 'Caves, above the deepslate',
    'bestiary.craftsmithing.living_rock.lore': 'Once an endangered species, hunted down for the gems inside them. Over the years they fell victim '
        'to corrupted amber jelly, which seeped into their minds. Now only a few uninfected Living Rocks remain, and the rest attack '
        'anything that comes near.',
})
lang.update(LANG_DREEP)
json.dump(lang, open(lang_path, 'w'), indent=2, ensure_ascii=False)

# ---------- the menu picture: painted in blockbench/bestiary_menu.bbmodel (256x180) ----------
import base64, io
m = json.load(open('blockbench/bestiary_menu.bbmodel'))
img = Image.open(io.BytesIO(base64.b64decode(m['textures'][0]['source'].split(',')[1]))).convert('RGBA')
os.makedirs(f'{A}/textures/gui', exist_ok=True)
img.save(f'{A}/textures/gui/bestiary.png')
print('bestiary done')
