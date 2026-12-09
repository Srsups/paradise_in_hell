"""Rebuild original PCM clips/loops; --pilot updates only the E1 impact sample."""
from pathlib import Path
import argparse
import hashlib
import math
import random
import struct
import wave

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / "core" / "assets" / "audio"
DEST.relative_to(ROOT)
RATE = 22050
TAU = math.tau
DURATIONS = {
    "attack_bow": .22, "attack_sword": .25, "attack_pistol": .14, "attack_fists": .18,
    "attack_wand": .32, "attack_curse": .40, "attack_soul": .35, "attack_shield": .28,
    "hit": .18, "block": .28, "immune": .25, "retaliation": .35, "dash": .25,
    "xp": .22, "player_hurt": .35, "boss_warning": .65, "archer_warning": .30,
    "red_lock": .55, "level_up": .70, "chest": .50, "passage": .80,
    "resurrection": 1.2, "death": 1.4, "victory": 1.8,
}
PILOT_EFFECTS = (
    "attack_bow", "attack_sword", "attack_pistol", "hit", "block", "dash", "player_hurt",
)


def pilot_effect(name, duration):
    """Original layered transients: no recordings, samples or third-party packages.

    The weapon launches deliberately leave room for a separate collision sound.
    Fixed seeds and sample-clock envelopes make the pilot reproducible at any FPS.
    """
    rng = random.Random(4109 + sum((i + 1) * ord(ch) for i, ch in enumerate(name)))
    count = round(duration * RATE)
    noise = [rng.uniform(-1, 1) for _ in range(count)]

    def lowpass(cutoff):
        alpha = 1 - math.exp(-TAU * cutoff / RATE)
        state = 0.0
        result = []
        for sample in noise:
            state += alpha * (sample - state)
            result.append(state)
        return result

    low = lowpass(650)
    medium = lowpass(2300)
    air = lowpass(5100)
    string = []
    if name == "attack_bow":
        # A damped plucked string, not a downward electronic whistle.
        delay = round(RATE / 178)
        ring = [rng.uniform(-1, 1) for _ in range(delay)]
        for index in range(count):
            slot = index % delay
            value = ring[slot]
            ring[slot] = .985 * .5 * (value + ring[(slot + 1) % delay])
            string.append(value)

    data = []
    for index in range(count):
        t = index / RATE
        body = low[index]
        brush = medium[index] - low[index]
        grit = air[index] - medium[index]
        if name == "attack_bow":
            value = .64 * string[index] * math.exp(-t * 15)
            value += .35 * brush * math.exp(-t * 83)
            value += .28 * grit * math.exp(-((t - .014) / .012) ** 2)
        elif name == "attack_sword":
            # Air crossing the blade plus a short edge resonance, without a hit.
            sweep = math.exp(-((t - .042) / .028) ** 2)
            value = sweep * (.85 * brush + .28 * grit + .18 * body)
            value += .035 * (tone(821, t) + .5 * tone(1379, t)) * math.exp(-t * 53)
        elif name == "attack_pistol":
            # Fast filtered crack, low recoil body and an unobtrusive dry tail.
            value = .40 * (brush + .65 * grit) * math.exp(-t * 190)
            value += .35 * (tone(112, t) + .4 * tone(71, t)) * math.exp(-t * 45)
            value += .30 * body * math.exp(-t * 37)
        elif name == "hit":
            value = .22 * brush * math.exp(-t * 135)
            value += .30 * body * math.exp(-t * 47)
            value += .32 * (tone(127, t) + .45 * tone(193, t)) * math.exp(-t * 36)
        elif name == "block":
            # Inharmonic metal modes distinguish a shield from a flesh impact.
            value = .20 * (brush + grit) * math.exp(-t * 151)
            value += (.20 * tone(677, t) * math.exp(-t * 27)
                      + .145 * tone(1171, t) * math.exp(-t * 35)
                      + .080 * tone(1811, t) * math.exp(-t * 50))
        elif name == "dash":
            sweep = math.exp(-((t - .049) / .032) ** 2)
            value = sweep * (.7 * brush + .23 * grit + .16 * body)
            value += .12 * body * math.exp(-t * 24)
        elif name == "player_hurt":
            # A heavier contact, rather than a human scream or alarm-like chord.
            value = .22 * brush * math.exp(-t * 107)
            value += .35 * body * math.exp(-t * 28)
            value += .30 * (tone(91, t) + .45 * tone(153, t)) * math.exp(-t * 22)
            after = max(0.0, t - .025)
            if t >= .025:
                value += .095 * tone(67, after) * math.exp(-after * 30)
        else:
            raise ValueError(f"Not an E1 pilot cue: {name}")
        data.append(math.tanh(value * 1.2))

    # Remove DC and taper both ends, including the final sample, to avoid clicks.
    dc = sum(data) / len(data)
    data = [(sample - dc) * min(1, i / (RATE * .0007),
                              (count - 1 - i) / (RATE * .006))
            for i, sample in enumerate(data)]
    ceiling = {"attack_bow": .54, "attack_sword": .48, "attack_pistol": .58,
               "hit": .50, "block": .52, "dash": .35, "player_hurt": .56}[name]
    gain = ceiling / max(.001, max(abs(sample) for sample in data))
    return [sample * gain for sample in data]

def tone(freq, t):
    return math.sin(TAU * freq * t)

def note(freq, t, duration):
    if t < 0 or t >= duration:
        return 0.0
    envelope = min(1.0, t / .006) * (1 - t / duration) ** 1.8
    return envelope * (tone(freq, t) + .22 * tone(freq * 2, t) + .08 * tone(freq * 3, t))

def sequence(t, frequencies, total):
    spacing = total / (len(frequencies) + .5)
    return sum(note(freq, t - i * spacing, spacing * 1.45) for i, freq in enumerate(frequencies))

def effect(name, duration):
    if name in PILOT_EFFECTS:
        return pilot_effect(name, duration)
    rng = random.Random(701 + sum((i + 1) * ord(ch) for i, ch in enumerate(name)))
    data = []
    smooth = 0.0
    for index in range(round(duration * RATE)):
        t = index / RATE
        q = t / duration
        noise = rng.uniform(-1, 1)
        smooth = .8 * smooth + .2 * noise
        hiss = noise - smooth
        env = min(1, t / .005) * (1 - q) ** 2
        if name == "attack_bow":
            value = env * (hiss * .55 + tone(1700 - 900 * q, t) * .3)
        elif name == "attack_sword":
            value = env * (.7 * smooth + .35 * tone(700 - 500 * q, t)) + .18 * note(1600, t - .04, duration - .04)
        elif name == "attack_pistol":
            value = env * (.6 * hiss + .35 * tone(160 - 80 * q, t))
        elif name == "attack_fists":
            value = env * (.3 * smooth + tone(140 - 75 * q, t))
        elif name == "attack_wand":
            value = sequence(t, [587, 880, 1174], duration) * .5 + env * hiss * .12
        elif name == "attack_curse":
            value = env * (.5 * tone(420 - 180 * q, t) + .35 * tone(210 - 90 * q, t) + smooth * .2)
        elif name == "attack_soul":
            value = sequence(t, [294, 440, 659], duration) * .5 + env * smooth * .15
        elif name in ("attack_shield", "block"):
            value = env * (.45 * tone(740, t) + .3 * tone(1187, t) + .3 * hiss)
        elif name == "hit":
            value = env * (.4 * tone(200 - 80 * q, t) + hiss * .45)
        elif name == "dash":
            value = env * (hiss * .55 + .3 * tone(350 + 650 * q, t))
        elif name == "player_hurt":
            value = env * (.55 * tone(160 - 75 * q, t) + .35 * tone(227 - 100 * q, t) + .25 * smooth)
        elif name == "red_lock":
            value = sequence(t, [392, 294, 196], duration) * .5
        elif name == "boss_warning":
            value = sequence(t, [294, 392, 294], duration) * .5
        elif name == "archer_warning":
            value = sequence(t, [659, 440], duration) * .5
        else:
            frequencies = {
                "immune": [988, 1174], "retaliation": [392, 784, 1174], "xp": [1174, 1568],
                "level_up": [587, 740, 880, 1174], "chest": [440, 659, 880],
                "passage": [294, 440, 587], "resurrection": [294, 392, 440, 587, 880],
                "death": [294, 262, 220, 147], "victory": [294, 370, 440, 587, 740],
            }[name]
            value = sequence(t, frequencies, duration) * .55
        data.append(value)
    return data

def loop(combat):
    beat = .5 if combat else .75
    total = 32 * beat
    data = [0.0] * round(total * RATE)
    # D minor -> B-flat -> F -> C; deliberately simple provisional instrumental loop.
    chords = [(146.83, 174.61, 220.0), (116.54, 146.83, 174.61),
              (174.61, 220.0, 261.63), (130.81, 164.81, 196.0)]
    melody = [587.33, 440, 349.23, 440, 466.16, 349.23, 293.66, 349.23,
              523.25, 440, 349.23, 440, 392, 329.63, 261.63, 329.63]
    rng = random.Random(910 if combat else 911)
    for index in range(len(data)):
        t = index / RATE
        step = int(t / beat)
        chord = chords[step // 8]
        local = t - step * beat
        value = .10 * note(chord[step % 3], local, beat * .94)
        value += .08 * note(melody[(step // 2) % len(melody)], t - (step // 2) * beat * 2, beat * 1.9)
        value += .07 * note(chord[0] / 2, t - (step // 4) * beat * 4, beat * 3.8)
        if combat:
            value += .13 * note(65, local, beat * .65) if step % 2 == 0 else 0
            value += rng.uniform(-1, 1) * .05 * math.exp(-local * 65) * min(1, local / .002)
        # Zero at both boundaries, preventing a discontinuity when Music loops.
        value *= min(1, t / .02, (total - t) / .02)
        data[index] = value
    return data

def pcm16(data, ceiling):
    peak = max(abs(value) for value in data)
    gain = min(1, ceiling / max(.001, peak))
    # Write PCM16 mono, supported directly by LWJGL/OpenAL.
    payload = bytearray()
    for value in data:
        payload.extend(struct.pack("<h", round(max(-1, min(1, value * gain)) * 32767)))
    return payload


def write(name, data, ceiling):
    payload = pcm16(data, ceiling)
    with wave.open(str(DEST / (name + ".wav")), "wb") as output:
        output.setnchannels(1)
        output.setsampwidth(2)
        output.setframerate(RATE)
        output.writeframes(payload)

def verify_pilot():
    for name in PILOT_EFFECTS:
        path = DEST / (name + ".wav")
        with wave.open(str(path), "rb") as audio:
            assert (audio.getnchannels(), audio.getsampwidth(), audio.getframerate()) == (1, 2, RATE), name
            assert audio.getnframes() == round(DURATIONS[name] * RATE), name
            payload = audio.readframes(audio.getnframes())
        expected = pcm16(pilot_effect(name, DURATIONS[name]), .62)
        assert payload == expected, f"Non-reproducible pilot: {name}"
        samples = struct.unpack("<" + "h" * (len(payload) // 2), payload)
        peak = max(abs(sample) for sample in samples) / 32767
        rms = math.sqrt(sum(sample * sample for sample in samples) / len(samples)) / 32767
        assert samples[0] == samples[-1] == 0, f"Discontinuous boundaries: {name}"
        assert .01 < rms < .20 and .20 < peak < .60, f"Unusable level: {name}"
        assert abs(sum(samples) / len(samples)) < 180, f"DC offset: {name}"
        digest = hashlib.sha256(path.read_bytes()).hexdigest()
        print(f"{name}: peak={20 * math.log10(peak):.2f} dBFS, "
              f"RMS={20 * math.log10(rms):.2f} dBFS, sha256={digest}")
    print(f"AUDIO_PILOT_OK: {len(PILOT_EFFECTS)} deterministic clips; quiet boundaries and headroom")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--pilot", action="store_true", help="Rebuild only the seven E1 pilot cues")
    mode.add_argument("--verify-pilot", action="store_true", help="Read-only PCM/level/reproducibility check")
    args = parser.parse_args()
    if args.verify_pilot:
        verify_pilot()
        return
    DEST.mkdir(parents=True, exist_ok=True)
    if args.pilot:
        for name in PILOT_EFFECTS:
            write(name, pilot_effect(name, DURATIONS[name]), .62)
        verify_pilot()
        return
    for name, duration in DURATIONS.items():
        write(name, effect(name, duration), .62)
    write("refuge_loop", loop(False), .35)
    write("combat_loop", loop(True), .40)
    print(f"AUDIO_ASSETS_OK: {len(DURATIONS)} effects, 2 original loops; PCM16 mono {RATE} Hz")

if __name__ == "__main__":
    main()

