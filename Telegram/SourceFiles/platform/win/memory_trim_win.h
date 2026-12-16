#pragma once

namespace Platform {

// Returns freed heap pages to Windows. Cheap, does not touch the pages in use.
void TrimProcessMemory(bool aggressive);

// Private working set, the number from Task Manager.
[[nodiscard]] double CurrentWorkingSetMb();

} // namespace Platform
