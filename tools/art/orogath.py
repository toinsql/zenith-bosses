from rig import *

def leaves(r):
    def f(rng, h, w, face, box):
        t = .45+(rng.random((h, w))-.5)*.9+(fbm(rng, h, w, 4)-.5)*.6; c = pick(r, t); return c, np.zeros_like(c)
    return f

def build():
    m = Rig('orogath', 12)
    rk = ramp('2b2d33', '3c3f45', '50545a', '666a6e', '7f8385', '9b9e9c', 'b8b9b2'); lt = ramp('5a5548', '776f5e', '958b76', 'b1a68e', 'cbc1a8', 'e2dac4')
    moss = ramp('24401d', '34592a', '487636', '629146', '86ad5a'); fr = ramp('1f2a1c', '2f3f26', '445632', '5e7040', '7d8d52', 'a0ab6c')
    teal = hexc('45ffe0'); br = metal(ramp('3a2a18', '5c4323', '86632f', 'b18a45', 'd8b968', 'f3e2a0'), None, groove=2, mid=.45)
    R = stone(rk, moss, 1.0, None, 0, .42); RG = stone(rk, moss, 1.3, hexc('2fd9c0'), 0, .22); RD = stone(ramp('1b1d22', '2a2c32', '3a3d43', '4e5156', '666a6c'), None, .8); BK = stone(lt, moss, .4, None, 8, .32); BR = stone(lt, moss, .4, None, 0, .28)
    F = fur(fr); RUNE = metal(rk, lt, groove=2, mid=.45, glow=teal, tw=2); SIG = glowm('22e6c8', 'd8fff6', .4); EYE = glowm('7dfff0', 'ffffff', .2); LV = leaves(ramp('2c4a1c', '3d6427', '528035', '6d9d47', '95c062')); BKK = stone(ramp('2f2014', '47311f', '5f442b', '7a5a3a'), None, 1, None, 0)
    B, X, C = m.bone, m.box, m.cbox
    B('root', None, (0, 0, 0)); B('hips', 'root', (0, 22, 0)); B('torso', 'hips', (0, 25.5, 0)); B('chest', 'torso', (0, 30.5, 0)); B('neck', 'chest', (0, 39.5, .8)); B('head', 'neck', (0, 41.5, 1.5)); B('ring', 'chest', (0, 38, -10))
    # hips and belly
    X('hips', (-8, 20, -4.6), (8, 26, 4.6), R); X('hips', (-8.6, 23.6, -5.1), (8.6, 25.4, 5.1), BR); X('hips', (-2.2, 21.2, 4.6), (2.2, 26.4, 5.9), RUNE); C('hips', (0, 24, 6), (2, 2, .6), SIG, (0, 0, 45), NOCOL)
    for i, x in enumerate((-6, -3.6, 0, 3.6, 6)): B(f'slab{i}', 'hips', (x, 21, 5.2)); C(f'slab{i}', (x, 17.4-(.9 if i == 2 else 0), 5.2), (2.1, 7.2+(1.8 if i == 2 else 0), .8), BR if i % 2 else RUNE, None, NOCOL)
    X('hips', (-6.4, 19.6, -6), (6.4, 25.8, -4.5), F, None, CLIMB)
    X('torso', (-6.6, 25, -4.1), (6.6, 31.5, 4.1), RD); X('torso', (-7.1, 26.6, -4.5), (7.1, 28.6, 4.5), R); X('torso', (-7.4, 29.3, -4.7), (7.4, 30.8, 4.7), BR); X('torso', (-5, 25.4, -6.6), (5, 31.5, -4), F, None, CLIMB)
    # chest: broken temple facade around a crystal heart
    X('chest', (-10, 30.5, -5.6), (10, 40, 5.2), R); X('chest', (-9, 33, 5), (9, 39.4, 6.6), RG); X('chest', (-10.6, 38.6, -6), (10.6, 40.4, 6), BR)
    for sx in (-1, 1):
        for x in (2.9, 5.2, 7.5): X('chest', (sx*x-.7, 32.4, 6.4), (sx*x+.7, 38.6, 7.6), BK); X('chest', (sx*x-1, 38, 6.2), (sx*x+1, 38.8, 7.9), BR)
        C('chest', (sx*7.8, 31.6, 5.4), (4.4, 2, 1.4), BR, (0, 0, sx*14))
    C('chest', (0, 35.4, 6.8), (3.4, 3.4, 1.4), SIG, (0, 0, 45), NOCOL); C('chest', (0, 35.4, 6.6), (4.6, 4.6, 1), br, (0, 0, 45)); X('chest', (-9, 38.8, 6), (9, 39.8, 8.2), BR)
    X('chest', (-5.4, 30.5, -8), (5.4, 41, -5.4), F, None, CLIMB)
    # temple on the back: walkable terraces and columns
    X('chest', (-8.4, 39.9, -7.6), (8.4, 41, 1.2), BK)
    for sx in (-1, 1):
        for z, h in ((-6.8, 6.5 if sx < 0 else 3.2), (-3.4, 5)): X('chest', (sx*7.4-.65, 41, z-.65), (sx*7.4+.65, 41+h, z+.65), BK); X('chest', (sx*7.4-.95, 40.9, z-.95), (sx*7.4+.95, 41.5, z+.95), BR)
        X('chest', (sx*9.6-1.2, 33.4, -6.4), (sx*9.6+1.2, 38, -5.2), RUNE)
    C('chest', (-7.4, 47.6, -5.1), (1.9, 1, 5.4), BR); C('chest', (5.2, 41.7, -5.8), (3.4, 1.3, 1.5), BK, (4, 34, 6))
    # neck, head
    X('neck', (-3.1, 39.5, -2.4), (3.1, 43, 3.6), RD); X('neck', (-2.6, 39.8, -3.8), (2.6, 43.4, -2.1), F, None, CLIMB)
    X('head', (-4.1, 41.9, -2.9), (4.1, 49, 4.8), R); X('head', (-4.7, 46.4, 3.6), (4.7, 48.2, 6.4), BR); X('head', (-3.5, 42.6, 4.6), (3.5, 46.5, 5.7), RG); X('head', (-.8, 43, 5.4), (.8, 47.2, 7), BR)
    X('head', (-2.9, 40.2, 2.6), (2.9, 43, 5.9), BR); X('head', (-3.4, 41.9, -4.4), (3.4, 49.2, -2.7), F, None, CLIMB)
    for sx in (-1, 1):
        C('head', (sx*2.15, 45.6, 5.75), (1.9, .85, .5), EYE, (0, 0, sx*8), NOCOL); C('head', (sx*3.9, 43.6, 4), (1.6, 3.6, 2.6), BR, (0, 0, sx*5))
        for k, (x, y, r, L, w) in enumerate(((5.0, 48.2, 62, 3.4, 1.9), (7.2, 49.9, 40, 3.4, 1.6), (8.5, 52.5, 14, 3.4, 1.25), (8.6, 55.2, -12, 2.8, .9), (7.8, 57.3, -34, 2.0, .6))):
            if sx > 0 and k > 2: continue
            C('head', (sx*x, y, -.2), (w, L, w), BR if k < 4 else SIG, (0, 0, -sx*r), NOCOL if k > 1 else 0)
    C('head', (0, 47.5, 5.9), (1.2, 1.2, .7), EYE, (0, 0, 45), NOCOL); X('head', (-3.6, 48.9, -2.4), (3.6, 49.4, 4.4), BK)
    for i in range(5): C('head', (-2.6+1.3*i, 40.0-(.7 if i % 2 else 0)-(.7 if i == 2 else 0), 5), (1, 2.6, 1), RG if i % 2 else R, (6, 0, 0), NOCOL)
    # sky ring
    n = 30
    for i in range(n):
        if i in (4, 5, 13, 22, 23): continue
        a = i/n*2*math.pi; Rr = 16; C('ring', (Rr*math.cos(a), 38+Rr*math.sin(a), -10), (1.9, 3.36, 1.5), RUNE if i % 3 == 0 else BR, (0, 0, math.degrees(a)), NOCOL)
        if i % 3 == 0: C('ring', ((Rr+1.5)*math.cos(a), 38+(Rr+1.5)*math.sin(a), -10), (1.1, 1.1, 1.1), SIG, (0, 0, 45+math.degrees(a)), NOCOL)
    s0 = len(m.boxes)
    # shoulders with walkable tops
    B('pad_r', 'chest', (-11, 38, 0)); B('arm_r', 'chest', (-12.4, 37.4, 0)); B('fore_r', 'arm_r', (-12.4, 26.8, 0)); B('hand_r', 'fore_r', (-12.4, 14.4, 0))
    X('pad_r', (-16.4, 36.6, -4.6), (-8.8, 40.6, 4.6), R); X('pad_r', (-17, 40.2, -5), (-8.8, 41.2, 5), BK); X('pad_r', (-17.4, 37.4, -3.4), (-16.2, 39.8, 3.4), RUNE)
    X('pad_r', (-14.2, 36.5, 4.5), (-10.4, 41.3, 5.7), F, None, CLIMB)
    for z in (-4.3, 0, 4.3): X('pad_r', (-16.9, 41.1, z-.5), (-15.9, 42.6 if z else 41.8, z+.5), BK)
    X('arm_r', (-14.8, 26.6, -2.6), (-10, 37.6, 2.6), RD); X('arm_r', (-15.1, 30, -2.9), (-9.7, 34, 2.9), R); X('arm_r', (-14.2, 27, 2.4), (-10.6, 37.4, 3.4), F, None, CLIMB)
    X('fore_r', (-15.3, 15, -3), (-9.5, 27.6, 3), R); X('fore_r', (-15.8, 16, -3.5), (-9, 18.4, 3.5), BR); X('fore_r', (-15.7, 21.6, -3.4), (-9.1, 24.4, 3.4), RUNE); X('fore_r', (-14.4, 14.6, 2.8), (-10.4, 28, 4), F, None, CLIMB); C('fore_r', (-12.4, 27.4, -3), (4.2, 3.6, 2), BR, (20, 0, 0))
    X('hand_r', (-15.6, 9.6, -3.2), (-9.2, 14.8, 3.2), R)
    for k in range(4): X('hand_r', (-15.4+1.55*k, 7.4, -2.2), (-14.0+1.55*k, 10.6, 3.4), BR if k % 2 else R)
    C('hand_r', (-9.2, 11, 2.4), (1.6, 3.8, 1.8), R, (0, 0, -16))
    # legs
    B('leg_r', 'hips', (-5.2, 21.6, 0)); B('shin_r', 'leg_r', (-5.4, 13.2, 0)); B('foot_r', 'shin_r', (-5.5, 3.4, 0)); B('sig_ankle_r', 'shin_r', (-5.5, 6.2, -4.7))
    X('leg_r', (-8.8, 12.8, -3.6), (-1.9, 22.4, 3.6), R); X('leg_r', (-9.2, 17, -4), (-1.6, 20.4, 4), BR); X('leg_r', (-7.6, 12.8, -5), (-3.0, 22, -3.4), F, None, CLIMB)
    X('shin_r', (-8.5, 3, -3.1), (-2.6, 13.6, 3.1), RD); X('shin_r', (-8.8, 5.4, 2.2), (-2.3, 12, 3.9), RG); X('shin_r', (-9, 11.6, -3.4), (-2, 15.2, 4.4), BR); C('shin_r', (-5.5, 13.4, 4.6), (2.4, 2.4, .8), RUNE, (0, 0, 45)); X('shin_r', (-7.9, 3.5, -4.2), (-3.1, 13.4, -2.9), F, None, CLIMB); X('foot_r', (-8.4, 0, -4.8), (-2.7, 3.9, -3.9), F, None, CLIMB)
    X('foot_r', (-9.2, 0, -4), (-1.9, 3.8, 5.4), R)
    for k in range(3): X('foot_r', (-9+2.4*k, 0, 5), (-6.9+2.4*k, 2.6, 7.6), BR)
    C('sig_ankle_r', (-5.5, 6.2, -4.7), (2.2, 2.2, 1.1), SIG, (0, 0, 45), NOCOL | GLOW); C('sig_ankle_r', (-5.5, 6.2, -4.4), (2.9, 2.9, .7), br, (0, 0, 45), NOCOL)
    B('sig_pad_r', 'pad_r', (-12.6, 42.2, 0)); C('sig_pad_r', (-12.6, 42.6, 0), (1.5, 2.4, 1.5), SIG, (0, 45, 0), NOCOL | GLOW); C('sig_pad_r', (-12.6, 41.4, 0), (2.6, .6, 2.6), br, (0, 45, 0), NOCOL)
    m.mirror(s0)
    B('sig_crown', 'head', (0, 50.4, 1)); C('sig_crown', (0, 51, 1), (1.7, 3, 1.7), SIG, (0, 45, 0), NOCOL | GLOW); C('sig_crown', (0, 49.6, 1), (3, .7, 3), br, (0, 45, 0), NOCOL)
    # the left shoulder carries a tree
    X('pad_l', (13.6, 41, -3.6), (14.6, 46.5, -2.6), BKK, None, NOCOL)
    for c, s in (((14.1, 47.6, -3.1), (5, 2.6, 5)), ((14.4, 49.6, -3), (3.4, 1.8, 3.4)), ((12.2, 46.4, -2.4), (2.4, 1.6, 2.6)), ((15.8, 46.2, -4.2), (2.4, 1.8, 2.2))): C('pad_l', c, s, LV, None, NOCOL)
    for i, (b, x, y, z, L) in enumerate((('arm_l', 14.9, 34, 1, 6), ('arm_r', -14.9, 33, -1.4, 5), ('chest', 10.7, 38.4, 3.6, 7), ('chest', -10.7, 38.4, -2, 8), ('torso', 7.5, 29, 2, 5), ('fore_l', 15.9, 21, -1, 5))):
        C(b, (x, y-L/2, z), (.25, L, 1.6), LV, None, NOCOL)
    anims(m); return m

def anims(m):
    st = dict(torso=(8, 0, 0), chest=(4, 0, 0), head=(-6, 0, 0), arm_r=(4, 0, -7), fore_r=(-16, 0, 0), arm_l=(4, 0, 7), fore_l=(-16, 0, 0), leg_r=(-7, 0, 0), shin_r=(14, 0, 0), foot_r=(-7, 0, 0), leg_l=(-7, 0, 0), shin_l=(14, 0, 0), foot_l=(-7, 0, 0), pad_r=(0, 0, 0), pad_l=(0, 0, 0))
    P = lambda **o: dict(st, **o)
    def seq(name, L, fr, loop=False, pos=None, sway=1, spin=None, root=None):
        bones = sorted({b for _, p, *_ in fr for b in p} | set(st)); tr = {b: [(f[0], f[1].get(b, st.get(b, (0, 0, 0))), f[2] if len(f) > 2 else 1) for f in fr] for b in bones}
        tr['hips__p'] = pos or [(0, (0, -.3, 0)), (L, (0, -.3, 0))]
        if root: tr['root__p'] = root
        for i in range(5): tr[f'slab{i}'] = [(L*j/8, (-8+sway*4*math.sin(2*math.pi*j/8*max(1, round(L/90))+i), 0, 0), 0) for j in range(9)]
        tr['ring'] = [(0, (0, 0, 0), 0), (L, (0, 0, spin if spin is not None else 0), 0)]
        m.anim(name, L, loop, **tr)
    seq('idle', 140, [(0, P()), (70, P(torso=(10, 0, 0), chest=(6, 0, 0), arm_r=(6, 0, -9), arm_l=(6, 0, 9), head=(-9, 4, 0))), (140, P())], True, [(0, (0, -.3, 0)), (70, (0, -.6, 0)), (140, (0, -.3, 0))])
    def w(s, lift=0):
        lr, sr, ll, sl = -7-20*s, 14+(34 if lift > 0 else 0), -7+20*s, 14+(34 if lift < 0 else 0)
        return P(leg_r=(lr, 0, 0), shin_r=(sr, 0, 0), foot_r=(-lr-sr, 0, 0), leg_l=(ll, 0, 0), shin_l=(sl, 0, 0), foot_l=(-ll-sl, 0, 0), arm_r=(4+16*s, 0, -8), arm_l=(4-16*s, 0, 8), torso=(9, 5*s, 0), chest=(5, 4*s, 2*s), head=(-7, -6*s, 0))
    seq('walk', 96, [(0, w(1)), (24, w(0, -1)), (48, w(-1)), (72, w(0, 1)), (96, w(1))], True, [(0, (0, -1.3, 0)), (24, (0, -.3, 0)), (48, (0, -1.3, 0)), (72, (0, -.3, 0)), (96, (0, -1.3, 0))], 1.5)
    # Kneeling: right knee and right fist on the ground; the arm is the way up.
    kn = dict(torso=(30, 0, 0), chest=(16, 0, 0), head=(-14, 0, 0), leg_r=(-2, 0, 0), shin_r=(92, 0, 0), foot_r=(20, 0, 0), leg_l=(-86, 0, 0), shin_l=(86, 0, 0), foot_l=(0, 0, 0), arm_r=(-83, 10, 0), fore_r=(-2, 0, 0), hand_r=(0, 0, 0), arm_l=(-52, -14, 0), fore_l=(-32, 0, 0), pad_r=(-8, 0, 0), pad_l=(-8, 0, 0))
    seq('spawn', 200, [(0, dict(kn, head=(26, 0, 0))), (70, dict(kn, head=(26, 0, 0))), (100, dict(kn, head=(-20, 0, 0))), (150, P(torso=(-6, 0, 0), chest=(-8, 0, 0), head=(-20, 0, 0), arm_r=(-10, 0, -30), arm_l=(-10, 0, 30))), (176, P(torso=(-10, 0, 0), chest=(-10, 0, 0), head=(-26, 0, 0), arm_r=(-20, 0, -46), arm_l=(-20, 0, 46))), (200, P())], pos=[(0, (0, -9, 0)), (100, (0, -9, 0)), (150, (0, -.3, 0)), (200, (0, -.3, 0))], root=[(0, (0, -34, 0)), (80, (0, 0, 0), 3), (200, (0, 0, 0))], spin=360)
    # Asleep: sunk to the shins, bowed over the fist, breathing slower than the wind.
    zz = dict(kn, torso=(40, 0, 0), chest=(24, 0, 0), head=(34, 0, 0), arm_r=(-90, 10, 0), arm_l=(-64, -14, 0)); rs = dict(kn, head=(-20, 0, 0))
    seq('sleep', 160, [(0, zz), (80, dict(zz, torso=(38.6, 0, 0), chest=(22, 0, 0), head=(31, 0, 0))), (160, zz)], True, pos=[(0, (0, -9, 0)), (80, (0, -8.8, 0)), (160, (0, -9, 0))], sway=.3, spin=0, root=[(0, (0, -4.5, 0)), (160, (0, -4.5, 0))])
    tr = [(6 + 7 * i, dict(zz, torso=(40 - 2 * i, (2 if i % 2 else -2), 0), head=(34 - 4 * i, (3 if i % 2 else -3), 0))) for i in range(8)]
    seq('wake', 200, [(0, zz)] + tr + [(100, rs), (112, rs), (150, P(torso=(-6, 0, 0), chest=(-8, 0, 0), head=(-20, 0, 0), arm_r=(-10, 0, -30), arm_l=(-10, 0, 30))), (176, P(torso=(-10, 0, 0), chest=(-10, 0, 0), head=(-26, 0, 0), arm_r=(-20, 0, -46), arm_l=(-20, 0, 46))), (200, P())], pos=[(0, (0, -9, 0)), (112, (0, -9, 0)), (150, (0, -.3, 0)), (200, (0, -.3, 0))], root=[(0, (0, -4.5, 0)), (56, (0, -4.5, 0)), (150, (0, 0, 0)), (200, (0, 0, 0))], spin=360)
    seq('stomp', 74, [(0, P()), (26, P(leg_r=(-78, 0, 0), shin_r=(70, 0, 0), foot_r=(6, 0, 0), torso=(-8, 0, 4), chest=(-4, 0, 0), arm_r=(20, 0, -26), arm_l=(-30, 0, 26))), (34, P(leg_r=(-82, 0, 0), shin_r=(70, 0, 0), foot_r=(6, 0, 0), torso=(-10, 0, 4), arm_r=(22, 0, -28), arm_l=(-32, 0, 28))), (38, P(leg_r=(-22, 0, 0), shin_r=(26, 0, 0), foot_r=(-4, 0, 0), leg_l=(4, 0, 0), shin_l=(16, 0, 0), torso=(20, 0, 0), chest=(8, 0, 0)), 2), (54, P(leg_r=(-22, 0, 0), shin_r=(26, 0, 0), foot_r=(-4, 0, 0), leg_l=(4, 0, 0), shin_l=(16, 0, 0), torso=(18, 0, 0))), (74, P())], pos=[(0, (0, -.3, 0)), (30, (0, .1, 0)), (38, (0, -1.4, 1)), (54, (0, -1.4, 1)), (74, (0, -.3, 0))])
    # Slam: the fist stays in the ground long enough to climb.
    up = P(arm_r=(-172, 0, -10), fore_r=(-30, 0, 0), torso=(-14, -8, 0), chest=(-10, -6, 0), head=(4, 6, 0), arm_l=(-40, 0, 30), pad_r=(0, 0, -20))
    dn = P(torso=(44, 6, 0), chest=(22, 4, 0), head=(-34, -6, 0), arm_r=(-92, 6, 0), fore_r=(-8, 0, 0), leg_r=(-54, 0, 0), shin_r=(94, 0, 0), foot_r=(-24, 0, 0), leg_l=(-74, 0, 0), shin_l=(80, 0, 0), foot_l=(-6, 0, 0), arm_l=(-10, 0, 34), fore_l=(-50, 0, 0))
    seq('slam', 200, [(0, P()), (30, up), (42, up), (47, dn, 2), (165, dn), (200, P())], pos=[(0, (0, -.3, 0)), (42, (0, 0, 0)), (47, (0, -7.4, 3), 2), (165, (0, -7.5, 3)), (200, (0, -.3, 0))])
    sw0 = P(torso=(26, -34, 0), chest=(16, -22, 0), head=(-20, 48, 0), arm_r=(-20, -30, -60), fore_r=(-10, 0, 0), leg_r=(-30, 0, 0), shin_r=(52, 0, 0), foot_r=(-22, 0, 0), leg_l=(-40, 0, 0), shin_l=(52, 0, 0), foot_l=(-12, 0, 0))
    sw1 = P(torso=(34, 34, 0), chest=(18, 26, 0), head=(-26, -50, 0), arm_r=(-76, 26, 0), fore_r=(-10, 0, 0), leg_r=(-30, 0, 0), shin_r=(52, 0, 0), foot_r=(-22, 0, 0), leg_l=(-40, 0, 0), shin_l=(52, 0, 0), foot_l=(-12, 0, 0))
    seq('sweep', 96, [(0, P()), (34, sw0), (44, sw0), (56, sw1, 1), (72, sw1), (96, P())], pos=[(0, (0, -.3, 0)), (34, (0, -2.4, 0)), (72, (0, -2.4, 0)), (96, (0, -.3, 0))])
    rr = P(torso=(-12, 0, 0), chest=(-14, 0, 0), head=(-28, 0, 0), arm_r=(10, 0, -52), arm_l=(10, 0, 52), fore_r=(-50, 0, 0), fore_l=(-50, 0, 0))
    seq('roar', 100, [(0, P()), (18, P(torso=(22, 0, 0), chest=(12, 0, 0), head=(16, 0, 0))), (30, rr, 3), (80, rr), (100, P())], spin=360)
    seq('boulder', 110, [(0, P()), (26, dict(dn, arm_l=(-92, -6, 0), fore_l=(-8, 0, 0))), (40, dict(dn, arm_l=(-92, -6, 0), fore_l=(-8, 0, 0))), (66, P(arm_r=(-160, 10, 0), arm_l=(-160, -10, 0), fore_r=(-30, 0, 0), fore_l=(-30, 0, 0), torso=(-16, 0, 0), chest=(-10, 0, 0))), (74, P(arm_r=(-160, 10, 0), arm_l=(-160, -10, 0), fore_r=(-30, 0, 0), fore_l=(-30, 0, 0), torso=(-18, 0, 0), chest=(-10, 0, 0))), (80, P(arm_r=(-60, 6, 0), arm_l=(-60, -6, 0), torso=(30, 0, 0), chest=(14, 0, 0), head=(-24, 0, 0)), 2), (92, P(arm_r=(-50, 6, 0), arm_l=(-50, -6, 0), torso=(28, 0, 0), chest=(14, 0, 0), head=(-24, 0, 0))), (110, P())], pos=[(0, (0, -.3, 0)), (26, (0, -7.4, 2)), (40, (0, -7.4, 2)), (66, (0, 0, 0)), (80, (0, -2, 1)), (110, (0, -.3, 0))])
    gz = P(torso=(20, 0, 0), chest=(14, 0, 0), head=(6, 0, 0), arm_r=(-16, 0, -20), arm_l=(-16, 0, 20))
    seq('gaze', 150, [(0, P()), (24, P(torso=(-6, 0, 0), chest=(-8, 0, 0), head=(-20, 0, 0))), (36, dict(gz, head=(10, -34, 0))), (44, dict(gz, head=(10, -34, 0))), (88, dict(gz, head=(10, 34, 0)), 0), (126, dict(gz, head=(0, -10, 0)), 0), (150, P())], pos=[(0, (0, -.3, 0)), (36, (0, -1.6, 0)), (126, (0, -1.6, 0)), (150, (0, -.3, 0))], spin=180)
    fr = [(0, P()), (16, P(torso=(14, 0, 0), head=(10, 0, 0)))]
    for i in range(10): s = 1 if i % 2 else -1; fr.append((24+i*7, P(torso=(8, 13*s, 4*s), chest=(4, 12*s, 7*s), head=(-4, 24*s, 8*s), arm_r=(-10, 0, -34-12*s), arm_l=(-10, 0, 34-12*s))))
    seq('shake', 116, fr+[(116, P())], sway=3)
    seq('swat', 90, [(0, P()), (28, P(arm_l=(-60, 40, 60), fore_l=(-60, 0, 0), torso=(6, 14, 0), chest=(4, 12, 0))), (38, P(arm_l=(-64, 40, 60), fore_l=(-60, 0, 0), torso=(6, 14, 0), chest=(4, 12, 0))), (44, P(arm_l=(-104, -54, 0), fore_l=(-84, 0, 0), torso=(8, -10, 0), chest=(4, -12, 0)), 2), (60, P(arm_l=(-104, -54, 0), fore_l=(-84, 0, 0), torso=(8, -10, 0), chest=(4, -12, 0))), (90, P())])
    seq('kneel', 400, [(0, P(torso=(-10, 0, 0), head=(-26, 0, 0), arm_r=(-30, 0, -40), arm_l=(-30, 0, 40))), (22, kn, 2), (360, dict(kn, torso=(32, 0, 0))), (400, P())], pos=[(0, (0, 0, 0)), (22, (0, -9.6, 1), 2), (360, (0, -9.8, 1)), (400, (0, -.3, 0))])
    fa = dict(kn, torso=(52, 0, 0), chest=(30, 0, 0), head=(20, 0, 0), arm_r=(-70, 0, -30), arm_l=(-70, 0, 30), leg_l=(-20, 0, 0), shin_l=(100, 0, 0), foot_l=(20, 0, 0))
    seq('death', 260, [(0, rr), (50, dict(rr, head=(-34, 0, 0))), (90, kn), (140, dict(kn, head=(-26, 0, 0))), (178, fa, 2), (260, fa)], pos=[(0, (0, -.3, 0)), (50, (0, -.3, 0)), (90, (0, -9.6, 0), 2), (140, (0, -9.6, 0)), (178, (0, -10.5, 3), 2), (260, (0, -10.6, 3))], root=[(0, (0, 0, 0)), (200, (0, 0, 0)), (260, (0, -6, 0), 2)])

if __name__ == '__main__':
    from view import sheet, RES
    import sys
    build().bake(RES+'/rig', RES+'/textures/entity', 2048)
    e = [(34, 30, 74), (0, 26, 0)]; b = [(-34, 44, -70), (0, 26, 0)]
    a = sys.argv[1:] or ['idle:0', 'idle:20:b', 'slam:80', 'kneel:100']
    sheet('orogath', [(q[0], float(q[1]), *(b if len(q) > 2 else e)) for q in (s.split(':') for s in a)], 2 if len(a) < 5 else 4, (800, 800) if len(a) < 5 else (480, 480))
