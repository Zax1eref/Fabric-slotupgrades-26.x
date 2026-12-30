"""Writes the models, recipes and texts of all upgrades, and draws their plate, the tabs and the icon."""
import json
import os
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RES = HERE + '/../src/main/resources/'
ID = 'slot-upgrades'
# name: the block
STATIONS = {
    'crafting': 'crafting_table', 'furnace': 'furnace', 'blast_furnace': 'blast_furnace', 'smoker': 'smoker', 'smithing': 'smithing_table',
    'anvil': 'anvil', 'grindstone': 'grindstone', 'stonecutter': 'stonecutter', 'loom': 'loom', 'cartography': 'cartography_table',
    'enchanting': 'enchanting_table', 'brewing': 'brewing_stand', 'ender_chest': 'ender_chest', 'inventory': 'chest'}


def write(path, data):
    os.makedirs(os.path.dirname(RES + path), exist_ok=True)
    with open(RES + path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


lang = {
    'slot-upgrades.already': 'You already have this upgrade',
    'slot-upgrades.crafting': 'Your inventory now has a 3x3 crafting grid',
    'slot-upgrades.added': '%s added above your inventory',
    'slot-upgrades.search': 'Search',
    'slot-upgrades.sort': 'Sort',
    'slot-upgrades.row': 'Your inventory now has %s rows, scroll over it to see them all'}
write(f'assets/{ID}/models/item/plate.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{ID}:item/plate'}})
for name, block in STATIONS.items():
    item = name + ('_upgrade' if name == 'inventory' else '_slot_upgrade')
    lang[f'item.{ID}.{item}'] = ' '.join(w.capitalize() for w in item.split('_'))
    flat = name == 'brewing'
    chest = block.endswith('chest')
    # the block of the game itself, small, in front of the plate
    write(f'assets/{ID}/models/item/{item}.json', {
        'parent': f'minecraft:{"item" if flat or chest else "block"}/{block}',
        'display': {'gui': {'rotation': [0, 0, 0] if flat else [30, 45 if chest else 225, 0], 'translation': [0, 0, 8], 'scale': [0.6] * 3 if flat else [0.4] * 3}}})
    plate = {'type': 'minecraft:model', 'model': f'{ID}:item/plate'}
    small = {'type': 'minecraft:model', 'model': f'{ID}:item/{item}'}
    if chest:
        # the game draws chests with code
        small = {'type': 'minecraft:special', 'base': f'{ID}:item/{item}', 'model': {'type': 'minecraft:chest', 'texture': 'minecraft:' + ('normal' if block == 'chest' else 'ender')}}
    write(f'assets/{ID}/items/{item}.json', {'model': {
        'type': 'minecraft:select', 'property': 'minecraft:display_context',
        'cases': [{'when': 'gui', 'model': {'type': 'minecraft:composite', 'models': [plate, small]}}],
        'fallback': plate}})
    # a crafting table is in all of them
    key = {'I': 'minecraft:iron_ingot', 'C': 'minecraft:crafting_table'}
    pattern = [' I ', 'ICI', ' I ']
    if name != 'crafting':
        pattern = [' I ', 'ISI', ' C ']
        key['S'] = 'minecraft:' + block
    if name == 'enchanting':
        key['I'] = 'minecraft:bookshelf'
    write(f'data/{ID}/recipe/{item}.json', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern, 'key': dict(sorted(key.items())), 'result': {'id': f'{ID}:{item}'}})
write(f'assets/{ID}/lang/en_us.json', lang)


def picture(rows, colors, scale=1):
    out = np.array([[colors[c] for c in row] for row in rows], dtype=np.uint8)
    return Image.fromarray(out.repeat(scale, 0).repeat(scale, 1))


def save(image, path):
    os.makedirs(os.path.dirname(RES + path), exist_ok=True)
    image.save(RES + path)


# a dark plate in a golden frame, with corners to screw it on
PLATE = """
.oooooooooooooo.
oRgGGGGGGGGGGgRo
ogYyyyyyyyyyyYdo
oGyssssssssssydo
oGysaaaaaaaabydo
oGysaaaaaaaabydo
oGysaaaaaaaabydo
oGysaaaaaaaabydo
oGysaaaaaaaabydo
oGysaaaaaaaabydo
oGysaaaaaaaabydo
oGysaaaaaaaabydo
oGybbbbbbbbbbydo
ogYyyyyyyyyyyYdo
oRdddddddddddDRo
.oooooooooooooo.
""".split()
COLORS = {'.': (0, 0, 0, 0), 'o': (48, 30, 8, 255), 'G': (255, 226, 122, 255), 'g': (240, 196, 84, 255), 'y': (196, 142, 44, 255), 'Y': (222, 172, 64, 255),
          'd': (150, 100, 28, 255), 'D': (150, 100, 28, 255), 'R': (255, 246, 204, 255), 's': (24, 26, 38, 255), 'a': (46, 50, 70, 255), 'b': (70, 76, 102, 255)}
save(picture(PLATE, COLORS), f'assets/{ID}/textures/item/plate.png')


def tab(face, light, dark, open_):
    t = np.zeros((18, 18, 4), np.uint8)
    t[..., 3] = 255
    t[1:, 1:17, :3] = face
    t[1, 1:17, :3] = t[1:, 1, :3] = light
    t[2:, 16, :3] = dark
    t[0, 0, 3] = t[0, 17, 3] = 0
    if not open_:
        t[17, :, :3] = 0
    return Image.fromarray(t)


save(tab((198, 198, 198), (255, 255, 255), (85, 85, 85), True), f'assets/{ID}/textures/gui/sprites/tab_open.png')
save(tab((139, 139, 139), (190, 190, 190), (72, 72, 72), False), f'assets/{ID}/textures/gui/sprites/tab.png')

# the icon: the grid grows from four slots to nine
n = 36
y, x = np.mgrid[0:n, 0:n]
icon = np.array([60, 46, 30]) * (1.5 - np.hypot(x - 17, y - 14) / 34)[..., None]
icon[:2, :] = icon[:, :2] = (30, 20, 10)
icon[-2:, :] = icon[:, -2:] = (150, 116, 70)
for i in range(9):
    r, c = divmod(i, 3)
    top, left = 5 + r * 9, 5 + c * 9
    new = r == 2 or c == 2
    icon[top:top + 8, left:left + 8] = (112, 78, 20) if new else (44, 44, 48)
    icon[top + 1:top + 8, left + 1:left + 8] = (255, 236, 160) if new else (214, 214, 220)
    icon[top + 1:top + 7, left + 1:left + 7] = (238, 182, 62) if new else (134, 134, 142)
    if new:
        # a plus in each new slot
        icon[top + 2:top + 6, left + 3:left + 5] = icon[top + 3:top + 5, left + 2:left + 6] = (255, 250, 224)
save(Image.fromarray(icon.clip(0, 255).astype(np.uint8)).resize((n * 11, n * 11), Image.NEAREST), f'assets/{ID}/icon.png')
