#!/usr/bin/env python3
"""Says which colour of Material 3 each colour of Telegram takes: assets/material.tokens, read by OwnMaterial.java.
The colours themselves are counted on the phone from one hue: black and white, the wallpaper's or chosen by hand.
Run from the repository root and commit the result. The look: docs/own/material.html."""
import colorsys, math, pathlib, re, sys

M = pathlib.Path('TMessagesProj/src/main')
KEYS = (M / 'java/org/telegram/ui/ActionBar/ThemeColors.java').read_text()
names = dict(re.findall(r'colorKeysMap\.put\(key_(\w+), "([^"]+)"\)', KEYS))
default = {names[k]: int(v, 16) for k, v in re.findall(r'defaultColors\[key_(\w+)\] = (0x[0-9a-fA-F]+)', KEYS) if k in names}
night = {k: int(v) & 0xffffffff for k, v in re.findall(r'^(\w+)=(-?\d+)$', (M / 'assets/night.attheme').read_text(errors='ignore'), re.M)}


def oklch(l, c, h):
    a, b = c * math.cos(math.radians(h)), c * math.sin(math.radians(h))
    L, M_, S = ((l + x * a + y * b) ** 3 for x, y in ((.3963377774, .2158037573), (-.1055613458, -.0638541728), (-.0894841775, -1.291485548)))
    rgb = (4.0767416621 * L - 3.3077115913 * M_ + .2309699292 * S, -1.2684380046 * L + 2.6097574011 * M_ - .3413193965 * S, -.0041960863 * L - .7034186147 * M_ + 1.707614701 * S)
    return 0xff000000 | sum(max(0, min(255, round(255 * (12.92 * x if x <= .0031308 else 1.055 * x ** (1 / 2.4) - .055 if x > 0 else 0)))) << s for x, s in zip(rgb, (16, 8, 0)))


# black and white is the first, the rest are checked too: see OwnMaterial.COLORS
SEEDS = [(0, 0), (265, .1), (145, .1), (75, .1), (355, .1), (305, .1)]
H = 0
# dark, light: lightness, share of the chroma, hue
ROLES = {
    'bg': ((.175, .18, H), (.945, .13, H)), 's1': ((.235, .2, H), (.99, .03, H)), 's2': ((.275, .25, H), (.97, .08, H)), 's3': ((.32, .3, H), (.905, .2, H)),
    'on': ((.93, .1, H), (.22, .15, H)), 'on2': ((.80, .2, H), (.43, .25, H)),
    'mu': ((.68, .25, H), (.5, .25, H)),
    'p': ((.83, 1, H), (.47, 1.3, H)), 'op': ((.27, 1, H), (1, 0, H)), 'pc': ((.40, 1.1, H), (.89, .7, H)), 'opc': ((.92, .5, H), (.3, 1, H)),
    'pf': ((.44, 1.1, H), (.47, 1.3, H)), 'sf': ((.44, .4, H), (.5, .45, H)), 'tf': ((.44, .8, H + 60), (.5, .9, H + 60)),
    'tc': ((.40, .8, H + 60), (.89, .6, H + 60)), 'otc': ((.92, .45, H + 60), (.32, .8, H + 60)),
}
values = {}
for h, c in SEEDS:
    for i, (m, e) in enumerate((('dark', 0xffffb4ab), ('light', 0xffba1a1a))):
        values[m, h] = {r: oklch(v[i][0], v[i][1] * c, v[i][2] + h) for r, v in ROLES.items()} | {'err': e}


def light(c):
    return (.2126 * (c >> 16 & 255) + .7152 * (c >> 8 & 255) + .0722 * (c & 255)) / 255


def colourful(c):
    _, l, s = colorsys.rgb_to_hls(*((c >> s & 255) / 255 for s in (16, 8, 0)))
    return s * (1 - abs(2 * l - 1)) > .3


KEEP = re.compile(r'voipgroup|premium|statistic|^color_|^code_|stories_circle|gift|[Ss]tar|Success|^chat_attach(?!ActiveTab|CheckBox)|wallet|[Aa]rticle|^chat_media|^chat_preview|sticker|[Ss]hadow|calls_callReceivedGreen')
ERROR = re.compile(r'[Rr]ed(?!dit)|[Ee]rror|[Dd]anger|draft')
FILL = re.compile(r'(Background|Pressed|badge|Badge|Unread|unread|Primary(In|Out)(Pressed)?$|Contact|inLoader|Checked$)')
NOT_FILL = re.compile(r'(Text\d*|Header|Icon|Line|Activated)$')
OUT = re.compile(r'^chat_out|^chat_message(Text|Link)Out|^chat_compact_out|ButtonPrimaryOut|DefaultInlineOut')

t = {}
for key in sorted(set(night) | {k for k, c in default.items() if c >> 24 and colourful(c)}):
    c = night.get(key, default.get(key))
    a, v = c >> 24, light(c)
    part = '' if a == 255 else f':{a:02x}'
    if KEEP.search(key):
        if key in night:
            t[key] = f'#{c:08x}'
    elif re.match(r'avatar_background', key):
        t[key] = ('pf', 'sf', 'tf')[sum(map(ord, re.sub(r'\d', '', key))) % 3]
    elif re.match(r'avatar_nameInMessage', key):
        t[key] = ('p', 'on2', 'otc')[sum(map(ord, key)) % 3]
    elif ERROR.search(key):
        t[key] = 'err' + part
    elif OUT.match(key):
        t[key] = 'opc' + (part if a != 255 else '' if v > .55 else ':c8')
    elif colourful(c):
        t[key] = ('pf' if FILL.search(key) and not NOT_FILL.search(key) and a == 255 else 'p') + part
    elif v < .25:
        t[key] = ('bg' if v < .05 else 's1' if v < .11 else 's2' if v < .14 else 's3') if a == 255 else f'#{c:08x}'
    elif a < 80:
        t[key] = 'on' + part
    else:
        t[key] = 'on' if v > .9 and a == 255 else 'on2'


def put(token, keys):
    for k in keys.split():
        assert k in names.values(), k
        t[k] = token


put('bg', 'windowBackgroundGray chat_wallpaper')
put('s1', 'windowBackgroundWhite actionBarDefault')
put('s2', 'dialogBackground chat_topPanelBackground')
put('s3', 'chat_messagePanelBackground glass_targetMainTopPanel dialogSearchBackground actionBarDefaultSubmenuBackground')
put('#00000000', 'divider chat_inBubbleShadow chat_outBubbleShadow chat_outBubbleGradient chat_outBubbleGradient2 chat_outBubbleGradient3 chat_wallpaper_gradient_to key_chat_wallpaper_gradient_to2 key_chat_wallpaper_gradient_to3')
put('pc', 'glass_targetMainTabs')
put('opc', 'glass_tabUnselected')
put('op', 'glass_tabSelected')
put('op', 'glass_tabSelectedText')
put('on', 'glass_defaultIcon glass_defaultText')
put('s2', 'chat_inBubble')
put('s3', 'chat_inBubbleSelected')
put('pc', 'chat_outBubble')
put('pc:b0', 'chat_outBubbleSelected')
put('opc', 'chat_messageTextOut chat_messageLinkOut')
put('p', 'chat_outLoader chat_outLoaderSelected chat_compact_outAccentIcon chat_messageLinkIn chat_inLoader chat_inLoaderSelected chat_msgIvButtonPrimaryOut chat_msgIvButtonPrimaryOutPressed')
put('op', 'chat_inMediaIcon chat_inMediaIconSelected chat_outMediaIcon chat_outMediaIconSelected chat_msgIvButtonPrimaryOutText')
put('opc:d0', 'chat_outTimeText chat_outTimeSelectedText chat_outSentCheck chat_outSentCheckSelected chat_outSentCheckRead chat_outSentCheckReadSelected chat_outSentClock chat_outSentClockSelected chat_outViews chat_outViewsSelected chat_outFileInfoText chat_outFileInfoSelectedText chat_outMenu chat_outMenuSelected chat_compact_outSecondaryText chat_compact_outTimeText')
put('opc:70', 'chat_outVoiceSeekbar chat_outVoiceSeekbarSelected chat_outAudioSeekbar chat_outAudioSeekbarSelected')
put('p', 'chat_outVoiceSeekbarFill chat_outAudioSeekbarFill')
put('on:78', 'chat_inVoiceSeekbar chat_inVoiceSeekbarSelected chat_inAudioSeekbar chat_inAudioSeekbarSelected')
put('p', 'chat_inVoiceSeekbarFill chat_inAudioSeekbarFill chats_unreadCounter featuredStickers_addButton chats_onlineCircle switchTrackChecked radioBackgroundChecked dialogRadioBackgroundChecked checkbox dialogRoundCheckBox checkboxSquareBackground dialogCheckboxSquareBackground chats_actionBackground')
put('p:d8', 'featuredStickers_addButtonPressed chats_actionPressedBackground')
put('op', 'chats_unreadCounterText featuredStickers_buttonText featuredStickers_buttonProgress chats_actionIcon checkboxCheck dialogRoundCheckBoxCheck checkboxSquareCheck dialogCheckboxSquareCheck chat_attachCheckBoxCheck dialogFloatingIcon')
put('mu', 'chats_unreadCounterMuted')
put('sf', 'avatar_backgroundArchived')
put('pf', 'chat_messagePanelSend chat_messagePanelVoiceBackground chat_goDownButtonCounterBackground')
put('on2', 'chat_messagePanelHint chat_inTimeText chat_inViews chat_inMenu chat_inFileInfoText')
put('#ffffffff', 'avatar_text')
put('on2', 'chat_serviceText chat_serviceLink chat_serviceIcon')
put('s3', 'chat_serviceBackground')
put('on:18', 'listSelectorSDK21')


def value(mode, token):
    if token[0] == '#':
        return int(token[1:], 16)
    name, _, a = token.partition(':')
    c = values[mode][name]
    return c & 0xffffff | int(a, 16) << 24 if a else c


def over(top, bottom):
    a = (top >> 24) / 255
    return [((top >> s & 255) * a + (bottom >> s & 255) * (1 - a)) / 255 for s in (16, 8, 0)]


def contrast(a, b):
    f = lambda c: sum(w * (x / 12.92 if x <= .04045 else ((x + .055) / 1.055) ** 2.4) for w, x in zip((.2126, .7152, .0722), c))
    x, y = sorted((f(a), f(b)), reverse=True)
    return (x + .05) / (y + .05)


bad = 0
pairs = [(k, 'chat_outBubble', 4) for k in t if OUT.match(k) and re.search('Text$|Views$|Menu$|Check|Instant$', k) and not re.search('Selected|MediaIcon|Primary|AccentIcon', k)]
pairs += [(k, 'chat_inBubble', 4) for k in t if re.match('chat_in.*(Text|Views|Menu|Instant)$', k) and 'Danger' not in k]
pairs += [(k, 'windowBackgroundWhite', 4) for k in t if re.match('windowBackgroundWhite.*Text\\d*$', k) and t[k][0] != '#'] + [(k, 'windowBackgroundWhite', 4) for k in t if re.match('chats_(name|message|date|menu)', k) and 'Background' not in k and 'Shadow' not in k]
pairs += [('chats_unreadCounterText', 'chats_unreadCounterMuted', 4.5), ('chats_unreadCounterText', 'chats_unreadCounter', 4.5), ('featuredStickers_buttonText', 'featuredStickers_addButton', 4.5), ('glass_tabSelected', 'chats_unreadCounter', 4.5), ('glass_tabUnselected', 'glass_targetMainTabs', 4.5),
          ('dialogTextBlack', 'dialogBackground', 7), ('actionBarDefaultTitle', 'actionBarDefault', 7), ('actionBarDefaultSubtitle', 'actionBarDefault', 4.5), ('chat_serviceText', 'chat_serviceBackground', 4.5), ('chats_actionIcon', 'chats_actionBackground', 4.5),
          ('avatar_text', 'avatar_backgroundBlue', 4), ('avatar_text', 'avatar_backgroundRed', 4), ('avatar_text', 'avatar_backgroundGreen', 4), ('avatar_text', 'chat_messagePanelSend', 4)]
for mode in values:
    for fg, bg, need in pairs:
        if fg not in t or bg not in t:
            continue
        b = value(mode, t[bg])
        got = contrast(over(value(mode, t[fg]), b), over(b, b))
        if got < need:
            bad += 1
            print(f'{mode}: {fg} ({t[fg]}) on {bg}: {got:.1f}, needs {need}')
head = [f'@{m} ' + ' '.join(f'{r}={v[i][0]:g},{v[i][1]:g},{v[i][2]:g}' for r, v in ROLES.items()) for i, m in enumerate(('dark', 'light'))]
(M / 'assets/material.tokens').write_text('\n'.join(head + [f'{k}={v}' for k, v in sorted(t.items())]) + '\n')
print(len(t), 'colours,', bad, 'hard to read')
sys.exit(bad > 0)
