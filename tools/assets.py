"""Generate recipes and language data. Use the foundation workshop for models."""
from pathlib import Path
from mode_recipes import apply_cycles
import json
import re

ROOT = Path(__file__).resolve().parents[1]
MOD = 'machinometry_ae2'
ASSETS = ROOT / 'shared/src/main/resources/assets' / MOD
TEX = ASSETS / 'textures/block'
TEX.mkdir(parents=True, exist_ok=True)
SOURCE = ROOT / 'shared/src/main/java/com/nstut/machinometry/ae2/Meter.java'
catalog = re.findall(r'([A-Z0-9_]+)\("([^"]+)", "([^"]+)", (\d+)(?=[,)])', SOURCE.read_text())
labels = ('LINK CH CHMAX NODE AE- AE+ AE CTRL SEC P2P AP '
          'ITEM FLUID BYTE TYPE CELL STOCK IN OUT IN-F OUT-F FULL ETA '
          'CPU RAM JOB WORK DONE PLAN LEFT WARN').split()
accent = ['#7edbf2', '#ffc685', '#aa90ff', '#95e4dc', '#ff9c8e', '#99ceff']
processors = ['logic_processor', 'calculation_processor', 'engineering_processor']
parts = ['fluix_crystal', 'certus_quartz_crystal', 'formation_core', 'annihilation_core',
         'printed_silicon', 'fluix_glass_cable', 'quartz_glass', *processors]
assert len(catalog) == len(labels) == len(parts)*len(processors)+1


def write(file, obj):
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps(obj, separators=(',', ':')) + '\n')


def recipes(key, idx):
    name = MOD + ':' + key
    for version, modern in [('1.20.1', False), ('1.21.1', True)]:
        dest = ROOT / 'shared' / version / 'data' / MOD
        recipe = {'type': 'minecraft:crafting_shaped', 'category': 'redstone',
                  'pattern': ['IRI', 'CPA', 'IGI'] if key == 'cpu_alarm' else ['IGI', 'CPA', 'IRI'], 'key': {
                      'I': {'item': 'minecraft:iron_ingot'}, 'G': {'item': 'minecraft:glass_pane'},
                      'C': {'item': 'ae2:fluix_glass_cable'}, 'P': {'item': 'ae2:' + processors[min(idx // 10, 2)]},
                      'A': {'item': 'ae2:' + parts[9 if key == 'cpu_alarm' else idx % 10]}, 'R': {'item': 'minecraft:comparator'}},
                  'result': {'id' if modern else 'item': name, 'count': 1}}
        write(dest / ('recipe' if modern else 'recipes') / (key+'.json'), recipe)
        loot = {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [
            {'type': 'minecraft:item', 'name': name}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}
        write(dest / ('loot_table' if modern else 'loot_tables') / 'blocks' / (key+'.json'), loot)


language = {}
for idx, (enum, title, unit, scale) in enumerate(catalog):
    key = enum.lower()
    group = (1 if 4 <= idx < 7 else 0 if idx < 11 else 2 if idx < 17 else
             3 if idx < 21 else 4 if idx < 23 else 5)
    language[f'block.{MOD}.{key}'] = 'ME ' + title
    write(ASSETS / f'models/item/{key}.json', {'parent': f'{MOD}:block/{key}',
          'display': {'gui': {'rotation': [18, 205, 0], 'scale': [0.82]*3}}})
    recipes(key, idx)
help_text = json.loads((ROOT / 'tools/tooltips.json').read_text())
assert set(help_text) == {entry[0].lower() for entry in catalog}
for name, (mount, scope) in help_text.items():
    language[f'tooltip.{MOD}.{name}.mount'] = mount
    language[f'tooltip.{MOD}.{name}.scope'] = scope
write(ASSETS / 'lang/en_us.json', language)

# Both legacy adapters sample the attached drive directly. Modern AE2 sums
# across all active drives, so sharing those mounting hints would be misleading.
legacy_language = language.copy()
drive_scopes = {
    'item_capacity': 'Items stored and remaining space on this drive.',
    'fluid_capacity': 'Fluid stored and remaining space on this drive.',
    'storage_bytes': 'Bytes used on this drive, including type overhead.',
    'storage_types': 'Type slots used across cells in this drive.',
    'cell_occupancy': 'Occupied bays on this drive.',
    'saturation': 'Full cells against installed cells on this drive.',
    'exhaustion': 'Time to full, estimated from 10 s on this drive.',
}
for key, scope in drive_scopes.items():
    legacy_language[f'tooltip.{MOD}.{key}.mount'] = 'Attach directly to an active ME Drive.'
    legacy_language[f'tooltip.{MOD}.{key}.scope'] = scope
for key in ('stock', 'pattern'):
    legacy_language[f'tooltip.{MOD}.{key}.mount'] = 'Face a Storage Monitor set to an item.'
legacy_language[f'tooltip.{MOD}.stock.scope'] = 'Grid stock of the selected item.'
legacy_language[f'tooltip.{MOD}.pattern.scope'] = 'Grid patterns for the selected item.'
legacy_language[f'tooltip.{MOD}.cpu_alarm.scope'] = 'Idle CPUs with items left in their buffers.'
write(ROOT / 'platforms/forge-1.16.5/src/main/resources/assets' / MOD / 'lang/en_us.json', legacy_language)
legacy = ROOT / 'platforms/forge-1.12.2/src/main/resources/assets' / MOD / 'lang/en_us.lang'
legacy.write_text(''.join(f"tile.{key[6:]}.name={name}\n" for key, name in legacy_language.items() if key.startswith('block.'))
                  + ''.join(f"{key}={value}\n" for key, value in legacy_language.items() if key.startswith('tooltip.')))

apply_cycles(write=True)
