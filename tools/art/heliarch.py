from rig import *

def build():
    m = Rig('heliarch', 14)
    gold = ramp('4a2408', '7a4310', 'ab6a1c', 'd3952f', 'f0bf55', 'ffe293', 'fff8d8')
    ivory = ramp('8b7a66', 'b5a48b', 'd6c8ad', 'eee4cd', 'fbf6e6', 'ffffff')
    dark = ramp('1c0d08', '2f170c', '4a2612', '6b3a1c')
    white = ramp('b79b6c', 'd9c08d', 'f0dcae', 'fbf0d2', 'fffaf0')
    G = metal(gold, None, groove=1, mid=.5); GG = metal(gold, ramp('ab6a1c', 'f0bf55', 'fff8d8'), groove=2, mid=.42, glow=hexc('ffd060')); D = metal(dark, gold, groove=1)
    IV = metal(ivory, None, mid=.68); IVG = metal(ivory, gold, mid=.68, groove=2); CL = cloth(ivory, gold, 7, None, 3); CLR = cloth(ramp('3d0a08', '5e120c', '8a1f12', 'b23a1c'), gold, 6, hexc('ffb040'), 2)
    SUN = glowm('ff8a1e', 'fff0b0', .5); EDGE = glowm('ffb63d', 'fff3c4', .2); FE = feather(white, 'ffb84a'); FE2 = feather(ramp('8a4a14', 'b8701f', 'e0a03c', 'ffd277', 'fff0bd'), 'ffd060')
    B, X, C = m.bone, m.box, m.cbox
    B('root', None, (0, 0, 0)); B('body', 'root', (0, 8, 0)); B('waist', 'body', (0, 7.6, 0)); B('chest', 'body', (0, 8.4, 0)); B('neck', 'chest', (0, 10.9, .1)); B('head', 'neck', (0, 11.3, .2))
    B('sun', 'chest', (0, 11.0, -2.4)); B('ring1', 'body', (0, 9.2, 0)); B('ring2', 'body', (0, 9.2, 0))
    # torso
    X('body', (-.72, 7.4, -.5), (.72, 8.6, .5), D); X('body', (-.86, 7.5, -.6), (.86, 7.82, .6), G)
    X('chest', (-1.05, 8.4, -.62), (1.05, 9.4, .62), IVG); X('chest', (-1.4, 9.2, -.75), (1.4, 10.7, .72), IVG); X('chest', (-1.0, 9.3, .66), (1.0, 10.5, .9), GG)
    C('chest', (0, 9.9, .92), (.8, .8, .3), SUN, (0, 0, 45), NOCOL); C('chest', (0, 9.9, .86), (1.15, 1.15, .28), G, (0, 0, 45)); C('chest', (0, 9.9, .82), (1.3, 1.3, .24), G, (0, 0, 0))
    for sx in (-1, 1):
        C('chest', (sx*.75, 10.9, 0), (1.7, .35, 1.7), G, (0, 0, -sx*14)); C('chest', (sx*.62, 8.7, .62), (.24, 1.2, .2), G, (0, 0, sx*18))
        for k in range(3): C('chest', (sx*(.6+.12*k), 9.0-.42*k+.2, .7-.05*k), (.9, .12, .16), EDGE, (0, 0, sx*24), NOCOL)
    X('neck', (-.32, 10.7, -.22), (.32, 11.5, .38), D); X('neck', (-.42, 10.95, -.3), (.42, 11.12, .48), G)
    # mask: smooth, eyeless, split by a line of light
    X('head', (-.62, 11.3, -.5), (.62, 12.9, .62), IV); X('head', (-.5, 11.05, .1), (.5, 11.5, .66), IV); X('head', (-.52, 11.5, .6), (.52, 12.8, .82), metal(ivory, gold, mid=.8))
    X('head', (-.05, 11.2, .8), (.05, 12.9, .9), EDGE, None, NOCOL)
    for sx in (-1, 1):
        C('head', (sx*.28, 12.15, .84), (.34, .07, .06), EDGE, (0, 0, sx*16), NOCOL); C('head', (sx*.26, 11.98, .83), (.3, .04, .06), G, (0, 0, sx*16), NOCOL)
        C('head', (sx*.7, 12.0, .1), (.14, 1.5, 1.0), G, (0, 0, -sx*4)); C('head', (sx*.24, 11.62, .84), (.05, .5, .05), EDGE, (0, 0, -sx*12), NOCOL)
    X('head', (-.74, 12.75, -.6), (.74, 13.05, .8), GG)
    for i in range(9):  # sunburst crown, broken on the left
        a = math.radians(-80+i*20); L = (2.6 if i == 4 else 1.9-.12*abs(i-4))*(1 if i < 6 else .45); r = .9+L/2
        C('head', (r*math.sin(a), 12.5+r*math.cos(a), .05), (.17, L, .17), G, (0, 0, -math.degrees(a)), NOCOL)
        if i < 6: C('head', ((.9+L)*math.sin(a), 12.5+(.9+L)*math.cos(a), .05), (.26, .26, .26), EDGE, (0, 0, 45-math.degrees(a)), NOCOL)
    # broken sun disc: a ring of plates with a missing arc
    n = 26
    for i in range(n):
        a = i/n*2*math.pi+.3
        if 1.95 < a % (2*math.pi) < 2.75: continue
        r = 3.5; big = i % 2 == 0
        C('sun', (r*math.cos(a), 11.0+r*math.sin(a), -2.4), (.5, .9, .24), GG if big else G, (0, 0, math.degrees(a)), NOCOL)
        if big: C('sun', ((r+1.0)*math.cos(a), 11.0+(r+1.0)*math.sin(a), -2.4), (1.5, .22, .16), G, (0, 0, math.degrees(a)), NOCOL); C('sun', ((r+1.8)*math.cos(a), 11.0+(r+1.8)*math.sin(a), -2.4), (.3, .3, .2), EDGE, (0, 0, 45+math.degrees(a)), NOCOL)
        C('sun', ((r-.38)*math.cos(a), 11.0+(r-.38)*math.sin(a), -2.4), (.12, .86, .3), EDGE, (0, 0, math.degrees(a)), NOCOL)
    for k, (dx, dy, rr) in enumerate(((-2.9, 13.6, 30), (-3.7, 14.4, 60), (-2.4, 14.7, 10))): C('sun', (dx, dy, -2.4), (.5, .7, .24), G, (10, 20, rr), NOCOL)
    # rings of eyes
    for nm, R, sg, w in (('ring1', 5.4, 30, .55), ('ring2', 6.9, 36, .42)):
        for i in range(sg):
            a = i/sg*2*math.pi; L = 2*math.pi*R/sg*1.03
            C(nm, (R*math.cos(a), 9.2, R*math.sin(a)), (w*.42, w, L), GG if i % 3 else G, (0, -math.degrees(a), 0), NOCOL)
            if i % 5 == 0: C(nm, (R*math.cos(a), 9.2, R*math.sin(a)), (.62, .62, .62), G, (0, -math.degrees(a), 0), NOCOL); C(nm, ((R+.1)*math.cos(a), 9.2, (R+.1)*math.sin(a)), (.62, .36, .36), EDGE, (45, -math.degrees(a), 0), NOCOL)
    # robe: eight chained panels that taper to a point
    for i in range(8):
        a = i/8*2*math.pi+math.pi/8; par = 'waist'
        for k in range(4):
            y = 7.5-k*1.65; rr = .62+.16*k if k < 2 else .94-.18*(k-1); n = f'robe{i}{k}'; w = (.66, .8, .74, .46)[k]
            B(n, par, (rr*math.cos(a)*1.1, y, rr*math.sin(a))); par = n
            C(n, (rr*math.cos(a)*1.1, y-.84, rr*math.sin(a)), (.1, 1.75, w), CL if i % 2 else CLR, (0, -math.degrees(a), 0), NOCOL)
    C('waist', (0, 5.6, 0), (.8, 3.6, .8), D); C('waist', (0, 3.2, 0), (.5, 2.4, .5), G); C('waist', (0, 1.7, 0), (.28, 1.4, .28), EDGE, (0, 45, 0), NOCOL)
    s0 = len(m.boxes)
    # arms
    B('arm_r', 'chest', (-1.6, 10.4, 0)); B('fore_r', 'arm_r', (-1.8, 8.6, 0)); B('hand_r', 'fore_r', (-1.8, 6.7, 0))
    C('arm_r', (-1.75, 10.55, 0), (1.1, .9, 1.3), IVG, (0, 0, 12)); C('arm_r', (-2.1, 11.0, 0), (1.2, .2, 1.0), G, (0, 0, -30)); X('arm_r', (-2.0, 8.6, -.24), (-1.56, 10.4, .24), D)
    X('fore_r', (-2.1, 7.2, -.34), (-1.5, 8.8, .34), IVG); X('fore_r', (-2.18, 6.9, -.42), (-1.42, 7.3, .42), G); C('fore_r', (-1.8, 7.7, -.5), (.16, 2.0, .7), CLR, None, NOCOL)
    X('hand_r', (-2.0, 6.2, -.16), (-1.6, 6.8, .24), G)
    for k in range(4): C('hand_r', (-1.98+.13*k, 5.8, .16), (.1, .9, .12), G, (-8, 0, (k-1.5)*7), NOCOL)
    C('hand_r', (-1.55, 6.1, .3), (.1, .55, .12), G, (-20, 0, 30), NOCOL)
    # wings
    for wi, (y, z, rz, L, nf) in enumerate(((10.8, -1.0, -38, 1.15, 7), (9.9, -1.1, -2, 1.3, 8), (8.9, -1.0, 34, .9, 6))):
        a, b = f'wa{wi}_r', f'wb{wi}_r'; B(a, 'chest', (-.7, y, z), (0, 0, rz)); B(b, a, (-.7-3.6*L, y, z), (0, 0, 14))
        X(a, (-.7-3.7*L, y-.2, z-.18), (-.6, y+.24, z+.18), G); X(b, (-.7-6.9*L, y-.15, z-.14), (-.7-3.5*L, y+.17, z+.14), G); C(a, (-.7-3.6*L, y, z), (.62, .62, .5), GG, (0, 0, 45)); C(a, (-.7-3.6*L, y, z+.3), (.3, .3, .2), EDGE, (0, 0, 45), NOCOL)
        for k in range(nf):
            t = k/(nf-1); fx = -1.1-t*2.9*L; ln = (2.2+2.2*t)*L
            C(a, (fx, y-.1-ln/2, z-.08+.06*(k % 2)), (.6*L, ln, .07), FE, (0, 0, -7*t), NOCOL); C(a, (fx-.1, y-.05-ln*.24, z+.1), (.5*L, ln*.48, .07), FE2, (0, 0, -5*t), NOCOL)
        for k in range(nf):
            t = k/(nf-1); fx = -.7-3.8*L-t*3.0*L; ln = (4.5+1.4*math.sin(t*2.4))*L; an = -10-46*t
            q = math.radians(an); C(b, (fx+math.sin(q)*ln/2, y-math.cos(q)*ln/2, z-.08+.06*(k % 2)), (.62*L, ln, .07), FE, (0, 0, an), NOCOL)
            C(b, (fx+math.sin(q)*ln*.24, y-math.cos(q)*ln*.24, z+.1), (.5*L, ln*.46, .07), FE2, (0, 0, an), NOCOL)
    m.mirror(s0); anims(m); return m

def anims(m):
    st = dict(arm_r=(-14, 0, -22), fore_r=(-34, 0, 0), arm_l=(-14, 0, 22), fore_l=(-34, 0, 0), head=(6, 0, 0))
    def flap(L, n, amp, phase=0, base=0, sweep=0):
        d = {}
        N = n*8
        for wi, k in enumerate((1, .8, .6)):
            for s, sg in (('_r', 1), ('_l', -1)):
                f = lambda i, dl: math.sin(2*math.pi*(i/8)-dl+phase)
                d[f'wa{wi}{s}'] = [(L*i/N, (0, sg*(sweep+amp*.3*k*f(i, .8)), sg*(base*(1-wi)+amp*k*f(i, .35*wi))), 0) for i in range(N+1)]
                d[f'wb{wi}{s}'] = [(L*i/N, (0, sg*sweep*.4, sg*(base*.4+amp*1.1*k*f(i, .35*wi+1.0))), 0) for i in range(N+1)]
        return d
    def robe(L, n, amp, out=6):
        d = {}
        for i in range(8):
            a = i/8*2*math.pi+math.pi/8
            for k in range(4):
                d[f'robe{i}{k}'] = [(L*j/(n*6), tuple(v*((out if k == 0 else out*.25)+amp*(1+.6*k)*math.sin(2*math.pi*j/6-k*.8+i)) for v in (-math.sin(a), 0, math.cos(a))), 0) for j in range(n*6+1)]
        return d
    def seq(name, L, fr, loop=False, pos=None, fl=(1, 9), rb=(1, 3), spin=(360, -360), extra=None, fb=(0, 0)):
        bones = sorted({b for _, p, *_ in fr for b in p} | set(st)); tr = {b: [(f[0], f[1].get(b, st.get(b, (0, 0, 0))), f[2] if len(f) > 2 else 1) for f in fr] for b in bones}
        tr['body__p'] = pos or [(L*i/8, (0, .35*math.sin(2*math.pi*i/8), 0), 0) for i in range(9)]
        tr.update(flap(L, fl[0], fl[1], 0, *fb)); tr.update(robe(L, *rb))
        tr['ring1'] = [(0, (20, 0, 8), 0), (L, (20, spin[0], 8), 0)]; tr['ring2'] = [(0, (-14, 0, -18), 0), (L, (-14, spin[1], -18), 0)]; tr['sun'] = [(0, (0, 0, 0), 0), (L, (0, 0, spin[0]/2 if spin[0] % 720 == 0 else 0), 0)]
        tr.update(extra or {}); m.anim(name, L, loop, **tr)
    P = lambda **o: dict(st, **o)
    seq('idle', 100, [(0, P()), (50, P(head=(2, 6, 0), chest=(-3, 0, 0))), (100, P())], True, fl=(2, 10), rb=(2, 3))
    seq('walk', 80, [(0, P(body=(16, 0, 0), head=(-8, 0, 0))), (40, P(body=(20, 0, 0), head=(-12, 0, 0))), (80, P(body=(16, 0, 0), head=(-8, 0, 0)))], True, fl=(2, 16), rb=(2, 5, 14))
    fold = dict(arm_r=(-70, 40, 0), fore_r=(-80, 0, 0), arm_l=(-70, -40, 0), fore_l=(-80, 0, 0), head=(40, 0, 0), chest=(20, 0, 0))
    seq('spawn', 120, [(0, fold), (60, fold), (84, P(chest=(-22, 0, 0), head=(-26, 0, 0), arm_r=(-20, 0, -100), arm_l=(-20, 0, 100), fore_r=(-10, 0, 0), fore_l=(-10, 0, 0)), 3), (104, P(chest=(-18, 0, 0), head=(-20, 0, 0), arm_r=(-20, 0, -96), arm_l=(-20, 0, 96))), (120, P())], pos=[(0, (0, 14, 0)), (60, (0, 1, 0)), (84, (0, 1.4, 0)), (120, (0, 0, 0))], fl=(2, 12), spin=(720, -720))
    aim = P(arm_r=(-88, 14, 0), arm_l=(-88, -14, 0), fore_r=(-6, 0, 0), fore_l=(-6, 0, 0), chest=(4, 0, 0), head=(4, 0, 0))
    ch = P(arm_r=(-40, 0, -50), arm_l=(-40, 0, 50), fore_r=(-70, 0, 0), fore_l=(-70, 0, 0), chest=(-16, 0, 0), head=(-10, 0, 0))
    seq('lance', 120, [(0, P()), (24, ch), (34, ch), (38, aim, 3), (98, aim), (120, P())], fl=(3, 8), spin=(1440, -1440), extra=None, fb=(8, 10))
    seq('pillars', 90, [(0, P()), (18, P(arm_r=(-168, 0, -14), fore_r=(-6, 0, 0), arm_l=(-168, 0, 14), fore_l=(-6, 0, 0), head=(-26, 0, 0), chest=(-12, 0, 0))), (72, P(arm_r=(-168, 0, -20), fore_r=(-6, 0, 0), arm_l=(-168, 0, 20), fore_l=(-6, 0, 0), head=(-26, 0, 0), chest=(-14, 0, 0))), (90, P())], fl=(2, 14), spin=(1080, -1080))
    cr = P(arm_r=(-10, 0, -92), arm_l=(-10, 0, 92), fore_r=(0, 0, 0), fore_l=(0, 0, 0), head=(-6, 0, 0))
    seq('cross', 170, [(0, P()), (24, cr), (150, cr), (170, P())], fl=(4, 6), spin=(2160, -2160), fb=(6, 0))
    seq('halo', 76, [(0, P()), (14, P(arm_r=(-60, -30, -30), arm_l=(-60, 30, 30), fore_r=(-90, 0, 0), fore_l=(-90, 0, 0), chest=(12, 0, 0))), (18, cr, 3), (30, P(arm_r=(-60, -30, -30), arm_l=(-60, 30, 30), fore_r=(-90, 0, 0), fore_l=(-90, 0, 0), chest=(12, 0, 0))), (34, cr, 3), (46, P(arm_r=(-60, -30, -30), arm_l=(-60, 30, 30), fore_r=(-90, 0, 0), fore_l=(-90, 0, 0), chest=(12, 0, 0))), (50, cr, 3), (60, cr), (76, P())], fl=(2, 12), spin=(1440, -1440))
    seq('feathers', 80, [(0, P()), (16, P(chest=(14, 0, 0), arm_r=(-60, 30, 0), arm_l=(-60, -30, 0))), (24, cr, 3), (64, cr), (80, P())], fl=(5, 24), spin=(720, -720), fb=(14, 14))
    dv = P(body=(88, 0, 0), head=(-50, 0, 0), arm_r=(150, 0, -10), arm_l=(150, 0, 10), fore_r=(0, 0, 0), fore_l=(0, 0, 0))
    down = P(body=(24, 0, 10), chest=(26, 0, 0), head=(30, 0, 0), arm_r=(-60, 0, -12), arm_l=(-30, 0, 24), fore_r=(-10, 0, 0))
    seq('dive', 170, [(0, P()), (20, ch), (34, dv), (44, dv), (48, down, 2), (140, down), (170, P())], pos=[(0, (0, 0, 0)), (20, (0, 2, 0)), (34, (0, 9, 0)), (44, (0, 0, 0), 2), (48, (0, -5.0, 0), 2), (140, (0, -5.2, 0)), (170, (0, 0, 0))], fl=(3, 5), spin=(720, -720), fb=(-14, 22))
    seq('supernova', 260, [(0, P()), (30, fold), (170, dict(fold, chest=(26, 0, 0))), (180, P(chest=(-30, 0, 0), head=(-34, 0, 0), arm_r=(-20, 0, -120), arm_l=(-20, 0, 120), fore_r=(0, 0, 0), fore_l=(0, 0, 0)), 3), (224, P(chest=(-24, 0, 0), head=(-28, 0, 0), arm_r=(-20, 0, -110), arm_l=(-20, 0, 110))), (260, P())], pos=[(0, (0, 0, 0)), (30, (0, 8, 0)), (170, (0, 12, 0)), (224, (0, 10, 0)), (260, (0, 0, 0))], fl=(6, 7), spin=(4320, -4320))
    seq('ascend', 130, [(0, P()), (16, dict(fold, chest=(30, 0, 0))), (60, dict(fold, chest=(34, 0, 0))), (70, P(chest=(-28, 0, 0), head=(-32, 0, 0), arm_r=(-20, 0, -120), arm_l=(-20, 0, 120)), 3), (112, P(chest=(-24, 0, 0), head=(-28, 0, 0), arm_r=(-20, 0, -110), arm_l=(-20, 0, 110))), (130, P())], fl=(3, 16), spin=(2160, -2160))
    seq('stagger', 110, [(0, P()), (8, P(chest=(-26, 0, 0), head=(-30, 0, 0)), 3), (20, down, 2), (92, down), (110, P())], pos=[(0, (0, 0, 0)), (8, (0, 1, 0)), (20, (0, -5.0, 0), 2), (92, (0, -5.2, 0)), (110, (0, 0, 0))], fl=(1, 5), spin=(0, 0), fb=(-14, 20))
    seq('death', 160, [(0, P()), (12, P(chest=(-30, 0, 0), head=(-34, 0, 0), arm_r=(-20, 0, -110), arm_l=(-20, 0, 110)), 3), (110, P(chest=(-34, 0, 0), head=(-40, 0, 0), arm_r=(-20, 0, -130), arm_l=(-20, 0, 130))), (160, fold)], pos=[(0, (0, 0, 0)), (110, (0, 6, 0)), (160, (0, 7, 0))], fl=(6, 9), spin=(4320, -4320))

if __name__ == '__main__':
    from view import sheet, RES
    import sys
    build().bake(RES+'/rig', RES+'/textures/entity', 1024)
    e = [(10, 12, 24), (0, 9, 0)]; b = [(-11, 13, -24), (0, 9, 0)]
    a = sys.argv[1:] or ['idle:0', 'idle:20:b', 'lance:60', 'cross:80']
    sheet('heliarch', [(q[0], float(q[1]), *(b if len(q) > 2 else e)) for q in (s.split(':') for s in a)], 2 if len(a) < 5 else 4, (800, 640) if len(a) < 5 else (480, 420))
