"""Builds every dinosaur sound from real recordings and writes sounds.json and the credits.

Rule: real recordings or human-made synth only, CC0, public domain or CC-BY, credited. Never AI-generated audio: read the
recording's own page before adding it here (Freesound has AI uploads, some of them only say so in the text).

    python3 -m venv venv && venv/bin/pip install numpy soundfile
    venv/bin/python tools/sounds/build_sounds.py [reel.wav]      needs ffmpeg

The optional reel is all sounds in a row, for listening.
"""
import json
import subprocess
import sys
import time
import urllib.parse
import urllib.request
from pathlib import Path

import numpy as np
import soundfile as sf

SR = 44100
# Denis found the first mix too loud. This scales the recordings themselves: lowering the play volume in code would only
# shorten how far a roar carries, because the game never plays anything louder than 1.
MASTER = 0.3
QUIETER = {'giant.step': 0.75, 'giant.crash': 0.8, 'ankylosaurus.ambient': 0.75, 'ankylosaurus.warn': 0.8, 'ankylosaurus.hurt': 0.8}
AIR = 0.012      # loudness of the land itself: felt more than heard
HERE = Path(__file__).parent
ASSETS = HERE.parents[1] / 'src/main/resources/assets/dinosaurs'

CC0, BY3, BY4, PD = 'CC0 1.0', 'CC BY 3.0', 'CC BY 4.0', 'Public domain'
# name: (Freesound id, preview path, title, author, licence)
SOURCES = {
    'elephant': (527845, '527/527845_11431915', 'Elephant Trumpets Growls.flac', 'D.jones', CC0),
    'elephant2': (819668, '819/819668_754558', 'Elephant sound', 'ikbenraar', CC0),
    'tiger': (439280, '439/439280_954919', 'Angry tiger.wav', 'schots', CC0),
    'lion': (675437, '675/675437_2524442', 'S01-20_Lion growls close up.wav', 'craigsmith', CC0),
    'alligator': (675513, '675/675513_2524442', 'S27-21 Alligator hiss twice.wav', 'craigsmith', CC0),
    'gators': (272408, '272/272408_5180905', '1F+1M-GatorsBellowingCalusaNatureCenter.mp3', 'Astronomica', BY3),
    'bull': (827111, '827/827111_15895934', 'Bovines - Cattle; Loud Bellow from Hereford Bull', 'TheKingOfGeeks360', CC0),
    'cows': (57797, '57/57797_18799', '1205_cow_close_2.wav', 'reinsamba', BY4),
    'cow': (63618, '63/63618_634166', 'Cow Close.wav', 'Benboncan', BY4),
    'pig': (842313, '842/842313_15895934', 'Swine - Pig; Dinosaur-like Grunt', 'TheKingOfGeeks360', CC0),
    'grazing': (578139, '578/578139_7355595', 'Horse Eating 2 4416.wav', 'crattray1997', BY4),
    'drinking': (328057, '328/328057_4415905', 'Hevonen juo ämpäristä / Horse drinking water from a bucket', 'YleArkisto', BY4),
    'pods': (641302, '641/641302_10782817', 'SFX_Bone_Breaks_&_Crunches_01.wav', 'PoundSoundUK', BY4),
    'teeth': (830093, '830/830093_6775466', 'Jaw or teeth bite at air', 'Wigglesworth', CC0),
    'log': (584891, '584/584891_13194852', 'big log on dirt throwing.wav', 'KrystianPawlowski', CC0),
    'bag': (392008, '392/392008_917043', 'HEAVY BAG DROP DIRT.wav', 'burbujafilms', CC0),
    'body': (504626, '504/504626_4437257', 'BODY FALL - V HVY - DIRT', 'leonelmail', CC0),
    'sniff': (611286, '611/611286_12228871', 'horse approach & sniff', 'miacx', CC0),
    'snort': (538697, '538/538697_11519060', 'horse snort.wav', 'bruno.auzet', CC0),
    'camel': (437937, '437/437937_2524442', 'G12-05-Camel Grunt.wav', 'craigsmith', CC0),
    'bison': (640977, '640/640977_1661766', 'A herd of bisons recorded from the center at night', 'felix.blume', CC0),
    # From Wikimedia Commons: (name there, path on upload.wikimedia.org, title, author, licence)
    'crane': ('Yellowstone_sound_library_-_Sandhill_Crane_-_001.mp3', '3/39', 'Yellowstone sound library: Sandhill Crane 001', 'NPS & MSU Acoustic Atlas / Jennifer Jerrett', PD),
    'cranes': ('Yellowstone_sound_library_-_Sandhill_Crane_-_002.mp3', 'a/a1', 'Yellowstone sound library: Sandhill Crane 002', 'NPS / Shan Burson', PD),
    'eagle': ('Yellowstone_sound_library_-_Bald_Eagle_-_002.mp3', 'c/c1', 'Yellowstone sound library: Bald Eagle 002', 'NPS & MSU Acoustic Atlas / Jennifer Jerrett', PD),
    'raven': ('Yellowstone_sound_library_-_Common_Raven_-_001.mp3', '9/91', 'Yellowstone sound library: Common Raven 001', 'NPS / David Restivo', PD),
    'geese': ('Geese_Honking_(loud).ogg', 'a/aa', 'Geese Honking (loud)', 'U.S. Fish and Wildlife Service', PD),
    'elk': ('American_Elk_Bugling.ogg', '8/88', 'American Elk Bugling', 'Jim Pisarowicz', PD),
    'mudpots': ('Yellowstone_sound_library_-_Artist_Paint_Pots_-_001.mp3', '4/44', 'Yellowstone sound library: Artist Paint Pots 001', 'NPS & MSU Acoustic Atlas / Jennifer Jerrett', PD),
    'steam': ('Yellowstone_sound_library_-_Beryl_Spring_-_001.mp3', '6/61', 'Yellowstone sound library: Beryl Spring 001', 'NPS & MSU Acoustic Atlas / Peter Comley', PD),
    # Straight from the National Park Service: (address, page, title, author, licence)
    'dawn': ('https://www.nps.gov/nps-audiovideo/legacy/mp3/imr/avElement/yell-YELLDawnChorus.mp3', 'yell/learn/photosmultimedia/sounds-dawnchorus.htm', 'Dawn Chorus', 'National Park Service / Jennifer Jerrett', PD),
    'wind': ('https://www.nps.gov/nps-audiovideo/legacy/mp3/imr/avElement/yell-040201LowerGeyserBasinWindInTreesBinaural01011.mp3', 'yell/learn/photosmultimedia/sounds-soundscapes.htm', 'Soundscape: wind in trees, Lower Geyser Basin', 'National Park Service / Peter Comley', PD),
    'dragon': ('https://www.nps.gov/nps-audiovideo/legacy/mp3/imr/avElement/yell-DragonsMouth.mp3', 'yell/learn/photosmultimedia/sounds-dragonsmouth.htm', "Dragon's Mouth Spring", 'National Park Service / David Restivo', PD),
    'frogs': ('https://www.nps.gov/nps-audiovideo/legacy/mp3/imr/avElement/yell-ChorusFrogs.mp3', 'yell/learn/photosmultimedia/sounds-chorusfrogs.htm', 'Boreal Chorus Frog', 'National Park Service', PD),
    'crickets': ('https://www.nps.gov/nps-audiovideo/legacy/mp3/nri/avElement/nri-Cricket.mp3', 'subjects/sound/sounds-crickets.htm', 'Crickets, Mojave', 'National Park Service', PD),
}
_loaded = {}


def source(name):
    if name not in _loaded:
        number, path = SOURCES[name][:2]
        commons = isinstance(number, str)
        file = HERE / 'cache' / (f'{name}.{number.rsplit(".", 1)[1]}' if commons else f'{number}.ogg')
        if not file.exists():
            file.parent.mkdir(exist_ok=True)
            if not commons:
                url = f'https://cdn.freesound.org/previews/{path}-hq.ogg'
            elif number.startswith('https:'):
                url = number
            else:
                url = f'https://upload.wikimedia.org/wikipedia/commons/{path}/{urllib.parse.quote(number)}'
            time.sleep(20 if commons else 1)      # Wikimedia asks scripts to go slowly
            request = urllib.request.Request(url, headers={'User-Agent': 'dinosaurs-mod-sound-build/1.0'})
            file.write_bytes(urllib.request.urlopen(request, timeout=90).read())
        raw = subprocess.check_output(['ffmpeg', '-v', 'error', '-i', str(file), '-ac', '1', '-ar', str(SR), '-f', 'f32le', '-'])
        _loaded[name] = np.frombuffer(raw, np.float32).astype(float)
    return _loaded[name]


def band(x, low=None, high=None):
    """Gentle high-pass at low and low-pass at high, in Hz."""
    f = np.fft.rfftfreq(len(x), 1 / SR)
    gain = np.ones_like(f)
    if low:
        gain /= np.sqrt(1 + (low / np.maximum(f, 1)) ** 6)
    if high:
        gain /= np.sqrt(1 + (f / high) ** 4)
    return np.fft.irfft(np.fft.rfft(x) * gain, len(x))


def clip(name, start, end, speed=1.0, gain=1.0, at=0.0, low=30, high=None, fade=(0.01, 0.08)):
    """One layer: a piece of a recording, slowed like tape (lower and longer), levelled to the same loudness."""
    x = source(name)[int(start * SR):int(end * SR)]
    x = np.interp(np.arange(0, len(x) - 1, speed), np.arange(len(x)), x)
    x = band(x, low, high)
    loud = np.sqrt(np.convolve(x ** 2, np.ones(4410) / 4410, 'same')).max()
    x *= gain * 0.25 / max(loud, 1e-6)
    a, b = int(fade[0] * SR), int(fade[1] * SR)
    x[:a] *= np.linspace(0, 1, a)
    x[-b:] *= np.linspace(1, 0, b) ** 2
    return at, x


def mix(*layers, peak=0.9, drive=1.0, air=0.0):
    """Adds layers, saturates softly and, with air, adds the short echo of open ground."""
    length = max(int(at * SR) + len(x) for at, x in layers)
    out = np.zeros(length + int(air * 1.2 * SR))
    for at, x in layers:
        i = int(at * SR)
        out[i:i + len(x)] += x
    if air:
        t = np.arange(int(1.1 * SR)) / SR
        tail = np.random.default_rng(7).normal(size=len(t)) * np.exp(-t * 5.5) * (t > 0.03)
        n = len(out) + len(tail)
        wet = band(np.fft.irfft(np.fft.rfft(out, n) * np.fft.rfft(tail, n), n)[:len(out)], 120, 1800)
        out += wet * air * np.abs(out).max() / max(np.abs(wet).max(), 1e-6)
        end = int(0.3 * SR)
        out[-end:] *= np.linspace(1, 0, end)
    out = np.tanh(out / np.abs(out).max() * 1.6 * drive)
    return out / np.abs(out).max() * peak


def air(*layers, seconds=36, fade=4):
    """An endless stereo bed. Each layer: (recording, start, speed, gain, low, high). The right ear hears the same
    place a little later, and the end melts into the beginning."""
    n, f = seconds * SR, fade * SR
    out = np.zeros((n, 2))
    for name, start, speed, gain, low, high in layers:
        whole = source(name)
        for ear in range(2):
            first = int((start + ear * 9.7) * SR)
            x = np.interp(first + np.arange(n + f) * speed, np.arange(len(whole) * 8), np.concatenate([whole, whole[::-1]] * 4))
            x = band(x, low, high)
            ramp = np.sin(np.linspace(0, np.pi / 2, f))
            x[:f] = x[:f] * ramp + x[n:] * ramp[::-1]
            out[:, ear] += x[:n] / np.sqrt(np.mean(x[:n] ** 2)) * gain
    out /= np.sqrt(np.mean(out ** 2))
    return np.tanh(out / 5) * 5 * AIR


def airs():
    yield 'air.delta', air(('wind', 20, 1.0, 1.0, 60, 900), ('dawn', 4, 0.82, 0.55, 700, None), ('crickets', 5, 0.9, 0.35, 900, None))
    yield 'air.jungle', air(('dawn', 24, 0.6, 0.9, 400, None), ('frogs', 2, 0.55, 0.35, 500, 5000), ('crickets', 5, 0.7, 0.6, 700, None), ('wind', 120, 0.8, 0.6, 50, 500))
    yield 'air.highlands', air(('wind', 90, 0.95, 1.0, 80, 1600), ('dawn', 30, 0.75, 0.22, 900, None))
    yield 'air.conifer', air(('wind', 60, 0.85, 0.9, 60, 1200), ('dawn', 40, 0.9, 0.3, 900, None))
    yield 'air.snow', air(('wind', 110, 0.7, 1.0, 120, 2200))
    yield 'air.volcano', air(('dragon', 22, 0.6, 1.0, 30, 900), ('mudpots', 30, 0.6, 0.7, 40, 1500), ('steam', 10, 0.8, 0.35, 300, 2500), ('wind', 150, 0.8, 0.4, 60, 700))


def sounds():
    tail = (0.02, 0.5)
    yield 'tyrannosaurus.roar', 'Tyrannosaurus roars', [
        mix(clip('elephant', 0.08, 1.35, 0.5, 1.0, 0.0, fade=(0.08, 0.6)),
            clip('tiger', 11.15, 13.75, 0.72, 0.8, 0.1, fade=(0.15, 0.7)),
            clip('gators', 15.55, 17.3, 0.55, 0.9, 0.0, high=450, fade=tail),
            clip('alligator', 1.7, 5.4, 0.8, 0.4, 0.3, low=80, high=900, fade=(0.5, 0.9)), drive=1.5, air=0.35),
        mix(clip('elephant', 0.08, 1.35, 0.42, 0.9, 0.15, fade=(0.1, 0.8)),
            clip('tiger', 34.3, 37.2, 0.74, 0.9, 0.0, fade=(0.1, 0.8)),
            clip('gators', 33.1, 34.9, 0.55, 0.9, 0.1, high=450, fade=tail),
            clip('elephant2', 6.2, 7.2, 0.5, 0.5, 0.5, fade=(0.2, 0.7)), drive=1.5, air=0.35),
    ]
    yield 'tyrannosaurus.ambient', 'Tyrannosaurus rumbles', [
        mix(clip('alligator', 13.4, 16.2, 0.6, 0.8, high=600, fade=(0.4, 1.0)), clip('lion', 3.7, 5.1, 0.5, 0.7, 0.2, fade=(0.3, 0.8)), peak=0.6),
        mix(clip('gators', 27.4, 29.1, 0.6, 1.0, high=700, fade=(0.3, 0.9)), clip('lion', 7.9, 10.0, 0.6, 0.5, 0.1, fade=(0.4, 1.0)), peak=0.6),
        mix(clip('elephant2', 1.7, 5.5, 0.9, 0.8, fade=(0.5, 1.2)), clip('lion', 0.4, 1.6, 0.5, 0.6, 0.3, fade=(0.4, 0.9)), peak=0.6),
    ]
    yield 'tyrannosaurus.sniff', 'Tyrannosaurus sniffs', [
        mix(clip('sniff', 23.0, 23.45, 0.55, 1.0, 0.0, low=130, fade=(0.1, 0.2)), clip('sniff', 24.65, 25.1, 0.55, 0.9, 1.0, low=130, fade=(0.1, 0.2)), peak=0.5),
        mix(clip('sniff', 22.2, 22.65, 0.55, 1.0, 0.0, low=130, fade=(0.1, 0.2)), clip('sniff', 25.5, 25.95, 0.5, 0.9, 1.0, low=130, fade=(0.1, 0.2)), peak=0.5),
    ]
    yield 'tyrannosaurus.bite', 'Tyrannosaurus bites', [
        mix(clip('teeth', t, t + 0.25, 0.6, 1.1, 0.0), clip('pods', a, a + 0.4, 0.7, 0.5, 0.03), clip('bag', d, d + 0.3, 0.7, 0.7, 0.0, high=900),
            clip('tiger', g, g + 0.6, 0.75, 0.5, 0.0, fade=(0.02, 0.3)), drive=1.3, peak=0.85)
        for t, a, d, g in ((1.13, 0.15, 1.22, 3.1), (2.93, 6.2, 12.77, 9.2), (8.18, 8.15, 26.57, 12.95))
    ]
    yield 'tyrannosaurus.hurt', 'Tyrannosaurus snarls', [
        mix(clip('tiger', a, b, 0.7, 1.0, fade=(0.02, 0.3)), clip('elephant', 0.15, 0.6, 0.6, 0.5, 0.02, fade=(0.03, 0.3)), drive=1.3, peak=0.8)
        for a, b in ((3.05, 3.8), (16.6, 17.35), (47.1, 47.8))
    ]
    yield 'tyrannosaurus.death', 'Tyrannosaurus falls', [
        mix(clip('elephant', 0.08, 1.35, 0.38, 0.9, 0.0, fade=(0.1, 1.4)), clip('tiger', 26.1, 27.9, 0.55, 0.7, 0.1, fade=(0.1, 1.2)),
            clip('gators', 9.8, 11.2, 0.5, 0.6, 1.2, high=500, fade=(0.3, 1.2)),
            clip('body', 0.05, 1.5, 0.55, 1.2, 0.85, high=1500), drive=1.3, air=0.25),
    ]
    yield 'triceratops.ambient', 'Triceratops lows', [
        mix(clip('cows', 19.0, 19.85, 0.5, 0.9, fade=(0.1, 0.5)), clip('pig', 0.95, 1.5, 0.45, 0.4, 0.1, fade=(0.2, 0.5)), peak=0.6),
        mix(clip('cow', 1.3, 2.5, 0.55, 0.9, fade=(0.15, 0.6)), clip('gators', 1.4, 2.85, 0.8, 0.5, 0.1, low=100, fade=(0.3, 0.6)), peak=0.6),
        mix(clip('snort', 7.7, 8.4, 0.6, 0.7, fade=(0.05, 0.3)), clip('cows', 28.0, 28.95, 0.5, 0.6, 0.9, fade=(0.2, 0.6)), peak=0.5),
    ]
    yield 'triceratops.warn', 'Triceratops warns', [
        mix(clip('bull', 0.6, 2.65, 0.75, 1.0, 0.2, fade=(0.1, 0.5)), clip('snort', 0.2, 0.75, 0.6, 0.8, 0.0), clip('pig', 0.95, 1.5, 0.4, 0.5, 0.5, fade=(0.1, 0.5)),
            drive=1.4, air=0.2),
        mix(clip('cow', 17.0, 19.1, 0.65, 0.9, 0.2, fade=(0.1, 0.7)), clip('snort', 4.85, 5.55, 0.6, 0.8, 0.0), clip('bull', 1.0, 2.6, 0.55, 0.8, 0.3, fade=(0.2, 0.7)),
            drive=1.4, air=0.2),
    ]
    yield 'triceratops.gore', 'Triceratops gores', [
        mix(clip('bag', a, a + 0.35, 0.7, 1.0, 0.03, high=2500), clip('pods', b, b + 0.2, 0.6, 0.4, 0.04), clip('pig', 0.08, 0.52, 0.55, 0.9, 0.0), drive=1.4, peak=0.85)
        for a, b in ((12.77, 2.12), (26.57, 4.18))
    ]
    yield 'triceratops.hurt', 'Triceratops grunts', [
        mix(clip('pig', 0.08, 0.52, 0.5, 0.8, fade=(0.01, 0.3)), clip('cows', a, b, 0.65, 0.8, fade=(0.02, 0.3)), drive=1.3, peak=0.75)
        for a, b in ((20.45, 21.0), (23.45, 24.0), (31.4, 31.95))
    ]
    yield 'triceratops.death', 'Triceratops falls', [
        mix(clip('bull', 0.6, 2.65, 0.55, 0.9, 0.0, fade=(0.1, 1.5)), clip('cows', 23.45, 24.4, 0.42, 0.7, 0.1, fade=(0.1, 1.0)),
            clip('body', 0.05, 1.5, 0.6, 1.2, 0.85, high=1800), drive=1.2, air=0.2),
    ]
    yield 'triceratops.eat', 'Triceratops grazes', [
        mix(clip('grazing', a, b, 0.6, 1.0, low=60, high=2500), drive=2.5, peak=0.5) for a, b in ((4.85, 5.35), (10.3, 11.3), (11.9, 12.45), (12.8, 13.15))
    ]
    yield 'triceratops.drink', 'Triceratops drinks', [
        mix(clip('drinking', a, b, 0.8, 1.0, low=60), peak=0.5) for a, b in ((39.8, 40.7), (40.9, 41.8), (42.0, 43.1))
    ]
    yield 'brachiosaurus.ambient', 'Brachiosaurus calls', [      # slow enough to hear the size of it
        mix(clip('crane', 9.1, 11.0, 0.27, 1.0, 0.0, high=1400, fade=(0.5, 2.0)), clip('elephant2', 1.7, 5.5, 0.6, 0.5, 0.4, high=500, fade=(0.8, 2.0)), air=0.5, peak=0.7),
        mix(clip('cranes', 12.4, 14.0, 0.25, 1.0, 0.0, high=1400, fade=(0.7, 2.0)), clip('gators', 27.4, 29.1, 0.45, 0.5, 0.6, high=500, fade=(0.5, 1.2)), air=0.5, peak=0.7),
        mix(clip('cow', 1.3, 2.5, 0.3, 0.9, 0.0, high=900, fade=(0.6, 1.6)), clip('crane', 11.5, 12.7, 0.3, 0.6, 0.9, high=1200, fade=(0.6, 1.4)), air=0.5, peak=0.7),
    ]
    yield 'brachiosaurus.hurt', 'Brachiosaurus groans', [
        mix(clip('crane', a, b, 0.36, 1.0, fade=(0.05, 0.6)), clip('cows', 23.45, 24.0, 0.4, 0.7, fade=(0.03, 0.4)), drive=1.2, peak=0.75) for a, b in ((9.2, 10.0), (11.6, 12.3))
    ]
    yield 'brachiosaurus.death', 'Brachiosaurus falls', [
        mix(clip('crane', 9.1, 11.0, 0.24, 1.0, 0.0, high=1400, fade=(0.3, 3.0)), clip('body', 0.05, 1.5, 0.42, 1.3, 2.4, high=1200), clip('log', 3.87, 4.5, 0.4, 0.8, 2.4, high=700), air=0.3),
    ]
    yield 'diplodocus.ambient', 'Diplodocus rumbles', [         # lower and softer than the Brachiosaurus: a long breath down a long neck
        mix(clip('elephant2', 1.7, 5.5, 0.45, 0.8, 0.0, high=380, fade=(1.0, 2.4)), clip('cow', 1.3, 2.5, 0.24, 0.5, 0.6, high=500, fade=(0.8, 1.8)), air=0.6, peak=0.55),
        mix(clip('gators', 27.4, 29.1, 0.36, 0.8, 0.0, high=420, fade=(0.8, 1.6)), clip('cows', 23.45, 24.0, 0.3, 0.4, 0.5, high=600, fade=(0.3, 1.0)), air=0.6, peak=0.55),
    ]
    yield 'diplodocus.hurt', 'Diplodocus groans', [
        mix(clip('cows', 23.45, 24.0, 0.32, 1.0, fade=(0.03, 0.5)), clip('elephant2', 1.7, 2.6, 0.5, 0.7, high=600, fade=(0.05, 0.5)), drive=1.15, peak=0.7),
    ]
    yield 'diplodocus.death', 'Diplodocus falls', [
        mix(clip('elephant2', 1.7, 5.5, 0.4, 1.0, high=500, fade=(0.3, 3.0)), clip('body', 0.05, 1.5, 0.4, 1.3, 2.6, high=1200), clip('log', 3.87, 4.5, 0.38, 0.8, 2.6, high=700), air=0.3),
    ]
    yield 'plesiosaurus.ambient', 'Plesiosaurus breathes', [        # a blow through the nostrils as it surfaces, then a soft low hum
        mix(clip('snort', 0.2, 0.75, 0.62, 0.9, 0.0, high=1800, fade=(0.02, 0.4)), clip('cow', 1.3, 2.5, 0.5, 0.35, 0.5, high=500, fade=(0.4, 0.9)), air=0.5, peak=0.45),
        mix(clip('snort', 4.85, 5.55, 0.66, 0.9, 0.0, high=1800, fade=(0.02, 0.45)), air=0.5, peak=0.4),
    ]
    yield 'plesiosaurus.hurt', 'Plesiosaurus cries out', [
        mix(clip('snort', 7.7, 8.4, 0.85, 0.8, fade=(0.01, 0.3)), clip('gators', 9.8, 11.2, 0.9, 0.6, 0.05, high=900, fade=(0.02, 0.5)), drive=1.15, peak=0.6),
    ]
    yield 'plesiosaurus.death', 'Plesiosaurus dies', [
        mix(clip('gators', 9.8, 11.2, 0.6, 1.0, high=700, fade=(0.1, 1.2)), clip('mudpots', 2.0, 4.0, 0.8, 0.5, 0.8, high=1200, fade=(0.3, 1.0)), air=0.3, peak=0.55),
    ]
    yield 'mosasaurus.ambient', 'Mosasaurus rumbles', [             # deep and slow, more felt than heard
        mix(clip('lion', 7.9, 10.0, 0.42, 1.0, 0.0, high=360, fade=(0.6, 1.6)), clip('gators', 27.4, 29.1, 0.33, 0.6, 0.3, high=300, fade=(0.8, 1.4)), air=0.4, peak=0.6),
        mix(clip('lion', 3.7, 5.1, 0.45, 1.0, 0.0, high=380, fade=(0.5, 1.4)), clip('mudpots', 2.0, 4.0, 0.6, 0.3, 0.4, high=900, fade=(0.4, 1.0)), air=0.4, peak=0.6),
    ]
    yield 'mosasaurus.hurt', 'Mosasaurus hisses', [
        mix(clip('alligator', 1.7, 2.6, 0.62, 1.0, fade=(0.02, 0.4)), clip('lion', 0.4, 1.6, 0.6, 0.7, 0.05, high=700, fade=(0.03, 0.5)), drive=1.2, peak=0.7),
    ]
    yield 'mosasaurus.death', 'Mosasaurus dies', [
        mix(clip('lion', 7.9, 10.0, 0.36, 1.0, high=400, fade=(0.3, 2.4)), clip('mudpots', 2.0, 4.0, 0.5, 0.6, 1.2, high=900, fade=(0.5, 1.6)), air=0.3, peak=0.6),
    ]
    yield 'compsognathus.ambient', 'Compsognathus chirps', [    # an eagle's high twitter, a touch lower: small, quick, a bit reptile
        mix(clip('eagle', 4.6, 5.05, 0.9, 0.8, low=900, fade=(0.01, 0.12)), peak=0.3),
        mix(clip('eagle', 25.0, 25.45, 0.92, 0.8, low=900, fade=(0.01, 0.12)), clip('eagle', 25.54, 25.85, 0.95, 0.6, 0.5, low=900, fade=(0.01, 0.1)), peak=0.3),
        mix(clip('eagle', 71.38, 71.7, 0.88, 0.8, low=900, fade=(0.01, 0.1)), peak=0.28),
    ]
    yield 'compsognathus.warn', 'Compsognathus shrieks', [
        mix(clip('eagle', 5.9, 6.35, 1.1, 1.0, low=700, fade=(0.005, 0.12)), clip('raven', 5.8, 6.1, 1.6, 0.5, 0.02, low=700, fade=(0.01, 0.12)), drive=1.2, peak=0.4),
    ]
    yield 'compsognathus.hurt', 'Compsognathus squeaks', [
        mix(clip('eagle', a, a + 0.22, 1.15, 1.0, low=800, fade=(0.005, 0.1)), clip('raven', b, b + 0.2, 1.7, 0.5, low=800, fade=(0.005, 0.1)), drive=1.2, peak=0.4) for a, b in ((48.18, 3.99), (49.48, 5.08))
    ]
    yield 'compsognathus.death', 'Compsognathus falls', [
        mix(clip('eagle', 26.19, 26.7, 0.8, 1.0, low=700, fade=(0.01, 0.4)), clip('bag', 12.77, 13.0, 1.6, 0.3, 0.4, low=300, high=3000), peak=0.35),
    ]
    yield 'parasaurolophus.ambient', 'Parasaurolophus hums', [   # a trumpet through a long hollow crest
        mix(clip('crane', 4.7, 5.6, 0.42, 0.9, high=1500, fade=(0.15, 0.7)), clip('cow', 1.3, 2.3, 0.6, 0.4, 0.1, high=600, fade=(0.3, 0.7)), air=0.35, peak=0.55),
        mix(clip('crane', 6.1, 7.1, 0.38, 0.9, high=1400, fade=(0.2, 0.8)), air=0.35, peak=0.55),
        mix(clip('cranes', 9.0, 10.2, 0.42, 0.9, high=1500, fade=(0.3, 0.9)), air=0.35, peak=0.55),
    ]
    yield 'parasaurolophus.warn', 'Parasaurolophus sounds the alarm', [
        mix(clip('crane', 9.1, 9.75, 0.6, 1.0, 0.0, fade=(0.03, 0.2)), clip('crane', 9.8, 11.0, 0.55, 1.0, 1.1, fade=(0.03, 0.5)), clip('elk', 0.6, 1.5, 0.5, 0.35, 1.1, fade=(0.1, 0.5)), drive=1.3, air=0.35),
        mix(clip('crane', 11.5, 12.1, 0.55, 1.0, 0.0, fade=(0.03, 0.2)), clip('crane', 12.0, 12.7, 0.55, 1.0, 1.1, fade=(0.03, 0.4)), clip('elephant', 0.15, 0.6, 0.6, 0.3, 1.1, fade=(0.05, 0.3)), drive=1.3, air=0.35),
    ]
    yield 'parasaurolophus.hurt', 'Parasaurolophus yelps', [
        mix(clip('crane', a, b, 0.72, 1.0, fade=(0.01, 0.25)), clip('cows', 20.45, 21.0, 0.8, 0.5, fade=(0.02, 0.3)), drive=1.2, peak=0.75) for a, b in ((9.2, 9.7), (13.4, 13.9), (7.7, 8.2))
    ]
    yield 'parasaurolophus.death', 'Parasaurolophus falls', [
        mix(clip('crane', 9.1, 11.0, 0.45, 1.0, 0.0, fade=(0.05, 1.8)), clip('body', 0.05, 1.4, 0.75, 1.0, 0.9, high=2200), air=0.2),
    ]
    yield 'gallimimus.ambient', 'Gallimimus clucks', [           # short and throaty, like a crane talking to its chick
        mix(*[clip('cranes', a, a + 0.22, 0.62, 0.8, n * 0.42, high=2200, fade=(0.02, 0.12)) for n, a in enumerate((9.1, 9.5))], peak=0.4),
        mix(*[clip('crane', a, a + 0.2, 0.7, 0.8, n * 0.36, high=2200, fade=(0.02, 0.1)) for n, a in enumerate((6.2, 6.5, 6.8))], peak=0.4),
        mix(clip('geese', 3.1, 3.45, 0.55, 0.8, fade=(0.03, 0.18), high=2000), peak=0.36),
    ]
    yield 'gallimimus.warn', 'Gallimimus barks', [
        mix(clip('geese', 2.2, 2.55, 0.72, 1.0, 0.0, fade=(0.01, 0.12)), clip('crane', 9.2, 9.55, 0.9, 0.7, 0.0, fade=(0.01, 0.12)), clip('geese', 5.2, 5.55, 0.72, 1.0, 0.55, fade=(0.01, 0.15)), clip('crane', 13.4, 13.8, 0.9, 0.7, 0.55, fade=(0.01, 0.15)), drive=1.2, air=0.2, peak=0.7),
        mix(clip('geese', 7.4, 7.75, 0.68, 1.0, fade=(0.01, 0.15)), clip('crane', 11.5, 11.9, 0.85, 0.7, fade=(0.01, 0.15)), drive=1.2, air=0.2, peak=0.7),
    ]
    yield 'gallimimus.hurt', 'Gallimimus squawks', [
        mix(clip('geese', a, a + 0.4, 0.82, 1.0, fade=(0.005, 0.2)), clip('crane', b, b + 0.4, 1.0, 0.6, fade=(0.01, 0.2)), drive=1.2, peak=0.65) for a, b in ((2.2, 9.2), (5.2, 13.4), (7.4, 7.7))
    ]
    yield 'gallimimus.death', 'Gallimimus falls', [
        mix(clip('geese', 2.2, 2.9, 0.58, 1.0, 0.0, fade=(0.01, 0.7)), clip('crane', 9.1, 10.4, 0.6, 0.6, 0.05, fade=(0.03, 1.2)), clip('bag', 12.77, 13.1, 0.8, 0.8, 0.75, high=2500), drive=1.1, peak=0.7),
    ]
    yield 'ankylosaurus.ambient', 'Ankylosaurus grumbles', [
        mix(clip('camel', 1.4, 3.1, 0.65, 1.0, high=1800, fade=(0.2, 0.7)), peak=0.55),
        mix(clip('camel', 4.1, 4.8, 0.55, 0.9, high=1800, fade=(0.1, 0.4)), clip('snort', 7.7, 8.4, 0.55, 0.5, 0.8, fade=(0.05, 0.3)), peak=0.5),
        mix(clip('bison', 22.3, 23.4, 0.7, 1.0, high=1500, fade=(0.15, 0.4)), peak=0.55),
    ]
    yield 'ankylosaurus.warn', 'Ankylosaurus warns', [
        mix(clip('camel', 1.4, 3.1, 0.6, 1.0, 0.1, fade=(0.05, 0.6)), clip('alligator', 1.7, 4.4, 0.8, 0.5, 0.0, low=100, high=1600, fade=(0.2, 0.8)), clip('snort', 0.2, 0.75, 0.55, 0.7), drive=1.4, air=0.15),
        mix(clip('camel', 4.1, 4.8, 0.45, 1.0, 0.1, fade=(0.05, 0.5)), clip('gators', 1.4, 2.85, 0.65, 0.8, 0.0, low=80, fade=(0.1, 0.6)), drive=1.4, air=0.15),
    ]
    yield 'ankylosaurus.hurt', 'Ankylosaurus grunts', [
        mix(clip('camel', a, b, 0.8, 1.0, fade=(0.01, 0.3)), clip('pig', 0.08, 0.52, 0.6, 0.6, fade=(0.01, 0.3)), drive=1.3, peak=0.75) for a, b in ((1.5, 2.1), (2.2, 2.9), (4.1, 4.7))
    ]
    yield 'ankylosaurus.death', 'Ankylosaurus falls', [
        mix(clip('camel', 1.4, 3.1, 0.45, 1.0, 0.0, fade=(0.1, 1.6)), clip('body', 0.05, 1.5, 0.6, 1.2, 1.1, high=1800), air=0.15),
    ]
    yield 'stegosaurus.ambient', 'Stegosaurus grumbles', [       # a low breath through a small head
        mix(clip('bison', 22.3, 23.4, 0.55, 1.0, high=1100, fade=(0.2, 0.7)), clip('cows', 28.0, 28.95, 0.42, 0.4, 0.2, high=700, fade=(0.3, 0.8)), peak=0.5),
        mix(clip('cow', 1.3, 2.5, 0.42, 0.9, high=900, fade=(0.3, 0.9)), clip('snort', 7.7, 8.4, 0.5, 0.4, 1.4, fade=(0.1, 0.4)), peak=0.48),
        mix(clip('pig', 0.95, 1.5, 0.4, 0.8, high=1100, fade=(0.2, 0.5)), clip('camel', 4.1, 4.8, 0.45, 0.6, 0.5, high=1200, fade=(0.2, 0.6)), peak=0.48),
    ]
    yield 'stegosaurus.warn', 'Stegosaurus warns', [
        mix(clip('bull', 0.6, 2.65, 0.52, 1.0, 0.15, high=1800, fade=(0.1, 0.8)), clip('alligator', 1.7, 4.4, 0.75, 0.4, 0.0, low=100, high=1500, fade=(0.2, 0.8)), drive=1.3, air=0.15, peak=0.8),
        mix(clip('cow', 17.0, 19.1, 0.5, 1.0, 0.15, high=1800, fade=(0.1, 0.9)), clip('snort', 4.85, 5.55, 0.5, 0.7, 0.0), drive=1.3, air=0.15, peak=0.8),
    ]
    yield 'stegosaurus.hurt', 'Stegosaurus grunts', [
        mix(clip('pig', 0.08, 0.52, 0.42, 0.9, fade=(0.01, 0.4)), clip('cows', a, b, 0.5, 0.7, fade=(0.02, 0.3)), drive=1.2, peak=0.7) for a, b in ((20.45, 21.0), (23.45, 24.0))
    ]
    yield 'stegosaurus.death', 'Stegosaurus falls', [
        mix(clip('cow', 17.0, 19.1, 0.42, 1.0, 0.0, high=1600, fade=(0.1, 2.0)), clip('body', 0.05, 1.5, 0.55, 1.2, 1.2, high=1500), air=0.2, peak=0.8),
    ]
    yield 'allosaurus.roar', 'Allosaurus roars', [              # higher and rougher than the king
        mix(clip('tiger', 11.15, 13.75, 0.92, 1.0, 0.05, fade=(0.08, 0.8)), clip('elephant', 0.08, 1.35, 0.72, 0.6, 0.0, fade=(0.05, 0.6)), clip('gators', 15.55, 17.3, 0.8, 0.5, 0.0, high=700, fade=tail), drive=1.5, air=0.3, peak=0.85),
        mix(clip('tiger', 34.3, 37.2, 0.95, 1.0, 0.0, fade=(0.08, 0.9)), clip('eagle', 48.0, 49.0, 0.3, 0.35, 0.1, high=2200, fade=(0.1, 0.9)), clip('gators', 33.1, 34.9, 0.8, 0.5, 0.1, high=700, fade=tail), drive=1.5, air=0.3, peak=0.85),
    ]
    yield 'allosaurus.ambient', 'Allosaurus growls', [
        mix(clip('lion', 3.7, 5.1, 0.72, 0.8, fade=(0.2, 0.7)), clip('alligator', 13.4, 15.4, 0.85, 0.5, 0.1, high=1200, fade=(0.3, 0.8)), peak=0.5),
        mix(clip('lion', 7.9, 9.6, 0.8, 0.8, fade=(0.3, 0.8)), clip('raven', 3.9, 4.25, 0.4, 0.4, 0.8, high=1600, fade=(0.05, 0.3)), peak=0.5),
    ]
    yield 'allosaurus.hurt', 'Allosaurus snarls', [
        mix(clip('tiger', a, b, 0.95, 1.0, fade=(0.02, 0.3)), clip('geese', 5.2, 5.55, 0.6, 0.35, 0.02, fade=(0.02, 0.2)), drive=1.3, peak=0.75) for a, b in ((3.05, 3.8), (16.6, 17.35))
    ]
    yield 'allosaurus.death', 'Allosaurus falls', [
        mix(clip('tiger', 26.1, 27.9, 0.68, 1.0, 0.0, fade=(0.05, 1.4)), clip('gators', 9.8, 11.2, 0.65, 0.5, 0.6, high=600, fade=(0.3, 1.0)), clip('body', 0.05, 1.5, 0.65, 1.1, 0.8, high=1700), drive=1.2, air=0.2, peak=0.85),
    ]
    yield 'pachyrhinosaurus.ambient', 'Pachyrhinosaurus huffs', [        # a herd of bison at night, slowed a little
        mix(clip('bison', 22.3, 23.4, 0.82, 1.0, high=1700, fade=(0.1, 0.4)), clip('snort', 7.7, 8.4, 0.7, 0.4, 0.9, fade=(0.05, 0.3)), peak=0.5),
        mix(clip('bison', 22.3, 23.4, 0.68, 0.9, high=1500, fade=(0.15, 0.6)), clip('pig', 0.95, 1.5, 0.55, 0.5, 0.2, high=1500, fade=(0.1, 0.4)), peak=0.5),
        mix(clip('snort', 0.2, 0.75, 0.65, 0.9, fade=(0.03, 0.3)), clip('cows', 19.0, 19.85, 0.6, 0.5, 0.5, high=1200, fade=(0.1, 0.5)), peak=0.48),
    ]
    yield 'pachyrhinosaurus.warn', 'Pachyrhinosaurus warns', [
        mix(clip('bull', 0.6, 2.65, 0.66, 1.0, 0.2, fade=(0.1, 0.6)), clip('bison', 22.3, 23.4, 0.6, 0.8, 0.0, high=1500, fade=(0.05, 0.5)), clip('snort', 0.2, 0.75, 0.55, 0.8, 0.0), drive=1.4, air=0.2, peak=0.85),
        mix(clip('bull', 1.0, 2.6, 0.62, 1.0, 0.2, fade=(0.1, 0.7)), clip('snort', 4.85, 5.55, 0.55, 0.8, 0.0), clip('pig', 0.95, 1.5, 0.42, 0.6, 0.3, fade=(0.1, 0.5)), drive=1.4, air=0.2, peak=0.85),
    ]
    yield 'pachyrhinosaurus.hurt', 'Pachyrhinosaurus grunts', [
        mix(clip('pig', 0.08, 0.52, 0.56, 1.0, fade=(0.01, 0.3)), clip('bison', 22.4, 22.9, 0.8, 0.8, fade=(0.02, 0.3)), drive=1.3, peak=0.72),
        mix(clip('cows', 31.4, 31.95, 0.6, 0.9, fade=(0.02, 0.3)), clip('snort', 0.2, 0.75, 0.7, 0.6, fade=(0.02, 0.3)), drive=1.3, peak=0.72),
    ]
    yield 'pachyrhinosaurus.death', 'Pachyrhinosaurus falls', [
        mix(clip('bull', 0.6, 2.65, 0.48, 1.0, 0.0, fade=(0.1, 1.8)), clip('bison', 22.3, 23.4, 0.5, 0.7, 0.2, high=1400, fade=(0.1, 1.0)), clip('body', 0.05, 1.5, 0.6, 1.2, 1.0, high=1700), drive=1.2, air=0.2, peak=0.85),
    ]
    yield 'nanuqsaurus.roar', 'Nanuqsaurus screams', [           # thin and cold, with a growl under it
        mix(clip('elk', 0.5, 1.9, 0.5, 0.9, 0.1, fade=(0.1, 0.9)), clip('tiger', 34.3, 36.4, 0.85, 0.9, 0.0, fade=(0.05, 0.8)), clip('gators', 15.55, 17.3, 0.75, 0.5, 0.0, high=600, fade=tail), drive=1.4, air=0.4, peak=0.82),
        mix(clip('eagle', 48.0, 49.0, 0.3, 0.8, 0.1, high=2600, fade=(0.1, 1.2)), clip('tiger', 11.15, 13.3, 0.85, 0.9, 0.0, fade=(0.05, 0.8)), drive=1.4, air=0.4, peak=0.82),
    ]
    yield 'nanuqsaurus.ambient', 'Nanuqsaurus rattles', [
        mix(clip('raven', 3.9, 4.25, 0.38, 0.8, 0.0, high=1800, fade=(0.02, 0.2)), clip('raven', 5.7, 6.0, 0.36, 0.7, 1.0, high=1800, fade=(0.02, 0.2)), clip('lion', 3.7, 4.8, 0.65, 0.4, 0.2, fade=(0.2, 0.6)), peak=0.45),
        mix(clip('alligator', 13.4, 15.2, 0.95, 0.7, high=1600, fade=(0.3, 0.7)), clip('raven', 7.9, 8.2, 0.42, 0.6, 0.9, high=1800, fade=(0.02, 0.2)), peak=0.45),
    ]
    yield 'nanuqsaurus.hurt', 'Nanuqsaurus snarls', [
        mix(clip('tiger', a, b, 1.05, 0.9, fade=(0.01, 0.3)), clip('raven', 5.7, 6.0, 0.5, 0.6, fade=(0.01, 0.2)), drive=1.3, peak=0.72) for a, b in ((47.1, 47.8), (3.05, 3.8))
    ]
    yield 'nanuqsaurus.death', 'Nanuqsaurus falls', [
        mix(clip('elk', 0.5, 1.9, 0.36, 0.7, 0.0, fade=(0.1, 1.8)), clip('tiger', 26.1, 27.9, 0.75, 0.8, 0.0, fade=(0.05, 1.2)), clip('body', 0.05, 1.5, 0.7, 1.0, 0.8, high=1900), drive=1.2, air=0.3, peak=0.8),
    ]
    yield 'velociraptor.ambient', 'Velociraptor clicks and hisses', [
        mix(clip('raven', 3.9, 4.25, 0.55, 0.9, 0.0, fade=(0.01, 0.1)), clip('raven', 5.7, 6.0, 0.6, 0.8, 0.45, fade=(0.01, 0.1)), clip('alligator', 1.7, 2.6, 1.3, 0.25, 0.8, low=500, fade=(0.2, 0.3)), peak=0.5),
        mix(*[clip('raven', 7.9, 8.2, 0.75, 0.9, n * 0.16, fade=(0.005, 0.05)) for n in range(2)], clip('geese', 3.1, 3.3, 0.5, 0.4, 0.5, fade=(0.02, 0.1)), peak=0.5),
        mix(clip('alligator', 13.4, 14.8, 1.3, 0.5, low=400, fade=(0.3, 0.5)), clip('raven', 3.9, 4.25, 0.5, 0.6, 0.5, fade=(0.01, 0.1)), peak=0.4),
    ]
    yield 'velociraptor.call', 'Velociraptor calls its pack', [
        mix(clip('geese', a, a + 0.35, 0.62, 1.0, fade=(0.01, 0.15)), clip('crane', b, b + 0.4, 1.05, 0.7, 0.0, fade=(0.01, 0.15)), clip('raven', 5.7, 6.0, 0.6, 0.6, 0.0, fade=(0.01, 0.1)), drive=1.5, air=0.25, peak=0.8)
        for a, b in ((1.2, 9.3), (4.0, 10.1), (6.3, 11.7))
    ]
    yield 'velociraptor.bite', 'Velociraptor bites', [
        mix(clip('teeth', t, t + 0.25, 0.95, 1.0), clip('pods', a, a + 0.25, 1.0, 0.35, 0.02), clip('tiger', g, g + 0.4, 1.25, 0.4, 0.0, fade=(0.01, 0.2)), peak=0.7)
        for t, a, g in ((1.13, 0.15, 3.1), (2.93, 6.2, 9.2), (8.18, 8.15, 12.95))
    ]
    yield 'velociraptor.hurt', 'Velociraptor shrieks', [
        mix(clip('geese', a, a + 0.35, 0.8, 1.0, fade=(0.005, 0.2)), clip('eagle', b, b + 0.4, 0.5, 0.6, fade=(0.01, 0.2)), drive=1.5, peak=0.75) for a, b in ((2.2, 48.2), (5.2, 49.35), (7.4, 25.6))
    ]
    yield 'velociraptor.death', 'Velociraptor falls', [
        mix(clip('geese', 2.2, 2.9, 0.5, 1.0, 0.0, fade=(0.01, 0.7)), clip('eagle', 48.0, 49.0, 0.4, 0.5, 0.1, fade=(0.05, 1.2)), clip('bag', 12.77, 13.1, 0.9, 0.6, 0.7, high=2500), drive=1.2, peak=0.75),
    ]
    yield 'pteranodon.ambient', 'Pteranodon cries', [
        mix(clip('eagle', a, b, 0.42, 1.0, low=200, fade=(0.05, 0.6)), clip('crane', c, c + 0.8, 0.95, 0.4, 0.1, low=200, fade=(0.1, 0.4)), air=0.45, peak=0.6)
        for a, b, c in ((24.9, 25.9, 4.7), (48.0, 49.0, 6.1), (71.2, 72.3, 7.6))
    ]
    yield 'pteranodon.hurt', 'Pteranodon screeches', [
        mix(clip('eagle', a, a + 0.5, 0.55, 1.0, low=200, fade=(0.01, 0.2)), clip('geese', 4.0, 4.35, 0.9, 0.4, fade=(0.01, 0.2)), drive=1.3, peak=0.7) for a in (48.2, 49.3)
    ]
    yield 'spinosaurus.roar', 'Spinosaurus bellows', [          # an alligator's bellow under a lion, lower and wetter than the king
        mix(clip('gators', 15.55, 17.3, 0.5, 1.0, 0.0, high=500, fade=(0.1, 0.8)), clip('lion', 7.9, 10.0, 0.55, 0.8, 0.15, fade=(0.3, 1.0)),
            clip('mudpots', 2.0, 4.0, 0.7, 0.3, 0.2, high=900, fade=(0.3, 1.0)), drive=1.2, air=0.3, peak=0.8),
    ]
    yield 'spinosaurus.ambient', 'Spinosaurus rumbles', [
        mix(clip('gators', 27.4, 29.1, 0.52, 1.0, high=500, fade=(0.4, 1.0)), clip('snort', 0.2, 0.75, 0.5, 0.4, 0.6, high=1200, fade=(0.05, 0.4)), peak=0.55),
        mix(clip('alligator', 13.4, 16.2, 0.55, 0.9, high=600, fade=(0.4, 1.0)), peak=0.55),
    ]
    yield 'spinosaurus.hurt', 'Spinosaurus snarls', [
        mix(clip('alligator', 1.7, 2.6, 0.55, 1.0, fade=(0.02, 0.4)), clip('tiger', 3.05, 3.8, 0.62, 0.6, 0.03, fade=(0.02, 0.3)), drive=1.25, peak=0.75),
    ]
    yield 'spinosaurus.death', 'Spinosaurus falls', [
        mix(clip('gators', 9.8, 11.2, 0.45, 1.0, high=500, fade=(0.2, 1.4)), clip('body', 0.05, 1.5, 0.55, 1.1, 0.9, high=1500), air=0.3, peak=0.75),
    ]
    yield 'quetzalcoatlus.ambient', 'Quetzalcoatlus croaks', [      # a crane's call slowed right down, with a raven's croak in it
        mix(clip('crane', 4.7, 5.6, 0.6, 0.9, low=150, fade=(0.1, 0.5)), clip('raven', 5.8, 6.1, 0.7, 0.5, 0.1, low=150, fade=(0.02, 0.2)), air=0.45, peak=0.5),
        mix(clip('crane', 6.1, 7.1, 0.62, 0.9, low=150, fade=(0.1, 0.6)), air=0.45, peak=0.5),
    ]
    yield 'quetzalcoatlus.hurt', 'Quetzalcoatlus screeches', [
        mix(clip('raven', 3.99, 4.3, 0.75, 1.0, low=200, fade=(0.01, 0.15)), clip('geese', 4.0, 4.35, 0.7, 0.4, fade=(0.01, 0.2)), drive=1.2, peak=0.6),
    ]
    yield 'ichthyosaurus.ambient', 'Ichthyosaurus blows', [        # a quick breath as it breaks the surface
        mix(clip('snort', 0.2, 0.75, 0.95, 0.9, 0.0, high=2400, fade=(0.02, 0.3)), air=0.5, peak=0.35),
        mix(clip('snort', 4.85, 5.55, 1.0, 0.9, 0.0, high=2400, fade=(0.02, 0.35)), air=0.5, peak=0.32),
    ]
    yield 'ichthyosaurus.hurt', 'Ichthyosaurus squeals', [
        mix(clip('snort', 7.7, 8.4, 1.2, 0.8, fade=(0.01, 0.25)), clip('eagle', 48.2, 48.5, 0.8, 0.3, 0.02, low=400, fade=(0.01, 0.15)), peak=0.5),
    ]
    yield 'archelon.ambient', 'Archelon sighs', [                  # a slow hiss through a big shell
        mix(clip('alligator', 13.4, 16.2, 0.7, 0.6, high=1500, fade=(0.5, 1.0)), clip('snort', 0.2, 0.75, 0.45, 0.4, 0.3, high=900, fade=(0.1, 0.5)), air=0.5, peak=0.35),
    ]
    yield 'archelon.hurt', 'Archelon hisses', [
        mix(clip('alligator', 1.7, 2.6, 0.75, 1.0, fade=(0.02, 0.4)), peak=0.5),
    ]
    yield 'giant.step', 'Heavy footsteps', [
        mix(clip('log', a, a + 0.5, 0.7, 1.0, low=60, high=1200), clip('bag', b, b + 0.3, 0.75, 1.1, low=90, high=2500), clip('log', a, a + 0.5, 0.35, 0.7, high=200), drive=1.2, peak=0.85)
        for a, b in ((3.87, 17.87), (7.27, 21.22), (8.52, 1.22), (11.02, 28.82))
    ]
    yield 'giant.crash', 'Something heavy crashes', [
        mix(clip('log', 3.87, 4.5, 0.6, 1.0), clip('pods', a, b, 0.45, 0.6, 0.02), clip('body', 0.05, 1.4, 0.7, 0.8, 0.05, high=2500), drive=1.4, air=0.1)
        for a, b in ((12.2, 13.0), (22.2, 23.3))
    ]
    # --- the river swamp, the badlands and the canyon: quiet, like the compy, so a valley full of them is not a din
    yield 'sarcosuchus.ambient', 'Sarcosuchus rumbles', [         # a gator's bellow, slowed into the water
        mix(clip('gators', 27.4, 29.1, 0.5, 1.0, high=320, fade=(0.5, 1.0)), clip('mudpots', 2.0, 4.0, 0.7, 0.4, 0.3, high=700, fade=(0.4, 0.8)), air=0.3, peak=0.3),
        mix(clip('gators', 9.8, 11.2, 0.48, 1.0, high=320, fade=(0.4, 1.0)), air=0.3, peak=0.3),
    ]
    yield 'sarcosuchus.bite', 'Sarcosuchus snaps', [
        mix(clip('teeth', t, t + 0.25, 0.5, 1.1), clip('bag', d, d + 0.3, 0.6, 0.9, high=700), clip('mudpots', 2.0, 2.8, 1.2, 0.4, 0.05, high=1500, fade=(0.01, 0.4)), drive=1.2, peak=0.62)
        for t, d in ((1.13, 1.22), (2.93, 12.77))
    ]
    yield 'sarcosuchus.hurt', 'Sarcosuchus hisses', [
        mix(clip('alligator', 1.7, 2.6, 0.7, 1.0, fade=(0.02, 0.4)), peak=0.35),
        mix(clip('alligator', 13.4, 14.8, 0.72, 1.0, fade=(0.02, 0.4)), peak=0.35),
    ]
    yield 'sarcosuchus.death', 'Sarcosuchus dies', [
        mix(clip('gators', 33.1, 34.9, 0.45, 1.0, high=400, fade=(0.2, 1.4)), clip('body', 0.05, 1.4, 0.6, 0.7, 0.5, high=1500), air=0.2, peak=0.38),
    ]
    yield 'baryonyx.ambient', 'Baryonyx croons', [               # a crane's call down low, through a long snout
        mix(clip('crane', 4.7, 5.6, 0.5, 0.9, high=1100, fade=(0.15, 0.6)), clip('gators', 15.55, 16.5, 0.7, 0.4, 0.1, high=400, fade=(0.2, 0.5)), air=0.3, peak=0.3),
        mix(clip('cranes', 9.0, 10.2, 0.5, 0.9, high=1100, fade=(0.2, 0.7)), air=0.3, peak=0.3),
    ]
    yield 'baryonyx.warn', 'Baryonyx growls', [
        mix(clip('gators', 1.4, 2.85, 0.75, 1.0, high=900, fade=(0.05, 0.5)), clip('tiger', 26.1, 27.2, 0.9, 0.5, 0.1, fade=(0.05, 0.4)), drive=1.2, peak=0.3),
    ]
    yield 'baryonyx.hurt', 'Baryonyx yelps', [
        mix(clip('crane', a, a + 0.4, 0.62, 1.0, fade=(0.01, 0.2)), clip('tiger', 3.05, 3.5, 0.9, 0.5, fade=(0.02, 0.2)), drive=1.2, peak=0.3) for a in (9.2, 13.4)
    ]
    yield 'baryonyx.death', 'Baryonyx falls', [
        mix(clip('crane', 9.1, 10.4, 0.45, 1.0, fade=(0.05, 1.0)), clip('body', 0.05, 1.4, 0.75, 0.8, 0.7, high=2000), air=0.2, peak=0.4),
    ]
    yield 'protoceratops.ambient', 'Protoceratops grunts', [      # a pig, a little higher
        mix(clip('pig', 0.08, 0.52, 0.8, 1.0, high=1600, fade=(0.02, 0.2)), peak=0.3),
        mix(clip('pig', 0.95, 1.5, 0.8, 1.0, high=1600, fade=(0.05, 0.3)), peak=0.3),
    ]
    yield 'protoceratops.warn', 'Protoceratops squeals', [
        mix(clip('pig', 0.08, 0.52, 0.95, 1.0, fade=(0.01, 0.2)), clip('snort', 0.2, 0.75, 1.1, 0.7, 0.3), drive=1.2, peak=0.38),
    ]
    yield 'protoceratops.hurt', 'Protoceratops squeals', [
        mix(clip('pig', 0.08, 0.52, 1.1, 1.0, fade=(0.01, 0.2)), clip('cows', 20.45, 21.0, 1.1, 0.4, fade=(0.02, 0.2)), drive=1.2, peak=0.38),
    ]
    yield 'protoceratops.death', 'Protoceratops falls', [
        mix(clip('pig', 0.95, 1.5, 0.7, 1.0, fade=(0.05, 0.6)), clip('bag', 12.77, 13.1, 1.2, 0.6, 0.4, high=2500), peak=0.36),
    ]
    yield 'oviraptor.ambient', 'Oviraptor coos', [                # a goose talking to itself, low and soft
        mix(clip('geese', 3.1, 3.3, 0.7, 1.0, high=1800, fade=(0.02, 0.1)), clip('geese', 3.1, 3.3, 0.66, 0.8, 0.3, high=1800, fade=(0.02, 0.1)), peak=0.26),
        mix(clip('cranes', 9.1, 9.32, 0.8, 1.0, high=2000, fade=(0.02, 0.1)), peak=0.26),
    ]
    yield 'oviraptor.warn', 'Oviraptor honks', [
        mix(clip('geese', 2.2, 2.55, 0.85, 1.0, fade=(0.005, 0.15)), clip('raven', 3.9, 4.25, 1.2, 0.4, 0.02, fade=(0.01, 0.15)), drive=1.2, peak=0.36),
    ]
    yield 'oviraptor.hurt', 'Oviraptor squawks', [
        mix(clip('geese', a, a + 0.3, 1.0, 1.0, fade=(0.005, 0.15)), drive=1.2, peak=0.36) for a in (5.2, 7.4)
    ]
    yield 'oviraptor.death', 'Oviraptor falls', [
        mix(clip('geese', 2.2, 2.9, 0.7, 1.0, fade=(0.01, 0.5)), clip('bag', 12.77, 13.0, 1.4, 0.4, 0.4, high=3000), peak=0.34),
    ]
    yield 'dilophosaurus.ambient', 'Dilophosaurus trills', [      # a raven's croak drawn out, with a hiss under it
        mix(clip('raven', 5.8, 6.1, 0.6, 1.0, high=2200, fade=(0.02, 0.2)), clip('raven', 7.9, 8.2, 0.62, 0.8, 0.35, high=2200, fade=(0.02, 0.2)), peak=0.28),
        mix(clip('raven', 3.9, 4.25, 0.58, 1.0, high=2200, fade=(0.02, 0.2)), clip('alligator', 1.7, 2.3, 1.1, 0.25, 0.1, low=1500), peak=0.28),
    ]
    yield 'dilophosaurus.warn', 'Dilophosaurus hisses', [         # frill up: a long hiss and a rattle
        mix(clip('alligator', 1.7, 4.4, 0.95, 1.0, fade=(0.05, 0.5)), clip('raven', 5.7, 6.0, 0.7, 0.5, 0.15, fade=(0.02, 0.2)), peak=0.4),
    ]
    yield 'dilophosaurus.hurt', 'Dilophosaurus shrieks', [
        mix(clip('raven', a, a + 0.3, 0.8, 1.0, fade=(0.005, 0.15)), clip('eagle', 48.18, 48.5, 0.7, 0.4, fade=(0.01, 0.15)), drive=1.2, peak=0.38) for a in (5.8, 7.9)
    ]
    yield 'dilophosaurus.death', 'Dilophosaurus falls', [
        mix(clip('raven', 5.7, 6.1, 0.5, 1.0, fade=(0.01, 0.4)), clip('body', 0.05, 1.4, 0.9, 0.6, 0.3, high=2500), peak=0.36),
    ]
    yield 'pachycephalosaurus.ambient', 'Pachycephalosaurus grumbles', [   # a camel's grunt, softened
        mix(clip('camel', 1.5, 2.1, 0.9, 1.0, high=1500, fade=(0.02, 0.3)), peak=0.2),
        mix(clip('camel', 4.1, 4.7, 0.9, 1.0, high=1500, fade=(0.02, 0.3)), peak=0.2),
    ]
    yield 'pachycephalosaurus.warn', 'Pachycephalosaurus snorts', [
        mix(clip('snort', 4.85, 5.55, 0.85, 1.0), clip('camel', 2.2, 2.9, 0.8, 0.6, 0.15, fade=(0.02, 0.3)), drive=1.2, peak=0.4),
    ]
    yield 'pachycephalosaurus.hurt', 'Pachycephalosaurus bleats', [
        mix(clip('camel', a, b, 1.0, 1.0, fade=(0.01, 0.2)), clip('pig', 0.08, 0.4, 0.8, 0.4, fade=(0.01, 0.2)), drive=1.2, peak=0.26) for a, b in ((1.5, 2.0), (4.1, 4.6))
    ]
    yield 'pachycephalosaurus.death', 'Pachycephalosaurus falls', [
        mix(clip('camel', 1.4, 3.1, 0.7, 1.0, fade=(0.05, 1.0)), clip('body', 0.05, 1.4, 0.8, 0.7, 0.8, high=2200), peak=0.38),
    ]


def main():
    out = ASSETS / 'sounds'
    index, reel = {}, []
    lang_file = ASSETS / 'lang/en_us.json'
    lang = {k: v for k, v in json.loads(lang_file.read_text()).items() if not k.startswith('subtitles.')}
    for old in out.rglob('*.ogg'):
        old.unlink()
    for event, subtitle, variants in sounds():
        files = []
        for n, x in enumerate(variants, 1):
            x = x * MASTER * QUIETER.get(event, 1)
            name = event.replace('.', '/') + str(n)
            file = out / f'{name}.ogg'
            file.parent.mkdir(parents=True, exist_ok=True)
            sf.write(file, x, SR, format='OGG', subtype='VORBIS')
            files.append(f'dinosaurs:{name}')
            reel += [x, np.zeros(int(0.35 * SR))]
            spectrum = np.abs(np.fft.rfft(x)) ** 2
            centre = np.sum(np.fft.rfftfreq(len(x), 1 / SR) * spectrum) / spectrum.sum()
            print(f'{name:28} {len(x) / SR:4.1f}s  rms {20 * np.log10(np.sqrt(np.mean(x ** 2))):5.1f} dB  centre {centre:5.0f} Hz')
        index[event] = {'subtitle': f'subtitles.dinosaurs.{event}', 'sounds': files}
        lang[f'subtitles.dinosaurs.{event}'] = subtitle
        reel.append(np.zeros(int(0.5 * SR)))
    for event, x in airs():
        name = event.replace('.', '/')
        file = out / f'{name}.ogg'
        file.parent.mkdir(parents=True, exist_ok=True)
        sf.write(file, x, SR, format='OGG', subtype='VORBIS')
        index[event] = {'sounds': [{'name': f'dinosaurs:{name}', 'stream': True}]}
        print(f'{name:28} {len(x) / SR:4.1f}s  rms {20 * np.log10(np.sqrt(np.mean(x ** 2))):5.1f} dB  peak {20 * np.log10(np.abs(x).max()):5.1f}  seam {np.abs(x[0] - x[-1]).max():.4f}')
        reel += [x[:SR * 8].mean(axis=1), np.zeros(SR)]
    (ASSETS / 'sounds.json').write_text(json.dumps(index, indent=2) + '\n')
    lang_file.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + '\n')

    lines = ['Sound credits for Dinosaurs and More Dinosaurs', '',
             'Every sound is made from these recordings by real people, found on freesound.org, Wikimedia Commons and nps.gov (US National Park Service).',
             'Changes: cut, slowed down, filtered and layered. No AI-generated audio is used.', '']
    for number, path, title, author, licence in SOURCES.values():
        link = {PD: 'publicdomain/mark/1.0', CC0: 'publicdomain/zero/1.0', BY3: 'licenses/by/3.0', BY4: 'licenses/by/4.0'}[licence]
        page = (f'https://freesound.org/s/{number}/' if not isinstance(number, str) else f'https://www.nps.gov/{path}' if number.startswith('https:')
                else f'https://commons.wikimedia.org/wiki/File:{number}')
        lines.append(f'"{title}" by {author}, {licence} (https://creativecommons.org/{link}/)\n    {page}')
    (out / 'credits.txt').write_text('\n'.join(lines) + '\n')
    if len(sys.argv) > 1:
        sf.write(sys.argv[1], np.concatenate(reel), SR)


main()
