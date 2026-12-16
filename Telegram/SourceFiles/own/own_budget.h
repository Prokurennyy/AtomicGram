// AtomicGram own core: how much the client may spend. GPL-3.0.
//
// The target is a computer with two cores and 4 GB of memory. The numbers do
// not grow on a faster one: what is enough there is enough everywhere.
#pragma once

#include <cstddef>

namespace Own::Budget {

// Threads that download and upload files. The parent project takes one per
// logical core: sixteen on a gaming laptop.
inline constexpr auto kFileThreads = 4;

// Chats that keep their built message blocks after they were closed.
inline constexpr auto kOpenedChats = 3;

// How long a chat stays built after another one was opened, ms.
inline constexpr auto kOpenedChatsDelay = 15'000;

// Raw copies of messages, only when saving of deleted ones is turned on.
inline constexpr auto kRawMessages = 4'000;

// Files that load without a click, bytes.
inline constexpr auto kAutoLoad = 3 * 1024 * 1024;
inline constexpr auto kAutoPlay = 10 * 1024 * 1024;

// A window without focus is often used side by side with another program,
// so its caches are cleaned late and gently. A hidden one is cleaned fully.
inline constexpr auto kTrimUnfocused = 60'000;
inline constexpr auto kTrimHidden = 8'000;

// Memory limit: how often to look while a window is open, and how long to
// wait after a cleaning. If it freed almost nothing, the next one waits twice
// as long: the memory is in use and cleaning again would only cost time.
inline constexpr auto kLimitTick = 15'000;
inline constexpr auto kLimitPause = 20'000;
inline constexpr auto kLimitPauseMax = 600'000;

[[nodiscard]] constexpr int NextLimitPause(
		int pause,
		double beforeMb,
		double afterMb) {
	if (afterMb <= beforeMb * 0.95) {
		return kLimitPause;
	}
	const auto twice = pause * 2;
	return (twice < kLimitPauseMax) ? twice : kLimitPauseMax;
}

// Small maps that used to grow without a limit.
inline constexpr auto kExpandedRuns = std::size_t(512);
inline constexpr auto kPluginIcons = std::size_t(48);

[[nodiscard]] constexpr int FileThreads(int cores) {
	const auto parent = 2 * (cores / 2 > 1 ? cores / 2 : 1);
	return (parent < kFileThreads) ? parent : kFileThreads;
}

} // namespace Own::Budget
