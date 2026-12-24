"""Box rigs with a baked texture atlas. The same JSON drives the renderer, the hit points and the walkable collision."""
import json, math, os, zlib
import numpy as np
from PIL import Image

NOCOL, CLIMB, GALAXY, GLOW, HIDDEN = 1, 2, 4, 8, 16
# face: (normal, u axis, v axis pointing down the texture)
FACES = [((1,0,0),(0,0,-1),(0,-1,0)), ((-1,0,0),(0,0,1),(0,-1,0)), ((0,1,0),(1,0,0),(0,0,1)),
         ((0,-1,0),(1,0,0),(0,0,-1)), ((0,0,1),(1,0,0),(0,-1,0)), ((0,0,-1),(-1,0,0),(0,-1,0))]


def hexc(h):
    h = h.lstrip('#'); return np.array([int(h[i:i+2], 16) for i in (0, 2, 4)], float) / 255

def ramp(*cols):
    return np.array([hexc(c) for c in cols])

def pick(r, t):
    """Quantised ramp lookup, which keeps the pixel-art look of a short palette."""
    n = len(r) - 1
    i = np.clip(np.round(t * n), 0, n).astype(int)
    return r[i]

def vnoise(rng, h, w, cell):
    gh, gw = int(h / cell) + 3, int(w / cell) + 3
    g = rng.random((gh, gw)); y = np.arange(h) / cell; x = np.arange(w) / cell
    yi, xi = y.astype(int), x.astype(int); fy, fx = (y - yi)[:, None], (x - xi)[None]
    fy, fx = fy*fy*(3-2*fy), fx*fx*(3-2*fx)
    a, b = g[yi][:, xi], g[yi][:, xi+1]; c, d = g[yi+1][:, xi], g[yi+1][:, xi+1]
    return (a*(1-fx)+b*fx)*(1-fy)+(c*(1-fx)+d*fx)*fy

def fbm(rng, h, w, cell, oct=3):
    t, amp, s = np.zeros((h, w)), 1, 0
    for _ in range(oct):
        t += vnoise(rng, h, w, max(cell, 1)) * amp; s += amp; amp *= .55; cell /= 2
    return t / s

def edges(h, w):
    y, x = np.mgrid[0:h, 0:w]
    return y, h-1-y, x, w-1-x          # distance to top, bottom, left, right

# ---------- painters: f(rng, h, w, face, box) -> (rgb, emissive rgb) ----------
def base(rng, h, w, r, contrast=.45, cell=5, mid=.45, grad=.18, bevel=.22):
    n = fbm(rng, h, w, cell); g = rng.random((h, w))
    t = mid + (n - .5) * contrast * 2 + (g - .5) * .12
    top, bot, le, ri = edges(h, w)
    if h > 3: t += grad * (.5 - top / max(h-1, 1))
    if min(h, w) >= 4:
        t = t + (top == 0) * bevel + (le == 0) * bevel * .6 - (bot == 0) * bevel - (ri == 0) * bevel * .6
    return t

def metal(r, trim=None, rivets=False, groove=0, mid=.42, glow=None, tw=1):
    def f(rng, h, w, face, box):
        t = base(rng, h, w, r, .22, 6, mid)
        # long scratches
        for _ in range(int(h*w/260)+1):
            y, x, L = rng.integers(h), rng.integers(w), rng.integers(2, 7)
            for k in range(L):
                if y+k < h and x+k//2 < w: t[y+k, x+k//2] += .22
        top, bot, le, ri = edges(h, w); d = np.minimum(np.minimum(top, bot), np.minimum(le, ri))
        if groove and min(h, w) > groove*2+3:
            t[(d == groove)] -= .3; t[(d == groove+1)] += .1
        c = pick(r, t); e = np.zeros_like(c)
        if trim is not None and min(h, w) >= 2*tw+3:
            m = d < tw
            tt = .55 + (rng.random((h, w))-.5)*.35 + (top == 0)*.3 - (bot == 0)*.3
            c[m] = pick(trim, tt)[m]
        if rivets and min(h, w) >= 9:
            for y in (tw+1, h-2-tw):
                for x in range(tw+1, w-1-tw, 6):
                    c[y, x] = r[-1]
                    if y+1 < h: c[y+1, x] = r[0]
        if glow is not None and min(h, w) >= 10:
            g = glyph(rng, h, w, .55); g &= d > tw+1
            e[g] = glow; c[g] = glow*.8+.2
        return c, e
    return f

def glyph(rng, h, w, density=.5):
    """Vertical columns of angular runes."""
    m = np.zeros((h, w), bool); s = 5
    for cx in range(w//2 % (s+3), w-s, s+3):
        for cy in range(2, h-s-1, s+2):
            if rng.random() > density: continue
            k = rng.integers(5); x = cx+s//2
            m[cy:cy+s, x] = True
            if k in (0, 3): m[cy, cx:cx+s] = True
            if k in (1, 3): m[cy+s-1, cx:cx+s] = True
            if k == 2: m[cy+2, cx:cx+s] = True
            if k == 4: m[cy:cy+3, cx] = True; m[cy+2, cx:cx+s] = True
    return m

def cloth(r, trim=None, folds=5, stars=None, hem=2):
    def f(rng, h, w, face, box):
        t = base(rng, h, w, r, .2, 4, .4, .1, .08)
        x = np.arange(w)[None]; t = t + np.sin(x*2*math.pi/folds + rng.random()*6)*.17
        c = pick(r, t); e = np.zeros_like(c)
        top, bot, le, ri = edges(h, w)
        if trim is not None:
            m = (bot < hem) | (le < 1) | (ri < 1); c[m] = pick(trim, .5+(rng.random((h, w))-.5)*.5)[m]
        if stars is not None:
            s = rng.random((h, w)) > .985; e[s] = stars; c[s] = stars
        return c, e
    return f

def stone(r, moss=None, cracks=1., crackglow=None, brick=0, mossy=.5):
    def f(rng, h, w, face, box):
        t = base(rng, h, w, r, .5, 9, .46, .1, .16)
        if brick:
            y, x = np.mgrid[0:h, 0:w]; row = y//brick; bx = (x+(row % 2)*brick) % (brick*2)
            t += (rng.random((h//brick+2, w//brick+4))[row, (x+(row % 2)*brick)//(brick*2)]-.5)*.3
            t[(y % brick == 0) | (bx == 0)] -= .38; t[(y % brick == 1)] += .12
        else:
            # large slabs: stepped terraces
            q = fbm(rng, h, w, 14, 2); lev = np.floor(q*7)
            t += (lev % 2 - .5)*.1
            ed = np.zeros((h, w), bool); ed[1:] |= lev[1:] != lev[:-1]; ed[:, 1:] |= lev[:, 1:] != lev[:, :-1]
            t[ed] -= .2
        c0 = np.zeros((h, w), bool)
        for _ in range(int(cracks*h*w/900)+(1 if cracks and h*w > 200 else 0)):
            y, x = rng.integers(h), rng.integers(w); a = rng.random()*6.28
            for _ in range(int(rng.integers(8, 34))):
                a += (rng.random()-.5)*1.1; y += math.sin(a); x += math.cos(a)
                if 0 <= int(y) < h and 0 <= int(x) < w: c0[int(y), int(x)] = True
        t[c0] -= .42; sh = np.roll(c0, 1, 0) & ~c0; t[sh] += .16
        c = pick(r, t); e = np.zeros_like(c)
        if crackglow is not None:
            e[c0] = crackglow; c[c0] = crackglow
        if moss is not None:
            top, bot, le, ri = edges(h, w); n = fbm(rng, h, w, 5)
            if face == 2: m = n > (1-mossy*1.15)*.75
            elif face == 3: m = n > 2
            else: m = top < (n*16*mossy+rng.random((1, w))*4*mossy-1)
            mt = .5+(rng.random((h, w))-.5)*.8+(n-.5)
            c[m] = pick(moss, mt)[m]; e[m] = 0
            under = np.roll(m, 1, 0) & ~m; c[under] *= .6
        return c, e
    return f

def fur(r, tip=None):
    def f(rng, h, w, face, box):
        t = .35+(fbm(rng, h, w, 4)-.5)*.5
        for x in range(w):
            y = -rng.integers(7)
            while y < h:
                L = int(rng.integers(5, 11))
                for k in range(L):
                    if 0 <= y+k < h: t[y+k, x] += (k/L)*.5-.16
                y += L
        c = pick(r, t); e = np.zeros_like(c)
        return c, e
    return f

def glowm(col, core=None, noise=.35):
    col = hexc(col); core = hexc(core) if core else np.minimum(col*1.0+.35, 1)
    def f(rng, h, w, face, box):
        n = fbm(rng, h, w, 4); d = np.minimum(*[np.minimum(a, b) for a, b in [edges(h, w)[:2], edges(h, w)[2:]]])
        k = np.clip(d/max(min(h, w)/2-.5, 1), 0, 1); k = np.round((k*.7+n*noise)*4)/4
        c = col*(1-k[..., None])+core*k[..., None]
        return c, c*(.72+.28*k[..., None])
    return f

def feather(r, tip=None, g=.55):
    tipc = hexc(tip) if tip else None
    def f(rng, h, w, face, box):
        t = base(rng, h, w, r, .15, 4, .62, -.25, .1)
        y, x = np.mgrid[0:h, 0:w]; long_v = h >= w
        a = (y if long_v else x); b = (x if long_v else y); W = (w if long_v else h)
        t -= ((a+np.abs(b-W//2)) % 4 == 0)*.16
        t[b == W//2] += .25
        c = pick(r, t); e = np.zeros_like(c)
        if tipc is not None:
            L = max(h, w)
            k = np.clip((a/L-.62)/.38, 0, 1) if long_v else np.clip((np.abs(a/L-.5)*2-.6)/.4, 0, 1)
            k = np.round(k*5)/5; k = k[..., None]
            c = c*(1-k)+tipc*k; e = tipc*k*g
        return c, e
    return f


class Rig:
    def __init__(s, name, density, scale=1.0):
        s.name, s.d, s.k = name, density, scale
        s.bones, s.idx, s.boxes, s.anims = [], {}, [], {}

    def bone(s, n, parent, piv, rot=None):
        s.idx[n] = len(s.bones)
        s.bones.append(dict(n=n, p=-1 if parent is None else s.idx[parent], piv=[v*s.k for v in piv], r=rot or [0, 0, 0]))
        return n

    def box(s, bone, a, b, style, rot=None, flags=0, skip=()):
        a, b = np.minimum(a, b)*s.k, np.maximum(a, b)*s.k
        c, h = (a+b)/2, (b-a)/2
        s.boxes.append(dict(b=s.idx[bone], c=c, h=h, r=rot, st=style, f=flags, skip=skip))

    def cbox(s, bone, c, size, style, rot=None, flags=0, skip=()):
        c, h = np.array(c, float), np.array(size, float)/2
        s.box(bone, c-h, c+h, style, rot, flags, skip)

    def mirror(s, since):
        """Copies every _r bone and box to the _l side."""
        for n, bn in list(s.idx.items()):
            if n.endswith('_r') and n[:-2]+'_l' not in s.idx:
                b = s.bones[bn]; pn = s.bones[b['p']]['n']; pn = pn[:-2]+'_l' if pn.endswith('_r') else pn
                p = b['piv']; r = b['r']
                s.idx[n[:-2]+'_l'] = len(s.bones)
                s.bones.append(dict(n=n[:-2]+'_l', p=s.idx[pn], piv=[-p[0], p[1], p[2]], r=[r[0], -r[1], -r[2]]))
        for q in list(s.boxes[since:]):
            n = s.bones[q['b']]['n']
            if not n.endswith('_r'): continue
            r = q['r']; c = q['c']
            s.boxes.append(dict(q, b=s.idx[n[:-2]+'_l'], c=np.array([-c[0], c[1], c[2]]), r=[r[0], -r[1], -r[2]] if r else None))

    def bake(s, out_res, out_dir_tex, width=1024, seed=7):
        faces = []
        for bi, q in enumerate(s.boxes):
            for fi, (n, u, v) in enumerate(FACES):
                w = max(1, round(2*float(np.abs(np.dot(u, q['h'])))*s.d)); h = max(1, round(2*float(np.abs(np.dot(v, q['h'])))*s.d))
                faces.append((h, w, bi, fi))
        faces.sort(key=lambda t: (-t[0], -t[1]))
        x = y = rowh = 0; pos = {}
        for h, w, bi, fi in faces:
            if x+w+2 > width: x = 0; y += rowh; rowh = 0
            pos[bi, fi] = (x+1, y+1, w, h); x += w+2; rowh = max(rowh, h+2)
        H = 64
        while H < y+rowh: H *= 2
        col, em = np.zeros((H, width, 3)), np.zeros((H, width, 3))
        for (bi, fi), (px, py, w, h) in pos.items():
            q = s.boxes[bi]; rng = np.random.default_rng(zlib.crc32(f'{seed},{bi},{fi}'.encode()))
            st = q['st']; st = st[fi] if isinstance(st, dict) and fi in st else st['*'] if isinstance(st, dict) else st
            c, e = st(rng, h, w, fi, q); c, e = np.clip(c, 0, 1), np.clip(e, 0, 1)
            for A, B in ((col, c), (em, e)):
                A[py:py+h, px:px+w] = B
                A[py-1, px:px+w] = B[0]; A[py+h, px:px+w] = B[-1]; A[py-1:py+h+1, px-1] = A[py-1:py+h+1, px]; A[py-1:py+h+1, px+w] = A[py-1:py+h+1, px+w-1]
        def save(a, p):
            im = np.concatenate([a, np.ones(a.shape[:2]+(1,))], 2); Image.fromarray((im*255+.5).astype(np.uint8)).save(p, optimize=True)
        os.makedirs(out_dir_tex, exist_ok=True); os.makedirs(out_res, exist_ok=True)
        save(col, f'{out_dir_tex}/{s.name}.png'); save(em, f'{out_dir_tex}/{s.name}_glow.png')
        R = lambda v: [round(float(t), 4) for t in v]
        boxes = []
        for bi, q in enumerate(s.boxes):
            uv = []
            for fi in range(6):
                px, py, w, h = pos[bi, fi]; uv.append(R([px/width, py/H, (px+w)/width, (py+h)/H]) if fi not in q['skip'] else None)
            uv = [[round(t, 6) for t in a] if a else None for a in uv]
            piv = np.array(s.bones[q['b']]['piv'])
            d = dict(b=q['b'], c=R(q['c']-piv), h=R(q['h']), uv=uv)
            if q['r']: d['r'] = R(q['r'])
            if q['f']: d['f'] = q['f']
            boxes.append(d)
        data = dict(name=s.name, **({'mat': s.mat} if getattr(s, 'mat', None) else {}), bones=[dict(n=b['n'], p=b['p'], piv=R(b['piv']), **({'r': R(b['r'])} if any(b['r']) else {})) for b in s.bones],
                    boxes=boxes, anims=s.anims)
        json.dump(data, open(f'{out_res}/{s.name}.json', 'w'), separators=(',', ':'))
        print(s.name, 'bones', len(s.bones), 'boxes', len(boxes), 'atlas', width, H, 'anims', len(s.anims))
        return data

    # ---------- animation ----------
    def anim(s, name, length, loop=False, **tracks):
        """tracks: bone=[(t, (rx,ry,rz)[, ease]), ...]; bone__p for position. A key may be '@' joined bones by __and__."""
        tr = {}
        for k, keys in tracks.items():
            kind = 'r'
            if k.endswith('__p'): k, kind = k[:-3], 'p'
            if k.endswith('__s'): k, kind = k[:-3], 's'
            for bn in k.split('__and__'):
                assert bn in s.idx, (name, bn)
                sc = s.k if kind == 'p' else 1
                tr.setdefault(bn, {})[kind] = [[round(key[0], 2), *[round(v*sc, 2 if kind == 'r' else 3) for v in key[1]], (key[2] if len(key) > 2 else 1)] for key in keys]
        s.anims[name] = dict(len=length, loop=loop, t=tr)


# ---------- evaluation (mirrors dev.toin.zenith.rig in Java) ----------
def ease(e, t):
    if e == 0: return t
    if e == 1: return t*t*(3-2*t)
    if e == 2: return t*t*t
    if e == 3: return 1-(1-t)**3
    if e == 4: u = t-1; return 1+2.2*u**3+1.2*u*u
    return 0 if t < 1 else 1

def sample(keys, t):
    if t <= keys[0][0]: return np.array(keys[0][1:4], float)
    for a, b in zip(keys, keys[1:]):
        if t <= b[0]:
            k = ease(b[4], (t-a[0])/max(b[0]-a[0], 1e-6)); return np.array(a[1:4])*(1-k)+np.array(b[1:4])*k
    return np.array(keys[-1][1:4], float)

def rot(r):
    x, y, z = np.radians(r); cx, sx, cy, sy, cz, sz = np.cos(x), np.sin(x), np.cos(y), np.sin(y), np.cos(z), np.sin(z)
    X = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]); Y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]); Z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Y@X@Z

def pose(data, anim, t):
    an = data['anims'].get(anim, dict(t={}, len=1, loop=False)); t = t % an['len'] if an['loop'] else min(t, an['len'])
    M = []
    for b in data['bones']:
        tr = an['t'].get(b['n'], {}); r = np.array(b.get('r', [0, 0, 0]), float); p = np.zeros(3); sc = np.ones(3)
        if 'r' in tr: r = r+sample(tr['r'], t)
        if 'p' in tr: p = sample(tr['p'], t)
        if 's' in tr: sc = sample(tr['s'], t)
        piv = np.array(b['piv']); par = np.array(data['bones'][b['p']]['piv']) if b['p'] >= 0 else np.zeros(3)
        m = np.eye(4); m[:3, :3] = rot(r)*sc; m[:3, 3] = piv-par+p
        M.append(M[b['p']]@m if b['p'] >= 0 else m)
    return M


# ---------- clip helpers shared by the later bosses ----------
class Clips:
    """Stance plus overrides. Bones missing from a frame keep the stance."""
    def __init__(s, m, stance, hip='hips'):
        s.m, s.st, s.hip = m, stance, hip

    def P(s, *base, **o):
        d = dict(s.st)
        for b in base: d.update(b)
        d.update(o); return d

    def seq(s, name, L, frames, loop=False, pos=None, extra=None):
        bones = {b for _, p, *_ in frames for b in p} | set(s.st); tr = {}
        for b in sorted(bones): tr[b] = [(f[0], f[1].get(b, s.st.get(b, (0, 0, 0))), f[2] if len(f) > 2 else 1) for f in frames]
        if pos: tr[s.hip+'__p'] = pos
        tr.update(extra or {}); s.m.anim(name, L, loop, **tr)

def wave(L, n, amp, phase=0., base=(0, 0, 0), steps=8):
    """Sine track with n whole cycles over L ticks. amp and base are (x, y, z)."""
    N = max(steps, 8*n)
    return [(L*i/N, tuple(base[k]+amp[k]*math.sin(2*math.pi*n*i/N-phase) for k in range(3)), 0) for i in range(N+1)]

def chain_wave(names, L, n, amp, lag=.6, base=(0, 0, 0), grow=.25, phase=0.):
    return {b: wave(L, n, tuple(a*(1+grow*k) for a in amp), phase+lag*k, base if k == 0 else tuple(v*.45 for v in base)) for k, b in enumerate(names)}

def scales(r, size=5, tip=None, glow=None, glowp=.0):
    """Overlapping fish scales with a light rim."""
    tipc = hexc(tip) if tip else None
    def f(rng, h, w, face, box):
        y, x = np.mgrid[0:h, 0:w]; row = y//size; xx = (x+(row % 2)*(size//2)) % size; yy = y % size
        d = np.hypot((xx-size/2+.5)/(size/2), (yy)/(size))
        t = .62-.38*(yy/size)+(fbm(rng, h, w, 9)-.5)*.5+(rng.random((h, w))-.5)*.08; t[d > 1] -= .25; t[(yy == size-1)] += .22
        c = pick(r, t); e = np.zeros_like(c)
        if tipc is not None: m = (yy == size-1) & (rng.random((h, w)) > .35); c[m] = tipc
        if glow is not None:
            cell = rng.random((h//size+2, w//size+3))[row, (x+(row % 2)*(size//2))//size] < glowp; q = cell & (d < .62); e[q] = glow; c[q] = glow
        return c, e
    return f

def bark(r, moss=None, glow=None):
    def f(rng, h, w, face, box):
        x = np.arange(w)[None]; n = fbm(rng, h, w, 7)
        t = .45+(n-.5)*.6+np.sin(x*1.35+n*7)*.2+(rng.random((h, w))-.5)*.12; c = pick(r, t); e = np.zeros_like(c)
        if glow is not None: m = np.abs(np.sin(x*.55+n*8)) < .07; e[m] = glow; c[m] = glow
        if moss is not None: m = fbm(rng, h, w, 6) > .62; c[m] = pick(moss, n)[m]; e[m] = 0
        return c, e
    return f

def bone_tex(r):
    def f(rng, h, w, face, box):
        t = base(rng, h, w, r, .28, 6, .6, .12, .16)
        for _ in range(int(h*w/300)+1):
            y, x = rng.integers(h), rng.integers(w)
            for k in range(rng.integers(2, 7)):
                if y+k < h and 0 <= x < w: t[y+k, x] -= .3; x += rng.integers(-1, 2)
        c = pick(r, t); return c, np.zeros_like(c)
    return f

def wood(r, plank=6, trim=None):
    def f(rng, h, w, face, box):
        y, x = np.mgrid[0:h, 0:w]; lv = w >= h; a, b = (y, x) if lv else (x, y)
        t = .48+(fbm(rng, h, w, 5)-.5)*.4+np.sin(a*2.1+np.sin(b*.22)*1.6)*.1+(rng.random((h, w))-.5)*.1
        t += (rng.random(200)[a//plank]-.5)*.22; t[a % plank == 0] -= .34; seam = (b+(a//plank)*17) % 41 == 0; t[seam] -= .3
        c = pick(r, t); e = np.zeros_like(c)
        if trim is not None: tb, bt, le, ri = edges(h, w); m = np.minimum(np.minimum(tb, bt), np.minimum(le, ri)) < 1; c[m] = pick(trim, t+.1)[m]
        return c, e
    return f

def petal(r, vein=None, tip=None, glow=0.):
    """v runs from the tip (top) to the base."""
    vc = hexc(vein) if vein else None; tp = hexc(tip) if tip else None
    def f(rng, h, w, face, box):
        y, x = np.mgrid[0:h, 0:w]; k = y/max(h-1, 1); q = np.abs(x-(w-1)/2)/max(w/2, 1)
        t = .72-.45*k+(fbm(rng, h, w, 6)-.5)*.35-(q > .86)*.14; c = pick(r, t); e = np.zeros_like(c)
        if tp is not None: a = np.round(np.clip((.42-k)/.42, 0, 1)*5)/5; c = c*(1-a[..., None])+tp*a[..., None]; e = tp*a[..., None]*glow
        if vc is not None: m = (np.abs(x-(w-1)/2) < .8) | (np.abs(((x-(w-1)/2)*np.sign(x-(w-1)/2)*.9+y) % 9-4) < .5) & (rng.random((h, w)) > .25); c[m] = c[m]*.45+vc*.55; e[m] = vc*glow*1.2
        return c, e
    return f
