import wave, os
import numpy as np

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "app", "src", "main", "assets", "demo")
os.makedirs(OUT, exist_ok=True)
sr = 22050
rng = np.random.default_rng(11)


def hz(m):
    return 440.0 * 2 ** ((m - 69) / 12.0)


def make(name, bpm, chords, lead_kind="tri", arp_gain=0.3, bass_kind="square", drums=True, swing=0.0, melody=None, n_beats=32):
    beat = 60.0 / bpm
    total = int((n_beats * beat + 0.6) * sr)
    mix = np.zeros(total)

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
        return w * np.exp(-decay * t) * np.minimum(1.0, t / 0.004)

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
        n = n - np.concatenate(([0], n[:-1]))
        return n * np.exp(-t * 70)

    for b in range(n_beats):
        t = b * beat
        root, tri = chords[(b // 8) % len(chords)]
        if drums:
            add(t, kick(), 0.85)
            if b % 2 == 1:
                add(t, snare(), 0.45)
            add(t + beat / 2 + swing * beat, hat(), 0.3)
        add(t, tone(hz(root), beat * 0.5, bass_kind, 6, 0.35), 0.28)
        add(t + beat / 2, tone(hz(root + (12 if b % 2 else 0)), beat * 0.4, bass_kind, 8, 0.35), 0.2)
        for k in range(2):
            note = root + 24 + tri[(b * 2 + k) % 3] + (12 if (b * 2 + k) % 4 == 3 else 0)
            add(t + k * beat / 2, tone(hz(note), beat * 0.55, lead_kind, 5), arp_gain)
    if melody:
        scale, seq = melody
        for i, deg in enumerate(seq * 2):
            tt = (8 + i * 0.5) * beat if i < len(seq) else (24 + (i - len(seq)) * 0.5) * beat
            add(tt, tone(hz(60 + scale[deg % len(scale)]), beat * 0.45, "square", 5, 0.25), 0.2)

    fade = int(0.6 * sr)
    mix[-fade:] *= np.linspace(1, 0, fade)
    mix = np.tanh(mix * 1.1)
    mix = mix / np.max(np.abs(mix)) * 0.85
    pcm = (mix * 32767).astype("<i2")
    path = os.path.join(OUT, name)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(sr)
        w.writeframes(pcm.tobytes())
    print(name, os.path.getsize(path) // 1024, "KB", round(total / sr, 1), "s")


minor = [0, 3, 5, 7, 10, 12, 15, 17]
major = [0, 2, 4, 7, 9, 12, 14, 16]
mel = [0, 2, 4, 2, 5, 4, 2, 0, 3, 4, 5, 4, 2, 4, 0, 0]
# pop 124: ya existe como demo_music.wav (se mantiene)
make("music_chill.wav", 92, [(48, (0, 4, 7)), (45, (0, 3, 7)), (41, (0, 4, 7)), (43, (0, 4, 7))], lead_kind="sine", arp_gain=0.4, bass_kind="tri", drums=True, swing=0.04, melody=(major, mel))
make("music_dance.wav", 136, [(40, (0, 3, 7)), (36, (0, 4, 7)), (43, (0, 4, 7)), (38, (0, 4, 7))], lead_kind="square", arp_gain=0.2, bass_kind="square", melody=(minor, mel))
make("music_cute.wav", 108, [(48, (0, 4, 7)), (43, (0, 4, 7)), (45, (0, 3, 7)), (41, (0, 4, 7))], lead_kind="tri", arp_gain=0.35, bass_kind="tri", melody=(major, [4, 5, 4, 2, 4, 5, 7, 5, 4, 2, 0, 2, 4, 2, 0, 0]))

