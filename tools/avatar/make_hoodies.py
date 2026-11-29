#!/usr/bin/env python3
"""
Generates the hackathon hoodies (Ville de Montréal, AMC 2026, Intact, ÉTS, Red Bull): for each, the wardrobe tile, its locked
silhouette, and the hoodie as worn on the mascot (round head and moose cut), all as vector drawables.

Sponsor hoodies carry the sponsors' real logos (tools/avatar/logos/, see its README), fitted into the chest print
area. The AMC print is text: glyph outlines from the app's own Instrument Sans SemiBold, so it stays crisp. Reuses the fitted hoodie of make_worn_clothes.py for the worn version.
Needs fonttools (pip install fonttools). Run from the repo root:  python3 tools/avatar/make_hoodies.py
"""
import os
import re
import sys
import xml.etree.ElementTree as ET

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

sys.path.insert(0, os.path.dirname(__file__))
from make_worn_clothes import HEADS, OUT, ell, f, neck, path, top, vector  # noqa: E402

FONT = TTFont(os.path.join(os.path.dirname(__file__), '..', '..', 'app', 'src', 'main', 'res', 'font', 'instrument_sans_semibold.ttf'))
GLYPHS = FONT.getGlyphSet()
CMAP = FONT.getBestCmap()
UPM = FONT['head'].unitsPerEm
CAP = FONT['OS/2'].sCapHeight or 0.7 * UPM


def text_path(text, cx, top_y, height, max_width, tracking=0.04):
    """[text] as one path, centered on [cx], its capitals [height] tall from [top_y], shrunk to fit [max_width]."""
    names = [CMAP[ord(c)] for c in text]
    track = tracking * UPM
    width = sum(GLYPHS[n].width for n in names) + track * (len(names) - 1)
    scale = min(height / CAP, max_width / width)
    x = cx - width * scale / 2
    base = top_y + CAP * scale
    pen = SVGPathPen(GLYPHS, ntos=lambda v: f(v))
    for n in names:
        # font units are y-up: flip, scale, and move to the baseline
        GLYPHS[n].draw(TransformPen(pen, (scale, 0, 0, -scale, x, base)))
        x += (GLYPHS[n].width + track) * scale
    return pen.getCommands()


ANDROID = 'http://schemas.android.com/apk/res/android'
AAPT = 'http://schemas.android.com/aapt'
ET.register_namespace('android', ANDROID)
ET.register_namespace('aapt', AAPT)
LOGOS = os.path.join(os.path.dirname(__file__), 'logos')


def logo(file, crop, drop=lambda d: False, recolor=None):
    """A logo from logos/[file]: its [crop] box (viewport units), minus paths whose pathData matches [drop], recolored."""
    return dict(file=file, crop=crop, drop=drop, recolor={k.lower(): v for k, v in (recolor or {}).items()})


# id -> body, hood/cuffs, and the chest print: a sponsor [logo], or text [lines] [(text, color, cap height)].
HOODIES = {
    # Ville de Montréal: the rosace and wordmark in white on the city's red
    'mtl': dict(body='#E00000', trim='#B30000', logo=logo('mtl.xml', (0, 0, 475.82, 106.17), recolor={'#231f20': '#FFFFFF', '#e00000': '#FFFFFF'})),
    'amc': dict(body='#161616', trim='#2A2A2A', lines=[('AMC', '#FC5F21', 1.0), ('2026', '#FFFFFF', 0.42)]),
    # Intact: the bracketed wordmark as is (the file's three stripes on the left dropped)
    'intact': dict(body='#F2F2F2', trim='#DADADA', edge='#9A9A9A', logo=logo('intact.xml', (155.42, 0, 397.13, 105.23), drop=lambda d: d.startswith('m0,'))),
    # ÉTS: the letters and their orbit, on a hoodie of the logo's own red instead of its square
    'ets': dict(body='#E4022C', trim='#B8001F', logo=logo('ets.xml', (14, 38, 130, 100), drop=lambda d: d.startswith('M0,144.2'))),
    # Red Bull: wordmark, bulls and sun on navy ("ENERGY DRINK" under them would be too small to read on a chest)
    'redbull': dict(body='#13234A', trim='#0B1631', logo=logo('redbull.xml', (0, 0, 380.2, 178))),
}


def logo_group(lg, box):
    """The logo scaled to fit [box] (x0, y0, x1, y1) and centered in it, as a <group>."""
    root = ET.parse(os.path.join(LOGOS, lg['file'])).getroot()
    cx0, cy0, cx1, cy1 = lg['crop']
    bx0, by0, bx1, by1 = box
    scale = min((bx1 - bx0) / (cx1 - cx0), (by1 - by0) / (cy1 - cy0))
    tx = bx0 + ((bx1 - bx0) - (cx1 - cx0) * scale) / 2 - cx0 * scale
    ty = by0 + ((by1 - by0) - (cy1 - cy0) * scale) / 2 - cy0 * scale
    kept = []
    for child in root:
        if lg['drop'](child.get(f'{{{ANDROID}}}pathData') or ''):
            continue
        for el in child.iter():
            for attr in (f'{{{ANDROID}}}fillColor', f'{{{ANDROID}}}color'):
                color = el.get(attr)
                if color and color.lower()[-7:] in lg['recolor']:
                    el.set(attr, lg['recolor'][color.lower()[-7:]])
        xml = ET.tostring(child, encoding='unicode')
        kept.append(re.sub(r'\s+xmlns:(android|aapt)="[^"]*"', '', xml))
    return (f'<group android:translateX="{f(tx)}" android:translateY="{f(ty)}" android:scaleX="{f(scale)}" '
            f'android:scaleY="{f(scale)}">' + ''.join(kept) + '</group>')


def chest_print(h, cx, box, text_top, cap, text_width, gap):
    if 'logo' in h:
        return [logo_group(h['logo'], box)]
    return print_paths(h['lines'], cx, text_top, cap, text_width, gap)


def with_aapt(xml):
    """Logos with gradients (ÉTS's orbit) use aapt:attr, so the root declares that namespace too."""
    return xml.replace(f'xmlns:android="{ANDROID}"', f'xmlns:android="{ANDROID}" xmlns:aapt="{AAPT}"', 1)


def print_paths(lines, cx, top_y, cap, max_width, gap):
    out, y = [], top_y
    for text, color, rel in lines:
        h = cap * rel
        out.append(path(text_path(text, cx, y, h, max_width), fill=color))
        y += h + gap
    return out


def worn(head, h):
    """The fitted hoodie of make_worn_clothes, with the print on the chest instead of the pocket."""
    return top(head, h['body'], lambda _: chest_print(h, 80, (59, 127.2, 101, 146), 128.5, 7.2, 40, 1.6),
               cuff=h['trim'], collar=lambda hd: neck(hd, h['trim'], 0, 4.6) + [
                   path('M75,120.5 V125.5', stroke='#E6E5AC', width=1.3),
                   path('M85,120.5 V125.5', stroke='#E6E5AC', width=1.3),
               ], edge=h.get('edge', '#000000'), edge_alpha=0.3)


BODY = 'M36.21,11.17 L55,16.3 L73.79,11.17 L101.97,22.17 L101.97,71.3 L86.94,71.3 L86,36.84 L86,84.5 L24,84.5 L24,36.84 L23.06,71.3 L8.03,71.3 L8.03,22.17 Z'
HOOD = 'M36.61,25.83 a18.39,17.88 0 0,1 36.78,0 Z'
CUFFS = ['M8.03,66.5 H23.2 V71.3 H8.03 Z', 'M86.8,66.5 H101.97 V71.3 H86.8 Z']
WAIST = 'M24,79.5 H86 V84.5 H24 Z'


def tile(h, silhouette=False):
    """Wardrobe tile in the Figma's 110x92 box, drawn like clothing_hoodie.xml."""
    grey = '#C4C4C4'
    body, trim = (grey, grey) if silhouette else (h['body'], h['trim'])
    stroke = grey if silhouette else '#000000'
    shapes = [
        path(BODY, fill=body, stroke=stroke, width=2.75),
        *[path(c, fill=trim) for c in CUFFS + [WAIST]],
        path(BODY, stroke=stroke, width=2.75),
        path(HOOD, fill=trim, stroke=stroke, width=2.75),
        path('M49,25.8 V33', stroke=grey if silhouette else '#E6E5AC', width=1.6),
        path('M61,25.8 V33', stroke=grey if silhouette else '#E6E5AC', width=1.6),
    ]
    if not silhouette:
        shapes += chest_print(h, 55, (30, 39, 80, 76), 44, 12, 42, 2.6)
    name = 'clothing_hoodie_' + h['id'] + ('_silhouette' if silhouette else '')
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            f'<!-- "{name}": generated by tools/avatar/make_hoodies.py. Edit the script, not this file. -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="110dp" android:height="92dp" '
            'android:viewportWidth="110" android:viewportHeight="92">' + ''.join(shapes) + '</vector>\n')


if __name__ == '__main__':
    for hid, h in HOODIES.items():
        h['id'] = hid
        for head_name, head in HEADS.items():
            suffix = '' if head_name == 'round' else '_' + head_name
            fname = f'avatar_wear_hoodie_{hid}{suffix}'
            open(os.path.join(OUT, fname + '.xml'), 'w').write(with_aapt(vector(fname, worn(head, h)).replace('make_worn_clothes', 'make_hoodies')))
        open(os.path.join(OUT, f'clothing_hoodie_{hid}.xml'), 'w').write(with_aapt(tile(h)))
        open(os.path.join(OUT, f'clothing_hoodie_{hid}_silhouette.xml'), 'w').write(tile(h, silhouette=True))
    print('ok')
