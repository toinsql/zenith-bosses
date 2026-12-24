"""python3 probe.py rig clip:tick bone ... : where a bone is in model space."""
import sys, json
from rig import *
d = json.load(open(f'../../src/main/resources/assets/zenith/rig/{sys.argv[1]}.json')); a, t = sys.argv[2].split(':'); M = pose(d, a, float(t))
for i, b in enumerate(d['bones']):
    if len(sys.argv) < 4 or b['n'] in sys.argv[3:]: print(b['n'], np.round(M[i][:3, 3], 2), 'fwd', np.round(M[i][:3, 2], 2))
