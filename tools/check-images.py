"""Looks for damaged, cropped, empty and repeated pictures. Needs Pillow, so run it with the Python of the studio.

Example: python tools/check-images.py [key or folder/ ...] [--seed 51]
         (with --seed the drafts of the studio are checked instead of the published files)

What it cannot see is written on the contact sheets for a person: wrong objects and accidental letters.
"""
import argparse
import csv
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageStat

ROOT = Path(__file__).resolve().parent.parent
IMAGES = ROOT / 'src/main/resources/assets/images'
LIBRARY = ROOT / 'tools/image-library.tsv'
HASH_SIDE = 16
SMALLEST_DIFFERENCE = 24      # of 256 bits: less means nearly the same picture
DIFFERENT = 40                # brightness steps between an object and the background
MAX_ON_EDGE = 0.04            # share of the outer frame that an object may touch
MIN_OBJECT = 0.05             # share of the picture that is not background
DARKEST_BACKGROUND = 205


def visual_hash(image):
    """One bit for each pair of neighbours: is the left one brighter? Survives scaling and compression."""
    small = image.convert('L').resize((HASH_SIDE + 1, HASH_SIDE), Image.LANCZOS)
    pixels = list(small.getdata())
    bits = 0
    for y in range(HASH_SIDE):
        for x in range(HASH_SIDE):
            left = y * (HASH_SIDE + 1) + x
            bits = bits << 1 | (pixels[left] > pixels[left + 1])
    return bits


def object_mask(image, background):
    difference = ImageChops.difference(image, Image.new('RGB', image.size, background))
    strongest = ImageChops.lighter(ImageChops.lighter(*difference.split()[:2]), difference.split()[2])
    return strongest.point(lambda value: 255 if value > DIFFERENT else 0)


def share(mask):
    return ImageStat.Stat(mask).mean[0] / 255


def problems_of(image):
    small = image.resize((200, round(200 * image.height / image.width)), Image.LANCZOS)
    corner = small.crop((0, 0, 12, 12))
    background = tuple(round(value) for value in ImageStat.Stat(corner).median)
    mask = object_mask(small, background)
    found = []
    if min(background) < DARKEST_BACKGROUND:
        found.append(f'background {background}')
    if share(mask) < MIN_OBJECT:
        found.append(f'object covers only {share(mask):.0%}')
    width, height = mask.size
    edges = {'left': (0, 0, 2, height), 'right': (width - 2, 0, width, height),
             'top': (0, 0, width, 2), 'bottom': (0, height - 2, width, height)}
    for name, box in edges.items():
        touched = share(mask.crop(box))
        if touched > MAX_ON_EDGE:
            found.append(f'{name} edge touched {touched:.0%}')
    return found


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('keys', nargs='*')
    parser.add_argument('--seed', type=int)
    parser.add_argument('--studio', type=Path, default=Path.home() / 'lingotrack-image-studio')
    args = parser.parse_args()

    with LIBRARY.open(encoding='utf-8', newline='') as file:
        library = {row['key']: row for row in csv.DictReader(file, delimiter='\t')}
    chosen = [key for key in library if not args.keys
              or any(key == wanted or wanted.endswith('/') and key.startswith(wanted) for wanted in args.keys)]
    hashes, report, checked = {}, [], 0
    for key in chosen:
        file = (args.studio / 'raw' / f'{key}-{args.seed}.png') if args.seed else IMAGES / f'{key}.webp'
        if not file.exists():
            continue
        checked += 1
        try:
            image = Image.open(file).convert('RGB')
        except OSError as error:
            report.append(f'{key}: damaged, {error}')
            continue
        size = f'{image.width}x{image.height}'
        if not args.seed and size != library[key]['size']:
            report.append(f"{key}: {size} instead of {library[key]['size']}")
        report += [f'{key}: {problem}' for problem in problems_of(image)]
        own = visual_hash(image)
        report += [f'{key}: looks like {other}' for other, known in hashes.items()
                   if (own ^ known).bit_count() < SMALLEST_DIFFERENCE]
        hashes[key] = own
    print(*report, f'checked {checked} of {len(chosen)}, remarks {len(report)}', sep='\n')
    sys.exit(1 if any('damaged' in line or 'instead of' in line for line in report) else 0)


if __name__ == '__main__':
    main()
