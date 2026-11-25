#!/usr/bin/env python3
"""Synthesises every sound of the mod (no downloaded audio) and encodes it as mono Ogg Vorbis.

    python3 tools/gen_sounds.py        # needs numpy, scipy and ffmpeg
"""
import subprocess, tempfile
from pathlib import Path
import numpy as np
from scipy import signal
from scipy.io import wavfile

SR = 44100
OUT = Path(__file__).resolve().parent.parent / 'src/main/resources/assets/hoaviolation/sounds'
OUT.mkdir(parents=True, exist_ok=True)
rng = np.random.default_rng(7)


def t(sec):
    return np.arange(int(SR * sec)) / SR


def noise(sec):
    return rng.standard_normal(int(SR * sec))


def bp(x, lo, hi, order=2):
    sos = signal.butter(order, [lo, hi], btype='band', fs=SR, output='sos')
    return signal.sosfilt(sos, x)


def lp(x, f, order=2):
    return signal.sosfilt(signal.butter(order, f, btype='low', fs=SR, output='sos'), x)


def hp(x, f, order=2):
    return signal.sosfilt(signal.butter(order, f, btype='high', fs=SR, output='sos'), x)


def env(n, a=0.01, r=0.05):
    e = np.ones(n)
    na, nr = max(1, int(SR * a)), max(1, int(SR * r))
    e[:na] = np.linspace(0, 1, na)
    e[-nr:] *= np.linspace(1, 0, nr)
    return e


def loopable(x, fade=0.25):
    """Cross-fade the tail into the head so the clip repeats without a click."""
    n = int(SR * fade)
    head, tail = x[:n], x[-n:]
    w = np.linspace(0, 1, n)
    out = x[:-n].copy()
    out[:n] = head * w + tail * (1 - w)
    return out


def save(name, x, peak=0.8):
    x = np.asarray(x, dtype=np.float64)
    x = x / (np.max(np.abs(x)) + 1e-9) * peak
    with tempfile.NamedTemporaryFile(suffix='.wav', delete=False) as f:
        wavfile.write(f.name, SR, (x * 32767).astype(np.int16))
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', f.name, '-ac', '1', '-c:a', 'libvorbis', '-q:a', '4',
                        str(OUT / f'{name}.ogg')], check=True)
    Path(f.name).unlink()


def voiced(freq, sec, formants, breath=0.03):
    """A buzzy source through a few resonances: good enough for a honk or a sigh."""
    n = int(SR * sec)
    f = np.broadcast_to(freq, (n,)) if np.ndim(freq) else np.full(n, freq)
    phase = 2 * np.pi * np.cumsum(f) / SR
    src = sum(np.sin(k * phase) / k for k in range(1, 18)) + breath * rng.standard_normal(n) * 6
    out = np.zeros(n)
    for fc, q, g in formants:
        b, a = signal.iirpeak(fc, q, fs=SR)
        out += g * signal.lfilter(b, a, src)
    return out


# --- goose honk: two nasal notes, the second lower
def honk():
    a = voiced(np.linspace(420, 380, int(SR * .16)), .16, [(900, 6, 1), (1700, 8, .8), (2800, 8, .4)])
    b = voiced(np.concatenate([np.linspace(330, 300, int(SR * .1)), np.linspace(300, 250, int(SR * .22))]), .32,
               [(800, 6, 1), (1500, 8, .9), (2600, 8, .4)])
    a *= env(len(a), .01, .04); b *= env(len(b), .015, .12)
    return np.concatenate([a, np.zeros(int(SR * .03)), b])


save('goose_honk', honk())

# --- toilet flush: a rush of water that swirls away
n = noise(2.6)
tt = t(2.6)
rush = bp(n, 300, 3500) * np.clip(tt / .15, 0, 1) * np.exp(-np.clip(tt - 1.2, 0, None) * 2.2)
gurgle = bp(noise(2.6), 150, 700) * (0.5 + 0.5 * np.sin(2 * np.pi * (5 + 6 * tt) * tt)) * np.clip((tt - 1.0) / .4, 0, 1) * np.exp(-np.clip(tt - 1.9, 0, None) * 5)
save('toilet_flush', rush + 1.4 * gurgle)

# --- blower fan: steady hum with air noise (loops)
tt = t(2.5)
hum = sum(np.sin(2 * np.pi * f * tt) * g for f, g in ((118, 1), (236, .5), (354, .25), (59, .3)))
air = lp(hp(noise(2.5), 200), 1800) * 0.9
save('blower_loop', loopable(hum * 0.5 + air * (1 + 0.08 * np.sin(2 * np.pi * 7 * tt))), peak=0.6)

# --- inflate (rising whoosh) and deflate (long falling wheeze)
tt = t(2.0)
whoosh = np.zeros_like(tt)
nz = noise(2.0)
for i in range(8):                      # crude sweeping band-pass
    seg = slice(i * len(tt) // 8, (i + 1) * len(tt) // 8)
    fc = 250 * (1.45 ** i)
    whoosh[seg] = bp(nz, fc * .6, fc * 1.6)[seg]
save('inflate', whoosh * np.clip(tt / .4, 0, 1) * env(len(tt), .2, .3) + 0.3 * np.sin(2 * np.pi * np.cumsum(60 + 60 * tt / 2) / SR))
tt = t(2.6)
wheeze = voiced(np.linspace(300, 110, len(tt)), 2.6, [(500, 3, 1), (1100, 4, .5)], breath=0.5)
save('deflate', (wheeze * 0.4 + bp(noise(2.6), 400, 2500) * 0.8) * env(len(tt), .05, 1.6) * np.exp(-tt * .5))

# --- bug zapper: mains buzz (loops) and the zap
tt = t(2.0)
buzz = signal.square(2 * np.pi * 120 * tt, duty=.35) * 0.3 + np.sin(2 * np.pi * 60 * tt) * 0.5 + bp(noise(2.0), 3000, 7000) * 0.05
save('zapper_loop', loopable(lp(buzz, 2500) * (1 + 0.05 * np.sin(2 * np.pi * 3 * tt))), peak=0.5)
tt = t(0.35)
crack = hp(noise(0.35), 1500) * np.exp(-tt * 18) * (signal.square(2 * np.pi * 95 * tt) > 0)
save('zap', crack + 0.6 * hp(noise(0.35), 4000) * np.exp(-tt * 60))


# --- wind chimes: four metal-tube notes
def tube(f, sec=2.2):
    tt = t(sec)
    return sum(g * np.sin(2 * np.pi * f * r * tt) * np.exp(-tt * d)
               for r, g, d in ((1, 1, 1.8), (2.76, .5, 3.0), (5.4, .25, 5.0), (8.93, .12, 8.0))) * env(len(tt), .002, .2)


for i, f in enumerate((880, 987.8, 1174.7, 1318.5), 1):
    x = tube(f)
    if i % 2 == 0:                      # even ones get a second, later strike
        y = np.zeros_like(x); k = int(SR * .35); y[k:] = tube(f * 1.498)[:-k] * .6
        x = x + y
    save(f'chime{i}', x, peak=0.6)

# --- whirligig: soft ticks over a faint whirr (loops)
tt = t(1.0)
x = bp(noise(1.0), 500, 1500) * 0.08
for k in range(4):
    j = int(SR * (0.02 + k * 0.25))
    click = hp(rng.standard_normal(600), 2000) * np.exp(-np.arange(600) / 60)
    x[j:j + 600] += click * 0.9
save('whirligig_loop', loopable(x, fade=0.01), peak=0.45)

# --- string lights: mains hum (loops)
tt = t(2.0)
save('lights_loop', loopable(np.sin(2 * np.pi * 60 * tt) + .5 * np.sin(2 * np.pi * 120 * tt) + .2 * np.sin(2 * np.pi * 180 * tt)), peak=0.35)

# --- gnome turning: a short scrape of stone on stone
tt = t(0.55)
rough = np.abs(lp(noise(0.55), 40)) * 6
save('gnome_scrape', bp(noise(0.55), 500, 2200) * rough * env(len(tt), .03, .2), peak=0.7)

# --- push mower: reel blades clattering
tt = t(0.7)
x = bp(noise(0.7), 800, 3000) * 0.15
for k in range(9):
    j = int(SR * (0.02 + k * 0.074))
    click = bp(rng.standard_normal(900), 1500, 5000) * np.exp(-np.arange(900) / 90)
    x[j:j + 900] += click
save('mower', x * env(len(tt), .01, .1), peak=0.7)

# --- the inspector: a sigh, a pen, a hammer
tt = t(1.3)
sigh = voiced(np.linspace(210, 150, len(tt)), 1.3, [(600, 3, 1), (1200, 4, .6), (2500, 5, .2)], breath=0.9)
save('inspector_sigh', (sigh * 0.25 + bp(noise(1.3), 500, 3000)) * env(len(tt), .25, .8), peak=0.6)
tt = t(0.9)
strokes = (np.sin(2 * np.pi * 7 * tt) > 0.2) * (0.6 + 0.4 * np.sin(2 * np.pi * 23 * tt))
save('pen_scratch', hp(noise(0.9), 2500) * strokes * env(len(tt), .02, .1), peak=0.5)
tt = t(0.25)
save('hammer_tap', np.sin(2 * np.pi * 180 * tt) * np.exp(-tt * 40) + hp(noise(0.25), 1500) * np.exp(-tt * 90) * 0.8)

# --- recliner creak and couch spring
tt = t(0.8)
f = 320 + 120 * np.sin(2 * np.pi * 1.5 * tt) + 40 * np.sin(2 * np.pi * 31 * tt)
creak = signal.sawtooth(2 * np.pi * np.cumsum(f) / SR) * (np.sin(2 * np.pi * 38 * tt) > -0.2)
save('recliner_creak', bp(creak, 400, 3000) * env(len(tt), .05, .3), peak=0.6)
tt = t(0.9)
f = 210 + 90 * np.exp(-tt * 6) * np.sin(2 * np.pi * 14 * tt)
boing = np.sin(2 * np.pi * np.cumsum(f) / SR) + .5 * np.sin(2 * np.pi * np.cumsum(f * 2.01) / SR)
save('spring_boing', boing * np.exp(-tt * 4) * env(len(tt), .003, .2))

print('wrote', len(list(OUT.glob('*.ogg'))), 'sounds,', sum(p.stat().st_size for p in OUT.glob('*.ogg')) // 1024, 'KB')
