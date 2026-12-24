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

ALL = dict(ship=(ship, 2048), crew=(lambda: humanoid('crew', 'ghost', 24, crew_parts), 512), fallen=(lambda: humanoid('fallen', 'cosmos', 22, fallen_parts), 512), obelisk=(obelisk, 512), hourglass=(hourglass, 512))
if __name__ == '__main__':
    from view import *
    for n, (f, w) in ALL.items(): f().bake(RES+'/rig', RES+'/textures/entity', w)
    ims = []
    for n, a, t, e, c in (('ship', 'idle', 0, (42, 20, 36), (0, 12, 0)), ('ship', 'idle', 40, (-46, 26, -34), (0, 12, 0)), ('crew', 'walk', 0, (1.5, 1.6, 3.2), (0, 1.1, 0)), ('crew', 'attack', 12, (-1.5, 1.6, 3.2), (0, 1.1, 0)), ('fallen', 'idle', 0, (1.6, 1.9, 3.6), (0, 1.4, 0)), ('fallen', 'attack', 17, (-2, 1.9, -3.2), (0, 1.4, 0)), ('obelisk', 'idle', 0, (5, 5, 10), (0, 3.4, 0)), ('hourglass', 'idle', 20, (3, 3, 5.4), (0, 2.4, 0))):
        d = json.load(open(f'{RES}/rig/{n}.json')); ims.append(render(d, pose(d, a, t), e, c, (500, 500)))
    S = Image.new('RGB', (2000, 1000))
    for i, im in enumerate(ims): S.paste(im, (i % 4*500, i//4*500))
    S.save('/home/user/out/props.png')
