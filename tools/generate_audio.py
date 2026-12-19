#!/usr/bin/env python3
"""Regenerate HADROBYTE's original sound effects (Python 3 standard library).

No downloaded samples or third-party music are used. The generator and its
resulting PCM WAV files are distributed under this project's MIT license.
"""
import argparse
import math
import random
import struct
import wave
from pathlib import Path

RATE = 44100


def note(frequency, seconds, gain=0.55, end_frequency=None, noise=0.0):
    frames = round(seconds * RATE)
    phase = 0.0
    rng = random.Random(1100 + round(frequency))
    values = []
    for i in range(frames):
        t = i / RATE
        progress = i / max(1, frames - 1)
        pitch = frequency if end_frequency is None else frequency * (end_frequency / frequency) ** progress
        phase += 2 * math.pi * pitch / RATE
        # A few harmonics retain a chip-like timbre without hard digital edges.
        square = sum(math.sin(phase * h) / h for h in (1, 3, 5)) / 1.53
        triangle = sum((1 if j % 2 == 0 else -1) * math.sin(phase * h) / (h * h)
                       for j, h in enumerate((1, 3, 5))) / 1.15
        attack = min(1.0, t / .004)
        release = min(1.0, (seconds - t) / min(.04, seconds * .35))
        envelope = attack * max(0.0, release) * (.78 + .22 * (1 - progress))
        sample = (.5 * square + .5 * triangle + noise * rng.uniform(-1, 1)) * gain * envelope
        values.append(sample)
    return values


def melody(notes, gap=.012):
    result = []
    for frequency, duration in notes:
        result.extend(note(frequency, duration))
        result.extend([0.0] * round(gap * RATE))
    return result


def write(path, samples):
    # Leave headroom for several effects; each note already has a soft envelope.
    peak = max(abs(sample) for sample in samples) or 1.0
    multiplier = min(1.0, .62 / peak)
    data = b''.join(struct.pack('<h', round(max(-1, min(1, sample * multiplier)) * 32767))
                    for sample in samples)
    with wave.open(str(path), 'wb') as output:
        output.setnchannels(1)
        output.setsampwidth(2)
        output.setframerate(RATE)
        output.writeframes(data)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output-dir', type=Path,
                        default=Path(__file__).resolve().parents[1] / 'app/src/main/res/raw')
    args = parser.parse_args()
    args.output_dir.mkdir(parents=True, exist_ok=True)
    effects = {
        'start': melody([(587.33, .065), (880.0, .065), (1174.66, .12)]),
        'eat': note(880, .10, end_frequency=1760),
        'bonus': melody([(880, .055), (1318.51, .055), (1760, .13)], gap=.006),
        'pause': melody([(659.25, .055), (440, .085)], gap=.008),
        'game_over': note(293.66, .34, end_frequency=73.42, noise=.075),
        'win': melody([(587.33, .075), (739.99, .075), (880, .075), (1174.66, .21)]),
        'record': melody([(783.99, .07), (987.77, .07), (1567.98, .16)], gap=.014),
        'countdown': note(587.33, .045, gain=.42),
        'medal_bronze': melody([(523.25, .055), (783.99, .115)]),
        'medal_silver': melody([(523.25, .055), (659.25, .055), (1046.50, .135)]),
        'medal_gold': melody([(523.25, .055), (783.99, .055), (987.77, .065), (1318.51, .155)]),
        'medal_legend': melody([(523.25, .055), (659.25, .055), (783.99, .065), (1046.50, .07), (1567.98, .18)]),
        'turn': note(1200, .028, gain=.34, end_frequency=760),
    }
    for name, samples in effects.items():
        path = args.output_dir / ('hadrobyte_' + name + '.wav')
        write(path, samples)
        print(f'{path.name}: {len(samples) / RATE:.3f}s, {path.stat().st_size} bytes')


if __name__ == '__main__':
    main()
