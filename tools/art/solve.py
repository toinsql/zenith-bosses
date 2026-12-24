"""python3 solve.py rig clip:tick bone tipbone targetY : rx offsets of bone that put tipbone at a height."""
import sys, json, copy
from rig import *
d = json.load(open(f'../../src/main/resources/assets/zenith/rig/{sys.argv[1]}.json')); a, t = sys.argv[2].split(':'); t = float(t); b, tip, y = sys.argv[3], sys.argv[4], float(sys.argv[5])
ix = {q['n']: i for i, q in enumerate(d['bones'])}; tr = d['anims'][a]['t'][b]['r']; r0 = sample(tr, t); best = []
for o in range(-180, 181, 2):
    q = copy.deepcopy(d); q['anims'][a]['t'][b]['r'] = [[0, r0[0]+o, r0[1], r0[2], 0]]; p = pose(q, a, t)[ix[tip]][:3, 3]; best.append((abs(p[1]-y), o, np.round(p, 2)))
best.sort(key=lambda v: v[0]); print('now', r0, *[(round(r0[0]+o), p) for _, o, p in best[:6]], sep='\n ')
