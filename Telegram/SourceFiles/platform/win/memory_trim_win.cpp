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

void TrimProcessMemory(bool /*aggressive*/) {
	// Merge free heap blocks, then compact the default process heap.
	_heapmin();
	HeapCompact(GetProcessHeap(), 0);
	// The parent project also asked for a working set of 120 MB or more here.
	// That memory is reserved for us, so on a computer with 4 GB others get
	// less. Own::Eco lowers the memory priority instead.
}

} // namespace Platform
