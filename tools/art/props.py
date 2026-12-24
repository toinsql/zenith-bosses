"""Everything that is not a boss: the ghost ship, its crew, the fallen of the sky, crystals and hourglasses."""
from rig import *
from ismare import marble, SKIN, GOLD, DEEP, FOAM

def ship():
    m = Rig('ship', 5); m.mat = 'ghost'
    wd = ramp('0c1614', '16282a', '23403d', '34594f', '4c7a68', '74a78c'); dk = ramp('0a1012', '131d1f', '1f2e2f', '30474a'); sl = ramp('1a3a38', '2c5a52', '46877a', '72bba6', 'aee6d2'); irn = ramp('101518', '1e272b', '333f44', '55656a')
    gh = hexc('4dffc0'); W = wood(wd, 5); WD = wood(dk, 4); WT = wood(wd, 5, ramp('5a4a20', '8f7a36', 'cbb05c')); SL = cloth(sl, None, 9, gh); I = metal(irn, None, groove=1); BN = bone_tex(ramp('4d5a4c', '7d8d74', 'aab798', 'd0d9bd', 'f0f4de')); L = glowm('3dffb4', 'eafff4', .3); WIN = glowm('2fd99a', 'd8ffec', .4)
    B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('hull', 'root', (0, 0, 0)); N = NOCOL
    # hull from keel to deck, bow at +Z
    n = 15
    for i in range(n):
        u = i/(n-1); z = -19+u*40; w = 6.2*math.sin(math.pi*min(1, .30+u*.72))**.7 if u > .45 else 5.6+u*1.2; w = max(w, .9); lift = 5.5*max(0, u-.72)**1.1*2.2+2.4*max(0, .16-u)*4
        for y0, y1, k in ((-6.5, -4, .35), (-4, -1.6, .72), (-1.6, 1.2, .95), (1.2, 3.6, 1.04)):
            C('hull', (0, (y0+y1)/2+lift, z), (w*2*k, y1-y0+.1, 3.05), W if y0 > -4 else WD, None, N)
        for sx in (-1, 1): C('hull', (sx*w*1.04, 4.3+lift, z), (.5, 1.5, 3.05), WT, None, N)
        if 2 <= i <= 11 and i % 2 == 0:
            for sx in (-1, 1): C('hull', (sx*w*1.0, 1.6+lift, z), (1.2, 1.5, 1.5), WD, None, N); C('hull', (sx*(w+1.0), 1.6+lift, z), (2.6, .8, .8), I, None, N); C('hull', (sx*(w+2.3), 1.6+lift, z), (.3, .5, .5), L, None, N)
    X('hull', (-5.6, 3.4, -20), (5.6, 8.4, -11), WT, None, N); X('hull', (-6.0, 8.2, -20.6), (6.0, 9.0, -10.4), WD, None, N); X('hull', (-5.2, 9, -20.4), (5.2, 10.4, -19.6), WT, None, N)
    for x in (-3.6, -1.2, 1.2, 3.6): X('hull', (x-.8, 4.6, -20.25), (x+.8, 7.2, -19.9), WIN, None, N)
    for sx in (-1, 1): C('hull', (sx*4.8, 11.4, -20.2), (1.2, 1.8, 1.2), L, None, N); C('hull', (sx*4.8, 12.6, -20.2), (1.6, .5, 1.6), I, None, N); X('hull', (sx*5.62, 5, -18), (sx*5.9, 7, -13), WIN, None, N)
    # figurehead: a skull with horns
    C('hull', (0, 8.4, 23.0), (3.2, 3.2, 3.4), BN, (12, 0, 0), N); C('hull', (0, 6.6, 23.4), (2.4, 1.2, 2.6), BN, (20, 0, 0), N)
    for sx in (-1, 1): C('hull', (sx*.8, 8.6, 24.8), (.9, .8, .3), L, None, N); C('hull', (sx*2.4, 10.2, 22.4), (.7, 3.4, .7), BN, (-20, 0, -sx*34), N)
    C('hull', (0, 10.6, 26), (.9, .9, 13), WD, (-22, 0, 0), N)
    for mi, (z, H, sw) in enumerate(((-7, 25, 13), (4, 30, 16), (14, 22, 11))):
        b = f'mast{mi}'; B(b, 'hull', (0, 4, z)); C(b, (0, 4+H/2, z), (1.1, H, 1.1), WD, None, N); C(b, (0, 4+H*.78, z), (3.4, .6, 3.4), W, None, N); C(b, (0, 4+H, z), (.5, 3, .5), WD, None, N)
        for k, (y, q) in enumerate(((.68, 1), (.98, .74))):
            yy = 4+H*y; ww = sw*q; C(b, (0, yy, z), (ww+2, .6, .6), WD, (0, 0, 0), N); s = f'sail{mi}{k}'; B(s, b, (0, yy, z+.4))
            for j in range(5): x = (j-2)*ww/5; hh = H*.27*q*(1-.16*((j*7+mi*3+k) % 3)); C(s, (x, yy-hh/2, z+.7+.5*math.cos((j-2)*.6)), (ww/5*.97, hh, .16), SL, None, GALAXY | N)
        C(b, (1.4, 4+H+1.2, z), (2.6, 1.4, .1), SL, None, GALAXY | N)
    B('muzzle', 'hull', (0, 1.6, 0))
    def cl(name, L, loop, hull, p, w=1.): m.anim(name, L, loop, hull=hull, hull__p=p, **{f'sail{a}{b}': wave(L, max(1, L//60), (7*w, 0, 0), a+b, (-10, 0, 0)) for a in range(3) for b in range(2)})
    cl('idle', 160, True, wave(160, 1, (2.4, 0, 3.4), .6), wave(160, 1, (0, 1.4, 0)))
    cl('fire', 30, False, [(0, (0, 0, 0)), (4, (0, 0, 5), 3), (30, (0, 0, 0))], [(0, (0, 0, 0)), (30, (0, 0, 0))], 2)
    cl('sink', 160, False, [(0, (0, 0, 0)), (160, (38, 0, 24), 2)], [(0, (0, 0, 0)), (160, (0, -40, 0), 2)], 2)
    return m

def humanoid(name, mat, d, parts):
    m = Rig(name, d); m.mat = mat; parts(m)
    st = dict(torso=(6, 0, 0), head=(-4, 0, 0), arm_r=(-20, 0, -10), fore_r=(-40, 0, 0), arm_l=(-10, 0, 12), fore_l=(-24, 0, 0), leg_r=(0, 0, -3), leg_l=(0, 0, 3), shin_r=(4, 0, 0), shin_l=(4, 0, 0)); c = Clips(m, st); P = c.P
    w = lambda s: P(leg_r=(30*s, 0, -2), leg_l=(-30*s, 0, 2), shin_r=(10+26*(s < 0), 0, 0), shin_l=(10+26*(s > 0), 0, 0), arm_l=(26*s, 0, 12), torso=(12, 8*s, 0), head=(-10, -8*s, 0))
    wg = lambda L, a: {b: wave(L, max(1, L//30), (0, 0, a*(1 if b.endswith('_r') else -1)), 0) for b in ('wing_r', 'wing_l') if b in m.idx}
    c.seq('idle', 60, [(0, P()), (30, P(torso=(9, 0, 0), arm_r=(-16, 0, -13))), (60, P())], True, None, wg(60, 18))
    c.seq('walk', 24, [(0, w(1)), (12, w(-1)), (24, w(1))], True, None, wg(24, 26))
    up = P(torso=(-8, -16, 0), arm_r=(-160, 0, -16), fore_r=(-30, 0, 0)); dn = P(torso=(26, 16, 0), arm_r=(-50, 20, 0), fore_r=(-6, 0, 0), leg_l=(-34, 0, 3), shin_l=(30, 0, 0), leg_r=(24, 0, -3))
    c.seq('attack', 26, [(0, P()), (10, up), (13, up), (16, dn, 2), (20, dn), (26, P())], False, None, wg(26, 30))
    c.seq('spawn', 40, [(0, P(torso=(40, 0, 0), head=(20, 0, 0))), (26, P(torso=(30, 0, 0))), (40, P())], False, [(0, (0, -2.4, 0)), (26, (0, 0, 0), 3), (40, (0, 0, 0))], wg(40, 30))
    c.seq('death', 30, [(0, P(torso=(-20, 0, 0), head=(-30, 0, 0), arm_r=(-10, 0, -60), arm_l=(-10, 0, 60))), (30, P(torso=(50, 0, 0), head=(30, 0, 0), leg_r=(-60, 0, 0), shin_r=(100, 0, 0), leg_l=(-60, 0, 0), shin_l=(100, 0, 0)))], False, [(0, (0, 0, 0)), (30, (0, -.8, 0), 2)], wg(30, 6))
    return m

def crew_parts(m):
    bn = bone_tex(ramp('4d5a4c', '7d8d74', 'aab798', 'd0d9bd', 'f0f4de')); K = cloth(ramp('10282c', '1a3f42', '2a5e5c', '4b8a80'), None, 4); R = cloth(ramp('2a0c10', '4d181d', '7a2a2e', 'a84a48'), None, 4); L0 = metal(ramp('120d0a', '231813', '3a281e', '563d2d'), None); I = metal(ramp('10161a', '1e282e', '323f46', '4d5d63', '748588'), None); E = glowm('3dffb4', 'eafff4', .2)
    B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('hips', 'root', (0, .95, 0)); B('torso', 'hips', (0, 1.0, 0)); B('head', 'torso', (0, 1.62, 0))
    X('hips', (-.22, .82, -.15), (.22, 1.04, .15), L0); X('torso', (-.25, 1.0, -.14), (.25, 1.62, .14), K); X('torso', (-.12, 1.02, .1), (.12, 1.55, .17), bn); X('torso', (-.27, .96, -.17), (.27, 1.06, .17), R)
    X('head', (-.18, 1.64, -.18), (.18, 1.98, .18), bn); X('head', (-.2, 1.88, -.2), (.2, 2.04, .2), R); C('head', (.2, 1.86, -.16), (.08, .3, .08), R, (0, 0, 20), NOCOL)
    for sx in (-1, 1): C('head', (sx*.08, 1.82, .18), (.08, .07, .03), E, None, NOCOL)
    s0 = len(m.boxes)
    for a, p, y in (('arm_r', 'torso', 1.54), ): B(a, p, (-.33, y, 0)); B('fore_r', a, (-.34, 1.2, 0)); X(a, (-.42, 1.18, -.09), (-.25, 1.6, .09), K); X('fore_r', (-.4, .82, -.06), (-.28, 1.2, .06), bn)
    B('leg_r', 'hips', (-.12, .9, 0)); B('shin_r', 'leg_r', (-.12, .46, 0)); X('leg_r', (-.21, .44, -.1), (-.03, .92, .1), K); X('shin_r', (-.17, .08, -.06), (-.07, .46, .06), bn); X('shin_r', (-.2, 0, -.1), (-.04, .14, .18), L0); m.mirror(s0)
    B('sword', 'fore_r', (-.34, .84, .02)); C('sword', (-.34, .84, .1), (.05, .16, .05), I, None, NOCOL)
    for i in range(4): C('sword', (-.34, .84+.02*i*i, .22+.2*i), (.03, .12, .22), I, (-6*i, 0, 0), NOCOL)
    # soul lantern on the left hand: falls to the ground when its bearer dies
    B('lantern', 'fore_l', (.34, .8, .0)); C('lantern', (.34, .52, 0), (.2, .28, .2), glowm('5dffc0', 'ffffff', .3), None, NOCOL); C('lantern', (.34, .7, 0), (.26, .06, .26), I, None, NOCOL); C('lantern', (.34, .36, 0), (.26, .06, .26), I, None, NOCOL); C('lantern', (.34, .78, 0), (.04, .14, .04), I, None, NOCOL)

def fallen_parts(m):
    sk = marble(ramp(*SKIN), hexc('6d7fb8')); G = metal(ramp(*GOLD), None, mid=.55); D = cloth(ramp(*DEEP), None, 4, hexc('a8e6ff')); E = glowm('ff7ab0', 'ffffff', .2); F = feather(ramp(*FOAM), 'ff9cc8', .3)
    B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('hips', 'root', (0, 1.1, 0)); B('torso', 'hips', (0, 1.16, 0)); B('head', 'torso', (0, 1.94, 0))
    X('hips', (-.22, .96, -.16), (.22, 1.2, .16), D); X('hips', (-.26, 1.1, -.19), (.26, 1.2, .19), G); X('torso', (-.26, 1.18, -.15), (.26, 1.9, .15), sk); C('torso', (0, 1.62, .17), (.14, .14, .05), E, (0, 0, 45), NOCOL); X('torso', (-.3, 1.8, -.18), (.3, 1.92, .18), G)
    X('head', (-.17, 1.96, -.17), (.17, 2.34, .18), sk); X('head', (-.02, 1.98, .16), (.02, 2.32, .21), E, None, NOCOL)
    for i in range(10): a = i/10*2*math.pi; C('head', (.3*math.cos(a), 2.52, .3*math.sin(a)), (.05, .05, .2), G if i % 3 else E, (0, -math.degrees(a), 0), NOCOL)
    s0 = len(m.boxes)
    B('arm_r', 'torso', (-.36, 1.8, 0)); B('fore_r', 'arm_r', (-.37, 1.4, 0)); X('arm_r', (-.45, 1.38, -.08), (-.28, 1.86, .08), sk); X('fore_r', (-.44, .94, -.08), (-.3, 1.4, .08), sk); X('fore_r', (-.46, 1.1, -.1), (-.28, 1.2, .1), G)
    B('leg_r', 'hips', (-.12, 1.04, 0)); B('shin_r', 'leg_r', (-.12, .54, 0)); X('leg_r', (-.21, .52, -.1), (-.03, 1.06, .1), D); X('shin_r', (-.19, 0, -.09), (-.05, .54, .09), sk)
    B('wing_r', 'torso', (-.1, 1.7, -.16), (0, -20, -10))
    for k in range(5): L = .7+.2*k; an = -30-18*k; q = math.radians(an); C('wing_r', (-.2-.12*k+math.sin(q)*L/2, 1.74-math.cos(q)*L/2, -.2), (.16, L, .03), F, (0, 0, an), NOCOL)
    m.mirror(s0)
    B('sword', 'fore_r', (-.37, .96, .02)); C('sword', (-.37, .96, .3), (.05, .05, 1.8), G, None, NOCOL); C('sword', (-.37, .96, 1.3), (.04, .2, .5), E, None, NOCOL)

def obelisk():
    m = Rig('obelisk', 14); m.mat = 'cosmos'; sk = marble(ramp('1a1630', '2a2450', '433a78', '6a5fa8', 'a79fe0'), hexc('d6b8ff'), hexc('ff9ce6')); G = metal(ramp(*GOLD), None, groove=1, mid=.5); E = glowm('d46bff', 'ffffff', .4)
    B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('gem', 'root', (0, 5.4, 0)); 
    for i, (w, y0, y1) in enumerate(((2.6, 0, .6), (2.0, .6, 1.4), (1.4, 1.4, 3.6))): C('root', (0, (y0+y1)/2, 0), (w, y1-y0, w), G if i == 1 else sk)
    for sx in (-1, 1): C('root', (sx*.95, 3.9, 0), (.3, 2.2, .6), sk, (0, 0, -sx*22)); C('root', (0, 3.9, sx*.95), (.6, 2.2, .3), sk, (sx*22, 0, 0))
    C('gem', (0, 5.4, 0), (1.5, 1.5, 1.5), E, (45, 0, 45), NOCOL); C('gem', (0, 5.4, 0), (1.1, 2.6, 1.1), E, (0, 45, 0), NOCOL)
    for i in range(16): a = i/16*2*math.pi; C('gem', (1.7*math.cos(a), 5.4, 1.7*math.sin(a)), (.12, .2, .68), G, (0, -math.degrees(a), 0), NOCOL)
    m.anim('idle', 120, True, gem=[(0, (0, 0, 0), 0), (120, (0, 360, 0), 0)], gem__p=wave(120, 2, (0, .25, 0))); m.anim('hurt', 12, False, gem=[(0, (0, 0, 0)), (4, (20, 0, 20)), (12, (0, 0, 0))]); return m

def hourglass():
    m = Rig('hourglass', 16); m.mat = 'time'; G = metal(ramp('2a1608', '4f2d10', '80501c', 'b07a30', 'd9a850', 'f4d489'), None, groove=1, mid=.5); GL = glowm('ffdd8a', 'ffffff', .5); S = metal(ramp('171b24', '272e3b', '3b4556', '566275', '7d8a9c'), None, mid=.5)
    B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('gem', 'root', (0, 2, 0))
    for y in (.5, 3.5): C('gem', (0, y, 0), (2.0, .3, 2.0), G); C('gem', (0, y, 0), (2.0, .26, 2.0), S, (0, 45, 0), NOCOL)
    for y, w in ((.95, 1.4), (1.35, 1.0), (1.7, .5), (2.0, .24), (2.3, .5), (2.65, 1.0), (3.05, 1.4)): C('gem', (0, y, 0), (w, .4, w), GL, None, NOCOL)
    for a in range(4): q = a*math.pi/2+math.pi/4; C('gem', (.95*math.cos(q), 2, .95*math.sin(q)), (.16, 3, .16), G)
    m.anim('idle', 160, True, gem=[(0, (0, 0, 0), 0), (70, (0, 180, 0)), (80, (180, 180, 0)), (150, (180, 360, 0)), (160, (360, 360, 0))], gem__p=wave(160, 2, (0, .2, 0), 0, (0, .5, 0))); m.anim('hurt', 12, False, gem=[(0, (0, 0, 0)), (4, (24, 0, 14)), (12, (0, 0, 0))]); return m

def spin(m, name, L, bone, deg=360, bob=.25): m.anim(name, L, True, **{bone: [(0, (0, 0, 0), 0), (L, (0, deg, 0), 0)], bone+'__p': wave(L, 2, (0, bob, 0))})
def knock(m, bone): m.anim('hurt', 12, False, **{bone: [(0, (0, 0, 0)), (4, (16, 0, 16)), (12, (0, 0, 0))]})
SEAROCK = ('0c1624', '14263a', '1f3a52', '31566e', '4f7d90', '86adb4')

def pillar():
    """Drowned stone that rises to hide behind."""
    m = Rig('pillar', 10); m.mat = 'tide'; S = stone(ramp(*SEAROCK), ramp('123a34', '1c5a4c', '2f8068', '5cb08a'), 1.4, hexc('4fd8ff'), 6, .4); S2 = stone(ramp(*SEAROCK), None, 1, hexc('4fd8ff')); G = metal(ramp(*GOLD), None, groove=1, mid=.5); E = glowm('4fd8ff', 'ffffff', .35)
    B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('body', 'root', (0, 0, 0))
    C('body', (0, .4, 0), (4.6, 1.2, 4.6), S); C('body', (0, 1.3, 0), (3.9, .8, 3.9), S, (0, 12, 0)); C('body', (0, 3.4, 0), (3.1, 3.8, 3.1), S, (0, 4, 0)); C('body', (.1, 6.2, 0), (2.8, 2.2, 2.8), S, (3, -7, 2)); C('body', (0, 7.6, 0), (3.5, .7, 3.5), S, (4, -9, 3)); C('body', (.6, 8.5, .3), (1.7, 1.4, 1.9), S2, (12, 20, 14))
    C('body', (0, 5.2, 0), (3.3, .3, 3.3), G, (0, 4, 0), NOCOL)
    for a in range(4): q = a*90; C('body', (1.6*math.sin(math.radians(q+4)), 3.5, 1.6*math.cos(math.radians(q+4))), (.5, 1.9, .16), E, (0, q+4, 0), NOCOL)
    for i, (x, z, h, r) in enumerate(((2.2, 1.2, 2.2, 20), (-2.0, 1.7, 1.6, -26), (-1.9, -1.9, 2.4, 18), (2.0, -1.7, 1.4, -14))): C('body', (x, h/2, z), (.8, h, .9), S2, (r, i*40, -r))
    m.anim('idle', 100, True, body__p=wave(100, 1, (0, 0, 0))); m.anim('rise', 24, False, body__p=[(0, (0, -9.4, 0)), (14, (0, .3, 0), 3), (24, (0, 0, 0))], body=[(0, (0, 60, 0)), (14, (0, 0, 0), 3), (24, (0, 0, 0))]); m.anim('sink', 30, False, body__p=[(0, (0, 0, 0)), (30, (0, -9.6, 0), 2)], body=[(0, (0, 0, 0)), (30, (6, 20, 6))]); m.anim('hurt', 12, False, body__p=wave(12, 1, (0, 0, 0))); return m

def seal():
    """Seal of her pain: a crystal of sea held by a golden cage."""
    m = Rig('seal', 16); m.mat = 'tide'; G = metal(ramp(*GOLD), None, groove=1, mid=.55); E = glowm('0f3f9c', '58b4ff', .5); E2 = glowm('2c7fd8', 'bfeaff', .4)
    B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('gem', 'root', (0, 2, 0)); B('cage', 'root', (0, 2, 0))
    for y, w in ((.6, .5), (1.1, 1.0), (1.7, 1.4), (2.3, 1.4), (2.9, 1.0), (3.4, .5)): C('gem', (0, y, 0), (w, .62, w), E, (0, 45*(y > 2), 0), NOCOL)
    C('gem', (0, 2, 0), (.6, 4.4, .6), E2, (0, 45, 0), NOCOL)
    for R, tilt in ((1.9, 24), (2.2, -30)):
        for i in range(18):
            a = i/18*2*math.pi; p = (R*math.cos(a), R*math.sin(a)*math.sin(math.radians(tilt)), R*math.sin(a)*math.cos(math.radians(tilt))); C('cage', (p[0], 2+p[1], p[2]), (.12, .2, 2*math.pi*R/18*1.05), G if i % 6 else E2, (-tilt*math.cos(a), -math.degrees(a), 0), NOCOL)
    m.anim('idle', 80, True, gem=[(0, (0, 0, 0), 0), (80, (0, 360, 0), 0)], cage=[(0, (0, 0, 0), 0), (80, (0, -360, 0), 0)], gem__p=wave(80, 2, (0, .2, 0))); knock(m, 'gem'); return m

def pylon():
    """Anchors the chain of the dragon."""
    m = Rig('pylon', 12); m.mat = 'cosmos'; S = marble(ramp('140f28', '221a42', '3a2d66', '5a4a92', '9a8ad6'), hexc('b98aff'), hexc('ff7ad2')); G = metal(ramp(*GOLD), None, groove=1, mid=.5); I = metal(ramp('16121e', '262032', '3d3550', '5f5578', '8d84a8'), None, groove=1); E = glowm('c85bff', 'ffffff', .4)
    B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('gem', 'root', (0, 6.6, 0)); C('root', (0, .4, 0), (4.0, .9, 4.0), S); C('root', (0, 1.2, 0), (3.0, .9, 3.0), S, (0, 45, 0), NOCOL); C('root', (0, 1.8, 0), (2.4, .5, 2.4), G)
    for i in range(4):
        a = i*math.pi/2+math.pi/4
        for k in range(5): r = 1.5-.24*k+.5*(k == 4); C('root', (r*math.cos(a), 2.4+k*.95, r*math.sin(a)), (.5, 1.1, .5), S if k % 2 else I, (0, -math.degrees(a), 0), NOCOL)
        C('root', (1.9*math.cos(a), 7.0, 1.9*math.sin(a)), (.3, 1.6, .3), G, (14*math.sin(a), -math.degrees(a), -14*math.cos(a)), NOCOL)
    C('gem', (0, 6.6, 0), (1.3, 1.3, 1.3), E, (45, 0, 45), NOCOL); C('gem', (0, 6.6, 0), (.8, 2.8, .8), E, (0, 45, 0), NOCOL)
    for i in range(14): a = i/14*2*math.pi; C('gem', (1.6*math.cos(a), 6.6+.36*math.sin(2*a), 1.6*math.sin(a)), (.3, .34, .74), I, (0, -math.degrees(a), 0), NOCOL)
    spin(m, 'idle', 100, 'gem'); knock(m, 'gem'); return m

def wreck():
    """The bow half of a drowned ship, with the coral that grew on it."""
    m = Rig('wreck', 6); m.mat = 'tide'; wd = ramp('120e12', '241a1c', '3a2a28', '574038', '7a5c4a', 'a38468'); W = wood(wd, 5); WD = wood(ramp('0c0a0e', '181218', '281e20', '3c2e2c'), 4); T = wood(wd, 5, ramp('5a4a20', '8f7a36', 'cbb05c')); SL = cloth(ramp('24384a', '38566c', '58809a', '8cb2c4', 'c8e0e6'), None, 9); CO = fur(ramp('5a1c3c', '8f2f56', 'c9506e', 'f08a88')); C2 = fur(ramp('5a3a10', '96641c', 'd49a34', 'f6d27a')); MO = fur(ramp('0c2a26', '16443a', '286a56', '4c9878')); E = glowm('4fd8ff', 'ffffff', .3); BR = metal(ramp('1a120a', '3a2814', '644820', '96742f', 'c8a552'), None, groove=1)
    B, X, C = m.bone, m.box, m.cbox; rg = np.random.default_rng(7); B('root', None, (0, 0, 0)); B('hull', 'root', (0, 0, 0)); N = NOCOL
    for i in range(9):
        u = i/8; z = -8+u*20; w = 6.0*math.cos(u*1.42)**.8+.5; lift = 3.4*u**2.4
        for y0, y1, k in ((-6, -3.6, .4), (-3.6, -1.2, .76), (-1.2, 1.4, .97), (1.4, 3.8, 1.05)):
            if i < 2 and rg.random() < .55: continue
            for sx in (-1, 1): C('hull', (sx*w*k*.93, (y0+y1)/2+lift, z), (w*k*.24+.4, y1-y0+.1, 2.55), W if y0 > -3 else WD, (rg.uniform(-2, 2), 0, sx*(18 if y0 < -2 else 6)), N)
        C('hull', (0, -5.6+lift, z), (w*.9, .9, 2.55), WD, None, N); C('hull', (0, 2.6+lift, z), (w*1.8, .35, 2.4), W if i % 3 else WD, (0, 0, rg.uniform(-4, 4)), N)
        for sx in (-1, 1): C('hull', (sx*w*1.06, 4.4+lift, z), (.45, 1.3, 2.55), T, None, N)
    for i in range(3):  # bare ribs where she broke
        for sx in (-1, 1): C('hull', (sx*(5.4-.3*i), -.6, -9.6-i*1.9), (.55, 9.4-2.2*i, .6), WD, (0, 0, -sx*16), N)
        C('hull', (0, -5.2, -9.6-i*1.9), (7-1.4*i, .7, .7), WD, None, N)
    C('hull', (0, 8.2, 16.4), (.9, .9, 11), T, (-24, 0, 0), N); C('hull', (0, 5.6, 12.6), (1.6, 4, 1.4), BR, (24, 0, 0), N); C('hull', (0, 7.8, 13.6), (1.2, 1.2, 1.4), BR, (10, 0, 45), N)
    B('mast', 'hull', (0, 2.6, 0)); C('mast', (0, 8.4, 0), (1.1, 12, 1.1), WD, (0, 0, 0), N); C('mast', (.5, 14.8, 0), (.7, 2.4, .7), WD, (0, 0, 24), N); C('mast', (0, 11.4, 0), (11, .6, .6), W, (0, 0, 14), N)
    for j in range(5): hh = 5.6*(1-.16*((j*7) % 3)); C('mast', ((j-2)*2, 11.0-hh/2+(j-2)*.5, .5), (1.9, hh, .14), SL, (0, 0, rg.uniform(-5, 5)), N)
    for i in range(20):
        a, st = rg.uniform(0, 6.28), (CO, C2, MO)[i % 3]; z = rg.uniform(-7, 9); sx = (-1) ** i; w = 6.0*math.cos((z+8)/20*1.42)**.8+.5; L = rg.uniform(1.0, 2.8); C('hull', (sx*w*1.02, rg.uniform(-2, 3.6)+max(0, z)*.15, z), (rg.uniform(.7, 1.8), L, rg.uniform(.7, 1.7)), st, (rg.uniform(-30, 30), 0, -sx*rg.uniform(10, 60)), N)
    for i in range(5): C('hull', ((-1)**i*(5.6-.3*i), .4+i*.2, -6+i*3), (.7, .7, .7), E, (45, 0, 45), N)
    m.anim('idle', 160, True, hull=wave(160, 1, (1.2, 0, 1.6), .6)); m.anim('fire', 12, False, hull=[(0, (0, 0, 0)), (3, (6, 0, -5), 3), (12, (0, 0, 0))]); m.anim('sink', 50, False, hull=[(0, (0, 0, 0)), (50, (16, 0, 18), 2)], hull__p=[(0, (0, 0, 0)), (50, (0, -20, 0), 2)]); m.anim('hurt', 12, False, hull=wave(12, 1, (0, 0, 0))); return m

def star():
    """A dying star that she lets fall."""
    m = Rig('star', 6); m.mat = 'lava'; S = stone(ramp('0e0608', '1c0c0e', '321414', '512018', '7a3420'), None, 3.0, hexc('ffb04a')); E = glowm('ff8a2a', 'fff4c8', .5); E2 = glowm('ffd27a', 'ffffff', .3)
    B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('core', 'root', (0, 4, 0)); B('crust', 'root', (0, 4, 0)); rg = np.random.default_rng(4)
    C('core', (0, 4, 0), (4.6, 4.6, 4.6), E, None, NOCOL); C('core', (0, 4, 0), (4.4, 4.4, 4.4), E, (45, 0, 45), NOCOL); C('core', (0, 4, 0), (4.4, 4.4, 4.4), E, (0, 45, 45), NOCOL)
    n = 46
    for i in range(n):  # broken crust, with fire between the plates
        y = 1-2*(i+.5)/n; q = i*2.39996; r = math.sqrt(1-y*y); R = rg.uniform(3.2, 3.7); p = (R*r*math.cos(q), 4+R*y, R*r*math.sin(q)); C('crust', p, (rg.uniform(1.1, 1.9), rg.uniform(.7, 1.3), rg.uniform(1.1, 1.9)), S, (math.degrees(math.acos(y))*math.sin(q), rg.uniform(0, 90), -math.degrees(math.acos(y))*math.cos(q)), NOCOL)
    for i in range(12): a = i/12*2*math.pi; C('crust', (5.0*math.cos(a), 4+.9*math.sin(a*2), 5.0*math.sin(a)), (rg.uniform(.4, .9),)*3, S if i % 3 else E2, (i*30, i*50, 0), NOCOL)
    m.anim('idle', 120, True, core=[(0, (0, 0, 0), 0), (120, (0, 360, 0), 0)], crust=[(0, (0, 0, 0), 0), (120, (0, -360, 0), 0)]); m.anim('hurt', 10, False, crust__s=[(0, (1, 1, 1)), (3, (1.14, 1.14, 1.14)), (10, (1, 1, 1))]); return m

def heart():
    """What beats in her open chest."""
    m = Rig('heart', 18); m.mat = 'water'; G = metal(ramp(*GOLD), None, groove=1, mid=.55); E = glowm('0e4f9e', '4fd0f0', .6); E2 = glowm('c98a2a', 'ffe9b0', .4); D = metal(ramp('0a2038', '12405e', '1f6a8a', '3fa2bc', '8fe0ea'), None, mid=.5)
    B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('heart', 'root', (0, 2.4, 0)); B('halo', 'root', (0, 2.4, 0))
    C('heart', (-.62, 2.95, 0), (1.5, 1.5, 1.3), E, (0, 0, 28), NOCOL); C('heart', (.62, 2.95, 0), (1.5, 1.5, 1.3), E, (0, 0, -28), NOCOL); C('heart', (0, 2.3, 0), (1.9, 1.9, 1.2), E, (0, 0, 45), NOCOL); C('heart', (0, 2.45, 0), (1.2, 1.4, 1.6), E, (0, 0, 45), NOCOL)
    for sx in (-1, 1): C('heart', (sx*.5, 4.1, 0), (.5, 1.0, .5), D, (0, 0, -sx*18), NOCOL); C('heart', (sx*1.0, 4.5, 0), (.9, .4, .4), D, (0, 0, sx*24), NOCOL); C('heart', (sx*.9, 2.3, .55), (.14, 2.0, .12), G, (0, 0, sx*30), NOCOL)
    C('heart', (0, 2.7, .78), (.14, 2.6, .1), G, None, NOCOL)
    for i in range(24): a = i/24*2*math.pi; C('halo', (2.3*math.cos(a), 2.4+2.3*math.sin(a), 0), (.12, 2*math.pi*2.3/24*1.05, .14), G if i % 4 else E2, (0, 0, math.degrees(a)), NOCOL)
    for i in range(8): a = i/8*2*math.pi+.2; C('halo', (2.9*math.cos(a), 2.4+2.9*math.sin(a), 0), (.6, .1, .08), E2, (0, 0, math.degrees(a)), NOCOL)
    b = [(0, (1, 1, 1)), (5, (1.16, 1.16, 1.16), 3), (11, (1.0, 1.0, 1.0)), (15, (1.10, 1.10, 1.10), 3), (22, (1, 1, 1)), (40, (1, 1, 1))]
    m.anim('idle', 40, True, heart__s=b, halo=[(0, (0, 0, 0), 0), (40, (0, 0, 45), 0)], heart__p=wave(40, 1, (0, .12, 0))); m.anim('hurt', 10, False, heart__s=[(0, (1, 1, 1)), (3, (.82, .82, .82)), (10, (1, 1, 1))]); return m

def bubble():
    """Prison of water."""
    m = Rig('bubble', 10); m.mat = 'water'; E = glowm('6fdcff', 'ffffff', .4); G = metal(ramp(*GOLD), None, groove=1, mid=.55); B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('ring', 'root', (0, 1.7, 0)); B('ring2', 'root', (0, 1.7, 0))
    for i in range(22):
        a = i/22*2*math.pi; C('ring', (2.2*math.cos(a), 1.7, 2.2*math.sin(a)), (.1, .16, 2*math.pi*2.2/22*1.05), G if i % 2 else E, (0, -math.degrees(a), 0), NOCOL); C('ring2', (2.2*math.cos(a), 1.7+2.2*math.sin(a), 0), (.1, 2*math.pi*2.2/22*1.05, .16), E if i % 2 else G, (0, 0, math.degrees(a)), NOCOL)
    m.anim('idle', 100, True, ring=[(0, (0, 0, 24), 0), (100, (0, 360, 24), 0)], ring2=[(0, (0, 0, 0), 0), (100, (0, -360, 0), 0)]); m.anim('hurt', 12, False, ring=[(0, (0, 0, 24)), (4, (30, 40, -10)), (12, (0, 0, 24))]); return m

def cradle():
    """The dark sphere she sleeps in. It breaks from the bottom up."""
    m = Rig('cradle', 7, 1.28); m.mat = 'tide'; S = stone(ramp('04060e', '080d1a', '0e172a', '18263e', '2a3f5c'), None, 2.6, hexc('ffd98a')); E = glowm('ffd98a', 'ffffff', .4); B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); tr = {}; R = 5.4; cy = 6.2; rows = 9; rg = np.random.default_rng(9)
    for j in range(rows):
        th = math.pi*(j+.5)/rows; r = R*math.sin(th); y = cy-R*math.cos(th); n = max(4, round(2*math.pi*r/2.0)); w = 2*math.pi*r/n
        for i in range(n):
            a = (i+.5*(j % 2))/n*2*math.pi; b = f'c{j}_{i}'; p = (r*math.cos(a), y, r*math.sin(a)); B(b, 'root', p)
            C(b, p, (.7, R*math.pi/rows*1.16, w*1.12), S, (0, -math.degrees(a), 0), NOCOL); tilt = math.degrees(math.pi/2-th); q = m.boxes[-1]; q['r'] = [0, -math.degrees(a), 0]
            C(b, (p[0]*.93, cy+(y-cy)*.93, p[2]*.93), (.3, R*math.pi/rows*1.0, w*.96), E, (0, -math.degrees(a), 0), NOCOL)
            t0 = 44+j*7+rg.uniform(0, 5); d = np.array([math.cos(a)*math.sin(th), -math.cos(th)*.7, math.sin(a)*math.sin(th)]); out = d*rg.uniform(7, 13); o1 = d*.5
            tr[b+'__p'] = [(0, (0, 0, 0)), (t0-14, (0, 0, 0)), (t0, tuple(o1), 3), (t0+26, (out[0], out[1]-9, out[2]), 2), (150, (out[0]*1.2, out[1]-30, out[2]*1.2))]; tr[b] = [(0, (0, 0, 0)), (t0, (0, 0, 0)), (150, tuple(rg.uniform(-360, 360, 3)))]
    m.anim('idle', 100, True, root=wave(100, 1, (0, 0, 0))); m.anim('crack', 150, False, **tr); return m

def echo_parts(k):
    """What each wing remembers: silence, ruin, rising and ash. The same angel with a different weapon and light."""
    c, c2 = (('4f9dff', 'd6ecff'), ('49e07a', 'e2ffe4'), ('b05bff', 'f2dcff'), ('ff8a35', 'ffeec8'))[k]
    def f(m):
        sk = marble(ramp('2a3046', '475070', '6d789c', 'a2acc8', 'dde4f4'), hexc(c), hexc(c)); G = metal(ramp(*GOLD), None, groove=1, mid=.55); A = metal(ramp('0c1020', '161d36', '253054', '3c4c7c', '6d82b6'), ramp(*GOLD)); D = cloth(ramp(*DEEP), ramp(*GOLD), 5, hexc(c2)); E = glowm(c, 'ffffff', .3); F = feather(ramp('2a3552', '44547c', '7488b0', 'b4c6e2', 'eef4ff'), c, .8)
        B, X, C = m.bone, m.box, m.cbox; B('root', None, (0, 0, 0)); B('hips', 'root', (0, 1.7, 0)); B('torso', 'hips', (0, 1.8, 0)); B('head', 'torso', (0, 3.0, 0))
        X('hips', (-.34, 1.5, -.24), (.34, 1.86, .24), D); X('hips', (-.4, 1.72, -.28), (.4, 1.88, .28), G); X('hips', (-.3, .5, .14), (.3, 1.6, .3), D, None, NOCOL); X('hips', (-.34, .4, -.34), (.34, 1.6, -.18), D, None, NOCOL)
        X('torso', (-.36, 1.84, -.22), (.36, 2.4, .22), A); X('torso', (-.48, 2.36, -.28), (.48, 2.94, .28), A); C('torso', (0, 2.62, .32), (.24, .24, .08), E, (0, 0, 45), NOCOL); X('torso', (-.5, 2.84, -.32), (.5, 3.0, .32), G)
        X('head', (-.23, 3.02, -.23), (.23, 3.52, .24), sk); X('head', (-.27, 3.3, -.27), (.27, 3.62, .27), A); X('head', (-.03, 3.04, .22), (.03, 3.5, .3), E, None, NOCOL)
        for s in (-1, 1): C('head', (s*.3, 3.62, 0), (.08, .8, .2), G, (0, 0, -s*24), NOCOL)
        for i in range(12): a = i/12*2*math.pi; C('head', (.62*math.cos(a), 3.5+.62*math.sin(a), -.36), (.06, .34, .08), E if i % 3 else G, (0, 0, math.degrees(a)), NOCOL)
        s0 = len(m.boxes); B('arm_r', 'torso', (-.62, 2.84, 0)); B('fore_r', 'arm_r', (-.64, 2.24, 0)); X('arm_r', (-.76, 2.2, -.13), (-.5, 2.92, .13), sk); X('arm_r', (-.94, 2.66, -.26), (-.46, 3.06, .26), G); X('fore_r', (-.76, 1.56, -.12), (-.52, 2.24, .12), sk); X('fore_r', (-.8, 1.72, -.16), (-.48, 2.1, .16), A)
        B('leg_r', 'hips', (-.18, 1.6, 0)); B('shin_r', 'leg_r', (-.18, .84, 0)); X('leg_r', (-.32, .82, -.15), (-.04, 1.64, .15), D); X('shin_r', (-.3, 0, -.14), (-.06, .86, .14), A); X('shin_r', (-.34, .56, -.18), (-.02, .8, .2), G)
        B('wing_r', 'torso', (-.16, 2.7, -.26), (0, -22, -8))
        for j in range(7): L = 1.2+.3*j; an = -24-15*j; q = math.radians(an); C('wing_r', (-.3-.2*j+math.sin(q)*L/2, 2.8+.05*j-math.cos(q)*L/2, -.32), (.27, L, .05), F, (0, 0, an), NOCOL)
        C('wing_r', (-1.0, 2.86, -.32), (1.7, .16, .16), G, (0, 0, -8), NOCOL); m.mirror(s0)
        B('sword', 'fore_r', (-.64, 1.6, .02))
        if k == 0:  # a long lance
            C('sword', (-.64, 1.6, .6), (.08, .08, 4.4), G, None, NOCOL); C('sword', (-.64, 1.6, 3.1), (.08, .34, 1.1), E, None, NOCOL); C('sword', (-.64, 1.6, 2.5), (.5, .1, .16), G, None, NOCOL)
        if k == 1:  # a maul
            C('sword', (-.64, 1.6, .7), (.1, .1, 2.8), G, None, NOCOL); C('sword', (-.64, 1.6, 2.2), (.8, 1.3, .8), A, None, NOCOL); C('sword', (-.64, 1.6, 2.2), (.84, .3, .84), E, None, NOCOL)
        if k == 2:  # twin blades, one on each arm
            for b, x in (('sword', -.64), ('fore_l', .64)): C(b, (x, 1.6, .9), (.05, .24, 1.7), E, None, NOCOL); C(b, (x, 1.6, .1), (.3, .12, .16), G, None, NOCOL)
        if k == 3:  # a cleaver of embers
            C('sword', (-.64, 1.6, .3), (.09, .09, 1.2), G, None, NOCOL); C('sword', (-.64, 1.82, 1.7), (.09, .8, 1.9), A, None, NOCOL); C('sword', (-.64, 1.4, 1.7), (.06, .14, 1.9), E, None, NOCOL)
    return f

ALL = dict(ship=(ship, 2048), crew=(lambda: humanoid('crew', 'ghost', 24, crew_parts), 512), fallen=(lambda: humanoid('fallen', 'cosmos', 22, fallen_parts), 512), obelisk=(obelisk, 512), hourglass=(hourglass, 512), pillar=(pillar, 512), seal=(seal, 256), pylon=(pylon, 512), wreck=(wreck, 2048), star=(star, 512), heart=(heart, 256), bubble=(bubble, 256), cradle=(cradle, 1024), **{f'echo{k}': ((lambda k: lambda: humanoid(f'echo{k}', 'tide', 18, echo_parts(k)))(k), 512) for k in range(4)})
if __name__ == '__main__':
    from view import *
    for n, (f, w) in ALL.items():
        if len(sys.argv) < 2 or n in sys.argv[1:]: f().bake(RES+'/rig', RES+'/textures/entity', w)
    ims = []
    for n, a, t, e, c in (('pillar', 'idle', 0, (9, 8, 13), (0, 4.5, 0)), ('seal', 'idle', 10, (4, 3.4, 7), (0, 2, 0)), ('pylon', 'idle', 0, (7, 7, 12), (0, 4, 0)), ('wreck', 'idle', 0, (26, 16, 26), (0, 3, 0)), ('star', 'idle', 0, (8, 8, 14), (0, 4, 0)), ('heart', 'idle', 5, (3, 3.4, 7), (0, 2.6, 0)), ('bubble', 'idle', 10, (4, 3, 6), (0, 1.7, 0)), ('cradle', 'crack', 20, (10, 9, 16), (0, 6, 0)), ('cradle', 'crack', 76, (10, 9, 16), (0, 6, 0)),
                          ('echo0', 'idle', 0, (3, 3, 6.4), (0, 2, 0)), ('echo1', 'attack', 12, (-3, 3, 6.4), (0, 2, 0)), ('echo2', 'walk', 0, (3, 3, 6.4), (0, 2, 0)), ('echo3', 'attack', 17, (3, 3, 6.4), (0, 2, 0)), ('echo0', 'idle', 0, (-3, 3, -6.4), (0, 2, 0)), ('ship', 'idle', 0, (42, 20, 36), (0, 12, 0)), ('fallen', 'idle', 0, (1.6, 1.9, 3.6), (0, 1.4, 0))):
        d = json.load(open(f'{RES}/rig/{n}.json')); ims.append(render(d, pose(d, a, t), e, c, (500, 500)))
    S = Image.new('RGB', (2000, 2000))
    for i, im in enumerate(ims): S.paste(im, (i % 4*500, i//4*500))
    S.save('/home/user/out/props.png')
