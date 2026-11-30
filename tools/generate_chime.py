#!/usr/bin/env python3
"""
Draws the splash chime as a WAV, the way generate_icon.py draws the icon.

A sound committed as a binary with no source is a sound nobody can correct, so
this is the source: change a number here and run it again rather than opening
an audio editor and hoping.

    python3 tools/generate_chime.py

Writes app/src/main/res/raw/coin_chime.wav.

The sound has two parts, matching the animation it plays under:

  0 to 490ms   a metallic shimmer, seven short ticks rising in pitch, under
               the three turns of the coin;
  650ms        the strike, three partials of a struck disc with a long decay,
               as the coin lands.

Nothing is sampled and nothing is borrowed: it is synthesised from sine and
square partials, so there is no licence attached to it.
"""

import array
import math
import os
import wave

RATE = 44100
LENGTH = 1.75          # seconds; the animation hands over at 1.9s
PEAK = 0.80            # headroom, so no player clips it

SHIMMER_COUNT = 7
SHIMMER_EVERY = 0.082  # seconds between ticks
SHIMMER_BASE = 2350.0  # Hz
SHIMMER_STEP = 215.0
SHIMMER_GAIN = 0.085
SHIMMER_DECAY = 0.058  # seconds

STRIKE_AT = 0.65
# (frequency, gain, decay) — a fifth and an octave-and-a-third above the
# fundamental, which is roughly what a small disc gives when struck.
STRIKE_PARTIALS = (
    (1318.5, 0.62, 1.00),
    (1975.5, 0.34, 0.74),
    (2637.0, 0.15, 0.44),
)


def envelope(t: float, decay: float) -> float:
    """A struck envelope: near-instant attack, exponential decay."""
    if t < 0:
        return 0.0
    attack = min(1.0, t / 0.004)
    return attack * math.exp(-t / (decay / 4.0))


def render() -> array.array:
    frames = int(RATE * LENGTH)
    samples = [0.0] * frames

    for i in range(SHIMMER_COUNT):
        at = i * SHIMMER_EVERY
        freq = SHIMMER_BASE + i * SHIMMER_STEP
        start = int(at * RATE)
        for n in range(start, min(frames, start + int(0.12 * RATE))):
            t = (n - start) / RATE
            # Square-ish, for the metallic edge: fundamental plus third harmonic.
            wave_value = (
                math.sin(2 * math.pi * freq * t)
                + 0.33 * math.sin(2 * math.pi * freq * 3 * t)
            )
            samples[n] += SHIMMER_GAIN * envelope(t, SHIMMER_DECAY) * wave_value

    start = int(STRIKE_AT * RATE)
    for freq, gain, decay in STRIKE_PARTIALS:
        for n in range(start, frames):
            t = (n - start) / RATE
            samples[n] += gain * envelope(t, decay) * math.sin(2 * math.pi * freq * t)

    loudest = max(abs(s) for s in samples) or 1.0
    scale = PEAK / loudest

    # A short fade at each end, so no player clicks on the boundary.
    fade = int(0.004 * RATE)
    out = array.array("h")
    for n, sample in enumerate(samples):
        value = sample * scale
        if n < fade:
            value *= n / fade
        elif n > frames - fade:
            value *= (frames - n) / fade
        out.append(int(max(-1.0, min(1.0, value)) * 32767))
    return out


def main() -> None:
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), os.pardir)
    out_dir = os.path.join(root, "app", "src", "main", "res", "raw")
    os.makedirs(out_dir, exist_ok=True)
    path = os.path.join(out_dir, "coin_chime.wav")

    print("Generating the splash chime:")
    with wave.open(path, "w") as handle:
        handle.setnchannels(1)
        handle.setsampwidth(2)
        handle.setframerate(RATE)
        handle.writeframes(render().tobytes())
    print(f"  {os.path.relpath(path, root)}  {os.path.getsize(path) // 1024} KB")


if __name__ == "__main__":
    main()
