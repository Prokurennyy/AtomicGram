#!/usr/bin/env bash
# Fast checks of our core. Needs Python 3 and Qt 6 Core headers.
set -euo pipefail
cd "$(dirname "$0")/../.."

python3 tools/own/rebrand.py --check

# Addresses of the parent projects are allowed only as credits in About.
if git grep -nE '(mawwki|metawka)/|t\.me/(MawGram|metawka)|[A-Za-z]+Gram_bot"' -- \
	Telegram/SourceFiles ':!Telegram/SourceFiles/boxes/about_box.cpp'; then
	echo "Found an address of a parent project" >&2
	exit 1
fi

# The official app credentials must never come back.
if git grep -n 'b18441a1ff607e10a989891a5462e627' -- Telegram; then
	echo "Found official Telegram credentials" >&2
	exit 1
fi

# The AI chat stays out of the build until its privacy is designed and tested.
if grep -nE 'extera_ai_chat\.cpp|exd_ai_chat_section\.cpp' Telegram/CMakeLists.txt; then
	echo "The AI chat is back in the build" >&2
	exit 1
fi
if git grep -nE 'opencode\.ai/zen|generativelanguage\.googleapis\.com/v1beta/models' -- \
	Telegram/SourceFiles ':!Telegram/SourceFiles/extera/extera_ai_chat.cpp'; then
	echo "AI chat requests appeared in another file" >&2
	exit 1
fi

# Every function of the AI chat headers needs an empty version in own/.
for name in $(sed -nE 's/^(\[\[nodiscard\]\] )?[A-Za-z:<>]+ ([A-Z][A-Za-z]+)\(.*/\2/p' \
	Telegram/SourceFiles/extera/extera_ai_chat.h \
	Telegram/SourceFiles/extera/exd_ai_chat_section.h); do
	grep -q " $name(" Telegram/SourceFiles/own/own_ai_chat_off.cpp \
		|| { echo "own_ai_chat_off.cpp: no $name" >&2; exit 1; }
done

version=$(sed -n 's/.*kVersion = "\(.*\)";/\1/p' Telegram/SourceFiles/own/own_identity.h)
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "Bad version: $version" >&2; exit 1; }

out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
flags=$(PKG_CONFIG_PATH="${PKG_CONFIG_PATH:-}" pkg-config --cflags --libs Qt6Core)
"${CXX:-g++}" -std=c++20 -fPIC -Wall -Wextra -Werror -ITelegram/SourceFiles \
	tests/own_policy_test.cpp Telegram/SourceFiles/own/own_policy.cpp \
	-o "$out/test" $flags
"$out/test"

# The update file is made and opened by the same code as in real life.
flags=$(pkg-config --cflags --libs Qt6Core libcrypto)
"${CXX:-g++}" -std=c++20 -fPIC -Wall -Wextra -Werror -ITelegram/SourceFiles \
	tests/own_update_test.cpp Telegram/SourceFiles/own/own_update.cpp \
	-o "$out/update_test" $flags
openssl genpkey -algorithm ed25519 -outform DER -out "$out/der"
base64 -w0 "$out/der" > "$out/key"
echo test > "$out/AtomicGram-setup-x64.exe"
public=$(python3 tools/own/make_update.py "$out/key" "$out/update.signed" 9.9.9 "Тест" "$out/AtomicGram-setup-x64.exe")
"$out/update_test" "$out/update.signed" "$public"
