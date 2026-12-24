from rig import *

def marble(r, vein, gold=None):
    def f(rng, h, w, face, box):
        n = fbm(rng, h, w, 12); y, x = np.mgrid[0:h, 0:w]; t = base(rng, h, w, r, .12, 9, .72, .1, .1); c = pick(r, t); e = np.zeros_like(c)
        v = np.abs(np.sin(x*.16+y*.09+n*9)) < .06; c[v] = vein; v2 = np.abs(np.sin(x*.07-y*.13+n*12+2)) < .03
        if gold is not None: c[v2] = gold; e[v2] = gold*.35
        return c, e
    return f

SKIN = ('8a94b8', 'aeb8d6', 'cfd8ec', 'e9eefa', 'ffffff'); GOLD = ('5a3a12', '8f6420', 'c79a3e', 'ecca74', 'fdf0bd', 'ffffff'); DEEP = ('060a1e', '0a1436', '112456', '1b3b7c', '2c5fa6', '5b98cf'); FOAM = ('6d9cc4', '98c4de', 'c4e2ef', 'e8f7fb', 'ffffff')

def build():
    m = Rig('ismare', 17); m.mat = 'tide'
    sk = metal(ramp(*SKIN), None, mid=.72); G = metal(ramp(*GOLD), None, groove=1, mid=.6); MB = marble(ramp(*SKIN), hexc('7b8fc4'), hexc('ffd67a')); DP = cloth(ramp(*DEEP), ramp(*GOLD), 6, hexc('a8e6ff'), 2); D0 = cloth(ramp(*DEEP), None, 6, hexc('a8e6ff')); FM = cloth(ramp(*FOAM), ramp(*GOLD), 7, None, 2)
    E = glowm('6fd6ff', 'ffffff', .25); GL = glowm('ffd36b', 'fff9e0', .25); EYE = glowm('fff0b8', 'ffffff', .1); TEAR = glowm('7fe3ff', 'ffffff', .1); FE = feather(ramp(*FOAM), '7fd8ff', .35)
    B, X, C = m.bone, m.box, m.cbox
    B('root', None, (0, 0, 0)); B('hips', 'root', (0, 4.6, 0)); B('torso', 'hips', (0, 4.9, 0)); B('chest', 'torso', (0, 5.6, 0)); B('neck', 'chest', (0, 6.65, 0)); B('head', 'neck', (0, 6.9, .04)); B('halo', 'chest', (0, 7.2, -.9)); B('crown', 'head', (0, 7.7, 0))
    # body of marble with a gold corset
    X('hips', (-.5, 4.3, -.34), (.5, 4.95, .34), DP); X('hips', (-.6, 4.66, -.42), (.6, 4.92, .42), G); C('hips', (0, 4.78, .46), (.4, .4, .12), GL, (0, 0, 45), NOCOL)
    X('torso', (-.36, 4.9, -.26), (.36, 5.65, .26), MB); 
    for y in (4.98, 5.2, 5.42): X('torso', (-.4, y, -.3), (.4, y+.08, .3), G)
    X('chest', (-.56, 5.6, -.34), (.56, 6.6, .32), MB); X('chest', (-.5, 5.7, .26), (.5, 6.2, .5), FM); C('chest', (0, 6.3, .42), (.34, .34, .14), E, (0, 0, 45), NOCOL); C('chest', (0, 6.3, .38), (.54, .54, .1), G, (0, 0, 45), NOCOL)
    for sx in (-1, 1): C('chest', (sx*.3, 6.45, .36), (.62, .1, .08), G, (0, 0, sx*24), NOCOL); C('chest', (sx*.44, 6.62, 0), (.5, .12, .7), G, (0, 0, -sx*14))
    X('neck', (-.14, 6.6, -.13), (.14, 7.0, .15), sk); X('neck', (-.19, 6.72, -.18), (.19, 6.82, .2), G)
    # face: closed eyes that weep light
    X('head', (-.33, 6.95, -.32), (.33, 7.66, .34), sk); C('head', (0, 7.02, .3), (.36, .2, .16), sk, (0, 0, 0)); C('head', (0, 7.27, .37), (.08, .2, .08), sk)
    for sx in (-1, 1): C('head', (sx*.16, 7.36, .355), (.2, .05, .04), EYE, (0, 0, -sx*8), NOCOL); C('head', (sx*.16, 7.16, .355), (.035, .34, .03), TEAR, None, NOCOL); C('head', (sx*.36, 7.2, .02), (.08, .4, .14), G, None, NOCOL)
    C('head', (0, 7.1, .37), (.14, .035, .04), metal(ramp('8a3a5a', 'b85a78', 'd98a9e'), None), None, NOCOL); C('head', (0, 7.56, .37), (.14, .14, .06), GL, (0, 0, 45), NOCOL)
    X('head', (-.37, 7.52, -.36), (.37, 7.66, .37), G)
    for i in range(11):  # crown: tall waves of gold and water
        a = math.radians(-75+15*i); L = 1.9-.16*abs(i-5); r = .5+L/2; C('crown', (r*math.sin(a), 7.35+r*math.cos(a), -.1), (.13, L, .08), G if i % 2 else E, (0, 0, -math.degrees(a)), NOCOL)
        if i % 2: C('crown', ((.62+L)*math.sin(a), 7.35+(.62+L)*math.cos(a), -.1), (.2, .2, .1), GL, (0, 0, 45-math.degrees(a)), NOCOL)
    # halo: two rings and a broken outer one, with rays
    for R, n, w, st in ((1.7, 32, .1, E), (2.05, 36, .16, G)):
        for i in range(n): a = i/n*2*math.pi; C('halo', (R*math.cos(a), 7.2+R*math.sin(a), -.9), (w, 2*math.pi*R/n*1.06, .09), st, (0, 0, math.degrees(a)), NOCOL)
    B('ring', 'halo', (0, 7.2, -1.05))
    for i in range(40):
        if i % 10 in (0, 1): continue
        a = i/40*2*math.pi; R = 2.9; C('ring', (R*math.cos(a), 7.2+R*math.sin(a), -1.05), (.24, .5, .12), MB if i % 2 else G, (0, 0, math.degrees(a)), NOCOL)
        if i % 5 == 3: C('ring', ((R+.55)*math.cos(a), 7.2+(R+.55)*math.sin(a), -1.05), (.8, .1, .08), G, (0, 0, math.degrees(a)), NOCOL); C('ring', ((R+1.0)*math.cos(a), 7.2+(R+1.0)*math.sin(a), -1.05), (.2, .2, .1), E, (0, 0, 45+math.degrees(a)), NOCOL)
    # hair: seven long locks of living sea
    for ci in range(7):
        q = (ci-3)/3; x = .34*q; z = -.32+.12*abs(q); par = 'head'
        for k in range(8): n = f'hair{ci}{k}'; y = 7.5-k*.72; B(n, par, (x, y, z)); par = n; w = (.3-.012*k)*(1+.15*math.sin(k)); C(n, (x, y-.36, z-.04), (w, .8, .12), D0, None, GALAXY | NOCOL)
    # dress: twelve panels that end in surf
    for i in range(12):
        a = i/12*2*math.pi; par = 'hips'
        for k in range(6):
            y = 4.5-k*.86; rr = .46+.2*k+.035*k*k; n = f'dr{i}{k}'; w = .36+.2*k; B(n, par, (rr*math.cos(a), y, rr*.92*math.sin(a))); par = n
            C(n, (rr*math.cos(a), y-.44, rr*.92*math.sin(a)), (.07, .94, w), (DP if i % 3 else FM) if k < 4 else FM, (0, -math.degrees(a), 0), NOCOL | (GALAXY if k >= 3 or i % 3 == 1 else 0))
    C('hips', (0, 2.6, 0), (.5, 3.6, .46), sk)
    s0 = len(m.boxes)
    B('arm_r', 'chest', (-.68, 6.42, 0)); B('fore_r', 'arm_r', (-.74, 5.55, 0)); B('hand_r', 'fore_r', (-.74, 4.7, .02))
    X('arm_r', (-.87, 5.55, -.14), (-.61, 6.46, .14), sk); C('arm_r', (-.84, 6.5, 0), (.5, .14, .6), G, (0, 0, 20), NOCOL); C('arm_r', (-1.02, 6.72, 0), (.6, .1, .5), G, (0, 0, -34), NOCOL); X('arm_r', (-.9, 5.85, -.17), (-.58, 6.0, .17), G)
    X('fore_r', (-.86, 4.72, -.13), (-.62, 5.6, .14), sk); X('fore_r', (-.89, 4.78, -.16), (-.59, 5.05, .17), G)
    for k in range(5): n = f'slv{k}_r'; B(n, 'fore_r' if k == 0 else f'slv{k-1}_r', (-.74, 5.3-k*.62, -.12)); C(n, (-.74, 5.0-k*.62, -.16), (.1, .68, .5+.12*k), FM if k < 2 else D0, None, NOCOL | (GALAXY if k >= 2 else 0))
    X('hand_r', (-.84, 4.42, -.11), (-.64, 4.74, .14), sk)
    for k in range(4): C('hand_r', (-.83+.06*k, 4.28, .07), (.05, .34, .07), sk, (-8, 0, (k-1.5)*5), NOCOL)
    C('hand_r', (-.6, 4.4, .14), (.05, .24, .06), sk, (-20, 0, 26), NOCOL)
    # six wings of frozen surf: grow with the second phase
    for wi, (y, rz, L, nf) in enumerate(((6.6, -46, 1.35, 9), (6.0, -8, 1.5, 9), (5.3, 30, 1.05, 7))):
        a, b = f'wa{wi}_r', f'wb{wi}_r'; B(a, 'chest', (-.35, y, -.5), (0, 0, rz)); B(b, a, (-.35-2.6*L, y, -.5), (0, 0, 18))
        X(a, (-.35-2.7*L, y-.12, -.62), (-.25, y+.14, -.38), G, None, NOCOL); X(b, (-.35-5.4*L, y-.09, -.6), (-.35-2.55*L, y+.1, -.4), G, None, NOCOL); C(a, (-.35-2.6*L, y, -.46), (.44, .44, .34), MB, (0, 0, 45), NOCOL); C(a, (-.35-2.6*L, y, -.3), (.22, .22, .16), GL, (0, 0, 45), NOCOL)
        for k in range(nf):
            t = k/(nf-1); fx = -.6-t*2.0*L; ln = (1.7+1.9*t)*L; C(a, (fx, y-.05-ln/2, -.56+.05*(k % 2)), (.42*L, ln, .05), FE if k % 2 else D0, (0, 0, -8*t), NOCOL | (0 if k % 2 else GALAXY))
            fx = -.35-2.7*L-t*2.6*L; ln = (3.7+1.7*math.sin(t*2.2))*L; an = -12-54*t; q = math.radians(an); C(b, (fx+math.sin(q)*ln/2, y-math.cos(q)*ln/2, -.56+.05*(k % 2)), (.46*L, ln, .05), FE if k % 3 else D0, (0, 0, an), NOCOL | (0 if k % 3 else GALAXY))
    m.mirror(s0)
    # scepter: a trident with a drop of the first sea
    B('scepter', 'hand_r', (-.74, 4.55, .05)); x, y = -.74, 4.55
    C('scepter', (x, y, .5), (.1, .1, 6.4), G); C('scepter', (x, y, 3.75), (.4, .4, .4), E, (45, 0, 45), NOCOL); C('scepter', (x, y, 4.7), (.09, .22, 1.7), G, None, NOCOL); C('scepter', (x, y, 5.5), (.05, .12, .6), GL, None, NOCOL)
    for q in (-1, 1): C('scepter', (x, y+q*.4, 3.95), (.09, .7, .16), G, (q*30, 0, 0), NOCOL); C('scepter', (x, y+q*.72, 4.7), (.09, .16, 1.2), G, (q*4, 0, 0), NOCOL); C('scepter', (x, y+q*.76, 5.4), (.05, .1, .4), GL, None, NOCOL)
    for i in range(16): a = i/16*2*math.pi; C('scepter', (x, y+.62*math.cos(a), 3.75+.62*math.sin(a)), (.07, .26, .07), G, (math.degrees(a), 0, 0), NOCOL)
    C('scepter', (x, y, -2.8), (.24, .24, .24), E, (45, 0, 45), NOCOL); B('blade_a', 'scepter', (x, y, 3.9)); B('blade_b', 'scepter', (x, y, 5.7))
    anims(m); return m

def anims(m):
    st = dict(torso=(2, 0, 0), chest=(2, 0, 0), head=(6, 0, 0), crown=(0, 0, 0), arm_r=(-22, 0, -22), fore_r=(-52, 0, 0), scepter=(-14, 0, 0), arm_l=(-20, 0, 30), fore_l=(-40, 0, 0), hand_l=(-20, 0, 0))
    c = Clips(m, st); P = c.P
    def sea(L, n=2, hair=(-6, 0, 0), dress=6, wings=0., amp=10, spin=1, k=1., tw=(0, 0)):
        d = {}
        for ci in range(7): d.update(chain_wave([f'hair{ci}{j}' for j in range(8)], L, n, (3.2*k, 0, 3.0*k), .55, (hair[0], 0, hair[2]+(ci-3)*3.2), .16, ci*.8))
        for i in range(12): a = i/12*2*math.pi; d.update(chain_wave([f'dr{i}{j}' for j in range(6)], L, n, (2.4*k*math.sin(a), 0, 2.4*k*math.cos(a)), .6, (-dress*math.sin(a), 0, dress*math.cos(a)), .2, i*.9))
        for s in ('_r', '_l'): d.update(chain_wave([f'slv{j}{s}' for j in range(5)], L, n, (6*k, 0, 4*k), .7, (10, 0, 0), .2))
        for wi, q in enumerate((1, .85, .7)):
            for s, g in (('_r', 1), ('_l', -1)):
                w = wings if not isinstance(wings, list) else None; fold = (1-(w if w is not None else 1))
                d[f'wa{wi}{s}'] = wave(L, n, (0, 0, g*amp*q), .35*wi, (0, g*-60*fold, g*(tw[0]*(1-wi)-fold*40*(1-wi)))); d[f'wb{wi}{s}'] = wave(L, n, (0, 0, g*amp*1.1*q), .35*wi+1., (0, 0, g*(tw[0]*.4)))
                sc = [(0, (max(w, .001),)*3)] if w is not None else wings
                d[f'wa{wi}{s}__s'] = [(0, (max(w, .001),)*3, 0), (L, (max(w, .001),)*3, 0)] if w is not None else [(t, (max(v, .001),)*3, e) for t, v, e in wings]
        d['halo'] = [(0, (0, 0, 0), 0), (L, (0, 0, 90*spin), 0)]; d['ring'] = [(0, (0, 0, 0), 0), (L, (0, 0, -180*spin), 0)]; return d
    fl = lambda L, n=1, a=.18, y=.6: wave(L, n, (0, a, 0), 0, (0, y, 0))
    pray = P(torso=(8, 0, 0), chest=(8, 0, 0), head=(22, 0, 0), arm_r=(-46, 34, 0), fore_r=(-84, 0, 0), scepter=(-20, 0, 0), arm_l=(-46, -34, 0), fore_l=(-84, 0, 0)); open_ = P(torso=(-6, 0, 0), chest=(-10, 0, 0), head=(-14, 0, 0), arm_r=(-20, 0, -84), fore_r=(-10, 0, 0), scepter=(-10, 0, 0), arm_l=(-20, 0, 84), fore_l=(-10, 0, 0)); sky = P(torso=(-6, 0, 0), chest=(-10, 0, 0), head=(-20, 0, 0), arm_r=(-168, 0, -10), fore_r=(-8, 0, 0), scepter=(80, 0, 0), arm_l=(-150, 0, 30), fore_l=(-20, 0, 0))
    # Phase two clips carry the suffix 2: same poses, wings open.
    for suf, W in (('', 0.), ('2', 1.)):
        kw = dict(wings=W, amp=9 if W else 0)
        c.seq('idle'+suf, 120, [(0, P()), (60, P(chest=(4, 0, 0), arm_r=(-18, 0, -26), arm_l=(-16, 0, 34), head=(2, 4, 2))), (120, P())], True, fl(120), sea(120, 2, **kw))
        c.seq('walk'+suf, 60, [(0, P(torso=(12, 0, 0), chest=(6, 0, 0), head=(-10, 0, 0))), (60, P(torso=(12, 0, 0), chest=(6, 0, 0), head=(-10, 0, 0)))], True, fl(60), sea(60, 1, (-22, 0, 0), -4, **kw))
    c.seq('spawn', 200, [(0, pray), (90, pray), (120, open_, 3), (172, open_), (200, P())], False, [(0, (0, 16, 0)), (90, (0, 3, 0), 3), (120, (0, 1.6, 0)), (200, (0, .6, 0))], sea(200, 4, (-14, 0, 0), 14, 0, 0, 2, 1.4))
    f0 = P(torso=(-2, -30, 0), chest=(0, -24, 0), head=(4, 50, 0), arm_r=(-86, -66, 0), fore_r=(-60, 0, 0), scepter=(80, 0, 0)); f1 = P(torso=(20, 28, 0), chest=(10, 22, 0), head=(-20, -46, 0), arm_r=(-94, 14, 0), fore_r=(0, 0, 0), scepter=(84, 0, 0), arm_l=(30, 0, 40)); s1 = P(torso=(10, 30, 0), chest=(6, 26, 0), head=(-8, -50, 0), arm_r=(-86, 52, 0), fore_r=(-4, 0, 0), scepter=(80, 0, 0), arm_l=(20, 0, 50)); dn = P(torso=(30, 0, 0), chest=(16, 0, 0), head=(-30, 0, 0), arm_r=(-66, 16, 0), fore_r=(-6, 0, 0), scepter=(36, 0, 0), arm_l=(-40, 0, 60))
    for suf, W in (('', 0.), ('2', 1.)):
        kw = dict(wings=W, amp=11 if W else 0)
        c.seq('trident'+suf, 86, [(0, P()), (14, f0), (19, f0), (23, s1, 2), (33, s1), (38, f0, 2), (46, f0), (50, f1, 2), (64, f1), (86, P())], False, None, sea(86, 3, (-10, 0, 0), 10, spin=1, k=1.6, **kw))
        c.seq('wave'+suf, 130, [(0, P()), (24, sky), (40, sky), (48, dn, 2), (70, dn), (84, sky), (92, dn, 2), (108, dn), (130, P())], False, None, sea(130, 4, (-10, 0, 0), 12, spin=2, k=1.5, **kw))
        c.seq('rain'+suf, 140, [(0, P()), (22, sky), (118, sky), (140, P())], False, [(0, (0, .6, 0)), (30, (0, 3.6, 0)), (118, (0, 4, 0)), (140, (0, .6, 0))], sea(140, 4, (-12, 0, 0), 12, spin=2, k=1.4, **kw))
        c.seq('bubble'+suf, 110, [(0, P()), (20, pray), (36, pray), (44, open_, 3), (90, open_), (110, P())], False, None, sea(110, 3, (-10, 0, 0), 14, spin=2, k=1.4, **kw))
        c.seq('beam'+suf, 150, [(0, P()), (26, f0), (44, f0), (50, dict(f1, chest=(10, -20, 0)), 2), (124, dict(f1, chest=(10, 44, 0)), 0), (150, P())], False, None, sea(150, 4, (-14, 0, 0), 10, spin=2, k=1.6, **kw))
    c.seq('ascend', 190, [(0, P()), (24, dict(pray, torso=(20, 0, 0), head=(36, 0, 0))), (80, dict(pray, torso=(24, 0, 0), head=(40, 0, 0))), (100, open_, 3), (160, open_), (190, P())], False, [(0, (0, .6, 0)), (30, (0, .2, 0)), (80, (0, .4, 0)), (100, (0, 5, 0), 3), (160, (0, 5.4, 0)), (190, (0, .6, 0))], sea(190, 5, (-16, 0, 0), 16, [(0, 0, 0), (84, 0, 0), (106, 1.1, 3), (120, 1, 1), (190, 1, 0)], 10, 4, 1.6))
    # Phase two and three
    c.seq('feathers', 120, [(0, P()), (22, open_), (100, open_), (120, P())], False, [(0, (0, .6, 0)), (24, (0, 3, 0)), (100, (0, 3.4, 0)), (120, (0, .6, 0))], sea(120, 4, (-12, 0, 0), 12, 1, 20, 2, 1.4))
    c.seq('dive', 96, [(0, P()), (20, sky), (34, dict(f0, torso=(30, -30, 0))), (42, dict(f1, torso=(66, 20, 0), head=(-60, -36, 0)), 2), (58, dict(f1, torso=(60, 20, 0), head=(-60, -36, 0))), (96, P())], False, None, sea(96, 3, (-34, 0, 0), -10, 1, 16, 2, 1.4, (26, 0)))
    c.seq('flood', 210, [(0, P()), (30, sky), (176, sky), (186, dn, 2), (196, dn), (210, P())], False, [(0, (0, .6, 0)), (40, (0, 7, 0)), (176, (0, 8, 0)), (186, (0, .4, 0), 2), (210, (0, .6, 0))], sea(210, 6, (-14, 0, 0), 14, 1, 14, 5, 1.6))
    c.seq('lances', 130, [(0, P()), (20, open_), (36, open_), (44, f1, 2), (56, open_), (72, open_), (80, f1, 2), (92, open_), (106, dn, 2), (130, P())], False, None, sea(130, 4, (-12, 0, 0), 10, 1, 14, 3, 1.5))
    c.seq('pact', 170, [(0, P()), (24, sky), (140, sky), (170, P())], False, [(0, (0, .6, 0)), (30, (0, 4, 0)), (140, (0, 4.6, 0)), (170, (0, .6, 0))], sea(170, 5, (-14, 0, 0), 14, 1, 16, 4, 1.4))
    kn = P(torso=(28, 0, 0), chest=(16, 0, 0), head=(34, 0, 0), arm_r=(-40, 0, -14), fore_r=(-20, 0, 0), scepter=(50, 0, 0), arm_l=(-60, 10, 10), fore_l=(-60, 0, 0))
    c.seq('stagger', 170, [(0, P(torso=(-24, 0, 0), head=(-26, 0, 0), arm_r=(10, 0, -80), arm_l=(10, 0, 80))), (16, kn, 2), (146, dict(kn, torso=(32, 0, 0))), (170, P())], False, [(0, (0, .6, 0)), (16, (0, -1.8, 0), 2), (146, (0, -1.8, 0)), (170, (0, .6, 0))], sea(170, 3, (6, 0, 0), 26, 0, 0, .4, .7))
    c.seq('stagger2', 170, [(0, P(torso=(-24, 0, 0), head=(-26, 0, 0), arm_r=(10, 0, -80), arm_l=(10, 0, 80))), (16, kn, 2), (146, dict(kn, torso=(32, 0, 0))), (170, P())], False, [(0, (0, .6, 0)), (16, (0, -1.8, 0), 2), (146, (0, -1.8, 0)), (170, (0, .6, 0))], sea(170, 3, (6, 0, 0), 26, 1, 5, .4, .7, (34, 0)))
    # ---- the longer fight: every blow has a pose of its own ----
    HI = lambda a, b, L, top=3.0: [(0, (0, .6, 0)), (a, (0, top, 0)), (b, (0, top+.3, 0)), (L, (0, .6, 0))]
    lh0 = P(torso=(-8, 34, 0), chest=(-10, 24, 0), head=(6, -50, 0), arm_l=(-172, 0, 22), fore_l=(-26, 0, 0), hand_l=(-40, 0, 0), arm_r=(24, 0, -44)); lh1 = P(torso=(34, -26, 0), chest=(18, -20, 0), head=(-28, 40, 0), arm_l=(-54, -14, 6), fore_l=(-4, 0, 0), hand_l=(-60, 0, 0), arm_r=(30, 0, -60))
    curl = P(torso=(26, 0, 0), chest=(22, 0, 0), head=(38, 0, 0), arm_r=(-104, 40, 0), fore_r=(-112, 0, 0), scepter=(-60, 0, 0), arm_l=(-104, -40, 0), fore_l=(-112, 0, 0)); burst = P(torso=(-14, 0, 0), chest=(-20, 0, 0), head=(-40, 0, 0), arm_r=(-24, 0, -104), fore_r=(-6, 0, 0), scepter=(-10, 0, 0), arm_l=(-24, 0, 104), fore_l=(-6, 0, 0))
    stab0 = P(torso=(-6, 0, 0), chest=(-8, 0, 0), head=(12, 0, 0), arm_r=(-150, 10, 0), fore_r=(-30, 0, 0), scepter=(150, 0, 0), arm_l=(-30, 0, 50)); stab1 = P(torso=(26, 0, 0), chest=(14, 0, 0), head=(-24, 0, 0), arm_r=(-52, 14, 0), fore_r=(-14, 0, 0), scepter=(156, 0, 0), arm_l=(10, 0, 70))
    back = P(torso=(-26, 0, 0), chest=(-18, 0, 0), head=(26, 0, 0), arm_r=(-60, 30, 0), fore_r=(-100, 0, 0), scepter=(60, 0, 0), arm_l=(-60, -30, 0), fore_l=(-100, 0, 0)); fly = P(torso=(62, 0, 0), chest=(14, 0, 0), head=(-66, 0, 0), arm_r=(60, 0, -24), fore_r=(-6, 0, 0), scepter=(-60, 0, 0), arm_l=(60, 0, 24), fore_l=(-6, 0, 0))
    tr = lambda p, a, b, q=5: [(a+i*4, dict(p, chest=tuple(v+(q if i % 2 else -q)*(k == 2) for k, v in enumerate(p['chest'])), head=tuple(v+(-q if i % 2 else q)*(k == 1) for k, v in enumerate(p['head']))), 0) for i in range((b-a)//4+1)]
    for suf, W in (('', 0.), ('2', 1.)):
        kw = dict(wings=W, amp=12 if W else 0)
        c.seq('tide'+suf, 58, [(0, P()), (13, curl), (20, curl), (24, open_, 2), (42, open_), (58, P())], False, HI(16, 24, 58, 1.4), sea(58, 2, (-8, 0, 0), 14, spin=1, k=1.7, **kw))
        c.seq('hand'+suf, 28, [(0, P()), (9, lh0), (12, lh0), (15, lh1, 2), (21, lh1), (28, P())], False, None, sea(28, 1, (-10, 0, 0), 12, spin=.5, k=1.6, **kw))
        c.seq('geyser'+suf, 78, [(0, P()), (12, stab0), (17, stab1, 2), (25, stab1), (34, stab0), (39, stab1, 2), (47, stab1), (54, stab0), (59, stab1, 2), (66, stab1), (78, P())], False, None, sea(78, 3, (-10, 0, 0), 10, spin=1, k=1.6, **kw))
        c.seq('charge'+suf, 48, [(0, P()), (16, back), (20, back), (23, fly, 2), (34, fly), (48, P())], False, None, sea(48, 2, (-40, 0, 0), -16, spin=1, k=1.6, tw=(30, 0), **kw))
        c.seq('scream'+suf, 78, [(0, P()), (13, curl), (20, curl), (24, burst, 2)]+tr(burst, 28, 62)+[(78, P())], False, HI(20, 60, 78, 1.6), sea(78, 3, (-20, 0, 0), 16, spin=2, k=2.0, **kw))
        c.seq('plunge'+suf, 60, [(0, P()), (6, curl), (13, sky, 2), (30, sky), (34, fly, 2), (44, dict(fly, torso=(46, 0, 0))), (60, P())], False, [(0, (0, .6, 0)), (6, (0, -.6, 0)), (14, (0, 26, 0), 2), (29, (0, 30, 0)), (34, (0, -.9, 0), 2), (44, (0, -.7, 0)), (60, (0, .6, 0))], sea(60, 2, (-26, 0, 0), -12, spin=2, k=1.8, tw=(26, 0), **kw))
        c.seq('vanish'+suf, 16, [(0, P()), (16, curl)], False, [(0, (0, .6, 0)), (16, (0, -1.6, 0))], sea(16, 1, (-6, 0, 0), 20, spin=1, k=1.6, **kw))
        c.seq('fan'+suf, 50, [(0, f0), (6, f0), (9, s1, 2), (14, f0, 2), (18, f1, 2), (23, f0, 2), (27, s1, 2), (31, lh0, 2), (35, lh1, 2), (42, lh1), (50, P())], False, None, sea(50, 2, (-12, 0, 0), 10, spin=2, k=1.8, **kw))
        c.seq('eruption'+suf, 90, [(0, P()), (14, stab0), (19, dict(stab1, arm_l=(-52, -14, 0), fore_l=(-14, 0, 0)), 2)]+tr(dict(stab1, arm_l=(-52, -14, 0)), 23, 71, 3)+[(90, P())], False, None, sea(90, 3, (-8, 0, 0), 16, spin=2, k=1.8, **kw))
        sway = [(24+i*20, dict(open_, torso=(18, (22 if i % 2 else -22), 0), chest=(14, 0, (10 if i % 2 else -10)), head=(8, 0, 0))) for i in range(6)]
        c.seq('whirl'+suf, 182, [(0, P())]+sway+[(144, curl), (152, curl), (156, burst, 2), (168, burst), (182, P())], False, HI(24, 150, 182, 3.4), sea(182, 9, (-12, 0, 0), 22, spin=8, k=2.0, **kw))
        c.seq('cast'+suf, 46, [(0, P()), (12, dict(lh0, torso=(-4, 14, 0))), (18, dict(open_, arm_l=(-96, 0, 10), fore_l=(0, 0, 0), hand_l=(-70, 0, 0)), 2), (32, dict(open_, arm_l=(-96, 0, 10), fore_l=(0, 0, 0), hand_l=(-70, 0, 0))), (46, P())], False, None, sea(46, 2, (-10, 0, 0), 10, spin=1, k=1.4, **kw))
        c.seq('lift'+suf, 120, [(0, dict(open_, head=(10, 0, 0))), (60, dict(open_, head=(4, 10, 4), arm_r=(-30, 0, -96), arm_l=(-30, 0, 96))), (120, dict(open_, head=(10, 0, 0)))], True, [(0, (0, 9, 0)), (60, (0, 10, 0)), (120, (0, 9, 0))], sea(120, 3, (-12, 0, 0), 20, .75 if not W else 1, 10, 3, 1.5))
    # Phase two on
    kw = dict(wings=1, amp=12)
    c.seq('sealed', 120, [(0, dict(curl, torso=(14, 0, 0))), (60, dict(curl, torso=(20, 0, 0), head=(44, 0, 0))), (120, dict(curl, torso=(14, 0, 0)))], True, [(0, (0, 3, 0)), (60, (0, 3.8, 0)), (120, (0, 3, 0))], sea(120, 3, (-8, 0, 0), 18, .8, 5, 3, 1.4, (-34, 0)))
    cross = dict(open_, arm_r=(-4, 0, -92), arm_l=(-4, 0, 92), torso=(0, 0, 0), chest=(-4, 0, 0), head=(-2, 0, 0))
    c.seq('stare', 206, [(0, P()), (16, curl), (28, cross, 2), (190, cross), (206, P())], False, HI(26, 190, 206, 3.0), sea(206, 6, (-12, 0, 0), 14, spin=6, k=1.6, **kw))
    pull = dict(sky, arm_l=(-164, 0, 16), torso=(-14, 0, 0))
    c.seq('ships', 150, [(0, P()), (16, pull), (28, dict(pull, torso=(4, 0, 0), arm_r=(-140, 0, -20), arm_l=(-140, 0, 20))), (40, pull), (58, pull), (66, dn, 2), (80, dn), (90, pull), (104, dn, 2), (122, dn), (150, P())], False, HI(20, 100, 150, 2.4), sea(150, 4, (-12, 0, 0), 12, spin=3, k=1.6, **kw))
    c.seq('fury', 124, [(0, P())]+tr(dict(curl, torso=(34, 0, 0)), 14, 82, 6)+[(84, dict(curl, torso=(40, 0, 0))), (90, burst, 2)]+tr(burst, 94, 110, 4)+[(124, P())], False, [(0, (0, .6, 0)), (20, (0, -.4, 0)), (84, (0, -.2, 0)), (90, (0, 5, 0), 2), (110, (0, 5, 0)), (124, (0, .6, 0))], sea(124, 5, (-10, 0, 0), 24, 1, 16, 8, 2.2))
    # Leaves for the next place: folds into light
    c.seq('leave', 130, [(0, P(torso=(-20, 0, 0), head=(-30, 0, 0), arm_r=(10, 0, -80), arm_l=(10, 0, 80))), (30, kn, 2), (76, dict(kn, head=(40, 0, 0))), (100, sky, 3), (130, sky)], False, [(0, (0, .6, 0)), (30, (0, -.6, 0), 2), (76, (0, -.4, 0)), (130, (0, 12, 0), 2)], sea(130, 4, (-14, 0, 0), 14, 1, 12, 5, 1.6))
    c.seq('death', 150, [(0, kn), (150, kn)], False, None, sea(150, 3, (6, 0, 0), 20, 1, 5, .4, .7))

if __name__ == '__main__':
    from view import run
    run('ismare', build, (5, 6.6, 14), (0, 5.2, 0), dense=2048)
