"""Item models drawn face-on in menus (no tilt) are lit from the front, like vanilla's flat items; otherwise Minecraft
lights them like blocks seen from the side, which makes them look darker in the inventory than on the ground."""
import glob, json

def fix(assets='src/main/resources/assets/craftsmithing'):
    n = 0
    for f in glob.glob(f'{assets}/models/item/**/*.json', recursive=True):
        m = json.load(open(f))
        if 'elements' not in m or m.get('gui_light'): continue
        r = m.get('display', {}).get('gui', {}).get('rotation', [0, 0, 0])
        if r[0] == 0 and r[2] == 0 and r[1] % 180 == 0:
            m['gui_light'] = 'front'
            json.dump(m, open(f, 'w'), indent=1)
            n += 1
    return n

if __name__ == '__main__':
    print('front-lit item models:', fix())
