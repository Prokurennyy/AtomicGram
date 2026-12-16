// AtomicGram own core: quiet work in background. GPL-3.0.
#pragma once

namespace Own::Eco {

// Call once, after the first window was created.
void Start();

// The client was minimized, hidden to tray or shown again.
void HiddenChanged();

} // namespace Own::Eco
