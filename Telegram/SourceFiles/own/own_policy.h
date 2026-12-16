// AtomicGram own core: which inherited settings we change. GPL-3.0.
#pragma once

#include <QtCore/QJsonObject>
#include <QtCore/QString>

namespace Own::Policy {

// Features that are removed from the client. Their value is fixed, so neither
// an old config, an imported preset, a plugin nor the AI chat can enable them.
[[nodiscard]] const QJsonObject &Locked();
[[nodiscard]] bool IsLocked(const QString &key);

// Our defaults, applied over the defaults of the parent project.
// The user is free to change these in settings.
[[nodiscard]] const QJsonObject &Defaults();

// Parent defaults with Defaults() and Locked() applied on top.
[[nodiscard]] QJsonObject Merge(QJsonObject parent);

} // namespace Own::Policy
