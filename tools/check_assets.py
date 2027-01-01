"""Check every variant, model, drop and recipe, including mirrored crafting collisions."""
import json
import re
from pathlib import Path
from mode_recipes import apply_cycles

root = Path(__file__).resolve().parents[1] / 'shared'
mod = 'machinometry_ae2'
assets = root / 'src/main/resources/assets' / mod
registry = root / 'src/main/java/com/nstut/machinometry/ae2/Meter.java'
ids = [x.lower() for x in re.findall(r'([A-Z0-9_]+)\("', registry.read_text())]
lang = json.loads((assets / 'lang/en_us.json').read_text())
assert len(set(ids)) == len(ids) == 31
for key in ids:
    assert 'block.' + mod + '.' + key in lang
    assert (assets / 'textures/block/workshop/violet_dial.png').is_file()
    variants = json.loads((assets / 'blockstates' / (key+'.json')).read_text())['variants']
    assert set(variants) == {f'facing={d},powered={p}' for d in 'north south east west up down'.split()
                             for p in ('true', 'false')}
    for entry in variants.values():
        path = entry['model'].split(':')[1]
        model = json.loads((assets / 'models' / (path+'.json')).read_text())
        body = json.loads((assets / 'models/block' / (key+'.json')).read_text())
        assert body['elements']
        for ref in model['textures'].values():
            assert (assets/'textures'/(ref.split(':')[1]+'.png')).is_file()
        for elem in body['elements']:
            assert all(low <= a <= b <= high for a, b, low, high in
                       zip(elem['from'], elem['to'], (1,1,2), (15,15,16)))
            for face in elem['faces'].values():
                assert face['texture'][1:] in body['textures'] | model['textures']
for version in ['1.20.1', '1.21.1']:
    data = root / version / 'data' / mod
    modern = version == '1.21.1'
    seen = set()
    for key in ids:
        recipe = json.loads((data / ('recipe' if modern else 'recipes') / (key+'.json')).read_text())
        assert recipe['result']['id' if modern else 'item'] == mod+':'+key
        shape = ((recipe['ingredients'][0]['item'],),) if 'ingredients' in recipe else tuple(tuple(recipe['key'][c]['item'] for c in row) for row in recipe['pattern'])
        assert shape not in seen
        seen.update((shape, tuple(row[::-1] for row in shape)))
        drop = json.loads((data / ('loot_table' if modern else 'loot_tables') / 'blocks' / (key+'.json')).read_text())
        assert drop['pools'][0]['entries'][0]['name'] == mod+':'+key
print('Checked 372 display states, 62 recipes and 62 drops.')

for version, count in [('1.12.2', 31), ('1.16.5', 31)]:
    source = root.parent / 'platforms' / ('forge-' + version) / 'src/main'
    legacy = source / 'java/com/nstut/machinometry/ae2/Meter.java'
    meters = re.findall(r'([A-Z0-9_]+)\("', legacy.read_text())
    keys = {name.lower() for name in meters}
    assert len(keys) == len(meters) == count and keys <= set(ids)
    old = version == '1.12.2'
    data = source / 'resources' / ('assets' if old else 'data') / mod
    assert {p.stem for p in (data / 'recipes').glob('*.json') if not p.stem.startswith('cycle_')} == keys
    seen = set()
    for key in keys:
        recipe = json.loads((data / 'recipes' / (key + '.json')).read_text())
        assert recipe['result']['item'] == mod + ':' + key
        shape = ((recipe['ingredients'][0]['item'],),) if 'ingredients' in recipe else tuple(tuple(json.dumps(recipe['key'][c], sort_keys=True) for c in row)
                      for row in recipe['pattern'])
        assert shape not in seen, (version, key)
        seen.update((shape, tuple(row[::-1] for row in shape)))
        if old:
            assert (data / 'blockstates' / (key + '.json')).exists()
            assert f'tile.{mod}.{key}.name=' in (data / 'lang/en_us.lang').read_text()
        else:
            drop = json.loads((data / 'loot_tables/blocks' / (key + '.json')).read_text())
            assert drop['pools'][0]['entries'][0]['name'] == mod + ':' + key
    print(f'Checked {count} instruments for Forge {version}.')

# Match the workshop review from front and side. The idle body must be
# distinguishable even with the dial, alarm colour and registry label hidden.
silhouettes = {}
fronts = {}
for path in sorted((assets/'blockstates').glob('*.json')):
    elements = json.loads((assets/'models/block'/path.name).read_text())['elements']
    views = tuple(frozenset((x, y) for box in elements
                            for x in range(box['from'][a], box['to'][a])
                            for y in range(box['from'][b], box['to'][b]))
                  for a, b in [(0, 1), (2, 1), (0, 2)])
    assert views not in silhouettes, (path.stem, silhouettes.get(views))
    silhouettes[views] = path.stem
    fronts[path.stem] = views[0]

# A player looking down a row of meters sees the face, not the rear hardware.
assert len(fronts['fluid_insertion'] ^ fronts['fluid_extraction']) >= 12, 'Same fluid meter profile'

titles = (root.parent/'platforms/forge-1.12.2/src/main/resources/assets'/mod/'lang/en_us.lang').read_text().splitlines()
legacy_lang = json.loads((root.parent/'platforms/forge-1.16.5/src/main/resources/assets'/mod/'lang/en_us.json').read_text())
drive_keys = {'item_capacity', 'fluid_capacity', 'storage_bytes', 'storage_types',
              'saturation', 'cell_occupancy', 'exhaustion'}
flow = (assets/'ae2guide/instruments/flow.md').read_text()
for key in ids:
    title = lang[f'block.{mod}.{key}']
    assert f'tile.{mod}.{key}.name={title}' in titles
    assert legacy_lang[f'block.{mod}.{key}'] == title
    for field in ('mount', 'scope'):
        tip = f'tooltip.{mod}.{key}.{field}'
        assert lang[tip].strip() and legacy_lang[tip].strip()
        assert f'{tip}={legacy_lang[tip]}' in titles, tip
        if key in drive_keys:
            assert 'this drive' in legacy_lang[tip].lower() or 'an active me drive' in legacy_lang[tip].lower()
            assert 'active ME Drives' in lang[f'tooltip.{mod}.{key}.mount']
    if key.endswith(('insertion', 'extraction')):
        assert title.startswith('ME Network ') and title in flow
        assert f'<Recipe id="{mod}:{key}"' in flow

apply_cycles()
