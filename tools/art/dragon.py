"""Cracks of violet light over the dragon that serves the goddess. The game's own texture stays untouched: this is only added light."""
import sys
from pathlib import Path
import numpy as np
from PIL import Image

rng = np.random.default_rng(11)
N = 256
y, x = np.mgrid[0:N, 0:N] + .5
pts = rng.uniform(-8, N + 8, (420, 2))
d = np.sqrt((x[..., None] - pts[:, 0]) ** 2 + (y[..., None] - pts[:, 1]) ** 2)
two = np.partition(d, 1, axis=-1)[..., :2]
edge = two[..., 1] - two[..., 0]
near = np.argmin(d, axis=-1)
low = np.array(Image.fromarray((rng.random((10, 10)) * 255).astype('u1')).resize((N, N), Image.BICUBIC)) / 255.
heat = np.clip((low - .34) * 2.4, 0, 1)
line = np.where(edge < 1.0, 1.0, np.where(edge < 2.4, .42, 0)) * (.25 + .75 * heat)
cell = (rng.random(len(pts))[near] > .93) * .28 * heat
v = np.clip(line + cell, 0, 1)
v = np.round(v * 7) / 7
c = np.array([150, 60, 255])[None, None] * v[..., None] + np.array([105, 160, 0])[None, None] * (np.clip(v - .72, 0, 1) / .28)[..., None]
a = np.dstack([np.clip(c, 0, 255), np.full((N, N), 255)]).astype('u1')
Image.fromarray(a).save(Path(__file__).parents[2] / 'src/main/resources/assets/zenith/textures/entity/dragon_veins.png')
