"""The light of each skin as shader packs want it. Many packs replace the surface with what the glowing layer draws instead of adding it,
so everything that does not shine has to be a hole there, or the whole body turns black. The *_glow.png stay as they are for the plain game."""
from pathlib import Path
import numpy as np
from PIL import Image
D = Path(__file__).parents[1] / 'src/main/resources/assets/zenith/textures/entity'
CUT = 72
for f in sorted(D.glob('*_glow.png')) + [D / 'dragon_veins.png']:
    a = np.array(Image.open(f).convert('RGBA')); on = a[..., :3].max(2) >= CUT
    a[~on] = 0; a[on, 3] = 255
    Image.fromarray(a).save(D / (f.stem.removesuffix('_glow') + '_lit.png'), optimize=True)
