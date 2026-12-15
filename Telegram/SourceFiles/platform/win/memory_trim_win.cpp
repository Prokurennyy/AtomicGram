/*
This file is part of Telegram Desktop,
the official desktop application for the Telegram messaging service.

For license and copyright information please follow this link:
https://github.com/telegramdesktop/tdesktop/blob/master/LEGAL
*/
#include "platform/win/memory_trim_win.h"

#include <windows.h>

#include <cstdlib>

namespace Platform {

void TrimProcessMemory(bool aggressive) {
	// Merge free heap blocks, then compact the default process heap.
	_heapmin();
	HeapCompact(GetProcessHeap(), 0);
	if (aggressive) {
		// Keep a resident floor inside the acceptance target (100-300 MB)
		// instead of paging the process out completely. The ceiling leaves
		// headroom for an active session after restore.
		constexpr auto kIdleResidentMin = SIZE_T(120) * 1024 * 1024;
		constexpr auto kIdleResidentMax = SIZE_T(512) * 1024 * 1024;
		SetProcessWorkingSetSizeEx(
			GetCurrentProcess(),
			kIdleResidentMin,
			kIdleResidentMax,
			0);
	}
}

} // namespace Platform
