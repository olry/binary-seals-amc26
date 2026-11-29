#!/usr/bin/env python3
"""
Generates the two sponsor items from the Figma: the Tuque de Montréal (hat, Ville de Montréal rosace on its cuff)
and the Parapluie Intact (accessory, held over the shoulder, Intact logo on the canopy). For each: the wardrobe
tile, its silhouette, and the item worn on the mascot (the tuque also in the moose cut).
Run from the repo root:  python3 tools/avatar/make_sponsor_items.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from make_worn_clothes import HEADS, OUT, ell, f, path  # noqa: E402
from make_hoodies import AAPT, ANDROID, logo, logo_group  # noqa: E402

GREY = '#C4C4C4'
ROSACE = logo('mtl.xml', (372.5, 3.0, 472.8, 103.2), drop=lambda d: False, recolor={})
INTACT = logo('intact.xml', (155.42, 0, 397.13, 105.23), drop=lambda d: d.startswith('m0,'))


def rosace_only(box):
    """The Montréal logo's rosace alone (its wordmark path dropped)."""
    lg = dict(ROSACE)
    lg['drop'] = lambda d: not d.startswith(ROSACE_START)
    return logo_group(lg, box)


def _rosace_start():
    import xml.etree.ElementTree as ET
    root = ET.parse(os.path.join(os.path.dirname(__file__), 'logos', 'mtl.xml')).getroot()
    for p in root:
        if (p.get(f'{{{ANDROID}}}fillColor') or '').lower() == '#e00000':
            return p.get(f'{{{ANDROID}}}pathData')[:12]


ROSACE_START = _rosace_start()


def tuque(silhouette=False):
    """The tuque in the Figma's 110px mascot box ("tuque-montreal-portee", already lifted 3.3px)."""
    c = (lambda col: GREY) if silhouette else (lambda col: col)
    ink = GREY if silhouette else '#000000'
    out = [
        path('M14.75,37.5 C14.75,13 31,5.5 55,5.5 C79,5.5 95.25,13 95.25,37.5 Z', fill=c('#E4253A'), stroke=ink, width=1.65),
    ]
    if not silhouette:
        out += [path(f'M{x},{y0} V{y1}', stroke='#B71C2C', width=1.375, alpha=0.75)
                for x, y0, y1 in ((55, 7.7, 36.3), (40.7, 8.3, 36.3), (69.3, 8.3, 36.3), (28.6, 12.1, 35.2), (81.4, 12.1, 35.2))]
        out.append(path('M18.7,21.5 Q55,16.5 92.4,21.5', stroke='#FFFFFF', width=2.2))
    out.append(path('M16.1,31.9 H93.9 a4,4 0 0,1 4,4 V42.7 a4,4 0 0,1 -4,4 H16.1 a4,4 0 0,1 -4,-4 V35.9 a4,4 0 0,1 4,-4 Z',
                    fill=c('#B71C2C'), stroke=ink, width=1.65))
    if not silhouette:
        for x in (18.7, 24.2, 29.7, 35.2, 40.7, 69.3, 74.8, 80.3, 85.8, 91.3):
            out.append(path(f'M{f(x)},35.5 V43.5', stroke='#D8475A', width=1.1))
    out.append(path('M48.4,34.1 h13.2 v13.2 h-13.2 Z', fill='#FFFFFF' if not silhouette else GREY, stroke=ink, width=1.375))
    if not silhouette:
        out.append(rosace_only((50.3, 36, 59.7, 45.4)))
    out.append(path(ell(54.8, 4.8, 9.1, 8.3), fill='#FFFFFF' if not silhouette else GREY, stroke=ink, width=1.65))
    return ''.join(out)


def worn_tuque(head):
    """The Figma tuque mapped from its 110px mascot (head top 18.7, half-width 40.7) onto this head's crown."""
    cx, cy, rx, ry = head
    s = rx / 40.7
    top = cy - ry
    # a few px higher than the Figma, so the cuff sits on the brow and clears the eyes
    t = f' android:translateX="{f(cx - 55 * s)}" android:translateY="{f(top - 18.7 * s - 4)}" android:scaleX="{f(s)}" android:scaleY="{f(s)}"'
    return f'<group{t}>' + tuque() + '</group>'


def umbrella(silhouette=False, drops=False):
    """"parapluie-intact" in the Figma's 104px box: red canopy, white middle panel with the Intact logo, J handle."""
    red, white, ink = (GREY, GREY, GREY) if silhouette else ('#C8102E', '#FFFFFF', '#000000')
    scallops = 'Q87.1,47 75.4,53.7 Q63.7,47 52,53.7 Q40.3,47 28.6,53.7 Q16.9,47 5.2,53.7'
    out = [
        path('M52,10.4 V3.5', stroke=ink, width=2.6),
        path('M52,53.7 V86 a6.5,6.5 0 0,1 -13,0', stroke=ink, width=3.47),
        path(f'M5.2,53.7 C5.2,26 26,10.4 52,10.4 C78,10.4 98.8,26 98.8,53.7 {scallops} Z', fill=red, stroke=ink, width=2.6),
        path('M28.6,53.7 C31,28 41,10.4 52,10.4 C63,10.4 73,28 75.4,53.7 Q63.7,47 52,53.7 Q40.3,47 28.6,53.7 Z', fill=white, stroke=ink, width=2.6),
    ]
    if not silhouette:
        out.append(logo_group(INTACT, (36.4, 32.9, 67.6, 46.8)))
    if drops:
        drop = 'M{x},{y} q-2.6,4.2 -2.6,6.2 a2.6,2.6 0 0,0 5.2,0 q0,-2 -2.6,-6.2 Z'
        for x, y in ((19.9, 60.7), (84.1, 65.9)):
            out.append(path(drop.format(x=x, y=y), fill=GREY if silhouette else '#7CC6E8', stroke=ink, width=1.73))
    return ''.join(out)


def worn_umbrella():
    """"parapluie-intact-tenu": the 104px umbrella rotated 34° over the mascot's shoulder, as in the Figma 160px frame."""
    # Carried behind the animal (ItemArt.behind): the canopy shows over its right shoulder, the shaft hides behind the head
    return ('<group android:translateX="76" android:translateY="-2" android:pivotX="52" android:pivotY="32" '
            'android:rotation="30" android:scaleX="0.85" android:scaleY="0.85">' + umbrella() + '</group>')


def vector(name, body, w=160, h=160):
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            f'<!-- "{name}": generated by tools/avatar/make_sponsor_items.py. Edit the script, not this file. -->\n'
            f'<vector xmlns:android="{ANDROID}" xmlns:aapt="{AAPT}" android:width="{w}dp" android:height="{h}dp" '
            f'android:viewportWidth="{w}" android:viewportHeight="{h}">' + body + '</vector>\n')


def tile(body, top, bottom, width):
    """Centers a drawing (spanning [top, bottom] and [0, width]) in the wardrobe's 110x92 tile."""
    s = min(84 / (bottom - top), 100 / width)
    t = f' android:translateX="{f((110 - width * s) / 2)}" android:translateY="{f((92 - (bottom - top) * s) / 2 - top * s)}" android:scaleX="{f(s)}" android:scaleY="{f(s)}"'
    return f'<group{t}>' + body + '</group>'


def write(name, xml):
    open(os.path.join(OUT, name + '.xml'), 'w').write(xml)


if __name__ == '__main__':
    for head_name, head in HEADS.items():
        suffix = '' if head_name == 'round' else '_' + head_name
        write(f'avatar_wear_tuque_montreal{suffix}', vector(f'avatar_wear_tuque_montreal{suffix}', worn_tuque(head)))
    write('clothing_tuque_montreal', vector('clothing_tuque_montreal', tile(tuque(), -3.5, 47.5, 110), 110, 92))
    write('clothing_tuque_montreal_silhouette', vector('clothing_tuque_montreal_silhouette', tile(tuque(True), -3.5, 47.5, 110), 110, 92))
    write('avatar_wear_parapluie_intact', vector('avatar_wear_parapluie_intact', worn_umbrella()))
    write('clothing_parapluie_intact', vector('clothing_parapluie_intact', tile(umbrella(drops=True), 2, 94, 104), 110, 92))
    write('clothing_parapluie_intact_silhouette', vector('clothing_parapluie_intact_silhouette', tile(umbrella(True, drops=True), 2, 94, 104), 110, 92))
    print('ok')
