"""
Turns the user's structure files (structures/*.nbt) into the mod's (data/craftsmithing/structure/).
- a chest touching a class banner gets that class's loot table (chests/<structure>/<class>)
- chests listed in SPECIAL get their own loot table
- blocks listed in REMOVE are taken out (turned to air)
Run from the repo root: python3 tools/structures.py
"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from nbt_tool import load, save, Tag, STRING, COMPOUND  # noqa: E402

OUT = 'src/main/resources/data/craftsmithing/structure'
CLASSES = ('warrior', 'ranger', 'psyco', 'summoner', 'builder', 'scavenger')
STRUCTURES = {
    'failed_workshop': {
        'remove': [(26, 2, 28)],                        # a warrior wall banner left from comparing with vanilla banners
        'special': {(25, 10, 8): 'hidden'},             # the hidden chest on the top floor: important blueprints
    },
}

os.makedirs(OUT, exist_ok=True)
for name, cfg in STRUCTURES.items():
    rootname, root = load(f'structures/{name}.nbt')
    top = root.v
    palette = [p.v for p in top['palette'].v[1]]
    names = [p['Name'].v for p in palette]
    air = names.index('minecraft:air')
    blocks = top['blocks'].v[1]
    at = {tuple(b.v['pos'].v[1][i].v for i in range(3)): b for b in blocks}
    for pos in cfg['remove']:
        b = at[pos]; b.v['state'] = Tag(3, air); b.v.pop('nbt', None)
    for pos, b in at.items():
        n = names[b.v['state'].v]
        if n not in ('minecraft:chest', 'minecraft:barrel', 'minecraft:trapped_chest'): continue
        table = cfg['special'].get(pos)
        if table is None:
            found = set()
            for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                q = (pos[0] + d[0], pos[1] + d[1], pos[2] + d[2])
                if q in at:
                    qn = names[at[q].v['state'].v]
                    for c in CLASSES:
                        if qn in (f'craftsmithing:{c}_banner', f'craftsmithing:{c}_wall_banner'): found.add(c)
            if len(found) > 1: raise SystemExit(f'{name}: chest at {pos} touches banners of {found}: which one?')
            table = found.pop() if found else None
        if table is None: print(f'{name}: chest at {pos} has no banner: left empty'); continue
        nbt = b.v.setdefault('nbt', Tag(COMPOUND, {})).v
        nbt['LootTable'] = Tag(STRING, f'craftsmithing:chests/{name}/{table}')
        print(f'{name}: chest at {pos} -> {table}')
    save(f'{OUT}/{name}.nbt', rootname, root)
