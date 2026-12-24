from rig import *
from ismare import marble, SKIN, GOLD, DEEP, FOAM

def build():
    """The deity among the stars. The origin is the middle of the platform; she stands behind it, facing +Z."""
    m = Rig('titan', 3.2); m.mat = 'cosmos'
    sk = marble(ramp(*SKIN), hexc('9aa9d6')); sk2 = metal(ramp(*SKIN), None, mid=.75); G = metal(ramp(*GOLD), None, groove=2, mid=.58); GG = metal(ramp(*GOLD), None, groove=3, mid=.5, glow=hexc('fff1b0')); D = cloth(ramp(*DEEP), ramp(*GOLD), 9, hexc('bfeaff'), 2)
    E = glowm('6fcfff', 'ffffff', .4); GL = glowm('ffd36b', 'fffbe6', .3); IR = glowm('ff8a1e', 'ffd45a', .3); DK = metal(ramp('0a0c1c', '141833', '232a52'), None); LIP = metal(ramp('7a3658', 'a85a7c', 'd18ba6'), None, mid=.6); SEAL = glowm('ff6fae', 'ffffff', .35); FE = feather(ramp(*FOAM), '9fe0ff', .3)
    B, X, C = m.bone, m.box, m.cbox; Z = -66
    B('root', None, (0, 0, 0)); B('bust', 'root', (0, -34, Z)); B('head', 'bust', (0, 30, Z+2)); B('halo', 'bust', (0, 40, Z-16)); B('ring', 'halo', (0, 40, Z-19)); B('core', 'bust', (0, 10, Z+13))
    # bust: marble shoulders over a gown of night
    X('bust', (-15, -2, Z-9), (15, 22, Z+8), sk); X('bust', (-13, -30, Z-8), (13, 0, Z+7), D, None, GALAXY); X('bust', (-22, -64, Z-13), (22, -28, Z+12), D, None, GALAXY); X('bust', (-17, 0, Z-10), (17, 9, Z+11), D); X('bust', (-17.6, 8, Z-10.6), (17.6, 10.4, Z+11.8), G)
    C('core', (0, 10, Z+13), (6, 6, 3), SEAL, (0, 0, 45), NOCOL); C('core', (0, 10, Z+12.2), (9, 9, 2.4), G, (0, 0, 45), NOCOL)
    X('bust', (-5, 20, Z-4.5), (5, 32, Z+5), sk); X('bust', (-6, 23, Z-5.5), (6, 25.6, Z+6), G)
    for sx in (-1, 1):
        C('bust', (sx*20, 17, Z), (13, 11, 14), sk, (0, 0, -sx*22)); C('bust', (sx*25, 20, Z), (17, 3, 17), G, (0, 0, -sx*30)); C('bust', (sx*29, 25, Z), (15, 2.4, 12), GG, (0, 0, sx*34)); C('bust', (sx*9, 15, Z+8.6), (15, 1.6, 1.6), G, (0, 0, sx*28), NOCOL)
        for k in range(5): C('bust', (sx*(27+2.4*k), 6-9*k, Z-1), (11+k, 11, 11+k), D, (0, 0, sx*14), GALAXY | NOCOL)
    # head
    X('head', (-9.5, 31, Z-8), (9.5, 53, Z+10), sk2); X('head', (-7.5, 28.6, Z+1), (7.5, 34, Z+10.4), sk2); X('head', (-4.6, 27.6, Z+4), (4.6, 31, Z+11), sk2); C('head', (0, 40.6, Z+11.2), (2.6, 7.6, 3), sk2); C('head', (0, 38, Z+12), (3.6, 2, 2.6), sk2)
    X('head', (-9.7, 44.6, Z+9.4), (9.7, 53.2, Z+11), sk2); C('head', (0, 33.5, Z+10.8), (6.4, 1.1, 1.2), LIP, None, NOCOL); C('head', (0, 32.4, Z+10.6), (4.4, 1.0, 1.2), LIP, None, NOCOL)
    B('brow', 'head', (0, 49, Z+11)); C('brow', (0, 49, Z+11.6), (4.2, 4.2, 1.6), SEAL, (0, 0, 45), NOCOL); C('brow', (0, 49, Z+11.2), (6, 6, 1.4), G, (0, 0, 45), NOCOL)
    for sx, s in ((-1, 'r'), (1, 'l')):
        X('head', (sx*2.2, 40.6, Z+9.8), (sx*8, 44.8, Z+10.3), DK, None, NOCOL)
        B(f'iris_{s}', 'head', (sx*5.1, 42.6, Z+10.4)); C(f'iris_{s}', (sx*5.1, 42.6, Z+10.5), (4.0, 3.8, .5), IR, None, NOCOL); C(f'iris_{s}', (sx*5.1, 42.6, Z+10.8), (1.0, 3.4, .3), DK, None, NOCOL)
        B(f'lid_{s}', 'head', (sx*5.1, 45, Z+10)); X(f'lid_{s}', (sx*1.9, 40.4, Z+10.9), (sx*8.4, 45.2, Z+11.6), sk2, None, NOCOL); C(f'lid_{s}', (sx*5.1, 40.5, Z+11.4), (6.6, .7, .9), G, None, NOCOL)
        C('head', (sx*5.2, 46.4, Z+11.3), (6.4, .9, .9), G, (0, 0, -sx*7), NOCOL); C('head', (sx*5.6, 36.4, Z+10.6), (.8, 8.4, .5), E, None, NOCOL); C('head', (sx*10.3, 39, Z+1), (1.6, 9, 4), G, None, NOCOL); C('head', (sx*10.6, 32, Z+1), (1.6, 4, 1.6), GL, (0, 0, 45), NOCOL)
    X('head', (-10.6, 51, Z-9), (10.6, 54.6, Z+11.6), G)
    B('crown', 'head', (0, 54, Z))
    for i in range(13):
        a = math.radians(-78+13*i); L = 34-3.4*abs(i-6); r = 10+L/2; C('crown', (r*math.sin(a), 48+r*math.cos(a), Z-2), (2.2, L, 1.6), G if i % 2 == 0 else E, (0, 0, -math.degrees(a)), NOCOL)
        if i % 2 == 0: C('crown', ((12+L)*math.sin(a), 48+(12+L)*math.cos(a), Z-2), (3.4, 3.4, 1.8), GL, (0, 0, 45-math.degrees(a)), NOCOL)
    # halo and planetary rings
    for R, n, w, st in ((42, 44, 1.6, E), (48, 48, 3, G)):
        for i in range(n): a = i/n*2*math.pi; C('halo', (R*math.cos(a), 40+R*math.sin(a), Z-16), (w, 2*math.pi*R/n*1.05, 1.6), st, (0, 0, math.degrees(a)), NOCOL)
    for i in range(48):
        if i % 12 in (0, 1): continue
        a = i/48*2*math.pi; R = 64; C('ring', (R*math.cos(a), 40+R*math.sin(a), Z-19), (5, 8.6, 2.4), GG if i % 2 else sk, (0, 0, math.degrees(a)), NOCOL)
        if i % 6 == 3: C('ring', ((R+11)*math.cos(a), 40+(R+11)*math.sin(a), Z-19), (15, 1.8, 1.6), G, (0, 0, math.degrees(a)), NOCOL); C('ring', ((R+20)*math.cos(a), 40+(R+20)*math.sin(a), Z-19), (4, 4, 2), E, (0, 0, 45+math.degrees(a)), NOCOL)
    # hair
    for ci in range(9):
        q = (ci-4)/4; x = 9.5*q; z = Z-7+3.2*abs(q); par = 'head'
        for k in range(9): n = f'hair{ci}{k}'; y = 50-k*10.5; B(n, par, (x, y, z)); par = n; w = 5.4+1.6*math.sin(k*1.1+ci); C(n, (x, y-5.2, z-1), (w, 11.4, 2.6), D, None, GALAXY | NOCOL)
    # wings of night, three on each side
    s0 = len(m.boxes)
    for wi, (y, rz, L) in enumerate(((22, -44, 1.15), (14, -8, 1.25), (4, 28, .95))):
        a, b = f'wa{wi}_r', f'wb{wi}_r'; B(a, 'bust', (-12, y, Z-13), (0, 0, rz)); B(b, a, (-12-38*L, y, Z-13), (0, 0, 20))
        X(a, (-12-39*L, y-1.6, Z-14), (-10, y+1.8, Z-11), G, None, NOCOL); X(b, (-12-78*L, y-1.2, Z-14), (-12-37*L, y+1.4, Z-11), G, None, NOCOL); C(a, (-12-38*L, y, Z-11.6), (6, 6, 4), GL, (0, 0, 45), NOCOL)
        for k in range(8):
            t = k/7; fx = -14-t*32*L; ln = (24+24*t)*L; C(a, (fx, y-1-ln/2, Z-13+.7*(k % 2)), (6.4*L, ln, .8), FE if k % 2 else D, (0, 0, -8*t), NOCOL | (0 if k % 2 else GALAXY)); fx = -12-39*L-t*37*L; ln = (52+24*math.sin(t*2.2))*L; an = -12-52*t; q = math.radians(an); C(b, (fx+math.sin(q)*ln/2, y-math.cos(q)*ln/2, Z-13+.7*(k % 2)), (7*L, ln, .8), FE if k % 3 else D, (0, 0, an), NOCOL | (0 if k % 3 else GALAXY))
    # hands: each one is free, joined to her by a sleeve of stars. Palm down, fingers towards +Z.
    hx, hy, hz = -36, 14, -26
    B('hand_r', 'root', (hx, hy, hz)); B('palm_r', 'hand_r', (hx, hy, hz))
    X('palm_r', (hx-6, hy-2, hz-6), (hx+6, hy+2.4, hz+6), sk2); X('palm_r', (hx-5, hy-2.4, hz-12), (hx+5, hy+2.8, hz-5), sk2); X('palm_r', (hx-5.8, hy-3.2, hz-14), (hx+5.8, hy+3.6, hz-10), G); C('palm_r', (hx, hy+3.9, hz-12), (3.4, 1.6, 3.4), GL, (0, 45, 0), NOCOL)
    B('seal_r', 'palm_r', (hx, hy+2.6, hz)); C('seal_r', (hx, hy+2.9, hz), (4.6, 1.2, 4.6), SEAL, (0, 45, 0), NOCOL); C('seal_r', (hx, hy+2.6, hz), (6.6, 1, 6.6), G, (0, 45, 0), NOCOL)
    for f, (x, L) in enumerate(((-4.6, 8), (-1.6, 9.6), (1.5, 9), (4.5, 7))):
        par = 'palm_r'
        for k in range(3): n = f'f{f}{k}_r'; l = L*(.44, .33, .26)[k]; z = hz+5.6+L*(0, .44, .77)[k]; B(n, par, (hx+x, hy+.4, z)); par = n; w = 2.7-.35*k; X(n, (hx+x-w/2, hy+.4-w/2, z-.3), (hx+x+w/2, hy+.4+w/2, z+l), sk2); 
        X(par, (hx+x-.8, hy+.9, z+l-.6), (hx+x+.8, hy+1.5, z+l+1.6), G, None, NOCOL)
    par = 'palm_r'
    for k in range(2): n = f'th{k}_r'; z = hz-2+k*3.6; B(n, par, (hx+6+k*2.6, hy-.4, z), (0, 36, 0) if k == 0 else None); par = n; C(n, (hx+6.4+k*2.6, hy-.4, z+2), (2.9, 2.9, 4.6), sk2)
    par = 'hand_r'
    for k in range(6): n = f'slv{k}_r'; z = hz-13-k*8; B(n, par, (hx, hy, z)); par = n; w = 11+2.6*k; C(n, (hx, hy-.5*k, z-4), (w, w*.8, 9), D, (0, 0, 8*k), GALAXY | NOCOL)
    m.mirror(s0); anims(m); return m

def anims(m):
    SH = ('_r', '_l')
    def fing(s, curl, spread=0, thumb=0): return {**{f'f{f}{k}{s}': (curl*(1, 1.1, .9)[k], (f-1.5)*spread*(1 if k == 0 else 0)*(1 if s == '_r' else -1), 0) for f in range(4) for k in range(3)}, f'th0{s}': (0, thumb*(1 if s == '_r' else -1), 0)}
    st = {**{f'lid_{s}__p': (0, 0, 0) for s in 'rl'}}
    base = dict(bust=(0, 0, 0), head=(0, 0, 0), hand_r=(-18, 8, 10), hand_l=(-18, -8, -10), palm_r=(0, 0, 0), palm_l=(0, 0, 0)); base.update(fing('_r', 12, 3)); base.update(fing('_l', 12, 3))
    c = Clips(m, base, 'bust'); P = c.P
    HP = (0, 0, 0)
    def ex(L, n=2, k=1., wind=(4, 0, 0), wing=0., amp=7, spin=1, lid=4.2, lids=None, hr=None, hl=None, hrot=None):
        """hr and hl: position tracks of the hands, as offsets from their rest place."""
        d = {}
        for ci in range(9): d.update(chain_wave([f'hair{ci}{j}' for j in range(9)], L, n, (2.6*k, 0, 2.8*k), .55, (wind[0], 0, (ci-4)*3.4), .12, ci*.7))
        for wi, q in enumerate((1, .85, .7)):
            for s, g in (('_r', 1), ('_l', -1)): d[f'wa{wi}{s}'] = wave(L, n, (0, 0, g*amp*q), .4*wi, (0, 0, g*wing*(1-wi))); d[f'wb{wi}{s}'] = wave(L, n, (0, 0, g*amp*q), .4*wi+1, (0, 0, g*wing*.4))
        d['halo'] = [(0, (0, 0, 0), 0), (L, (0, 0, 24*spin), 0)]; d['ring'] = [(0, (0, 0, 0), 0), (L, (0, 0, -54*spin), 0)]
        for s in SH: d.update(chain_wave([f'slv{j}{s}' for j in range(6)], L, n, (3*k, 3*k, 0), .6, (-7, 0, 0), .15))
        for s in 'rl': d[f'lid_{s}__p'] = [(q[0], (0, q[1], 0), *q[2:]) for q in (lids or [(0, lid), (L, lid)])]
        fr = lambda p: wave(L, n, (.8, 1.6, .8), p)
        d['hand_r__p'] = hr or fr(0); d['hand_l__p'] = hl or fr(1.4); return d
    bob = lambda L: wave(L, 1, (0, 1.2, 0))
    c.seq('idle', 160, [(0, P()), (80, P(head=(4, 5, 2), bust=(1, 0, 0))), (160, P())], True, bob(160), ex(160))
    up = P(head=(-8, 0, 0), bust=(-3, 0, 0), hand_r=(-70, 10, 20), hand_l=(-70, -10, -20)); up.update(fing('_r', 4, 8)); up.update(fing('_l', 4, 8))
    c.seq('spawn', 240, [(0, P(head=(30, 0, 0), bust=(12, 0, 0))), (110, P(head=(26, 0, 0), bust=(10, 0, 0))), (150, up, 3), (206, up), (240, P())], False, [(0, (0, -110, -30)), (120, (0, -4, 0), 3), (240, (0, 0, 0))], ex(240, 3, 1.4, spin=4, amp=5, lids=[(0, 0), (128, 0), (140, 4.2, 3), (240, 4.2)], hr=[(0, (-20, -70, 0)), (90, (-20, -70, 0)), (140, (0, 26, 0), 3), (200, (0, 26, 0)), (240, (0, 0, 0))], hl=[(0, (20, -70, 0)), (90, (20, -70, 0)), (140, (0, 26, 0), 3), (200, (0, 26, 0)), (240, (0, 0, 0))]))
    # A hand falls on the platform (its middle is the origin) and stays: hr offsets bring (-36, 14, -26) to the target.
    fist = lambda s, q: fing(s, q)
    rise = lambda s: (0, 34, 16)
    for s, sg in (('_r', 1), ('_l', -1)):
        H = 'hand'+s; O = 'hand'+('_l' if s == '_r' else '_r'); lift = P(head=(8, -8*sg, 0), **{H: (-50, 0, 0)}); lift.update(fing(s, 2, 10)); dn = P(head=(20, -10*sg, 0), bust=(8, 4*sg, 0), **{H: (0, 0, 0)}); dn.update(fing(s, 3, 9))
        k = 'hr' if s == '_r' else 'hl'; T = lambda x, y, z: (sg*x, y, z)
        c.seq('slam'+s, 170, [(0, P()), (26, lift), (42, lift), (48, dn, 2), (140, dn), (170, P())], False, bob(170), ex(170, 2, 1.2, **{k: [(0, (0, 0, 0)), (28, T(26, 34, 24)), (42, T(27, 37, 25)), (48, T(27, -11, 27), 2), (140, T(27, -11, 27)), (170, (0, 0, 0))]}))
        sw = P(head=(18, 16*sg, 0), **{H: (0, -70*sg, -30*sg)}); sw.update(fing(s, 6, 2)); s2 = P(head=(18, -16*sg, 0), bust=(6, 0, 0), **{H: (0, -78*sg, -34*sg)}); s2.update(fing(s, 6, 2))
        c.seq('sweep'+s, 120, [(0, P()), (30, sw), (44, sw), (68, s2, 0), (84, s2), (120, P())], False, bob(120), ex(120, 2, 1.3, **{k: [(0, (0, 0, 0)), (30, T(-14, -7, 30)), (44, T(-18, -7, 30)), (68, T(88, -7, 30), 0), (84, T(92, 6, 26)), (120, (0, 0, 0))]}))
        fl = P(bust=(5, 6*sg, 0), head=(20, 14*sg, 10), **{H: (20, 0, 60*sg)}); fl.update(fing(s, 26))
        c.seq('hurt'+s, 80, [(0, dn), (12, P(head=(-22, 14*sg, 14), bust=(-6, 0, 0), **{H: (-60, 0, 50*sg)}), 3), (50, fl), (80, P())], False, bob(80), ex(80, 2, 1.6, lids=[(0, 4.2), (8, .8), (50, .8), (80, 4.2)], **{k: [(0, T(27, -11, 27)), (14, T(-6, 26, 0), 3), (50, T(-8, -6, -10)), (80, (0, 0, 0))]}))
    cl0 = P(hand_r=(0, 0, 84), hand_l=(0, 0, -84), head=(10, 0, 0)); cl0.update(fing('_r', 2)); cl0.update(fing('_l', 2))
    c.seq('clap', 120, [(0, P()), (30, cl0), (46, cl0), (52, cl0), (78, cl0), (120, P())], False, bob(120), ex(120, 2, 1.4, hr=[(0, (0, 0, 0)), (30, (-14, -2, 24)), (46, (-20, -2, 24)), (52, (33.4, -2, 24), 2), (78, (33.4, -2, 24)), (120, (0, 0, 0))], hl=[(0, (0, 0, 0)), (30, (14, -2, 24)), (46, (20, -2, 24)), (52, (-33.4, -2, 24), 2), (78, (-33.4, -2, 24)), (120, (0, 0, 0))]))
    gz = P(head=(22, 0, 0), bust=(8, 0, 0))
    c.seq('gaze', 170, [(0, P()), (24, P(head=(-10, 0, 0))), (40, dict(gz, head=(24, -18, 0))), (60, dict(gz, head=(24, -18, 0))), (100, dict(gz, head=(24, 18, 0)), 0), (140, dict(gz, head=(24, -18, 0)), 0), (170, P())], False, bob(170), ex(170, 2, 1.2, lids=[(0, 4.2), (20, 0), (38, 0), (46, 5, 3), (170, 4.2)]))
    pick = P(hand_r=(-90, 0, 0), head=(-6, -12, 0)); pick.update(fing('_r', 30)); th = P(hand_r=(20, 0, 0), head=(16, 8, 0), bust=(6, 0, 0)); th.update(fing('_r', 4, 8))
    c.seq('planets', 170, [(0, P()), (24, pick), (40, pick), (48, th, 2), (62, pick), (78, pick), (86, th, 2), (100, pick), (116, pick), (124, th, 2), (170, P())], False, bob(170), ex(170, 2, 1.4, hr=[(0, (0, 0, 0)), (24, (-6, 40, 6)), (40, (-6, 44, 4)), (48, (6, 6, 14), 2), (62, (-6, 40, 6)), (78, (-6, 44, 4)), (86, (6, 6, 14), 2), (100, (-6, 40, 6)), (116, (-6, 44, 4)), (124, (6, 6, 14), 2), (170, (0, 0, 0))]))
    c.seq('stars', 190, [(0, P()), (26, up), (164, up), (190, P())], False, bob(190), ex(190, 4, 1.8, spin=5, amp=11, hr=[(0, (0, 0, 0)), (26, (-8, 34, 4)), (95, (4, 40, 4)), (164, (-8, 34, 4)), (190, (0, 0, 0))], hl=[(0, (0, 0, 0)), (26, (8, 34, 4)), (95, (-4, 40, 4)), (164, (8, 34, 4)), (190, (0, 0, 0))]))
    c.seq('host', 130, [(0, P()), (30, up), (100, up), (130, P())], False, bob(130), ex(130, 3, 1.4, spin=3, hr=[(0, (0, 0, 0)), (30, (10, 6, 10)), (100, (10, 8, 10)), (130, (0, 0, 0))], hl=[(0, (0, 0, 0)), (30, (-10, 6, 10)), (100, (-10, 8, 10)), (130, (0, 0, 0))]))
    c.seq('nova', 280, [(0, P()), (40, P(hand_r=(-40, 40, 60), hand_l=(-40, -40, -60), head=(14, 0, 0), bust=(4, 0, 0))), (236, P(hand_r=(-40, 40, 60), hand_l=(-40, -40, -60), head=(16, 0, 0), bust=(6, 0, 0))), (246, dict(up, head=(-20, 0, 0)), 3), (280, P())], False, bob(280), ex(280, 6, 1.8, spin=9, amp=9, lids=[(0, 4.2), (30, 1), (230, 1), (244, 5.4, 3), (280, 4.2)], hr=[(0, (0, 0, 0)), (40, (20, 26, 8)), (236, (24, 28, 8)), (246, (-20, 34, 0), 3), (280, (0, 0, 0))], hl=[(0, (0, 0, 0)), (40, (-20, 26, 8)), (236, (-24, 28, 8)), (246, (20, 34, 0), 3), (280, (0, 0, 0))]))
    # ---- the longer fight ----
    wide = P(head=(12, 0, 0), bust=(5, 0, 0), hand_r=(-30, 30, 30), hand_l=(-30, -30, -30)); wide.update(fing('_r', 6, 8)); wide.update(fing('_l', 6, 8))
    aimp = lambda y: dict(wide, head=(26, y, 0), bust=(10, y*.3, 0))
    c.seq('rays', 128, [(0, P()), (18, aimp(0)), (30, aimp(-14)), (46, aimp(12)), (62, aimp(-8)), (78, aimp(16)), (94, aimp(-12)), (108, aimp(0)), (128, P())], False, bob(128), ex(128, 2, 1.4, spin=3, lids=[(0, 4.2), (12, 1), (24, 5.4, 3), (128, 4.2)], hr=[(0, (0, 0, 0)), (20, (-12, 10, 6)), (108, (-12, 10, 6)), (128, (0, 0, 0))], hl=[(0, (0, 0, 0)), (20, (12, 10, 6)), (108, (12, 10, 6)), (128, (0, 0, 0))]))
    judge = P(head=(18, 0, 0), bust=(6, 0, 0), hand_r=(-84, 0, 0), hand_l=(10, -20, -20)); judge.update(fing('_r', 1, 10)); jd = P(head=(24, 0, 0), bust=(10, 0, 0), hand_r=(0, 0, 0), hand_l=(10, -20, -20)); jd.update(fing('_r', 3, 9))
    c.seq('judge', 176, [(0, P()), (24, judge), (126, judge), (134, jd, 2), (152, jd), (176, P())], False, bob(176), ex(176, 3, 1.4, spin=5, amp=8, lids=[(0, 4.2), (20, 2), (120, 2), (132, 5.4, 3), (176, 4.2)], hr=[(0, (0, 0, 0)), (24, (2, 36, 2)), (126, (2, 40, 0)), (134, (6, 10, 8), 2), (152, (6, 10, 8)), (176, (0, 0, 0))]))
    # Holds the burning rock over the platform until somebody breaks it.
    hold = dict(up, head=(4, 0, 0), bust=(2, 0, 0))
    c.seq('ember', 160, [(0, hold), (80, dict(hold, head=(8, 4, 2))), (160, hold)], True, bob(160), ex(160, 3, 1.8, spin=4, amp=10, hr=[(0, (8, 44, 10)), (80, (10, 48, 10)), (160, (8, 44, 10))], hl=[(0, (-8, 44, 10)), (80, (-10, 48, 10)), (160, (-8, 44, 10))]))
    # Her heart lies open on the platform and both hands fail to reach it.
    offer = P(bust=(16, 0, 0), head=(18, 0, 0), hand_r=(-14, 34, 20), hand_l=(-14, -34, -20)); offer.update(fing('_r', 24, 4)); offer.update(fing('_l', 24, 4)); pain = dict(offer, head=(-16, 6, 8), bust=(8, 0, 0))
    c.seq('bare', 180, [(0, P(head=(-24, 0, 0), bust=(-8, 0, 0))), (16, pain, 2), (40, offer), (90, dict(offer, head=(14, -5, -4))), (150, offer), (164, pain), (180, P())], False, [(0, (0, 0, 0)), (20, (0, -8, 8), 2), (150, (0, -8, 8)), (180, (0, 0, 0))], ex(180, 4, 1.2, spin=1, amp=5, lids=[(0, 4.2), (10, .6), (40, 1.6), (150, 1.6), (180, 4.2)], hr=[(0, (0, 0, 0)), (30, (-4, 8, 22)), (150, (-4, 10, 22)), (180, (0, 0, 0))], hl=[(0, (0, 0, 0)), (30, (4, 8, 22)), (150, (4, 10, 22)), (180, (0, 0, 0))]))
    # The end: she has stopped fighting and listens.
    still = dict(offer, bust=(22, 0, 0), head=(20, 0, 0)); 
    c.seq('silence', 160, [(0, still), (80, dict(still, head=(23, 2, 2), bust=(23, 0, 0))), (160, still)], True, [(0, (0, -10, 8)), (80, (0, -11, 8)), (160, (0, -10, 8))], ex(160, 1, .5, spin=.3, amp=2, lids=[(0, .9), (80, .5), (160, .9)], hr=[(0, (-2, 2, 26)), (80, (-2, 3, 26)), (160, (-2, 2, 26))], hl=[(0, (2, 2, 26)), (80, (2, 3, 26)), (160, (2, 2, 26))]))
    # Both hands broken: she bows until the seal of the brow rests on the edge of the platform.
    bow = P(bust=(44, 0, 0), head=(-2, 0, 0), hand_r=(10, 0, 0), hand_l=(10, 0, 0)); bow.update(fing('_r', 16)); bow.update(fing('_l', 16))
    c.seq('stagger', 330, [(0, P(head=(-26, 0, 0), bust=(-8, 0, 0))), (30, bow, 2), (150, dict(bow, head=(0, 3, 2))), (280, bow), (330, P())], False, [(0, (0, 0, 0)), (30, (0, -13, -21), 2), (280, (0, -13, -21)), (330, (0, 0, 0))], ex(330, 4, .7, spin=.5, lids=[(0, 4.2), (20, 0), (270, 0), (310, 4.2)], hr=[(0, (0, 0, 0)), (30, (0, -13, 14), 2), (280, (0, -13, 14)), (330, (0, 0, 0))], hl=[(0, (0, 0, 0)), (30, (0, -13, 14), 2), (280, (0, -13, 14)), (330, (0, 0, 0))]))
    c.seq('death', 340, [(0, bow), (60, bow), (120, P(head=(-18, 0, 0), bust=(-4, 0, 0), hand_r=(-60, 0, 20), hand_l=(-60, 0, -20))), (250, P(head=(-30, 0, 0), bust=(-8, 0, 0), hand_r=(-80, 0, 30), hand_l=(-80, 0, -30))), (340, P(head=(-36, 0, 0), bust=(-10, 0, 0), hand_r=(-80, 0, 30), hand_l=(-80, 0, -30)))], False, [(0, (0, -13, -21)), (60, (0, -13, -21)), (120, (0, 0, 0)), (250, (0, 6, -10)), (340, (0, 16, -40), 2)], ex(340, 5, 1.6, spin=6, amp=10, lids=[(0, 0), (90, 0), (120, 4.2), (250, 4.2), (300, 0)], hr=[(0, (0, -13, 14)), (60, (0, -13, 14)), (120, (0, 10, 0)), (340, (-20, 30, -30))], hl=[(0, (0, -13, 14)), (60, (0, -13, 14)), (120, (0, 10, 0)), (340, (20, 30, -30))]))

if __name__ == '__main__':
    from view import run
    run('titan', build, (18, 12, 62), (0, 20, -40), dense=2048)
