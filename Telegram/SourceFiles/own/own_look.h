// AtomicGram own core: the black and white look. GPL-3.0.
//
// The colours themselves are in two theme files made by tools/own/look.py.
#pragma once

#include <QtCore/QString>

namespace Own::Look {

[[nodiscard]] QString BlackName();
[[nodiscard]] QString WhiteName();

// Our themes are grey on purpose, an accent colour must not tint them.
[[nodiscard]] bool Monochrome(const QString &themePath);

// Black from the first start whatever the system theme is. Later the choice of
// the user is not touched.
void ApplyOnFirstStart();

} // namespace Own::Look
