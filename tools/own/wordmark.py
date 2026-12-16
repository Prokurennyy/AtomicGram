#!/usr/bin/env python3
"""Draws the name in the headers as outlines. usage: wordmark.py Onest-600.woff2 (pip install fonttools brotli)"""
import pathlib, sys
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen

font = TTFont(sys.argv[1])
glyphs, cmap, em = font.getGlyphSet(), font.getBestCmap(), font['head'].unitsPerEm
SIZE, BASE, HEIGHT = 63, 48, 66  # three units for one dp
x, pen = 1.0, SVGPathPen(glyphs, lambda v: f'{v:.1f}'.rstrip('0').rstrip('.'))
k = SIZE / em
for ch in 'AtomicGram':
    name = cmap[ord(ch)]
    glyphs[name].draw(TransformPen(pen, (k, 0, 0, -k, x, BASE)))
    x += glyphs[name].width * k - .6
w = round(x + 1)
xml = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- "AtomicGram", made by tools/own/wordmark.py -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{w / 3:.2f}dp" android:height="{HEIGHT // 3}dp"
    android:viewportWidth="{w}" android:viewportHeight="{HEIGHT}">
    <path android:fillColor="#FFFFFFFF" android:pathData="{pen.getCommands()}" />
</vector>
'''
for name in ('telegram_logo', 'telegram_logo_2'):
    pathlib.Path(f'TMessagesProj/src/main/res/drawable/{name}.xml').write_text(xml)
print(w / 3, 'dp')
