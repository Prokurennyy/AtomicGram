// AtomicGram own core: signed updates from our releases. GPL-3.0.
#include "own/own_update.h"

#include "own/own_identity.h"

#include <QtCore/QJsonArray>
#include <QtCore/QJsonDocument>
#include <QtCore/QRegularExpression>

extern "C" {
#include <openssl/evp.h>
} // extern "C"

namespace Own::Update {
namespace {

constexpr auto kMaxFileSize = 256 * 1024;
constexpr auto kKeySize = 32;
constexpr auto kSignatureSize = 64;

[[nodiscard]] bool Signed(
		const QByteArray &data,
		const QByteArray &signature,
		const QByteArray &key) {
	if (key.size() != kKeySize || signature.size() != kSignatureSize) {
		return false;
	}
	const auto bytes = [](const QByteArray &value) {
		return reinterpret_cast<const unsigned char*>(value.constData());
	};
	const auto parsed = EVP_PKEY_new_raw_public_key(
		EVP_PKEY_ED25519,
		nullptr,
		bytes(key),
		size_t(key.size()));
	const auto context = EVP_MD_CTX_new();
	const auto result = parsed
		&& context
		&& EVP_DigestVerifyInit(context, nullptr, nullptr, nullptr, parsed) == 1
		&& EVP_DigestVerify(
			context,
			bytes(signature),
			size_t(signature.size()),
			bytes(data),
			size_t(data.size())) == 1;
	EVP_MD_CTX_free(context);
	EVP_PKEY_free(parsed);
	return result;
}

[[nodiscard]] bool Matches(const QString &value, const char *pattern) {
	return QRegularExpression(QRegularExpression::anchoredPattern(
		QString::fromLatin1(pattern))).match(value).hasMatch();
}

} // namespace

QString ChannelUrl() {
	return Identity::ReleasesUrl()
		+ QStringLiteral("/download/windows-channel/update.signed");
}

std::optional<QJsonObject> Open(
		const QByteArray &file,
		const QByteArray &publicKeyHex) {
	const auto line = file.indexOf('\n');
	if (line <= 0 || file.size() > kMaxFileSize) {
		return {};
	}
	const auto data = file.mid(line + 1);
	if (!Signed(
			data,
			QByteArray::fromBase64(file.left(line)),
			QByteArray::fromHex(publicKeyHex))) {
		return {};
	}
	const auto object = QJsonDocument::fromJson(data).object();
	const auto version = object.value(QStringLiteral("version")).toString();
	if (object.value(QStringLiteral("product")).toString()
			!= QStringLiteral("AtomicGram Windows")
		|| !Matches(version, "[0-9]+\\.[0-9]+\\.[0-9]+")) {
		return {};
	}
	// Addresses are built here, the file only names what is in the release.
	const auto tag = QStringLiteral("windows-") + version;
	auto assets = QJsonArray();
	const auto files = object.value(QStringLiteral("files")).toArray();
	for (const auto &value : files) {
		const auto entry = value.toObject();
		const auto name = entry.value(QStringLiteral("name")).toString();
		const auto sha256 = entry.value(QStringLiteral("sha256")).toString();
		if (!Matches(name, "AtomicGram-[A-Za-z0-9-]+\\.(exe|zip)")
			|| !Matches(sha256, "[0-9a-f]{64}")) {
			return {};
		}
		assets.push_back(QJsonObject{
			{ QStringLiteral("name"), name },
			{ QStringLiteral("browser_download_url"), Identity::ReleasesUrl()
				+ QStringLiteral("/download/") + tag + '/' + name },
			{ QStringLiteral("digest"), QStringLiteral("sha256:") + sha256 },
		});
	}
	return QJsonObject{
		{ QStringLiteral("tag_name"), version },
		{ QStringLiteral("body"), object.value(QStringLiteral("changelog")) },
		{ QStringLiteral("published_at"), object.value(
			QStringLiteral("published")) },
		{ QStringLiteral("html_url"), Identity::ReleasesUrl()
			+ QStringLiteral("/tag/") + tag },
		{ QStringLiteral("assets"), assets },
	};
}

std::optional<QJsonObject> Open(const QByteArray &file) {
	return Open(file, Identity::kUpdateKey);
}

} // namespace Own::Update
