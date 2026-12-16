/*
This file is part of Telegram Desktop,
the official desktop application for the Telegram messaging service.

For license and copyright information please follow this link:
https://github.com/telegramdesktop/tdesktop/blob/master/LEGAL
*/
#include "platform/win/memory_trim_win.h"

#include <windows.h>
#include <psapi.h>

#include <cstdlib>

namespace Platform {
namespace {

struct ProcessMemoryCountersEx2 {
	DWORD cb;
	DWORD PageFaultCount;
	SIZE_T PeakWorkingSetSize;
	SIZE_T WorkingSetSize;
	SIZE_T QuotaPeakPagedPoolUsage;
	SIZE_T QuotaPagedPoolUsage;
	SIZE_T QuotaPeakNonPagedPoolUsage;
	SIZE_T QuotaNonPagedPoolUsage;
	SIZE_T PagefileUsage;
	SIZE_T PeakPagefileUsage;
	SIZE_T PrivateUsage;
	SIZE_T PrivateWorkingSetSize;
	ULONG64 SharedCommitUsage;
};

} // namespace

double CurrentWorkingSetMb() {
	const auto proc = GetCurrentProcess();
	// Prefer PrivateWorkingSetSize (exact metric shown in Windows Task Manager).
	ProcessMemoryCountersEx2 pmc2{};
	pmc2.cb = sizeof(pmc2);
	if (K32GetProcessMemoryInfo(
			proc,
			reinterpret_cast<PROCESS_MEMORY_COUNTERS*>(&pmc2),
			sizeof(pmc2))
		&& pmc2.PrivateWorkingSetSize > 0) {
		return double(pmc2.PrivateWorkingSetSize) / (1024.0 * 1024.0);
	}
	PROCESS_MEMORY_COUNTERS_EX pmc{};
	pmc.cb = sizeof(pmc);
	if (K32GetProcessMemoryInfo(
			proc,
			reinterpret_cast<PROCESS_MEMORY_COUNTERS*>(&pmc),
			sizeof(pmc))) {
		const auto bytes = pmc.PrivateUsage > 0
			? pmc.PrivateUsage
			: pmc.WorkingSetSize;
		return double(bytes) / (1024.0 * 1024.0);
	}
	return 0.0;
}

void TrimProcessMemory(bool /*aggressive*/) {
	// Merge free heap blocks, then compact the default process heap.
	_heapmin();
	HeapCompact(GetProcessHeap(), 0);

	// The parent project also moves the pages in use out of memory here, with
	// SetProcessWorkingSetSizeEx and EmptyWorkingSet. Task Manager shows less
	// after that, but the pages come back from the disk on the next click.
	// Own::Eco lowers the memory priority instead.
}

} // namespace Platform
