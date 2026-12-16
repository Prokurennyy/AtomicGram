// AtomicGram own core: quiet work in background, system part. GPL-3.0.
#include "own/own_eco_platform.h"

#ifdef _WIN32

#include <windows.h>

#include <atomic>

namespace Own::Eco::Platform {
namespace {

// Names from processthreadsapi.h, they are absent in older headers.
constexpr auto kProcessMemoryPriority = 0;
constexpr auto kProcessPowerThrottling = 4;
constexpr auto kMemoryPriorityLow = ULONG(2);
constexpr auto kMemoryPriorityNormal = ULONG(5);

struct PowerThrottling {
	ULONG version = 1;
	ULONG controlMask = 0;
	ULONG stateMask = 0;
};

using SetInformation = BOOL(WINAPI*)(HANDLE, int, LPVOID, DWORD);

[[nodiscard]] SetInformation LoadSetInformation() {
	const auto library = GetModuleHandleW(L"kernel32.dll");
	const auto address = library
		? GetProcAddress(library, "SetProcessInformation")
		: nullptr;
	return reinterpret_cast<SetInformation>(
		reinterpret_cast<void*>(address));
}

std::atomic<void (*)()> Callback/* = nullptr*/;
HANDLE WaitHandle/* = nullptr*/;

void CALLBACK LowMemory(PVOID, BOOLEAN) {
	if (const auto callback = Callback.exchange(nullptr)) {
		callback();
	}
}

} // namespace

void SetQuiet(bool quiet) {
	static const auto set = LoadSetInformation();
	if (!set) {
		return; // Windows 7.
	}
	// Windows takes memory from us first, but only when someone needs it.
	// Throwing the pages out by hand would only make the disk read them back.
	auto priority = quiet ? kMemoryPriorityLow : kMemoryPriorityNormal;
	set(GetCurrentProcess(), kProcessMemoryPriority, &priority, sizeof(priority));

	// The leaf in Task Manager: economical processor frequencies.
	auto power = PowerThrottling{ 1, 1, quiet ? 1UL : 0UL };
	set(GetCurrentProcess(), kProcessPowerThrottling, &power, sizeof(power));
}

void OnLowMemory(void (*callback)()) {
	static const auto signal = CreateMemoryResourceNotification(
		LowMemoryResourceNotification);
	if (!signal) {
		return;
	}
	if (WaitHandle) {
		UnregisterWait(WaitHandle);
		WaitHandle = nullptr;
	}
	Callback = callback;
	RegisterWaitForSingleObject(
		&WaitHandle,
		signal,
		LowMemory,
		nullptr,
		INFINITE,
		WT_EXECUTEONLYONCE);
}

} // namespace Own::Eco::Platform

#else // _WIN32

namespace Own::Eco::Platform {

void SetQuiet(bool) {
}

void OnLowMemory(void (*)()) {
}

} // namespace Own::Eco::Platform

#endif // _WIN32
