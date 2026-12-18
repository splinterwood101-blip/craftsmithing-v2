"""Turns the Blockbench files in blockbench/ into Minecraft models and textures for Craftsmithing.

Run from the repository root:  python3 tools/models.py
Everything it writes goes under src/main/resources/assets/craftsmithing/. Re-run it after changing a .bbmodel.

Parts are painted in five greys; each material swaps those greys for its own five colours, so every part
gets one model + texture per material (models/item/part/<part>_<material>.json).
"""
import json, base64, io, os, copy, math
from PIL import Image

ASSETS = 'src/main/resources/assets/craftsmithing'
BB = 'blockbench'
GREYS = ['#E6E6E6', '#B9B9B9', '#8F8F8F', '#666666', '#3D3D3D']
# keep in step with PartMaterial.java (same names, same order)
MATERIALS = {
    'wood': ['#C8A46A', '#AF8A55', '#8F6E40', '#6B5130', '#47351F'],
    'stone': ['#B5B5B5', '#9A9A9A', '#7E7E7E', '#5F5F5F', '#3E3E3E'],
    # metals (cast at the forge); same order as PartMaterial
    'copper': ['#F3B08C', '#DE8960', '#BC6640', '#8F482D', '#5E2E1D'],
    'tin': ['#EEF1F2', '#CDD4D9', '#A8B2BA', '#7E8991', '#545D64'],
    'iron': ['#FFFFFF', '#E2E2E2', '#C2C2C2', '#949494', '#636363'],
    'lead': ['#A2A6C0', '#8488A3', '#686B85', '#4D4F65', '#333443'],
    'gold': ['#FFF5A8', '#FCE24A', '#E8BC2C', '#B9881C', '#7A5810'],
    'silver': ['#F6FAFF', '#D9E3F1', '#B6C3D6', '#8E9BB0', '#606B80'],
    # lurker horn: a station material like wood and stone, dark green like the horns
    'horn': ['#6E8F6A', '#557552', '#40603E', '#30482F', '#1F301F'],
}


def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def load(name): return json.load(open(f'{BB}/{name}.bbmodel'))


def images(m):
    return [Image.open(io.BytesIO(base64.b64decode(t['source'].split(',')[1]))).convert('RGBA') for t in m['textures']]


def recolour(img, palette):
    """Swaps the five greys for the material's colours. A pixel in any other colour is treated as the grey
    closest to it in brightness, so a stray shade still changes with the material."""
    greys = [rgb(g) for g in GREYS]
    lut = {g: rgb(c) for g, c in zip(greys, palette)}
    out = img.copy(); px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            p = px[x, y]
            if not p[3]: continue
            g = p[:3] if p[:3] in lut else min(greys, key=lambda q: abs(sum(q) - sum(p[:3])))
            px[x, y] = lut[g] + (p[3],)
    return out


def group_of(m):
    """element uuid -> name of the group it sits in"""
    names = {g['uuid']: g['name'] for g in m.get('groups', [])}
    out = {}
    def walk(node, g):
        if isinstance(node, str): out[node] = g
        else:
            for c in node.get('children', []): walk(c, names.get(node['uuid'], g))
    for n in m['outliner']: walk(n, None)
    return out


def bake_y180(e):
    """Minecraft can only turn a cube up to 45 degrees; a 180 degree turn about Y is the same as mirroring it in place."""
    ox, _, oz = e.get('origin', [8, 8, 8])
    (x1, y1, z1), (x2, y2, z2) = e['from'], e['to']
    e['from'] = [2 * ox - x2, y1, 2 * oz - z2]; e['to'] = [2 * ox - x1, y2, 2 * oz - z1]
    f = e['faces']
    f['north'], f['south'], f['east'], f['west'] = f.get('south'), f.get('north'), f.get('west'), f.get('east')
    for k in ('up', 'down'):
        if f.get(k):  # the top and bottom turn half way round too
            u = f[k]['uv']; f[k]['uv'] = [u[2], u[3], u[0], u[1]]
    e['faces'] = {k: v for k, v in f.items() if v}
    e['rotation'] = [0, 0, 0]


def mirror(e, about):
    """Flips a cube left-to-right around x = about/2 (faces and their pictures flip too)."""
    x1, x2 = e['from'][0], e['to'][0]
    e['from'][0], e['to'][0] = about - x2, about - x1
    if 'origin' in e: e['origin'][0] = about - e['origin'][0]
    f = e['faces']
    f['east'], f['west'] = f.get('west'), f.get('east')
    for k, d in list(f.items()):
        if not d: del f[k]; continue
        u = d['uv']; d['uv'] = [u[2], u[1], u[0], u[3]]


def convert(m, out, tex_names, groups=None, shift=(0, 0, 0), parent=None, extra=None, display=True, mirror_about=None, tint=False):
    """Writes models/<out>.json. tex_names[i] is the texture id used for the file's texture i."""
    res_w, res_h = m['resolution']['width'], m['resolution']['height']
    gmap = group_of(m)
    els = []
    for e in copy.deepcopy(m['elements']):
        if not e.get('export', True): continue
        if groups is not None and gmap.get(e['uuid']) not in groups: continue
        r = e.get('rotation') or [0, 0, 0]
        if abs(r[1]) == 180 and not r[0] and not r[2]: bake_y180(e); r = [0, 0, 0]
        if mirror_about is not None: mirror(e, mirror_about)
        for a in ('from', 'to', 'origin'):
            if a in e: e[a] = [e[a][i] + shift[i] for i in range(3)]
        faces = {}
        for f, d in e['faces'].items():
            if d.get('texture') is None: continue
            u = d['uv']
            faces[f] = {'uv': [round(u[0] * 16 / res_w, 4), round(u[1] * 16 / res_h, 4), round(u[2] * 16 / res_w, 4), round(u[3] * 16 / res_h, 4)],
                        'texture': '#' + str(d['texture'])}
            if d.get('rotation'): faces[f]['rotation'] = d['rotation']
            if tint: faces[f]['tintindex'] = 0  # coloured in code (bow strings take their wool's colour)
        el = {'from': e['from'], 'to': e['to'], 'faces': faces}
        for axis, ang in zip('xyz', r):
            if ang:
                # Minecraft only allows -45, -22.5, 0, 22.5 or 45 degrees: use the nearest
                ang = min((-45, -22.5, 22.5, 45), key=lambda a: abs(a - max(-45, min(45, ang))))
                el['rotation'] = {'angle': ang, 'axis': axis, 'origin': e.get('origin', [8, 8, 8])}
                break
        els.append(el)
    used = sorted({f['texture'][1:] for el in els for f in el['faces'].values()})
    textures = {k: tex_names[int(k)] for k in used}
    textures['particle'] = textures[used[0]]
    model = {}
    if parent: model['parent'] = parent
    model['textures'] = textures
    model['elements'] = els
    if display and m.get('display'): model['display'] = copy.deepcopy(m['display'])
    if extra: model.update(extra)
    path = f'{ASSETS}/models/{out}.json'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(model, open(path, 'w'), indent=1)
    return model


def save_tex(img, tid, mcmeta=None):
    path = f'{ASSETS}/textures/{tid}.png'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    if mcmeta: json.dump(mcmeta, open(path + '.mcmeta', 'w'))
    return 'craftsmithing:' + tid


def centre_gui(model, scale=1.0):
    """Moves a part so it sits in the middle of an inventory slot."""
    xs = [c for e in model['elements'] for c in (e['from'][0], e['to'][0])]
    ys = [c for e in model['elements'] for c in (e['from'][1], e['to'][1])]
    cx, cy = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
    return {'rotation': [0, 0, 0], 'translation': [round((8 - cx) * scale, 3), round((8 - cy) * scale, 3), 0], 'scale': [scale, scale, scale]}


# ---------- parts ----------
sword = load('sword_full')
sword_imgs = images(sword)
pick = load('pickaxe_full')
pick_imgs = images(pick)
# Vanilla's held-item views (item/handheld), so crafted swords sit in the hand exactly like Minecraft's swords.
HANDHELD = {
    'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4, 0.5], 'scale': [0.85, 0.85, 0.85]},
    'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4, 0.5], 'scale': [0.85, 0.85, 0.85]},
    'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
    'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
}
# The sword was modelled pointing up-LEFT (x -1..13, y 3..17); vanilla swords point up-RIGHT and fill 1..15.
SWORD_FLIP = dict(mirror_about=14, shift=(0, -2, 0))
PARTS = {  # part name -> (file, its images, groups to keep)
    'sword_blade': (sword, sword_imgs, {'sword_blade'}),
    'sword_hilt': (sword, sword_imgs, {'sword_hilt'}),
    'sword_grip': (sword, sword_imgs, {'sword grip'}),
    'pickaxe_head': (pick, pick_imgs, {'pickaxe_head'}),
    'tool_binding': (pick, pick_imgs, {'new tool binding'}),
    'tool_rod': (pick, pick_imgs, {'new tool rod'}),
}
# loose parts that show their own original model instead of the piece from the assembly
ICONS = {'pickaxe_head': 'pickaxe_head', 'tool_binding': 'tool_binding', 'tool_rod': 'tool_rod'}
# The pickaxe was also modelled pointing up-left (x 0..13); flip it to vanilla's way round (x 2..15).
PICK_FLIP = dict(mirror_about=15, shift=(0, 0, 0))
for part, (m, imgs, groups) in PARTS.items():
    for mat, pal in MATERIALS.items():
        names = [save_tex(recolour(img, pal), f'item/part/{part}_{mat}_{i}') for i, img in enumerate(imgs)]
        flip = SWORD_FLIP if part.startswith('sword_') else PICK_FLIP
        model = convert(m, f'item/part/{part}_{mat}', names, groups, **flip)
        model['display'] = json.loads(json.dumps(HANDHELD))
        model.setdefault('display', {})['gui'] = centre_gui(model, 1.0 if part != 'sword_blade' else 0.9)
        model['display']['ground'] = {'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]}
        model['display']['fixed'] = model['display']['gui']
        json.dump(model, open(f'{ASSETS}/models/item/part/{part}_{mat}.json', 'w'), indent=1)
    if part == 'sword_grip': continue  # only used inside a finished sword
    # The loose part (in the inventory or hand) can use its own bigger standalone model; the finished tool always
    # uses the pieces from the assembly file above.
    icon = ICONS.get(part)
    folder = 'part'
    if icon:
        folder = 'part_icon'
        im, ims = load(icon), images(load(icon))
        for mat, pal in MATERIALS.items():
            names = [save_tex(recolour(img, pal), f'item/part_icon/{part}_{mat}_{i}') for i, img in enumerate(ims)]
            model = convert(im, f'item/part_icon/{part}_{mat}', names, mirror_about=16)
            model['display'] = json.loads(json.dumps(HANDHELD))
            model['display']['gui'] = centre_gui(model, 1.0)
            model['display']['fixed'] = model['display']['gui']
            json.dump(model, open(f'{ASSETS}/models/item/part_icon/{part}_{mat}.json', 'w'), indent=1)
    # the item model: wood look by default, a different look per material through the "material" property
    base = json.load(open(f'{ASSETS}/models/item/{folder}/{part}_wood.json'))
    base['overrides'] = [{'predicate': {'craftsmithing:material': i}, 'model': f'craftsmithing:item/{folder}/{part}_{mat}'}
                         for i, mat in enumerate(MATERIALS) if i > 0]
    json.dump(base, open(f'{ASSETS}/models/item/{part}.json', 'w'), indent=1)

# ---------- the harvester's other tools: axe, shovel, hoe ----------
# Each was modelled like the pickaxe (pointing up-left, head + binding + rod in one file), with its own binding and rod
# shapes; the finished tool is drawn from those pieces, the loose head uses its own standalone model.
HARVEST = {  # kind -> groups for head, binding, rod in its "<kind>_full" file
    'axe': ({'ax head'}, {'bingding'}, {'tool rode'}),
    'shovel': ({'shovel head'}, {'binding'}, {'tool rode'}),
    'hoe': ({'hoe head'}, {'binding'}, {'tool rode'}),
}
for kind, (hg, bg, rg) in HARVEST.items():
    full = load(f'{kind}_full'); fimgs = images(full)
    for mat, pal in MATERIALS.items():
        names = [save_tex(recolour(img, pal), f'item/part/{kind}_{mat}_{i}') for i, img in enumerate(fimgs)]
        for part, groups in ((f'{kind}_head', hg), (f'{kind}_binding', bg), (f'{kind}_rod', rg)):
            convert(full, f'item/part/{part}_{mat}', names, groups, display=False, **PICK_FLIP)
    whole = convert(full, f'item/part/{kind}_whole_preview', [f'craftsmithing:item/part/{kind}_wood_{i}' for i in range(len(fimgs))], display=False, **PICK_FLIP)
    os.remove(f'{ASSETS}/models/item/part/{kind}_whole_preview.json')
    td = copy.deepcopy(HANDHELD)
    td['gui'] = centre_gui(whole, 1.0); td['fixed'] = td['gui']
    json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': f'craftsmithing:item/part/{kind}_stone_0'},
               'display': td}, open(f'{ASSETS}/models/item/crafted_{kind}.json', 'w'), indent=1)
    # the loose head
    hm, hims = load(f'{kind}_head'), images(load(f'{kind}_head'))
    for mat, pal in MATERIALS.items():
        names = [save_tex(recolour(img, pal), f'item/part_icon/{kind}_head_{mat}_{i}') for i, img in enumerate(hims)]
        model = convert(hm, f'item/part_icon/{kind}_head_{mat}', names, mirror_about=16)
        model['display'] = json.loads(json.dumps(HANDHELD))
        model['display']['gui'] = centre_gui(model, 1.0)
        model['display']['fixed'] = model['display']['gui']
        json.dump(model, open(f'{ASSETS}/models/item/part_icon/{kind}_head_{mat}.json', 'w'), indent=1)
    base = json.load(open(f'{ASSETS}/models/item/part_icon/{kind}_head_wood.json'))
    base['overrides'] = [{'predicate': {'craftsmithing:material': i}, 'model': f'craftsmithing:item/part_icon/{kind}_head_{mat}'}
                         for i, mat in enumerate(MATERIALS) if i > 0]
    json.dump(base, open(f'{ASSETS}/models/item/{kind}_head.json', 'w'), indent=1)
# the finished sword is drawn part by part in code; this file only holds how it sits in each view
sw_display = copy.deepcopy(HANDHELD)  # just like a vanilla sword: same size, same place in the hand
sw_display['gui'] = {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:item/part/sword_blade_stone_0'},
           'display': sw_display}, open(f'{ASSETS}/models/item/crafted_sword.json', 'w'), indent=1)
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:item/part/pickaxe_head_stone_0'},
           'display': sw_display}, open(f'{ASSETS}/models/item/crafted_pickaxe.json', 'w'), indent=1)

# ---------- bow ----------
# Four files with the same three groups: resting, then pulled a little, half, all the way.
# Limbs and grip are painted in the greys (recoloured per material); the string stays grey and is tinted in code.
BOW_STAGES = [load(n) for n in ('bow_model', 'bow_pulling_0', 'bow_pulling_1', 'bow_pulling_2')]
bow_imgs = images(BOW_STAGES[0])  # the stages share one set of textures
string_tex = [save_tex(img, f'item/part/bow_string_tex_{i}') for i, img in enumerate(bow_imgs)]
for mat, pal in MATERIALS.items():
    names = [save_tex(recolour(img, pal), f'item/part/bow_{mat}_{i}') for i, img in enumerate(bow_imgs)]
    convert(BOW_STAGES[0], f'item/part/bow_rod_{mat}', names, {'tool rod'}, display=False)
    for st, m in enumerate(BOW_STAGES):
        convert(m, f'item/part/bow_limbs_{mat}_{st}', names, {'bow limb'}, display=False)
for st, m in enumerate(BOW_STAGES):
    convert(m, f'item/part/bow_string_{st}', string_tex, {'bow string'}, display=False, tint=True)
# the arrow on the string (pull stages only), in its own colours. It sits in the same slice as the bow, so it's made
# a hair thicker to show over the grip and limbs instead of flickering against them.
for st, m in enumerate(BOW_STAGES):
    if 'arrow' not in {g['name'] for g in m.get('groups', [])}: continue
    names = [save_tex(img, f'item/part/bow_arrow_tex_{st}_{i}') for i, img in enumerate(images(m))]
    am = convert(m, f'item/part/bow_arrow_{st}', names, {'arrow'}, display=False)
    for el in am['elements']:
        el['from'][2] = round(el['from'][2] - 0.1, 3); el['to'][2] = round(el['to'][2] + 0.1, 3)
    json.dump(am, open(f'{ASSETS}/models/item/part/bow_arrow_{st}.json', 'w'), indent=1)
# the finished bow: drawn in code; its views are the ones set in Blockbench, centred in the inventory slot
bow_whole = convert(BOW_STAGES[0], 'item/part/bow_whole_preview', bow_imgs and string_tex, display=False)
os.remove(f'{ASSETS}/models/item/part/bow_whole_preview.json')
bow_display = copy.deepcopy(BOW_STAGES[0]['display'])
bow_display['gui'] = centre_gui(bow_whole, 0.95)
bow_display['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]}
bow_display['fixed'] = {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:item/part/bow_wood_0'},
           'display': bow_display}, open(f'{ASSETS}/models/item/crafted_bow.json', 'w'), indent=1)
# loose limbs: their own standalone model, a look per material
lm = load('bow_limbs')
for mat, pal in MATERIALS.items():
    names = [save_tex(recolour(img, pal), f'item/part_icon/bow_limbs_{mat}_{i}') for i, img in enumerate(images(lm))]
    model = convert(lm, f'item/part_icon/bow_limbs_{mat}', names)
    model['display'] = json.loads(json.dumps(HANDHELD))
    model['display']['gui'] = centre_gui(model, 1.0)
    model['display']['fixed'] = model['display']['gui']
    json.dump(model, open(f'{ASSETS}/models/item/part_icon/bow_limbs_{mat}.json', 'w'), indent=1)
base = json.load(open(f'{ASSETS}/models/item/part_icon/bow_limbs_wood.json'))
base['overrides'] = [{'predicate': {'craftsmithing:material': i}, 'model': f'craftsmithing:item/part_icon/bow_limbs_{mat}'}
                     for i, mat in enumerate(MATERIALS) if i > 0]
json.dump(base, open(f'{ASSETS}/models/item/bow_limbs.json', 'w'), indent=1)
# loose string: one grey model, tinted with the wool colour
sm = load('bow_string')
model = convert(sm, 'item/bow_string', [save_tex(img, f'item/part_icon/bow_string_{i}') for i, img in enumerate(images(sm))], tint=True)
model['display'] = json.loads(json.dumps(HANDHELD))
model['display']['gui'] = centre_gui(model, 1.0)
model['display']['fixed'] = model['display']['gui']
json.dump(model, open(f'{ASSETS}/models/item/bow_string.json', 'w'), indent=1)

# ---------- stations ----------
# one smithing station makes every class's parts (the old per-class stations are kept in blockbench/ for reference)
for name, out in (('smithing_station_t1', 'smithing_station'), ('combination_station', 'combination_station'), ('skill_station', 'skill_station'), ('concept_research_station', 'concept_research_station'),
                  ('summoning_altar_t1', 'summoning_altar')):
    m = load(name)
    names = [save_tex(img, f'block/{out}_{i}') for i, img in enumerate(images(m))]
    convert(m, f'block/{out}', names, parent='minecraft:block/block', display=False)
    json.dump({'parent': f'craftsmithing:block/{out}'}, open(f'{ASSETS}/models/item/{out}.json', 'w'))

# ---------- simple items ----------
def simple(name, out, extra=None, shift=(0, 0, 0)):
    m = load(name)
    names = [save_tex(img, f'item/{out}_{i}') for i, img in enumerate(images(m))]
    return convert(m, f'item/{out}', names, shift=shift, extra=extra)

# These were painted with their picture on the north side; inventory slots look at the south side,
# so in the inventory (and on the ground / in item frames) they are turned round to show the picture.
TURN = {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}
def turned(name, out):
    m = simple(name, out)
    d = m.setdefault('display', {})
    d['gui'] = TURN
    d['ground'] = {'rotation': [0, 180, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]}
    d['fixed'] = {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}
    json.dump(m, open(f'{ASSETS}/models/item/{out}.json', 'w'), indent=1)
    return m

# the part mould: right-click the forge with it to cast metal parts. Its face is also drawn big in the casting screen.
turned('mould', 'part_mould')
save_tex(images(load('mould'))[0].crop((0, 0, 12, 12)), 'gui/part_mould_face')
save_tex(images(load('mould'))[0].crop((0, 0, 12, 12)), 'block/part_mould_face')  # drawn in the forge's casting benches
bp = turned('sword_blueprint', 'common_sword_blueprint')
turned('pickaxe_blueprint', 'common_pickaxe_blueprint')
turned('harvester_kit_blueprint', 'harvester_kit_blueprint')
# The bow blueprint's drawing is a see-through sheet in the same spot as the paper; lift it a hair off the paper
# so the two don't flicker against each other in game.
bbp = turned('bow_blueprint', 'bow_parts_blueprint')
for el in bbp['elements']:
    if any(f['texture'] == '#1' for f in el['faces'].values()):
        el['from'][2] = round(el['from'][2] - 0.02, 3); el['to'][2] = round(el['to'][2] + 0.02, 3)
json.dump(bbp, open(f'{ASSETS}/models/item/bow_parts_blueprint.json', 'w'), indent=1)
turned('backpack', 'backpack')
icon = turned('builder_glove_icon', 'builder_glove_icon')
worn = simple('builder_glove_worn', 'builder_glove_worn')
json.dump({'loader': 'neoforge:separate_transforms',
           'base': {'parent': 'craftsmithing:item/builder_glove_worn'},
           'perspectives': {'gui': {'parent': 'craftsmithing:item/builder_glove_icon'},
                            'ground': {'parent': 'craftsmithing:item/builder_glove_icon'},
                            'fixed': {'parent': 'craftsmithing:item/builder_glove_icon'}}},
          open(f'{ASSETS}/models/item/builder_glove.json', 'w'), indent=1)

# healing potion: made in Blockbench's GeckoLib format (centred on 0), so it moves over by 8 to sit in the item's space.
for name, out in (('healing_potion_full', 'healing_potion'), ('healing_potion_empty', 'healing_potion_empty')):
    m = load(name)
    imgs = images(m)
    meta = {'animation': {'frametime': 2, 'interpolate': True}} if imgs[0].height > imgs[0].width else None
    names = [save_tex(img, f'item/{out}_{i}', meta) for i, img in enumerate(imgs)]
    convert(m, f'item/{out}', names, shift=(8, 0, 8))
pot = json.load(open(f'{ASSETS}/models/item/healing_potion.json'))
pot['overrides'] = [{'predicate': {'craftsmithing:empty': 1}, 'model': 'craftsmithing:item/healing_potion_empty'}]
json.dump(pot, open(f'{ASSETS}/models/item/healing_potion.json', 'w'), indent=1)
# ---------- quiver ----------
# The item: empty and full looks (the full one when it has arrows in it), both sized from the full one so it doesn't jump.
qe, qf = simple('quiver', 'quiver'), simple('quiver_full', 'quiver_full')
qgui = centre_gui(qf, 0.8)
for mdl, out in ((qe, 'quiver'), (qf, 'quiver_full')):
    d = mdl.setdefault('display', {})
    d['gui'] = qgui; d['fixed'] = qgui
    d['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]}
qe['overrides'] = [{'predicate': {'craftsmithing:full': 1}, 'model': 'craftsmithing:item/quiver_full'}]
json.dump(qe, open(f'{ASSETS}/models/item/quiver.json', 'w'), indent=1)
json.dump(qf, open(f'{ASSETS}/models/item/quiver_full.json', 'w'), indent=1)

# The worn quiver is tilted 30 degrees, which item models can't do, so its faces are worked out here and written into
# QuiverMesh.java, ready for the game to draw on the player's body. (Blockbench: y up, feet at 0, neck at 24.
# Player body in game: y down from the neck. It's also mirrored so the opening is over the right shoulder.)
def rot_matrix(r):
    import math
    a, b, c = [math.radians(v) for v in r]
    def mul(A, B): return [[sum(A[i][k] * B[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
    Rx = [[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]]
    Ry = [[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]]
    Rz = [[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]]
    return mul(Rz, mul(Ry, Rx))
def turn(p, r, o):
    M = rot_matrix(r); v = [p[i] - o[i] for i in range(3)]
    return [sum(M[i][j] * v[j] for j in range(3)) + o[i] for i in range(3)]
CORNERS = {  # each face's corners from the top-left of its picture, clockwise; f=from, t=to
    'north': [('t', 't', 'f'), ('f', 't', 'f'), ('f', 'f', 'f'), ('t', 'f', 'f')],
    'south': [('f', 't', 't'), ('t', 't', 't'), ('t', 'f', 't'), ('f', 'f', 't')],
    'east': [('t', 't', 't'), ('t', 't', 'f'), ('t', 'f', 'f'), ('t', 'f', 't')],
    'west': [('f', 't', 'f'), ('f', 't', 't'), ('f', 'f', 't'), ('f', 'f', 'f')],
    'up': [('f', 't', 'f'), ('t', 't', 'f'), ('t', 't', 't'), ('f', 't', 't')],
    'down': [('f', 'f', 't'), ('t', 'f', 't'), ('t', 'f', 'f'), ('f', 'f', 'f')],
}
NORMAL = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}
qw = load('quiver_worn_full')
gdefs = {g['uuid']: g for g in qw['groups']}
chain = {}
def walk(node, parents):
    if isinstance(node, str): chain[node] = parents; return
    for c in node.get('children', []): walk(c, [node['uuid']] + parents)
for n in qw['outliner']: walk(n, [])
qw_imgs = images(qw)
meshes = {}
for e in qw['elements']:
    gs = [gdefs[g] for g in chain.get(e['uuid'], [])]
    names = [g['name'] for g in gs]
    if any(n.startswith('PLAYER') for n in names): continue
    key = 'ARROWS' if 'arrows' in names else 'BODY'
    for face, d in e['faces'].items():
        if d.get('texture') is None: continue
        tex = qw['textures'][d['texture']]
        tw, th = tex.get('uv_width', tex['width']), tex.get('uv_height', tex['height'])
        meshes.setdefault(key, {'tex': d['texture'], 'data': []})
        u0, v0, u1, v1 = d['uv']
        uvs = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
        nrm = list(NORMAL[face]); o0 = [0, 0, 0]
        for k, (cx, cy, cz) in enumerate(CORNERS[face]):
            p = [e[{'f': 'from', 't': 'to'}[w]][i] for i, w in enumerate((cx, cy, cz))]
            n = nrm
            if e.get('rotation') and any(e['rotation']):
                p = turn(p, e['rotation'], e['origin']); n = turn(n, e['rotation'], o0)
            for g in gs:  # innermost group first
                if any(g.get('rotation', [0, 0, 0])): p = turn(p, g['rotation'], g['origin']); n = turn(n, g['rotation'], o0)
            x, y, z = p[0], 24 - p[1], p[2]
            meshes[key]['data'] += [x, y, z, uvs[k][0] / tw, uvs[k][1] / th, n[0], -n[1], n[2]]
for key, out in (('BODY', 'quiver_worn'), ('ARROWS', 'quiver_worn_arrows')):
    save_tex(qw_imgs[meshes[key]['tex']], f'entity/{out}')
java = ['package com.craftsmithing.client;', '',
        '/** Made by tools/models.py from blockbench/quiver_worn_full.bbmodel: do not edit by hand. Pixels, on the player body. */',
        'final class QuiverMesh {']
for key in ('BODY', 'ARROWS'):
    vals = ', '.join(f'{v:.4f}f' for v in meshes[key]['data'])
    java.append(f'    static final float[] {key} = {{{vals}}};')
java += ['', '    private QuiverMesh() {}', '}', '']
open('src/main/java/com/craftsmithing/client/QuiverMesh.java', 'w').write('\n'.join(java))
# ---------- summoner ----------
# staff blueprint: same see-through drawing sheet as the bow blueprint
sbp = turned('staff_blueprint', 'summon_staff_blueprint')
for el in sbp['elements']:
    if any(f['texture'] == '#1' for f in el['faces'].values()):
        el['from'][2] = round(el['from'][2] - 0.02, 3); el['to'][2] = round(el['to'][2] + 0.02, 3)
json.dump(sbp, open(f'{ASSETS}/models/item/summon_staff_blueprint.json', 'w'), indent=1)
# the rune slab mold is painted on both sides: shown as it is
simple('minion_mold', 'rune_slab_mold')

def keep_recolour(img, palette):
    """Like recolour, but only the five greys change: the slabs' cyan and yellow stay as painted."""
    greys = [rgb(g) for g in GREYS]
    lut = {g: rgb(c) for g, c in zip(greys, palette)}
    out = img.copy(); px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            p = px[x, y]
            if p[3] and p[:3] in lut: px[x, y] = lut[p[:3]] + (p[3],)
    return out

def material_icons(src, item, keep=False, shift=(0, 0, 0)):
    """a loose part with a look per material, picked by the craftsmithing:material property"""
    m = load(src)
    for mat, pal in MATERIALS.items():
        names = [save_tex(keep_recolour(img, pal) if keep else recolour(img, pal), f'item/part_icon/{item}_{mat}_{i}') for i, img in enumerate(images(m))]
        model = convert(m, f'item/part_icon/{item}_{mat}', names, shift=shift)
        model.setdefault('display', {})
        model['display']['gui'] = centre_gui(model, 1.0)
        model['display']['fixed'] = model['display']['gui']
        json.dump(model, open(f'{ASSETS}/models/item/part_icon/{item}_{mat}.json', 'w'), indent=1)
    base = json.load(open(f'{ASSETS}/models/item/part_icon/{item}_wood.json'))
    base['overrides'] = [{'predicate': {'craftsmithing:material': i}, 'model': f'craftsmithing:item/part_icon/{item}_{mat}'}
                         for i, mat in enumerate(MATERIALS) if i > 0]
    json.dump(base, open(f'{ASSETS}/models/item/{item}.json', 'w'), indent=1)

material_icons('staff_focus_holder', 'staff_focus_holder')
material_icons('staff_focus', 'staff_focus')
for src, item in (('minion_mind', 'minion_mind'), ('minion_foundation', 'minion_foundation'), ('minion_limbs', 'minion_limbs')):
    material_icons(src, item, keep=True)

# Animated models (GeckoLib files): every group is a bone; faces, pivots and keyframes are written into a Java class
# that client/Rig.java plays. Keyframes are used exactly as stored: they turn the same way Minecraft does (checked
# against the golem, whose powered-down legs point the way its eyes face, and Material Man's death fall).
def rig(src, java_name, part_of, tex_out, prep=None, tex_index=0, keep=False, palettes=None, raw=False):
    m = load(src)
    if prep: prep(m)
    gdefs = {g['uuid']: g for g in m['groups']}
    order, parent = [], {}
    def walk_g(node, par):
        if isinstance(node, str): return
        order.append(node['uuid']); parent[node['uuid']] = par
        for c in node.get('children', []): walk_g(c, node['uuid'])
    for n in m['outliner']: walk_g(n, None)
    index = {u: i for i, u in enumerate(order)}
    owner = {}
    def walk_e(node, g):
        if isinstance(node, str): owner[node] = g; return
        for c in node.get('children', []): walk_e(c, node['uuid'])
    for n in m['outliner']: walk_e(n, None)
    tex = m['textures'][0]; tw, th = tex.get('uv_width', tex['width']), tex.get('uv_height', tex['height'])
    quads = {u: [] for u in order}
    for e in m['elements']:
        g = owner.get(e['uuid'])
        if g is None: continue
        for face, d in e['faces'].items():
            if d.get('texture') is None: continue
            u0, v0, u1, v1 = d['uv']
            uvs = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
            for k, corner in enumerate(CORNERS[face]):
                p = [e[{'f': 'from', 't': 'to'}[w]][i] for i, w in enumerate(corner)]
                n = list(NORMAL[face])
                if e.get('rotation') and any(e['rotation']):
                    p = turn(p, e['rotation'], e['origin']); n = turn(n, e['rotation'], [0, 0, 0])
                quads[g] += [p[0], p[1], p[2], uvs[k][0] / tw, uvs[k][1] / th, n[0], n[1], n[2]]
    def part_index(u):
        chain = []
        while u: chain.append(gdefs[u]['name']); u = parent[u]
        return part_of(chain)
    anims = {}
    for a in m.get('animations', []):
        chans = [[None, None, None] for _ in order]
        for uid, an in a.get('animators', {}).items():
            if uid not in index: continue
            for ci, ch in enumerate(('position', 'rotation', 'scale')):
                ks = sorted((k for k in an.get('keyframes', []) if k['channel'] == ch), key=lambda k: k['time'])
                if not ks: continue
                flat = []
                for k in ks:
                    dp = k['data_points'][0]
                    v = [float(str(dp.get(ax, 0)).strip() or 0) for ax in 'xyz']  # an empty box in Blockbench counts as 0
                    flat += [k['time']] + v
                chans[index[uid]][ci] = flat
        anims[a['name']] = (a['length'], a['loop'] == 'loop', chans)
    f = lambda v: f'{v:.4f}f'.replace('-0.0000f', '0f')
    arr = lambda xs: '{' + ', '.join(f(x) for x in xs) + '}'
    lines = ['package com.craftsmithing.client;', '', f'/** Made by tools/models.py from blockbench/{src}.bbmodel: do not edit by hand. */', f'final class {java_name} {{',
             '    static final Rig RIG = new Rig(',
             '            new int[]{' + ', '.join(str(index[parent[u]]) if parent[u] else '-1' for u in order) + '},',
             '            new float[][]{' + ', '.join(arr(gdefs[u]['origin']) for u in order) + '},',
             '            new int[]{' + ', '.join(str(part_index(u)) for u in order) + '},',
             '            new float[][]{' + ',\n                    '.join(arr(quads[u]) for u in order) + '},',
             '            java.util.Map.ofEntries(']
    entries = []
    for name, (length, loop, chans) in anims.items():
        cs = ', '.join('{' + ', '.join('null' if c is None else 'new float[]' + arr(c) for c in bone) + '}' for bone in chans)
        entries.append(f'                    java.util.Map.entry("{name}", new Rig.Anim({f(length)}, {str(loop).lower()}, new float[][][]{{{cs}}}))')
    lines.append(',\n'.join(entries) + '));')
    lines += ['', f'    private {java_name}() {{}}', '}', '']
    open(f'src/main/java/com/craftsmithing/client/{java_name}.java', 'w').write('\n'.join(lines))
    img = images(m)[tex_index]
    if raw: save_tex(img, tex_out(None))  # painted as it should look (stations): no recolouring
    else:
        for mat, pal in (palettes or MATERIALS).items(): save_tex(keep_recolour(img, pal) if keep else recolour(img, pal), tex_out(mat))
    return m

def man_part(chain):
    if any('mind' in n for n in chain): return 0
    if any('foudation' in n or 'foundation' in n for n in chain): return 1
    return 2
# textures: [happy, normale]; the happy one is swapped in while he eats and cheers at the bounding station
mmr = rig('material_man', 'MaterialManRig', man_part, lambda mat: f'entity/material_man_{mat}', tex_index=1)
for mat, pal in MATERIALS.items(): save_tex(recolour(images(mmr)[0], pal), f'entity/material_man_{mat}_happy')

def staff_part(chain):
    if any('holder' in n for n in chain): return 0
    if any('focuse' in n or n.endswith('focus') for n in chain): return 1
    return 2
staff_m = rig('summon_staff', 'SummonStaffRig', staff_part, lambda mat: f'entity/summon_staff_{mat}')
# the staff item: drawn in code; held the way it was set in Blockbench, shrunk to fit inventory slots
sd = copy.deepcopy(staff_m.get('display', {}))
sd['gui'] = {'rotation': [0, 0, 0], 'translation': [0, -7.7, 0], 'scale': [0.45, 0.45, 0.45]}
sd['fixed'] = sd['gui']
sd['ground'] = {'rotation': [0, 0, 0], 'translation': [0, -4, 0], 'scale': [0.4, 0.4, 0.4]}
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:entity/summon_staff_wood'},
           'display': sd}, open(f'{ASSETS}/models/item/summon_staff.json', 'w'), indent=1)
# the summoner's novice ring (worn in a Curios ring slot)
ring = simple('summoner_ring', 'summoner_ring')
ring.setdefault('display', {})['gui'] = centre_gui(ring, 1.0)
ring['display']['fixed'] = ring['display']['gui']
json.dump(ring, open(f'{ASSETS}/models/item/summoner_ring.json', 'w'), indent=1)

# ---------- builder ----------
for name, out in (('golem_workshop_t1', 'golem_workshop'),):
    m = load(name)
    names = [save_tex(img, f'block/{out}_{i}') for i, img in enumerate(images(m))]
    bm = convert(m, f'block/{out}', names, parent='minecraft:block/block', display=False)
    if out == 'golem_workshop':  # 2 blocks wide: shrink it in the inventory and hand
        json.dump({'parent': f'craftsmithing:block/{out}', 'display': {
            'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.33, 0.33, 0.33]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.15, 0.15, 0.15]},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.3, 0.3, 0.3]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.2, 0.2, 0.2]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.25, 0.25, 0.25]},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.25, 0.25, 0.25]}}},
            open(f'{ASSETS}/models/item/{out}.json', 'w'))
    else:
        json.dump({'parent': f'craftsmithing:block/{out}'}, open(f'{ASSETS}/models/item/{out}.json', 'w'))
# builder blueprint: same see-through drawing sheet as the other blueprints
cbp = turned('builder_blueprint', 'builder_blueprint')
for el in cbp['elements']:
    if any(f['texture'] == '#1' for f in el['faces'].values()):
        el['from'][2] = round(el['from'][2] - 0.02, 3); el['to'][2] = round(el['to'][2] + 0.02, 3)
json.dump(cbp, open(f'{ASSETS}/models/item/builder_blueprint.json', 'w'), indent=1)
material_icons('small_golem_core', 'small_golem_core', keep=True)
material_icons('repair_hammer_head', 'repair_hammer_head')
# the repair hammer: head, binding (the same kind as the pickaxe's) and rod, drawn piece by piece in code
hm = load('repair_hammer')
for mat, pal in MATERIALS.items():
    names = [save_tex(recolour(img, pal), f'item/part/hammer_{mat}_{i}') for i, img in enumerate(images(hm))]
    for part, groups in (('hammer_head', {'hammer head'}), ('hammer_binding', {'tool binding', 'group'}), ('hammer_rod', {'tool rod'})):
        convert(hm, f'item/part/{part}_{mat}', names, groups, display=False)
hw = convert(hm, 'item/part/hammer_whole_preview', [f'craftsmithing:item/part/hammer_wood_{i}' for i in range(len(images(hm)))], display=False)
os.remove(f'{ASSETS}/models/item/part/hammer_whole_preview.json')
hd = copy.deepcopy(HANDHELD)
hd.update(copy.deepcopy(hm.get('display', {})))
hd['gui'] = centre_gui(hw, 0.85); hd['fixed'] = {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}
hd['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]}
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:item/part/hammer_wood_0'},
           'display': hd}, open(f'{ASSETS}/models/item/repair_hammer.json', 'w'), indent=1)

# the lesser golem: lower body, torso (with the head), arms, legs and the core, each its own material
def golem_prep(m):
    for g in m['groups']:
        if g['name'] == 'left leg': g['origin'] = [3, 10, 0]  # swing from its hip, like the right leg
    core = next(e for e in m['elements'] if e['name'] == 'core')
    cg = {'name': 'core', 'uuid': 'golem-core-bone', 'origin': [0, 21, -3.5], 'rotation': [0, 0, 0]}
    m['groups'].append(cg)
    def move(node):
        if isinstance(node, str): return False
        if core['uuid'] in node['children']:
            node['children'].remove(core['uuid']); node['children'].append({'uuid': cg['uuid'], 'children': [core['uuid']]}); return True
        return any(move(c) for c in node['children'])
    for n in m['outliner']:
        if move(n): break
def golem_part(chain):
    if chain[0] == 'core': return 4
    if any('leg' in n or n in ('right lower', 'left lower') for n in chain): return 3
    if any('arm' in n for n in chain): return 2
    if any(n in ('main body', 'head') for n in chain): return 1
    return 0
gm = load('lesser_golem')
used = sorted({f['texture'] for e in gm['elements'] for f in e['faces'].values() if f.get('texture') is not None})
# textures: [texture, happy]; the happy one is swapped in while it eats and cheers at the bounding station
lgr = rig('lesser_golem', 'LesserGolemRig', golem_part, lambda mat: f'entity/lesser_golem_{mat}', prep=golem_prep, tex_index=0, keep=True)
for mat, pal in MATERIALS.items(): save_tex(keep_recolour(images(lgr)[1], pal), f'entity/lesser_golem_{mat}_happy')

# ---------- psyco-netic ----------
# concepts colour a spell's greys; spells with no concept are purple (the mind colour, from the mana bar)
CONCEPTS = {'none': ['#D9A6FF', '#B25CF0', '#8A1FD0', '#5E0896', '#3A0154'],
            'earth': ['#C9A27A', '#A47A4E', '#7E5A36', '#5A3F25', '#3A2817'],
            'rot': ['#B6D36B', '#8DAF45', '#66852C', '#45601C', '#2B3E10']}
for src, item in (('psyco_glove_core', 'glove_core'), ('psyco_glove_frame', 'glove_frame'), ('psyco_glove_cover', 'glove_cover')):
    material_icons(src, item)
def glove_part(chain):
    if 'core' in chain: return 0
    if 'fram' in chain: return 1
    return 2  # the cover
rig('psyco_glove', 'PsycoGloveRig', glove_part, lambda mat: f'entity/psyco_glove_{mat}', tex_index=1)
gm = load('psyco_glove')
gd = copy.deepcopy(HANDHELD); gd.update(copy.deepcopy(gm.get('display', {})))
gd['gui'] = {'rotation': [25, -40, 0], 'translation': [0, -1, 0], 'scale': [1.1, 1.1, 1.1]}
gd['fixed'] = {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}
gd['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.6, 0.6, 0.6]}
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:entity/psyco_glove_wood'},
           'display': gd}, open(f'{ASSETS}/models/item/psyco_glove.json', 'w'), indent=1)
# spell bases (paper) and the spells made from them
for name in ('bolt_base', 'blast_base'):
    bm = simple(name, name)
    bm.setdefault('display', {})['gui'] = centre_gui(bm, 1.0); bm['display']['fixed'] = bm['display']['gui']
    json.dump(bm, open(f'{ASSETS}/models/item/{name}.json', 'w'), indent=1)
for name in ('bolt_spell', 'blast_spell'):
    sm = load(name)
    for concept, pal in CONCEPTS.items():
        names = [save_tex(keep_recolour(img, pal), f'item/{name}_{concept}_{i}') for i, img in enumerate(images(sm))]
        model = convert(sm, f'item/{name}_{concept}', names)
        model.setdefault('display', {})['gui'] = centre_gui(model, 1.0); model['display']['fixed'] = model['display']['gui']
        json.dump(model, open(f'{ASSETS}/models/item/{name}_{concept}.json', 'w'), indent=1)
    # which concept powers the page picks the colours (craftsmithing:concept: none 0, earth 1, rot 2)
    json.dump({'parent': f'craftsmithing:item/{name}_none', 'overrides': [
        {'predicate': {'craftsmithing:concept': (i + 0.5) / 10}, 'model': f'craftsmithing:item/{name}_{c}'} for i, c in enumerate(CONCEPTS) if c != 'none']},
        open(f'{ASSETS}/models/item/{name}.json', 'w'), indent=1)
pbp = turned('psyco_blueprint', 'psyco_blueprint')
for el in pbp['elements']:
    if any(f['texture'] == '#1' for f in el['faces'].values()):
        el['from'][2] = round(el['from'][2] - 0.02, 3); el['to'][2] = round(el['to'][2] + 0.02, 3)
json.dump(pbp, open(f'{ASSETS}/models/item/psyco_blueprint.json', 'w'), indent=1)
# the spells in flight
rig('bolt', 'SpellBoltRig', lambda c: 0, lambda c: f'entity/spell_bolt_{c}', palettes=CONCEPTS, keep=True)
rig('blast_wave', 'SpellBlastRig', lambda c: 0, lambda c: f'entity/spell_blast_{c}', palettes=CONCEPTS, keep=True)
# the spell station: an animated block (drawn in code); the item is the still model
def station_prep(m):  # the table isn't in a group: give it a still one so it's drawn too
    loose = [n for n in m['outliner'] if isinstance(n, str)]
    m['groups'].append({'name': 'table', 'uuid': 'station-table', 'origin': [0, 0, 0], 'rotation': [0, 0, 0]})
    m['outliner'] = [{'uuid': 'station-table', 'children': loose}] + [n for n in m['outliner'] if not isinstance(n, str)]
ss = rig('spell_station_t1', 'SpellStationRig', lambda c: 0, lambda c: 'block/spell_station', raw=True, prep=station_prep)
convert(ss, 'item/spell_station', ['craftsmithing:block/spell_station'], shift=(8, 0, 8), parent='minecraft:block/block', display=False)
json.dump({'textures': {'particle': 'craftsmithing:block/spell_station'}}, open(f'{ASSETS}/models/block/spell_station.json', 'w'))

# concepts: the user's animated concept (9 frames), coloured per concept
cm = load('concept')
strip = images(cm)[0]
for concept, pal in CONCEPTS.items():
    if concept == 'none': continue
    tex = save_tex(keep_recolour(strip, pal), f'item/{concept}_concept')
    json.dump({'animation': {'frametime': 2}}, open(f'{ASSETS}/textures/item/{concept}_concept.png.mcmeta', 'w'))
    model = convert(cm, f'item/{concept}_concept', [tex], shift=(8, 0, 8))
    model.setdefault('display', {})['gui'] = centre_gui(model, 1.3); model['display']['fixed'] = model['display']['gui']
    model['display']['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]}
    json.dump(model, open(f'{ASSETS}/models/item/{concept}_concept.json', 'w'), indent=1)

# the dream charm (the user's "dream shard")
dm = simple('dream_shard', 'dream_charm')
dm.setdefault('display', {})['gui'] = centre_gui(dm, 1.0); dm['display']['fixed'] = dm['display']['gui']
json.dump(dm, open(f'{ASSETS}/models/item/dream_charm.json', 'w'), indent=1)

# ---------- class banners: standing and wall, each swaying ("idle"); drawn in code ----------
def banner_prep(m):
    station_prep(m)  # the pole and crossbars aren't in a group: give them a still one
    gd = {g['uuid']: g for g in m['groups']}
    def tilt(node, rot, origin):  # a group's own tilt (the cloth leans out 10°) goes onto its cubes
        if isinstance(node, str):
            e = next(x for x in m['elements'] if x['uuid'] == node)
            if rot and any(rot) and not any(e.get('rotation') or [0, 0, 0]): e['rotation'] = list(rot); e['origin'] = list(origin)
            return
        g = gd[node['uuid']]
        for c in node['children']: tilt(c, g.get('rotation') if any(g.get('rotation') or [0, 0, 0]) else rot, g['origin'] if any(g.get('rotation') or [0, 0, 0]) else origin)
    for n in m['outliner']: tilt(n, None, None)
BANNERS = ('warrior', 'ranger', 'psyco', 'summoner', 'builder', 'scavenger')
for cls in BANNERS:
    for kind in ('banner', 'wall_banner'):
        name = f'{cls}_{kind}'
        bm = load(name)
        used = sorted({f['texture'] for e in bm['elements'] for f in e['faces'].values() if f.get('texture') is not None})
        java = ''.join(w.capitalize() for w in name.split('_')) + 'Rig'
        rm = rig(name, java, lambda c: 0, lambda c, n=name: f'block/{n}', prep=banner_prep, tex_index=used[0], raw=True)
        convert(rm, f'item/{name}', [f'craftsmithing:block/{name}'] * len(images(rm)), shift=(8, 0, 8), parent='minecraft:block/block', display=False)
        json.dump({'textures': {'particle': f'craftsmithing:block/{name}'}}, open(f'{ASSETS}/models/block/{name}.json', 'w'))
    it = json.load(open(f'{ASSETS}/models/item/{cls}_banner.json'))
    it['display'] = {'gui': {'rotation': [20, 200, 0], 'translation': [0, -3, 0], 'scale': [0.5, 0.5, 0.5]},
                     'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.3, 0.3, 0.3]},
                     'fixed': {'rotation': [0, 180, 0], 'translation': [0, -3, 0], 'scale': [0.5, 0.5, 0.5]},
                     'thirdperson_righthand': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.375, 0.375, 0.375]},
                     'firstperson_righthand': {'rotation': [0, 135, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
                     'firstperson_lefthand': {'rotation': [0, 135, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}}
    json.dump(it, open(f'{ASSETS}/models/item/{cls}_banner.json', 'w'), indent=1)

# the mana bar: the purple fade from mana_bar.png, made long and thin (81 x 5) to sit above the hunger bar.
# empty bar on top (rows 0-4), full bar below (rows 6-10)
src_bar = Image.open('art/mana_bar_source.png').convert('RGBA')
fade = [src_bar.getpixel((x, 8)) for x in range(1, src_bar.width - 1)]
bar = Image.new('RGBA', (128, 16), (0, 0, 0, 0))
for x in range(81):
    for y in range(5):
        edge = x in (0, 80) or y in (0, 4)
        c = fade[min(len(fade) - 1, (x - 1) * len(fade) // 79)] if not edge else (0, 0, 0, 255)
        if not edge and y == 1: c = tuple(min(255, v + 28) for v in c[:3]) + (255,)  # a little shine on top
        dark = (0, 0, 0, 255) if edge else (0x24, 0x1d, 0x2b, 255) if y > 1 else (0x30, 0x28, 0x38, 255)
        bar.putpixel((x, y), dark); bar.putpixel((x, y + 6), c)
bar.save(f'{ASSETS}/textures/gui/mana_bar.png')

# ---------- the tier 1 forge: unlit and burning (its fire is animated), drawn in code from the block atlas ----------
rig('forge_t1_unlit', 'ForgeUnlitRig', lambda c: 0, lambda c: 'block/forge_unlit', raw=True, prep=station_prep)
rig('forge_t1_active', 'ForgeActiveRig', lambda c: 0, lambda c: 'block/forge_active', raw=True, prep=station_prep)
json.dump({'animation': {'frametime': 3}}, open(f'{ASSETS}/textures/block/forge_active.png.mcmeta', 'w'))
# the forge blueprint: the drawing sheet lifted a hair off the paper, like the other blueprints
fbp = turned('forge_blueprint', 'forge_blueprint')
for el in fbp['elements']:
    if any(f['texture'] == '#1' for f in el['faces'].values()):
        el['from'][2] = round(el['from'][2] - 0.02, 3); el['to'][2] = round(el['to'][2] + 0.02, 3)
json.dump(fbp, open(f'{ASSETS}/models/item/forge_blueprint.json', 'w'), indent=1)

# ---------- gems: 3D items (picture on the north side, like the blueprints), and their ores and blocks ----------
for g in ('ruby', 'topaz', 'sapphire', 'amber'):
    turned(g, g)
    for src, out in ((f'deepslate_{g}_ore', f'deepslate_{g}_ore'), (f'{g}_block', f'{g}_block')):
        m = load(src)
        img = images(m)[0]
        k = img.width / m['resolution']['width']
        faces = m['elements'][0]['faces']
        tiles = {d: img.crop(tuple(int(v * k) for v in f['uv'])) for d, f in faces.items()}
        distinct = {t.tobytes(): d for d, t in tiles.items()}
        if len(distinct) == 1:
            save_tex(tiles['north'], f'block/{out}')
            model = {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'craftsmithing:block/{out}'}}
        else:   # some sides differ: one texture per side
            for d, t in tiles.items(): save_tex(t, f'block/{out}_{d}')
            model = {'parent': 'minecraft:block/cube', 'textures': {**{d: f'craftsmithing:block/{out}_{d}' for d in tiles}, 'particle': f'craftsmithing:block/{out}_north'}}
        json.dump(model, open(f'{ASSETS}/models/block/{out}.json', 'w'), indent=1)
# ---------- the tier 1 resource generator: drawn from the gap between its pillars ----------
rig('resource_generator_t1', 'ResourceGeneratorRig', lambda c: 0, lambda c: 'block/resource_generator', prep=station_prep, raw=True)
json.dump({'textures': {'particle': 'craftsmithing:block/resource_generator'}}, open(f'{ASSETS}/models/block/resource_generator.json', 'w'))

# ---------- the tier 1 bounding station's mat: drawn from the minion's seat; the player's seat group is turned round ----------
def mat_prep(m):
    banner_prep(m)
    for g in m['groups']: g['rotation'] = [0, 0, 0]  # baked onto the cubes above
rig('bounding_mat', 'BoundingMatRig', lambda c: 0, lambda c: 'block/bounding_mat', prep=mat_prep, tex_index=1, raw=True)
json.dump({'textures': {'particle': 'craftsmithing:block/bounding_mat'}}, open(f'{ASSETS}/models/block/bounding_mat.json', 'w'))

# ---------- the tier 1 training yard's dummy (its floor mat isn't in a group, so it's left out: the real floor blocks stay) ----------
rig('training_yard_t1', 'TrainingYardRig', lambda c: 0, lambda c: 'block/training_yard', raw=True)

# ---------- enemies and the bestiary ----------
# the living rock: one texture, painted as it should look; modelled facing north like the golem
rig('living_rock', 'LivingRockRig', lambda c: 0, lambda c: 'entity/living_rock', raw=True)
# the bestiary book: held as a plain item model; its "open" animation plays in the book's menu
# modelled round x=0, z=-3 (GeckoLib's way): moved into the middle of the item's space; its gem cover faces west, so the
# inventory, item frames and ground turn it round to show the cover
simple('bestiary_book', 'bestiary_book', shift=(8, -5, 11), extra={'display': {
    'gui': {'rotation': [0, 90, 0], 'translation': [0, 0, 0], 'scale': [0.85, 0.85, 0.85]},
    'fixed': {'rotation': [0, 90, 0], 'translation': [0, 0, 0], 'scale': [0.8, 0.8, 0.8]},
    'ground': {'rotation': [0, 90, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
    'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, -1, 0], 'scale': [0.5, 0.5, 0.5]},
    'firstperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, -3, 0], 'scale': [0.75, 0.75, 0.75]}}})
rig('bestiary_book', 'BestiaryBookRig', lambda c: 0, lambda c: 'item/bestiary_book_0', raw=True, prep=station_prep)  # spine isn't in a group

# the lesser cactoid: its face changes while it bites and dies (frame-by-frame textures, 20 a second)
rig('lesser_cactoid', 'LesserCactoidRig', lambda c: 0, lambda c: 'entity/lesser_cactoid', raw=True)
_cact = images(load('lesser_cactoid'))
for _what, _img in (('attack', _cact[1]), ('death', _cact[2])):
    for _k in range(_img.height // 32): save_tex(_img.crop((0, _k * 32, 32, _k * 32 + 32)), f'entity/lesser_cactoid_{_what}_{_k}')
simple('cactoid_meat', 'cactoid_meat')
simple('cooked_cactoid_meat', 'cooked_cactoid_meat')
# the sludge: the second texture is its hungry look
rig('sludge', 'SludgeRig', lambda c: 0, lambda c: 'entity/sludge', raw=True)
save_tex(images(load('sludge'))[1], 'entity/sludge_hungry')
# the dreep: one texture per dye colour, only its woolly body tinted (eyes, teeth, legs keep theirs)
DYES = {'white': 0xF9FFFE, 'orange': 0xF9801D, 'magenta': 0xC74EBD, 'light_blue': 0x3AB3DA, 'yellow': 0xFED83D, 'lime': 0x80C71F,
        'pink': 0xF38BAA, 'gray': 0x474F52, 'light_gray': 0x9D9D97, 'cyan': 0x169C9C, 'purple': 0x8932B8, 'blue': 0x3C44AA,
        'brown': 0x835432, 'green': 0x5E7C16, 'red': 0xB02E26, 'black': 0x1D1D21}
def dye(img, col, box=None):
    out = img.copy(); px = out.load(); r0, g0, b0 = (col >> 16) & 255, (col >> 8) & 255, col & 255
    x0, y0, x1, y1 = box or (0, 0, img.width, img.height)
    for y in range(y0, y1):
        for x in range(x0, x1):
            r, g, b, a = px[x, y]
            if a and max(r, g, b) - min(r, g, b) < 24 and (r + g + b) / 3 > 100:  # a light grey: wool
                k = (r + g + b) / 3 / 255
                px[x, y] = (int(r0 * k), int(g0 * k), int(b0 * k), a)
    return out
rig('dreep', 'DreepRig', lambda c: 0, lambda c: 'entity/dreep_white', raw=True)
_dimg = images(load('dreep'))[0]
for _c, _v in DYES.items():
    save_tex(dye(_dimg, _v, (0, 0, 54, 25)), f'entity/dreep_{_c}')  # the body only: the head's eye whites keep their colour
_wool = load('dreep_wool')
_wimg = images(_wool)[0]
for _c, _v in DYES.items():
    _wm = convert(_wool, f'item/dreep_wool_{_c}', [save_tex(dye(_wimg, _v), f'item/dreep_wool_{_c}')])
    _wm['display'] = {'gui': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
        'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
        'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [0.55, 0.55, 0.55]},
        'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]}}
    json.dump(_wm, open(f'{ASSETS}/models/item/dreep_wool_{_c}.json', 'w'), indent=1)
# the terra tortoise: the second texture is its scared face (while hiding in its shell)
rig('terra_tortoise', 'TerraTortoiseRig', lambda c: 0, lambda c: 'entity/terra_tortoise', raw=True)
save_tex(images(load('terra_tortoise'))[1], 'entity/terra_tortoise_scared')
_sp = load('terra_tortoise_shell_piece')
_spm = convert(_sp, 'item/terra_tortoise_shell_piece', [save_tex(images(_sp)[0], 'item/terra_tortoise_shell_piece')])
_spm.setdefault('display', {})['gui'] = centre_gui(_spm, 1.0)
_spm['display']['fixed'] = _spm['display']['gui']
_spm['display']['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]}
json.dump(_spm, open(f'{ASSETS}/models/item/terra_tortoise_shell_piece.json', 'w'), indent=1)
# the ghosty (back from v1): the dizzy face is its second texture
rig('ghosty', 'GhostyRig', lambda c: 0, lambda c: 'entity/ghosty', raw=True)
save_tex(images(load('ghosty'))[1], 'entity/ghosty_dizzy')
simple('ghosty_cloth', 'ghosty_cloth')
# ---------- primitive grenade (demolitionist) ----------
# base and trigger are each in their own material; thrown, the lever has popped off and only the cap is left
gfull, gthrown = load('primitive_grenade_full'), load('primitive_grenade_thrown')
gimgs, timgs = images(gfull), images(gthrown)
for mat, pal in MATERIALS.items():
    names = [save_tex(recolour(img, pal), f'item/part/grenade_{mat}_{i}') for i, img in enumerate(gimgs)]
    tnames = [save_tex(recolour(img, pal), f'item/part/grenade_thrown_{mat}_{i}') for i, img in enumerate(timgs)]
    convert(gfull, f'item/part/grenade_base_{mat}', names, {'base'}, display=False)
    convert(gfull, f'item/part/grenade_trigger_{mat}', names, {'trigger'}, display=False)
    convert(gthrown, f'item/part/grenade_cap_{mat}', tnames, {'trigger'}, display=False)
gwhole = convert(gfull, 'item/part/grenade_whole_preview', [f'craftsmithing:item/part/grenade_wood_{i}' for i in range(len(gimgs))], display=False)
os.remove(f'{ASSETS}/models/item/part/grenade_whole_preview.json')
gd = {'thirdperson_righthand': {'rotation': [0, 90, 0], 'translation': [0, 0.75, 2], 'scale': [0.5, 0.5, 0.5]},
      'firstperson_righthand': {'rotation': [0, 90, 0], 'translation': [0, 0.5, 0], 'scale': [0.75, 0.75, 0.75]},
      'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]}}
gd['gui'] = centre_gui(gwhole, 1.0); gd['fixed'] = gd['gui']
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:item/part/grenade_iron_0'},
           'display': gd}, open(f'{ASSETS}/models/item/primitive_grenade.json', 'w'), indent=1)
# the loose parts, one look per material
for part in ('grenade_base', 'grenade_trigger'):
    hm = load(part); hims = images(hm)
    for mat, pal in MATERIALS.items():
        names = [save_tex(recolour(img, pal), f'item/part_icon/{part}_{mat}_{i}') for i, img in enumerate(hims)]
        model = convert(hm, f'item/part_icon/{part}_{mat}', names)
        model['display'] = json.loads(json.dumps(HANDHELD))
        model['display']['gui'] = centre_gui(model, 1.0)
        model['display']['fixed'] = model['display']['gui']
        json.dump(model, open(f'{ASSETS}/models/item/part_icon/{part}_{mat}.json', 'w'), indent=1)
    gb = json.load(open(f'{ASSETS}/models/item/part_icon/{part}_wood.json'))
    gb['overrides'] = [{'predicate': {'craftsmithing:material': i}, 'model': f'craftsmithing:item/part_icon/{part}_{mat}'}
                       for i, mat in enumerate(MATERIALS) if i > 0]
    json.dump(gb, open(f'{ASSETS}/models/item/{part}.json', 'w'), indent=1)
turned('demolition_kit_blueprint', 'demolition_kit_blueprint')
# ---------- sledgehammer (demolitionist): head + two tool rods ----------
# modelled GeckoLib-style round x=0, z=0 and 25 pixels tall: moved into the item's space
sm = load('sledgehammer_full'); simgs = images(sm)
SLEDGE = dict(shift=(8, -4, 8))
for mat, pal in MATERIALS.items():
    names = [save_tex(recolour(img, pal), f'item/part/sledgehammer_{mat}_{i}') for i, img in enumerate(simgs)]
    for part, groups in (('sledgehammer_head', {'hammer head'}), ('sledgehammer_binding', {'tool rod 1'}), ('sledgehammer_rod', {'tool rod 2'})):
        convert(sm, f'item/part/{part}_{mat}', names, groups, display=False, **SLEDGE)
sw = convert(sm, 'item/part/sledgehammer_whole_preview', [f'craftsmithing:item/part/sledgehammer_wood_{i}' for i in range(len(simgs))], display=False, **SLEDGE)
os.remove(f'{ASSETS}/models/item/part/sledgehammer_whole_preview.json')
sd = copy.deepcopy(HANDHELD)
# the model stands straight up (vanilla tools lean 45 degrees), so it's turned 45 degrees less, and slid along so the
# hand grips near the bottom of the handle
sd['thirdperson_righthand'] = {'rotation': [0, -90, 10], 'translation': [0, 6, 0.5], 'scale': [0.85, 0.85, 0.85]}
sd['thirdperson_lefthand'] = {'rotation': [0, 90, -10], 'translation': [0, 6, 0.5], 'scale': [0.85, 0.85, 0.85]}
sd['firstperson_righthand'] = {'rotation': [0, -90, -20], 'translation': [1.13, 4.6, 1.13], 'scale': [0.68, 0.68, 0.68]}
sd['firstperson_lefthand'] = {'rotation': [0, 90, 20], 'translation': [1.13, 4.6, 1.13], 'scale': [0.68, 0.68, 0.68]}
sd['gui'] = centre_gui(sw, 0.9); sd['fixed'] = sd['gui']
sd['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]}
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:item/part/sledgehammer_iron_0'},
           'display': sd}, open(f'{ASSETS}/models/item/crafted_sledgehammer.json', 'w'), indent=1)
material_icons('sledgehammer_head', 'sledgehammer_head')
# the lurker: the creeper's charging cousin
rig('lurker', 'LurkerRig', lambda c: 0, lambda c: 'entity/lurker', raw=True)
simple('lurker_horn', 'lurker_horn')
# ---------- alchemist's cane: grip + two tool rods ----------
cm = load('cane_full')
# the middle rod's cube sits loose in the outliner, next to its (empty) group: put it in
for n in cm['outliner']:
    if isinstance(n, dict) and n['uuid'] == 'ccd4611b-0f03-e674-775a-695cfa6dd676': n['children'].append('9a34267e-b912-1eef-34a5-20d7597f6a1f')
cm['outliner'] = [n for n in cm['outliner'] if n != '9a34267e-b912-1eef-34a5-20d7597f6a1f']
cimgs = images(cm)
for mat, pal in MATERIALS.items():
    names = [save_tex(recolour(img, pal), f'item/part/cane_{mat}_{i}') for i, img in enumerate(cimgs)]
    for part, groups in (('cane_grip', {'cane grip'}), ('cane_upper', {'cane middle tool rod'}), ('cane_rod', {'can bottom tool rod'})):
        convert(cm, f'item/part/{part}_{mat}', names, groups, display=False)
cw = convert(cm, 'item/part/cane_whole_preview', [f'craftsmithing:item/part/cane_wood_{i}' for i in range(len(cimgs))], display=False)
os.remove(f'{ASSETS}/models/item/part/cane_whole_preview.json')
cd = copy.deepcopy(HANDHELD)
cd.update(copy.deepcopy(cm.get('display', {})))  # how you made it sit in the hands
cd['gui'] = centre_gui(cw, 0.9); cd['fixed'] = cd['gui']
cd['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]}
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:item/part/cane_wood_0'},
           'display': cd}, open(f'{ASSETS}/models/item/crafted_cane.json', 'w'), indent=1)
material_icons('cane_grip', 'cane_grip')
turned('alchemist_kit_blueprint', 'alchemist_kit_blueprint')
# ---------- alchemist's primitive spewer: fan (top slot) + body (middle) + tank (bottom) ----------
# a GeckoLib file: its models sit round x/z 0 and GeckoLib lifts items half a block, so move them to the block's middle
SPEW = dict(shift=(8, 8, 8))
pm = load('primitive_spewer')
pimgs = images(pm)
pimgs = [img.crop((0, 0, img.width, img.width)) if img.height > img.width else img for img in pimgs]  # its 12 frames are all the same: keep one
for mat, pal in MATERIALS.items():
    names = [save_tex(recolour(img, pal), f'item/part/spewer_{mat}_{i}') for i, img in enumerate(pimgs)]
    for part, groups in (('spewer_fan', {'fAN'}), ('spewer_body', {'spewer part'}), ('spewer_tank', {'tank'})):
        convert(pm, f'item/part/{part}_{mat}', names, groups, display=False, **SPEW)
pw = convert(pm, 'item/part/spewer_whole_preview', [f'craftsmithing:item/part/spewer_wood_{i}' for i in range(len(pimgs))], display=False, **SPEW)
os.remove(f'{ASSETS}/models/item/part/spewer_whole_preview.json')
pd = copy.deepcopy(pm.get('display', {}))  # how you made it sit in the hand
pd['gui'] = centre_gui(pw, 0.62); pd['fixed'] = pd['gui']
pd['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:item/part/spewer_iron_1'},
           'display': pd}, open(f'{ASSETS}/models/item/primitive_spewer.json', 'w'), indent=1)
material_icons('spewer_body', 'spewer_body')
material_icons('spewer_fan', 'spewer_fan')
material_icons('spewer_tank', 'spewer_tank', shift=(8, 8, 8))
# the spewed liquid: one grey look, coloured in code (blue water, orange lava)
shot = load('spewer_shot')
convert(shot, 'item/part/spewer_shot', [save_tex(img, f'item/part/spewer_shot_{i}') for i, img in enumerate(images(shot))], display=False, shift=(8, 0, 8))
print('models done')

import gui_light
gui_light.fix()
