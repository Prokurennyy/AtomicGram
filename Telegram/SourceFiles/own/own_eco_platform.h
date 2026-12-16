// AtomicGram own core: quiet work in background, system part. GPL-3.0.
#pragma once

namespace Own::Eco::Platform {

// Windows: efficiency mode and low memory priority for the process.
void SetQuiet(bool quiet);

// Calls the function once, from any thread, when the system is out of memory.
void OnLowMemory(void (*callback)());

} // namespace Own::Eco::Platform
