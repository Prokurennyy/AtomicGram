// AtomicGram own core: who we are. Based on MawGram, GPL-3.0.
//
// Every address the client uses on behalf of the project is built here.
// Nothing outside of own/ should spell a repository or channel by hand.
#pragma once

#include <QtCore/QString>

namespace Own::Identity {

inline constexpr auto kVersion = "0.1.0";
inline constexpr auto kVersionSuffix = " dev";

// GitHub repository "owner/name".
inline constexpr auto kRepository = "Prokurennyy/AtomicGram";

// Turn on together with the first published release.
inline constexpr auto kUpdatesEnabled = false;

// Badges, trusted plugin hashes and the preset catalog were downloaded from
// servers of the parent projects. Turn on only with own files in the repo.
inline constexpr auto kRemoteListsEnabled = false;

// Bot that keeps synced settings. Empty: cloud sync does not exist.
inline constexpr auto kSyncBot = "";

[[nodiscard]] inline QString Repository() {
	return QString::fromLatin1(kRepository);
}

[[nodiscard]] inline QString RepositoryLabel() {
	return QStringLiteral("github.com/") + Repository();
}

[[nodiscard]] inline QString RepositoryUrl() {
	return QStringLiteral("https://github.com/") + Repository();
}

[[nodiscard]] inline QString ReleasesUrl() {
	return RepositoryUrl() + QStringLiteral("/releases");
}

[[nodiscard]] inline QString ApiUrl() {
	return QStringLiteral("https://api.github.com/repos/") + Repository();
}

[[nodiscard]] inline QString RawUrl() {
	return QStringLiteral("https://raw.githubusercontent.com/")
		+ Repository()
		+ QStringLiteral("/main/");
}

[[nodiscard]] inline bool HasSyncBot() {
	return kSyncBot[0] != 0;
}

} // namespace Own::Identity
