#!/usr/bin/env python3
"""Run after every merge from Telegram: nothing of theirs that must not be ours came back."""
import pathlib, re, sys

R = pathlib.Path(__file__).resolve().parents[2]
M, SA = R / 'TMessagesProj/src/main', R / 'TMessagesProj_AppStandalone'
read = lambda p: (R / p).read_text(errors='replace')
failed = 0


def check(ok, what):
    global failed
    failed += not ok
    print('ok   ' if ok else 'FAIL ', what)


own = read(M / 'java/app/atomicgram/core/OwnIdentity.java')
package = re.search(r'PACKAGE = "([^"]+)"', own)[1]
java = {p: p.read_text(errors='replace') for p in (M / 'java').rglob('*.java')}
manifests = read(M / 'AndroidManifest.xml') + read('TMessagesProj/config/release/AndroidManifest_standalone.xml')
build_vars = read(M / 'java/org/telegram/messenger/BuildVars.java')

check(f'\nAPP_PACKAGE={package}\n' in read('gradle.properties'), 'one package name everywhere')
check('applicationIdSuffix ".web"' not in read(SA / 'build.gradle'), 'no Telegram package suffix')
check('BuildConfig.OWN_API_ID' in build_vars and '014b35b6' not in build_vars, 'Telegram keys are not used')
check('tmessages2' not in read(SA / 'google-services.json'), 'Telegram Firebase project is not used')
check(not re.search(r'AIza[0-9A-Za-z_-]{35}', manifests + build_vars), 'Telegram Google keys are not used')
services = read(SA / 'google-services.json')
check('"project_id": "atomicgram-' in services and 'private_key' not in services, 'own Firebase project, no private key')
xml = ''.join(p.read_text() for p in (M / 'res/xml').glob('*.xml'))
check('accountType="org.telegram' not in xml and f'accountType="{package}"' in xml, 'own system account')
check('vnd.org.telegram' not in xml + manifests + ''.join(java.values()), 'own rows in system contacts')
check('AccountsByType("org.telegram' not in ''.join(java.values()), 'own account type in the code')
names = [(p.parent.name, k, v) for p in M.glob('res/values*/strings.xml')
         for k, v in re.findall(r'<string name="(AppName|AppNameBeta|Page1Title|TelegramVersion|AppUpdate|AppUpdateBeta)">([^<]*)', p.read_text())]
check(names and all('AtomicGram' in v for *_, v in names), f'our name in {len({n[0] for n in names})} languages')
check(all('made by tools/own/wordmark.py' in read(M / f'res/drawable/{n}.xml') for n in ('telegram_logo', 'telegram_logo_2')), 'our name in the headers')
check('withoutOwnStrings' in read(M / 'java/org/telegram/utils/localization/Localization.java'), 'cloud translations cannot rename the app')
check('SEND_SMS' not in manifests, 'the app cannot send SMS')
check(not re.search(r'(Vintage|Aqua|Premium|Turbo|Nox)Icon', manifests), 'no launcher icons with the Telegram logo')
loader = read(SA / 'src/main/java/org/telegram/messenger/ApplicationLoaderImpl.java')
check(re.search(r'boolean isCustomUpdate\(\) \{\s+return true;', loader) and 'TL_help_appUpdate' not in loader, 'Telegram APK is never offered as an update')
check('OWN_UPDATE_URL=https://github.com/Prokurennyy/AtomicGram/releases/download/android-channel/update.json\n' in read('gradle.properties'), 'updates come from our releases')
check('getBoolean(ENABLED_KEY, OwnPolicy.LIVE_TEXT_BY_DEFAULT)' in read(M / 'java/org/telegram/ui/VoiceLive/VoiceLive.java'), 'no text while a voice message is recorded')
check((M / 'assets/atomicgram.attheme').exists() and 'OwnGlass.panel(' in read(M / 'java/org/telegram/ui/Components/blur3/drawable/color/BlurredBackgroundProviderBuilder.java'), 'black glass theme is in place')
check((M / 'assets/material.tokens').exists() and 'OwnMaterial.isOurs(' in read(M / 'java/org/telegram/ui/ActionBar/Theme.java'), 'Material 3 theme is in place')
conflicts = [str(p.relative_to(R)) for p, t in java.items() if '\n<<<<<<< ' in t]
check(not conflicts, 'no merge conflicts left')
sys.exit(1 if failed else 0)
