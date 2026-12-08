"""Writes the data for tin, lead and silver (ores, raw, ingots, nuggets, blocks) and the forge's blocks.
Textures come from the first Craftsmithing. Run from the repository's top folder: python3 tools/metals.py"""
import json, os

R = 'src/main/resources'
A = f'{R}/assets/craftsmithing'
D = f'{R}/data'
METALS = {  # name: (tool needed, vein size, veins per chunk, lowest, highest)
    'tin': ('stone', 9, 12, 0, 96),
    'lead': ('stone', 8, 8, -32, 48),
    'silver': ('iron', 7, 6, -48, 32),
}

def put(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, 'w'), indent=2)

def merge_tag(path, values):
    old = json.load(open(path))['values'] if os.path.exists(path) else []
    put(path, {'replace': False, 'values': old + [v for v in values if v not in old]})

def cube(name, tex): put(f'{A}/models/block/{name}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex}})
def state(name): put(f'{A}/blockstates/{name}.json', {'variants': {'': {'model': f'craftsmithing:block/{name}'}}})
def block_item(name): put(f'{A}/models/item/{name}.json', {'parent': f'craftsmithing:block/{name}'})
def flat_item(name): put(f'{A}/models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'craftsmithing:item/{name}'}})
def drops_self(name):
    put(f'{D}/craftsmithing/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0,
        'entries': [{'type': 'minecraft:item', 'name': f'craftsmithing:{name}'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
def ore_loot(name, raw):
    silk = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
    put(f'{D}/craftsmithing/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
        'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': f'craftsmithing:{name}', 'conditions': [silk]},
            {'type': 'minecraft:item', 'name': f'craftsmithing:{raw}', 'functions': [
                {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
                {'function': 'minecraft:explosion_decay'}]}]}]}]})
def ore_model(name, base, overlay):
    f = lambda t: {d: {'texture': t, 'cullface': d} for d in ('north', 'south', 'east', 'west', 'up', 'down')}
    put(f'{A}/models/block/{name}.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
        'textures': {'particle': base, 'base': base, 'overlay': overlay},
        'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': f('#base')}, {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': f('#overlay')}]})
def recipe(name, obj): put(f'{D}/craftsmithing/recipe/{name}.json', obj)
item = lambda i: {'item': i}

pickaxe, stone, iron = [], [], []
for m, (tool, size, count, lo, hi) in METALS.items():
    ore, dore, raw, rawb, ingot, nugget, blk = f'{m}_ore', f'deepslate_{m}_ore', f'raw_{m}', f'raw_{m}_block', f'{m}_ingot', f'{m}_nugget', f'{m}_block'
    ore_model(ore, 'minecraft:block/stone', f'craftsmithing:block/{m}_ore_overlay')
    ore_model(dore, 'minecraft:block/deepslate', f'craftsmithing:block/deepslate_{m}_ore_overlay')
    cube(blk, f'craftsmithing:block/{blk}'); cube(rawb, f'craftsmithing:block/{rawb}')
    for b in (ore, dore, blk, rawb): state(b); block_item(b)
    for i in (raw, ingot, nugget): flat_item(i)
    ore_loot(ore, raw); ore_loot(dore, raw); drops_self(blk); drops_self(rawb)
    blocks = [f'craftsmithing:{b}' for b in (ore, dore, blk, rawb)]
    pickaxe += blocks; (stone if tool == 'stone' else iron).extend(blocks)
    # tags (c: is shared with other mods, so their tin melts and smelts too)
    for t, vals in {f'ores/{m}': [ore, dore], f'storage_blocks/{m}': [blk], f'storage_blocks/raw_{m}': [rawb]}.items():
        put(f'{D}/c/tags/block/{t}.json', {'replace': False, 'values': [f'craftsmithing:{v}' for v in vals]})
        merge_tag(f'{D}/c/tags/block/{t.split("/")[0]}.json', [f'#c:{t}'])
    merge_tag(f'{D}/c/tags/block/ores_in_ground/stone.json', [f'craftsmithing:{ore}'])
    merge_tag(f'{D}/c/tags/block/ores_in_ground/deepslate.json', [f'craftsmithing:{dore}'])
    items = {f'ores/{m}': [ore, dore], f'raw_materials/{m}': [raw], f'ingots/{m}': [ingot], f'nuggets/{m}': [nugget],
             f'storage_blocks/{m}': [blk], f'storage_blocks/raw_{m}': [rawb]}
    for t, vals in items.items():
        put(f'{D}/c/tags/item/{t}.json', {'replace': False, 'values': [f'craftsmithing:{v}' for v in vals]})
        merge_tag(f'{D}/c/tags/item/{t.split("/")[0]}.json', [f'#c:{t}'])
    # recipes
    for src, how, t in ((f'#c:raw_materials/{m}', 'smelting', 200), (f'#c:raw_materials/{m}', 'blasting', 100), (f'#c:ores/{m}', 'smelting', 200), (f'#c:ores/{m}', 'blasting', 100)):
        kind = 'raw' if 'raw' in src else 'ore'
        recipe(f'{ingot}_from_{how}_{kind}', {'type': f'minecraft:{how}', 'category': 'misc', 'ingredient': {'tag': src[1:]},
                                             'result': {'id': f'craftsmithing:{ingot}'}, 'experience': 0.7, 'cookingtime': t})
    recipe(f'{nugget}', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'tag': f'c:ingots/{m}'}], 'result': {'id': f'craftsmithing:{nugget}', 'count': 9}})
    recipe(f'{ingot}_from_nuggets', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['###', '###', '###'],
                                    'key': {'#': {'tag': f'c:nuggets/{m}'}}, 'result': {'id': f'craftsmithing:{ingot}'}})
    recipe(f'{blk}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['###', '###', '###'],
                     'key': {'#': {'tag': f'c:ingots/{m}'}}, 'result': {'id': f'craftsmithing:{blk}'}})
    recipe(f'{ingot}_from_block', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'tag': f'c:storage_blocks/{m}'}],
                                  'result': {'id': f'craftsmithing:{ingot}', 'count': 9}})
    recipe(f'{rawb}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['###', '###', '###'],
                      'key': {'#': {'tag': f'c:raw_materials/{m}'}}, 'result': {'id': f'craftsmithing:{rawb}'}})
    recipe(f'{raw}_from_block', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'tag': f'c:storage_blocks/raw_{m}'}],
                                'result': {'id': f'craftsmithing:{raw}', 'count': 9}})
    # world generation (from the first Craftsmithing)
    put(f'{D}/craftsmithing/worldgen/configured_feature/ore_{m}.json', {'type': 'minecraft:ore', 'config': {'size': size, 'discard_chance_on_air_exposure': 0.0, 'targets': [
        {'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:stone_ore_replaceables'}, 'state': {'Name': f'craftsmithing:{ore}'}},
        {'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:deepslate_ore_replaceables'}, 'state': {'Name': f'craftsmithing:{dore}'}}]}})
    put(f'{D}/craftsmithing/worldgen/placed_feature/ore_{m}.json', {'feature': f'craftsmithing:ore_{m}', 'placement': [
        {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:trapezoid', 'min_inclusive': {'absolute': lo}, 'max_inclusive': {'absolute': hi}}},
        {'type': 'minecraft:biome'}]})
    put(f'{D}/craftsmithing/neoforge/biome_modifier/ore_{m}.json', {'type': 'neoforge:add_features', 'biomes': '#minecraft:is_overworld',
                                                                    'features': f'craftsmithing:ore_{m}', 'step': 'underground_ores'})


# ---------- gems: deepslate ores that drop the gem (like diamonds), and 9-gem blocks ----------
GEMS = {  # name: (veins per chunk, vein size, lowest, highest)
    'amber': (6, 6, -24, 0), 'topaz': (4, 5, -40, -8), 'sapphire': (3, 4, -56, -24), 'ruby': (2, 4, -64, -40)}
for g, (count, size, lo, hi) in GEMS.items():
    ore, blk = f'deepslate_{g}_ore', f'{g}_block'
    for b in (ore, blk): state(b); block_item(b)
    ore_loot(ore, g); drops_self(blk)
    pickaxe += [f'craftsmithing:{ore}', f'craftsmithing:{blk}']; iron += [f'craftsmithing:{ore}', f'craftsmithing:{blk}']
    for t, vals in {f'ores/{g}': [ore], f'storage_blocks/{g}': [blk]}.items():
        put(f'{D}/c/tags/block/{t}.json', {'replace': False, 'values': [f'craftsmithing:{v}' for v in vals]})
        merge_tag(f'{D}/c/tags/block/{t.split("/")[0]}.json', [f'#c:{t}'])
    merge_tag(f'{D}/c/tags/block/ores_in_ground/deepslate.json', [f'craftsmithing:{ore}'])
    for t, vals in {f'ores/{g}': [ore], f'gems/{g}': [g], f'storage_blocks/{g}': [blk]}.items():
        put(f'{D}/c/tags/item/{t}.json', {'replace': False, 'values': [f'craftsmithing:{v}' for v in vals]})
        merge_tag(f'{D}/c/tags/item/{t.split("/")[0]}.json', [f'#c:{t}'])
    recipe(f'{blk}', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['###', '###', '###'],
                     'key': {'#': {'tag': f'c:gems/{g}'}}, 'result': {'id': f'craftsmithing:{blk}'}})
    recipe(f'{g}_from_block', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'tag': f'c:storage_blocks/{g}'}],
                              'result': {'id': f'craftsmithing:{g}', 'count': 9}})
    for how, t in (('smelting', 200), ('blasting', 100)):
        recipe(f'{g}_from_{how}_ore', {'type': f'minecraft:{how}', 'category': 'misc', 'ingredient': {'tag': f'c:ores/{g}'},
                                       'result': {'id': f'craftsmithing:{g}'}, 'experience': 1.0, 'cookingtime': t})
    put(f'{D}/craftsmithing/worldgen/configured_feature/ore_{g}.json', {'type': 'minecraft:ore', 'config': {'size': size, 'discard_chance_on_air_exposure': 0.5, 'targets': [
        {'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:deepslate_ore_replaceables'}, 'state': {'Name': f'craftsmithing:{ore}'}}]}})
    put(f'{D}/craftsmithing/worldgen/placed_feature/ore_{g}.json', {'feature': f'craftsmithing:ore_{g}', 'placement': [
        {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:trapezoid', 'min_inclusive': {'absolute': lo}, 'max_inclusive': {'absolute': hi}}},
        {'type': 'minecraft:biome'}]})
    put(f'{D}/craftsmithing/neoforge/biome_modifier/ore_{g}.json', {'type': 'neoforge:add_features', 'biomes': '#minecraft:is_overworld',
                                                                    'features': f'craftsmithing:ore_{g}', 'step': 'underground_ores'})

# the forge: drawn in code, so its blocks only need a particle texture
for b in ('forge', 'forge_part', 'training_yard', 'training_dummy_part', 'bounding_station', 'bounding_seat', 'resource_generator', 'resource_generator_part'):
    put(f'{A}/models/block/{b}.json', {'textures': {'particle': 'minecraft:block/deepslate_bricks'}})
    put(f'{A}/blockstates/{b}.json', {'multipart': [{'apply': {'model': f'craftsmithing:block/{b}'}}]})  # every state looks the same
pickaxe += ['craftsmithing:forge', 'craftsmithing:forge_part']
merge_tag(f'{D}/minecraft/tags/block/mineable/axe.json', ['craftsmithing:training_yard', 'craftsmithing:training_dummy_part', 'craftsmithing:bounding_station', 'craftsmithing:bounding_seat'])
pickaxe += ['craftsmithing:resource_generator', 'craftsmithing:resource_generator_part']
merge_tag(f'{D}/minecraft/tags/block/mineable/pickaxe.json', pickaxe)
merge_tag(f'{D}/minecraft/tags/block/needs_stone_tool.json', stone)
merge_tag(f'{D}/minecraft/tags/block/needs_iron_tool.json', iron)
merge_tag(f'{D}/minecraft/tags/item/beacon_payment_items.json', ['craftsmithing:tin_ingot', 'craftsmithing:lead_ingot', 'craftsmithing:silver_ingot'])

# the forge blueprint is in the failed workshop's hidden chest
put(f'{D}/craftsmithing/loot_table/chests/failed_workshop/hidden.json', {'type': 'minecraft:chest', 'pools': [
    {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'craftsmithing:forge_blueprint'}]}]})

# words
lang_path = f'{A}/lang/en_us.json'
lang = json.load(open(lang_path))
for m in METALS:
    M = m.capitalize()
    lang.update({f'block.craftsmithing.{m}_ore': f'{M} Ore', f'block.craftsmithing.deepslate_{m}_ore': f'Deepslate {M} Ore',
                 f'block.craftsmithing.{m}_block': f'Block of {M}', f'block.craftsmithing.raw_{m}_block': f'Block of Raw {M}',
                 f'item.craftsmithing.raw_{m}': f'Raw {M}', f'item.craftsmithing.{m}_ingot': f'{M} Ingot', f'item.craftsmithing.{m}_nugget': f'{M} Nugget'})
for m in ('copper', 'iron', 'gold', 'tin', 'lead', 'silver'): lang[f'metal.craftsmithing.{m}'] = f'Molten {m.capitalize()}'
for g in GEMS:
    G = g.capitalize()
    lang.update({f'item.craftsmithing.{g}': G, f'block.craftsmithing.deepslate_{g}_ore': f'Deepslate {G} Ore', f'block.craftsmithing.{g}_block': f'Block of {G}'})
lang.update({
    'block.craftsmithing.forge': 'Forge', 'block.craftsmithing.forge_part': 'Forge',
    'container.craftsmithing.forge': 'Forge',
    'item.craftsmithing.forge_blueprint': 'Tier 1 Station Blueprints',
    'tooltip.craftsmithing.station_blueprints.0': 'Right-click the air to pick a station',
    'tooltip.craftsmithing.station_blueprints.1': 'Right-click the ground to see where each block goes',
    'tooltip.craftsmithing.station_blueprints.2': 'Crouch + right-click its key block with an empty hand to build it',
    'tooltip.craftsmithing.station_blueprints.chosen': 'Showing: %s',
    'screen.craftsmithing.station_pick': 'Tier 1 Station Blueprints',
    'station.craftsmithing.forge': 'Forge',
    'station.craftsmithing.forge.needs': '24 Deepslate Bricks, 1 Blast Furnace, 2 Glass, 3 Cauldrons. Build it by crouching and right-clicking the blast furnace.',
    'station.craftsmithing.training_yard': 'Training Yard',
    'station.craftsmithing.training_yard.needs': '6 Hay Bales, 2 Blocks of Ruby, 2 Blocks of Emerald, 3 Fences, 1 Pumpkin. Build it by crouching and right-clicking the pumpkin.',
    'message.craftsmithing.station.chosen': 'Blueprints: %s',
    'message.craftsmithing.station.outline': '%s outline shown (crouch + right-click with the blueprints to hide it)',
    'message.craftsmithing.station.ready': 'Every block is in place: crouch + right-click the %s with an empty hand',
    'message.craftsmithing.forge.wrong': '%s blocks are still missing or wrong for the forge',
    'message.craftsmithing.forge.built': 'The forge is built! Fill it with lava to light it',
    'message.craftsmithing.forge.empty': 'The forge has no molten metal',
    'message.craftsmithing.forge.cooling': 'Still cooling...',
    'message.craftsmithing.forge.not_enough_block': 'Not enough %s for a block (it takes 9 ingots)',
    'message.craftsmithing.forge.not_enough_ingot': 'Not enough %s for an ingot',
    'tooltip.craftsmithing.forge.tank_empty': 'Empty (holds %s ingots)',
    'tooltip.craftsmithing.forge.layer': '%s: %s',
    'tooltip.craftsmithing.forge.pours_next': '  (pours next)',
    'tooltip.craftsmithing.forge.total': 'Total: %s / %s ingots',
    'tooltip.craftsmithing.forge.click_layer': 'Click a metal to pour it next',
    'tooltip.craftsmithing.forge.how_to_pour': 'Right-click a mould on the side of the forge to pour',
    'tooltip.craftsmithing.forge.lava': 'Lava bucket',
    'block.craftsmithing.training_yard': 'Training Dummy', 'block.craftsmithing.training_dummy_part': 'Training Dummy',
    'tooltip.craftsmithing.training_xp': 'Training XP: %s',
    'message.craftsmithing.training.wrong': '%s blocks are still missing or wrong for the training yard',
    'message.craftsmithing.training.built': 'The training yard is built! Right-click the dummy with a sword or bow you made to train',
    'message.craftsmithing.training.start': 'Training! Hit the part of the dummy that winds up. Press Escape to stop',
    'message.craftsmithing.training.busy': 'Someone else is training here',
    'message.craftsmithing.training.need_weapon': 'Hold a sword or bow you made to train',
    'message.craftsmithing.training.floor': "The training yard's floor isn't whole",
    'message.craftsmithing.training.blocked': 'Blocked! Weapon XP: %s',
    'message.craftsmithing.training.too_slow': 'Too slow! The dummy got you',
    'message.craftsmithing.training.wrong_side': 'Wrong side! The dummy got you',
    'message.craftsmithing.training.dummy': '<Training Dummy> %s',
    'message.craftsmithing.training.dummy.rest': "You're worn out! Go get some sleep and come back with more energy.",
    'station.craftsmithing.bounding_station': 'Bounding Station',
    'station.craftsmithing.bounding_station.needs': '5 Planks, 2 Blocks of Topaz, 2 Blocks of Sapphire (on opposite corners), then 2 Wool on top either side of the middle. Build it by crouching and right-clicking a wool.',
    'block.craftsmithing.bounding_station': 'Bounding Station', 'block.craftsmithing.bounding_seat': 'Bounding Station',
    'message.craftsmithing.bonding.missing': '%s blocks are still missing or wrong for the bounding station',
    'message.craftsmithing.bonding.built': 'The bounding station is built! Bring your Material Man or golem and right-click a seat',
    'message.craftsmithing.bonding.start': 'Treat Time with your %s! Pick the treat it wants. Press Escape or crouch to stop',
    'entity.craftsmithing.bond_seat': 'Seat',
    'message.craftsmithing.bonding.busy': 'Someone else is playing here',
    'message.craftsmithing.bonding.floor': "The bounding station's floor isn't whole",
    'message.craftsmithing.bonding.no_minion': 'Bring your Material Man or a powered golem of yours close by first',
    'message.craftsmithing.bonding.none_left': "You don't have any of that left",
    'message.craftsmithing.bonding.right_staff': 'Yum! Staff XP: %s',
    'message.craftsmithing.bonding.right_core': 'Yum! Core XP: %s',
    'message.craftsmithing.bonding.wrong': "That's not what it wanted!",
    'message.craftsmithing.bonding.too_slow': 'Too slow! It got grumpy waiting',
    'message.craftsmithing.bonding.speaks': '<%s> %s',
    'message.craftsmithing.bonding.tired': "I'm so tired... let's play again after you get some sleep.",
    'screen.craftsmithing.bonding': 'Treat Time',
    'screen.craftsmithing.bonding.pick': 'What does it want? Click a treat or press 1-3',
    'screen.craftsmithing.bonding.wait': '...',
    'station.craftsmithing.resource_generator': 'Resource Generator',
    'station.craftsmithing.resource_generator.needs': '8 Polished Deepslate, 5 Blocks of Amber: a row of 3 amber down the middle of the floor, a polished deepslate pillar each side of the middle with amber on top. Build it by crouching and right-clicking an amber on a pillar.',
    'block.craftsmithing.resource_generator': 'Resource Generator', 'block.craftsmithing.resource_generator_part': 'Resource Generator',
    'message.craftsmithing.harvest.missing': '%s blocks are still missing or wrong for the resource generator',
    'message.craftsmithing.harvest.built': 'The resource generator is built! Right-click it with a pickaxe, axe, shovel or hoe you made to start harvesting',
    'message.craftsmithing.harvest.start': 'Harvesting! Break the block when it glows. Press Escape to stop',
    'message.craftsmithing.harvest.busy': 'Someone else is harvesting here',
    'message.craftsmithing.harvest.need_tool': 'Hold a pickaxe, axe, shovel or hoe you made to harvest',
    'message.craftsmithing.harvest.floor': "The resource generator's floor isn't whole",
    'message.craftsmithing.harvest.harvested': 'Harvested! Tool XP: %s',
    'message.craftsmithing.harvest.perfect': 'Perfect! Tool XP: %s',
    'message.craftsmithing.harvest.lucky': 'Perfect, and a lucky %s! Tool XP: %s',
    'message.craftsmithing.harvest.too_early': "Too early! It wasn't ripe yet",
    'message.craftsmithing.harvest.too_slow': 'Too slow! It crumbled away',
    'message.craftsmithing.harvest.wrong_tool': "Wrong tool! It crumbled away",
    'message.craftsmithing.harvest.tired': "You're worn out! Go get some sleep before harvesting again.",
    'material.craftsmithing.copper': 'Copper', 'material.craftsmithing.tin': 'Tin', 'material.craftsmithing.iron': 'Iron',
    'material.craftsmithing.lead': 'Lead', 'material.craftsmithing.gold': 'Gold', 'material.craftsmithing.silver': 'Silver',
    'item.craftsmithing.part_mould': 'Part Mould',
    'tooltip.craftsmithing.part_mould': 'Right-click the forge with it to cast metal parts',
    'container.craftsmithing.casting': 'Casting',
    'screen.craftsmithing.casting.need_mould': 'Mould',
    'screen.craftsmithing.casting.empty': 'No molten metal in the forge',
    'screen.craftsmithing.casting.next': 'Pours next: %s (%s ingots)',
    'tooltip.craftsmithing.casting.cost': 'Costs %s ingots',
    'message.craftsmithing.casting.no_mould': 'Put a part mould in first',
    'message.craftsmithing.casting.not_enough': 'That takes %s ingots of %s',
    'message.craftsmithing.casting.bench_full': 'Every casting bench is busy: take out what has set first',
    'message.craftsmithing.casting.poured': 'Poured a %s into the casting bench: right-click it once it has set',
    'item.craftsmithing.axe_head': 'Axe Head', 'item.craftsmithing.axe_head.named': '%s Axe Head', 'part.craftsmithing.axe_head': 'Axe Head',
    'item.craftsmithing.crafted_axe': 'Axe', 'item.craftsmithing.crafted_axe.named': '%s Axe', 'item.craftsmithing.crafted_axe.mixed': '%s-Headed Axe',
    'item.craftsmithing.shovel_head': 'Shovel Head', 'item.craftsmithing.shovel_head.named': '%s Shovel Head', 'part.craftsmithing.shovel_head': 'Shovel Head',
    'item.craftsmithing.crafted_shovel': 'Shovel', 'item.craftsmithing.crafted_shovel.named': '%s Shovel', 'item.craftsmithing.crafted_shovel.mixed': '%s-Headed Shovel',
    'item.craftsmithing.hoe_head': 'Hoe Head', 'item.craftsmithing.hoe_head.named': '%s Hoe Head', 'part.craftsmithing.hoe_head': 'Hoe Head',
    'item.craftsmithing.crafted_hoe': 'Hoe', 'item.craftsmithing.crafted_hoe.named': '%s Hoe', 'item.craftsmithing.crafted_hoe.mixed': '%s-Headed Hoe',
    'item.craftsmithing.harvester_kit_blueprint': 'Harvester Kit Blueprint',
    'tooltip.craftsmithing.forge.heat': 'Lava left: %s%% (%s:%s)',
    'tooltip.craftsmithing.forge.no_heat': 'Cold: add a lava bucket',
})
json.dump(lang, open(lang_path, 'w'), indent=2, ensure_ascii=False)
for tag, item in (('axes', 'crafted_axe'), ('shovels', 'crafted_shovel'), ('hoes', 'crafted_hoe')):
    merge_tag(f'{D}/minecraft/tags/item/{tag}.json', [f'craftsmithing:{item}'])
put(f'{D}/craftsmithing/recipe/part_mould.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['CCC', 'CCC', 'CCC'],
                                                 'key': {'C': {'item': 'minecraft:clay_ball'}}, 'result': {'id': 'craftsmithing:part_mould', 'count': 1}})
print('metals done')

import gui_light
gui_light.fix()
