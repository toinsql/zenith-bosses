"""Makes every sound and theme of the mod from scratch with numpy. Run: python3 synth.py [name ...]"""
import json, os, subprocess, sys, wave as wavefile
import numpy as np
from scipy import signal

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), '../../src/main/resources/assets/zenith')
R = np.random.default_rng(7)


def t(d): return np.arange(int(d * SR)) / SR
def noise(n): return R.standard_normal(n)
def env(n, a, d, p=1.0):
    x = np.arange(n) / SR
    return np.minimum(1, x / max(a, 1e-4)) * np.exp(-np.maximum(0, x - a) / d) ** p
def fade(x, a=.005, b=.03):
    n, m = int(a * SR), int(b * SR); x = x.copy()
    x[:n] *= np.linspace(0, 1, n); x[-m:] *= np.linspace(1, 0, m); return x
def lp(x, f, o=2): return signal.sosfilt(signal.butter(o, min(f, SR * .45), 'low', fs=SR, output='sos'), x)
def hp(x, f, o=2): return signal.sosfilt(signal.butter(o, f, 'high', fs=SR, output='sos'), x)
def bp(x, a, b, o=2): return signal.sosfilt(signal.butter(o, [a, min(b, SR * .45)], 'band', fs=SR, output='sos'), x)
def osc(f, kind='sin', ph=0):
    p = 2 * np.pi * np.cumsum(np.broadcast_to(f, np.shape(f))) / SR + ph
    if kind == 'sin': return np.sin(p)
    if kind == 'saw':
        u = (p / (2 * np.pi)) % 1; dt = np.maximum(np.abs(f) / SR, 1e-9); y = 2 * u - 1
        a = u < dt; b = u > 1 - dt; q = np.where(a, u / dt, 0); y = y - np.where(a, 2 * q - q * q - 1, 0)
        q = np.where(b, (u - 1) / dt, 0); return y - np.where(b, q * q + 2 * q + 1, 0)
    return signal.square(p)
def sweep(x, f0, f1, q=2.0, blocks=60):
    """Band noise whose centre moves from f0 to f1."""
    n = len(x); S = 2048; H = 512; w = np.hanning(S); out = np.zeros(n + S); fr = np.fft.rfftfreq(S, 1 / SR); x = np.pad(x, (0, S))
    for i in range(0, n, H):
        k = i / n; c = f0 * (f1 / f0) ** k if np.isscalar(f1) else np.interp(k, np.linspace(0, 1, len(f1)), f1)
        g = np.exp(-(np.log2(np.maximum(fr, 1) / c) * q) ** 2); out[i:i + S] += np.fft.irfft(np.fft.rfft(x[i:i + S] * w) * g) * w
    return out[:n]
def pad(x, d):
    n = int(d * SR); return x[:n] if len(x) >= n else np.pad(x, (0, n - len(x)))
def verb(x, d=1.6, mix=.35, bright=5000):
    n = int(d * SR); ir = lp(noise(n), bright) * np.exp(-np.arange(n) / SR * 5 / d); ir /= np.sqrt((ir ** 2).sum())
    w = signal.fftconvolve(x, ir); y = np.pad(x, (0, len(w) - len(x))); return y * (1 - mix * .4) + w * mix
def sat(x, k=1.5): return np.tanh(x * k) / np.tanh(k)
def add(*xs):
    n = max(len(x) for x in xs); y = np.zeros(n)
    for x in xs: y[:len(x)] += x
    return y
def at(x, s): return np.concatenate([np.zeros(int(s * SR)), x])
def boom(d=1.6, f0=130, f1=34, k=9): T = t(d); return np.sin(2 * np.pi * np.cumsum(f1 + (f0 - f1) * np.exp(-T * k)) / SR) * env(len(T), .002, d * .32)
def metal(d, base, ratios, dec): 
    T = t(d); return sum(np.sin(2 * np.pi * base * r * T + i) * np.exp(-T / (dec / (1 + i * .35))) / (1 + i * .4) for i, r in enumerate(ratios))
def crackle(d, rate, lo, hi):
    n = int(d * SR); y = np.zeros(n); 
    for p in R.integers(0, n - 2000, int(rate * d)): y[p:p + 1500] += noise(1500) * np.exp(-np.arange(1500) / R.uniform(40, 400)) * R.uniform(.2, 1)
    return bp(y, lo, hi)
def formant(x, F): return sum(bp(x, f * .92, f * 1.09) * g for f, g in F)
AH = [(650, 1), (1080, .6), (2650, .25), (3300, .15)]; OH = [(420, 1), (800, .5), (2500, .12)]; EE = [(300, 1), (2200, .5), (3000, .3)]

S = {}
def sfx(f): S[f.__name__.rstrip('_')] = f; return f

@sfx
def slash():
    x = noise(int(.42 * SR)); return add(sweep(x, 700, [500, 4200, 5200, 1400], 1.6) * env(len(x), .07, .11) * 2.2, metal(.4, 2100, [1, 1.51, 2.27, 3.1], .12) * .06 * env(int(.4 * SR), .05, .15))
@sfx
def charge():
    d = 1.5; T = t(d); k = T / d; f = 110 * 2 ** (k * 2.2); y = sum(osc(f * r, 'saw') for r in (1, 1.006, 1.5, 2.01)) * .16
    y = y * k ** 1.6 + sweep(noise(len(T)), 400, 6500, 2) * k ** 2 * .8 + np.sin(2 * np.pi * np.cumsum(f * 4) / SR) * k ** 3 * .22 * (1 + .5 * np.sin(2 * np.pi * (6 + 14 * k) * T)); return fade(lp(y, 7500), .05, .05)
@sfx
def black_hole():
    d = 4.2; T = t(d); w = 1 + .35 * np.sin(2 * np.pi * (.8 + T * .9) * T); y = sum(osc(np.full(len(T), f) * (1 - .12 * T / d), 'saw', i) for i, f in enumerate((36, 36.4, 54.3, 72.5))) * .22
    y = lp(y, 420) * w + sweep(noise(len(T)), 1600, 90, 1.6) * .7 * w + choir(38, d) * .4 + sweep(noise(len(T))[::-1], 60, 500, 1.2) * .5; return fade(sat(y, 1.4), .35, .7)
@sfx
def implode():
    a = t(.45); pre = sweep(noise(len(a)), 200, 5000, 1.5) * (len(a) and (a / .45) ** 3) * 1.3; return verb(sat(add(pre, at(boom(2.0, 210, 27, 7) * 1.5, .43), at(lp(noise(int(1.2 * SR)), 1400) * env(int(1.2 * SR), .002, .22) * .9, .43)), 1.7), 2.2, .45, 2600)
@sfx
def impact():
    return verb(sat(add(boom(1.3, 170, 38, 14) * 1.3, lp(noise(int(.8 * SR)), 2600) * env(int(.8 * SR), .001, .12), at(crackle(.9, 60, 300, 3500) * env(int(.9 * SR), .001, .4) * .5, .04)), 1.8), 1.2, .3, 3000)
@sfx
def cut():
    T = t(.55); return verb(add(metal(.55, 3100, [1, 1.34, 1.79, 2.41, 3.3], .3) * .22 * env(len(T), .002, .3), sweep(noise(len(T)), 9000, 1500, 1.8) * env(len(T), .004, .06) * 1.8, osc(2600 * np.exp(-T * 9) + 180, 'saw') * env(len(T), .001, .05) * .4), 1.1, .4, 8000)
@sfx
def moon():
    d = 3.6; return verb(add(choir(45, d) * .6, choir(52, d) * .5, sat(boom(3.4, 70, 28, 2) * 1.2), lp(noise(int(d * SR)), 260) * np.linspace(0, 1, int(d * SR)) ** 2 * 2.2), 2, .4)
@sfx
def beam():
    d = 2.6; T = t(d); e = np.minimum(1, T / .04) * np.minimum(1, (d - T) / .5); y = sum(osc(np.full(len(T), f) + 3 * np.sin(2 * np.pi * 7 * T + f), 'saw', f) for f in (82, 82.7, 123.4, 164.6, 247)) * .17
    return add(sat((lp(y, 3400) + bp(noise(len(T)), 1800, 7500) * .3 * (1 + .4 * np.sin(2 * np.pi * 31 * T)) + np.sin(2 * np.pi * 41 * T) * .5) * e, 1.8), boom(.9, 260, 45, 12))
@sfx
def pillar():
    d = 1.5; n = int(d * SR); return verb(add(sweep(noise(n), 500, [900, 5200, 2400, 700], 1.3) * env(n, .03, .3) * 1.5, choir(69, d) * .5 * env(n, .02, .5), choir(76, d) * .35 * env(n, .02, .5), boom(.9, 190, 44, 12) * .8), 1.6, .4, 7000)
@sfx
def clang():
    return verb(add(metal(1.4, 540, [1, 1.47, 2.09, 2.56, 3.39, 4.08, 5.4], .7) * .3, bp(noise(int(.08 * SR)), 2000, 9000) * env(int(.08 * SR), .001, .015) * 1.2, boom(.3, 300, 90, 30) * .4), 1.2, .3, 8000)
@sfx
def shatter():
    g = np.zeros(int(2.4 * SR))
    for i in range(46):
        s = R.uniform(0, 1) ** 2 * 1.6; m = metal(.5, R.uniform(1500, 5200), [1, 1.73, 2.6], R.uniform(.05, .3)) * R.uniform(.05, .3); p = int(s * SR); g[p:p + len(m)] += m[:len(g) - p]
    return verb(sat(add(g, boom(1.6, 180, 32, 9) * 1.2, crackle(1.2, 90, 500, 6000) * env(int(1.2 * SR), .001, .3)), 1.5), 2, .4, 7000)
@sfx
def rumble():
    d = 3.4; n = int(d * SR); w = 1 + .5 * lp(noise(n), 6) / .02 * .3; return fade(sat((lp(noise(n), 110, 3) * 7 * np.clip(w, .3, 2) + crackle(d, 40, 120, 1300) * .8), 1.3), .3, 1.2)
@sfx
def footstep():
    return verb(sat(add(boom(2.0, 95, 24, 8) * 1.6, lp(noise(int(1.1 * SR)), 700) * env(int(1.1 * SR), .004, .2) * 1.4, at(crackle(1.4, 50, 150, 1800) * env(int(1.4 * SR), .01, .5) * .6, .08)), 1.9), 2.4, .4, 1500)
@sfx
def dodge():
    n = int(.3 * SR); return sweep(noise(n), 900, [600, 2600, 900], 1.5) * env(n, .05, .07) * 1.4
@sfx
def stagger():
    return verb(add(metal(2.4, 196, [1, 2.01, 2.76, 3.9, 5.4, 6.7], 1.4) * .3, boom(1.4, 240, 40, 12) * 1.1, bp(noise(int(.15 * SR)), 1500, 8000) * env(int(.15 * SR), .001, .03)), 2.4, .5, 6000)
@sfx
def felled():
    y = add(boom(3, 90, 30, 4) * .9, *[at(choir(m, 5.2) * .4, .05) for m in (38, 50, 57, 62, 65, 69)], at(metal(4, 294, [1, 2, 2.98, 4.1, 5.4], 2.2) * .22, .0)); return verb(fade(y, .01, 1.8), 3, .5)
def voice(f, d, F, rough, sub=1.0):
    T = t(d); c = np.interp(T / d, [0, .12, .5, 1], [.8, 1.22, 1.0, .62]) * f; j = 1 + rough * lp(noise(len(T)), 45) * 6; x = osc(c * j, 'saw') + .7 * osc(c * .5 * j, 'saw') * sub + noise(len(T)) * .28 * rough * 6
    e = np.interp(T / d, [0, .08, .55, 1], [0, 1, .8, 0]); return sat(formant(x, F) * e * 2.4 + lp(x, 180) * e * .5, 2)
@sfx
def vesper_voice(): return verb(add(voice(168, 1.5, [(520, 1), (1500, .7), (2700, .5)], .03), at(voice(84, 1.6, OH, .05) * .6, .03), choir(62, 1.6) * .3), 2.4, .5, 5000)
@sfx
def heliarch_voice(): return verb(add(*[choir(m, 2.2) * .5 for m in (48, 55, 60, 64, 67)], brass(36, 2.0) * .7, metal(2.2, 523, [1, 2.0, 3.01, 4.2], 1.4) * .12), 2.6, .5, 7000)
@sfx
def orogath_voice(): return verb(sat(add(voice(47, 3.6, [(210, 1), (480, .9), (950, .4), (1900, .15)], .06), voice(31, 3.6, [(120, 1), (300, .7)], .08) * .9, lp(noise(int(3.6 * SR)), 300) * env(int(3.6 * SR), .4, 1.2) * 1.2), 1.5), 3, .5, 2200)


# ---- elements, relics and rites ----
@sfx
def thunder():
    n = int(3.2 * SR); return verb(sat(add(hp(noise(int(.25 * SR)), 1200) * env(int(.25 * SR), .001, .025) * 1.6, crackle(1.0, 140, 700, 9000) * env(int(1.0 * SR), .001, .14) * 1.5, boom(2.4, 120, 26, 5) * 1.2, lp(noise(n), 190, 3) * 9 * env(n, .03, .75) * (1 + .5 * np.sin(2 * np.pi * 3.1 * t(3.2) ** .8))), 2), 2.6, .4, 3200)
@sfx
def wave():
    n = int(3.0 * SR); T = t(3.0); return verb(fade(sat(sweep(noise(n), 160, [180, 900, 3400, 1500, 500], 1.0) * np.interp(T, [0, .9, 1.25, 3], [.1, .8, 1.3, 0]) * 2 + lp(noise(n), 150, 3) * 7 * np.interp(T, [0, 1.1, 1.3, 3], [.2, 1, 1.4, 0]), 1.4), .2, .5), 1.8, .35, 6000)
@sfx
def splash():
    d = 1.1; b = np.zeros(int(d * SR))
    for i in range(26): x = t(.09); f = R.uniform(350, 1500); g = np.sin(2 * np.pi * (f * x + f * 3.4 * x * x)) * np.exp(-x * 45) * R.uniform(.1, .5); p = R.integers(0, len(b) - len(g)); b[p:p + len(g)] += g * (1 - p / len(b))
    return verb(add(sweep(noise(int(d * SR)), 2600, 600, .9) * env(int(d * SR), .012, .2) * 1.7, b * .7, boom(.5, 160, 60, 18) * .6), 1.1, .3, 7000)
@sfx
def bell_(): return verb(add(metal(5.5, 98, [.5, 1, 1.19, 1.5, 2, 2.52, 3.01, 4.1, 5.4], 3.4) * .3, metal(1.0, 1180, [1, 1.52, 2.2], .3) * .08, boom(1.0, 200, 80, 20) * .5), 3.4, .5, 4200)
@sfx
def chime():
    T = t(2.6); return verb(sum(np.sin(2 * np.pi * 880 * r * T) * np.exp(-T * k) * g for r, k, g in ((1, 1.7, 1), (2.76, 3.2, .5), (5.4, 6, .28), (8.93, 11, .14))) * .5, 2.4, .45, 9000)
@sfx
def glass():
    T = t(1.4); return verb(add(sum(np.sin(2 * np.pi * f * T + 3 * np.sin(2 * np.pi * 5 * T)) * np.exp(-T * k) for f, k in ((2093, 4), (3136, 5), (4699, 7), (6272, 9))) * .16, sweep(noise(len(T)), 7000, 2600, 2) * env(len(T), .004, .08) * .8), 1.9, .5, 10000)
@sfx
def tick(): return verb(add(metal(.25, 1650, [1, 1.63, 2.9], .03) * .5, bp(noise(int(.03 * SR)), 1800, 7000) * env(int(.03 * SR), .0005, .004) * 1.4, metal(.2, 420, [1, 2.3], .03) * .4), .8, .3, 6000)
@sfx
def cannon(): return verb(sat(add(boom(1.8, 210, 30, 13) * 1.6, lp(noise(int(1.4 * SR)), 1100) * env(int(1.4 * SR), .001, .16) * 1.7, hp(noise(int(.2 * SR)), 1500) * env(int(.2 * SR), .001, .02)), 2.4), 2.4, .4, 2400)
@sfx
def heart():
    """Two beats, far below."""
    b = lambda f, g: lp(add(boom(.7, f, 34, 16) * g, lp(noise(int(.12 * SR)), 260) * env(int(.12 * SR), .002, .03) * g), 420)
    return verb(add(b(92, 1.0), at(b(78, .75), .19)), 1.3, .3, 900)
@sfx
def fire():
    n = int(1.9 * SR); return verb(add(sweep(noise(n), 260, [300, 1300, 800, 240], .9) * np.interp(t(1.9), [0, .16, .6, 1.9], [0, 1.5, .9, 0]), lp(noise(n), 140) * 3 * env(n, .1, .5), crackle(1.9, 46, 900, 7000) * env(n, .05, .8) * .7), 1, .2, 4000)
@sfx
def hiss():
    n = int(1.7 * SR); return fade(hp(noise(n), 3200) * env(n, .03, .45) * .8 + bp(noise(n), 1400, 3000) * env(n, .01, .2) * .7, .01, .3)
@sfx
def vine():
    T = t(1.3); c = crackle(1.3, 130, 180, 2400) * env(len(T), .05, .4); return verb(add(c * 1.4, osc(70 + 50 * np.sin(2 * np.pi * 1.3 * T) + 18 * lp(noise(len(T)), 30) * 8, 'saw') * bp(np.ones(len(T)) + noise(len(T)), 200, 900) * env(len(T), .1, .35) * .8, sweep(noise(len(T)), 300, 1600, 1.4) * env(len(T), .2, .2)), 1, .3, 3000)
@sfx
def gust():
    n = int(2.0 * SR); return fade(add(sweep(noise(n), 300, [320, 1100, 1900, 700, 300], 2.2) * np.interp(t(2), [0, .5, 1, 2], [0, 1, 1.3, 0]) * 1.8, sweep(noise(n), 900, [900, 2600, 3300, 1500], 5) * np.interp(t(2), [0, .7, 1.1, 2], [0, .8, 1, 0]) * 1.5), .1, .4)
@sfx
def rift():
    d = 3.4; T = t(d); return verb(add(black_hole()[:len(T)] * .5, choir(57, d) * .5, choir(64, d) * .4, choir(71, d) * .4, sweep(noise(len(T)), 300, [300, 7000, 1200], 1.6) * np.interp(T, [0, 1, d], [0, 1, 0]), *[at(metal(1.6, 1300 * 1.122 ** (2 * i), [1, 2.76], .7) * .09, .15 * i) for i in range(10)]), 2.6, .5, 8000)
@sfx
def maravel_voice(): return verb(sat(add(voice(58, 3.2, [(260, 1), (620, .8), (1300, .3)], .05), fade(osc(np.interp(t(3.2) / 3.2, [0, .25, .6, 1], [190, 420, 330, 120]) * (1 + .02 * np.sin(2 * np.pi * 5 * t(3.2))), 'sin'), .3, .8) * .7, lp(noise(int(3.2 * SR)), 500) * env(int(3.2 * SR), .3, 1) * .9), 1.4), 3.4, .6, 2600)
@sfx
def ignaroth_voice(): return verb(sat(add(voice(52, 2.6, [(330, 1), (760, .9), (1500, .5)], .1), metal(2.4, 110, [1, 1.41, 2.24, 3.1], 1.2) * .3, crackle(2.4, 60, 400, 4000) * env(int(2.4 * SR), .05, .7) * .6), 2), 2.2, .4, 3500)
@sfx
def zephyra_voice(): return verb(add(voice(330, 1.6, [(900, 1), (2400, .8), (3600, .5)], .05, .4) * .7, voice(495, 1.4, EE, .04, .2) * .5, gust()[:int(1.7 * SR)] * .6), 2.4, .5, 9000)
@sfx
def sylvaris_voice(): return verb(add(voice(230, 1.9, [(700, 1), (1220, .7), (2700, .4)], .02, .3) * .8, at(voice(233, 1.9, OH, .02, .3) * .6, .09), choir(69, 2) * .35, vine() * .35), 2.8, .55, 6000)
@sfx
def noctavar_voice():
    v = voice(126, 1.7, [(500, 1), (1450, .8), (2500, .5)], .03); return verb(add(v * .8, at(v[::-1] * .55, .25), glass() * .35), 3, .6, 7000)
@sfx
def kronvael_voice(): return verb(sat(add(voice(74, 2.4, [(390, 1), (900, .7), (2100, .4)], .02), *[at(tick() * .5, .16 * i) for i in range(12)], metal(2.6, 233, [1, 2, 2.76, 5.4], 1.6) * .25), 1.4), 2.4, .45, 5000)
@sfx
def mordrake_voice(): return verb(sat(add(voice(92, 2.5, [(560, 1), (1050, .9), (2300, .5)], .09), voice(61, 2.5, OH, .1) * .7, at(voice(138, 1.6, AH, .05) * .3, .3)), 1.7), 3, .55, 3600)
@sfx
def ismare_voice(): return verb(add(*[choir(m, 3.2) * .5 for m in (50, 57, 62, 66, 69, 74)], voice(262, 2.6, AH, .012, .4) * .5, metal(3, 587, [1, 2, 2.98, 4.2], 2) * .14, wave()[:int(3 * SR)] * .3), 3.4, .55, 8000)

# ---- instruments ----
def hz(m): return 440 * 2 ** ((m - 69) / 12)
def spec(x, g):
    fr = np.fft.rfftfreq(len(x), 1 / SR); return np.fft.irfft(np.fft.rfft(x) * g(fr), len(x))
def choir(m, d, F=AH):
    T = t(d); y = 0
    for i in range(6):
        vib = 1 + .006 * np.sin(2 * np.pi * (4.7 + i * .23) * T + i * 1.9) * np.minimum(1, T / .5); y = y + osc(hz(m + R.uniform(-.09, .09)) * vib, 'saw', R.uniform(0, 6))
    g = lambda f: sum(a * np.exp(-((f - c) / (c * .16 + 40)) ** 2) for c, a in F) + .5 * np.exp(-((f - hz(m)) / (hz(m) * .5)) ** 2) + .02 * (f < 7000)
    a = min(.22, d * .3); return spec(y, g) * .3 * np.minimum(1, T / a) * np.minimum(1, (d - T) / min(.35, d * .35))
def strings(m, d, bright=1.0, att=.09):
    T = t(d); y = 0
    for i in range(5): y = y + osc(hz(m + R.uniform(-.08, .08)) * (1 + .004 * np.sin(2 * np.pi * (5.3 + i * .2) * T + i)), 'saw', R.uniform(0, 6))
    return spec(y, lambda f: (f > 60) / (1 + (f / (1500 * bright)) ** 2.2)) * .17 * np.minimum(1, T / att) * np.minimum(1, (d - T) / min(.2, d * .3))
def stac(m, d=.2, bright=1.0):
    y = strings(m, d + .12, 1.6 * bright, .006); return y * np.exp(-np.arange(len(y)) / SR / .11) * 1.7
def brass(m, d, k=1.0):
    T = t(d); y = sum(osc(hz(m + x) * (1 - .02 * np.exp(-T * 30)), 'saw', i) for i, x in enumerate((0, .05, -.06))); e = np.minimum(1, T / .06) * (.72 + .28 * np.exp(-T * 3)) * np.minimum(1, (d - T) / min(.15, d * .3))
    return (lp(y, 500) * .5 + lp(y, 2300 * k) * e ** 2 * .6) * e * .24
def bell(m, d=2.2): T = t(d); f = hz(m); return np.sin(2 * np.pi * f * T + 2.2 * np.exp(-T * 5) * np.sin(2 * np.pi * f * 3.5 * T)) * np.exp(-T * 2.1) * .25
def harp(m, d=1.4): T = t(d); f = hz(m); return sum(np.sin(2 * np.pi * f * k * T) * np.exp(-T * (2.4 + k * 1.7)) / k ** 1.4 for k in range(1, 7)) * .24
def organ(m, d):
    T = t(d); f = hz(m); return sum(np.sin(2 * np.pi * f * r * T + r) * a for r, a in ((.5, .5), (1, 1), (2, .7), (3, .3), (4, .4), (6, .15), (8, .18))) * .09 * np.minimum(1, T / .05) * np.minimum(1, (d - T) / .08)
def solo(m, d, prev=None):
    T = t(d); g = np.interp(T, [0, .09], [prev if prev else m, m]); f = hz(g) * (1 + .007 * np.sin(2 * np.pi * 5.4 * T) * np.clip((T - .15) / .3, 0, 1)); y = osc(f, 'saw') + .5 * osc(f * 1.003, 'saw')
    return spec(y, lambda F: (.3 + np.exp(-((F - 500) / 260) ** 2) + .7 * np.exp(-((F - 1500) / 500) ** 2) + .3 * np.exp(-((F - 2900) / 600) ** 2)) * (F < 9000)) * .2 * np.minimum(1, T / .07) * np.minimum(1, (d - T) / .1)
def taiko(k=1.0): return sat(add(boom(1.1, 150 * k, 52 * k, 16) * 1.2, bp(noise(int(.2 * SR)), 200, 2200) * env(int(.2 * SR), .001, .03) * .8), 1.6) * .8
def gran(): return add(boom(1.8, 80, 32, 9) * 1.1, lp(noise(int(.6 * SR)), 500) * env(int(.6 * SR), .003, .1))
def snare(): return bp(noise(int(.28 * SR)), 900, 7000) * env(int(.28 * SR), .001, .06) * .5
def cym(d=2.6): n = int(d * SR); return hp(noise(n), 3500) * env(n, .003, .6) * .3
def swell(d): n = int(d * SR); return hp(noise(n), 3000) * (np.arange(n) / n) ** 3 * .28

class Song:
    def __init__(s, bpm, bars, beats=4):
        s.b = 60 / bpm; s.beats = beats; s.n = int(bars * beats * s.b * SR); s.L = np.zeros(s.n); s.Rr = np.zeros(s.n); s.wet = [np.zeros(s.n), np.zeros(s.n)]
    def put(s, x, bar, beat, g=1.0, pan=0.0, wet=.4):
        p = int((bar * s.beats + beat) * s.b * SR); i = (np.arange(len(x)) + p) % s.n; l, r = g * np.cos((pan + 1) * np.pi / 4) * 1.41, g * np.sin((pan + 1) * np.pi / 4) * 1.41
        np.add.at(s.L, i, x * l); np.add.at(s.Rr, i, x * r); np.add.at(s.wet[0], i, x * l * wet); np.add.at(s.wet[1], i, x * r * wet)
    def d(s, beats): return beats * s.b
    def render(s, room=3.4):
        out = []
        for dry, w in ((s.L, s.wet[0]), (s.Rr, s.wet[1])):
            n = min(s.n, int(room * SR)); ir = np.zeros(s.n); ir[:n] = lp(noise(n), 5200) * np.exp(-np.arange(n) / SR * 5.5 / room); ir[:n] /= np.sqrt((ir ** 2).sum())
            out.append(dry + np.fft.irfft(np.fft.rfft(w) * np.fft.rfft(ir), s.n) * 1.0)
        y = np.stack(out, 1); y /= np.percentile(np.abs(y), 99.7); return np.tanh(y * .95) * .86

def music_vesper():
    """Fast, tragic, D minor. Four parts of eight bars: ostinato, theme, choir with bells, full force."""
    s = Song(138, 40); CH = [(38, (62, 65, 69)), (34, (58, 62, 65)), (43, (58, 62, 67)), (33, (57, 61, 64)), (38, (62, 65, 69)), (41, (60, 65, 69)), (36, (60, 64, 67)), (33, (61, 64, 69))]
    TH = [(0, 0, 74, 3), (0, 3, 77, 1), (1, 0, 76, 1.5), (1, 1.5, 74, .5), (1, 2, 70, 2), (2, 0, 74, 2), (2, 2, 70, 1), (2, 3, 67, 1), (3, 0, 69, 3), (3, 3, 73, 1), (4, 0, 81, 3), (4, 3, 79, 1), (5, 0, 77, 2), (5, 2, 72, 2), (6, 0, 76, 1.5), (6, 1.5, 77, .5), (6, 2, 79, 1), (6, 3, 76, 1), (7, 0, 73, 2), (7, 2, 76, 2)]
    for part in range(5):
        for i, (b, c) in enumerate(CH):
            B = part * 8 + i
            pat = [0, 2, 1, 2, 0, 2, 1, 2] if part != 2 else None
            if pat:
                for e in range(16):
                    n = (c + (c[0] + 12,))[[0, 1, 2, 3, 2, 1, 0, 2, 0, 1, 2, 3, 2, 3, 2, 1][e]]; s.put(stac(n, .16), B, e * .25, .62 * (1.25 if e % 4 == 0 else .85), -.35, .3)
                for e in (0, .75, 1.5, 2, 2.75, 3.5): s.put(stac(b, .24, .7), B, e, 1.0, .25, .2); s.put(stac(b + 12, .2, .8), B, e, .55, .3, .2)
            else:
                for e in range(8): s.put(harp((c[0], c[1], c[2], c[0] + 12, c[2], c[1] + 12, c[0] + 12, c[2])[e] + 0, 1.6), B, e * .5, .6, .3 * np.sin(e), .7)
                s.put(strings(b + 12, s.d(4.1), .5), B, 0, .5, 0, .5)
            for k, m in enumerate(c): s.put(choir(m, s.d(4.15), AH if part in (1, 4) else OH), B, 0, (.18, .3, .42, .34, .5)[part], (-.6, 0, .6)[k], .8)
            if part in (3, 4): s.put(choir(b + 12, s.d(4.1), OH), B, 0, .5, 0, .6); s.put(brass(b + 12, s.d(1.6)), B, 0, .7, .2); s.put(brass(b + 19, s.d(1.6)), B, 2, .5, .2)
            if part != 2:
                for e, g in ((0, 1), (1.5, .6), (2, .85), (3.25, .5), (3.5, .65)) if part else ((0, .9), (2.5, .5)): s.put(taiko(R.uniform(.95, 1.05)), B, e, g * .8, R.uniform(-.3, .3), .35)
                if part >= 3:
                    for e in (1, 3): s.put(snare(), B, e, .7, .1, .4)
            elif i % 2 == 0: s.put(gran(), B, 0, .6, 0, .7)
        if part in (1, 2, 4):
            pr = None
            for (b, e, m, d) in TH:
                if part == 2: s.put(bell(m + 0, 2.6), part * 8 + b, e, .5, .15, .8); s.put(solo(m - 12, s.d(d * 1.03), pr and pr - 12), part * 8 + b, e, .36, -.1, .7)
                else: s.put(solo(m, s.d(d * 1.03), pr), part * 8 + b, e, .62, -.15, .6); s.put(strings(m - 12, s.d(d), 1.2), part * 8 + b, e, .4, .3, .5)
                if part == 4: s.put(choir(m, s.d(d * 1.05)), part * 8 + b, e, .4, .1, .8)
                pr = m
        s.put(cym(), part * 8, 0, .8, .2, .5); s.put(gran(), part * 8, 0, 1, 0, .5); s.put(swell(s.d(4)), part * 8 + 7, 0, .9, 0, .4)
    return s.render(3.0)

def music_heliarch():
    """Solemn and blinding, C minor with a bright last part. Organ, bells, brass and choir."""
    s = Song(108, 32); CH = [(36, (60, 63, 67)), (32, (60, 63, 68)), (39, (58, 63, 67)), (34, (58, 62, 65)), (36, (60, 63, 67)), (41, (60, 65, 68)), (32, (60, 63, 68)), (31, (59, 62, 67))]
    MJ = [(36, (60, 64, 67)), (43, (59, 62, 67)), (45, (60, 64, 69)), (41, (60, 65, 69)), (36, (60, 64, 67)), (38, (62, 65, 69)), (43, (62, 65, 71)), (43, (62, 67, 71))]
    T1 = [(0, 0, 72, 2), (0, 2, 75, 1), (0, 3, 74, 1), (1, 0, 72, 3), (1, 3, 68, 1), (2, 0, 70, 2), (2, 2, 75, 2), (3, 0, 74, 3), (3, 3, 70, 1), (4, 0, 72, 1), (4, 1, 75, 1), (4, 2, 79, 2), (5, 0, 80, 3), (5, 3, 77, 1), (6, 0, 75, 2), (6, 2, 72, 2), (7, 0, 74, 4)]
    T2 = [(0, 0, 76, 2), (0, 2, 79, 2), (1, 0, 74, 3), (1, 3, 71, 1), (2, 0, 72, 2), (2, 2, 76, 2), (3, 0, 77, 3), (3, 3, 76, 1), (4, 0, 79, 2), (4, 2, 84, 2), (5, 0, 81, 3), (5, 3, 77, 1), (6, 0, 79, 2), (6, 2, 74, 2), (7, 0, 71, 2), (7, 2, 74, 2)]
    for part in range(4):
        ch, th = (MJ, T2) if part == 2 else (CH, T1)
        for i, (b, c) in enumerate(ch):
            B = part * 8 + i
            for m in c: s.put(organ(m, s.d(4.02)), B, 0, .5 if part != 1 else .34, 0, .7)
            s.put(organ(b, s.d(4.02)), B, 0, .8, 0, .5); s.put(organ(b + 12, s.d(4.02)), B, 0, .5, 0, .5)
            for k, m in enumerate(c): s.put(choir(m + (12 if part == 2 and k == 0 else 0), s.d(4.1)), B, 0, (.14, .3, .46, .5)[part], (-.7, 0, .7)[k], .9)
            ar = [c[0] + 12, c[1] + 12, c[2] + 12, c[1] + 12]
            for e in range(8 if part in (0, 2) else 16):
                st = .5 if part in (0, 2) else .25
                if part in (0, 2): s.put(bell(ar[e % 4] + (12 if e % 8 == 6 else 0), 1.8), B, e * st, .26, .5 * np.sin(e * 2), .8)
                else: s.put(stac((c + (c[0] + 12,))[(0, 2, 1, 3)[e % 4]], .15), B, e * st, .5 * (1.3 if e % 4 == 0 else .8), -.4, .3)
            if part in (1, 3):
                for e in (0, 1, 1.5, 2.5, 3): s.put(taiko(.85), B, e, .8 if e in (0, 2.5) else .55, .2, .4); s.put(brass(b + 12, s.d(.45)), B, e, .75, .2, .4)
            elif i % 2 == 0: s.put(gran(), B, 0, .9, 0, .6)
            if part == 3: s.put(snare(), B, 1, .5); s.put(snare(), B, 3, .5)
        for (b, e, m, d) in th:
            B = part * 8 + b
            if part == 0: s.put(choir(m, s.d(d * 1.05), OH), B, e, .5, 0, .9)
            else: s.put(brass(m - 12, s.d(d), 1.3), B, e, .95, .15, .6); s.put(brass(m, s.d(d), 1.1), B, e, .45, -.15, .6); s.put(strings(m, s.d(d), 1.5), B, e, .4, -.3, .6)
        s.put(cym(3.5), part * 8, 0, 1, 0, .6); s.put(gran(), part * 8, 0, 1.1, 0, .5); s.put(swell(s.d(4)), part * 8 + 7, 0, 1, 0, .4)
        for k in range(5): s.put(bell(84 + (0, 3, 7, 12, 15)[k], 3), part * 8, k * .12, .3, .3, .9)
    return s.render(4.2)

def music_orogath():
    """Slow, vast and sad, D dorian. Lonely melody over drums as slow as its steps."""
    s = Song(80, 24); CH = [(38, (57, 62, 65)), (36, (60, 64, 67)), (43, (59, 62, 67)), (38, (57, 62, 65)), (41, (60, 65, 69)), (36, (60, 64, 67)), (34, (58, 62, 65)), (33, (57, 60, 64))]
    T1 = [(0, 0, 69, 3), (0, 3, 74, 1), (1, 0, 72, 2), (1, 2, 67, 2), (2, 0, 71, 3), (2, 3, 74, 1), (3, 0, 69, 4), (4, 0, 72, 2), (4, 2, 77, 2), (5, 0, 76, 3), (5, 3, 72, 1), (6, 0, 74, 2), (6, 2, 70, 1), (6, 3, 72, 1), (7, 0, 69, 4)]
    for part in range(3):
        for i, (b, c) in enumerate(CH):
            B = part * 8 + i
            s.put(strings(b, s.d(4.1), .5, .4), B, 0, .85, .1, .5); s.put(strings(b + 12, s.d(4.1), .6, .4), B, 0, .5, -.1, .5)
            for k, m in enumerate(c): s.put(strings(m, s.d(4.15), .8, .5), B, 0, (.42, .45, .6)[part], (-.5, .1, .6)[k], .8); s.put(choir(m, s.d(4.2), OH if part < 2 else AH), B, 0, (.12, .3, .52)[part], (.6, 0, -.6)[k], .9)
            s.put(gran(), B, 0, 1.2, 0, .6); s.put(taiko(.6), B, 0, 1, -.1, .6); s.put(taiko(.62), B, 2, .7, .15, .6)
            if part: 
                for e, g in ((2.75, .5), (3, .6), (3.5, .5)): s.put(taiko(.85), B, e, g, .35, .5)
                s.put(brass(b + 12, s.d(2.6), .7), B, 0, .8 if part == 2 else .45, .25, .7); s.put(brass(b + 19, s.d(1.8), .7), B, 2, .4 if part == 2 else .2, .25, .7)
            if part == 2:
                for e in range(8): s.put(stac((c + (c[0] + 12,))[(0, 1, 2, 3, 2, 3, 2, 1)[e]] , .22), B, e * .5, .75, -.4, .4)
            else:
                for e in range(8): s.put(harp((b + 12, c[0], c[1], c[2], c[0] + 12, c[2], c[1], c[0])[e], 2), B, e * .5, .42, .4, .8)
        pr = None
        for (b, e, m, d) in T1:
            B = part * 8 + b; s.put(solo(m - (0 if part else 0), s.d(d * 1.03), pr), B, e, .7, -.12, .8)
            if part: s.put(choir(m, s.d(d * 1.05)), B, e, .32 * part, .1, .9); s.put(brass(m - 12, s.d(d), 1.1), B, e, .45 * part, .2, .7)
            if part == 2: s.put(strings(m + 12, s.d(d), 1.3), B, e, .35, -.4, .8)
            pr = m
        s.put(cym(4), part * 8, 0, .8, 0, .7); s.put(swell(s.d(4)), part * 8 + 7, 0, .9, 0, .5)
    return s.render(5.0)

# ---- the seven, and the goddess ----
def flute(m, d):
    T = t(d); f = hz(m) * (1 + .006 * np.sin(2 * np.pi * 5.1 * T) * np.clip((T - .12) / .25, 0, 1)); p = 2 * np.pi * np.cumsum(f) / SR; b = bp(noise(len(T)), hz(m) * .8, hz(m) * 2.5) * .12
    return (np.sin(p) + .35 * np.sin(2 * p) + .14 * np.sin(3 * p) + b) * .34 * np.minimum(1, T / .05) * np.minimum(1, (d - T) / .09)
def harpsi(m, d=.9): T = t(d); f = hz(m); return hp(sum(np.sin(2 * np.pi * f * k * T + k) * np.exp(-T * (3 + k * .9)) / k ** .55 for k in range(1, 15) if f * k < 9000), 200) * .13
def box(m, d=1.7): T = t(d); f = hz(m); return (np.sin(2 * np.pi * f * T) * np.exp(-T * 3) + .4 * np.sin(2 * np.pi * f * 4.02 * T) * np.exp(-T * 9) + .15 * np.sin(2 * np.pi * f * 9.7 * T) * np.exp(-T * 22)) * .34
def squeeze(m, d):
    T = t(d); y = sum(osc(np.full(len(T), hz(m + x)), k, i) for i, (x, k) in enumerate(((0, 'saw'), (.14, 'saw'), (-12, 'sq'), (.07, 'sq')))); return spec(y, lambda f: (np.exp(-((f - 900) / 700) ** 2) + .5 * np.exp(-((f - 2400) / 900) ** 2) + .25) * (f < 6500)) * .11 * np.minimum(1, T / .035) * np.minimum(1, (d - T) / .05) * (1 + .12 * np.sin(2 * np.pi * 6 * T))
def anvil(k=1.0): return add(metal(.9, 820 * k, [1, 1.47, 2.09, 2.9, 4.1], .35) * .26, bp(noise(int(.05 * SR)), 2500, 9000) * env(int(.05 * SR), .0005, .01))
def men(m, d): return choir(m, d, [(430, 1), (760, .7), (2300, .12)])
def notes(x):
    """'69:2 72:1 r:1 | ...' to (beat, pitch, length), beats counted from the start of the part."""
    p = 0; out = []
    for w in x.replace('|', ' ').split():
        a, b = w.split(':'); b = float(b)
        if a != 'r': out.append((p, int(a), b))
        p += b
    return out
def line(s, B, th, f, g=.5, pan=0.0, wet=.6, up=0, leg=1.04, slide=False):
    pr = None
    for (b, m, d) in th:
        x = f(m + up, s.d(d * leg), pr) if slide else f(m + up, s.d(d * leg)); s.put(x, B, b, g, pan, wet); pr = m + up
def hold(s, B, c, f, g, wide=.6, wet=.8, len_=None, up=0):
    for k, m in enumerate(c): s.put(f(m + up, s.d(len_ or s.beats * 1.03)), B, 0, g, wide * (k - 1), wet)
def turn(s, B, bars, k=1.0): s.put(cym(3), B, 0, .85 * k, .2, .5); s.put(gran(), B, 0, k, 0, .5); s.put(swell(s.d(s.beats)), B + bars - 1, 0, .9 * k, 0, .4)

def music_maravel():
    """Three to the bar, B minor. The harp rolls like a swell and the deep answers."""
    s = Song(150, 48, 3); CH = [(35, (59, 62, 66)), (35, (59, 62, 66)), (31, (59, 62, 67)), (38, (57, 62, 66)), (40, (59, 64, 67)), (35, (59, 62, 66)), (30, (58, 61, 66)), (30, (58, 61, 64)), (31, (59, 62, 67)), (33, (57, 61, 64)), (38, (57, 62, 66)), (35, (59, 62, 66)), (40, (59, 64, 67)), (31, (59, 62, 67)), (30, (58, 61, 66)), (30, (58, 61, 64))]
    TH = notes('66:2 71:1 | 74:2 73:1 | 71:2 67:1 | 69:3 | 67:1 71:1 76:1 | 74:2 71:1 | 73:3 | 70:3 | 71:2 74:1 | 76:2 73:1 | 78:2 74:1 | 71:3 | 79:2 76:1 | 74:1 73:1 71:1 | 73:3 | 66:3')
    for part in range(3):
        for i, (b, c) in enumerate(CH):
            B = part * 16 + i; a = [b + 12, c[0], c[1], c[2], c[1] + 12, c[2]]
            for e in range(6): s.put(harp(a[e], 1.9), B, e * .5, (.62, .5, .5)[part] * (1.2 if e == 0 else .85), .5 * np.sin(i + e), .7)
            s.put(strings(b, s.d(3.1), .6, .2), B, 0, .8, 0, .5); hold(s, B, c, men, (.3, .4, .62)[part])
            if part:
                for e, g in ((0, 1), (1, .45), (2, .6), (2.5, .4)): s.put(taiko(.8), B, e, g * .85, .3 * (e - 1), .4)
                s.put(brass(b + 12, s.d(1.8)), B, 0, .7 * part ** .5, .2, .5)
                for e in range(12): s.put(stac((c + (c[0] + 12,))[(0, 2, 1, 3)[e % 4]], .14), B, e * .25, .38 * (1.35 if e % 4 == 0 else .8), -.4, .3)
            elif i % 4 == 0: s.put(gran(), B, 0, .7, 0, .8)
            if part == 2 and i % 2: s.put(snare(), B, 2, .5)
        B = part * 16; line(s, B, TH, solo if part != 1 else brass, .62 if part != 1 else .8, -.1, .8, 0 if part != 1 else -12, slide=part != 1)
        if part: line(s, B, TH, choir, .34 * part, .1, .9); line(s, B, TH, strings, .4, -.3, .6)
        turn(s, B, 16, .7 + .15 * part)
        for k in (0, 8): s.put(wave() * .5, B + k, 0, .35, .4 * (1 if k else -1), .3)
    return s.render(4.0)
def music_ignaroth():
    """Work song of a forge, E phrygian. Hammers keep the time and never stop."""
    s = Song(104, 24); CH = [(28, (52, 55, 59)), (28, (52, 55, 59)), (29, (53, 57, 60)), (28, (52, 56, 59)), (33, (52, 57, 60)), (31, (55, 59, 62)), (29, (53, 57, 60)), (28, (52, 56, 59))]
    TH = notes('64:1.5 65:.5 64:1 59:1 | 67:2 65:1 64:1 | 65:1.5 69:.5 72:2 | 71:3 68:1 | 69:1.5 71:.5 72:1 76:1 | 74:2 71:1 67:1 | 69:1 72:1 65:1 69:1 | 68:2 64:2')
    for part in range(3):
        for i, (b, c) in enumerate(CH):
            B = part * 8 + i
            for e, k, g in ((0, 1, .75), (1, 1.2, .45), (2, 1, .75), (2.75, 1.33, .3), (3, 1.2, .45), (3.5, 1.33, .35)): s.put(anvil(k), B, e, g * (.8 + .15 * part), .45 if k > 1.1 else -.45, .5)
            for e in range(16): s.put(stac((b + 12, b + 12, b + 24, b + 12, b + 12, b + 24, b + 12, b + 13)[e % 8], .15, .9), B, e * .25, .72 * (1.3 if e % 4 == 0 else .75), .1, .2)
            for e in (0, .75, 1.5, 2, 3): s.put(brass(b + 12, s.d(.4), .8), B, e, .75, .25, .3); s.put(brass(b + 19, s.d(.4), .8), B, e, .4, -.25, .3)
            for e, g in ((0, 1.1), (.75, .5), (1.5, .6), (2, 1), (3, .7), (3.5, .6)): s.put(taiko(.72 if e in (0, 2) else .95), B, e, g, 0, .35)
            hold(s, B, c, men, (.28, .5, .66)[part], up=0 if part < 2 else 0)
            if part == 2: s.put(snare(), B, 1, .7); s.put(snare(), B, 3, .7); hold(s, B, c, organ, .4)
        B = part * 8
        if part == 0: line(s, B, TH, men, .75, 0, .8, -12)
        else: line(s, B, TH, brass, .95, .1, .6, 0); line(s, B, TH, brass, .8, -.2, .6, -12); line(s, B, TH, choir, .4 * part, 0, .8)
        turn(s, B, 8)
    return s.render(2.8)
def music_zephyra():
    """The fastest one, F sharp minor. A flute riding over strings that never land."""
    s = Song(172, 48); CH = [(30, (57, 61, 66)), (30, (57, 61, 66)), (38, (57, 62, 66)), (38, (57, 62, 66)), (33, (57, 61, 64)), (33, (57, 61, 64)), (40, (56, 59, 64)), (37, (56, 61, 65)), (30, (57, 61, 66)), (35, (59, 62, 66)), (38, (57, 62, 66)), (40, (59, 64, 68)), (33, (57, 61, 64)), (38, (57, 62, 66)), (37, (56, 61, 65)), (37, (56, 59, 65))]
    TH = notes('73:3 74:1 | 73:1 69:1 66:2 | 74:3 76:1 | 74:1 69:1 66:2 | 76:3 78:1 | 76:1 73:1 69:2 | 71:2 76:2 | 77:4 | 78:3 80:1 | 78:1 74:1 71:2 | 81:3 80:1 | 80:1 76:1 71:2 | 76:2 81:2 | 78:2 74:2 | 77:2 80:2 | 73:4')
    for part in range(3):
        for i, (b, c) in enumerate(CH):
            B = part * 16 + i; a = [c[0], c[1], c[2], c[0] + 12, c[1] + 12, c[0] + 12, c[2], c[1]]
            if part != 1:
                for e in range(16): s.put(stac(a[(e + i) % 8] + (12 if part == 2 else 0), .12, 1.2), B, e * .25, .4 * (1.4 if e % 4 == 0 else .85), .5 * np.sin(e * .8), .4)
            else:
                for e in range(8): s.put(harp(a[e] + 12, 1.3), B, e * .5, .5, .5 * np.sin(e), .8)
            for e in (0, 1.5, 3) if part != 1 else (0,): s.put(stac(b + 12, .25, .8), B, e, 1, 0, .2); s.put(taiko(.9), B, e, .8, .2, .4)
            if part == 2: s.put(snare(), B, 2, .6); s.put(brass(b + 12, s.d(3.6)), B, 0, .6, .2)
            s.put(strings(b + 12, s.d(4.1), .7), B, 0, .5, 0, .5); hold(s, B, c, choir, (.22, .34, .44)[part])
        B = part * 16; line(s, B, TH, flute, .95 if part < 2 else .6, .1, .8, 0 if part else 0)
        if part: line(s, B, TH, solo if part == 2 else strings, .55, -.2, .7, 0, slide=part == 2)
        if part == 2: line(s, B, TH, choir, .42, 0, .9, 0)
        turn(s, B, 16, .8)
        for k in (0, 8): s.put(gust() * .5, B + k, 0, .3, .5, .3)
    return s.render(3.2)
def music_sylvaris():
    """A waltz that goes wrong, A minor. Sweet first, then the thorns."""
    s = Song(132, 48, 3); CH = [(33, (57, 60, 64)), (33, (57, 60, 64)), (41, (57, 60, 65)), (41, (57, 60, 65)), (38, (57, 62, 65)), (38, (57, 62, 65)), (40, (56, 59, 64)), (40, (56, 62, 64)), (33, (57, 60, 64)), (36, (55, 60, 64)), (34, (58, 62, 65)), (34, (58, 62, 65)), (38, (57, 62, 65)), (35, (56, 59, 62)), (40, (56, 59, 64)), (33, (57, 60, 64))]
    TH = notes('76:2 72:1 | 69:2 71:1 | 72:2 69:1 | 65:3 | 74:2 77:1 | 76:1 74:1 72:1 | 71:3 | 68:3 | 76:2 81:1 | 79:2 76:1 | 77:2 74:1 | 70:3 | 69:1 74:1 77:1 | 80:2 77:1 | 76:2 68:1 | 69:3')
    for part in range(3):
        for i, (b, c) in enumerate(CH):
            B = part * 16 + i
            s.put(strings(b + 12, s.d(1.1), .7, .03), B, 0, 1, 0, .4)
            for e in (1, 2):
                for k, m in enumerate(c): s.put(harp(m, 1.2) if part == 0 else stac(m, .2), B, e, .5, .4 * (k - 1), .6)
            for e in range(6): s.put(box(c[(0, 2, 1, 2, 0, 1)[e]] + 24, 1.4), B, e * .5, .2 if part != 1 else .28, .6 * np.sin(e * 2 + i), .8)
            if part:
                for e, g in ((0, 1), (1, .4), (2, .5)): s.put(taiko(.85), B, e, g * .9, 0, .4)
                hold(s, B, c, choir, .26 + .2 * part); s.put(brass(b + 12, s.d(1.1)), B, 0, .7, .2, .4)
            if part == 2:
                for e in range(12): s.put(stac((c + (c[0] + 12,))[(3, 1, 2, 0)[e % 4]] + 12, .12), B, e * .25, .34, -.4, .3)
                s.put(snare(), B, 2, .4)
        B = part * 16; line(s, B, TH, box if part == 0 else solo, .85 if part == 0 else .6, 0, .7, 0, slide=part != 0)
        if part == 0: line(s, B, TH, flute, .4, .3, .8)
        else: line(s, B, TH, choir, .36 * part, .1, .9); line(s, B, TH, strings, .4, -.3, .6, 0 if part == 1 else 12)
        turn(s, B, 16, .5 + .25 * part)
    return s.render(3.6)
def music_noctavar():
    """A canon in G minor: the second voice is the first one upside down, a bar behind, like a mirror."""
    s = Song(126, 32); CH = [(31, (55, 58, 62)), (38, (54, 57, 62)), (39, (55, 58, 63)), (36, (55, 60, 63)), (31, (55, 58, 62)), (33, (57, 60, 63)), (38, (57, 60, 62)), (38, (54, 57, 60))]
    TH = notes('67:1 70:.5 74:.5 79:1 78:1 | 74:2 r:.5 69:.5 72:.5 74:.5 | 75:1.5 74:.5 70:1 67:1 | 72:1 75:1 79:2 | 82:1.5 81:.5 79:1 74:1 | 75:1 72:1 69:1 75:1 | 74:1.5 72:.5 69:1 66:1 | 72:1 69:1 66:2')
    sc = [m for m in range(30, 110) if (m - 67) % 12 in (0, 2, 3, 5, 7, 8, 10, 11)]
    def mir(m): return min(sc, key=lambda q: abs(q - (74 + 67 - m)))
    IN = [(b + 4 if b < 28 else b - 28, mir(m), d) for b, m, d in TH]
    for part in range(4):
        for i, (b, c) in enumerate(CH):
            B = part * 8 + i
            for e in range(16 if part else 8): s.put(harpsi((c + (c[0] + 12,))[(0, 2, 1, 3, 2, 3, 1, 2)[e % 8]] + (12 if e % 8 == 5 else 0), .7), B, e * (.25 if part else .5), .55, -.5 if e % 2 else .5, .5)
            s.put(strings(b + 12, s.d(4.05), .6), B, 0, .7, 0, .4); hold(s, B, c, strings, .3 + .06 * part)
            if part in (1, 3):
                for e, g in ((0, 1), (1.5, .55), (2, .8), (3, .5), (3.5, .6)): s.put(taiko(.9), B, e, g * .9, .2, .35); s.put(stac(b + 12, .2, .7), B, e, .9, 0, .2)
                for e in (1, 3): s.put(snare(), B, e, .55)
            if part >= 2: hold(s, B, c, choir, .34 + .14 * (part == 3))
        B = part * 8; f = (harpsi, solo, bell, solo)[part]; g = (1.0, .6, .6, .62)[part]
        line(s, B, TH, (lambda m, d: harpsi(m, d + .6)) if part == 0 else (lambda m, d: bell(m, 2.4)) if part == 2 else solo, g, -.55, .6)
        line(s, B, IN, (lambda m, d: harpsi(m, d + .6)) if part == 0 else (lambda m, d: bell(m, 2.4)) if part == 2 else flute, g, .55, .7)
        if part == 3: line(s, B, TH, choir, .42, -.3, .9); line(s, B, IN, strings, .5, .3, .7)
        turn(s, B, 8, .5 + .5 * (part % 2))
    return s.render(3.8)
def music_kronvael():
    """Sixty ticks a minute, twice over. C sharp minor, the notes turn like wheels of 3, 4 and 5 teeth."""
    s = Song(120, 32); CH = [(37, (61, 64, 68)), (33, (61, 64, 69)), (40, (59, 64, 68)), (35, (59, 63, 66)), (37, (61, 64, 68)), (42, (61, 66, 69)), (33, (61, 64, 69)), (32, (60, 63, 68))]
    TH = notes('80:2 76:1 73:1 | 76:3 75:1 | 71:2 76:2 | 78:3 75:1 | 80:2 85:2 | 83:1 81:1 78:2 | 76:2 73:1 76:1 | 75:3 72:1')
    tk = tick() * .8; tk2 = np.interp(np.arange(0, len(tk), 1.26), np.arange(len(tk)), tk)
    for part in range(4):
        for i, (b, c) in enumerate(CH):
            B = part * 8 + i; w = c + (c[0] + 12, c[1] + 12); n = B * 16
            for e in range(4): s.put(tk if e % 2 else tk2, B, e, .5, .6 if e % 2 else -.6, .4)
            for e in range(16):
                q = n + e
                if q % 3 == 0: s.put(box(w[q // 3 % 5] + 12, 1.2), B, e * .25, .3, -.6, .7)
                if q % 4 == 0 and part: s.put(harpsi(w[q // 4 % 3], .8), B, e * .25, .6, .6, .5)
                if q % 5 == 0 and part > 1: s.put(stac(w[q // 5 % 4], .2), B, e * .25, .6, 0, .4)
            s.put(organ(b, s.d(4.03)), B, 0, .75, 0, .5); hold(s, B, c, organ, .26 + .08 * part)
            if part in (1, 3):
                for e, g in ((0, 1), (1, .5), (2, .85), (2.75, .45), (3, .55), (3.5, .5)): s.put(taiko(.85), B, e, g * .9, .2, .35)
                s.put(brass(b + 12, s.d(1.9)), B, 0, .75, .2, .4); s.put(brass(b + 19, s.d(1.9)), B, 2, .5, -.2, .4)
            if part == 3: hold(s, B, c, choir, .5); s.put(snare(), B, 1, .5); s.put(snare(), B, 3, .6)
        B = part * 8
        if part in (0, 2): line(s, B, TH, lambda m, d: bell(m, 2.6), .6, 0, .8)
        else: line(s, B, TH, brass, .8, .1, .6, -12); line(s, B, TH, strings, .55, -.2, .6, 0); line(s, B, TH, solo, .4, .2, .6, 0)
        s.put(bell_toll(), B, 0, .6, 0, .7); turn(s, B, 8, .5 + .5 * (part % 2))
    return s.render(3.4)
def bell_toll(): return metal(5, 138.6, [.5, 1, 1.19, 1.5, 2, 2.52, 3.01], 3) * .35
def music_mordrake():
    """A shanty for the drowned, D minor in six. The crew sings it back."""
    s = Song(196, 48, 6); CH = [(38, (57, 62, 65)), (38, (57, 62, 65)), (36, (55, 60, 64)), (33, (57, 60, 64)), (34, (58, 62, 65)), (41, (57, 60, 65)), (31, (55, 58, 62)), (33, (57, 61, 64)), (38, (57, 62, 65)), (36, (55, 60, 64)), (41, (57, 60, 65)), (36, (55, 60, 64)), (34, (58, 62, 65)), (31, (55, 58, 62)), (33, (57, 61, 64)), (38, (57, 62, 65))]
    TH = notes('69:2 69:1 69:1 67:1 65:1 | 69:3 74:3 | 72:2 72:1 72:1 71:1 67:1 | 69:6 | 70:2 70:1 70:1 69:1 67:1 | 69:3 65:3 | 67:2 65:1 64:1 62:1 64:1 | 61:3 57:3 | 74:2 74:1 74:1 76:1 77:1 | 76:3 72:3 | 77:2 77:1 77:1 76:1 74:1 | 72:6 | 74:2 74:1 74:1 72:1 70:1 | 70:3 67:3 | 69:2 67:1 65:1 64:1 61:1 | 62:6')
    for part in range(3):
        for i, (b, c) in enumerate(CH):
            B = part * 16 + i
            s.put(strings(b + 12, s.d(2.6), .7, .03), B, 0, .9, 0, .3); s.put(strings(b + 7, s.d(2.6), .7, .03), B, 3, .7, 0, .3)
            for e in (2, 5):
                for k, m in enumerate(c): s.put(squeeze(m, s.d(.8)), B, e, .5, .5 * (k - 1), .4)
            for e, g in ((0, 1.1), (3, .8), (5, .4)): s.put(taiko(.75), B, e, g, 0, .4)
            s.put(bp(noise(int(.1 * SR)), 300, 1400) * env(int(.1 * SR), .001, .02), B, 3, .8, .3, .5)
            if part: hold(s, B, c, men, .3 + .16 * part); s.put(brass(b + 12, s.d(2.6)), B, 0, .6, .2)
            if part == 2:
                for e in range(12): s.put(stac((c + (c[0] + 12,))[(0, 1, 2, 3, 2, 1)[e % 6]] + 0, .12), B, e * .5, .5, -.4, .3)
                s.put(snare(), B, 3, .5)
        B = part * 16; line(s, B, TH, squeeze if part < 2 else brass, .95 if part < 2 else .85, -.1, .6, 0, .96)
        if part: line(s, B, TH, men, .72, 0, .8, 0); line(s, B, TH, men, .6, .2, .8, -12)
        if part == 2: line(s, B, TH, solo, .5, .2, .7, 0)
        turn(s, B, 16, .6 + .2 * part)
        s.put(bell_toll(), B, 0, .5, 0, .7); s.put(bell_toll(), B + 8, 0, .4, 0, .7)
    return s.render(3.2)
GOD = notes('74:3 69:1 | 78:3 76:1 | 74:1 76:1 78:1 81:1 | 80:4 | 83:3 81:1 | 78:2 74:2 | 76:1.5 78:.5 79:1 76:1 | 73:4')
def music_ismare():
    """D lydian, wide as the sky she was locked in. The same theme comes back in the last fight, sung slowly by the stars."""
    s = Song(116, 40); CH = [(38, (62, 66, 69)), (38, (62, 66, 73)), (40, (59, 64, 68)), (40, (59, 64, 68)), (35, (59, 62, 66)), (43, (59, 62, 67)), (40, (59, 64, 67)), (33, (61, 64, 69))]; DK = [(35, (59, 62, 66)), (42, (61, 66, 69)), (43, (59, 62, 67)), (40, (59, 64, 68)), (35, (59, 62, 66)), (31, (59, 62, 67)), (40, (59, 64, 67)), (42, (58, 61, 66))]
    TD = notes('71:2 74:1 78:1 | 76:1.5 74:.5 73:2 | 74:2 79:2 | 80:3 76:1 | 78:2 83:2 | 81:1 79:1 74:2 | 76:1 79:1 83:1 79:1 | 82:4')
    for part in range(5):
        ch, th = (DK, TD) if part in (2, 3) else (CH, GOD)
        for i, (b, c) in enumerate(ch):
            B = part * 8 + i; a = (c[0], c[1], c[2], c[0] + 12, c[1] + 12, c[2] + 12, c[1] + 12, c[0] + 12)
            s.put(strings(b, s.d(4.1), .6), B, 0, .85, 0, .5); s.put(organ(b + 12, s.d(4.05)), B, 0, .6, 0, .6); hold(s, B, c, choir, (.34, .42, .44, .56, .7)[part]); hold(s, B, c, strings, .34)
            for e in range(8): s.put(harp(a[e], 1.8), B, e * .5, .5 if part != 3 else .3, .5 * np.sin(e), .8)
            if part:
                for e in range(16): s.put(stac(a[(e * 3) % 8], .13), B, e * .25, .4 * (1.4 if e % 4 == 0 else .8), -.4, .3)
                for e, g in (((0, 1), (2, .7), (3, .4), (3.5, .5)) if part < 3 else ((0, 1.1), (.75, .5), (1.5, .6), (2, 1), (2.75, .5), (3, .6), (3.5, .7))): s.put(taiko(.8), B, e, g, .2 * (e - 1.5), .4)
                s.put(brass(b + 12, s.d(3)), B, 0, .5 + .12 * part, .2, .5)
            if part >= 3: s.put(snare(), B, 1, .6); s.put(snare(), B, 3, .6)
        B = part * 8
        if part == 0: line(s, B, th, flute, .8, .1, .9); line(s, B, th, choir, .4, 0, .9)
        else: line(s, B, th, choir, .6, 0, .9); line(s, B, th, brass, .75, .15, .7, -12); line(s, B, th, strings, .5, -.25, .7, 0)
        if part == 4: line(s, B, th, solo, .5, .2, .7, 0); line(s, B, th, brass, .5, -.2, .7, 0)
        turn(s, B, 8, .7 + .1 * part)
    return s.render(4.6)
def music_cosmos():
    """The goddess theme at half the pace, with an organ that keeps climbing. For the fight among the stars."""
    s = Song(92, 40); CH = [(38, (62, 66, 69)), (37, (61, 66, 69)), (35, (62, 66, 71)), (43, (62, 67, 71)), (40, (64, 67, 71)), (42, (61, 66, 70)), (43, (62, 67, 71)), (45, (61, 64, 69))]
    SL = [(b * 2, m, d * 2) for b, m, d in GOD]
    for part in range(5):
        for i, (b, c) in enumerate(CH):
            B = part * 8 + i; a = (c[0] + 12, c[2], c[1] + 12, c[2], c[2] + 12, c[2], c[1] + 12, c[2])
            for e in range(16): s.put(organ(a[e % 8] + (12 if part > 1 and e % 8 == 4 else 0), s.d(.3)), B, e * .25, (.34, .4, .44, .5, .55)[part] * (1.2 if e % 4 == 0 else .9), .5 * np.sin(e * .7), .8)
            s.put(organ(b, s.d(4.05)), B, 0, .9, 0, .6); s.put(organ(b - 12, s.d(4.05)), B, 0, .7, 0, .5); hold(s, B, c, choir, (.18, .3, .42, .5, .72)[part], up=0); hold(s, B, c, strings, .2 + .09 * part, up=0)
            if part:
                s.put(taiko(.55), B, 0, 1.1, 0, .6); s.put(taiko(.6), B, 2.5, .7, .1, .6)
                if part > 1: s.put(brass(b + 12 if b < 40 else b, s.d(3.6)), B, 0, .5 + .1 * part, .2, .6); s.put(taiko(.8), B, 1.5, .5, -.3, .5); s.put(taiko(.8), B, 3.5, .6, .3, .5)
                if part > 2:
                    for e in range(8): s.put(stac(a[e], .2), B, e * .5, .6, -.4, .4)
                    s.put(snare(), B, 2, .5)
        if part in (1, 3):
            B = part * 8; line(s, B, SL, choir, .7, 0, .9); line(s, B, SL, brass, .8, .15, .8, -12); line(s, B, SL, strings, .55, -.2, .8, 0)
        for k in range(8): s.put(bell((86, 81, 90, 93, 88, 85, 97, 81)[k], 3), part * 8 + k, 1.5, .3, .7 * np.sin(k * 2), .95)
        turn(s, part * 8, 8, .6 + .1 * part)
    return s.render(6.0)
def _storm(bpm, CH, TH, parts, low, drive, anv):
    """The goddess theme in a storm. drive is how hard the drums push, anv adds iron on the beat."""
    s = Song(bpm, parts * 8)
    for part in range(parts):
        k = part / max(1, parts - 1)
        for i, (b, c) in enumerate(CH):
            B = part * 8 + i; a = (c[0], c[2], c[1], c[2], c[0] + 12, c[2], c[1] + 12, c[2])
            s.put(strings(b, s.d(4.1), .8), B, 0, .85, 0, .4); s.put(organ(b + 12, s.d(4.05)), B, 0, .5 + .3 * low, 0, .5); s.put(brass(b + 12, s.d(2.4)), B, 0, .55 + .25 * k, .2, .5); hold(s, B, c, choir, .34 + .3 * k); hold(s, B, c, men, .3 * low + .15, up=-12)
            for e in range(16): s.put(stac(a[e % 8] - (12 if e % 4 == 0 else 0), .12), B, e * .25, (.5 + .2 * k) * (1.5 if e % 4 == 0 else .85), -.35 + .7 * (e % 2), .25)
            for e, g in ((0, 1.2), (.75, .6), (1.5, .8), (2, 1.1), (2.75, .6), (3, .7), (3.25, .5), (3.5, .8), (3.75, .6)): s.put(taiko(.62 + .16 * (e % 1 > 0)), B, e, g * drive, .25 * (e - 1.6), .35)
            s.put(gran(), B, 0, .7 * drive, 0, .4); s.put(snare(), B, 1, .55 * drive); s.put(snare(), B, 3, .65 * drive)
            if anv: s.put(anvil(.8), B, 0, .5 * anv, .3, .4); s.put(anvil(1.1), B, 2.5, .35 * anv, -.3, .4)
        B = part * 8
        if part % 3 != 0: line(s, B, TH, brass, .85, .15, .6, -12); line(s, B, TH, choir, .6, 0, .9); line(s, B, TH, strings, .6, -.25, .7, 0)
        if part == parts - 1: line(s, B, TH, solo, .5, .2, .7, 0)
        turn(s, B, 8, .8 + .1 * part)
    return s
def music_deluge():
    """Second form. The same melody, turned to B minor and driven by the storm."""
    DK = [(35, (59, 62, 66)), (42, (61, 66, 69)), (43, (59, 62, 67)), (40, (59, 64, 68)), (35, (59, 62, 66)), (31, (59, 62, 67)), (40, (59, 64, 67)), (42, (58, 61, 66))]
    TD = notes('71:1 74:1 78:2 | 76:1 74:.5 73:.5 69:2 | 74:1 79:1 83:2 | 80:2 76:2 | 78:1 83:1 86:2 | 81:1 79:1 74:2 | 76:1 79:1 83:1 79:1 | 82:3 78:1')
    return _storm(136, DK, TD, 5, .3, 1.0, 0).render(4.4)
def music_abyss():
    """Fury. Half a step lower, iron on every beat and men's voices from the sea floor."""
    AB = [(34, (58, 61, 65)), (34, (58, 61, 66)), (35, (59, 63, 66)), (34, (58, 61, 65)), (39, (58, 63, 66)), (37, (56, 61, 64)), (35, (59, 63, 66)), (41, (57, 60, 65))]
    TA = notes('70:1.5 71:.5 73:2 | 77:1.5 75:.5 73:2 | 75:1 78:1 83:2 | 82:3 77:1 | 78:1 75:1 70:2 | 76:1 73:1 68:2 | 71:1 75:1 78:1 83:1 | 81:4')
    return _storm(152, AB, TA, 4, 1.0, 1.25, 1.0).render(4.4)
def music_veil():
    """Third form. Drums as heavy as wings, and a choir that never finds its home chord."""
    s = Song(112, 40); CH = [(33, (57, 60, 64)), (34, (58, 62, 65)), (33, (57, 60, 64)), (41, (56, 60, 65)), (38, (57, 62, 65)), (39, (58, 63, 67)), (34, (58, 62, 65)), (40, (56, 59, 64))]
    TH = notes('69:2 72:1 76:1 | 77:2 74:2 | 76:1.5 74:.5 72:2 | 68:3 72:1 | 74:2 77:1 81:1 | 82:2 79:2 | 77:1 74:1 70:2 | 71:2 68:2')
    for part in range(5):
        for i, (b, c) in enumerate(CH):
            B = part * 8 + i; g = .8 + .12 * part; s.put(strings(b, s.d(4.1), .6), B, 0, .9, 0, .5); s.put(organ(b + 12, s.d(4.05)), B, 0, .6, 0, .6); hold(s, B, c, choir, .36 + .09 * part); hold(s, B, c, men, .4, up=-12)
            for e, v in ((0, 1.4), (1.5, .8), (2, 1.2), (3.33, .6), (3.66, .8)): s.put(taiko(.5), B, e, v * g, .2 * (e - 1.6), .5)
            s.put(gran(), B, 0, g, 0, .5); s.put(gran(), B, 2, .7 * g, 0, .5)
            if part: 
                for e in range(12): s.put(stac((c[0], c[1], c[2], c[1] + 12, c[2], c[1])[e % 6], .16), B, e / 3, .5 * (1.3 if e % 3 == 0 else .8), .4 * np.sin(e), .4)
                s.put(brass(b + 12, s.d(3)), B, 0, .45 + .1 * part, .2, .5)
            s.put(bell((81, 82, 81, 80, 86, 87, 82, 83)[i], 3), B, 1, .28, .5 * (-1) ** i, .95)
        B = part * 8
        if part == 0: line(s, B, TH, flute, .7, .1, .95)
        else: line(s, B, TH, brass, .8, .15, .7, -12); line(s, B, TH, choir, .55, 0, .9); line(s, B, TH, strings, .5, -.25, .8, 0)
        turn(s, B, 8, .7 + .1 * part)
    return s.render(5.2)
def music_era():
    """After her. The theme at last in plain D major, with the sun behind it."""
    s = Song(96, 24); CH = [(38, (62, 66, 69)), (43, (62, 67, 71)), (45, (61, 64, 69)), (47, (62, 66, 71)), (43, (62, 67, 71)), (38, (62, 66, 69)), (40, (62, 67, 71)), (45, (61, 64, 69))]
    TH = notes('66:1 69:1 74:2 | 71:1 74:1 79:2 | 76:1.5 74:.5 73:1 76:1 | 78:3 74:1 | 79:1 78:1 74:2 | 78:1 81:1 86:2 | 83:1 81:1 79:1 76:1 | 81:2 85:2')
    for part in range(3):
        for i, (b, c) in enumerate(CH):
            B = part * 8 + i; a = (c[0], c[1], c[2], c[0] + 12, c[1] + 12, c[2] + 12, c[0] + 24, c[2] + 12); s.put(strings(b, s.d(4.1), .5), B, 0, .8, 0, .6); hold(s, B, c, strings, .3 + .1 * part); hold(s, B, c, choir, (.2, .5, .7)[part])
            for e in range(8): s.put(harp(a[e], 2), B, e * .5, .55, .5 * np.sin(e), .8)
            if part: s.put(brass(b + 12, s.d(3.4)), B, 0, .5 + .15 * part, .2, .6); s.put(taiko(.7), B, 0, .7 * part, 0, .6); s.put(taiko(.8), B, 2, .5 * part, .2, .6); s.put(gran(), B, 0, .4 * part, 0, .5)
        B = part * 8; line(s, B, TH, (flute, choir, choir)[part], .8, .1, .9)
        if part: line(s, B, TH, brass, .8, .15, .8, -12); line(s, B, TH, strings, .6, -.2, .8, 0)
        turn(s, B, 8, .5 + .2 * part)
    for m in (50, 57, 62, 66, 69, 74): s.put(choir(m, s.d(6)), 23, 2, .3, 0, .9)
    return s.render(6.0)

def save(name, x, q):
    x = np.asarray(x); 
    if x.ndim == 1: x = hp(x, 22); x = fade(x / np.abs(x).max() * .92, .002, .04)
    d = os.path.join(OUT, 'sounds'); os.makedirs(d, exist_ok=True); w = '/tmp/zenith_%s.wav' % name
    with wavefile.open(w, 'wb') as f: f.setnchannels(1 if x.ndim == 1 else 2); f.setsampwidth(2); f.setframerate(SR); f.writeframes((np.clip(x, -1, 1) * 32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', w, '-c:a', 'libvorbis', '-q:a', str(q), '-map_metadata', '-1', os.path.join(d, name + '.ogg')], check=True); print(name, x.shape[0] / SR, os.path.getsize(os.path.join(d, name + '.ogg')) // 1024, 'KB', flush=True)

if __name__ == '__main__':
    M = {k: v for k, v in globals().items() if k.startswith('music_')}; want = sys.argv[1:] or list(S) + list(M)
    for n in want: save(n, (S.get(n) or M.get(n))(), 4)
    j = {n: {'subtitle': 'subtitles.zenith.' + n, 'sounds': [{'name': 'zenith:' + n, **({'attenuation_distance': 96} if n not in ('slash', 'dodge', 'clang', 'splash', 'hiss', 'vine') else {'attenuation_distance': 32})}]} for n in S}
    j.update({n: {'sounds': [{'name': 'zenith:' + n, 'stream': True}]} for n in M}); json.dump(j, open(os.path.join(OUT, 'sounds.json'), 'w'), indent=1)
