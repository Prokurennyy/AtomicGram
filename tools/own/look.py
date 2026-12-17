#!/usr/bin/env python3
"""Draws the look of AtomicGram: the icon in every size and the two themes.
Needs: pip install cairocffi pillow. Run from the repository root, commit the result.
The values come from the approved mock-up, docs/own/preview.html."""
import colorsys, io, math, pathlib, re, zipfile
import cairocffi as cairo
from PIL import Image

T = pathlib.Path('Telegram')
ART = T / 'Resources/art'

# ---- icon ----


def rounded(c, x, y, w, h, r):
    c.new_sub_path()
    for cx, cy, a in ((x + w - r, y + r, -90), (x + w - r, y + h - r, 0), (x + r, y + h - r, 90), (x + r, y + r, 180)):
        c.arc(cx, cy, r, math.radians(a), math.radians(a + 90))
    c.close_path()


def atom(c, color, width, core, electron=True):
    c.set_source_rgb(*color)
    for angle in (35, -35):
        c.save()
        c.translate(128, 128)
        c.rotate(math.radians(angle))
        c.scale(98, 36)
        c.new_sub_path()
        c.arc(0, 0, 1, 0, 2 * math.pi)
        c.restore()
        c.set_line_width(width)
        c.stroke()
    for x, y, r in ((128, 128, core), (48.5, 93, 13))[:1 + electron]:
        c.arc(x, y, r, 0, 2 * math.pi)
        c.fill()


def icon(size, kind='bubble', plate=True, margin=0.):
    """kind: bubble - ours; black - the mark of the Atom browser; white - the same inverted."""
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, size, size)
    c = cairo.Context(s)
    k = size / 256 * (1 - 2 * margin)
    c.translate(size * margin, size * margin)
    c.scale(k, k)
    dark, light = (10 / 255,) * 3, (1, 1, 1)
    if plate:
        rounded(c, 0, 0, 256, 256, 58)
        g = cairo.LinearGradient(0, 0, 0, 256)
        for at, v in ((0, 255), (1, 218)) if kind == 'white' else ((0, 28), (1, 5)):
            g.add_color_stop_rgb(at, v / 255, v / 255, v / 255)
        c.set_source(g)
        c.fill()
        rounded(c, 1.5, 1.5, 253, 253, 56.5)
        edge = (196 if kind == 'white' else 44) / 255
        c.set_source_rgb(edge, edge, edge)
        c.set_line_width(3)
        c.stroke()
    if kind != 'bubble':
        atom(c, dark if kind == 'white' else light, 13, 22)
    else:
        small = size <= 24
        c.move_to(128, 38)
        c.curve_to(183, 38, 224, 74, 224, 120)
        c.curve_to(224, 166, 183, 202, 128, 202)
        c.curve_to(116, 202, 104, 200.2, 94, 197)
        c.line_to(46, 218)
        c.line_to(59, 175)
        c.curve_to(42, 160, 32, 141, 32, 120)
        c.curve_to(32, 74, 73, 38, 128, 38)
        c.close_path()
        c.set_source_rgb(*light)
        c.fill()
        c.translate(34.5, 26.5)
        c.scale(.73, .73)
        # The thin orbits turn into grey noise in the tray, so they are thicker there.
        atom(c, dark, 22 if small else 15, 30 if small else 25, electron=False)
    b = io.BytesIO()
    s.write_to_png(b)
    return Image.open(b).convert('RGBA')


def save_icons():
    for size in (16, 32, 48, 64, 128, 256, 512):
        icon(size).save(ART / f'icon{size}.png')
        icon(size * 2).save(ART / f'icon{size}@2x.png')
    sizes = [16, 24, 32, 48, 64, 128, 256]
    images = [icon(s) for s in sizes]
    images[-1].save(ART / 'icon256.ico', sizes=[(s, s) for s in sizes], append_images=images[:-1])
    icon(1024, margin=.04).save(ART / 'icon_round512@2x.png')
    for name in ('logo_256', 'logo_256_no_margin', 'app_icon'):
        icon(256).save(ART / f'{name}.png')
    icon(512).save(ART / 'own_logo.png')
    icon(512, plate=False).save(ART / 'app_icon_glyph.png')
    for kind in ('white', 'black'):
        icon(512, kind).save(ART / f'app_icons/{kind}.png')
    for path in (T / 'Resources/uwp/AppX/Assets').rglob('*.png'):
        icon(Image.open(path).size[0]).save(path)


# ---- themes ----

PALETTE = T / 'lib_ui/ui/colors.palette'

# Dark to grey: where the night colours of Telegram go in our scale.
SCALE = [(0, 0), (.13, .039), (.15, .067), (.186, .086), (.22, .106), (.25, .133), (.35, .2), (.5, .5), (.6, .604), (1, .95)]

GROUPS = {
    # Surfaces.
    '#0a0a0a': 'windowBg windowShadowFgFallback dialogsBg topBarBg historyComposeAreaBg historyReplyBg historyComposeButtonBg historyPinnedBg '
               'introBg introCoverTopBg introCoverBottomBg introCoverIconsFg introCoverPlaneTrace introCoverPlaneInner introCoverPlaneOuter '
               'introCoverPlaneTop sideBarBg boxDividerBg mediaPlayerBg titleBg titleButtonBg titleButtonCloseBg titleBgActive '
               'titleButtonBgActive titleButtonCloseBgActive',
    '#111111': 'boxBg boxSearchBg contactsBg lightButtonBg mainMenuBg emojiPanBg emojiPanCategories searchedBarBg notificationBg historyUnreadBarBg callBarBgMuted',
    '#111111f2': 'emojiPanHeaderBg',
    '#131313': 'dialogsBgOver historyComposeButtonBgOver',
    '#161616': 'windowBgOver menuBg mainMenuCoverBg sideBarBgRipple',
    '#1a1a1a': 'contactsBgOver lightButtonBgOver msgInBg historyToDownBg filterInputInactiveBg filterInputActiveBg titleButtonBgOver titleButtonBgActiveOver tooltipBg botKbBg',
    '#1f1f1f': 'windowBgRipple dialogsRippleBg historyComposeButtonBgRipple callBarBg ' + ' '.join(f'settingsIconBg{i}' for i in (1, 2, 3, 4, 5, 6, 8)) + ' settingsIconBgArchive',
    '#222222': 'menuBgOver menuBgRipple menuSeparatorFg lightButtonBgRipple historyToDownBgOver botKbDownBg tooltipBorderFg',
    '#2a2a2a': 'historyToDownBgRipple mainMenuCloudBg',
    '#3a3a3a': 'filterInputBorderFg inputBorderFg msgInBgSelected msgServiceBgSelected sliderBgInactive mediaPlayerInactiveFg callBarMuteRipple historyPeerArchiveUserpicBg',
    '#ffffff17': 'shadowFg titleShadow',
    '#00000000': 'historyUnreadBarBorder msgInShadow msgInShadowSelected msgOutShadow msgOutShadowSelected',
    '#000000a0': 'layerBg',
    '#1f1f1ff2': 'toastBg importantTooltipBg',
    '#1a1a1ad9': 'msgServiceBg',
    # Text.
    '#f2f2f2': 'windowFg windowFgOver windowBoldFg windowBoldFgOver boxTextFg boxTitleFg contactsNameFg dialogsNameFg dialogsNameFgOver dialogsChatIconFg '
               'dialogsChatIconFgOver historyTextInFg historyFileNameInFg historyComposeAreaFg introTitleFg lightButtonFg lightButtonFgOver windowActiveTextFg '
               'menuIconFgOver msgInServiceFg historyUnreadBarFg contactsStatusFgOnline settingsIconFg botKbColor msgServiceFg callBarFg currencyFg '
               'boxTextFgGood profileAdminStartFg rankAdminFg ' + ' '.join(f'historyPeer{i}NameFg' for i in range(1, 9)),
    '#c8c8c8': 'dialogsTextFgService dialogsTextFgServiceOver msgInMonoFg tooltipFg callArrowFg historyCallArrowInFg',
    '#9a9a9a': 'titleButtonFg titleButtonFgActive titleButtonCloseFg titleButtonCloseFgActive windowSubTextFg dialogsTextFg contactsStatusFg contactsStatusFgOver membersAboutLimitFg introDescriptionFg menuIconFg dialogsMenuIconFg '
               'historyComposeIconFg emojiIconFg historyToDownFg msgInDateFg mediaInFg historyComposeAreaFgService sideBarTextFg sideBarIconFg emojiPanHeaderFg '
               'searchedBarFg placeholderFg boxTitleAdditionalFg historySendingInIconFg dialogsMentionIconFg rankUserFg',
    '#b4b4b4': 'windowSubTextFgOver dialogsTextFgOver',
    '#7d7d7d': 'dialogsDateFg dialogsDateFgOver menuSubmenuArrowFg placeholderFgActive',
    '#5a5a5a': 'checkboxFg menuFgDisabled msgWaveformInInactive',
    # White on black turns over: buttons, the open chat, our messages.
    '#f2f2f2 ': 'windowBgActive activeButtonBg activeLineFg sliderBgActive mediaPlayerActiveFg historySendIconFg historySendIconFgOver historyReplyIconFg '
                'dialogsBgActive dialogsUnreadBg dialogsUnreadBgOver dialogsOnlineBadgeFg dialogsVerifiedIconBg dialogsVerifiedIconBgOver dialogsSentIconFg '
                'dialogsSentIconFgOver dialogsVerifiedIconFgActive dialogsUnreadFgActive overviewCheckBgActive profileVerifiedCheckBg sideBarBgActive sideBarBadgeBg '
                'sideBarBadgeBgMutedActive msgOutBg msgFileInBg msgFileInBgSelected historyFileOutIconFg historyFileOutRadialFg historyFileOutIconFgSelected '
                'historyFileOutRadialFgSelected msgInReplyBarColor msgWaveformInActive msgFileThumbLinkInFg notificationSampleUserpicFg',
    '#ffffff': 'activeButtonBgOver msgFileInBgOver',
    '#d0d0d0': 'activeButtonBgRipple dialogsRippleBgActive msgOutBgSelected',
    '#0a0a0a ': 'windowFgActive activeButtonFg activeButtonFgOver dialogsNameFgActive dialogsChatIconFgActive dialogsVerifiedIconBgActive dialogsVerifiedIconFg '
                'dialogsVerifiedIconFgOver dialogsSentIconFgActive dialogsUnreadBgActive dialogsUnreadFg dialogsUnreadFgOver dialogsOnlineBadgeFgActive '
                'overviewCheckFgActive profileVerifiedCheckFg sideBarTextFgActive sideBarIconFgActive sideBarBadgeFg historyTextOutFg historyTextOutFgSelected '
                'historyFileNameOutFg historyFileNameOutFgSelected historyOutIconFg historyOutIconFgSelected msgOutServiceFg msgOutServiceFgSelected '
                'msgFileOutBg msgFileOutBgSelected historyFileInIconFg historyFileInRadialFg historyFileInIconFgSelected historyFileInRadialFgSelected '
                'msgOutReplyBarColor msgOutReplyBarSelColor msgWaveformOutActive msgWaveformOutActiveSelected msgFileThumbLinkOutFg msgFileThumbLinkOutFgSelected '
                'historyCallArrowOutFg historyCallArrowOutFgSelected',
    '#2e2e2e': 'msgOutMonoFg msgOutMonoFgSelected',
    '#4a4a4a': 'dialogsTextFgActive dialogsTextFgServiceActive activeButtonSecondaryFg activeButtonSecondaryFgOver msgOutDateFgSelected mediaOutFgSelected',
    '#5f5f5f': 'dialogsDateFgActive dialogsSendingIconFgActive msgOutDateFg mediaOutFg historySendingOutIconFg',
    '#8c8c8c': 'msgWaveformOutInactive msgWaveformOutInactiveSelected msgWaveformInInactiveSelected',
    '#8a8a8a': 'dialogsUnreadBgMuted dialogsUnreadBgMutedOver sideBarBadgeBgMuted sideBarBadgeBgActive',
    '#5c5c5c': 'dialogsUnreadBgMutedActive',
    '#5a5a5a87': 'msgDateImgBgSelected',
    '#ffffff2e': 'msgSelectOverlay overviewPhotoSelectOverlay',
    '#ffffff55': 'msgStickerOverlay',
    # The only colours: links have to look like links, red means danger.
    '#8ab8ff': 'historyLinkInFg historyLinkInFgSelected mediaviewTextLinkFg importantTooltipFgLink',
    '#0b57d0': 'historyLinkOutFg',
    '#084298': 'historyLinkOutFgSelected',
    '#c0392b': 'dialogsDraftFgActive dialogsScamFgActive',
}
PEERS = ['#6a6a6a', '#565656', '#707070', '#4c4c4c', '#606060', '#6e6e6e', '#525252', '#666666']

# They lie on photos, videos and calls, which are dark in both themes.
ON_MEDIA = re.compile(
    r'(mediaview|call|groupCall|wallet|youtube|videoPlay|photoCrop|photoEditor|stickerPan|stickerPreview|songCover|msgDateImg|radial|imageBg'
    r'|historySendingInverted|historyIconFgInverted|historyPeer\w*Userpic|historyPeer\w+Bg|trayCounter|toast|importantTooltip|layerBg|windowShadowFg$'
    r'|slideFadeOut|historyFileThumb|historyVideoMessage|historyForwardChoose|msgImgReplyBar|titleButtonCloseFg\w*Over|msgFile\d|overviewCheckBorder$|overviewCheckBg$'
    r'|mapPoint|premium|credits|outdated|boxDividerFg|settingsIcon)')


def parse(text):
    return dict(re.findall(r'^\s*(\w+):\s*([^;]+?)\s*;', text, re.M))


def resolve(theme, base):
    result = {}
    for key in base:
        value = theme.get(key, base[key])
        while not value.startswith('#'):
            name = value.split('|')[0].strip()
            value = name if name.startswith('#') else theme.get(name, base.get(name))
        result[key] = value.split('|')[0].strip().lower()
    return result


def split(color):
    r, g, b = (int(color[i:i + 2], 16) / 255 for i in (1, 3, 5))
    return colorsys.rgb_to_hls(r, g, b), color[7:]


def grey(v, alpha=''):
    return '#' + f'{round(max(0, min(1, v)) * 255):02x}' * 3 + alpha


def curve(points, v):
    for (a, x), (b, y) in zip(points, points[1:]):
        if v <= b:
            return x + (y - x) * (v - a) / (b - a)
    return points[-1][1]


def black(base):
    night = zipfile.ZipFile(ROOT_NIGHT).read('colors.tdesktop-theme').decode()
    result = {}
    for key, color in resolve(parse(night), base).items():
        (h, l, s), alpha = split(color)
        bluish = .42 < h < .70
        result[key] = grey(curve(SCALE, l), alpha) if s < .2 or bluish and not ON_MEDIA.match(key) else color
    for color, keys in GROUPS.items():
        for key in keys.split():
            assert key in base, key
            result[key] = color.strip()
    for i, color in enumerate(PEERS, 1):
        (_, l, _), _ = split(color)
        result[f'historyPeer{i}UserpicBg'] = grey(l + .02)
        result[f'historyPeer{i}UserpicBg2'] = grey(l - .06)
    result['historyPeerSavedMessagesBg'] = '#3a3a3a'
    result['historyPeerSavedMessagesBg2'] = '#2a2a2a'
    result['historyPeerUserpicFg'] = '#ffffff'
    return result


def white(dark):
    turn = [(0, 1), (.039, 1), (.067, 1), (.086, .965), (.102, .945), (.133, .9), (.23, .8), (.355, .62), (.49, .455), (.604, .4), (.78, .2), (.95, .039), (1, 0)]
    links = {'#8ab8ff': '#0b57d0', '#0b57d0': '#8ab8ff', '#c0392b': '#ff8a80', '#084298': '#a9caff'}
    result = {}
    for key, color in dark.items():
        (h, l, s), alpha = split(color)
        if ON_MEDIA.match(key) and key not in ('callBarBg', 'callBarBgMuted', 'callBarFg', 'callBarMuteRipple'):
            result[key] = color
        elif color in links:
            result[key] = links[color]
        elif s < .02:
            result[key] = grey(curve(turn, l), alpha)
        else:
            result[key] = color
    result['msgInBg'] = '#f0f0f0'
    result['historyLinkInFgSelected'] = '#084298'
    for key in ('dialogsDraftFg', 'dialogsDraftFgOver', 'dialogsScamFg', 'dialogsScamFgOver', 'attentionButtonFg', 'attentionButtonFgOver', 'boxTextFgError'):
        result[key] = '#d0233a'
    return result


# The night theme of Telegram, only the list of what is dark and what is light.
ROOT_NIGHT = pathlib.Path('tools/own/data/night-telegram.zip')


def save_theme(path, colors, base, title):
    lines = [f'// {title}, made by tools/own/look.py. Do not edit by hand.'] + [f'{k}: {colors[k]};' for k in base]
    tile = io.BytesIO()
    Image.new('RGB', (64, 64), colors['windowBg']).save(tile, 'PNG')
    with zipfile.ZipFile(path, 'w', zipfile.ZIP_DEFLATED) as z:
        for name, data in (('colors.tdesktop-theme', '\n'.join(lines) + '\n'), ('tiled.png', tile.getvalue())):
            z.writestr(zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0)), data, zipfile.ZIP_DEFLATED)


def save_themes():
    base = parse(PALETTE.read_text())
    dark = black(base)
    save_theme(T / 'Resources/night.tdesktop-theme', dark, base, 'AtomicGram black')
    save_theme(T / 'Resources/day-blue.tdesktop-theme', white(dark), base, 'AtomicGram white')
    return dark, white(dark)


if __name__ == '__main__':
    save_icons()
    save_themes()
