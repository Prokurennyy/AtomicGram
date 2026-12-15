#pragma once

namespace Platform {

// M5 (F28): compact the process heap and, when aggressive, ask Windows
// to trim the working set. Safe to call repeatedly from the GUI thread.
void TrimProcessMemory(bool aggressive);

} // namespace Platform
