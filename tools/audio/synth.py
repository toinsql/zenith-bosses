"""Makes every sound and theme of the mod from scratch with numpy. Run: python3 synth.py [name ...]"""
import json, os, subprocess, sys, wave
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
def sfx(f): S[f.__name__] = f; return f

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

def save(name, x, q):
    x = np.asarray(x); 
    if x.ndim == 1: x = hp(x, 22); x = fade(x / np.abs(x).max() * .92, .002, .04)
    d = os.path.join(OUT, 'sounds'); os.makedirs(d, exist_ok=True); w = '/tmp/zenith_%s.wav' % name
    with wave.open(w, 'wb') as f: f.setnchannels(1 if x.ndim == 1 else 2); f.setsampwidth(2); f.setframerate(SR); f.writeframes((np.clip(x, -1, 1) * 32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', w, '-c:a', 'libvorbis', '-q:a', str(q), '-map_metadata', '-1', os.path.join(d, name + '.ogg')], check=True); print(name, x.shape[0] / SR, os.path.getsize(os.path.join(d, name + '.ogg')) // 1024, 'KB', flush=True)

if __name__ == '__main__':
    M = {'music_vesper': music_vesper, 'music_heliarch': music_heliarch, 'music_orogath': music_orogath}; want = sys.argv[1:] or list(S) + list(M)
    for n in want: save(n, (S.get(n) or M.get(n))(), 4 if n in S else 5)
    j = {n: {'subtitle': 'subtitles.zenith.' + n, 'sounds': [{'name': 'zenith:' + n, **({'attenuation_distance': 96} if n not in ('slash', 'dodge', 'clang') else {'attenuation_distance': 32})}]} for n in S}
    j.update({n: {'sounds': [{'name': 'zenith:' + n, 'stream': True}]} for n in M}); json.dump(j, open(os.path.join(OUT, 'sounds.json'), 'w'), indent=1)
