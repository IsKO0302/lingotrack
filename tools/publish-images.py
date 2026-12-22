"""Puts chosen drafts into the project as WebP and writes the asset manifest.

An existing picture is replaced only with --replace. Needs ffmpeg.

Example: python tools/publish-images.py vocabulary/apple=2 vocabulary/tr/=51
         (key=seed of the chosen draft; a key that ends with "/" means every draft of that folder with this seed
         that is not in the project yet; without arguments only the manifest is written)
"""
import argparse
import csv
import json
import statistics
import subprocess
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
IMAGES = ROOT / 'src/main/resources/assets/images'
LIBRARY = ROOT / 'tools/image-library.tsv'
CHOICE = ROOT / 'tools/chosen-seeds.json'
BACKGROUND = (0xF5, 0xF7, 0xFD)
MAX_GAIN = 1.1
WORKERS = 4
PREFIXES = {'core': '', 'categories': 'category-', 'vocabulary': 'vocabulary-'}
COLUMNS = ['asset_id', 'filename', 'relative_key', 'source_type', 'source_url', 'author', 'license', 'dimensions',
           'file_size', 'intended_screen', 'generation_status', 'integration_status', 'description']

LOCAL = {'source_type': 'LOCAL_GENERATED',
         'source_url': 'https://huggingface.co/black-forest-labs/FLUX.2-klein-4B',
         'author': 'LingoTrack, FLUX.2 [klein] 4B on own computer',
         'license': 'Model: Apache-2.0'}


def expand(choices, library, studio):
    """{key: seed} for single pictures and for whole folders."""
    chosen = {}
    for key, seed in (choice.split('=') for choice in choices):
        if not key.endswith('/'):
            chosen[key] = int(seed)
            continue
        chosen.update({one: int(seed) for one in library if one.startswith(key)
                       and (studio / 'raw' / f'{one}-{seed}.png').exists()
                       and not (IMAGES / f'{one}.webp').exists()})
    return chosen


def background(draft):
    """Median color of the frame around the picture, measured on a small copy."""
    side = 100
    pixels = subprocess.run(['ffmpeg', '-v', 'error', '-i', str(draft), '-vf', f'scale={side}:{side}:flags=area',
                             '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-'], check=True, capture_output=True).stdout
    frame = [pixels[3 * (y * side + x):][:3] for y in range(side) for x in range(side)
             if min(x, y, side - 1 - x, side - 1 - y) < 3]
    return [statistics.median(pixel[channel] for pixel in frame) for channel in range(3)]


def publish(key, seed, size, studio, replace):
    target = IMAGES / f'{key}.webp'
    if target.exists() and not replace:
        raise SystemExit(f'{key} already exists, use --replace')
    draft = studio / 'raw' / f'{key}-{seed}.png'
    target.parent.mkdir(parents=True, exist_ok=True)
    scale = size.replace('x', ':')
    # Every draft has a slightly different white. A gentle gain gives the whole library one background.
    gains = [min(MAX_GAIN, wanted / found) for wanted, found in zip(BACKGROUND, background(draft))]
    level = 'lutrgb=' + ':'.join(f"{name}='clip(val*{gain:.4f},0,255)'" for name, gain in zip('rgb', gains))
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', str(draft), '-vf', f'{level},scale={scale}:flags=lanczos',
                    '-c:v', 'libwebp', '-quality', '88', '-preset', 'picture', '-map_metadata', '-1', str(target)],
                   check=True)


def real_size(file):
    """Decodes the whole picture, so a damaged file stops the script."""
    subprocess.run(['ffmpeg', '-v', 'error', '-xerror', '-i', str(file), '-f', 'null', '-'], check=True)
    answer = subprocess.run(['ffprobe', '-v', 'error', '-show_entries', 'stream=width,height', '-of', 'csv=p=0:s=x',
                             str(file)], check=True, capture_output=True, text=True)
    return answer.stdout.strip()


def unchanged_sizes(chosen):
    """Dimensions from the last manifest: only new pictures are decoded again, the tests of the project open all."""
    manifest = IMAGES / 'manifest.tsv'
    if not manifest.exists():
        return {}
    with manifest.open(encoding='utf-8', newline='') as file:
        rows = [row for row in csv.DictReader(file, delimiter='\t') if row['relative_key'] not in chosen]
    return {row['relative_key']: row['dimensions'] for row in rows
            if (IMAGES / f"{row['relative_key']}.webp").exists()
            and (IMAGES / f"{row['relative_key']}.webp").stat().st_size == int(row['file_size'])}


def describe(row, seeds, known_sizes):
    file = IMAGES / f"{row['key']}.webp"
    size = known_sizes.get(row['key']) or real_size(file)
    if size != row['size']:
        raise SystemExit(f"{row['key']} is {size} instead of {row['size']}")
    if row['key'] not in seeds:
        raise SystemExit(f"{row['key']} has no known origin in {CHOICE.name}")
    group, *name = row['key'].split('/')
    return {'asset_id': PREFIXES[group] + '-'.join(name), 'filename': file.name, 'relative_key': row['key'],
            **LOCAL,
            'dimensions': size, 'file_size': file.stat().st_size, 'intended_screen': row['screen'],
            'generation_status': 'READY', 'integration_status': 'ON_SCREEN',
            'description': row['description']}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('choices', nargs='*', metavar='key=seed')
    parser.add_argument('--replace', action='store_true')
    parser.add_argument('--studio', type=Path, default=Path.home() / 'lingotrack-image-studio')
    args = parser.parse_args()

    with LIBRARY.open(encoding='utf-8', newline='') as file:
        library = {row['key']: row for row in csv.DictReader(file, delimiter='\t')}
    seeds = json.loads(CHOICE.read_text('utf-8')) if CHOICE.exists() else {}
    chosen = expand(args.choices, library, args.studio)
    with ThreadPoolExecutor(WORKERS) as pool:
        list(pool.map(lambda key: publish(key, chosen[key], library[key]['size'], args.studio, args.replace), chosen))
    seeds = {**seeds, **chosen}
    CHOICE.write_text(json.dumps(dict(sorted(seeds.items())), indent=1) + '\n', 'utf-8', newline='\n')

    known_sizes = unchanged_sizes(chosen)
    ready = [row for row in library.values() if (IMAGES / f"{row['key']}.webp").exists()]
    with ThreadPoolExecutor(WORKERS) as pool:
        entries = list(pool.map(lambda row: describe(row, seeds, known_sizes), ready))
    with (IMAGES / 'manifest.tsv').open('w', encoding='utf-8', newline='') as file:
        table = csv.DictWriter(file, COLUMNS, delimiter='\t', lineterminator='\n')
        table.writeheader()
        table.writerows(entries)
    missing = [key for key in library if key not in {row['key'] for row in ready}]
    print(f'published {len(chosen)}, ready {len(ready)} of {len(library)}, missing {len(missing)}')


if __name__ == '__main__':
    main()
