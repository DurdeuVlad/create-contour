#!/usr/bin/env python3
"""Generate the mod logo: the Contour Texture Gun, loaded with copper.

tools/logo/texture_gun.png is a capture of the
create_contour:contour_texture_gun item in the running game, cut out
against a black and a white wall. This script tilts and brightens it, and
puts it with a white outline on a blue blueprint disc.

The disc is drawn here from scratch. No pixels are copied from Create's
logo or from any other mod. Needs numpy and Pillow. Run from the
repository root:

  python3 tools/gen_logo.py
"""
import math

import numpy as np
from PIL import Image

SOURCE = "tools/logo/texture_gun.png"
OUTPUT = "src/main/resources/logo.png"

SIZE = 512  # edge of the finished logo in pixels
SS = 4      # supersampling
N = SIZE * SS
RING = 17       # width of the white ring around the disc
OUTLINE = 11    # width of the white outline around the subject
SUBJECT = 415   # longest side of the tilted subject
CENTRE = (262, 258)
TILT = 20       # degrees, counterclockwise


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


def brighten(pixels, gain=1.2, saturation=1.15, gamma=0.92):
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
    subject = brighten(np.array(Image.open(SOURCE)))
    solid = Image.fromarray(((np.array(subject)[..., 3] > 100) * 255).astype(np.uint8))
    subject = subject.crop(solid.getbbox()).rotate(TILT, Image.BICUBIC, expand=True)
    scale = SUBJECT * SS / max(subject.size)
    subject = subject.convert("RGBa").resize(
        (round(subject.width * scale), round(subject.height * scale)),
        Image.BICUBIC).convert("RGBA")
    layer = Image.new("RGBA", (N, N))
    layer.paste(subject, (CENTRE[0] * SS - subject.width // 2,
                          CENTRE[1] * SS - subject.height // 2))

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
