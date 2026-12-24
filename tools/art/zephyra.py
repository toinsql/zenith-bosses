from rig import *

def build():
    m = Rig('zephyra', 17); m.mat = 'storm'
    pearl = ramp('6d7f93', '94a8ba', 'bccbd8', 'dde7ee', 'f4f9fc', 'ffffff'); teal = ramp('0d2b3a', '15485a', '1f6d80', '34979f', '62c3bd', 'b5efe0'); gold = ramp('4a3412', '7d5d22', 'b68f3d', 'e2c36c', 'fcedb4')
    skin = ramp('5b7793', '7f9db6', 'a7c1d3', 'cbdfe9', 'eaf5f9'); night = ramp('0a1220', '121f35', '1c3050', '2a4870', '416a98')
    bolt = hexc('bfe9ff'); F1 = feather(pearl, '8fe4ff', .2); F2 = feather(teal, '9fe8e0', .12); F3 = feather(night, '6fd0ff', .3)
    P = metal(pearl, gold, mid=.66, groove=2); PG = metal(pearl, gold, mid=.62, groove=2, glow=bolt); G = metal(gold, None, groove=1, mid=.55); SK = metal(skin, None, mid=.62); CL = cloth(teal, gold, 6, hexc('b5efe0'), 2); CN = cloth(night, gold, 5, bolt, 2)
    E = glowm('55c8ff', 'ffffff', .25); EYE = glowm('d8f6ff', 'ffffff', .1); CORE = glowm('8fe4ff', 'ffffff', .3)
    B, X, C = m.bone, m.box, m.cbox
    B('root', None, (0, 0, 0)); B('hips', 'root', (0, 4.2, 0)); B('torso', 'hips', (0, 4.4, 0)); B('chest', 'torso', (0, 5.0, 0)); B('neck', 'chest', (0, 5.95, 0)); B('head', 'neck', (0, 6.15, .04)); B('halo', 'head', (0, 6.75, -.45))
    # body
    X('hips', (-.44, 3.9, -.3), (.44, 4.45, .3), CL); X('hips', (-.52, 4.2, -.36), (.52, 4.42, .36), G); C('hips', (0, 4.3, .4), (.34, .34, .12), CORE, (0, 0, 45), NOCOL)
    X('torso', (-.32, 4.4, -.24), (.32, 5.05, .24), SK); X('torso', (-.36, 4.42, -.27), (.36, 4.7, .27), P); 
    X('chest', (-.5, 5.0, -.32), (.5, 5.9, .3), P); X('chest', (-.42, 5.15, .26), (.42, 5.66, .48), PG); C('chest', (0, 5.5, .5), (.26, .26, .12), CORE, (0, 0, 45), NOCOL); C('chest', (0, 5.5, .47), (.42, .42, .08), G, (0, 0, 45), NOCOL); X('chest', (-.6, 5.78, -.36), (.6, 5.96, .36), G)
    for sx in (-1, 1): C('chest', (sx*.34, 6.12, -.2), (.12, .5, .4), P, (0, 0, -sx*20), NOCOL)
    X('neck', (-.13, 5.9, -.12), (.13, 6.25, .14), SK)
    # head: smooth mask, swept crown and long hair of cloud
    X('head', (-.27, 6.2, -.26), (.27, 6.78, .28), SK); X('head', (-.29, 6.42, .2), (.29, 6.82, .32), P); X('head', (-.31, 6.7, -.3), (.31, 6.9, .34), G)
    for sx in (-1, 1): C('head', (sx*.13, 6.5, .33), (.17, .05, .04), EYE, (0, 0, sx*14), NOCOL); C('head', (sx*.33, 6.5, 0), (.1, .34, .3), G, (0, 0, -sx*8), NOCOL)
    C('head', (0, 6.4, .3), (.05, .34, .05), G, None, NOCOL)
    for i in range(7):
        a = math.radians(-66+22*i); L = (1.5 if i == 3 else 1.15-.12*abs(i-3)); r = .42+L/2; C('head', (r*math.sin(a), 6.62+r*math.cos(a), -.08), (.1, L, .08), G if i % 2 else E, (0, 0, -math.degrees(a)), NOCOL)
    n = 20
    for i in range(n):
        a = i/n*2*math.pi; k = .5-.5*math.sin(a); C('halo', (1.0*math.cos(a), 6.75+1.0*math.sin(a), -.45), (.05+.08*k, .34, .05), E if i % 5 else G, (0, 0, math.degrees(a)), NOCOL)
    for ci, (x, w) in enumerate(((-.2, .3), (0, .36), (.2, .3))):
        par = 'head'
        for k in range(5): n_ = f'hair{ci}{k}'; B(n_, par, (x, 6.7-k*.55 if k else 6.7, -.28)); par = n_; X(n_, (x-w/2*(1-.12*k), 6.7-(k+1)*.55, -.36), (x+w/2*(1-.12*k), 6.7-k*.55+.04, -.24), SK, None, GALAXY | NOCOL)
    # lower body: a cyclone of stacked rings
    par = 'hips'
    for k in range(7):
        y = 3.9-k*.55; r = .5+.17*k-(.0 if k < 5 else .22*(k-4)*1.6); n_ = f'cyc{k}'; B(n_, par, (0, y, 0)); par = n_
        for j in range(8):
            a = j/8*2*math.pi+k*.4; C(n_, (r*math.cos(a), y-.28, r*math.sin(a)), (.14, .5, r*.86), CL, (0, -math.degrees(a), 10), GALAXY | NOCOL)
        for j in range(3): a = j/3*2*math.pi+k*.9; C(n_, ((r+.24)*math.cos(a), y-.28, (r+.24)*math.sin(a)), (.05, .16, r*1.3), E, (0, -math.degrees(a), 14), NOCOL)
    for i in range(6):  # skirt over the cyclone
        a = i/6*2*math.pi+math.pi/6; par = 'hips'
        for k in range(3): n_ = f'sk{i}{k}'; rr = .42+.14*k; y = 4.25-k*.72; B(n_, par, (rr*math.cos(a), y, rr*.8*math.sin(a))); par = n_; C(n_, (rr*math.cos(a), y-.38, rr*.8*math.sin(a)), (.05, .8, .5-.1*k), CN if i % 2 else CL, (0, -math.degrees(a), 0), NOCOL)
    s0 = len(m.boxes)
    B('arm_r', 'chest', (-.66, 5.72, 0)); B('fore_r', 'arm_r', (-.72, 4.95, 0)); B('hand_r', 'fore_r', (-.72, 4.2, 0))
    X('arm_r', (-.84, 4.95, -.12), (-.58, 5.76, .12), SK); C('arm_r', (-.84, 5.78, 0), (.5, .16, .6), P, (0, 0, 22), NOCOL); C('arm_r', (-1.0, 5.94, 0), (.62, .1, .42), G, (0, 0, -30), NOCOL); C('arm_r', (-.98, 5.62, 0), (.4, .1, .5), P, (0, 0, 40), NOCOL)
    X('fore_r', (-.86, 4.22, -.15), (-.58, 4.98, .16), P); X('fore_r', (-.89, 4.7, -.18), (-.55, 4.84, .19), G); X('hand_r', (-.82, 3.95, -.1), (-.62, 4.24, .12), SK)
    for k in range(4): C('hand_r', (-.81+.06*k, 3.82, .05), (.045, .3, .06), G, (-10, 0, (k-1.5)*5), NOCOL)
    for k in range(3): n_ = f'rib{k}_r'; B(n_, 'fore_r' if k == 0 else f'rib{k-1}_r', (-.74, 4.6-k*.62, -.16)); C(n_, (-.74, 4.28-k*.62, -.18), (.05, .66, .44-.08*k), CL, None, GALAXY | NOCOL)
    # wings: arm of gold, three rows of feathers, storm between them
    for wi, (y, rz, L, nf) in enumerate(((5.7, -34, 1.0, 8), (5.1, 12, .78, 7))):
        a, b = f'wa{wi}_r', f'wb{wi}_r'; B(a, 'chest', (-.3, y, -.4), (0, 0, rz)); B(b, a, (-.3-2.4*L, y, -.4), (0, 0, 22))
        X(a, (-.3-2.5*L, y-.1, -.5), (-.2, y+.12, -.3), G); X(b, (-.3-4.9*L, y-.07, -.48), (-.3-2.35*L, y+.09, -.32), G); C(a, (-.3-2.4*L, y, -.38), (.34, .34, .28), PG, (0, 0, 45), NOCOL)
        X(a, (-.3-2.4*L, y-1.7*L, -.43), (-.4, y, -.41), F3, None, GALAXY | NOCOL)
        for k in range(nf):
            t = k/(nf-1); fx = -.5-t*1.9*L; ln = (1.5+1.7*t)*L; C(a, (fx, y-.05-ln/2, -.46+.05*(k % 2)), (.38*L, ln, .05), F1, (0, 0, -8*t), NOCOL); C(a, (fx, y-.02-ln*.25, -.34), (.34*L, ln*.5, .05), F2, (0, 0, -6*t), NOCOL)
            fx = -.3-2.5*L-t*2.3*L; ln = (3.2+1.5*math.sin(t*2.2))*L; an = -12-52*t; q = math.radians(an)
            C(b, (fx+math.sin(q)*ln/2, y-math.cos(q)*ln/2, -.46+.05*(k % 2)), (.42*L, ln, .05), F1 if k % 3 else F3, (0, 0, an), NOCOL); C(b, (fx+math.sin(q)*ln*.24, y-math.cos(q)*ln*.24, -.34), (.34*L, ln*.46, .05), F2, (0, 0, an), NOCOL)
    m.mirror(s0)
    # spear of the storm, along +Z from the right hand
    B('spear', 'hand_r', (-.72, 4.0, .02)); hx, hy = -.72, 4.0
    C('spear', (hx, hy, .2), (.09, .09, 5.2), G); C('spear', (hx, hy, 2.9), (.3, .3, .3), CORE, (45, 0, 45), NOCOL); C('spear', (hx, hy, 3.5), (.1, .3, 1.2), P); C('spear', (hx, hy, 4.2), (.07, .18, .7), E, None, NOCOL)
    for q in (-1, 1): C('spear', (hx, hy+q*.42, 3.1), (.08, .62, .16), G, (q*38, 0, 0), NOCOL); C('spear', (hx, hy+q*.72, 3.55), (.07, .14, .8), E, (q*8, 0, 0), NOCOL); C('spear', (hx+q*.36, hy, 3.05), (.5, .08, .14), G, (0, -q*38, 0), NOCOL)
    C('spear', (hx, hy, -2.5), (.2, .2, .3), E, (0, 0, 45), NOCOL); B('blade_a', 'spear', (hx, hy, 2.8)); B('blade_b', 'spear', (hx, hy, 4.5))
    anims(m); return m

def anims(m):
    st = dict(torso=(4, 0, 0), chest=(4, 0, 0), head=(-4, 0, 0), arm_r=(-22, 0, -24), fore_r=(-46, 0, 0), spear=(-14, 0, 0), arm_l=(-14, 0, 30), fore_l=(-34, 0, 0), hand_l=(0, 0, 0))
    c = Clips(m, st); P = c.P
    def air(L, n=2, amp=20, base=(6, -4), sweep=0, spin=1, wind=8, up=None):
        d = {}
        for wi, k in enumerate((1, .8)):
            for s, g in (('_r', 1), ('_l', -1)):
                d[f'wa{wi}{s}'] = wave(L, n, (0, g*amp*.35*k, g*amp*k), .3*wi, (0, g*sweep, g*base[wi])); d[f'wb{wi}{s}'] = wave(L, n, (0, 0, g*amp*1.2*k), .3*wi+1., (0, g*sweep*.4, g*base[wi]*.5))
        for ci in range(3): d.update(chain_wave([f'hair{ci}{k}' for k in range(5)], L, n, (6, 0, 4), .7, (wind, 0, 0), .3, ci*.7))
        for i in range(6): a = i/6*2*math.pi+math.pi/6; d.update(chain_wave([f'sk{i}{k}' for k in range(3)], L, n, (5*math.sin(a), 0, 5*math.cos(a)), .7, (-14*math.sin(a)+wind*.6, 0, 14*math.cos(a)), .3, i))
        for s in ('_r', '_l'): d.update(chain_wave([f'rib{k}{s}' for k in range(3)], L, n, (9, 0, 6), .8, (wind*1.5, 0, 0), .3))
        for k in range(7): d[f'cyc{k}'] = [(0, (0, 0, 0), 0), (L/2, (3*math.sin(k), 180*spin*(1 if k == 0 else .35), 3*math.cos(k)), 0), (L, (0, 360*spin*(1 if k == 0 else 1), 0), 0)]
        d['halo'] = [(0, (0, 0, 0), 0), (L, (0, 0, 72*spin), 0)]; return d
    fl = lambda L, n=2, a=.25, y=0: wave(L, n, (0, a, 0), 0, (0, y, 0))
    c.seq('idle', 80, [(0, P()), (40, P(arm_r=(-18, 0, -28), arm_l=(-10, 0, 34), head=(-7, 5, 0))), (80, P())], True, fl(80), air(80, 2, 22, spin=2))
    c.seq('walk', 40, [(0, P(torso=(16, 0, 0), chest=(10, 0, 0), head=(-22, 0, 0))), (40, P(torso=(16, 0, 0), chest=(10, 0, 0), head=(-22, 0, 0)))], True, fl(40, 1, .2), air(40, 1, 28, (10, 0), 22, 1, 30))
    sky = P(torso=(-8, 0, 0), chest=(-10, 0, 0), head=(-22, 0, 0), arm_r=(-168, 0, -12), fore_r=(-10, 0, 0), spear=(80, 0, 0), arm_l=(-150, 0, 30), fore_l=(-20, 0, 0))
    fold = P(torso=(16, 0, 0), chest=(14, 0, 0), head=(20, 0, 0), arm_r=(-50, 40, 0), fore_r=(-90, 0, 0), arm_l=(-50, -40, 0), fore_l=(-90, 0, 0))
    c.seq('spawn', 130, [(0, fold), (44, fold), (62, sky, 3), (104, sky), (130, P())], False, [(0, (0, 14, 0)), (44, (0, 3, 0), 3), (62, (0, 1, 0)), (130, (0, 0, 0))], air(130, 4, 30, (10, 0), 0, 6))
    # Volley: three orbs of storm, thrown one by one
    o0 = P(chest=(-6, -30, 0), torso=(-4, -20, 0), head=(0, 46, 0), arm_l=(-130, -30, 40), fore_l=(-60, 0, 0)); o1 = P(chest=(10, 24, 0), torso=(8, 18, 0), head=(-8, -40, 0), arm_l=(-84, 10, 0), fore_l=(0, 0, 0))
    c.seq('orb', 60, [(0, P()), (22, o0), (28, o0), (33, o1, 2), (44, o1), (60, P())], False, fl(60, 1), air(60, 2, 24, spin=2))
    t0 = P(torso=(-6, -40, 0), chest=(0, -26, 0), head=(0, 64, 0), arm_r=(-86, -70, 0), fore_r=(-70, 0, 0), spear=(86, 0, 0), arm_l=(-90, 20, 0), fore_l=(0, 0, 0)); t1 = P(torso=(26, 30, 0), chest=(14, 20, 0), head=(-34, -46, 0), arm_r=(-104, 10, 0), fore_r=(0, 0, 0), spear=(74, 0, 0), arm_l=(40, 0, 40))
    c.seq('dive', 80, [(0, P()), (22, dict(t0, torso=(20, -40, 0))), (32, dict(t0, torso=(24, -40, 0))), (38, dict(t1, torso=(60, 30, 0), head=(-60, -46, 0)), 2), (50, dict(t1, torso=(56, 30, 0), head=(-60, -46, 0))), (80, P())], False, None, air(80, 3, 26, (24, 10), 40, 3, 44))
    c.seq('javelin', 92, [(0, P()), (16, t0), (22, t1, 2), (30, t1), (40, t0), (46, t1, 2), (54, t1), (64, t0), (70, t1, 2), (92, P())], False, fl(92, 2), air(92, 3, 24, spin=3))
    c.seq('lightning', 120, [(0, P()), (18, sky), (100, dict(sky, torso=(-12, 0, 0))), (120, P())], False, [(0, (0, 0, 0)), (18, (0, 2, 0)), (100, (0, 2.6, 0)), (120, (0, 0, 0))], air(120, 5, 30, (12, 2), 0, 6, 16))
    sp = P(torso=(6, 0, 0), arm_r=(-10, 0, -88), fore_r=(0, 0, 0), spear=(0, -90, 0), arm_l=(-10, 0, 88), fore_l=(0, 0, 0))
    c.seq('cyclone', 150, [(0, P()), (16, fold), (28, sp, 3), (126, sp), (150, P())], False, [(0, (0, 0, 0)), (28, (0, .6, 0)), (126, (0, .6, 0)), (150, (0, 0, 0))], dict(air(150, 3, 14, (20, 10), 0, 12), root=[(0, (0, 0, 0), 0), (20, (0, 0, 0), 0), (130, (0, 2520, 0), 0), (150, (0, 2520, 0), 0)]))
    gu = P(torso=(-10, 0, 0), chest=(-14, 0, 0), arm_r=(-60, 0, -80), arm_l=(-60, 0, 80), head=(-10, 0, 0)); g1 = P(torso=(20, 0, 0), chest=(14, 0, 0), arm_r=(-90, 20, 0), arm_l=(-90, -20, 0), fore_l=(0, 0, 0), fore_r=(0, 0, 0), head=(-24, 0, 0))
    c.seq('gust', 84, [(0, P()), (20, gu), (30, gu), (36, g1, 2), (60, g1), (84, P())], False, fl(84, 2), air(84, 3, 40, (10, 0), 10, 3, 20))
    c.seq('eye', 230, [(0, P()), (20, sky), (180, dict(sky, torso=(-16, 0, 0), head=(-34, 0, 0))), (196, g1, 2), (212, g1), (230, P())], False, [(0, (0, 0, 0)), (30, (0, 5, 0)), (180, (0, 6, 0)), (196, (0, 1, 0), 2), (230, (0, 0, 0))], air(230, 9, 30, (12, 2), 0, 14, 20))
    c.seq('ascend', 120, [(0, P()), (18, fold), (50, fold), (62, sky, 3), (100, sky), (120, P())], False, [(0, (0, 0, 0)), (50, (0, 1, 0)), (62, (0, 4, 0), 3), (100, (0, 4, 0)), (120, (0, 0, 0))], air(120, 5, 32, (12, 2), 0, 8, 14))
    # Fallen: lies on one knee with the wings on the ground
    dn = P(torso=(28, 0, 0), chest=(16, 0, 0), head=(20, 0, 0), arm_r=(-60, 0, -10), fore_r=(-20, 0, 0), spear=(30, 0, 0), arm_l=(-70, 0, 10), fore_l=(-10, 0, 0))
    c.seq('stagger', 220, [(0, P(torso=(-30, 0, 0), head=(-30, 0, 0), arm_r=(10, 0, -90), arm_l=(10, 0, 90))), (20, dn, 2), (110, dict(dn, torso=(32, 0, 0), head=(24, 0, 0))), (196, dn), (220, P())], False, [(0, (0, 0, 0)), (20, (0, -2.6, 0), 2), (196, (0, -2.6, 0)), (220, (0, 0, 0))], air(220, 4, 7, (38, 34), -14, 1, 4))
    c.seq('death', 170, [(0, P(torso=(-30, 0, 0), head=(-40, 0, 0), arm_r=(10, 0, -90), arm_l=(10, 0, 90))), (30, dn, 2), (110, dict(dn, head=(40, 0, 0))), (140, dict(sky, head=(-50, 0, 0)), 3), (170, dict(sky, head=(-56, 0, 0)))], False, [(0, (0, 0, 0)), (30, (0, -2.6, 0), 2), (110, (0, -2.6, 0)), (170, (0, 5, 0), 2)], air(170, 3, 10, (28, 24), 0, 3, 4))

if __name__ == '__main__':
    from view import run
    run('zephyra', build, (5, 6.5, 11.5), (0, 4.4, 0), dense=2048)
