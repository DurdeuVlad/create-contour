#!/usr/bin/env python3
"""Generate the mod logo: a Contour ring, half oak and half copper.

The two source pictures in tools/logo/ are captures of the
create_contour:contour_torus block in the running game, once painted with
oak planks and once with copper, from the same camera and cut out against
a black and a white wall. This script joins them along a line, brightens
them, and puts them with a white outline on a blue blueprint disc.

The disc is drawn here from scratch. No pixels are copied from Create's
logo or from any other mod. Needs numpy and Pillow. Run from the
repository root:

  python3 tools/gen_logo.py
"""
import math

import numpy as np
from PIL import Image

SOURCE = "tools/logo/ring_%s.png"
OUTPUT = "src/main/resources/logo.png"

SIZE = 512  # edge of the finished logo in pixels
SS = 4      # supersampling
N = SIZE * SS
RING = 17       # width of the white ring around the disc
OUTLINE = 11    # width of the white outline around the subject
SUBJECT = 400   # longest side of the subject
SEAM_TILT = 18  # degrees
SEAM = 7        # half width of the seam in source pixels


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (0, 2, 4)], np.float32)


def grow(mask, radius):
    """Dilate a boolean mask with a disc."""
    height, width = mask.shape
    padded = np.pad(mask, radius)
    sums = np.pad(np.cumsum(padded, axis=1, dtype=np.int32), ((0, 0), (1, 0)))
    out = np.zeros_like(mask)
    for dy in range(-radius, radius + 1):
        half = int(math.sqrt(radius * radius - dy * dy))
        rows = sums[radius + dy:radius + dy + height]
        left = radius - half
        out |= (rows[:, left + 2 * half + 1:left + 2 * half + 1 + width]
                - rows[:, left:left + width]) > 0
    return out


def close_gap(image):
    """Fill the sliver of background seen through the hole of the ring."""
    pixels = np.array(image)
    alpha = pixels[..., 3]
    for x in range(pixels.shape[1]):
        solid = np.nonzero(alpha[:, x] > 250)[0]
        if len(solid) == 0:
            continue
        for y in range(solid[0], solid[-1] + 1):
            if alpha[y, x] <= 250:
                pixels[y, x] = pixels[y - 1, x]
    return pixels


def join(left, right):
    ys, xs = np.nonzero(np.maximum(left[..., 3], right[..., 3]) > 128)
    cx, cy = (xs.min() + xs.max()) / 2, (ys.min() + ys.max()) / 2
    yy, xx = np.mgrid[0:left.shape[0], 0:left.shape[1]]
    tilt = math.radians(SEAM_TILT)
    side = (xx - cx) * math.cos(tilt) + (yy - cy) * math.sin(tilt)
    out = np.where((side < 0)[..., None], left, right)
    seam = (np.abs(side) < SEAM) & (out[..., 3] > 128)
    out[seam, :3] = np.where((side[seam] < 0)[:, None],
                             (255, 214, 110), (222, 150, 52))
    return out


def brighten(pixels, gain=1.4, saturation=1.2, gamma=0.85):
    colour = pixels[..., :3].astype(np.float32) / 255
    grey = colour.mean(2, keepdims=True)
    colour = np.clip(grey + (colour - grey) * saturation, 0, 1) ** gamma * gain
    colour = np.where(colour > 0.8,
                      0.8 + 0.2 * np.tanh((colour - 0.8) / 0.2), colour)
    return Image.fromarray(np.dstack(
        [np.clip(colour * 255, 0, 255), pixels[..., 3]]).astype(np.uint8))


def blueprint():
    """The blue disc with its grid, and each pixel's distance to the centre."""
    yy, xx = np.mgrid[0:N, 0:N].astype(np.float32)
    radius = np.hypot(xx - N / 2, yy - N / 2) / SS
    shade = np.clip((radius / (SIZE / 2 - 2) - 0.30) / 0.68, 0, 1) ** 1.5
    lines = np.zeros((N, N), np.float32)

    def line(centre, width, strength, vertical):
        span = slice(int((centre - width / 2) * SS), int((centre + width / 2) * SS))
        part = lines[:, span] if vertical else lines[span, :]
        np.maximum(part, strength, out=part)

    for x, width, strength in ((40, 11, .3), (268, 11, .3), (392, 11, .3), (146, 24, .85)):
        line(x, width, strength, True)
    for y, width, strength in ((32, 11, .3), (270, 11, .3), (384, 11, .3), (142, 24, .85)):
        line(y, width, strength, False)
    shade, lines = shade[..., None], lines[..., None]
    base = rgb("4F97D3") * (1 - shade) + rgb("2F669A") * shade
    grid = rgb("7CC4F2") * (1 - shade) + rgb("4F93C6") * shade
    return (base + (grid - base) * lines).astype(np.uint8), radius


def main():
    halves = [close_gap(Image.open(SOURCE % name)) for name in ("oak", "copper")]
    subject = brighten(join(*halves))
    solid = Image.fromarray(((np.array(subject)[..., 3] > 100) * 255).astype(np.uint8))
    subject = subject.crop(solid.getbbox())
    scale = SUBJECT * SS / max(subject.size)
    subject = subject.convert("RGBa").resize(
        (round(subject.width * scale), round(subject.height * scale)),
        Image.BICUBIC).convert("RGBA")
    layer = Image.new("RGBA", (N, N))
    layer.paste(subject, ((N - subject.width) // 2, (N - subject.height) // 2))

    disc, radius = blueprint()
    disc[grow(np.array(layer)[..., 3] >= 128, OUTLINE * SS)] = 255
    logo = Image.fromarray(disc).convert("RGBA")
    logo.alpha_composite(layer)
    pixels = np.array(logo)
    edge = SIZE / 2 - 2
    pixels[radius > edge - RING] = 255
    pixels[radius > edge, 3] = 0
    Image.fromarray(pixels).convert("RGBa").resize(
        (SIZE, SIZE), Image.BOX).convert("RGBA").save(OUTPUT)


if __name__ == "__main__":
    main()
