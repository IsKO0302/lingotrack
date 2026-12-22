"""Draws docs/images/visual-library-<language>.webp: the whole collection of a language on one sheet.

Needs Pillow, so run it with the Python of the studio.
Example: python tools/make-previews.py [tr ru en]
"""
import csv
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
RESOURCES = ROOT / 'src/main/resources'
COLUMNS = 12
PICTURE, GAP, CAPTION = 140, 10, 24
PAGE, CARD, TEXT = '#EEF0FA', '#FFFFFF', '#222638'
CORNER = 14
LARGEST_FONT, SMALLEST_FONT = 14, 8


def caption_font(text):
    """Long phrases get smaller letters instead of being cut."""
    for size in range(LARGEST_FONT, SMALLEST_FONT, -1):
        font = ImageFont.truetype(str(next((RESOURCES / 'ui/fonts').glob('*.ttf'))), size)
        if font.getlength(text) <= PICTURE - 8:
            return font
    return font


def card(language, row):
    side = (PICTURE, PICTURE + CAPTION)
    sheet = Image.new('RGB', side, CARD)
    picture = Image.open(RESOURCES / f"assets/images/vocabulary/{language}/{row['image']}.webp").convert('RGB')
    sheet.paste(picture.resize((PICTURE, PICTURE), Image.LANCZOS), (0, 0))
    ImageDraw.Draw(sheet).text((PICTURE / 2, PICTURE + CAPTION / 2 - 1), row['term'], TEXT, caption_font(row['term']),
                               anchor='mm')
    mask = Image.new('L', side, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, side[0] - 1, side[1] - 1), CORNER, 255)
    return sheet, mask


def draw(language):
    with (RESOURCES / f'packs/{language}.tsv').open(encoding='utf-8', newline='') as file:
        rows = list(csv.DictReader(file, delimiter='\t', quoting=csv.QUOTE_NONE))
    lines = -(-len(rows) // COLUMNS)
    step = PICTURE + GAP, PICTURE + CAPTION + GAP
    page = Image.new('RGB', (COLUMNS * step[0] + GAP, lines * step[1] + GAP), PAGE)
    for number, row in enumerate(rows):
        sheet, mask = card(language, row)
        page.paste(sheet, (GAP + number % COLUMNS * step[0], GAP + number // COLUMNS * step[1]), mask)
    target = ROOT / f'docs/images/visual-library-{language}.webp'
    page.save(target, quality=82, method=6)
    print(f'{target.name}: {len(rows)} pictures, {page.width}x{page.height}, {target.stat().st_size // 1024} KB')


for wanted in sys.argv[1:] or ['tr', 'ru', 'en']:
    draw(wanted)
