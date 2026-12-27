"""Regenerate checked-in resources with Python 3.10+, Pillow and DejaVu Sans Bold."""
from pathlib import Path
from math import radians, sin, cos
import json
import re
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
MOD = 'machinometry_ae2'
ASSETS = ROOT / 'shared/src/main/resources/assets' / MOD
TEX = ASSETS / 'textures/block'
TEX.mkdir(parents=True, exist_ok=True)
SOURCE = ROOT / 'shared/src/main/java/com/nstut/machinometry/ae2/Meter.java'
catalog = re.findall(r'([A-Z0-9_]+)\("([^"]+)", "([^"]+)", (\d+)\)', SOURCE.read_text())
labels = ('LINK CH CHMAX NODE AE- AE+ AE CTRL SEC P2P AP '
          'ITEM FLUID BYTE TYPE CELL STOCK IN OUT IN-F OUT-F FULL ETA '
          'CPU RAM JOB WORK DONE PLAN LEFT').split()
accent = ['#7edbf2', '#ffc685', '#aa90ff', '#95e4dc', '#ff9c8e', '#99ceff']
processors = ['logic_processor', 'calculation_processor', 'engineering_processor']
parts = ['fluix_crystal', 'certus_quartz_crystal', 'formation_core', 'annihilation_core',
         'printed_silicon', 'fluix_glass_cable', 'quartz_glass', *processors]
assert len(catalog) == len(labels) == len(parts)*len(processors)


def write(file, obj):
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps(obj, separators=(',', ':')) + '\n')


def box(start, end, surface, front=None):
    faces = {side: {'texture': '#' + surface} for side in 'north south east west up down'.split()}
    if front:
        faces['north'] = {'texture': '#' + front, 'uv': [0, 0, 16, 16]}
    return {'from': start, 'to': end, 'faces': faces}


def dial(key, label, group):
    image = Image.new('RGB', (128, 128), '#171829')
    draw = ImageDraw.Draw(image)
    color = accent[group]
    draw.rounded_rectangle((1, 1, 126, 126), radius=15, outline='#534966', width=3)
    draw.arc((6, 6, 121, 121), 150, 390, color, 2)
    draw.arc((6, 6, 121, 121), 350, 390, '#ff8075', 4)
    for i in range(25):
        angle = radians(-120 + i * 10)

        def p(r):
            return round(63.5 + r * sin(angle)), round(63.5 - r * cos(angle))

        major = i % 6 == 0
        draw.line([p(43 if major else 49), p(55)], '#effbff', width=3 if major else 1)
        if major:
            draw.text(p(35), str(i * 100 // 24), font=ImageFont.truetype('DejaVuSans-Bold.ttf', 10),
                      fill='#edeffc', anchor='mm')
    draw.ellipse((58, 58, 69, 69), fill=color)
    draw.rounded_rectangle((28, 92, 99, 115), radius=6, fill=color)
    draw.text((64, 104), label, font=ImageFont.truetype('DejaVuSans-Bold.ttf', 15),
              fill='#151625', anchor='mm')
    image.save(TEX / (key + '.png'))


def casing(group):
    # The north face aligns with Machinometry's animated needle at z=2.
    elements = [
        box([3, 3, 14], [13, 13, 16], 'metal'),
        box([2, 2, 6], [14, 14, 14], 'body'),
        box([1, 1, 3], [15, 15, 6], 'metal'),
        box([2, 2, 2], [14, 14, 3], 'rim', 'dial'),
        box([6, 1, 2.1], [10, 2, 3], 'lamp'),
    ]
    for x in (1, 14):
        for y in (1, 14):
            elements.append(box([x, y, 2.25], [x+1, y+1, 3], 'body'))
    for x in (1, 14):
        if group == 0:  # bundled network conductors
            for y in (4, 7, 10):
                elements.append(box([x, y, 6], [x+1, y+1, 12], 'rim'))
        elif group == 1:  # terminal posts
            for y in (4, 10):
                elements.append(box([x, y, 6], [x+1, y+2, 14], 'copper'))
        elif group == 2:  # cell trays
            for y in (3, 6, 9, 12):
                elements.append(box([x, y, 7], [x+1, y+1, 13], 'metal'))
        elif group == 3:  # flow couplings
            elements.append(box([x, 5, 6], [x+1, 11, 14], 'rim'))
            elements.append(box([x, 4, 9], [x+1, 5, 11], 'steel'))
        elif group == 4:  # alarm guard
            elements.append(box([x, 2, 6], [x+1, 14, 9], 'copper'))
            elements.append(box([x, 5, 10], [x+1, 11, 12], 'lamp'))
        else:  # processor fins
            for z in (7, 9, 11, 13):
                elements.append(box([x, 3, z], [x+1, 13, z+0.5], 'steel'))
    return {'parent': 'minecraft:block/block', 'textures': {
        'particle': '#body', 'metal': 'minecraft:block/smooth_stone', 'copper': 'minecraft:block/copper_block',
        'body': 'minecraft:block/polished_deepslate', 'steel': 'minecraft:block/iron_block',
        'rim': 'minecraft:block/amethyst_block'}, 'elements': elements}


def recipes(key, idx):
    name = MOD + ':' + key
    for version, modern in [('1.20.1', False), ('1.21.1', True)]:
        dest = ROOT / 'shared' / version / 'data' / MOD
        recipe = {'type': 'minecraft:crafting_shaped', 'category': 'redstone',
                  'pattern': ['IGI', 'CPA', 'IRI'], 'key': {
                      'I': {'item': 'minecraft:iron_ingot'}, 'G': {'item': 'minecraft:glass_pane'},
                      'C': {'item': 'ae2:fluix_glass_cable'}, 'P': {'item': 'ae2:' + processors[idx // 10]},
                      'A': {'item': 'ae2:' + parts[idx % 10]}, 'R': {'item': 'minecraft:comparator'}},
                  'result': {'id' if modern else 'item': name, 'count': 1}}
        write(dest / ('recipe' if modern else 'recipes') / (key+'.json'), recipe)
        loot = {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [
            {'type': 'minecraft:item', 'name': name}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}
        write(dest / ('loot_table' if modern else 'loot_tables') / 'blocks' / (key+'.json'), loot)


language = {}
for group in range(6):
    write(ASSETS / f'models/block/body_{group}.json', casing(group))
for idx, (enum, title, unit, scale) in enumerate(catalog):
    key = enum.lower()
    group = (1 if 4 <= idx < 7 else 0 if idx < 11 else 2 if idx < 17 else
             3 if idx < 21 else 4 if idx < 23 else 5)
    language[f'block.{MOD}.{key}'] = 'ME ' + title
    dial(key, labels[idx], group)
    variants = {}
    for powered, lamp in [('false', 'cyan_concrete'), ('true', 'redstone_block')]:
        model = key + ('_alarm' if powered == 'true' else '')
        write(ASSETS / f'models/block/{model}.json', {
            'parent': f'{MOD}:block/body_{group}',
            'textures': {'dial': f'{MOD}:block/{key}', 'lamp': 'minecraft:block/' + lamp}})
        for face, x, y in [('north', 0, 0), ('east', 0, 90), ('south', 0, 180),
                           ('west', 0, 270), ('up', 270, 0), ('down', 90, 0)]:
            variants[f'facing={face},powered={powered}'] = {'model': f'{MOD}:block/{model}', 'x': x, 'y': y}
    write(ASSETS / f'blockstates/{key}.json', {'variants': variants})
    write(ASSETS / f'models/item/{key}.json', {'parent': f'{MOD}:block/{key}',
          'display': {'gui': {'rotation': [18, 205, 0], 'scale': [0.82]*3}}})
    recipes(key, idx)
write(ASSETS / 'lang/en_us.json', language)
