"""Turns the player attack animations made in Blockbench (on the player template, with the tool held in the right arm)
into one Player Animation Library file: assets/craftsmithing/player_animations/tools.json.

The template nests things: Waist holds the Head and the Body, the Body holds both arms. The library moves the player's
parts on their own, so Waist and Body become pivot bones ("waist", "upper") that the parts are parented to, which keeps
the same movement.

Your template is a "free" Blockbench model, whose X and Y turns go the other way from the Bedrock/GeckoLib files the
library reads (the arm swung backwards in game), so those are flipped here, along with sideways moves.
The tool's own movement (its group's keyframes) is left out for now: the library starts it from Minecraft's normal grip,
not from the tilted angle the tool has in the template, so its turns sent it flying. The tool stays gripped in the hand
and moves with the arm."""
TOOL_MOTION = False
# hand-made tool turns, in the hand's own frame (y = a twist about the arm, which flips the tool round). Axe part 2 is
# a backhand, so the axe is flipped to lead with its blade; part 3 flips it back right away, as the Blockbench one does.
TOOL_TURNS = {
    'axe_combo_2': {'0': [0, 180, 0], '0.5': [0, 180, 0]},
    'axe_combo_3': {'0': [0, 180, 0], '0.0833': [0, 0, 0]},
}
# Blockbench interpolation -> the library's easing ("smooth" in Blockbench is catmullrom)
EASING = {'catmullrom': 'catmullrom', 'bezier': 'bezier', 'step': 'step'}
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
        sounds, particles = {}, {}
        for an in a['animators'].values():
            if an.get('type') == 'effect':
                # sound and particle keyframes made in Blockbench's Effects row
                for k in an.get('keyframes', []):
                    d = (k.get('data_points') or [{}])[0]
                    t = f"{round(k['time'], 4)}"
                    if k['channel'] == 'sound' and d.get('effect'): sounds[t] = {'effect': d['effect']}
                    if k['channel'] == 'particle' and d.get('effect'): particles[t] = {'effect': d['effect'], 'locator': d.get('locator', '')}
                continue
            if an['name'] == tool and not TOOL_MOTION: continue
            name = 'right_item' if an['name'] == tool else NAMES.get(an['name'])
            if not name or not an.get('keyframes'): continue
            chans = {}
            for k in sorted(an['keyframes'], key=lambda k: k['time']):
                if k['channel'] not in ('rotation', 'position'): continue
                d = k['data_points'][0]
                x, y, z = num(d.get('x')), num(d.get('y')), num(d.get('z'))
                v = [-x, -y, z] if k['channel'] == 'rotation' else [-x, y, z]
                frame = {'vector': [round(c, 4) + 0.0 for c in v]}
                if k.get('interpolation') in EASING: frame['easing'] = EASING[k['interpolation']]
                chans.setdefault(k['channel'], {})[f"{round(k['time'], 4)}"] = frame
            if chans: bones[name] = chans
        if anims[a['name']] in TOOL_TURNS:
            bones['right_item'] = {'rotation': {t: {'vector': v} for t, v in TOOL_TURNS[anims[a['name']]].items()}}
        extra = {}
        if sounds: extra['sound_effects'] = sounds
        if particles: extra['particle_effects'] = particles
        out['animations'][anims[a['name']]] = {**extra,
            'loop': 'hold_on_last_frame' if a.get('loop') != 'loop' else True,
            'animation_length': a['length'], 'bones': bones}
json.dump(out, open(OUT, 'w'), indent=1)
print('animations:', ', '.join(f"{k} ({v['animation_length']}s)" for k, v in out['animations'].items()))
