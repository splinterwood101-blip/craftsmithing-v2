"""Turns the player attack animations made in Blockbench (on the player template, with the tool held in the right arm)
into one Player Animation Library file: assets/craftsmithing/player_animations/tools.json.

The template nests things: Waist holds the Head and the Body, the Body holds both arms. The library moves the player's
parts on their own, so Waist and Body become pivot bones ("waist", "upper") that the parts are parented to, which keeps
the same movement. The held tool's group becomes "right_item" (the item in the right hand)."""
import json

BB = 'blockbench'
OUT = 'src/main/resources/assets/craftsmithing/player_animations/tools.json'
NAMES = {'Head': 'head', 'Body': 'upper', 'Waist': 'waist', 'Right Arm': 'right_arm', 'Left Arm': 'left_arm',
         'Right Leg': 'right_leg', 'Left Leg': 'left_leg'}
PARENTS = {'body': 'upper', 'right_arm': 'upper', 'left_arm': 'upper', 'upper': 'waist', 'head': 'waist'}
MODEL = {'waist': {'pivot': [0, 12, 0]}, 'upper': {'pivot': [0, 24, 0]}}

# file -> {animation name in Blockbench: name in the game}, and the group that holds the tool
FILES = {
    'axe_attack': ({'attack combo part one': 'axe_combo_1', 'attack combo part 2': 'axe_combo_2', 'attack combo part 3': 'axe_combo_3'}, 'axe'),
    'shovel_attack': ({'attack': 'shovel_attack', 'attack loop': 'shovel_attack_loop'}, 'shovel full'),
}

def num(v):
    try: return float(v)
    except (TypeError, ValueError): return 0.0

out = {'format_version': '1.8.0', 'animations': {}, 'parents': PARENTS, 'model': MODEL}
for f, (anims, tool) in FILES.items():
    m = json.load(open(f'{BB}/{f}.bbmodel'))
    for a in m['animations']:
        if a['name'] not in anims: continue
        bones = {}
        for an in a['animators'].values():
            name = 'right_item' if an['name'] == tool else NAMES.get(an['name'])
            if not name or not an.get('keyframes'): continue
            chans = {}
            for k in sorted(an['keyframes'], key=lambda k: k['time']):
                if k['channel'] not in ('rotation', 'position'): continue
                d = k['data_points'][0]
                frame = {'vector': [num(d.get('x')), num(d.get('y')), num(d.get('z'))]}
                if k.get('interpolation') == 'step': frame['easing'] = 'step'
                chans.setdefault(k['channel'], {})[f"{round(k['time'], 4)}"] = frame
            if chans: bones[name] = chans
        out['animations'][anims[a['name']]] = {
            'loop': 'hold_on_last_frame' if a.get('loop') != 'loop' else True,
            'animation_length': a['length'], 'bones': bones}
json.dump(out, open(OUT, 'w'), indent=1)
print('animations:', ', '.join(f"{k} ({v['animation_length']}s)" for k, v in out['animations'].items()))
