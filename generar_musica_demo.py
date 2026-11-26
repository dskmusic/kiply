"""Genera la musiquita de la demo (assets/demo/demo_music.wav): chiptune original a 124 BPM, sin licencias. Necesita numpy."""
import wave, os
import numpy as np

sr = 22050
bpm = 124
beat = 60.0 / bpm
n_beats = 32
total = int((n_beats * beat + 0.6) * sr)
mix = np.zeros(total, dtype=np.float64)
rng = np.random.default_rng(7)


def hz(m):
    return 440.0 * 2 ** ((m - 69) / 12.0)


def add(t0, sig, gain=1.0):
    i = int(t0 * sr)
    j = min(total, i + len(sig))
    if i < total:
        mix[i:j] += sig[: j - i] * gain


def tone(freq, dur, kind="square", decay=6.0, duty=0.5):
    t = np.arange(int(dur * sr)) / sr
    ph = (t * freq) % 1.0
    if kind == "square":
        w = np.where(ph < duty, 1.0, -1.0)
    elif kind == "tri":
        w = 4 * np.abs(ph - 0.5) - 1
    else:
        w = np.sin(2 * np.pi * ph)
    env = np.exp(-decay * t) * np.minimum(1.0, t / 0.004)
    return w * env


def kick():
    t = np.arange(int(0.25 * sr)) / sr
    f = 120 * np.exp(-t * 22) + 45
    return np.sin(2 * np.pi * np.cumsum(f) / sr) * np.exp(-t * 14)


def snare():
    t = np.arange(int(0.18 * sr)) / sr
    return (rng.uniform(-1, 1, len(t)) * 0.8 + np.sin(2 * np.pi * 190 * t) * 0.3) * np.exp(-t * 24)


def hat():
    t = np.arange(int(0.05 * sr)) / sr
    n = rng.uniform(-1, 1, len(t))
    n = n - np.concatenate(([0], n[:-1]))  # paso alto sencillo
    return n * np.exp(-t * 70)


# Acordes: Am - F - C - G, dos compases cada uno (8 pulsos por acorde... 4 pulsos por compás)
chords = [(45, (0, 3, 7)), (41, (0, 4, 7)), (48, (0, 4, 7)), (43, (0, 4, 7))]
pent = [0, 3, 5, 7, 10, 12, 15, 17]  # pentatónica menor para la melodía

for b in range(n_beats):
    t = b * beat
    root, tri = chords[(b // 8) % 4]
    # batería
    add(t, kick(), 0.9)
    if b % 2 == 1:
        add(t, snare(), 0.5)
    add(t + beat / 2, hat(), 0.35)
    # bajo (corcheas con salto de octava)
    add(t, tone(hz(root), beat * 0.45, "square", 7, 0.35), 0.28)
    add(t + beat / 2, tone(hz(root + (12 if b % 2 else 0)), beat * 0.4, "square", 8, 0.35), 0.2)
    # arpegio
    for k in range(2):
        note = root + 24 + tri[(b * 2 + k) % 3] + (12 if (b * 2 + k) % 4 == 3 else 0)
        add(t + k * beat / 2, tone(hz(note), beat * 0.5, "tri", 5), 0.3)

# melodía simple y pegadiza (compases 5 a 8 y 13 a 16 del patrón de 32 pulsos), con un contorno que se repite
mel = [0, 2, 4, 2, 5, 4, 2, 0, 3, 4, 5, 4, 2, 4, 0, 0]
for i, deg in enumerate(mel * 2):
    t = (8 + i * 0.5) * beat if i < 16 else (24 + (i - 16) * 0.5) * beat
    root, _ = chords[int(t / beat) // 8 % 4]
    add(t, tone(hz(60 + pent[deg % len(pent)] - (0 if root != 41 else 0)), beat * 0.45, "square", 5, 0.25), 0.22)

# fundido final y normalización
fade = int(0.6 * sr)
mix[-fade:] *= np.linspace(1, 0, fade)
mix = np.tanh(mix * 1.1)
mix = mix / np.max(np.abs(mix)) * 0.85
pcm = (mix * 32767).astype("<i2")

out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "app", "src", "main", "assets", "demo", "demo_music.wav")
os.makedirs(os.path.dirname(out), exist_ok=True)
with wave.open(out, "wb") as w:
    w.setnchannels(1)
    w.setsampwidth(2)
    w.setframerate(sr)
    w.writeframes(pcm.tobytes())
print(out, os.path.getsize(out) // 1024, "KB", round(total / sr, 2), "s")
