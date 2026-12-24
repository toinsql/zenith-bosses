from rig import *

def dial(r, ink, gold):
    """Clock face: ivory with twelve strokes and a rim."""
    def f(rng, h, w, face, box):
        t = base(rng, h, w, r, .15, 8, .7, 0, .0); c = pick(r, t); e = np.zeros_like(c); y, x = np.mgrid[0:h, 0:w]; X, Y = (x-(w-1)/2)/(w/2), (y-(h-1)/2)/(h/2); q = np.hypot(X, Y); a = np.arctan2(X, -Y)
        k = a*12/(2*math.pi); d = np.abs(k-np.round(k))*q; m = (d < .10) & (q > .62) & (q < .86); big = (np.round(k) % 3 == 0); m |= (d < .17) & (q > .56) & (q < .88) & big; c[m] = ink
        m2 = np.abs(k*5-np.round(k*5)) < .16; m3 = m2 & (q > .90) & (q < .96); c[m3] = ink; m = np.abs(q-.50) < .015; c[m] = ink*.5+c[m]*.5; m = q > 1.0; c[m] = gold
        return c, e
    return f

def gear(m, bone, c, r, th, st, n=10, axis='z', hole=True, flags=NOCOL):
    x, y, z = c
    for i in range(n):
        a = i/n*2*math.pi
        def at(R): return (x+R*math.cos(a), y+R*math.sin(a), z) if axis == 'z' else (x, y+R*math.sin(a), z+R*math.cos(a)) if axis == 'x' else (x+R*math.cos(a), y, z+R*math.sin(a))
        ro = (0, 0, math.degrees(a)) if axis == 'z' else (-math.degrees(a), 0, 0) if axis == 'x' else (0, -math.degrees(a), 0)
        L = 2*math.pi*r*.86/n*1.08
        sz = lambda rad, tan, t: (rad, tan, t) if axis == 'z' else (t, tan, rad) if axis == 'x' else (rad, t, tan)
        m.cbox(bone, at(r*.86), sz(r*.24, L, th), st, ro, flags); m.cbox(bone, at(r*1.06), sz(r*.24, L*.5, th*.9), st, ro, flags)
        if i % 2 == 0 and hole: m.cbox(bone, at(r*.42), sz(r*.8, r*.12, th*.6), st, ro, flags)
    m.cbox(bone, c, ((r*.4, r*.4, th*1.3) if axis == 'z' else (th*1.3, r*.4, r*.4) if axis == 'x' else (r*.4, th*1.3, r*.4)), st, None, flags)

def build():
    m = Rig('kronvael', 14); m.mat = 'time'
    br = ramp('2a1608', '4f2d10', '80501c', 'b07a30', 'd9a850', 'f4d489', 'fff3cf'); st_ = ramp('171b24', '272e3b', '3b4556', '566275', '7d8a9c', 'aab5c2'); iv = ramp('9d8f74', 'c4b797', 'e2d8bd', 'f5efdc', 'ffffff'); rob = ramp('0d1024', '161b3a', '222a57', '323d78', '4a589c'); cop = ramp('3a160c', '66291a', '9a472c', 'cc7148', 'eda57a')
    ink = hexc('1b1420'); gl = hexc('ffd678'); blue = hexc('7ad0ff')
    G = metal(br, None, groove=1, mid=.5); GT = metal(st_, br, groove=2, rivets=True, mid=.42); GG = metal(st_, br, groove=2, mid=.4, glow=gl); CO = metal(cop, None, groove=1, mid=.5); IV = metal(iv, br, mid=.72, groove=2); D = dial(iv, ink, hexc('b07a30')); CL = cloth(rob, br, 6, gl, 3); ST = metal(st_, None, mid=.5)
    E = glowm('ffc24a', 'fff6d0', .25); EY = glowm('8fe0ff', 'ffffff', .1); GLS = glowm('ffdd8a', 'ffffff', .4)
    B, X, C = m.bone, m.box, m.cbox
    B('root', None, (0, 0, 0)); B('hips', 'root', (0, 4.0, 0)); B('torso', 'hips', (0, 4.4, 0)); B('chest', 'torso', (0, 5.4, 0)); B('head', 'chest', (0, 8.2, .1)); B('halo', 'chest', (0, 7.4, -1.4))
    X('hips', (-.9, 3.7, -.65), (.9, 4.6, .65), GT); X('hips', (-1.05, 4.25, -.8), (1.05, 4.6, .8), G)
    # belly: an hourglass
    X('torso', (-.8, 4.55, -.6), (.8, 4.8, .6), G); X('torso', (-.8, 5.75, -.6), (.8, 6.0, .6), G); 
    for y, w in ((4.95, .95), (5.15, .6), (5.3, .3), (5.45, .6), (5.65, .95)): C('torso', (0, y, 0), (w, .24, w*.8), GLS, None, NOCOL)
    for sx in (-1, 1): 
        for sz in (-1, 1): C('torso', (sx*.66, 5.28, sz*.46), (.14, 1.1, .14), G)
    # chest: a clock face
    X('chest', (-1.5, 5.95, -.9), (1.5, 8.1, .75), GT); X('chest', (-1.7, 7.7, -1.0), (1.7, 8.2, .9), G); C('chest', (0, 7.0, .8), (2.1, 2.1, .16), D); 
    for i in range(16): a = i/16*2*math.pi; C('chest', (1.16*math.cos(a), 7.0+1.16*math.sin(a), .84), (.22, .5, .3), G, (0, 0, math.degrees(a)), NOCOL)
    B('hour', 'chest', (0, 7.0, .95)); C('hour', (0, 7.28, .95), (.16, .6, .08), GT, None, NOCOL); C('hour', (0, 7.62, .95), (.28, .28, .08), GT, (0, 0, 45), NOCOL); B('minute', 'chest', (0, 7.0, 1.0)); C('minute', (0, 7.42, 1.0), (.09, .92, .07), ST, None, NOCOL); C('minute', (0, 7.0, 1.02), (.24, .24, .12), E, (0, 0, 45), NOCOL)
    for i, (x, y, r, n) in enumerate(((-1.25, 7.9, .75, 9), (1.35, 7.7, .9, 11), (.2, 6.3, .7, 9))): B(f'gear{i}', 'chest', (x, y, -1.15)); gear(m, f'gear{i}', (x, y, -1.15), r, .2, CO if i % 2 else G, n)
    # halo: twelve hours, one lamp each
    n = 36
    for i in range(n): a = i/n*2*math.pi; C('halo', (3.3*math.cos(a), 7.4+3.3*math.sin(a), -1.4), (.26, .62, .26), GT if i % 3 else G, (0, 0, math.degrees(a)), NOCOL)
    for i in range(24): a = i/24*2*math.pi; C('halo', (2.75*math.cos(a), 7.4+2.75*math.sin(a), -1.4), (.12, .76, .14), G, (0, 0, math.degrees(a)), NOCOL)
    for i in range(12):
        a = math.pi/2-i/12*2*math.pi; x, y = 3.3*math.cos(a), 7.4+3.3*math.sin(a); C('halo', (x, y, -1.38), (.78, .78, .42), G, (0, 0, math.degrees(a)+45), NOCOL); B(f'lamp{i}', 'halo', (x, y, -1.3)); C(f'lamp{i}', (x, y, -1.2), (.48, .48, .4), E, (0, 0, math.degrees(a)+45), NOCOL)
        C('halo', (3.95*math.cos(a), 7.4+3.95*math.sin(a), -1.4), (.7 if i % 3 else 1.1, .14, .14), G, (0, 0, math.degrees(a)), NOCOL)
    # head: a lantern-like helm with one lens, hood of night
    X('head', (-.55, 8.15, -.5), (.55, 9.3, .55), IV); X('head', (-.65, 9.15, -.62), (.65, 9.45, .66), G); C('head', (0, 9.7, 0), (.7, .6, .7), GT); C('head', (0, 10.15, 0), (.3, .5, .3), G, (0, 45, 0)); C('head', (0, 10.55, 0), (.34, .34, .34), E, (45, 0, 45), NOCOL)
    C('head', (0, 8.75, .6), (.62, .62, .2), G, (0, 0, 45)); C('head', (0, 8.75, .72), (.36, .36, .14), EY, (0, 0, 45), NOCOL)
    for sx in (-1, 1): C('head', (sx*.66, 8.75, 0), (.24, .7, .7), G, (45, 0, 0), NOCOL); C('head', (sx*.32, 8.32, .58), (.1, .34, .08), GT, (0, 0, sx*18), NOCOL)
    X('head', (-.74, 8.05, -.78), (.74, 9.4, -.5), CL)
    for sx in (-1, 1): C('head', (sx*.72, 8.6, -.3), (.14, 1.3, .9), CL, (0, 0, -sx*6))
    # robe of night down to the ground, with pendulum
    for i in range(8):
        a = i/8*2*math.pi+math.pi/8; par = 'hips'
        for k in range(4): y = 4.1-k*.98; rr = .82+.17*k; n_ = f'robe{i}{k}'; w = .72+.15*k; B(n_, par, (rr*math.cos(a), y, rr*.8*math.sin(a))); par = n_; C(n_, (rr*math.cos(a), y-.5, rr*.8*math.sin(a)), (.12, 1.05, w), CL if i % 2 == 0 else cloth(rob, None, 5, gl), (0, -math.degrees(a), 0), NOCOL if k else 0)
    C('hips', (0, 2.2, 0), (.9, 3.4, .8), ST); B('pend', 'hips', (0, 3.9, .95)); C('pend', (0, 2.8, 1.0), (.1, 2.0, .08), G, None, NOCOL); C('pend', (0, 1.7, 1.0), (.7, .7, .14), G, (0, 0, 45), NOCOL); C('pend', (0, 1.7, 1.08), (.4, .4, .1), E, (0, 0, 45), NOCOL)
    X('hips', (-.7, 0, -.6), (.7, .6, .7), GT)
    s0 = len(m.boxes)
    B('arm_r', 'chest', (-2.0, 7.7, 0)); B('fore_r', 'arm_r', (-2.2, 6.1, 0)); B('hand_r', 'fore_r', (-2.2, 4.4, .05)); B('gs_r', 'arm_r', (-2.05, 7.9, 0))
    X('arm_r', (-2.5, 7.2, -.7), (-1.55, 8.3, .7), GT); gear(m, 'gs_r', (-2.62, 7.8, 0), .85, .24, G, 10, 'x'); X('arm_r', (-2.42, 6.0, -.26), (-1.96, 7.4, .26), ST); C('arm_r', (-2.2, 6.1, 0), (.72, .5, .5), CO, (45, 0, 0))
    X('fore_r', (-2.55, 4.7, -.4), (-1.85, 6.0, .4), GG); X('fore_r', (-2.62, 4.5, -.47), (-1.78, 4.8, .47), G); C('fore_r', (-2.2, 4.95, -.5), (.7, 1.3, .1), CL, (12, 0, 0), NOCOL); X('hand_r', (-2.45, 3.95, -.22), (-1.95, 4.5, .3), G)
    for k in range(3): C('hand_r', (-2.38+.18*k, 3.8, .22), (.13, .5, .16), CO, (-10, 0, 0), NOCOL)
    m.mirror(s0)
    # weapons: the hour hand is a great spear, the minute hand a thin blade
    B('spear', 'hand_r', (-2.2, 4.1, .1)); x, y = -2.2, 4.1
    C('spear', (x, y, .9), (.2, .2, 6.6), G); C('spear', (x, y, 4.3), (.16, 1.3, .5), GT, None, NOCOL); C('spear', (x, y, 4.3), (.2, .9, .9), G, (45, 0, 0), NOCOL); C('spear', (x, y, 5.3), (.14, .7, 1.6), GG, None, NOCOL); C('spear', (x, y, 6.4), (.12, .36, .9), E, None, NOCOL); C('spear', (x, y, 5.0), (.05, .95, 1.5), E, None, NOCOL); C('spear', (x, y, -2.5), (.5, .5, .2), G, (0, 0, 45), NOCOL)
    B('blade_a', 'spear', (x, y, 4.2)); B('blade_b', 'spear', (x, y, 6.9))
    B('needle', 'hand_l', (2.2, 4.1, .1)); C('needle', (2.2, y, .9), (.12, .12, 2.4), G); C('needle', (2.2, y, 3.6), (.08, .34, 3.6), GT, None, NOCOL); C('needle', (2.2, y, 3.8), (.03, .42, 3.7), E, None, NOCOL); C('needle', (2.2, y, 1.9), (.5, .5, .12), G, (0, 0, 45), NOCOL); B('needle_tip', 'needle', (2.2, y, 5.4))
    anims(m); return m

def anims(m):
    st = dict(torso=(3, 0, 0), chest=(3, 0, 0), head=(-4, 0, 0), arm_r=(-20, 0, -16), fore_r=(-50, 0, 0), spear=(-18, 0, 0), arm_l=(-14, 0, 18), fore_l=(-40, 0, 0), needle=(20, 0, 0))
    c = Clips(m, st); P = c.P
    def ex(L, n=2, k=1., spin=1., hands=1):
        d = {}
        for i in range(8): a = i/8*2*math.pi+math.pi/8; d.update(chain_wave([f'robe{i}{j}' for j in range(4)], L, n, (3*k*math.sin(a), 0, 3*k*math.cos(a)), .6, (-6*math.sin(a), 0, 6*math.cos(a)), .3, i*.8))
        d['pend'] = wave(L, n, (0, 0, 22*k), 0); r = round(spin*L/80) or (1 if spin > 0 else -1)
        for i, q in enumerate((1, -1, 1)): d[f'gear{i}'] = [(0, (0, 0, 0), 0), (L, (0, 0, 360/((9, 11, 9)[i])*r*q*3), 0)]
        for s, q in (('r', 1), ('l', -1)): d[f'gs_{s}'] = [(0, (0, 0, 0), 0), (L, (36*r*3, 0, 0), 0)]
        d['halo'] = [(0, (0, 0, 0), 0), (L, (0, 0, -30*r), 0)]; d['minute'] = [(0, (0, 0, 0), 0), (L, (0, 0, -360*hands), 0)]; d['hour'] = [(0, (0, 0, 60), 0), (L, (0, 0, 60-(30*hands if hands == 1 else 360*round(hands/3))), 0)]
        return d
    fl = lambda L, n=1, a=.16, y=.5: wave(L, n, (0, a, 0), 0, (0, y, 0))
    c.seq('idle', 80, [(0, P()), (20, P(head=(-4, 8, 4))), (40, P(chest=(5, 0, 0), arm_r=(-17, 0, -19), arm_l=(-11, 0, 21))), (60, P(head=(-4, -8, -4))), (80, P())], True, fl(80), ex(80))
    c.seq('walk', 40, [(0, P(torso=(9, 0, 0))), (40, P(torso=(9, 0, 0)))], True, fl(40), ex(40, 1, 1.6))
    sky = P(torso=(-8, 0, 0), chest=(-10, 0, 0), head=(-14, 0, 0), arm_r=(-164, 0, -14), fore_r=(-10, 0, 0), spear=(80, 0, 0), arm_l=(-164, 0, 14), fore_l=(-10, 0, 0), needle=(80, 0, 0)); cr = P(torso=(14, 0, 0), chest=(12, 0, 0), head=(24, 0, 0), arm_r=(-60, 40, 0), fore_r=(-70, 0, 0), spear=(120, 0, 0), arm_l=(-60, -40, 0), fore_l=(-70, 0, 0), needle=(120, 0, 0))
    c.seq('spawn', 140, [(0, cr), (60, cr), (76, sky, 3), (116, sky), (140, P())], False, [(0, (0, -9.5, 0)), (60, (0, -.2, 0), 1), (76, (0, 1.4, 0), 3), (140, (0, .5, 0))], ex(140, 4, 1.4, 2, 6))
    a0 = P(torso=(0, -30, 0), chest=(0, -24, 0), head=(0, 50, 0), arm_r=(-70, -60, -10), fore_r=(-50, 0, 0), spear=(60, 0, 0)); a1 = P(torso=(14, 28, 0), chest=(8, 24, 0), head=(-12, -48, 0), arm_r=(-82, 44, 0), fore_r=(-4, 0, 0), spear=(78, 0, 0), arm_l=(20, 0, 40)); b0 = P(torso=(0, 30, 0), chest=(0, 24, 0), head=(0, -50, 0), arm_l=(-70, 60, 10), fore_l=(-50, 0, 0), needle=(60, 0, 0)); b1 = P(torso=(14, -28, 0), chest=(8, -24, 0), head=(-12, 48, 0), arm_l=(-82, -44, 0), fore_l=(-4, 0, 0), needle=(78, 0, 0), arm_r=(20, 0, -40))
    dn = P(torso=(34, 0, 0), chest=(20, 0, 0), head=(-34, 0, 0), arm_r=(-70, 18, 0), fore_r=(-4, 0, 0), spear=(30, 0, 0), arm_l=(-70, -18, 0), fore_l=(-4, 0, 0), needle=(30, 0, 0))
    c.seq('tick', 96, [(0, P()), (18, a0), (24, a0), (28, a1, 2), (38, b0), (42, b0), (46, b1, 2), (60, sky), (70, sky), (75, dn, 2), (84, dn), (96, P())], False, [(0, (0, .5, 0)), (28, (0, .3, .4)), (46, (0, .3, .4)), (70, (0, .9, 0)), (75, (0, .1, .6), 2), (84, (0, .1, .6)), (96, (0, .5, 0))], ex(96, 4, 1.6, 2, 2))
    c.seq('hands', 150, [(0, P()), (24, dn, 2), (128, dn), (150, P())], False, None, ex(150, 5, 1.6, 2, 5))
    poi = P(arm_l=(-96, 0, 0), fore_l=(0, 0, 0), needle=(80, 0, 0), torso=(4, 14, 0), chest=(0, 10, 0), head=(-8, -20, 0), arm_r=(-10, 0, -40))
    c.seq('freeze', 140, [(0, P()), (18, sky), (28, sky), (32, poi, 2), (112, poi), (118, dn, 2), (126, dn), (140, P())], False, None, ex(140, 3, 1.2, 1, 1))
    c.seq('gears', 110, [(0, P()), (20, sky), (28, sky), (33, dn, 2), (50, sky), (56, sky), (61, dn, 2), (84, dn), (110, P())], False, None, ex(110, 4, 1.4, 3, 3))
    c.seq('sand', 130, [(0, P()), (22, cr), (30, cr), (38, sky, 3), (104, sky), (130, P())], False, [(0, (0, .5, 0)), (38, (0, 1.6, 0), 3), (104, (0, 1.8, 0)), (130, (0, .5, 0))], ex(130, 4, 1.4, 2, 4))
    c.seq('rewind', 240, [(0, P()), (20, cr), (196, dict(cr, head=(30, 0, 0))), (208, sky, 3), (226, sky), (240, P())], False, [(0, (0, .5, 0)), (30, (0, 2.6, 0)), (196, (0, 3.2, 0)), (208, (0, 1, 0), 3), (240, (0, .5, 0))], ex(240, 12, 1.4, -6, -9))
    c.seq('blink', 56, [(0, P()), (10, cr), (16, a0), (24, a0), (28, a1, 2), (40, a1), (56, P())], False, None, ex(56, 2, 1.6, 4, 4))
    kn = P(torso=(26, 0, 0), chest=(14, 0, 0), head=(26, 0, 0), arm_r=(-30, 0, -8), fore_r=(-30, 0, 0), spear=(70, 0, 0), arm_l=(-30, 0, 8), fore_l=(-20, 0, 0), needle=(60, 0, 0))
    c.seq('stagger', 180, [(0, P(torso=(-20, 0, 0), head=(-26, 0, 20), arm_r=(10, 0, -70), arm_l=(10, 0, 70))), (16, kn, 2), (60, dict(kn, head=(30, 0, 14))), (90, dict(kn, head=(26, 0, -10))), (156, kn), (180, P())], False, [(0, (0, .5, 0)), (16, (0, -1.4, 0), 2), (156, (0, -1.4, 0)), (180, (0, .5, 0))], ex(180, 3, .4, .4, 0))
    c.seq('ascend', 130, [(0, P()), (20, kn), (54, kn), (68, sky, 3), (108, sky), (130, P())], False, [(0, (0, .5, 0)), (20, (0, -1.2, 0)), (54, (0, -1.2, 0)), (68, (0, 2, 0), 3), (130, (0, .5, 0))], ex(130, 5, 1.6, 6, 12))
    c.seq('death', 170, [(0, P(torso=(-20, 0, 0), head=(-26, 0, 20), arm_r=(10, 0, -70), arm_l=(10, 0, 70))), (30, kn, 2), (120, dict(kn, head=(34, 0, 10))), (170, dict(kn, torso=(40, 0, 0), chest=(26, 0, 0), head=(44, 0, 24)))], False, [(0, (0, .5, 0)), (30, (0, -1.4, 0), 2), (170, (0, -1.6, 0))], ex(170, 4, .5, -2, -5))

if __name__ == '__main__':
    from view import run
    run('kronvael', build, (6.5, 7, 15.5), (0, 5.8, 0), dense=2048)
