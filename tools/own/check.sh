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

version=$(sed -n 's/.*kVersion = "\(.*\)";/\1/p' Telegram/SourceFiles/own/own_identity.h)
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "Bad version: $version" >&2; exit 1; }

out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
flags=$(PKG_CONFIG_PATH="${PKG_CONFIG_PATH:-}" pkg-config --cflags --libs Qt6Core)
"${CXX:-g++}" -std=c++20 -fPIC -Wall -Wextra -Werror -ITelegram/SourceFiles \
	tests/own_policy_test.cpp Telegram/SourceFiles/own/own_policy.cpp \
	-o "$out/test" $flags
"$out/test"
