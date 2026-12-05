#!/usr/bin/env python3
"""
Deterministic 22050 Hz 16-bit mono PCM WAV synthesizer for Sky Talon 1945.
- 24 SFX in app/src/main/assets/sfx/ peak-normalized to -0.7 dB.
- 1 seamless loop (prop_engine_loop.wav) peak-normalized to -4.5 dB.
- 4 BGM tracks in app/src/main/assets/music/ peak-normalized to -6.0 dB.
"""

from __future__ import annotations

import os
import wave
import numpy as np
from scipy import signal

SR = 22050
SFX_PEAK = 10.0 ** (-0.7 / 20.0)   # ~0.9226 (-0.7 dB)
LOOP_PEAK = 10.0 ** (-4.5 / 20.0)  # ~0.5957 (-4.5 dB)
BGM_PEAK = 10.0 ** (-6.0 / 20.0)   # ~0.5012 (-6.0 dB)

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SFX_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "sfx")
MUSIC_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "music")


def t_axis(dur_sec: float) -> np.ndarray:
    n = int(round(dur_sec * SR))
    return np.arange(n, dtype=np.float64) / SR


def bandpass(x: np.ndarray, lo_hz: float, hi_hz: float, order: int = 3) -> np.ndarray:
    nyq = 0.5 * SR
    lo = max(20.0, min(lo_hz, nyq - 150.0)) / nyq
    hi = max(lo + 0.005, min(hi_hz, nyq - 50.0) / nyq)
    sos = signal.butter(order, [lo, hi], btype="bandpass", output="sos")
    return signal.sosfilt(sos, x)


def lowpass(x: np.ndarray, cutoff_hz: float, order: int = 3) -> np.ndarray:
    nyq = 0.5 * SR
    c = max(20.0, min(cutoff_hz, nyq - 50.0)) / nyq
    sos = signal.butter(order, c, btype="lowpass", output="sos")
    return signal.sosfilt(sos, x)


def sine_sweep(f_start: float, f_end: float, dur_sec: float, exp_curve: bool = True) -> np.ndarray:
    t = t_axis(dur_sec)
    u = t / max(dur_sec, 1e-6)
    freq = f_start * ((f_end / f_start) ** u) if exp_curve else (f_start + (f_end - f_start) * u)
    phase = 2.0 * np.pi * np.cumsum(freq) / SR
    return np.sin(phase)


def pulse_wave(freq: float, dur_sec: float, duty: float = 0.25) -> np.ndarray:
    t = t_axis(dur_sec)
    phase = (t * freq) % 1.0
    return np.where(phase < duty, 1.0, -1.0)


def pulse_sweep(
    f_start: float,
    f_end: float,
    dur_sec: float,
    duty: float = 0.25,
    steps: int = 0,
    exp_curve: bool = True,
) -> np.ndarray:
    t = t_axis(dur_sec)
    u = t / max(dur_sec, 1e-6)
    if steps > 1:
        u = np.floor(u * steps) / float(steps - 1)
        u = np.clip(u, 0.0, 1.0)
    freq = f_start * ((f_end / f_start) ** u) if exp_curve else (f_start + (f_end - f_start) * u)
    phase = np.cumsum(freq / SR) % 1.0
    return np.where(phase < duty, 1.0, -1.0)


def saw_wave(freq: float, dur_sec: float) -> np.ndarray:
    t = t_axis(dur_sec)
    phase = (t * freq) % 1.0
    return 2.0 * phase - 1.0


def triangle_wave(freq: float, dur_sec: float) -> np.ndarray:
    t = t_axis(dur_sec)
    return 2.0 * np.abs(2.0 * ((t * freq) % 1.0) - 1.0) - 1.0


def chip_noise(dur_sec: float, step_div: int = 8, rng: np.random.Generator | None = None) -> np.ndarray:
    n = int(round(dur_sec * SR))
    if n <= 0:
        return np.zeros(0, dtype=np.float64)
    if rng is None:
        rng = np.random.default_rng(1945)
    div = max(1, int(step_div))
    m = (n + div - 1) // div
    raw = np.where(rng.random(m) >= 0.5, 1.0, -1.0)
    return np.repeat(raw, div)[:n]


def adsr_env(
    n: int,
    attack_s: float = 0.003,
    decay_s: float = 0.04,
    sustain: float = 0.5,
    release_s: float = 0.025,
) -> np.ndarray:
    env = np.ones(n, dtype=np.float64) * sustain
    a_n = min(n, max(1, int(round(attack_s * SR))))
    d_n = min(max(0, n - a_n), int(round(decay_s * SR)))
    r_n = min(n, max(1, int(round(release_s * SR))))
    env[:a_n] = np.linspace(0.0, 1.0, a_n)
    if d_n > 0:
        env[a_n : a_n + d_n] = np.linspace(1.0, sustain, d_n)
    env[-r_n:] *= np.linspace(1.0, 0.0, r_n)
    return env


def place(buf: np.ndarray, src: np.ndarray, start_sec: float, gain: float = 1.0) -> None:
    idx = int(round(start_sec * SR))
    if idx >= len(buf) or idx + len(src) <= 0:
        return
    src_start = max(0, -idx)
    dst_start = max(0, idx)
    count = min(len(src) - src_start, len(buf) - dst_start)
    if count > 0:
        buf[dst_start : dst_start + count] += gain * src[src_start : src_start + count]


def write_wav(path: str, samples: np.ndarray, target_peak: float, seamless_loop: bool = False) -> None:
    x = samples.astype(np.float64)
    x -= np.mean(x)
    if not seamless_loop:
        fade = min(48, len(x) // 4)
        if fade > 1:
            x[:fade] *= np.linspace(0.0, 1.0, fade)
            x[-fade:] *= np.linspace(1.0, 0.0, fade)
    peak = float(np.max(np.abs(x)))
    if peak > 1e-9:
        x = x * (target_peak / peak)
    pcm = np.clip(np.round(x * 32767.0), -32768, 32767).astype(np.int16)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        wf.writeframes(pcm.tobytes())


def make_sfx(rng: np.random.Generator) -> dict[str, np.ndarray]:
    out: dict[str, np.ndarray] = {}

    # 1. gun_vulcan - punchy 16-bit rotary twin-cannon bark
    t = t_axis(0.085)
    nz = bandpass(chip_noise(0.085, 5, rng), 700.0, 4800.0) * np.exp(-t / 0.022)
    thump = lowpass(pulse_sweep(580.0, 160.0, 0.085, 0.3), 3000.0) * np.exp(-t / 0.026)
    out["gun_vulcan"] = 0.65 * thump + 0.45 * nz

    # 2. gun_plasma - bright high-tech cyan plasma burst
    t = t_axis(0.14)
    out["gun_plasma"] = (0.65 * lowpass(saw_wave(340.0, 0.14), 2600.0) + 0.55 * sine_sweep(1240.0, 220.0, 0.14)) * np.exp(-t / 0.048)

    # 3. gun_rail_laser - crackling piercing rail beam snap
    t = t_axis(0.18)
    out["gun_rail_laser"] = lowpass(pulse_sweep(2200.0, 380.0, 0.18, 0.2), 6200.0) * np.exp(-t / 0.052)

    # 4. missile_launch - crisp pressurized whoosh + chirp
    t = t_axis(0.22)
    whoosh = bandpass(chip_noise(0.22, 4, rng), 800.0, 5200.0) * adsr_env(len(t), 0.01, 0.05, 0.6, 0.06)
    chirp = sine_sweep(520.0, 1180.0, 0.16) * np.exp(-t_axis(0.16) / 0.06)
    buf = np.zeros_like(t)
    place(buf, whoosh, 0.0, 0.85)
    place(buf, chirp, 0.0, 0.45)
    out["missile_launch"] = buf

    # 5. rocket_fire - deep low-end rocket ignition
    t = t_axis(0.24)
    out["rocket_fire"] = (0.7 * bandpass(chip_noise(0.24, 9, rng), 220.0, 2400.0) + 0.6 * sine_sweep(340.0, 95.0, 0.24)) * np.exp(-t / 0.078)

    # 6. charge_ready - rising twin-chime indicator
    buf = np.zeros(int(0.30 * SR), dtype=np.float64)
    for idx, hz in enumerate([783.99, 1174.66, 1567.98]):
        w = lowpass(pulse_wave(hz, 0.10, 0.25), 5800.0) * adsr_env(int(round(0.10 * SR)), 0.003, 0.02, 0.7, 0.03)
        place(buf, w, idx * 0.075, 0.85)
    out["charge_ready"] = buf

    # 7. charge_fire - massive Strikers-style Super Shot roar
    t = t_axis(0.46)
    beam = 0.6 * lowpass(saw_wave(195.0, 0.46), 3400.0) + 0.5 * sine_sweep(1480.0, 260.0, 0.46)
    crackle = bandpass(chip_noise(0.46, 5, rng), 900.0, 5400.0) * 0.45
    out["charge_fire"] = (beam + crackle) * adsr_env(len(t), 0.01, 0.08, 0.75, 0.12)

    # 8. loop_roll - aerodynamic barrel-roll doppler whoosh
    t = t_axis(0.45)
    mod = 420.0 + 340.0 * np.sin(np.pi * t / 0.45)
    ph = np.cumsum(mod / SR)
    air = bandpass(chip_noise(0.45, 5, rng), 450.0, 3800.0) * (0.4 + 0.6 * np.sin(np.pi * t / 0.45))
    out["loop_roll"] = (0.5 * np.sin(2.0 * np.pi * ph) + 0.6 * air) * adsr_env(len(t), 0.02, 0.08, 0.7, 0.09)

    # 9. megabomb_boom - earth-shaking dual-layer detonation
    t = t_axis(0.88)
    buf = np.zeros_like(t)
    for idx, off in enumerate([0.0, 0.12, 0.28]):
        dur = 0.45
        seg = bandpass(chip_noise(dur, 10, rng), 140.0, 2800.0) * np.exp(-t_axis(dur) / 0.16)
        sub = lowpass(sine_sweep(170.0, 32.0, dur), 700.0) * np.exp(-t_axis(dur) / 0.18)
        place(buf, seg + 0.9 * sub, off, 0.85)
    out["megabomb_boom"] = buf

    # 10. shield_absorb - crisp sci-fi deflection ring
    t = t_axis(0.22)
    out["shield_absorb"] = (0.65 * sine_sweep(1320.0, 560.0, 0.22) + 0.35 * pulse_wave(880.0, 0.22, 0.2)) * np.exp(-t / 0.065)

    # 11. shield_break - shattering crystal-glass + power down
    t = t_axis(0.32)
    shatter = bandpass(chip_noise(0.32, 3, rng), 1600.0, 7200.0) * np.exp(-t / 0.085)
    drop = lowpass(pulse_sweep(980.0, 140.0, 0.32, 0.3), 3800.0) * np.exp(-t / 0.10)
    out["shield_break"] = 0.7 * shatter + 0.6 * drop

    # 12. hull_hit - heavy metallic thud
    t = t_axis(0.20)
    out["hull_hit"] = (0.75 * lowpass(sine_sweep(240.0, 55.0, 0.20), 900.0) + 0.5 * bandpass(chip_noise(0.20, 9, rng), 250.0, 2200.0)) * np.exp(-t / 0.06)

    # 13. armor_low_warn - urgent double cockpit klaxon
    buf = np.zeros(int(0.36 * SR), dtype=np.float64)
    for off in (0.0, 0.17):
        w = lowpass(pulse_wave(920.0, 0.11, 0.45), 4200.0) * adsr_env(int(round(0.11 * SR)), 0.004, 0.02, 0.8, 0.02)
        place(buf, w, off, 0.9)
    out["armor_low_warn"] = buf

    # 14. enemy_hit_metal - crisp metallic clink
    t = t_axis(0.08)
    out["enemy_hit_metal"] = (0.55 * pulse_wave(1420.0, 0.08, 0.25) + 0.55 * bandpass(chip_noise(0.08, 5, rng), 900.0, 4600.0)) * np.exp(-t / 0.024)

    # 15. explosion_small - snappy aerial fighter pop
    t = t_axis(0.24)
    out["explosion_small"] = (0.8 * bandpass(chip_noise(0.24, 8, rng), 300.0, 3400.0) + 0.65 * sine_sweep(220.0, 48.0, 0.24)) * np.exp(-t / 0.068)

    # 16. explosion_ground - deep bunker/ship demolition blast
    t = t_axis(0.42)
    out["explosion_ground"] = (0.85 * bandpass(chip_noise(0.42, 11, rng), 150.0, 2200.0) + 0.85 * lowpass(sine_sweep(150.0, 34.0, 0.42), 750.0)) * np.exp(-t / 0.125)

    # 17. explosion_boss_stage - multi-stage boss destruction cascade
    t = t_axis(1.05)
    buf = np.zeros_like(t)
    for idx, off in enumerate([0.0, 0.16, 0.34, 0.54]):
        dur = 0.38 if idx < 3 else 0.48
        seg = bandpass(chip_noise(dur, 10, rng), 160.0, 3000.0) * np.exp(-t_axis(dur) / 0.12)
        sub = lowpass(sine_sweep(150.0, 30.0, dur), 700.0) * np.exp(-t_axis(dur) / 0.14)
        place(buf, seg + 0.85 * sub, off, 0.78 + idx * 0.06)
    out["explosion_boss_stage"] = buf

    # 18. boss_transform_siren - dramatic ascending/descending mechanical transformation alert
    t = t_axis(0.92)
    sweep1 = sine_sweep(320.0, 960.0, 0.46)
    sweep2 = sine_sweep(960.0, 440.0, 0.46)
    siren = np.concatenate([sweep1, sweep2])[: len(t)]
    clank = bandpass(chip_noise(0.92, 7, rng), 400.0, 3200.0) * 0.35
    out["boss_transform_siren"] = (0.75 * siren + clank) * adsr_env(len(t), 0.02, 0.08, 0.8, 0.12)

    # 19. pow_pickup - classic joyful 1942 ascending arpeggio
    buf = np.zeros(int(0.42 * SR), dtype=np.float64)
    for idx, hz in enumerate([523.25, 659.25, 783.99, 1046.50]):
        dr = 0.09 if idx < 3 else 0.14
        w = lowpass(pulse_wave(hz, dr, 0.25), 5600.0) * adsr_env(int(round(dr * SR)), 0.003, 0.02, 0.75, 0.03)
        place(buf, w, idx * 0.08, 0.88)
    out["pow_pickup"] = buf

    # 20. gold_glint_max - sparkling 2,000-pt peak glint fanfare
    buf = np.zeros(int(0.38 * SR), dtype=np.float64)
    for idx, hz in enumerate([1046.50, 1318.51, 1567.98, 2093.00]):
        dr = 0.08 if idx < 3 else 0.15
        w = (0.7 * triangle_wave(hz, dr) + 0.3 * pulse_wave(hz, dr, 0.2)) * adsr_env(int(round(dr * SR)), 0.002, 0.02, 0.7, 0.03)
        place(buf, lowpass(w, 6800.0), idx * 0.065, 0.88)
    out["gold_glint_max"] = buf

    # 21. gold_pickup - standard 500-pt coin chime
    buf = np.zeros(int(0.22 * SR), dtype=np.float64)
    for idx, hz in enumerate([987.77, 1318.51]):
        dr = 0.09
        w = lowpass(pulse_wave(hz, dr, 0.25), 5400.0) * adsr_env(int(round(dr * SR)), 0.002, 0.02, 0.7, 0.025)
        place(buf, w, idx * 0.065, 0.88)
    out["gold_pickup"] = buf

    # 22. shop_buy - crisp mechanical cash register + confirm tone
    buf = np.zeros(int(0.26 * SR), dtype=np.float64)
    for idx, hz in enumerate([659.25, 987.77, 1318.51]):
        dr = 0.075
        w = lowpass(triangle_wave(hz, dr), 5800.0) * adsr_env(int(round(dr * SR)), 0.002, 0.02, 0.7, 0.02)
        place(buf, w, idx * 0.065, 0.88)
    out["shop_buy"] = buf

    # 23. carrier_launch - heroic prop spool-up + catapult launch surge
    t = t_axis(0.85)
    spool = lowpass(saw_wave(110.0, 0.85) * 0.4 + sine_sweep(130.0, 420.0, 0.85), 2400.0)
    wind = bandpass(chip_noise(0.85, 6, rng), 350.0, 3200.0) * 0.45
    out["carrier_launch"] = (spool + wind) * adsr_env(len(t), 0.05, 0.12, 0.75, 0.18)

    # 24. ui_click - crisp tactile arcade menu click
    t = t_axis(0.045)
    out["ui_click"] = lowpass(pulse_wave(1240.0, 0.045, 0.25), 5200.0) * np.exp(-t / 0.012)

    return out


def make_prop_loop() -> np.ndarray:
    # Exact 0.80 s loop with integer cycles of 55 Hz, 110 Hz, 165 Hz for clickless looping
    dur = 0.80
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    hum = (
        0.55 * np.sin(2.0 * np.pi * 55.0 * t)
        + 0.30 * np.sin(2.0 * np.pi * 110.0 * t)
        + 0.15 * np.sin(2.0 * np.pi * 165.0 * t)
    )
    # Soft blade-beat amplitude modulation at 25 Hz (integer 20 cycles per 0.80 s)
    blade = 0.82 + 0.18 * np.sin(2.0 * np.pi * 25.0 * t)
    return lowpass(hum * blade, 420.0)


def note_freq(midi: int) -> float:
    return 440.0 * (2.0 ** ((midi - 69) / 12.0))


def synth_bgm_track(
    bpm: float,
    bars: int,
    lead_pattern: list[int | None],
    bass_pattern: list[int | None],
    arp_chords: list[tuple[int, int, int]],
    lead_duty: float = 0.25,
    rng_seed: int = 1945,
) -> np.ndarray:
    rng = np.random.default_rng(rng_seed)
    steps_per_bar = 16
    total_steps = bars * steps_per_bar
    step_dur = 60.0 / bpm / 4.0
    total_dur = total_steps * step_dur
    buf = np.zeros(int(round(total_dur * SR)), dtype=np.float64)

    for step in range(total_steps):
        st = step * step_dur
        # Lead melody
        m_lead = lead_pattern[step % len(lead_pattern)]
        if m_lead is not None:
            dr = step_dur * 0.88
            n_len = int(round(dr * SR))
            hz = note_freq(m_lead)
            w = 0.72 * pulse_wave(hz, dr, lead_duty) + 0.28 * triangle_wave(hz * 2.0, dr)
            w = lowpass(w, 4600.0) * adsr_env(n_len, 0.004, 0.04, 0.58, 0.03)
            place(buf, w, st, 0.42)

        # Driving bass
        m_bass = bass_pattern[step % len(bass_pattern)]
        if m_bass is not None:
            dr = step_dur * 0.84
            n_len = int(round(dr * SR))
            hz = note_freq(m_bass)
            w = 0.65 * saw_wave(hz, dr) + 0.35 * pulse_wave(hz, dr, 0.5)
            w = lowpass(w, 1100.0) * adsr_env(n_len, 0.003, 0.03, 0.65, 0.02)
            place(buf, w, st, 0.46)

        # Amiga-style fast chord arpeggio
        chord = arp_chords[(step // 16) % len(arp_chords)]
        arp_note = chord[step % 3]
        arp_dur = step_dur * 0.75
        arp_len = int(round(arp_dur * SR))
        w_arp = lowpass(triangle_wave(note_freq(arp_note), arp_dur), 3200.0) * adsr_env(arp_len, 0.002, 0.02, 0.45, 0.02)
        place(buf, w_arp, st, 0.22)

        # Chiptune kick & snare drums
        beat_pos = step % 16
        if beat_pos in (0, 6, 8, 14):
            kd = 0.09
            kick = lowpass(sine_sweep(135.0, 42.0, kd), 600.0) * np.exp(-t_axis(kd) / 0.035)
            place(buf, kick, st, 0.55)
        if beat_pos in (4, 12):
            sd = 0.08
            snare = bandpass(chip_noise(sd, 5, rng), 900.0, 4800.0) * np.exp(-t_axis(sd) / 0.028)
            place(buf, snare, st, 0.34)
        if step % 2 == 1:
            hd = 0.03
            hat = bandpass(chip_noise(hd, 3, rng), 3200.0, 7600.0) * np.exp(-t_axis(hd) / 0.01)
            place(buf, hat, st, 0.14)

    return buf


def make_music() -> dict[str, np.ndarray]:
    tracks: dict[str, np.ndarray] = {}

    # 1. title_hangar_theme - Amiga MOD-inspired heroic brass/bass briefing groove (122 BPM, 8 bars)
    tracks["title_hangar_theme"] = synth_bgm_track(
        bpm=122.0,
        bars=8,
        lead_pattern=[
            64, None, 67, None, 71, None, 69, 67, 64, None, 62, None, 64, None, None, None,
            67, None, 71, None, 74, None, 72, 71, 69, None, 67, None, 64, None, None, None,
        ],
        bass_pattern=[
            40, 40, 52, 40, 40, 40, 52, 40, 38, 38, 50, 38, 40, 40, 52, 40,
            43, 43, 55, 43, 43, 43, 55, 43, 45, 45, 57, 45, 43, 43, 40, 38,
        ],
        arp_chords=[(52, 55, 59), (50, 54, 57), (55, 59, 62), (57, 60, 64)],
        lead_duty=0.32,
        rng_seed=1988,
    )

    # 2. sector_rock_theme - Raptor-inspired driving 16-bit synth-rock sortie anthem (144 BPM, 8 bars)
    tracks["sector_rock_theme"] = synth_bgm_track(
        bpm=144.0,
        bars=8,
        lead_pattern=[
            69, None, 72, 74, 76, None, 74, 72, 69, None, 67, None, 69, None, 72, None,
            74, None, 76, 79, 77, None, 76, 74, 72, None, 71, 69, 67, None, 64, None,
        ],
        bass_pattern=[
            45, 45, 45, 45, 45, 45, 48, 45, 43, 43, 43, 43, 45, 45, 48, 45,
            41, 41, 41, 41, 43, 43, 43, 43, 40, 40, 40, 40, 43, 43, 45, 40,
        ],
        arp_chords=[(57, 60, 64), (55, 59, 62), (53, 57, 60), (52, 55, 59)],
        lead_duty=0.22,
        rng_seed=1994,
    )

    # 3. arcade_sky_theme - 1942/1945 high-tempo aerial march (152 BPM, 8 bars)
    tracks["arcade_sky_theme"] = synth_bgm_track(
        bpm=152.0,
        bars=8,
        lead_pattern=[
            72, 74, 76, None, 79, None, 76, 74, 72, None, 74, 72, 69, None, 67, None,
            72, 74, 76, 79, 81, None, 79, 76, 74, None, 76, 74, 72, None, None, None,
        ],
        bass_pattern=[
            48, 55, 48, 55, 48, 55, 48, 55, 45, 52, 45, 52, 43, 50, 43, 50,
            48, 55, 48, 55, 41, 48, 41, 48, 43, 50, 43, 50, 48, 43, 45, 47,
        ],
        arp_chords=[(60, 64, 67), (57, 60, 64), (53, 57, 60), (55, 59, 62)],
        lead_duty=0.25,
        rng_seed=1942,
    )

    # 4. boss_transform_theme - Pounding metallic boss & transformation theme (160 BPM, 8 bars)
    tracks["boss_transform_theme"] = synth_bgm_track(
        bpm=160.0,
        bars=8,
        lead_pattern=[
            64, 65, 64, None, 67, 64, 70, 69, 64, 65, 64, None, 71, 70, 69, 67,
            69, 70, 69, None, 72, 71, 70, 69, 67, 69, 67, 65, 64, None, 62, None,
        ],
        bass_pattern=[
            40, 40, 41, 40, 40, 40, 43, 40, 40, 40, 41, 40, 46, 45, 43, 41,
            45, 45, 46, 45, 48, 46, 45, 43, 43, 43, 41, 40, 40, 38, 40, 43,
        ],
        arp_chords=[(52, 55, 58), (52, 56, 59), (57, 60, 63), (55, 58, 62)],
        lead_duty=0.18,
        rng_seed=1995,
    )

    return tracks


def main() -> None:
    rng = np.random.default_rng(1945)
    sfx_map = make_sfx(rng)
    for name, samples in sfx_map.items():
        write_wav(os.path.join(SFX_DIR, f"{name}.wav"), samples, SFX_PEAK)
        print(f"Wrote sfx/{name}.wav ({len(samples)} samples)")

    prop_loop = make_prop_loop()
    write_wav(os.path.join(SFX_DIR, "prop_engine_loop.wav"), prop_loop, LOOP_PEAK, seamless_loop=True)
    print(f"Wrote sfx/prop_engine_loop.wav ({len(prop_loop)} samples)")

    music_map = make_music()
    for name, samples in music_map.items():
        write_wav(os.path.join(MUSIC_DIR, f"{name}.wav"), samples, BGM_PEAK, seamless_loop=True)
        print(f"Wrote music/{name}.wav ({len(samples)} samples)")


if __name__ == "__main__":
    main()
