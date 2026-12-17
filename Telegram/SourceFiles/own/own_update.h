// AtomicGram own core: signed updates from our releases. GPL-3.0.
#pragma once

#include <QtCore/QByteArray>
#include <QtCore/QJsonObject>
#include <QtCore/QString>

#include <optional>

namespace Own::Update {

// One small file in the release "windows-channel", made by make_update.py:
// the first line is an Ed25519 signature in base64, the rest is what it signs.
[[nodiscard]] QString ChannelUrl();

// Nothing in the file is used until the signature is checked. The result has
// the shape of a GitHub release, as the updater of the parent expects.
[[nodiscard]] std::optional<QJsonObject> Open(
	const QByteArray &file,
	const QByteArray &publicKeyHex);
[[nodiscard]] std::optional<QJsonObject> Open(const QByteArray &file);

} // namespace Own::Update
