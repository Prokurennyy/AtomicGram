// usage: own_update_test FILE PUBLIC_KEY, the file is made by make_update.py
#include "own/own_identity.h"
#include "own/own_update.h"

#include <QtCore/QFile>
#include <QtCore/QJsonArray>

#include <cstdio>

int main(int argc, char *argv[]) {
	using namespace Own;
	auto failed = false;
	const auto check = [&](bool ok, const char *what) {
		std::printf("%s  %s\n", ok ? "ok  " : "FAIL", what);
		failed = failed || !ok;
	};
	if (argc != 3) {
		return 2;
	}
	auto input = QFile(QString::fromLocal8Bit(argv[1]));
	if (!input.open(QIODevice::ReadOnly)) {
		return 2;
	}
	const auto file = input.readAll();
	const auto key = QByteArray(argv[2]);

	const auto release = Update::Open(file, key);
	check(release.has_value(), "a signed update is accepted");
	const auto assets = release
		? release->value(QStringLiteral("assets")).toArray()
		: QJsonArray();
	check(assets.size() == 1
		&& assets[0].toObject().value(
			QStringLiteral("browser_download_url")).toString()
			== Identity::ReleasesUrl() + QStringLiteral(
				"/download/windows-9.9.9/AtomicGram-setup-x64.exe"),
		"files come only from our releases");

	auto changed = file;
	changed.replace("9.9.9", "9.9.8");
	check(changed != file && !Update::Open(changed, key),
		"a changed update is refused");
	check(!Update::Open(file), "an update signed by another key is refused");
	check(!Update::Open(file.mid(file.indexOf('\n') + 1), key)
		&& !Update::Open(file.mid(file.indexOf('\n')), key)
		&& !Update::Open(QByteArray(), key),
		"an update without a signature is refused");
	check(QByteArray::fromHex(Identity::kUpdateKey).size() == 32,
		"our public key is in place");
	return failed ? 1 : 0;
}
