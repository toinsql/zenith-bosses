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
ps = [blade(), staff(), fist(), sigil('vesper_sigil', pal('2a2140 463764 6d5a96 a08fc9'), pal('07050d 120c22 1e1438'), vs, (6, 4, 12)),
      sigil('heliarch_sigil', pal('6b4312 a8711f dda73b ffe08c'), pal('3a1608 5b260b 80390f'), hs, (32, 14, 4)), sigil('orogath_sigil', pal('2b3132 465051 6b7674 9aa5a0'), pal('0b1716 12221f 1a322d'), os_, (10, 13, 14))]
b = bar(); s = Image.new('RGBA', (32 * 6 * 7, 32 * 7 + 100), (90, 95, 105, 255))
for i, p in enumerate(ps): im = Image.fromarray(p).resize((224, 224), 0); s.paste(im, (i * 224, 0), im)
im = Image.fromarray(b).resize((1024, 128), 0); s.paste(im, (100, 215), im); s.save('/home/user/out/items.png')
