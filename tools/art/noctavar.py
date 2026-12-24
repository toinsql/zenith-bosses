from rig import *

def mirror_tex():
    def f(rng, h, w, face, box):
        y, x = np.mgrid[0:h, 0:w]; t = .35+.35*np.sin((x+y)*.35+rng.random()*6)+(fbm(rng, h, w, 6)-.5)*.6; r = ramp('1b2430', '34465a', '5d7890', '97b4c8', 'd3e6f0', 'ffffff')
        c = pick(r, t); e = c*.12; m = ((x-y) % 23 < 2); c[m] = np.minimum(c[m]+.3, 1); e[m] = .35
        top, bot, le, ri = edges(h, w); d = np.minimum(np.minimum(top, bot), np.minimum(le, ri)) < 1; c[d] = hexc('e8f4ff'); e[d] = hexc('7fb8ff')*.5
        return c, e
    return f

def build():
    m = Rig('noctavar', 20); m.mat = 'mirror'
    blk = ramp('08080c', '101018', '1a1a26', '272838', '3a3c52', '5a5e7c'); sil = ramp('3c4356', '667089', '95a0b8', 'c5cede', 'eef3fa', 'ffffff'); wine = ramp('18040c', '2c0716', '4a0d22', '721734', 'a32a4c'); ivory = ramp('8d8a92', 'b4b2ba', 'd9d8de', 'f3f3f6', 'ffffff')
    ice = hexc('9fd4ff'); red = hexc('ff4a78')
    A = metal(blk, sil, groove=2); A0 = metal(blk, None, groove=1); S = metal(sil, None, mid=.6); CL = cloth(blk, sil, 5, None, 1); CW = cloth(wine, sil, 5, None, 2); IV = metal(ivory, None, mid=.72); M = mirror_tex()
    E = glowm('6fb8ff', 'ffffff', .2); EYE = glowm('ff4a78', 'ffd0dc', .1); HRT = glowm('ff3f6e', 'ffe0e8', .3)
    B, X, C = m.bone, m.box, m.cbox
    B('root', None, (0, 0, 0)); B('hips', 'root', (0, 2.5, 0)); B('torso', 'hips', (0, 2.65, 0)); B('chest', 'torso', (0, 3.2, 0)); B('neck', 'chest', (0, 4.0, 0)); B('head', 'neck', (0, 4.12, .02)); B('shards', 'chest', (0, 3.6, -.3))
    X('hips', (-.34, 2.3, -.24), (.34, 2.7, .24), A0); X('hips', (-.4, 2.56, -.28), (.4, 2.7, .28), S); C('hips', (0, 2.62, .31), (.2, .2, .08), M, (0, 0, 45), NOCOL)
    X('torso', (-.29, 2.66, -.2), (.29, 3.25, .2), CW); X('chest', (-.48, 3.16, -.28), (.48, 3.92, .27), A); X('chest', (-.2, 3.2, .24), (.2, 3.9, .34), CW)
    for i in range(4): C('chest', (0, 3.32+.17*i, .37), (.07, .07, .05), S, (0, 0, 45), NOCOL)
    for sx in (-1, 1): C('chest', (sx*.3, 3.6, .3), (.16, .62, .08), M, (0, 0, sx*14), NOCOL); C('chest', (sx*.34, 4.16, -.1), (.1, .56, .5), CL, (0, 0, -sx*22), NOCOL)
    C('chest', (-.24, 3.62, .33), (.16, .16, .08), HRT, (0, 0, 45), NOCOL)     # the heart sits on the right side; a reflection shows it on the left
    X('chest', (-.54, 3.86, -.32), (.54, 3.98, .3), S); X('neck', (-.12, 3.95, -.1), (.12, 4.2, .13), A0)
    # head: half of the mask is ivory, half is mirror; tall jester horns
    X('head', (-.25, 4.14, -.24), (.25, 4.68, .24), A0); X('head', (-.25, 4.12, .2), (0, 4.7, .32), IV); X('head', (0, 4.12, .2), (.25, 4.7, .32), M); C('head', (0, 4.2, .3), (.18, .3, .08), IV, (0, 0, 45), NOCOL)
    C('head', (-.12, 4.48, .33), (.14, .05, .04), EYE, (0, 0, -16), NOCOL); C('head', (.12, 4.48, .33), (.14, .05, .04), E, (0, 0, 16), NOCOL); C('head', (-.12, 4.32, .33), (.02, .24, .03), EYE, None, NOCOL)
    X('head', (-.29, 4.62, -.28), (.29, 4.76, .34), S)
    for sx in (-1, 1):
        for k, (x, y, rz, L) in enumerate(((.28, 4.98, -34, .6), (.62, 5.32, -58, .56), (1.02, 5.44, -92, .5), (1.36, 5.28, -128, .4))): C('head', (sx*x, y, -.04), (.26-.05*k, L, .24-.05*k), CW if sx < 0 else CL, (0, 0, sx*rz), NOCOL)
        C('head', (sx*1.5, 5.06, -.04), (.2, .2, .2), S, (45, 0, 45), NOCOL)
    # floating mirror shards behind the back, like broken wings
    for i in range(10):
        a = math.radians(-70+i*15.5+(12 if i > 4 else 0)); r = 1.75+.35*(i % 3); n = f'sh{i}'; x, y = r*math.sin(a), 3.7+r*math.cos(a)*.95; B(n, 'shards', (x, y, -.7)); L = 1.5-.12*abs(i-4.5)
        C(n, (x, y, -.7), (.34, L, .05), M, (0, 0, -math.degrees(a)), GALAXY | NOCOL); C(n, (x+.02, y, -.74), (.42, L*1.08, .04), S, (0, 0, -math.degrees(a)), NOCOL)
    s0 = len(m.boxes)
    B('arm_r', 'chest', (-.62, 3.78, 0)); B('fore_r', 'arm_r', (-.66, 3.02, 0)); B('hand_r', 'fore_r', (-.66, 2.26, .02))
    X('arm_r', (-.8, 3.02, -.13), (-.54, 3.84, .13), CL); C('arm_r', (-.8, 3.9, 0), (.46, .24, .56), A, (0, 0, 20)); C('arm_r', (-.94, 4.06, 0), (.44, .08, .38), S, (0, 0, -26), NOCOL); C('arm_r', (-.86, 3.6, 0), (.12, .5, .44), CW, (0, 0, -12), NOCOL)
    X('fore_r', (-.8, 2.28, -.14), (-.52, 3.06, .15), A); X('fore_r', (-.83, 2.76, -.17), (-.49, 2.9, .18), S); C('fore_r', (-.66, 2.36, -.18), (.44, .3, .1), IV, (18, 0, 0), NOCOL); X('hand_r', (-.77, 2.04, -.1), (-.55, 2.3, .14), IV)
    B('leg_r', 'hips', (-.2, 2.42, 0)); B('shin_r', 'leg_r', (-.22, 1.36, 0)); B('foot_r', 'shin_r', (-.22, .2, 0))
    X('leg_r', (-.36, 1.34, -.16), (-.06, 2.44, .16), CL); X('leg_r', (-.39, 1.6, -.19), (-.05, 1.8, .19), S); X('shin_r', (-.37, .2, -.16), (-.07, 1.4, .16), A); C('shin_r', (-.22, 1.38, .16), (.26, .26, .12), M, (0, 0, 45), NOCOL); X('foot_r', (-.37, 0, -.18), (-.07, .22, .26), A); C('foot_r', (-.22, .08, .42), (.16, .14, .4), S, (-10, 0, 0), NOCOL)
    # tailcoat
    for k in range(4): n = f'tail{k}_r'; B(n, 'hips' if k == 0 else f'tail{k-1}_r', (-.26, 2.6-k*.52, -.24)); C(n, (-.28-.03*k, 2.34-k*.52, -.27), (.46-.06*k, .56, .06), CL if k < 3 else CW, None, NOCOL); C(n, (-.28-.03*k, 2.34-k*.52, -.235), (.4-.06*k, .54, .02), CW, None, NOCOL)
    m.mirror(s0)
    # rapier in the right hand only: a reflection holds it in the left
    B('sword', 'hand_r', (-.66, 2.16, .04)); hx, hy = -.66, 2.16
    C('sword', (hx, hy, -.12), (.07, .07, .5), CW); C('sword', (hx, hy, -.4), (.14, .14, .14), HRT, (45, 0, 45), NOCOL); C('sword', (hx, hy, .16), (.4, .4, .06), S, (0, 0, 45), NOCOL); C('sword', (hx, hy, .22), (.26, .26, .08), M, None, NOCOL)
    for i in range(7): a = i/7*2*math.pi; C('sword', (hx+.24*math.cos(a), hy+.24*math.sin(a), .02), (.03, .03, .34), S, (0, 0, 0), NOCOL)
    for i in range(6): C('sword', (hx, hy, .5+i*.52), (.035, .15-.018*i, .53), M, None, NOCOL); C('sword', (hx, hy, .5+i*.52), (.015, .2-.02*i, .53), E, None, NOCOL)
    B('blade_a', 'sword', (hx, hy, .8)); B('blade_b', 'sword', (hx, hy, 3.5))
    anims(m); return m

def anims(m):
    st = dict(hips=(0, -34, 0), torso=(4, -10, 0), chest=(2, -8, 0), head=(-4, 50, 0), arm_r=(-38, -20, -10), fore_r=(-44, 0, 0), sword=(74, 0, 0), arm_l=(-20, 0, 40), fore_l=(-90, 0, 0), leg_r=(-16, 0, -4), shin_r=(12, 0, 0), foot_r=(4, 0, 0), leg_l=(20, 0, 8), shin_l=(14, 0, 0), foot_l=(-30, 0, 0))
    c = Clips(m, st); P = c.P
    def ex(L, n=2, k=1., back=10, sh=1.):
        d = {}
        for s in ('_r', '_l'): d.update(chain_wave([f'tail{j}{s}' for j in range(4)], L, n, (5*k, 0, 3*k), .7, (back, 0, 0), .3, 0 if s == '_r' else 1))
        for i in range(10): d[f'sh{i}__p'] = wave(L, max(1, n//2), (.05*sh, .09*sh, .07*sh), i*1.3); d[f'sh{i}'] = wave(L, max(1, n//2), (6*sh, 8*sh, 4*sh), i*.9)
        return d
    c.seq('idle', 80, [(0, P()), (40, P(torso=(6, -10, 0), arm_r=(-34, -20, -12), head=(-7, 50, 4))), (80, P())], True, [(0, (0, -.05, 0)), (40, (0, -.1, 0)), (80, (0, -.05, 0))], ex(80))
    w = lambda s: P(hips=(0, -20, 0), leg_r=(26*s, 0, -3), shin_r=(12+18*(s < 0), 0, 0), leg_l=(-26*s, 0, 3), shin_l=(12+18*(s > 0), 0, 0), torso=(10, -8, 0), head=(-10, 34, 0), foot_l=(-8, 0, 0))
    c.seq('walk', 28, [(0, w(1)), (14, w(-1)), (28, w(1))], True, [(0, (0, -.12, 0)), (7, (0, -.02, 0)), (14, (0, -.12, 0)), (21, (0, -.02, 0)), (28, (0, -.12, 0))], ex(28, 1, 1.4, 22))
    bow = P(hips=(0, 0, 0), torso=(34, 0, 0), chest=(20, 0, 0), head=(6, 0, 0), arm_r=(20, 0, -70), fore_r=(-10, 0, 0), sword=(40, 0, 0), arm_l=(-60, -50, 0), fore_l=(-70, 0, 0), leg_l=(16, 0, 4))
    lift = P(hips=(0, 0, 0), torso=(-8, 0, 0), chest=(-8, 0, 0), head=(-14, 0, 0), arm_r=(-150, 0, -20), fore_r=(-10, 0, 0), sword=(60, 0, 0), arm_l=(-10, 0, 70), fore_l=(-20, 0, 0), leg_l=(4, 0, 6), leg_r=(0, 0, -4))
    c.seq('spawn', 100, [(0, dict(bow, torso=(50, 0, 0), chest=(30, 0, 0))), (30, dict(bow, torso=(50, 0, 0), chest=(30, 0, 0))), (52, lift, 3), (74, lift), (88, bow), (100, P())], False, None, ex(100, 2, 1.6))
    lg = P(hips=(0, -10, 0), torso=(20, 0, 0), chest=(10, 6, 0), head=(-26, 4, 0), arm_r=(-92, 8, 0), fore_r=(0, 0, 0), sword=(86, 0, 0), arm_l=(50, 0, 50), fore_l=(-20, 0, 0), leg_r=(-70, 0, -2), shin_r=(66, 0, 0), foot_r=(4, 0, 0), leg_l=(52, 0, 4), shin_l=(8, 0, 0), foot_l=(-30, 0, 0))
    ch = P(torso=(-4, -20, 0), chest=(-2, -14, 0), arm_r=(-20, -40, -20), fore_r=(-100, 0, 0), sword=(96, 0, 0), head=(-4, 66, 0))
    c.seq('thrusts', 74, [(0, P()), (10, ch), (14, ch), (17, lg, 2), (22, lg), (28, ch), (31, lg, 2), (36, lg), (42, ch), (52, dict(ch, arm_r=(-30, -50, -20)), 1), (56, lg, 2), (64, lg), (74, P())], False, [(0, (0, -.05, 0)), (14, (0, -.12, -.2)), (17, (0, -.5, .7), 2), (28, (0, -.1, 0)), (31, (0, -.5, .7), 2), (42, (0, -.1, 0)), (56, (0, -.6, 1.), 2), (64, (0, -.6, 1.)), (74, (0, -.05, 0))], ex(74, 4, 2, 20))
    s0 = P(hips=(0, -50, 0), torso=(4, -30, 0), chest=(0, -20, 0), head=(0, 90, 0), arm_r=(-80, -70, 0), fore_r=(-30, 0, 0), sword=(80, 0, 0)); s1 = P(hips=(0, 30, 0), torso=(12, 26, 0), chest=(6, 26, 0), head=(-8, -70, 0), arm_r=(-86, 50, 0), fore_r=(0, 0, 0), sword=(84, 0, 0), arm_l=(30, 0, 50), leg_l=(-30, 0, 4), shin_l=(30, 0, 0), leg_r=(26, 0, -4))
    c.seq('slash', 58, [(0, P()), (13, s0), (18, s0), (22, s1, 2), (30, s1), (36, s0, 2), (42, s0), (58, P())], False, None, ex(58, 4, 2, 16), )
    fan = P(hips=(0, 0, 0), arm_l=(-90, 0, 10), fore_l=(-4, 0, 0), torso=(4, 20, 0), chest=(0, 14, 0), head=(-6, -30, 0)); fan0 = P(hips=(0, 0, 0), arm_l=(-60, -60, 0), fore_l=(-110, 0, 0), torso=(4, -20, 0), chest=(0, -14, 0), head=(-6, 34, 0))
    c.seq('shards', 80, [(0, P()), (16, fan0), (22, fan, 2), (30, fan), (38, fan0), (44, fan, 2), (52, fan), (62, lift, 1), (80, P())], False, None, ex(80, 4, 1.4, 12, 3))
    c.seq('split', 90, [(0, P()), (18, lift), (54, dict(lift, arm_l=(-150, 0, 20))), (62, bow, 2), (90, P())], False, [(0, (0, -.05, 0)), (18, (0, .7, 0)), (54, (0, 1.1, 0)), (62, (0, -.1, 0), 2), (90, (0, -.05, 0))], dict(ex(90, 3, 1.6, 14, 4), shards=[(0, (0, 0, 0), 0), (18, (0, 0, 0), 0), (60, (0, 0, 720), 1), (90, (0, 0, 720), 0)]))
    c.seq('laser', 130, [(0, P()), (20, lift), (100, lift), (112, s1, 2), (130, P())], False, [(0, (0, -.05, 0)), (20, (0, 1., 0)), (100, (0, 1.4, 0)), (112, (0, -.1, 0)), (130, (0, -.05, 0))], dict(ex(130, 4, 1.4, 14, 4), shards=[(0, (0, 0, 0), 0), (20, (0, 0, 0), 0), (110, (0, 0, 720), 0), (130, (0, 0, 720), 0)]))
    c.seq('step', 50, [(0, P()), (8, ch), (12, dict(lg, arm_r=(-60, 30, 0)), 2), (26, dict(s0)), (31, s1, 2), (40, s1), (50, P())], False, None, ex(50, 4, 2, 30))
    c.seq('waltz', 160, [(0, P()), (14, s0), (24, s1, 0), (40, s0, 0), (56, s1, 0), (72, s0, 0), (88, s1, 0), (104, s0, 0), (120, s1, 0), (134, lift), (142, lg, 2), (150, lg), (160, P())], False, [(0, (0, -.05, 0)), (20, (0, .3, 0)), (130, (0, .5, 0)), (142, (0, -.5, .6)), (160, (0, -.05, 0))], dict(ex(160, 8, 2.4, 26, 3), root=[(0, (0, 0, 0), 0), (16, (0, 0, 0), 0), (128, (0, 1440, 0), 0), (160, (0, 1440, 0), 0)]))
    kn = P(hips=(0, 0, 0), torso=(26, 0, 0), chest=(16, 0, 0), head=(26, 0, 0), arm_r=(-50, 10, -10), fore_r=(-20, 0, 0), sword=(60, 0, 0), arm_l=(-40, -20, 10), fore_l=(-90, 0, 0), leg_r=(10, 0, 0), shin_r=(90, 0, 0), foot_r=(30, 0, 0), leg_l=(-86, 0, 4), shin_l=(88, 0, 0), foot_l=(0, 0, 0))
    c.seq('stagger', 150, [(0, P(torso=(-26, 0, 0), head=(-20, 40, 0), arm_r=(10, 0, -70), arm_l=(10, 0, 70))), (12, kn, 2), (128, dict(kn, torso=(30, 0, 0))), (150, P())], False, [(0, (0, -.05, 0)), (12, (0, -1.2, 0), 2), (128, (0, -1.2, 0)), (150, (0, -.05, 0))], ex(150, 3, .6, 4, .4))
    c.seq('ascend', 110, [(0, P()), (14, kn), (44, kn), (56, lift, 3), (92, lift), (110, P())], False, [(0, (0, -.05, 0)), (14, (0, -1.2, 0)), (44, (0, -1.2, 0)), (56, (0, 1.6, 0), 3), (92, (0, 1.8, 0)), (110, (0, -.05, 0))], dict(ex(110, 4, 2, 20, 5), shards=[(0, (0, 0, 0), 0), (50, (0, 0, 0), 0), (100, (0, 0, 1080), 1), (110, (0, 0, 1080), 0)]))
    c.seq('death', 130, [(0, P(torso=(-26, 0, 0), head=(-30, 30, 0), arm_r=(10, 0, -70), arm_l=(10, 0, 70))), (24, kn, 2), (80, dict(kn, head=(40, 0, 0))), (130, dict(bow, torso=(60, 0, 0), chest=(30, 0, 0), leg_r=kn['leg_r'], shin_r=kn['shin_r'], leg_l=kn['leg_l'], shin_l=kn['shin_l']))], False, [(0, (0, -.05, 0)), (24, (0, -1.2, 0), 2), (130, (0, -1.25, 0))], ex(130, 2, .6, 4, 1))

if __name__ == '__main__':
    from view import run
    run('noctavar', build, (3.8, 3.8, 7.6), (0, 2.9, 0), dense=1024)
