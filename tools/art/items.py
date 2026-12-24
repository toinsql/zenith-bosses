"""Item icons (32x32) and the frame of the boss bar."""
import math, os
import numpy as np
from PIL import Image
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/zenith/textures')
N = 32
def pal(h): return [tuple(int(x[i:i + 2], 16) for i in (0, 2, 4)) for x in h.split()]
class C:
    def __init__(s): s.p = np.zeros((N, N, 4), np.uint8)
    def px(s, x, y, c):
        if 0 <= x < N and 0 <= y < N: s.p[y, x] = (*c, 255)
    def shade(s, f, P):
        """f(x, y) gives a level from 0 (dark) to 1 (light), or None for empty."""
        for y in range(N):
            for x in range(N):
                v = f(x + .5, y + .5)
                if v is not None: s.px(x, y, P[int(min(.999, max(0, v)) * len(P))])
        return s
    def line(s, c):
        """Dark outline around the drawing."""
        a = s.p[..., 3] > 0; q = s.p.copy()
        for y in range(N):
            for x in range(N):
                if not a[y, x] and any(0 <= x + i < N and 0 <= y + j < N and a[y + j, x + i] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))): q[y, x] = (*c, 255)
        s.p = q; return s
    def save(s, n): os.makedirs(A + '/item', exist_ok=True); Image.fromarray(s.p).save(A + '/item/' + n + '.png'); return s.p
def diag(x, y):
    """Along the diagonal from the lower left corner, and the distance to it."""
    return ((x) + (N - y)) / math.sqrt(2), ((x) - (N - y)) / math.sqrt(2)

def blade():
    c = C(); D = pal('120d1d 1d1530 2c2047 43306b 6a4aa6'); V = pal('6b35e0 9a63ff c9a6ff f3e8ff'); G = pal('4a3a22 7d6231 b8954a ecd28a')
    def body(x, y):
        a, d = diag(x, y)
        if a < 14 or a > 43: return None
        w = 3.3 * min(1, (43.5 - a) / 7) + .25; 
        return None if abs(d) > w else .15 + .5 * (d < 0) + .25 * (abs(d) < .7)
    c.shade(body, D)
    def edge(x, y):
        a, d = diag(x, y)
        if a < 15 or a > 43.5: return None
        w = 3.3 * min(1, (43.5 - a) / 7) + .25
        if w - 1.05 < -d <= w: return .55 + .4 * math.sin(a * .8)
        if abs(d + .1) < .55 and 17 < a < 37 and int(a) % 4 != 0: return .3
        return None
    c.shade(edge, V)
    def hilt(x, y):
        a, d = diag(x, y)
        if 2.5 < a < 11.5 and abs(d) < 1.05: return .2 + .35 * (int(a * .9) % 2)
        if a <= 3.4 and math.hypot(a - 2.6, d) < 1.8: return .8
        return None
    c.shade(hilt, pal('2a1c2f 3d2844 58395f'))
    def guard(x, y):
        a, d = diag(x, y); r = math.hypot(a - 16.5, d)
        return .35 + .5 * (d < 0) if 4.6 < r < 6.7 and a < 16 else None
    c.shade(guard, G)
    def gem(x, y):
        a, d = diag(x, y); r = math.hypot(a - 13, d); return 1 - r / 2 if r < 1.7 else None
    return c.shade(gem, V).line((9, 6, 14)).save('eclipse_blade')
def staff():
    c = C(); W = pal('4b2d1a 6f4524 97642f'); G = pal('7a4a12 b87a1d eab03a ffe08a fff6cf')
    c.shade(lambda x, y: (lambda a, d: .2 + .5 * (d < 0) if 1.5 < a < 32 and abs(d) < 1.05 else None)(*diag(x, y)), W)
    c.shade(lambda x, y: (lambda a, d: .3 + .5 * (d < 0) if (abs(a - 7) < .8 or abs(a - 19) < .8 or 23 < a < 26) and abs(d) < 1.7 else None)(*diag(x, y)), G)
    cx, cy = 23.5, 8.5
    def sun(x, y):
        dx, dy = x - cx, y - cy; r = math.hypot(dx, dy); q = math.atan2(dy, dx) * 8 / math.tau; k = abs(q - round(q))
        if r < 4: return 1 - r / 5.5
        if 5 < r < 6.3: return .45 + .25 * (dx + dy < 0)
        if 6.3 <= r < (8.6 if round(q) % 2 == 0 else 7.6) and k < .16: return .7
        return None
    return c.shade(sun, G).line((43, 22, 8)).save('helio_staff')
def fist():
    c = C(); S = pal('23282a 343b3d 4b5455 687271 8b9592 aeb7b0'); T = pal('1a8f80 35e8cc b6fff0'); rr = np.random.default_rng(3).random((N, N)) * .16
    def f(x, y):
        n = rr[int(y), int(x)]
        for i, (x0, y0) in enumerate(((7.5, 6), (13, 4.6), (18.5, 5), (24, 7))):
            if abs(x - x0) < 2.6 and y0 < y < y0 + 8.5: return .62 - (y - y0) * .035 + n + (.16 if x < x0 - 1.4 else 0) - (.22 if x > x0 + 1.7 else 0)
        if 4.8 < x < 27 and 14 < y < 21.5: return .52 - (y - 14) * .03 + n - (x > 24) * .15
        if 4 < x < 12 and 13 < y < 19: return .72 + n
        if 8.5 < x < 23.5 and 21.5 <= y < 29.5: return .36 + n + (.12 if y < 23 else 0)
        return None
    c.shade(f, S)
    for x, y in ((16, 14), (15, 15), (17, 15), (14, 16), (18, 16), (16, 16), (15, 17), (17, 17), (16, 18), (14, 18), (18, 18), (16, 20), (11, 25), (13, 25), (16, 25), (19, 25), (21, 25), (16, 24), (16, 26)): c.px(x, y, T[1 if (x + y) % 3 else 2])
    return c.line((14, 17, 18)).save('titan_fist')
def sigil(name, R, F, draw, edge):
    c = C(); m = 16
    def ring(x, y):
        r = math.hypot(x - m, y - m); q = math.atan2(y - m, x - m); 
        if 11.2 < r < 14.2: return .55 - .35 * ((x - m) + (y - m)) / 20 + (.2 if abs(r - 12.7) < .5 else 0)
        if r <= 11.2: return None
        k = q * 8 / math.tau; return .75 if r < 15.6 and abs(k - round(k)) < .09 else None
    c.shade(lambda x, y: .1 + .3 * math.hypot(x - 11, y - 11) / 12 if math.hypot(x - m, y - m) <= 11.4 else None, F).shade(ring, R); draw(c)
    return c.line(edge).save(name)
def vs(c):
    V = pal('4a1fb0 7a45f0 b48cff f0e4ff')
    def f(x, y):
        r = math.hypot(x - 16, y - 16); s = math.hypot(x - 17.6, y - 14.6)
        if r < 7.6 and s > 5.9: return .35 + .6 * (1 - abs(r - 6.5) / 2.4)
        return None
    c.shade(f, V)
    for x, y in ((9, 11), (22, 20), (12, 22), (21, 9), (18, 14)): c.px(x, y, V[3])
def hs(c):
    G = pal('c4761a f2a92f ffd76b fff7d6')
    def f(x, y):
        dx, dy = x - 16, y - 16; r = math.hypot(dx, dy); q = math.atan2(dy, dx) * 12 / math.tau; k = abs(q - round(q))
        if r < 4.4: return 1 - r / 6
        return .5 if 5.3 < r < (9.8 if round(q) % 3 == 0 else 7.9) and k < .22 else None
    c.shade(f, G)
def os_(c):
    T = pal('128272 27c9b0 6ff5df e2fff8')
    def f(x, y):
        dx, dy = abs(x - 16), y - 16
        if dx + abs(dy) * 1.6 < 9.5 and dx + abs(dy) * 1.6 > 7.4: return .5
        if math.hypot(dx, dy) < 3: return 1 - math.hypot(dx, dy) / 4
        if dx < .8 and 6.3 < abs(dy) < 9.5: return .4
        return None
    c.shade(f, T)
def bar():
    W, H = 256, 32; p = np.zeros((H, W, 4), np.uint8); G = pal('3b2c17 7b5f30 b9964f ead69a fff6d8')
    def px(x, y, k):
        for X in (x, W - 1 - x):
            if 0 <= y < H: p[y, X] = (*G[k], 255)
    # Bar inside: x 10..245, y 12..18.
    for x in range(9, 128): px(x, 11, 2 if x > 14 else 3); px(x, 19, 1); px(x, 10, 0) if x > 12 else None; px(x, 20, 0) if x > 12 else None
    for y in range(11, 20): px(9, y, 2)
    for i in range(7):
        for y in range(-i // 1, i + 1):
            if abs(y) == i or i == 6: 
                if abs(y) <= 6 - 0: px(2 + i, 15 + y, 3 if y < 0 else 1)
    px(1, 15, 4); px(2, 15, 4); px(5, 15, 4); px(6, 15, 3); px(4, 15, 3); px(5, 14, 3); px(5, 16, 3)
    for k in range(-5, 6): px(127 - abs(k), 11 if False else 21 - (5 - abs(k)) // 3, 2)
    for x, y in ((127, 22), (126, 21), (127, 21), (125, 21)): px(x, y, 3)
    os.makedirs(A + '/gui', exist_ok=True); Image.fromarray(p).save(A + '/gui/bar.png'); return p

def hexd(x, y, n=6):
    r = math.hypot(x, y); q = math.atan2(y, x); k = math.tau / n; return r * math.cos((q + k / 2) % k - k / 2)
# ---- sigils of the new bosses ----
def g_maravel(c):
    P = pal('0d6f86 25c3cf 8ff2f2 f2ffff')
    c.shade(lambda x, y: (.35 + .6 * (1 - abs(math.hypot(x - 16, y - 16) - (2.2 + 1.35 * ((math.atan2(y - 16, x - 16) + math.pi) % math.tau))) / 1.1)) if abs(math.hypot(x - 16, y - 16) - (2.2 + 1.35 * ((math.atan2(y - 16, x - 16) + math.pi) % math.tau))) < 1.1 else None, P)
    for x, y in ((16, 16), (15, 16), (16, 15), (15, 15)): c.px(x, y, P[3])
def g_ignaroth(c):
    P = pal('8f2208 e2520f ffa02e fff0a8')
    def f(x, y):
        dx, dy = x - 16 + 1.3 * math.sin(y * .55), y - 16; u = (dy + 9.5) / 18
        if not 0 < u < 1: return None
        w = 6.6 * (u / .68) ** 1.25 if u < .68 else 6.6 * math.sqrt(max(0, 1 - ((u - .68) / .32) ** 2)); d = abs(dx)
        return None if d > w else min(1, .15 + 1.0 * (1 - d / w) * (.35 + u * .8))
    c.shade(f, P)
def g_zephyra(c):
    P = pal('2f6fb0 7fd4ff d8f6ff ffffff'); pts = [(18, 6), (12, 15.5), (16.4, 15.5), (13, 26), (21, 13.6), (16.8, 13.6)]
    def ins(x, y):
        r = False
        for i in range(len(pts)):
            (x0, y0), (x1, y1) = pts[i], pts[i - 1]
            if (y0 > y) != (y1 > y) and x < (x1 - x0) * (y - y0) / (y1 - y0) + x0: r = not r
        return r
    c.shade(lambda x, y: .9 - (y - 6) / 30 if ins(x, y) else None, P)
def g_sylvaris(c):
    P = pal('a01c4c ff5c86 ffa9bf fff0c4')
    def f(x, y):
        dx, dy = x - 16, y - 16; r = math.hypot(dx, dy); R = 4.6 + 4.6 * abs(math.cos(math.atan2(dy, dx) * 2.5 + 1.57))
        return None if r > R else 1 if r < 2.2 else .7 - .6 * r / R
    c.shade(f, P)
def g_noctavar(c):
    P = pal('3a4763 8ea6d0 d6e5ff ffffff')
    c.shade(lambda x, y: (.25 + .7 * (x - y > 0)) * (1 if abs((x - 16) + (y - 16) * .35) > .7 else .1) if abs(x - 16) / 6 + abs(y - 16) / 9.6 < 1 else None, P)
def g_kronvael(c):
    P = pal('8a5a12 e0a02c ffd970 fff8dc')
    def f(x, y):
        dx, dy = x - 16, y - 16; r = math.hypot(dx, dy)
        if 7.6 < r < 9.4: return .5
        if abs(dx) < .9 and -7 < dy < 1: return .95
        if abs(dy) < .9 and -1 < dx < 5: return .7
        return .4 if r < 9 and r > 6.4 and (abs(dx) < .6 or abs(dy) < .6) else None
    c.shade(f, P)
def g_mordrake(c):
    P = pal('0e5a44 2bd39b 9affd8 f0fff8')
    def f(x, y):
        dx, dy = x - 16, y - 16
        if abs(dx) < 1 and -7 < dy < 8: return .7
        if 6 < math.hypot(dx, dy + 1) < 8.2 and dy > 1.5: return .5
        if abs(dy + 4) < .9 and abs(dx) < 4.4: return .6
        r = math.hypot(dx, dy + 8); return .85 if 1 < r < 2.4 else None
    c.shade(f, P)
def g_ismare(c):
    P = pal('2a86a8 68dcf2 ffe3a0 ffffff')
    def f(x, y):
        dx, dy = x - 16, y - 16; r = math.hypot(dx, dy)
        if r < 2.6: return .95
        for k in range(3):
            a = -.55 + k * .5; u = abs(dx) * math.cos(a) + dy * math.sin(a); v = -abs(dx) * math.sin(a) + dy * math.cos(a)
            if 2.6 < u < 10.4 - k and abs(v) < 1.3 * (1 - (u - 2.6) / 9): return .25 + .6 * u / 10
        return None
    c.shade(f, P)
STY = {'maravel': ('0d3640 1b5f6b 3d98a0 9ae6e4', '020d14 06202b 0b3440', g_maravel, (2, 12, 16)), 'ignaroth': ('2a201d 4b3a33 7d6050 c79a70', '140504 2b0b06 451209', g_ignaroth, (14, 6, 4)), 'zephyra': ('3f6a6a 6fa39c b0d8cf f0fff8', '0a1626 12283f 1c3c58', g_zephyra, (6, 12, 20)),
 'sylvaris': ('3a2a17 5f4a26 8a7a3a c4c266', '10180a 1c2b10 2a4018', g_sylvaris, (10, 14, 6)), 'noctavar': ('2a2d38 5a6072 a4adc2 f2f5ff', '05060b 0e1119 181d2a', g_noctavar, (6, 7, 12)), 'kronvael': ('4a3210 85602a c69a4a ffe6a0', '0c0f1e 151a33 20284a', g_kronvael, (14, 10, 6)),
 'mordrake': ('1e2a26 3a4c45 6d857a b4cfc0', '03110d 07211a 0c3428', g_mordrake, (4, 12, 10)), 'ismare': ('6b5426 b08f45 ecd08a fffbe6', '04182b 082c4a 0e4468', g_ismare, (6, 12, 22))}
# ---- relics ----
def horn():
    c = C(); P = pal('0d3a44 1d7f8c 57d3d6 d8fffb'); S = pal('6d5f42 b7a676 efe4bd fffdf0')
    def f(x, y):
        dx, dy = x - 19, y - 12; r = math.hypot(dx, dy); q = math.atan2(dy, dx); t = ((q + 2.2) % math.tau) / 4.4
        if t > 1: return None
        w = .9 + 4.4 * t ** 1.3; d = abs(r - (6.5 + 4 * t)); return .25 + .7 * (1 - d / w) if d < w else None
    c.shade(f, S)
    c.shade(lambda x, y: (lambda v: .6 if v is not None and int((math.atan2(y - 12, x - 19) + 7) * 3) % 3 == 0 else None)(f(x, y)), P)
    return c.line((8, 16, 20)).save('tide_horn')
def hammer():
    c = C(); W = pal('1e1512 35241c 543a2b'); I = pal('17171b 2c2d34 4b4d57 80838f'); F = pal('b32a07 ff6d14 ffb63d fff2b0')
    c.shade(lambda x, y: .3 + .4 * (int(diag(x, y)[0]) % 4 < 2) if 2 < diag(x, y)[0] < 30 and abs(diag(x, y)[1]) < 1.35 else None, W)
    def head(x, y):
        a, d = diag(x, y); return .25 + .5 * (d < 0) + .2 * (abs(a - 31) > 4) if 25 < a < 37 and abs(d) < 9.2 else None
    c.shade(head, I); c.shade(lambda x, y: 1 - abs(diag(x, y)[0] - 31) / 3 if abs(diag(x, y)[0] - 31) < 2.2 - .15 * abs(diag(x, y)[1]) and abs(diag(x, y)[1]) < 8 else None, F)
    return c.line((10, 6, 6)).save('ember_hammer')
def plume():
    c = C(); P = pal('2b6d9c 6cc3ef c3eeff ffffff')
    def f(x, y):
        a, d = diag(x, y); d += .012 * (a - 22) ** 2 - 1.5
        if abs(d) < .6 and 4 < a < 41: return .95
        if not 12 < a < 42: return None
        w = 6.4 * math.sin((a - 10) / 33 * math.pi) ** .6
        return None if abs(d) > w or (int(a + abs(d) * .9) % 6 == 0 and abs(d) > w * .45) else .3 + .5 * (1 - abs(d) / w) + .1 * (int(a + abs(d)) % 2)
    return c.shade(f, P).line((10, 26, 44)).save('storm_plume')
def heart():
    c = C(); P = pal('5e0f2e b02250 ff5c86 ffd3dd'); G = pal('24401a 4a7a2c 8cc84f')
    c.shade(lambda x, y: .5 if (abs(math.hypot(x - 16, y - 16) - 12.4) < 1.2 and (int(math.atan2(y - 16, x - 16) * 5) % 2 == 0 or abs(math.hypot(x - 16, y - 16) - 12.4) < .7)) else None, G)
    def f(x, y):
        X, Y = (x - 16) / 9.2, -(y - 15.4) / 9.2; v = (X * X + Y * Y - .75) ** 3 - X * X * Y ** 3
        return None if v > 0 else .75 - .55 * math.hypot(x - 13, y - 12) / 12 + .25 * (abs(math.sin(x * .9 + y * .5)) < .16)
    return c.shade(f, P).line((26, 8, 16)).save('bloom_heart')
def rapier():
    c = C(); B = pal('5c6a88 9fb2d8 dfeaff ffffff'); H = pal('2b2230 5a3247 c23a62'); S = pal('4a4d5c 9298ac e8ecf8')
    c.shade(lambda x, y: .4 + .5 * (diag(x, y)[1] < 0) if 13 < diag(x, y)[0] < 44 and abs(diag(x, y)[1]) < 1.25 * min(1, (45 - diag(x, y)[0]) / 8) + .2 else None, B)
    c.shade(lambda x, y: .3 + .4 * (int(diag(x, y)[0]) % 2) if 2 < diag(x, y)[0] < 11 and abs(diag(x, y)[1]) < 1.1 else None, H)
    c.shade(lambda x, y: (lambda a, d: .3 + .6 * (d < 0) if (abs(math.hypot(a - 11, d) - 5) < 1 and a < 14) or (abs(a - 13) < .9 and abs(d) < 5) else None)(*diag(x, y)), S)
    return c.line((12, 10, 20)).save('mirror_rapier')
def watch():
    c = C(); G = pal('5a3a10 a5742a e8b953 fff0b4'); D = pal('0b0f22 141b38 22305c'); L = pal('ffe9b0 ffffff')
    def f(x, y):
        r = math.hypot(x - 16, y - 18); 
        if 9.4 < r < 12.4: return .7 - .4 * ((x - 16) + (y - 18)) / 18
        return .6 if math.hypot(x - 16, y - 4.4) < 2.6 and math.hypot(x - 16, y - 4.4) > 1.1 else None
    c.shade(lambda x, y: .2 + .6 * (1 - math.hypot(x - 14, y - 16) / 11) if math.hypot(x - 16, y - 18) <= 9.6 else None, D).shade(f, G)
    def h(x, y):
        dx, dy = x - 16, y - 18
        if abs(dx) < .8 and -7.4 < dy < .8 or abs(dx - dy * -.0) < .8 and 0 < 0: return .8
        if abs(dx + dy * .5) < .9 and 0 < dy < 0: return .8
        if 0 < dx < 5 and abs(dy + dx * .5) < .8: return .3
        r = math.hypot(dx, dy); q = math.atan2(dy, dx) * 12 / math.tau; return .4 if 7.4 < r < 8.8 and abs(q - round(q)) < .13 else None
    return c.shade(h, L).line((22, 12, 4)).save('last_hour')
def lantern():
    c = C(); I = pal('101a17 24352f 46615a 86a79b'); F = pal('0c7d58 2fe0a4 a8ffdf ffffff')
    c.shade(lambda x, y: 1 - math.hypot(x - 16, (y - 18.5) * .85) / 7.4 if abs(x - 16) < 6 and 11 < y < 26 else None, F)
    def f(x, y):
        dx = abs(x - 16)
        if 9 < y < 12 and dx < 7 or 25 < y < 28.5 and dx < 7.4: return .4 + .3 * (y < 10.5)
        if 5.5 < y < 9 and dx < 3 + (y - 5.5): return .5
        if 11 < y < 26 and (5.2 < dx < 6.7 or dx < .6): return .45
        r = math.hypot(x - 16, y - 4.6); return .8 if 1.8 < r < 3.2 else None
    return c.shade(f, I).line((3, 12, 9)).save('captain_lantern')
def scepter():
    c = C(); G = pal('6b4d14 b98a30 f2cd72 fffbe0'); T = pal('0b4a78 2aa4dc a6ecff ffffff')
    c.shade(lambda x, y: .35 + .4 * (diag(x, y)[1] < 0) if 2 < diag(x, y)[0] < 28 and abs(diag(x, y)[1]) < 1.15 else None, G)
    def tri(x, y):
        a, d = diag(x, y)
        if 26 < a < 43.5 and abs(d) < 1.5 * min(1, (44 - a) / 8) + .2: return .9
        if 28 < a < 40 and abs(abs(d) - (3.2 + 2.6 * math.sin((a - 28) / 12 * 2.2))) < 1: return .6
        return None
    c.shade(tri, G)
    return c.shade(lambda x, y: (lambda a, d: 1 - math.hypot(a - 27, d) / 4 if math.hypot(a - 27, d) < 3 else None)(*diag(x, y)), T).line((20, 14, 8)).save('flood_scepter')
def compass():
    c = C(); G = pal('4a3413 8a6426 d6a549 ffe9a6'); D = pal('100a22 1d1238 2f1f58'); R = pal('ff4a5e ffffff')
    c.shade(lambda x, y: .15 + .7 * (1 - math.hypot(x - 13, y - 13) / 13) if math.hypot(x - 16, y - 16) < 11 else None, D)
    def f(x, y):
        dx, dy = x - 16, y - 16; r = math.hypot(dx, dy); q = math.atan2(dy, dx) * 8 / math.tau; k = abs(q - round(q))
        if 10.4 < r < 13.4: return .65 - .4 * (dx + dy) / 19
        return .8 if r < (9.6 if round(q) % 2 == 0 else 5.4) and k * r < (1.3 if r < 4 else 1.4 * (1 - (r - 4) / 6.4)) else None
    c.shade(f, G)
    c.shade(lambda x, y: 0 if abs(x - 16) < 2 * (1 - (16 - y) / 10.5) and 6.4 < y < 16 else None, R)
    return c.line((14, 9, 6)).save('zenith_compass')

# ---- blocks, 16 by 16 ----
rng = np.random.default_rng(5)
def blk(n, f):
    p = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            v = f(x, y)
            if v is not None: p[y, x] = (*[int(max(0, min(255, q))) for q in v], 255)
    os.makedirs(A + '/block', exist_ok=True); Image.fromarray(p).save(A + '/block/' + n + '.png'); return p
def mix(a, b, k): return tuple(a[i] * (1 - k) + b[i] * k for i in range(3))
def noise(): return rng.random((16, 16))
COL = ['b06bff', 'ffc24a', '43e8c8', '35dfe8', 'ff7a1e', '7fd4ff', 'ff5c86', 'bcd8ff', 'ffc24a', '3dffb4', '4fd8ff']; STONE = ['1c1626', '7a5a34', '3a4442', '12333c', '2a201d', '6f8a8a', '2f3a1e', '2b303c', '3a2c18', '1b2824', '2f4a5c']
def blocks():
    out = []; n = noise()
    def side(x, y): e = min(x, y, 15 - x, 15 - y); return mix((40, 38, 46), (98, 94, 108), (.25 if e == 0 else .75 if e == 1 else .45) + .2 * n[y, x]) if not (6 <= x <= 9 and 4 <= y <= 11) else mix((60, 50, 80), (200, 180, 240), .5 + .5 * n[y, x])
    out.append(blk('shrine_side', side))
    for i in range(11):
        c1, s1 = pal(COL[i])[0], pal(STONE[i])[0]; n = noise()
        def top(x, y):
            dx, dy = x - 7.5, y - 7.5; r = math.hypot(dx, dy); q = math.atan2(dy, dx); b = mix(tuple(v * .7 for v in s1), tuple(min(255, v * 1.5 + 14) for v in s1), .3 + .5 * n[y, x])
            if i == 7: e = max(abs(dx), abs(dy)); return (235, 240, 255) if e > 7 else mix((60, 80, 130), (225, 238, 255), .5 + .5 * math.sin((x + y) * .7 + 1.5 * math.sin(x * .5)))
            e = max(abs(dx), abs(dy))
            if e > 7: return tuple(v * .6 for v in b)
            rays = [4, 8, 5, 3, 6, 4, 5, 2, 12, 4, 6][i]; g = 1 if abs(r - 5.6) < .55 else .75 if r < 1.6 else .85 if r < 5 and abs(math.sin(q * rays / 2 + (.5 * r if i in (3, 5, 10) else 0))) < .24 else 0
            return mix(b, mix(c1, (255, 255, 255), .25), g)
        out.append(blk(f'shrine_top_{i}', top))
    n = noise(); out.append(blk('mirror_gold', lambda x, y: mix((120, 78, 24), (246, 200, 98), .25 + .5 * n[y, x] * .5 + .35 * ((x + y) % 5 == 0))))
    out.append(blk('mirror_disc', lambda x, y: mix((255, 206, 96), (255, 252, 226), max(0, 1 - math.hypot(x - 5, y - 5) / 10)) if math.hypot(x - 7.5, y - 7.5) < 7 else (150, 100, 34)))
    n = noise(); out.append(blk('chime_copper', lambda x, y: mix((44, 104, 94), (124, 196, 172), .2 + .6 * n[y, x])))
    for i, h in enumerate(('7fe4ff', 'ffe08a', 'ff9ac4', 'a8ff9a')): k = pal(h)[0]; out.append(blk(f'chime_{i}', lambda x, y: mix(tuple(v * .45 for v in k), mix(k, (255, 255, 255), .5), (.25, .9, .7, .15)[x % 4] * (.8 + .2 * (y % 5 != 0)))))
    n = noise(); out.append(blk('bell', lambda x, y: mix((40, 74, 66), (190, 160, 84), min(1, max(0, .15 + .7 * n[y, x] + (.35 if y in (3, 4, 12) else 0) - .3 * (n[(y * 3) % 16, x] > .7))))))
    n = noise(); out.append(blk('harpoon_iron', lambda x, y: mix((48, 58, 66), (150, 164, 172), .2 + .55 * n[y, x] + .2 * (x % 8 == 0)))); out.append(blk('harpoon_wood', lambda x, y: mix((52, 36, 26), (116, 82, 54), .3 + .4 * (y % 4 != 0) * n[y // 2, x // 5] + .2 * n[y, x]))); out.append(blk('harpoon_tip', lambda x, y: mix((255, 214, 130), (255, 255, 240), n[y, x])))
    n = noise()
    for i in range(4):
        def xm(x, y):
            dx, dy = x - 7.5, y - 7.5; d = min(abs(dx - dy), abs(dx + dy)) / 1.414; r = math.hypot(dx, dy)
            if i and r < 1.6 + i * 1.7: return mix((58, 40, 22), (120, 88, 52), n[y, x] * .7 + .3 * (r > .6 + i * 1.7)) if i < 3 or r > 3 else (40 + 40 * n[y, x], 220, 160)
            return mix((130, 16, 20), (216, 44, 40), n[y, x]) if d < 1.25 and max(abs(dx), abs(dy)) < 7.2 and n[y, x] > .06 else None
        out.append(blk(f'x_mark_{i}', xm))
    return out
ps = [blade(), staff(), fist(), sigil('vesper_sigil', pal('2a2140 463764 6d5a96 a08fc9'), pal('07050d 120c22 1e1438'), vs, (6, 4, 12)),
      sigil('heliarch_sigil', pal('6b4312 a8711f dda73b ffe08c'), pal('3a1608 5b260b 80390f'), hs, (32, 14, 4)), sigil('orogath_sigil', pal('2b3132 465051 6b7674 9aa5a0'), pal('0b1716 12221f 1a322d'), os_, (10, 13, 14))]
ps += [sigil(k + '_sigil', pal(r), pal(f), g, e) for k, (r, f, g, e) in STY.items()] + [horn(), hammer(), plume(), heart(), rapier(), watch(), lantern(), scepter(), compass()]
b = bar(); bl = blocks(); R = 12; s = Image.new('RGBA', (R * 128, 2 * 128 + 300), (90, 95, 105, 255))
for i, p in enumerate(ps): im = Image.fromarray(p).resize((128, 128), 0); s.paste(im, (i % R * 128, i // R * 128), im)
for i, p in enumerate(bl): im = Image.fromarray(p).resize((96, 96), 0); s.paste(im, (i % 15 * 100, 270 + i // 15 * 100), im)
s.save('/home/user/out/items.png')
