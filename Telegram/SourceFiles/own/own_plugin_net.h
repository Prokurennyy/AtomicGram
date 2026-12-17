// AtomicGram own core: network rules of plugins outside of Python. GPL-3.0.
//
// The sandbox checks sockets, but a plugin can also ask the client to open a
// link or a browser window. The same rules have to work there.
#pragma once

#include <QtCore/QJsonArray>
#include <QtCore/QJsonObject>
#include <QtCore/QJsonValue>
#include <QtCore/QString>

namespace Own::PluginNet {

// "permissions" is the answer of the sandbox: {"net":[{"key","rule"}],...}.
// Anything else means that the sandbox did not answer, then all is denied.
[[nodiscard]] inline bool Understood(const QJsonValue &permissions) {
	return permissions.isObject()
		&& permissions.toObject().value(QStringLiteral("net")).isArray();
}

[[nodiscard]] inline bool HostDenied(
		const QJsonValue &permissions,
		QString host) {
	if (!Understood(permissions)) {
		return true;
	}
	host = host.trimmed().toLower();
	while (host.endsWith(QChar('.'))) {
		host.chop(1);
	}
	const auto net = permissions.toObject().value(
		QStringLiteral("net")).toArray();
	for (const auto &value : net) {
		const auto entry = value.toObject();
		if (entry.value(QStringLiteral("rule")).toString()
			!= QStringLiteral("deny")) {
			continue;
		}
		const auto key = entry.value(
			QStringLiteral("key")).toString().toLower();
		if (key == QStringLiteral("*")
			|| (!key.isEmpty()
				&& (host == key || host.endsWith(QChar('.') + key)))) {
			return true;
		}
	}
	return false;
}

// A page loads its own resources and we can not check every address of them,
// so one denied site is enough to open the page without the network.
[[nodiscard]] inline bool PageOffline(const QJsonValue &permissions) {
	if (!Understood(permissions)) {
		return true;
	}
	const auto net = permissions.toObject().value(
		QStringLiteral("net")).toArray();
	for (const auto &value : net) {
		const auto entry = value.toObject();
		if (entry.value(QStringLiteral("rule")).toString()
				== QStringLiteral("deny")
			&& !entry.value(QStringLiteral("key")).toString().startsWith(
				QStringLiteral("udp:"))) {
			return true;
		}
	}
	return false;
}

} // namespace Own::PluginNet
