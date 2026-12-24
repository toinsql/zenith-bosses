from rig import *

def build():
    m = Rig('vesper', 20)
    dark = ramp('0b0a14', '14121f', '1e1b2e', '2b2740', '3b3656', '534d74', '7a739c')
    steel = ramp('1a1a28', '2a2b3e', '3f4159', '5a5d7a', '7f84a3', 'aab0cc', 'dfe4f5')
    silver = ramp('4b4f6b', '7a80a0', 'a9b0cd', 'd3d9ee', 'ffffff')
    cl = ramp('0a0713', '120c22', '1b1233', '281a49', '392563')
    vio = hexc('b78cff'); ice = hexc('d9ccff')
    A = metal(dark, silver, groove=2); A0 = metal(dark, None, groove=1); AG = metal(dark, silver, groove=2, glow=vio)
    S = metal(steel, None); S2 = metal(steel, silver, rivets=True); CL = cloth(cl, silver, 5, ice); CL0 = cloth(cl, None, 4)
    EDGE = glowm('8a55ff', 'cdb2ff'); EYE = glowm('d9c2ff', 'ffffff', .1); BL = metal(ramp('05040a', '0b0916', '141026', '221a3f', '3a2c68'), None, groove=0, glow=vio)

    B, X = m.bone, m.box
    B('root', None, (0, 0, 0)); B('hips', 'root', (0, 2.45, 0)); B('torso', 'hips', (0, 2.6, 0)); B('chest', 'torso', (0, 3.15, 0))
    B('neck', 'chest', (0, 4.0, .02)); B('head', 'neck', (0, 4.12, .04)); B('halo', 'chest', (0, 4.55, -.62))
    # pelvis, belt
    X('hips', (-.42, 2.3, -.28), (.42, 2.62, .28), A0); X('hips', (-.48, 2.52, -.33), (.48, 2.68, .33), S2)
    m.cbox('hips', (0, 2.58, .36), (.3, .3, .1), EDGE, (0, 0, 45)); m.cbox('hips', (0, 2.58, .35), (.42, .42, .06), S, (0, 0, 45))
    # torso
    X('torso', (-.36, 2.62, -.25), (.36, 3.2, .25), A0); X('torso', (-.4, 2.8, -.28), (.4, 2.95, .28), A); X('torso', (-.44, 3.0, -.3), (.44, 3.15, .3), A)
    X('chest', (-.62, 3.12, -.36), (.62, 3.95, .34), A); X('chest', (-.5, 3.3, .3), (.5, 3.86, .47), AG)
    m.cbox('chest', (0, 3.6, .47), (.3, .3, .12), EDGE, (0, 0, 45)); m.cbox('chest', (0, 3.6, .45), (.46, .46, .1), S, (0, 0, 45))
    m.cbox('chest', (-.33, 3.72, .44), (.5, .08, .1), S, (0, 0, -24)); m.cbox('chest', (.33, 3.72, .44), (.5, .08, .1), S, (0, 0, 24))
    X('chest', (-.56, 3.9, -.42), (.56, 4.08, .3), S2); X('chest', (-.42, 4.0, -.46), (.42, 4.3, -.3), A)  # collar
    m.cbox('chest', (-.46, 4.12, -.2), (.1, .36, .5), A, (0, 0, 14)); m.cbox('chest', (.46, 4.12, -.2), (.1, .36, .5), A, (0, 0, -14))
    X('neck', (-.16, 3.95, -.14), (.16, 4.2, .18), A0)
    # helm: narrow, with a tall split visor and crescent horns
    X('head', (-.3, 4.16, -.3), (.3, 4.78, .3), A); X('head', (-.33, 4.62, -.33), (.33, 4.84, .33), S2)
    X('head', (-.24, 4.12, .24), (.24, 4.66, .4), S); m.cbox('head', (0, 4.34, .41), (.12, .56, .08), silver_m(steel)); m.cbox('head', (0, 4.08, .34), (.16, .2, .16), S, (20, 0, 0))
    m.cbox('head', (-.14, 4.5, .41), (.17, .055, .04), EYE, (0, 0, -12), NOCOL); m.cbox('head', (.14, 4.5, .41), (.17, .055, .04), EYE, (0, 0, 12), NOCOL)
    for i in range(8):  # crescent crest: two arcs that nearly close above the helm
        t = i/7; a = math.radians(-62+t*118); r = .74; w = .2*(1-t)**.7+.05
        for sx in (-1, 1):
            m.cbox('head', (sx*r*math.cos(a)*.94, 4.98+r*math.sin(a), -.06), (w, .25, .13+.08*(1-t)), S if i < 6 else EDGE, (0, 0, sx*math.degrees(a)), NOCOL)
    # halo ring: thick at the base, thin at the top
    n = 28
    for i in range(n):
        a = i/n*2*math.pi; k = .5-.5*math.sin(a); r = 1.18
        m.cbox('halo', (r*math.cos(a), 4.55+r*math.sin(a), -.62), (.07+.17*k, .29, .07+.05*k), EDGE if i % 7 else S, (0, 0, math.degrees(a)), NOCOL)
    for i in range(8):
        a = i/8*2*math.pi+math.pi/8; r = 1.5+.12*(i % 2)
        m.cbox('halo', (r*math.cos(a), 4.55+r*math.sin(a), -.62), (.44 if i % 2 else .26, .06, .05), S, (0, 0, math.degrees(a)), NOCOL)

    s0 = len(m.boxes)
    # arms
    B('arm_r', 'chest', (-.8, 3.8, 0)); B('pad_r', 'arm_r', (-.8, 3.86, 0)); B('fore_r', 'arm_r', (-.88, 2.95, 0)); B('hand_r', 'fore_r', (-.88, 2.1, .02))
    X('arm_r', (-1.06, 3.0, -.17), (-.7, 3.86, .17), A0); X('arm_r', (-1.09, 3.18, -.2), (-.67, 3.4, .2), A)
    X('pad_r', (-1.3, 3.72, -.36), (-.62, 4.06, .36), A); m.cbox('pad_r', (-1.1, 4.02, 0), (.52, .16, .86), S2, (0, 0, 16)); m.cbox('pad_r', (-1.24, 3.66, 0), (.2, .34, .7), A, (0, 0, -14))
    m.cbox('pad_r', (-1.36, 4.2, 0), (.62, .13, .15), S, (0, 0, -38), NOCOL); m.cbox('pad_r', (-1.52, 4.36, 0), (.34, .08, .09), EDGE, (0, 0, -52), NOCOL)
    m.cbox('pad_r', (-1.3, 4.05, -.28), (.42, .1, .11), S, (0, 20, -30), NOCOL)
    X('fore_r', (-1.07, 2.12, -.18), (-.69, 2.98, .2), A); X('fore_r', (-1.12, 2.4, -.22), (-.66, 2.72, .1), AG); m.cbox('fore_r', (-1.13, 2.92, -.1), (.12, .46, .22), S, (28, 0, 10), NOCOL)
    X('hand_r', (-1.03, 1.86, -.15), (-.73, 2.14, .2), S)
    # legs
    B('leg_r', 'hips', (-.28, 2.4, 0)); B('shin_r', 'leg_r', (-.3, 1.32, 0)); B('foot_r', 'shin_r', (-.3, .24, 0))
    X('leg_r', (-.5, 1.3, -.22), (-.08, 2.42, .22), A0); X('leg_r', (-.55, 1.7, -.26), (-.06, 2.3, .26), A); X('leg_r', (-.62, 2.0, -.24), (-.46, 2.55, .24), S2)
    X('shin_r', (-.5, .22, -.2), (-.1, 1.34, .2), A); X('shin_r', (-.46, .3, .16), (-.14, 1.1, .28), AG); m.cbox('shin_r', (-.3, 1.32, .2), (.36, .36, .22), S, (0, 0, 45)); m.cbox('shin_r', (-.3, 1.5, .3), (.1, .4, .1), S, (-16, 0, 0), NOCOL)
    X('foot_r', (-.5, 0, -.24), (-.1, .26, .34), A); X('foot_r', (-.42, 0, .32), (-.18, .18, .56), S)
    # tassets
    B('tas_r', 'hips', (-.44, 2.5, 0)); m.cbox('tas_r', (-.56, 2.18, 0), (.1, .66, .56), A, (0, 0, -10)); m.cbox('tas_r', (-.63, 1.76, 0), (.08, .4, .44), A, (0, 0, -8))
    m.mirror(s0)

    # greatsword: along +Z from the hand, so that a raised arm points it at the sky
    B('sword', 'hand_r', (-.88, 2.0, .04)); sx, sy = -.88, 2.0
    m.cbox('sword', (sx, sy, -.05), (.11, .11, 1.25), cloth(cl, None, 2)); m.cbox('sword', (sx, sy, -.72), (.2, .2, .2), EDGE, (0, 0, 45)); m.cbox('sword', (sx, sy, -.6), (.16, .16, .1), S)
    m.cbox('sword', (sx, sy, .6), (.16, .34, .22), S2); m.cbox('sword', (sx, sy, .74), (.1, .26, .26), EDGE, (45, 0, 0))
    for i in range(8):  # crescent guard: two horns that curve towards the tip
        a = math.radians(4+i*15)
        for q in (-1, 1): m.cbox('sword', (sx, sy+q*(.14+.6*math.sin(a)), .62+.6*(1-math.cos(a))), (.13-.007*i, .2, .22*(1-i/9)+.03), S if i < 7 else EDGE, (q*math.degrees(a), 0, 0), NOCOL)
    L = 3.5
    for i in range(9):
        z0 = .7+i*L/9; w = (.50, .44, .42, .42, .43, .45, .47, .4, .22)[i]
        X('sword', (sx-.05, sy-w/2, z0), (sx+.05, sy+w/2, z0+L/9+.002), BL)
        for q in (-1, 1): X('sword', (sx-.022, sy+q*(w/2-.01), z0), (sx+.022, sy+q*(w/2+.055), z0+L/9), EDGE, None, NOCOL)
    m.cbox('sword', (sx, sy, .7+L+.06), (.05, .22, .22), EDGE, (45, 0, 0), NOCOL)
    B('blade_a', 'sword', (sx, sy, 1.0)); B('blade_b', 'sword', (sx, sy, 4.35))
    B('grip_l', 'sword', (sx, sy, -.45))

    # cape: three strips of five links in the galaxy material, plus a mantle
    for ci, (cx, w) in enumerate(((-.52, .54), (0, .56), (.52, .54))):
        par = 'chest'
        for k in range(5):
            y1 = 4.0-k*.76; n = f'cape{ci}{k}'; B(n, par, (cx, y1, -.44-.0*k)); par = n; ww = w*(1+.13*k)
            X(n, (cx-ww/2, y1-.78, -.47), (cx+ww/2, y1, -.42), cloth(cl, silver if k == 4 else None, 4, ice), None, GALAXY | NOCOL)
    X('chest', (-.82, 3.72, -.52), (.82, 4.04, -.34), CL0)
    for k in range(3):
        y1 = 2.5-k*.62; n = f'tab{k}'; B(n, 'hips' if k == 0 else f'tab{k-1}', (0, y1, .3)); X(n, (-.22+.02*k, y1-.64, .27), (.22-.02*k, y1, .33), CL, None, NOCOL)
    anims(m); return m

def silver_m(r):
    return metal(r, None, mid=.75)

def anims(m):
    A = m.anim
    # Shared ready stance: sword low to the right, weight on the back leg.
    st = dict(hips=(0, -18, 0), torso=(8, -8, 0), chest=(4, -6, 0), head=(-6, 28, 0), arm_r=(18, 0, -14), fore_r=(-28, 0, 0), sword=(6, 20, 0), arm_l=(-6, 0, 16), fore_l=(-34, 0, 0),
              leg_r=(16, 0, -8), shin_r=(14, 0, 0), foot_r=(-22, 0, 0), leg_l=(-22, 0, 8), shin_l=(26, 0, 0), foot_l=(-4, 0, 0))
    def S(**o): return dict(st, **o)
    def seq(name, length, frames, loop=False, pos=None, extra=None):
        """frames: [(t, pose dict, ease)]. Bones missing from a pose keep the stance."""
        bones = sorted({b for _, p, *_ in frames for b in p} | set(st)); tr = {}
        for b in bones: tr[b] = [(f[0], f[1].get(b, st.get(b, (0, 0, 0))), f[2] if len(f) > 2 else 1) for f in frames]
        if pos: tr['hips__p'] = pos
        tr.update(extra or {}); A(name, length, loop, **tr)
    def flow(L, amt=1, back=10, n=2):
        """Cape and tabard sway, delayed down each chain."""
        d = {}
        for c in range(3):
            for k in range(5):
                d[f'cape{c}{k}'] = [(L*i/8, ((back if k == 0 else back*.35)+amt*(4+2*k)*math.sin(2*math.pi*(n*i/8)-k*.7+c*.5), 0, amt*2.5*math.sin(2*math.pi*n*i/8+c-k*.5)), 0) for i in range(9)]
        for k in range(3): d[f'tab{k}'] = [(L*i/8, (-6-amt*5*math.sin(2*math.pi*(n*i/8)-k*.8), 0, 0), 0) for i in range(9)]
        return d
    halo = lambda L, deg=0: dict(halo=[(0, (0, 0, 0), 0), (L, (0, 0, deg), 0)])

    seq('idle', 80, [(0, S()), (40, S(torso=(11, -8, 0), chest=(6, -6, 0), arm_r=(20, 0, -15), arm_l=(-8, 0, 18), head=(-9, 28, 0))), (80, S())], True, [(0, (0, -.12, 0)), (40, (0, -.17, 0)), (80, (0, -.12, 0))], {**flow(80, 1, 9), **halo(80, 360/7*0)})
    wk = lambda s: S(hips=(0, -10+6*s, 0), leg_r=(28*s, 0, -4), shin_r=(12+20*(s < 0), 0, 0), foot_r=(-6, 0, 0), leg_l=(-28*s, 0, 4), shin_l=(12+20*(s > 0), 0, 0), foot_l=(-6, 0, 0), arm_l=(20*s, 0, 12), torso=(10, -4*s, 0))
    seq('walk', 32, [(0, wk(1)), (16, wk(-1)), (32, wk(1))], True, [(0, (0, -.14, 0)), (8, (0, -.04, 0)), (16, (0, -.14, 0)), (24, (0, -.04, 0)), (32, (0, -.14, 0))], flow(32, .8, 22))
    # Spawn: kneels behind the planted sword, then rises.
    kneel = dict(hips=(0, 0, 0), torso=(26, 0, 0), chest=(10, 0, 0), head=(22, 0, 0), arm_r=(-62, 34, 0), fore_r=(-34, 0, 0), sword=(146, 0, 0), arm_l=(-62, -34, 0), fore_l=(-44, 0, 0), leg_r=(20, 0, 0), shin_r=(88, 0, 0), foot_r=(20, 0, 0), leg_l=(-88, 0, 0), shin_l=(92, 0, 0), foot_l=(-4, 0, 0))
    seq('spawn', 110, [(0, kneel), (50, kneel), (76, dict(kneel, torso=(4, 0, 0), chest=(-8, 0, 0), head=(-14, 0, 0), leg_l=(-14, 0, 4), shin_l=(14, 0, 0), leg_r=(6, 0, -4), shin_r=(6, 0, 0), foot_r=(-8, 0, 0), arm_r=(-52, 24, 0), arm_l=(-52, -24, 0), fore_r=(-24, 0, 0), sword=(108, 0, 0))), (92, S(arm_r=(-150, 0, -10), fore_r=(-10, 0, 0), sword=(80, 0, 0), torso=(-8, 0, 0), head=(-10, 0, 0)), 3), (110, S())], False,
        [(0, (0, -1.18, 0)), (50, (0, -1.18, 0)), (76, (0, -.05, 0)), (110, (0, -.12, 0))], flow(110, .6, 6, 1))
    seq('sleep', 100, [(0, kneel), (50, dict(kneel, torso=(28, 0, 0), chest=(12, 0, 0), head=(26, 0, 0))), (100, kneel)], True, [(0, (0, -1.18, 0)), (50, (0, -1.21, 0)), (100, (0, -1.18, 0))], flow(100, .3, 6, 1))
    # Combo: right-to-left cleave, backhand, then a held overhead that breaks the rhythm.
    w1 = S(hips=(0, -46, 0), torso=(6, -30, 0), chest=(0, -26, 0), head=(-4, 88, 0), arm_r=(-62, -58, -20), fore_r=(-46, 0, 0), sword=(46, -20, 0), arm_l=(-70, 30, 0), fore_l=(-60, 0, 0), leg_l=(-30, 0, 8), leg_r=(26, 0, -8))
    h1 = S(hips=(0, 30, 0), torso=(14, 22, 0), chest=(8, 24, 0), head=(-10, -66, 0), arm_r=(-84, 46, 0), fore_r=(-8, 0, 0), sword=(76, 0, 0), arm_l=(20, 0, 34), leg_l=(-36, 0, 6), shin_l=(40, 0, 0), leg_r=(34, 0, -6))
    f1 = dict(h1, chest=(8, 40, 0), torso=(14, 34, 0), head=(-10, -84, 0), arm_r=(-70, 72, 10), sword=(70, 0, 0))
    h2 = S(hips=(0, -34, 0), torso=(12, -26, 0), chest=(6, -30, 0), head=(-8, 80, 0), arm_r=(-86, -56, 0), fore_r=(-6, 0, 0), sword=(76, 0, 0), arm_l=(12, 0, 30), leg_r=(-34, 0, -6), shin_r=(38, 0, 0), leg_l=(32, 0, 6), shin_l=(10, 0, 0))
    ov = S(hips=(0, -6, 0), torso=(-16, 0, 0), chest=(-16, 0, 0), head=(10, 6, 0), arm_r=(-176, 8, -8), fore_r=(-26, 0, 0), sword=(-34, 0, 0), arm_l=(-168, -14, 8), fore_l=(-40, 0, 0), leg_l=(-30, 0, 6), shin_l=(20, 0, 0))
    sl = S(hips=(0, 0, 0), torso=(40, 0, 0), chest=(22, 0, 0), head=(-30, 0, 0), arm_r=(-66, 22, 0), fore_r=(-6, 0, 0), sword=(44, 0, 0), arm_l=(-64, -26, 0), fore_l=(-14, 0, 0), leg_l=(-58, 0, 6), shin_l=(62, 0, 0), leg_r=(36, 0, -6), shin_r=(20, 0, 0))
    seq('combo', 78, [(0, S()), (12, w1), (15, w1), (19, h1, 2), (24, f1, 3), (29, f1), (33, h2, 2), (38, h2), (50, ov), (59, ov), (63, sl, 2), (70, sl), (78, S())], False,
        [(0, (0, -.12, 0)), (15, (0, -.2, -.1)), (19, (0, -.3, .3)), (33, (0, -.3, .3)), (50, (0, 0, -.1)), (59, (0, .05, -.1)), (63, (0, -.62, .3)), (70, (0, -.62, .3)), (78, (0, -.12, 0))], flow(78, 1.6, 14, 4))
    # Dash thrust
    dw = S(hips=(0, -40, 0), torso=(24, -20, 0), chest=(8, -20, 0), head=(-20, 78, 0), arm_r=(34, -40, -16), fore_r=(-92, 0, 0), sword=(60, 0, 0), arm_l=(-84, 10, 0), fore_l=(-8, 0, 0), leg_l=(-60, 0, 8), shin_l=(70, 0, 0), leg_r=(30, 0, -8), shin_r=(34, 0, 0))
    dh = S(hips=(0, 20, 0), torso=(38, 14, 0), chest=(14, 16, 0), head=(-46, -48, 0), arm_r=(-112, 10, 0), fore_r=(0, 0, 0), sword=(66, 0, 0), arm_l=(52, 0, 28), leg_l=(-70, 0, 4), shin_l=(56, 0, 0), leg_r=(50, 0, -4), shin_r=(16, 0, 0))
    seq('dash', 40, [(0, S()), (12, dw), (17, dw), (20, dh, 2), (28, dh), (40, S())], False, [(0, (0, -.12, 0)), (12, (0, -.55, -.2)), (17, (0, -.6, -.2)), (20, (0, -.55, .3)), (28, (0, -.5, .3)), (40, (0, -.12, 0))], flow(40, 1.2, 38, 3))
    # Crescents: three rising cuts that throw moons
    up0 = S(hips=(0, -30, 0), torso=(20, -20, 0), chest=(6, -20, 0), head=(-16, 62, 0), arm_r=(26, -20, -26), fore_r=(-10, 0, 0), sword=(24, 0, 0), leg_l=(-40, 0, 8), shin_l=(48, 0, 0))
    up1 = S(hips=(0, 26, 0), torso=(-10, 18, 0), chest=(-12, 18, 0), head=(6, -52, 0), arm_r=(-150, 30, 20), fore_r=(-6, 0, 0), sword=(66, 0, 0), arm_l=(30, 0, 30))
    seq('crescent', 66, [(0, S()), (12, up0), (16, up1, 2), (22, up1), (28, w1), (32, h1, 2), (38, f1), (46, ov), (50, sl, 2), (58, sl), (66, S())], False, [(0, (0, -.12, 0)), (12, (0, -.4, 0)), (16, (0, .1, 0)), (32, (0, -.2, .1)), (46, (0, .1, 0)), (50, (0, -.6, .2)), (58, (0, -.6, .2)), (66, (0, -.12, 0))], flow(66, 1.5, 16, 4))
    # Leap slam: the body itself is moved by the server; the pose tucks and comes down with the blade
    lp = dict(ov, leg_l=(-70, 0, 6), shin_l=(90, 0, 0), leg_r=(-20, 0, -6), shin_r=(80, 0, 0), torso=(-26, 0, 0))
    seq('leap', 58, [(0, S()), (10, dict(dw, head=(-30, 60, 0))), (16, lp, 3), (30, lp), (34, sl, 2), (46, sl), (58, S())], False, [(0, (0, -.12, 0)), (10, (0, -.9, 0)), (14, (0, .1, 0)), (30, (0, 0, 0)), (34, (0, -.62, .2)), (46, (0, -.62, .2)), (58, (0, -.12, 0))], flow(58, 1.4, 34, 2))
    # Gravity well: plants the sword, pulls, then rips it out
    pl = dict(kneel, torso=(18, 0, 0), leg_l=(-60, 0, 0), shin_l=(64, 0, 0), leg_r=(10, 0, 0), shin_r=(52, 0, 0), foot_r=(16, 0, 0), sword=(134, 0, 0))
    seq('gravity', 104, [(0, S()), (14, ov), (18, pl, 2), (74, pl), (80, dict(up0, torso=(30, -20, 0)), 1), (85, up1, 2), (94, up1), (104, S())], False, [(0, (0, -.12, 0)), (14, (0, .1, 0)), (18, (0, -.72, 0)), (74, (0, -.75, 0)), (85, (0, .1, 0)), (104, (0, -.12, 0))], {**flow(104, 2.4, -14, 8), **halo(104, 720)})
    # Star rain and moonfall: sword to the sky
    sk = S(hips=(0, 0, 0), torso=(-10, 0, 0), chest=(-12, 0, 0), head=(-24, 0, 0), arm_r=(-172, 0, -6), fore_r=(-4, 0, 0), sword=(84, 0, 0), arm_l=(-20, 0, 62), fore_l=(-20, 0, 0), leg_r=(0, 0, -10), shin_r=(0, 0, 0), foot_r=(0, 0, 0), leg_l=(0, 0, 10), shin_l=(0, 0, 0), foot_l=(0, 0, 0))
    seq('stars', 90, [(0, S()), (14, sk), (76, dict(sk, torso=(-14, 0, 0))), (90, S())], False, [(0, (0, -.12, 0)), (14, (0, .9, 0)), (45, (0, 1.2, 0)), (76, (0, .9, 0)), (90, (0, -.12, 0))], {**flow(90, 2, 18, 5), **halo(90, 360)})
    seq('moonfall', 170, [(0, S()), (16, sk), (120, dict(sk, torso=(-16, 0, 0), arm_l=(-168, 0, 10))), (130, sl, 2), (150, sl), (170, S())], False, [(0, (0, -.12, 0)), (20, (0, 4.0, 0)), (120, (0, 5.2, 0)), (130, (0, -.62, 0), 2), (150, (0, -.62, 0)), (170, (0, -.12, 0))], {**flow(170, 2.4, 20, 9), **halo(170, 1080)})
    # Thousand cuts: spins in the air, then hangs
    fr = [(0, S()), (14, dict(w1, torso=(-6, -30, 0)))]; ex = []
    for i in range(8): fr.append((18+i*5, h1 if i % 2 == 0 else h2, 0))
    fr += [(66, ov), (74, ov), (78, sl, 2), (92, sl), (104, S())]
    seq('cuts', 104, fr, False, [(0, (0, -.12, 0)), (14, (0, 1.1, 0)), (58, (0, 1.3, 0)), (74, (0, 1.6, 0)), (78, (0, -.62, 0), 2), (92, (0, -.62, 0)), (104, (0, -.12, 0))], {**flow(104, 2.6, 26, 9), 'root': [(0, (0, 0, 0), 0), (16, (0, 0, 0), 0), (58, (0, 1440, 0), 0), (104, (0, 1440, 0), 0)]})
    # Transformation, stagger, death
    seq('ascend', 130, [(0, S()), (14, pl), (50, dict(pl, head=(40, 0, 0))), (64, sk, 3), (112, dict(sk, arm_r=(-60, 0, -70), arm_l=(-60, 0, 70), chest=(-24, 0, 0), head=(-34, 0, 0), sword=(0, -40, 0))), (130, S())], False, [(0, (0, -.12, 0)), (14, (0, -.72, 0)), (50, (0, -.78, 0)), (64, (0, 2.0, 0), 3), (112, (0, 2.6, 0)), (130, (0, -.12, 0))], {**flow(130, 3, 24, 9), **halo(130, 1440)})
    sg = dict(kneel, torso=(34, 0, 0), head=(30, 0, 0), arm_l=(10, 0, 20), fore_l=(-10, 0, 0))
    seq('stagger', 100, [(0, S(torso=(-24, 0, 0), head=(-20, 0, 0), arm_r=(10, 0, -50), arm_l=(10, 0, 50))), (12, sg), (82, dict(sg, torso=(38, 0, 0))), (100, S())], False, [(0, (0, -.12, 0)), (12, (0, -1.18, 0)), (82, (0, -1.18, 0)), (100, (0, -.12, 0))], flow(100, .5, 4, 2))
    seq('death', 140, [(0, S(torso=(-20, 0, 0), head=(-20, 0, 0))), (20, sg), (90, dict(sg, head=(44, 0, 0))), (140, dict(sg, head=(50, 0, 0), torso=(44, 0, 0)))], False, [(0, (0, -.12, 0)), (20, (0, -1.18, 0)), (140, (0, -1.24, 0))], flow(140, .5, 4, 2))

if __name__ == '__main__':
    from view import sheet, RES
    build().bake(RES+'/rig', RES+'/textures/entity')
    e = [(5.5, 4.2, 10), (0, 3.6, 0)]; b = [(-4.2, 3.8, -7), (0, 2.6, 0)]
    import sys
    if len(sys.argv) > 1:
        sheet('vesper', [(a, float(t), *(e if len(q) == 0 else b)) for a, t, *q in (s.split(':') for s in sys.argv[1:])], 4)
    else: sheet('vesper', [('idle', 0, *e), ('idle', 40, *b), ('walk', 0, *e), ('combo', 14, *e), ('combo', 19, *e), ('combo', 33, *e), ('combo', 55, *e), ('combo', 65, *e)], 4)
