#!/usr/bin/env python3
"""Draws every place where the official app shows the Telegram plane.
Needs: pip install cairocffi pillow. Run from the repository root."""
import io, math, pathlib
import cairocffi as cairo
from PIL import Image, ImageDraw

RES = pathlib.Path('TMessagesProj/src/main/res')
SA = pathlib.Path('TMessagesProj_AppStandalone/src/main/res')
SCALE = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}
WHITE = (1, 1, 1)


def draw(w, h, share, shape=None, color=WHITE, wide=1.0):
    """share: how much of the smaller side the mark takes; shape: black plate under it."""
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, w, h)
    c = cairo.Context(s)
    side = min(w, h)
    if shape:
        c.arc(w / 2, h / 2, side * .46, 0, 2 * math.pi)
        c.set_source_rgb(0, 0, 0)
        c.fill()
    c.translate(w / 2, h / 2)
    k = side * share / 54
    c.scale(k, k)
    c.set_source_rgb(*color)
    for angle in (35, -35):
        c.save()
        c.rotate(math.radians(angle))
        c.scale(25, 9.5)
        c.new_sub_path()
        c.arc(0, 0, 1, 0, 2 * math.pi)
        c.restore()
        c.set_line_width(3.4 * wide)
        c.stroke()
    for x, y, r in ((0, 0, 5.6), (-20.4, -9, 3.6)):
        c.arc(x, y, r * (1 + (wide - 1) / 2), 0, 2 * math.pi)
        c.fill()
    b = io.BytesIO()
    s.write_to_png(b)
    return Image.open(b).convert('RGBA')


def save(image, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, **({'lossless': True} if path.suffix == '.webp' else {}))


for name, k in SCALE.items():
    px = lambda dp: round(dp * k)
    save(draw(px(108), px(108), .48), RES / f'mipmap-{name}/icon_foreground_sa.png')
    plate = draw(px(48), px(48), .62, shape=True)
    for p in (SA / f'mipmap-{name}/ic_launcher_sa.png', RES / f'mipmap-{name}/ic_launcher.png',
              RES / f'mipmap-{name}/ic_launcher_round.png', RES / f'drawable-{name}/ic_launcher_dr.webp'):
        save(plate, p)
    if name != 'xxxhdpi':
        save(draw(px(24), px(24), .94, wide=1.25), RES / f'drawable-{name}/notification.webp')
        save(draw(px(82), px(74), .95), RES / f'drawable-{name}/intro_tg_plane.webp')


def vector(size, share, plate):
    k = size * share / 54
    ring = 'M -25,0 A 25,9.5 0 1 1 25,0 A 25,9.5 0 1 1 -25,0 Z'
    dot = lambda x, y, r: f'M {x - r},{y} a {r},{r} 0 1 1 {2 * r},0 a {r},{r} 0 1 1 {-2 * r},0 Z'
    rows = ['<?xml version="1.0" encoding="utf-8"?>', '<!-- Made by tools/own/icons.py -->',
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
            f'    android:width="{size}dp" android:height="{size}dp"',
            f'    android:viewportWidth="{size}" android:viewportHeight="{size}">']
    if plate:
        r = size * plate
        rows.append(f'    <path android:fillColor="#000000" android:pathData="M {size / 2 - r:g},{size / 2:g} '
                    f'a {r:g},{r:g} 0 1 1 {2 * r:g},0 a {r:g},{r:g} 0 1 1 {-2 * r:g},0 Z" />')
    rows.append(f'    <group android:translateX="{size / 2:g}" android:translateY="{size / 2:g}" '
                f'android:scaleX="{k:.4f}" android:scaleY="{k:.4f}">')
    for angle in (35, -35):
        rows.append(f'        <group android:rotation="{angle}"><path android:strokeColor="#FFFFFF" '
                    f'android:strokeWidth="3.4" android:pathData="{ring}" /></group>')
    for d in ((0, 0, 5.6), (-20.4, -9, 3.6)):
        rows.append(f'        <path android:fillColor="#FFFFFF" android:pathData="{dot(*d)}" />')
    return '\n'.join(rows + ['    </group>', '</vector>', ''])


(RES / 'drawable/icon_plane.xml').write_text(vector(108, .48, 0))
(RES / 'drawable/settings_atomic.xml').write_text(vector(24, .96, 0))
(RES / 'drawable/tg_splash_320.xml').write_text(vector(320, .36, .3))
(RES / 'drawable/icon_background_sa.xml').write_text('''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="#000000" />
</shape>
''')
ADAPTIVE = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/icon_background_sa" />
    <foreground android:drawable="@mipmap/icon_foreground_sa" />
    <monochrome android:drawable="@drawable/icon_plane" />
</adaptive-icon>
'''


def glass(px):
    """The message of glass: light goes through it, the edge shines, the atom is inside."""
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, px, px)
    c = cairo.Context(s)
    c.scale(px / 108, px / 108)
    c.translate(54, 54)
    c.scale(.265, .265)
    c.translate(-128, -124)

    def bubble():
        c.move_to(128, 38)
        for p in ((183, 38, 224, 74, 224, 120), (224, 166, 183, 202, 128, 202), (116, 202, 104, 200.2, 94, 197)):
            c.curve_to(*p)
        c.line_to(46, 218)
        c.line_to(59, 175)
        c.curve_to(42, 160, 32, 141, 32, 120)
        c.curve_to(32, 74, 73, 38, 128, 38)
        c.close_path()

    def paint(y0, y1, *stops):
        g = cairo.LinearGradient(0, y0, 0, y1)
        for at, alpha in stops:
            g.add_color_stop_rgba(at, 1, 1, 1, alpha)
        c.set_source(g)

    bubble()
    paint(38, 218, (0, .42), (.5, .16), (1, .26))
    c.fill()
    c.save()
    bubble()
    c.clip()
    bubble()  # the inner glow of a thick edge
    paint(38, 218, (0, .38), (.45, .10), (1, .24))
    c.set_line_width(26)
    c.stroke()
    bubble()
    paint(38, 218, (0, 1), (.4, .35), (.65, .3), (1, .85))
    c.set_line_width(9)
    c.stroke()
    c.restore()
    c.translate(34.5, 26.5)
    c.scale(.73, .73)
    c.set_source_rgb(1, 1, 1)
    for angle in (35, -35):
        c.save()
        c.translate(128, 128)
        c.rotate(math.radians(angle))
        c.scale(98, 36)
        c.new_sub_path()
        c.arc(0, 0, 1, 0, 2 * math.pi)
        c.restore()
        c.set_line_width(15)
        c.stroke()
    c.arc(128, 128, 25, 0, 2 * math.pi)
    c.fill()
    b = io.BytesIO()
    s.write_to_png(b)
    return Image.open(b).convert('RGBA')


def smoke(px):
    s = cairo.ImageSurface(cairo.FORMAT_RGB24, px, px)
    c = cairo.Context(s)
    c.set_source_rgb(.035, .035, .035)
    c.paint()
    for x, y, r, v in ((.85, .12, .75, .52), (.1, .9, .7, .40)):
        g = cairo.RadialGradient(px * x, px * y, 0, px * x, px * y, px * r)
        g.add_color_stop_rgba(0, 1, 1, 1, v)
        g.add_color_stop_rgba(.5, 1, 1, 1, v * .35)
        g.add_color_stop_rgba(1, 1, 1, 1, 0)
        c.set_source(g)
        c.paint()
    b = io.BytesIO()
    s.write_to_png(b)
    return Image.open(b).convert('RGBA')


save(smoke(432), RES / 'drawable-nodpi/icon_glass_background.webp')
for name, k in SCALE.items():
    save(glass(round(108 * k)), RES / f'mipmap-{name}/icon_glass_foreground.webp')
(RES / 'mipmap-anydpi-v26/ic_launcher_glass.xml').write_text(
    ADAPTIVE.replace('icon_background_sa', 'icon_glass_background').replace('icon_foreground_sa', 'icon_glass_foreground'))
for name, k in SCALE.items():  # before Android 8
    px = round(48 * k)
    both = Image.alpha_composite(smoke(432), glass(432)).crop((72, 72, 360, 360)).resize((px, px), Image.LANCZOS)
    mask = Image.new('L', (px * 4, px * 4))
    ImageDraw.Draw(mask).ellipse((0, 0, px * 4 - 1, px * 4 - 1), fill=255)
    both.putalpha(mask.resize((px, px), Image.LANCZOS))
    save(both, RES / f'mipmap-{name}/ic_launcher_glass.webp')
for p in ('ic_launcher', 'ic_launcher_round'):
    (RES / f'mipmap-anydpi-v26/{p}.xml').write_text(ADAPTIVE)
