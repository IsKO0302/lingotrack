"""Draws the illustrations of tools/image-library.tsv on this computer with FLUX.2 [klein] 4B (Apache 2.0).

No internet, no account and no payment: the model lies in the studio folder.
Results are drafts in <studio>/raw/<key>-<seed>.png. tools/publish-images.py puts the chosen ones into the project.
A draft that already exists is not drawn again, so a stopped run continues where it ended.

Examples: python tools/generate-images.py vocabulary/apple vocabulary/book --seeds 1 2
          python tools/generate-images.py vocabulary/tr/ --seeds 51          (every scene of the Turkish collection)
"""
import argparse
import csv
import gc
import hashlib
import subprocess
import time
from pathlib import Path

import torch
from diffusers import Flux2KleinPipeline
from diffusers.hooks import apply_group_offloading
from PIL import Image

LIBRARY = Path(__file__).with_name('image-library.tsv')
STEPS = 4
WARM, TOO_HOT = 72, 90  # degrees Celsius
GPU, CPU = torch.device('cuda'), torch.device('cpu')

STYLE = (
    'Premium soft 3D editorial illustration, smooth matte clay render with rounded geometry and gentle gradients. '
    'Bright high-key studio scene on one seamless empty background, almost white with a faint cool tint, hex #F5F7FD, '
    'neutral white light. Every object keeps its own natural clean color. '
    'Where blue is named it is periwinkle blue hex #5574E8, violet is hex #927BE8, mint is hex #78CFB4. '
    'Diffused light from the upper left, subtle realistic soft contact shadow. '
    'Clean centered composition with generous empty space around the subject, everything fully inside the frame. '
    'Calm, refined, modern. All surfaces are plain and unmarked, without letters, numbers or logos.')

# Every scene with people says "stylized clay ...". Without this sentence some of them get blue or violet faces.
PEOPLE = 'stylized clay '
NATURAL = 'Every person has a natural human skin tone and a natural hair color; only clothes and objects are tinted.'

# Drawn larger than needed, then reduced: edges become cleaner.
DRAW_SIZES = {'1280x720': (1280, 720), '1024x768': (1152, 864), '800x600': (1152, 864),
              '800x800': (1024, 1024), '640x640': (1024, 1024)}


def read_scenes():
    with LIBRARY.open(encoding='utf-8', newline='') as file:
        return {row['key']: row for row in csv.DictReader(file, delimiter='\t') if row['scene']}


def choose(scenes, names):
    """A name is a key or the beginning of several keys, such as "vocabulary/tr/"."""
    if not names:
        return list(scenes.values())
    unknown = [name for name in names if name not in scenes and not name.endswith('/')]
    if unknown:
        raise SystemExit(f'not in the library: {unknown}')
    return [row for key, row in scenes.items() if any(key == name or name.endswith('/') and key.startswith(name)
                                                      for name in names)]


def full_prompt(row):
    natural = f' {NATURAL}' if PEOPLE in row['scene'] else ''
    return f"{row['scene']}{natural} {STYLE}"


def offload(module, **options):
    """The model is larger than the video memory, so its layers visit the video card one after another."""
    apply_group_offloading(module, onload_device=GPU, offload_device=CPU, offload_type='leaf_level', **options)


def temperature():
    report = subprocess.run(['nvidia-smi', '--query-gpu=temperature.gpu', '--format=csv,noheader,nounits'],
                            capture_output=True, text=True, check=True).stdout
    return float(report.split()[0])


def cool_down():
    """A laptop gets hot quickly: the next picture waits until the video card is cool enough."""
    if temperature() >= TOO_HOT:
        raise SystemExit('the video card is too hot, stopped')
    while temperature() > WARM:
        time.sleep(2)


def encode(model, prompts, folder):
    """Turns texts into numbers. Slow, so every result is kept in a file."""
    files = {prompt: folder / (hashlib.sha256(prompt.encode()).hexdigest()[:16] + '.pt') for prompt in prompts}
    missing = [prompt for prompt, file in files.items() if not file.exists()]
    if missing:
        folder.mkdir(parents=True, exist_ok=True)
        pipe = Flux2KleinPipeline.from_pretrained(model, transformer=None, vae=None, torch_dtype=torch.bfloat16)
        offload(pipe.text_encoder)
        for prompt in missing:
            with torch.no_grad():
                embeds, _ = pipe.encode_prompt(prompt, device=GPU)
            torch.save(embeds.cpu(), files[prompt])
        del pipe
        gc.collect()
        torch.cuda.empty_cache()
    return {prompt: torch.load(file) for prompt, file in files.items()}


def load_painter(model):
    pipe = Flux2KleinPipeline.from_pretrained(model, text_encoder=None, tokenizer=None, torch_dtype=torch.bfloat16)
    offload(pipe.transformer, use_stream=True)
    pipe.vae.to(GPU)
    pipe.set_progress_bar_config(disable=True)
    return pipe


def save(image, target):
    """The final name appears only when the file is complete: a stopped run leaves no half of a picture."""
    target.parent.mkdir(parents=True, exist_ok=True)
    unfinished = target.with_suffix('.tmp')
    image.save(unfinished, format='PNG')
    unfinished.replace(target)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('keys', nargs='*', help='all scenes when empty')
    parser.add_argument('--seeds', type=int, nargs='+', default=[1])
    parser.add_argument('--studio', type=Path, default=Path.home() / 'lingotrack-image-studio')
    parser.add_argument('--reference', type=Path, help='a finished picture whose style should be repeated')
    args = parser.parse_args()

    drafts = [(row, seed, args.studio / 'raw' / f"{row['key']}-{seed}.png")
              for row in choose(read_scenes(), args.keys) for seed in args.seeds]
    missing = [draft for draft in drafts if not draft[2].exists()]
    print(f'{len(missing)} of {len(drafts)} drafts to draw', flush=True)
    if not missing:
        return
    model = args.studio / 'models' / 'FLUX.2-klein-4B'
    reference = Image.open(args.reference).convert('RGB') if args.reference else None

    started = time.time()
    embeds = encode(model, [full_prompt(row) for row, _, _ in missing], args.studio / 'prompts')
    print(f'texts ready after {time.time() - started:.0f} s', flush=True)
    pipe = load_painter(model)
    for number, (row, seed, target) in enumerate(missing, start=1):
        width, height = DRAW_SIZES[row['size']]
        cool_down()
        begin = time.time()
        image = pipe(image=reference, prompt_embeds=embeds[full_prompt(row)].to(GPU), width=width, height=height,
                     num_inference_steps=STEPS, guidance_scale=1.0,
                     generator=torch.Generator(CPU).manual_seed(seed)).images[0]
        save(image, target)
        print(f"{number}/{len(missing)} {row['key']} seed {seed}: {time.time() - begin:.1f} s, "
              f'{temperature():.0f} °C', flush=True)
    print(f'peak video memory: {torch.cuda.max_memory_allocated() / 1e9:.1f} GB')


if __name__ == '__main__':
    main()
