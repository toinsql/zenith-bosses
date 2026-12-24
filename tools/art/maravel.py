from rig import *
N, SL = 15, 2.1          # segments and their length; the first six stay under the water line
LOW = 6

def build():
    m = Rig('maravel', 12); m.mat = 'water'
    hide = ramp('04131f', '08243a', '0d3a55', '125873', '1c7d92', '39a9b1', '7fd8cf'); belly = ramp('4d6a6e', '7fa09c', 'b0cbbd', 'd9e8d2', 'f6f7e4')
    coral = ramp('4a1230', '7d1f45', 'b8385a', 'e3667a', 'f7a59f'); bn = ramp('4c4a44', '7d7867', 'aba48b', 'd2cbb0', 'f2ecd6'); gold = ramp('4a2c10', '805420', 'b98a38', 'e3bf68', 'fbeab0')
    lum = hexc('4ffff0')
    SK = scales(hide, 6, '5fd0cd', lum, .05); SKD = scales(hide, 5, None, lum, .02); BL = metal(belly, None, groove=0, mid=.55); CO = bark(coral); BN = bone_tex(bn); G = metal(gold, None, groove=1, mid=.5)
    FIN = glowm('1fb8c9', 'c9fff6', .5); EYE = glowm('fff2a0', 'ffffff', .1); THR = glowm('2fe6ff', 'ffffff', .45); LUM = glowm('43f4e6', 'ffffff', .2)
    B, X, C = m.bone, m.box, m.cbox
    B('root', None, (0, 0, 0)); y0 = -LOW*SL; par = 'root'
    for i in range(N):
        n = f's{i}'; y = y0+i*SL; B(n, par, (0, y, 0)); par = n
        k = i/(N-1); r = 1.95-.85*k**1.3+(.22 if i >= N-3 else 0)
        X(n, (-r, y-.2, -r*.95), (r, y+SL+.2, r*.8), SK); C(n, (0, y+SL/2, -.1), (r*2.5, SL*.86, r*1.15), SKD)
        for j in range(2): X(n, (-r*.72, y+j*SL/2+.05, r*.7), (r*.72, y+(j+1)*SL/2, r*1.02), BL)
        # dorsal sail: bone spine and a glowing membrane
        h = (1.5+1.2*math.sin(k*3.1))*(1.25 if i % 2 == 0 else .9)
        C(n, (0, y+SL*.5, -r-h/2+.1), (.26, .5, h+.4), BN, (-24, 0, 0), NOCOL); X(n, (-.07, y+.05, -r-h*.8), (.07, y+SL-.05, -r+.1), FIN, None, GALAXY | NOCOL)
        for sx in (-1, 1):
            C(n, (sx*(r+.05), y+SL*.55, .25), (.22, .5, .5), LUM, (0, 0, 45), NOCOL)
            if i % 3 == 1: X(n, (sx*(r+.05), y+.2, -r*.6-1.3), (sx*(r+.2), y+SL-.1, -r*.3), FIN, None, GALAXY | NOCOL); C(n, (sx*(r+.2), y+SL*.5, -r*.6-.4), (.2, .3, 2.3), BN, (18, sx*24, 0), NOCOL)
        if i % 4 == 2:  # wreckage and barnacles that grew into the hide
            C(n, (r*.8, y+.7, -r*.8), (.9, .7, .8), CO, (20, 30, 10), NOCOL); C(n, (r*1.05, y+1.2, -r*.6), (.5, .9, .5), CO, (0, 20, -24), NOCOL)
        if i == LOW+3: C(n, (0, y+1, 0), (r*2.75, .5, r*2.35), G); C(n, (0, y+1, r*1.12), (.9, .9, .4), G, (0, 0, 45), NOCOL)
    top = y0+N*SL
    # head: +Z is the snout
    B('head', par, (0, top, 0)); B('jaw', 'head', (0, top+.35, .5)); B('throat', par, (0, top-1.5, 1.0))
    C('throat', (0, top-1.5, 1.05), (1.5, 1.7, .6), THR, None, NOCOL); C('throat', (0, top-3.4, 1.2), (1.1, 1.3, .4), THR, None, NOCOL)
    X('head', (-1.5, top+.2, -1.5), (1.5, top+2.5, 1.6), SK); X('head', (-1.25, top+.8, 1.4), (1.25, top+2.2, 3.4), SK); X('head', (-.95, top+.85, 3.2), (.95, top+1.8, 5.1), SK); X('head', (-.8, top+1.7, 1.8), (.8, top+2.35, 4.4), SKD)
    X('head', (-1.7, top+2.1, .1), (1.7, top+2.75, 1.9), BN); C('head', (0, top+2.1, 4.8), (.5, .7, .9), BN, (-20, 0, 0), NOCOL)
    for sx in (-1, 1):
        C('head', (sx*1.36, top+1.72, 1.75), (.3, .5, .85), EYE, (0, 0, sx*-14), NOCOL); C('head', (sx*1.42, top+2.18, 1.7), (.42, .34, 1.5), BN, (0, 0, sx*-18), NOCOL)
        C('head', (sx*.55, top+1.82, 4.75), (.24, .16, .4), LUM, None, NOCOL)
        for z, l in ((2.2, .5), (2.8, .7), (3.5, .6), (4.1, .85), (4.75, 1.15)): C('head', (sx*(1.12 if z < 3.2 else .82), top+.78-l/2+.1, z), (.2, l, .26), BN, (6, 0, sx*6), NOCOL)
        # coral antlers
        for (x, y, z, L, rz, rx) in ((1.3, 3.3, -.6, 2.6, -26, -22), (2.2, 5.0, -1.5, 2.2, -10, -38), (2.7, 4.3, -1.1, 1.4, -64, -10), (1.75, 6.2, -2.4, 1.3, 24, -50), (2.8, 6.3, -2.5, 1.5, -30, -34)): C('head', (sx*x, top+y, z), (.42, L, .42), CO, (rx, 0, sx*rz), NOCOL)
        # cheek fins
        for j, (a, L) in enumerate(((20, 3.6), (-6, 3.2), (-32, 2.5))):
            q = math.radians(a); cx, cy = sx*(1.5+math.cos(q)*L/2), top+1.3+math.sin(q)*L/2
            C('head', (cx, cy, -.7-.35*j), (L, .2, .24), BN, (0, sx*24, sx*a), NOCOL); C('head', (cx, cy-.42, -.75-.35*j), (L*.9, .9, .08), FIN, (0, sx*24, sx*a), GALAXY | NOCOL)
        C('head', (sx*1.0, top+.3, 3.8), (.12, .12, 3.4), LUM, (24, sx*28, 0), NOCOL)
    X('jaw', (-1.1, top-.25, .4), (1.1, top+.45, 3.2), SKD); X('jaw', (-.82, top-.2, 3.0), (.82, top+.35, 4.8), SKD); X('jaw', (-.75, top+.4, 1.0), (.75, top+.55, 4.4), THR, None, NOCOL)
    for sx in (-1, 1):
        for z, l in ((2.5, .5), (3.2, .6), (3.9, .7), (4.55, .95)): C('jaw', (sx*(.95 if z < 3 else .7), top+.35+l/2-.05, z), (.18, l, .22), BN, (-6, 0, sx*-6), NOCOL)
        C('jaw', (sx*.4, top-.7, 4.2), (.2, 1.3, .2), CO, (30, 0, sx*8), NOCOL)
    # tail: comes out of a second pool on the left
    par = 'root'; tx, tz = 14, 12
    for i in range(9):
        n = f't{i}'; y = -13+i*1.9; B(n, par, (tx, y, tz)); par = n; r = 1.25*(1-i/9.5)+.12
        X(n, (tx-r, y-.15, tz-r*.9), (tx+r, y+2.05, tz+r*.8), SK); X(n, (tx-r*.7, y, tz+r*.7), (tx+r*.7, y+1.9, tz+r*.98), BL); C(n, (tx, y+1, tz-r-.45), (.2, .4, 1.3), BN, (-24, 0, 0), NOCOL); X(n, (tx-.06, y, tz-r-.8), (tx+.06, y+1.85, tz-r+.1), FIN, None, GALAXY | NOCOL)
    y = -13+9*1.9
    for a, L in ((-52, 4.2), (-26, 5.2), (0, 5.8), (26, 5.2), (52, 4.2)):
        q = math.radians(a); C(par, (tx+math.sin(q)*L/2, y+math.cos(q)*L/2, tz), (.24, L, .3), BN, (0, 0, -a), NOCOL); C(par, (tx+math.sin(q)*L*.52, y+math.cos(q)*L*.52, tz), (1.5, L*.86, .1), FIN, (0, 0, -a), GALAXY | NOCOL)
    anims(m); return m

def anims(m):
    seg = [f's{i}' for i in range(N)]; tail = [f't{i}' for i in range(9)]
    # Cobra: above the water the body leans back, then curls forward over the prey.
    S = {**{b: (0, 0, 0) for b in seg}, **{b: (0, 0, 0) for b in tail}, 'head': (0, 0, 0), 'jaw': (0, 0, 0)}
    base = [0]*N
    for i, a in zip(range(LOW-2, N), (-8, -10, -10, -5, 4, 10, 14, 17, 18, 16, 12)): base[i] = a
    def body(deg=None, yaw=0, roll=0, jaw=8, head=None, add=0):
        d = {}; a = [v+add for v in (deg or base)]
        for i in range(N): d[seg[i]] = (a[i], yaw/N, roll/N)
        d['head'] = (head if head is not None else -sum(a)+6, 0, 0); d['jaw'] = (jaw, 0, 0); return d
    c = Clips(m, dict(S, **body()), 'root')
    TD = [(0, (0, -18, 0)), (1, (0, -18, 0))]                               # tail kept under water
    def tl(L, keys=None): return {'t0__p': keys or [(0, (0, -18, 0)), (L, (0, -18, 0))]}
    # ambient sway is added as frames, so that it stays in one track per bone
    def sway(L, n, k=1., src=None, jaw=(8, 5)):
        src = src or body(); fr = []
        for j in range(8*n+1):
            t = L*j/(8*n); p = {}
            for i in range(N): x, y, z = src[seg[i]]; q = 2*math.pi*j/8-i*.45; p[seg[i]] = (x+1.6*k*math.sin(q), y, z+3.0*k*math.sin(q*.5 if n % 2 == 0 else q))
            p['head'] = (src['head'][0]+3*math.sin(2*math.pi*j/8), 0, 0); p['jaw'] = (jaw[0]+jaw[1]*math.sin(2*math.pi*j/8), 0, 0); fr.append((t, p, 0))
        return fr
    c.seq('idle', 160, sway(160, 2), True, extra=tl(160))
    under = [(0, (0, -24, 0))]
    c.seq('spawn', 150, [(0, body([0]*N, jaw=0)), (40, body([0]*N, jaw=0)), (74, body([0, 0, 0, 0, -3, -4, -4, -4, -4, -3, 0, 0, 0, 0, 0], jaw=50, head=-40), 3), (96, body(jaw=62, head=-46)), (128, body(jaw=60, head=-44)), (150, body())], pos=[(0, (0, -26, 0)), (40, (0, -26, 0)), (74, (0, 3.5, 0), 3), (100, (0, 0, 0)), (150, (0, 0, 0))], extra=tl(150))
    # Bite: rears back, strikes the ground far ahead and stays stuck for a moment.
    rear = [0, 0, 0, 0, -12, -15, -15, -11, -4, 4, 12, 16, 18, 16, 10]; hit = [0, 0, 0, 0, 14, 16, 14, 11, 8, 6, 6, 8, 10, 10, 6]
    c.seq('bite', 92, [(0, body()), (24, body(rear, jaw=40)), (32, body(rear, jaw=52)), (38, body(hit, jaw=44, head=-44), 2), (41, body(hit, jaw=2, head=-40)), (70, body(hit, jaw=6, head=-40)), (92, body())], extra=tl(92))
    # Beam: the throat fills (the opening), then the jet sweeps the arena.
    ch = [0, 0, 0, 0, -10, -13, -13, -8, 0, 6, 10, 12, 12, 8, 4]; bl = [0, 0, 0, 0, -4, -6, -4, 0, 6, 10, 12, 12, 10, 8, 4]
    c.seq('beam', 190, [(0, body()), (26, body(ch, jaw=10, head=-24)), (92, body(ch, jaw=26, head=-30)), (100, body(bl, jaw=58, head=-16, yaw=-52), 2), (150, body(bl, jaw=58, head=-16, yaw=52), 0), (166, body(bl, jaw=40, head=-20, yaw=40)), (190, body())], extra=tl(190))
    # Tail: rises from its own pool and falls twice across the arena.
    T = lambda a, z=0: {b: (0, 0, a+z*i) for i, b in enumerate(tail)}
    c.seq('tail', 130, [(0, dict(body(), **T(0))), (30, dict(body(add=-1), **T(-2))), (44, dict(body(add=-1), **T(-5))), (52, dict(body(), **T(13)), 2), (66, dict(body(), **T(13))), (84, dict(body(), **T(-5))), (92, dict(body(), **T(-6))), (100, dict(body(), **T(13)), 2), (112, dict(body(), **T(13))), (130, dict(body(), **T(0)))],
        extra=tl(130, [(0, (0, -18, 0)), (28, (0, 6, 0), 3), (112, (0, 6, 0)), (130, (0, -18, 0))]))
    # Tidal wave: stretches up and calls the sea.
    up = [0, 0, 0, 0, -3, -5, -6, -6, -4, -2, 0, 2, 4, 4, 2]
    c.seq('tide', 150, [(0, body()), (28, body(up, jaw=50, head=-38)), (110, body(up, jaw=56, head=-42)), (124, body(hit, jaw=20, head=-60, add=-4), 2), (134, body(add=2)), (150, body())], extra=tl(150))
    c.seq('orbs', 100, [(0, body()), (16, body(rear, jaw=46, head=-20)), (24, body(bl, jaw=50, head=-20, yaw=-30), 2), (40, body(rear, jaw=46, head=-20)), (48, body(bl, jaw=50, head=-20, yaw=0), 2), (64, body(rear, jaw=46, head=-20)), (72, body(bl, jaw=50, head=-20, yaw=30), 2), (100, body())], extra=tl(100))
    c.seq('dive', 66, [(0, body()), (16, body(up, jaw=30)), (34, body([0]*N, jaw=0)), (66, body([0]*N, jaw=0))], pos=[(0, (0, 0, 0)), (16, (0, 2.5, 0)), (40, (0, -27, 0), 2), (66, (0, -27, 0))], extra=tl(66))
    c.seq('rise', 46, [(0, body([0]*N, jaw=40, head=-30)), (18, body(up, jaw=60, head=-40), 3), (46, body())], pos=[(0, (0, -27, 0)), (18, (0, 2.5, 0), 3), (46, (0, 0, 0))], extra=tl(46))
    c.seq('breach', 96, [(0, body([0]*N, jaw=40, head=0)), (96, body([0]*N, jaw=40, head=0))], extra=tl(96))   # the body follows a path, see Maravel.java
    c.seq('whirl', 170, sway(170, 3, 2.4, body(up, jaw=30, head=-10), (34, 12)), pos=[(0, (0, 0, 0)), (24, (0, 1.6, 0)), (150, (0, 1.6, 0)), (170, (0, 0, 0))], extra=tl(170))
    # Dragged down by a harpoon: the head lies on the shore.
    fl = [0, 0, 0, 0, 20, 24, 20, 13, 7, 3, 1, 0, 1, 2, 2]
    c.seq('stagger', 220, [(0, body(rear, jaw=60, head=-60)), (16, body(hit, jaw=50, head=-30), 2), (24, body(fl, jaw=30, head=-94, roll=10), 2), (40, body(fl, jaw=16, head=-92, roll=14)), (110, body(fl, jaw=24, head=-93, roll=12)), (180, body(fl, jaw=12, head=-92, roll=14)), (196, body(hit, jaw=30, head=-40)), (220, body())], extra=tl(220))
    c.seq('ascend', 130, [(0, body()), (20, body(hit, jaw=20)), (44, body(up, jaw=70, head=-60), 3), (104, body(up, jaw=72, head=-64)), (130, body())], extra=tl(130))
    c.seq('death', 180, [(0, body(rear, jaw=70, head=-70)), (40, body(up, jaw=74, head=-76, roll=40)), (80, body(up, jaw=60, head=-70, roll=-40)), (110, body(fl, jaw=40, head=-94), 2), (140, body(fl, jaw=30, head=-94)), (180, body(fl, jaw=30, head=-94))], pos=[(0, (0, 0, 0)), (140, (0, 0, 0)), (180, (0, -9, 0), 2)], extra=tl(180))

if __name__ == '__main__':
    from view import run
    run('maravel', build, (22, 9, 34), (0, 9, 4), dense=2048)
