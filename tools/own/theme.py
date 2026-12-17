#!/usr/bin/env python3
"""Makes the theme of AtomicGram, black glass, out of the night theme of Telegram.
Run from the repository root and commit the result. Look at it in docs/own/glass.html first."""
import colorsys, pathlib, re, sys

M = pathlib.Path('TMessagesProj/src/main')
KEYS = (M / 'java/org/telegram/ui/ActionBar/ThemeColors.java').read_text()
names = dict(re.findall(r'colorKeysMap\.put\(key_(\w+), "([^"]+)"\)', KEYS))
default = {names[k]: int(v, 16) for k, v in re.findall(r'defaultColors\[key_(\w+)\] = (0x[0-9a-fA-F]+)', KEYS) if k in names}
night = {k: int(v) & 0xffffffff for k, v in re.findall(r'^(\w+)=(-?\d+)$', (M / 'assets/night.attheme').read_text(errors='ignore'), re.M)}


def rgb(c):
    return [(c >> s & 255) / 255 for s in (16, 8, 0)]


def light(c):
    r, g, b = rgb(c)
    return .2126 * r + .7152 * g + .0722 * b


def colourful(c):
    _, l, s = colorsys.rgb_to_hls(*rgb(c))
    return s * (1 - abs(2 * l - 1)) > .3


def grey(v, like=0xff000000):
    v = max(0, min(255, round(v * 255)))
    return (like & 0xff000000) | v << 16 | v << 8 | v


# Statuses, calls, charts and stars keep their colours: there the colour is the meaning.
KEEP = re.compile(r'[Rr]ed(?!dit)|[Ee]rror|[Dd]anger|draft|voipgroup|premium|statistic|^color_|^code_|stories_circle|gift|[Ss]tar|Success|^chat_attach(?!ActiveTab|CheckBox)|wallet|table_|Selected?Overlay|[Aa]rticle')
# White or the old blue with white signs on it: a grey both can live with.
FILL = re.compile(r'(Background|Pressed|badge|Badge|Unread|unread|Primary(In|Out)(Pressed)?$|Contact|inLoader|Checked$)')
NOT_FILL = re.compile(r'(Text\d*|Header|Icon|Line|Activated)$')
OUT = re.compile(r'^chat_out|^chat_message(Text|Link)Out|^chat_compact_out|ButtonPrimaryOut|DefaultInlineOut')

theme = {}
for key in sorted(set(night) | {k for k, c in default.items() if c >> 24 and colourful(c)}):
    c = night.get(key, default.get(key))
    if KEEP.search(key):
        if key in night:
            theme[key] = c
        continue
    v = light(c)
    if OUT.match(key):  # our messages are glass too, with white text
        theme[key] = grey(.95 if v > .55 else .72, c) if c >> 24 == 255 else grey(1, c)
    elif re.match(r'avatar_background', key):
        theme[key] = grey(.26 + v * .22, c)
    elif re.match(r'avatar_nameInMessage', key):
        theme[key] = grey(.80 + v * .15, c)
    elif colourful(c):
        theme[key] = grey(.40 if FILL.search(key) and not NOT_FILL.search(key) and c >> 24 == 255 else .93, c)
    elif v < .25 and c >> 24 == 255:  # surfaces get darker, their order stays
        theme[key] = grey(max(0, v * .95 - .035), c)
    else:
        a = c >> 24
        if v > .5 and .3 < a / 255 < .6 and re.search('Text|Subtitle|Menu|Views|Hint|Date', key):
            c = min(255, round(a * 1.15)) << 24  # grey text is a bit brighter on black
        theme[key] = grey(v, c)


def put(value, keys):
    for k in keys.split():
        assert k in names.values(), k
        theme[k] = value


put(0xff0e0e0e, 'windowBackgroundWhite')
put(0xff0a0a0a, 'chat_wallpaper actionBarDefault')
put(0xff000000, 'windowBackgroundGray')
put(0xff151515, 'dialogBackground chat_messagePanelBackground chat_topPanelBackground glass_targetMainTabs glass_targetMainTopPanel actionBarDefaultSubmenuBackground')
put(0xffe6e6e6, 'glass_defaultIcon glass_defaultText glass_tabUnselected')
put(0xffffffff, 'glass_tabSelected glass_tabSelectedText')
# Their messages are light glass: the wallpaper shows through a little, the text stays readable.
put(0x4d0c0c0c, 'chat_inBubble')
put(0x99404040, 'chat_inBubbleSelected')
put(0x00000000, 'chat_inBubbleShadow chat_outBubbleShadow')
put(0x4d1c1c1c, 'chat_outBubble')
put(0x99505050, 'chat_outBubbleSelected')
put(0x00000000, 'chat_outBubbleGradient chat_outBubbleGradient2 chat_outBubbleGradient3')
put(0xffffffff, 'chat_messageTextOut')
put(0xff8a8a8a, 'chat_outLoader chat_outLoaderSelected')
put(0xffffffff, 'chat_outMediaIcon chat_outMediaIconSelected chat_msgIvButtonPrimaryOutText')
put(0xffa9cbff, 'chat_messageLinkOut')
put(0xff8ab8ff, 'chat_messageLinkIn windowBackgroundWhiteLinkText dialogTextLink')
put(0xffd2d2d2, 'chat_outTimeText chat_outTimeSelectedText chat_outSentCheck chat_outSentCheckSelected chat_outSentCheckRead chat_outSentCheckReadSelected chat_outSentClock chat_outSentClockSelected chat_outViews chat_outViewsSelected chat_outFileInfoText chat_outFileInfoSelectedText chat_outMenu chat_outMenuSelected')
put(0xd0ffffff, 'chat_compact_outSecondaryText chat_compact_outTimeText')
# Voice messages: what has been played has to differ from the rest.
put(0xfff2f2f2, 'chat_inVoiceSeekbarFill chat_inAudioSeekbarFill')
put(0xff8a8a8a, 'chat_inVoiceSeekbar chat_inVoiceSeekbarSelected chat_inAudioSeekbar chat_inAudioSeekbarSelected')
put(0xffffffff, 'chat_outVoiceSeekbarFill chat_outAudioSeekbarFill')
put(0xffa6a6a6, 'chat_outVoiceSeekbar chat_outVoiceSeekbarSelected chat_outAudioSeekbar chat_outAudioSeekbarSelected')
put(0xff707070, 'chat_inLoader chat_inLoaderSelected')
put(0xffbababa, 'chat_inAudioDurationText chat_inAudioDurationSelectedText chat_inAudioPerfomerText chat_inContactPhoneText chat_inFileInfoText chat_inReplyMediaMessageText chat_inTimeText chat_inVenueInfoText chat_inViews chat_inMenu')
put(0xffffffff, 'chat_outPsaNameText')
put(0xff8c8c8c, 'chat_messagePanelHint')
# White buttons and counters with dark text.
put(0xfff2f2f2, 'chats_unreadCounter featuredStickers_addButton chats_onlineCircle switchTrackChecked radioBackgroundChecked dialogRadioBackgroundChecked')
put(0xffd0d0d0, 'featuredStickers_addButtonPressed')
put(0xff0a0a0a, 'chats_unreadCounterText featuredStickers_buttonText featuredStickers_buttonProgress')
put(0xff6e6e6e, 'chats_unreadCounterMuted')
put(0xff5c5c5c, 'chat_messagePanelSend chat_messagePanelVoiceBackground chat_goDownButtonCounterBackground')
put(0xfff2f2f2, 'chats_actionBackground checkbox dialogRoundCheckBox checkboxSquareBackground dialogCheckboxSquareBackground')
put(0xffd0d0d0, 'chats_actionPressedBackground')
put(0xff0a0a0a, 'chats_actionIcon checkboxCheck dialogRoundCheckBoxCheck checkboxSquareCheck dialogCheckboxSquareCheck chat_attachCheckBoxCheck dialogFloatingIcon')


def over(top, bottom):
    a = (top >> 24) / 255
    return [t * a + b * (1 - a) for t, b in zip(rgb(top), rgb(bottom))]


def contrast(a, b):
    f = lambda c: sum(w * (x / 12.92 if x <= .04045 else ((x + .055) / 1.055) ** 2.4) for w, x in zip((.2126, .7152, .0722), c))
    x, y = sorted((f(a), f(b)), reverse=True)
    return (x + .05) / (y + .05)


bad = 0
for fg, bg, need in [(k, 'chat_outBubble', 3 if re.search('Line|Seekbar|Progress|Background|Divider|Quote', k) else 4.5) for k in theme
                     if OUT.match(k) and re.search('Text$|Views$|Menu$|Check|Clock$|Instant$|Line$', k) and not re.search('Selected|Primary|MediaIcon', k)] + [
        (k, 'chat_inBubble', 3) for k in theme if re.match('chat_in.*(Text|Views|Menu|Instant)$', k)] + [
        ('windowBackgroundWhiteBlackText', 'windowBackgroundWhite', 7), ('windowBackgroundWhiteGrayText2', 'windowBackgroundWhite', 4.5),
        ('windowBackgroundWhiteBlueText', 'windowBackgroundWhite', 4.5), ('chats_message', 'windowBackgroundWhite', 4.5), ('chats_name', 'windowBackgroundWhite', 7),
        ('chats_date', 'windowBackgroundWhite', 4), ('chats_unreadCounterText', 'chats_unreadCounter', 7), ('featuredStickers_buttonText', 'featuredStickers_addButton', 7),
        ('chats_actionIcon', 'chats_actionBackground', 7), ('chats_actionIcon', 'featuredStickers_addButton', 7), ('checkboxCheck', 'checkbox', 7), ('dialogRoundCheckBoxCheck', 'dialogRoundCheckBox', 7),
        ('checkboxSquareCheck', 'checkboxSquareBackground', 7), ('actionBarDefaultTitle', 'actionBarDefault', 7), ('actionBarDefaultSubtitle', 'actionBarDefault', 4.5), ('dialogTextBlack', 'dialogBackground', 7),
        ('dialogTextBlue2', 'dialogBackground', 4.5), ('chat_messageTextIn', 'chat_inBubble', 7), ('chat_messageTextOut', 'chat_outBubble', 7)]:
    if fg not in theme:
        print('no key', fg)
        continue
    base = over(theme[bg], 0xff0a0a0a)
    if bg in ('chat_inBubble', 'chat_outBubble'):  # the brightest smoke under it and our light over it, see OwnGlass
        base = [x + (1 - x) * (.06 if bg == 'chat_inBubble' else .17) for x in over(theme[bg], 0xff3b3b3b)]
    flat = 0xff000000 | sum(round(x * 255) << s for x, s in zip(base, (16, 8, 0)))
    got = contrast(over(theme[fg], flat), base)
    if got < need:
        bad += 1
        print(f'{fg} on {bg}: {got:.1f}, needs {need}')
signed = lambda c: c - (1 << 32) if c >> 31 else c
(M / 'assets/atomicgram.attheme').write_text(''.join(f'{k}={signed(v)}\n' for k, v in sorted(theme.items())))
print(len(theme), 'colours,', bad, 'hard to read')
sys.exit(bad > 0)
