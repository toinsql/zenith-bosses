from rig import *
ROOTS = [(14*math.cos(a), 14*math.sin(a)) for a in (math.pi/4, 3*math.pi/4, 5*math.pi/4, 7*math.pi/4)]

def build():
    m = Rig('sylvaris', 13); m.mat = 'petal'
    bk = ramp('1b120c', '2e1f13', '46311d', '61472b', '80623d', 'a28256'); moss = ramp('1d3a18', '2f5a24', '4a7f35', '6fa24c', '9dc66f'); leaf = ramp('12321a', '1d4d24', '2f6e30', '4d9142', '7fb75c', 'b5db85')
    rose = ramp('3a0620', '680b34', '9d1a4c', 'd03a68', 'ee6f8c', 'ffb0b8'); inner = ramp('7a1238', 'b72b56', 'e65c7c', 'ff98a4', 'ffd0cc'); skin = ramp('6a8a5a', '8fb07a', 'b6d19d', 'dbeac6', 'f6fbe8'); gold = ramp('6b4210', 'a8751c', 'e0ad3a', 'ffdb7a', 'fff6cc')
    pol = hexc('ffd860'); lum = hexc('b8ff7a')
    W = bark(bk, moss); WG = bark(bk, moss, lum); WD = bark(ramp('120b08', '20140d', '332115', '4a3220')); P1 = petal(rose, 'ff9fb0', 'ffc2c8', .10); P2 = petal(inner, 'fff0c8', 'fff2d8', .22); LF = petal(leaf, 'c8f09a', None, .1); SK = metal(skin, None, mid=.62)
    TH = bone_tex(ramp('3a2418', '5e3b26', '8a5c3a', 'b98a5a', 'e4c08c')); HEART = glowm('ff5f7a', 'fff3d0', .35); POL = glowm('ffc93a', 'fffbe0', .3); EYE = glowm('fff3a0', 'ffffff', .1)
    B, X, C = m.bone, m.box, m.cbox
    B('root', None, (0, 0, 0)); B('stem0', 'root', (0, 0, 0)); B('stem1', 'stem0', (0, 2.6, 0)); B('stem2', 'stem1', (0, 5.0, 0)); B('cup', 'stem2', (0, 7.2, 0))
    # rooted base
    for i in range(9):
        a = i/9*2*math.pi; r = 1.7; C('stem0', (r*math.cos(a), .7, r*math.sin(a)), (1.2, 1.6+.5*(i % 3), 2.2), W, (0, -math.degrees(a)+90, 0)); C('stem0', (3.0*math.cos(a), .3, 3.0*math.sin(a)), (1.0, .8, 2.6), WG if i % 2 else W, (12, -math.degrees(a)+90, 0)); C('stem0', (4.5*math.cos(a), .05, 4.5*math.sin(a)), (.6, .5, 2.2), W, (8, -math.degrees(a)+90, 0))
    for k, (b, y, h, r) in enumerate((('stem0', .8, 2.2, 1.35), ('stem1', 2.6, 2.6, 1.05), ('stem2', 5.0, 2.4, .9))):
        C(b, (0, y+h/2, 0), (r*2, h+.2, r*2), W); C(b, (0, y+h/2, 0), (r*2.1, h, r*2.1), WG, (0, 45, 0))
        for i in range(4): a = i/4*2*math.pi+k*.5; C(b, ((r+.35)*math.cos(a), y+h*.6, (r+.35)*math.sin(a)), (.26, .26, 1.0), TH, (-30, -math.degrees(a)+90, 0), NOCOL)
    for i in range(6):  # broad leaves
        a = i/6*2*math.pi+.3; b = f'leaf{i}'; B(b, 'stem1' if i % 2 else 'stem2', (.9*math.cos(a), 3.2+(1.9 if i % 2 == 0 else 0), .9*math.sin(a)), (0, -math.degrees(a)+90, 0)); p = m.bones[m.idx[b]]['piv']
        C(b, (p[0], p[1], p[2]+1.5), (1.3, .1, 3.0), LF, None, NOCOL); C(b, (p[0], p[1]-.05, p[2]+3.4), (.8, .1, 1.3), LF, (14, 0, 0), NOCOL)
    X('cup', (-1.5, 6.9, -1.5), (1.5, 7.6, 1.5), W); C('cup', (0, 7.3, 0), (3.1, .7, 3.1), WG, (0, 45, 0)); C('cup', (0, 7.75, 0), (2.2, .4, 2.2), glowm('ffb13a', 'fff0b0', .5), (0, 22, 0), NOCOL)
    # petals: three rings, each petal has two joints. Closed they stand up, open they fall outwards.
    for ring, (cnt, r, w, h, st, off) in enumerate(((5, .95, 2.0, 3.0, P2, .3), (6, 1.35, 2.5, 3.7, P1, 0), (7, 1.65, 2.7, 4.3, P1, .22))):
        for i in range(cnt):
            a = i/cnt*2*math.pi+off; q = f'pa{ring}{i}'; q2 = f'pb{ring}{i}'; x, z = r*math.cos(a), r*math.sin(a)
            B(q, 'cup', (x, 7.5, z), (0, -math.degrees(a)+90, 0)); C(q, (x, 7.5+h*.28, z), (w*.82, h*.58, .16), st, None, NOCOL)
            B(q2, q, (x, 7.5+h*.54, z)); C(q2, (x, 7.5+h*.78, z), (w, h*.5, .14), st, None, NOCOL); C(q2, (x, 7.5+h*1.06, z+.02), (w*.62, h*.16, .12), st, None, NOCOL)
    # the dryad inside
    B('body', 'cup', (0, 7.8, 0)); B('chest', 'body', (0, 9.2, 0)); B('head', 'chest', (0, 10.75, .05)); B('heart', 'chest', (0, 9.9, .3))
    X('body', (-.42, 7.7, -.3), (.42, 9.3, .3), W); X('body', (-.5, 7.7, -.4), (.5, 8.2, .4), LF); X('chest', (-.58, 9.1, -.34), (.58, 10.5, .32), SK); X('chest', (-.66, 9.95, -.42), (.66, 10.62, .3), W)
    C('heart', (0, 9.85, .42), (.62, .62, .4), HEART, (0, 0, 45), NOCOL)
    for i in range(5): a = i/5*2*math.pi; C('chest', (.55*math.cos(a), 9.85+.55*math.sin(a), .4), (.2, .5, .16), P2, (0, 0, math.degrees(a)-90), NOCOL)
    X('head', (-.32, 10.7, -.3), (.32, 11.4, .34), SK); X('head', (-.36, 11.22, -.36), (.36, 11.5, .38), W)
    for sx in (-1, 1): C('head', (sx*.15, 11.05, .36), (.2, .08, .05), EYE, (0, 0, sx*12), NOCOL)
    for i in range(9): a = i/9*2*math.pi; C('head', (.55*math.cos(a), 11.62, .05+.55*math.sin(a)), (.42, .1, .8), P2 if i % 2 else P1, (-34, -math.degrees(a)+90, 0), NOCOL)
    for sx in (-1, 1):
        for (x, y, L, rz) in ((.42, 12.1, 1.1, -24), (.86, 12.8, .9, -40), (.62, 12.95, .8, 10), (1.2, 13.2, .6, -10)): C('head', (sx*x, y, -.05), (.14, L, .14), WD, (0, 0, sx*rz), NOCOL)
        C('head', (sx*.62, 13.4, -.05), (.24, .24, .24), POL, (45, 0, 45), NOCOL); C('head', (sx*1.25, 13.6, -.05), (.24, .24, .24), POL, (45, 0, 45), NOCOL)
    for ci, x in enumerate((-.24, 0, .24)):
        par = 'head'
        for k in range(4): n = f'hair{ci}{k}'; B(n, par, (x, 11.3-k*.7, -.34)); par = n; X(n, (x-.16, 11.3-(k+1)*.7, -.42), (x+.16, 11.34-k*.7, -.3), LF, None, NOCOL)
    s0 = len(m.boxes)
    # arms: long vines with a thorned whip
    par = 'chest'
    for k in range(7):
        n = f'vine{k}_r'; y = 10.35-k*1.15; B(n, par, (-.72, y, 0)); par = n; r = .2+.05*k if k < 5 else .3-.08*(k-4); C(n, (-.72, y-.6, 0), (r*2, 1.3, r*2), W if k else SK, None, NOCOL); C(n, (-.72, y-.6, 0), (r*1.2, 1.2, r*2.3), WG, (0, 45, 0), NOCOL)
        if k: C(n, (-.72-r-.15, y-.5, 0), (.5, .14, .14), TH, (0, 0, -28), NOCOL); C(n, (-.72+r+.15, y-.9, 0), (.5, .14, .14), TH, (0, 0, 28), NOCOL)
    B('tip_r', par, (-.72, 10.35-7*1.15, 0)); C('tip_r', (-.72, 2.0, 0), (.6, .7, .6), P1, (0, 45, 0), NOCOL); C('tip_r', (-.72, 1.55, 0), (.2, .8, .2), TH, None, NOCOL)
    m.mirror(s0)
    # the four roots that feed it: a curled bulb that breaks out of the ground
    for i, (x, z) in enumerate(ROOTS):
        par = 'root'; yaw = -math.degrees(math.atan2(z, x))-90
        for k in range(5):
            n = f'ro{i}{k}'; y = k*1.05; B(n, par, (x, y, z), (0, yaw, 0) if k == 0 else None); par = n; r = 1.0-.13*k
            C(n, (x, y+.5, z), (r*2, 1.25, r*2), W, None, NOCOL); C(n, (x, y+.5, z), (r*1.9, 1.1, r*1.9), WG, (0, 45, 0), NOCOL)
            if k < 4: C(n, (x+r, y+.6, z), (.8, .2, .2), TH, (0, 0, 30), NOCOL); C(n, (x-r, y+.4, z), (.8, .2, .2), TH, (0, 0, -30), NOCOL); C(n, (x, y+.7, z-r-.1), (.2, .2, .8), TH, (-30, 0, 0), NOCOL)
        B(f'bulb{i}', par, (x, 5.4, z)); C(f'bulb{i}', (x, 5.7, z), (1.3, 1.3, 1.3), HEART, (45, 30, 45), NOCOL)
        for j in range(5): a = j/5*2*math.pi; C(f'bulb{i}', (x+.8*math.cos(a), 5.5, z+.8*math.sin(a)), (.9, .12, 1.5), P1, (-52, -math.degrees(a)+90, 0), NOCOL)
    anims(m); return m

CNT = (5, 6, 7)
def anims(m):
    def flower(o, tw=0, inner=None):
        """o = 0 closed bud, 1 fully open."""
        d = {}
        for ring in range(3):
            k = (inner if inner is not None and ring == 0 else o)
            lo, hi = ((-20, 34), (-19, 58), (-16, 82))[ring]; l2, h2 = ((-34, 26), (-32, 34), (-30, 30))[ring]
            for i in range(CNT[ring]): d[f'pa{ring}{i}'] = (lo+(hi-lo)*k+tw*math.sin(i*2.1+ring), 0, 0); d[f'pb{ring}{i}'] = (l2+(h2-l2)*k+tw*math.cos(i*1.7), 0, 0)
        return d
    def vines(side, a, b, z=0):
        """Shoulder angle and bend spread over the rest."""
        return {f'vine{k}_{side}': ((a, 0, (-1 if side == 'r' else 1)*z) if k == 0 else (b, 0, 0)) for k in range(7)}
    def roots(up): return {f'ro{i}{k}': (([-10, 12, 24, 30, 26][k]) if up else 0, 0, 0) for i in range(4) for k in range(5)}
    st = dict(stem1=(0, 0, 0), stem2=(0, 0, 0), cup=(0, 0, 0), body=(0, 0, 0), chest=(0, 0, 0), head=(0, 0, 0)); st.update(flower(.74, inner=.62)); st.update(vines('r', -30, -14, 26)); st.update(vines('l', -30, -14, 26)); st.update(roots(1))
    c = Clips(m, st, 'root'); P = c.P
    BH = -8.
    def ex(L, n=2, k=1., rootpos=0.):
        d = {}
        for i in range(6): d[f'leaf{i}'] = wave(L, n, (6*k, 0, 3*k), i*1.1, (-14, 0, 0))
        for ci in range(3): d.update(chain_wave([f'hair{ci}{j}' for j in range(4)], L, n, (5*k, 0, 3*k), .6, (8, 0, 0), .2, ci))
        d['body__p'] = [(0, (0, 1.9, 0)), (L, (0, 1.9, 0))]; return d
    cl = P(flower(0), vines('r', -10, 4, 2), vines('l', -10, 4, 2), body=(0, 0, 0)); hid = dict(body__s=None)
    def shrink(keys): return {'body__s': [(t, (v, v, v), e) for t, v, e in keys]}
    def under(L, keys=None): return {f'ro{i}0__p': keys or [(0, (0, -9, 0)), (L, (0, -9, 0))] for i in range(4)}
    up4 = lambda L: under(L, [(0, (0, 0, 0)), (L, (0, 0, 0))])
    br = lambda a: P(flower(.74+.05*a, 2, .62+.05*a), vines('r', -30+4*a, -14-1.5*a, 26), vines('l', -30-4*a, -14+1.5*a, 26), stem1=(1.5*a, 0, 1.5*a), stem2=(-1.5*a, 0, 1*a), head=(-3*a, 4*a, 0))
    c.seq('idle', 100, [(0, br(0)), (25, br(1)), (50, br(0)), (75, br(-1)), (100, br(0))], True, None, {**ex(100), **up4(100)})
    c.seq('sleep', 100, [(0, cl), (50, dict(cl, **flower(.03, 1))), (100, cl)], True, None, {**ex(100, 1, .4), **under(100), **shrink([(0, .5, 0), (100, .5, 0)]), 'body__p': [(0, (0, 0, 0)), (100, (0, 0, 0))]})
    op = P(flower(.9), vines('r', -150, -8, 40), vines('l', -150, -8, 40), chest=(-10, 0, 0), head=(-24, 0, 0))
    c.seq('spawn', 150, [(0, cl), (26, dict(cl, stem1=(5, 0, 5), stem2=(-5, 0, -6))), (44, dict(cl, stem1=(-4, 0, -6), stem2=(4, 0, 6))), (60, cl), (78, op, 3), (120, op), (150, P())], False, None, {**ex(150, 4, 1.4), **under(150, [(0, (0, -9, 0)), (92, (0, -9, 0)), (112, (0, .6, 0), 3), (150, (0, 0, 0))]), **shrink([(0, .5, 0), (62, .5, 0), (80, 1, 3), (150, 1, 0)]), 'body__p': [(0, (0, 0, 0)), (62, (0, 0, 0)), (80, (0, 1.9, 0), 3), (150, (0, 1.9, 0))]})
    # Whips
    a0 = P(vines('r', -160, -6, 30), chest=(-8, -20, 0), head=(4, 14, 0), stem2=(-6, 0, 0)); a1 = P(vines('r', -66, 3, 6), chest=(20, 24, 0), body=(14, 0, 0), stem1=(8, 0, 0), stem2=(12, 0, 0), head=(-24, -14, 0)); b0 = P(vines('l', -160, -6, 30), vines('r', -30, -14, 26), chest=(-8, 20, 0), head=(4, -14, 0), stem2=(-6, 0, 0)); b1 = P(vines('l', -66, 3, 6), chest=(20, -24, 0), body=(14, 0, 0), stem1=(8, 0, 0), stem2=(12, 0, 0), head=(-24, 14, 0))
    c.seq('whip', 108, [(0, P()), (20, a0), (27, a0), (32, a1, 2), (42, a1), (56, b0), (62, b0), (67, b1, 2), (80, b1), (108, P())], False, None, {**ex(108, 3, 1.6), **up4(108)})
    s0 = P(vines('r', -84, 0, 84), vines('l', -84, 0, 84), body=(8, 0, 0)); 
    c.seq('spin', 110, [(0, P()), (24, dict(s0, chest=(0, -40, 0))), (90, dict(s0, chest=(0, -40, 0))), (110, P())], False, None, {**ex(110, 4, 2), **up4(110), 'cup': [(0, (0, 0, 0), 0), (28, (0, 0, 0), 0), (82, (0, 1080, 0), 1), (110, (0, 1080, 0), 0)]})
    pr = P(vines('r', -62, -2, 4), vines('l', -62, -2, 4), body=(20, 0, 0), chest=(24, 0, 0), stem1=(6, 0, 0), stem2=(10, 0, 0), head=(-20, 0, 0)); up = P(flower(.8), vines('r', -160, -10, 24), vines('l', -160, -10, 24), chest=(-10, 0, 0), head=(-20, 0, 0))
    c.seq('thorns', 130, [(0, P()), (20, up), (28, up), (34, pr, 2), (106, pr), (130, P())], False, None, {**ex(130, 3, 1.4), **up4(130)})
    c.seq('pollen', 140, [(0, P()), (20, P(flower(.1), vines('r', -40, -18, 4), vines('l', -40, -18, 4))), (34, P(flower(.1, 4), vines('r', -40, -18, 4), vines('l', -40, -18, 4))), (42, op, 3), (112, op), (140, P())], False, None, {**ex(140, 5, 2), **up4(140)})
    c.seq('petals', 150, [(0, P()), (20, up), (120, dict(up, **flower(1., 5))), (150, P())], False, None, {**ex(150, 5, 2), **up4(150)})
    c.seq('swallow', 120, [(0, P()), (22, P(flower(1.), vines('r', -70, 2, 60), vines('l', -70, 2, 60), stem1=(-8, 0, 0), stem2=(-10, 0, 0))), (40, P(flower(1.), vines('r', -70, 2, 60), vines('l', -70, 2, 60), stem1=(-8, 0, 0), stem2=(-10, 0, 0))), (47, P(flower(-.1), vines('r', -40, 14, -6), vines('l', -40, 14, -6), stem1=(24, 0, 0), stem2=(34, 0, 0), cup=(30, 0, 0)), 2), (72, P(flower(-.1, 3), vines('r', -40, 14, -6), vines('l', -40, 14, -6), stem1=(24, 0, 0), stem2=(34, 0, 0), cup=(30, 0, 0))), (120, P())], False, None, {**ex(120, 3, 1.8), **up4(120), **shrink([(0, 1, 0), (41, 1, 0), (47, .5, 0), (80, .5, 0), (100, 1, 0), (120, 1, 0)]), 'body__p': [(0, (0, 1.9, 0)), (40, (0, 1.9, 0)), (47, (0, 0, 0), 2), (80, (0, 0, 0)), (104, (0, 1.9, 0)), (120, (0, 1.9, 0))]})
    # All roots cut: the flower hangs open and the heart is within reach.
    lo = P(flower(1.12), vines('r', -20, -2, 24), vines('l', -20, -2, 24), stem0=(0, 0, 0), stem1=(34, 0, 0), stem2=(52, 0, 0), cup=(18, 0, 0), body=(-10, 0, 0), chest=(8, 0, 0), head=(14, 0, 0))
    c.seq('stagger', 260, [(0, up), (22, lo, 2), (120, dict(lo, stem2=(54, 0, 0), chest=(12, 0, 0))), (226, lo), (260, P())], False, None, {**ex(260, 3, .7), **under(260, [(0, (0, -9, 0)), (228, (0, -9, 0)), (250, (0, .6, 0), 3), (260, (0, 0, 0))])})
    c.seq('ascend', 130, [(0, P()), (24, P(flower(0), vines('r', -40, -20, 2), vines('l', -40, -20, 2))), (56, P(flower(-.05, 5), vines('r', -40, -20, 2), vines('l', -40, -20, 2))), (68, op, 3), (104, op), (130, P())], False, None, {**ex(130, 5, 2), **up4(130)})
    c.seq('death', 180, [(0, up), (30, lo, 2), (100, dict(lo, stem2=(58, 0, 0))), (180, dict(lo, **flower(1.5, 6), stem1=(40, 0, 0), stem2=(64, 0, 0), chest=(30, 0, 0), head=(40, 0, 0)))], False, None, {**ex(180, 2, .6), **under(180)})

if __name__ == '__main__':
    from view import run
    run('sylvaris', build, (13, 12, 24), (0, 6.5, 0), dense=2048)
