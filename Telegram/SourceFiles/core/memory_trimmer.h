#pragma once

#include "base/basic_types.h"

namespace Core {

// M5 (F28): centralized, debounced memory trim. All heavy caches are
// regenerable, so trimming never removes user data or visual features.
void ScheduleMemoryTrim(bool aggressive, crl::time delayMs);
void CancelScheduledMemoryTrim();
void RunMemoryTrimNow(bool aggressive);

} // namespace Core
