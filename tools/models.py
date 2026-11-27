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


def convert(m, out, tex_names, groups=None, shift=(0, 0, 0), parent=None, extra=None, display=True, mirror_about=None):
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

# the finished sword is drawn part by part in code; this file only holds how it sits in each view
sw_display = copy.deepcopy(HANDHELD)  # just like a vanilla sword: same size, same place in the hand
sw_display['gui'] = {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:item/part/sword_blade_stone_0'},
           'display': sw_display}, open(f'{ASSETS}/models/item/crafted_sword.json', 'w'), indent=1)
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'craftsmithing:item/part/pickaxe_head_stone_0'},
           'display': sw_display}, open(f'{ASSETS}/models/item/crafted_pickaxe.json', 'w'), indent=1)

# ---------- stations ----------
for name, out in (('melee_station_t1', 'melee_station'), ('combination_station', 'combination_station'), ('tool_station_t1', 'tool_station')):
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

bp = turned('sword_blueprint', 'common_sword_blueprint')
turned('pickaxe_blueprint', 'common_pickaxe_blueprint')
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
print('models done')
