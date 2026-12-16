// Checks the own core without building the client: tools/own/check.sh
#include "own/own_identity.h"
#include "own/own_policy.h"

#include <cstdio>

namespace {

int Failed = 0;

void Check(bool ok, const char *text) {
	std::printf("%s  %s\n", ok ? "ok  " : "FAIL", text);
	Failed += ok ? 0 : 1;
}

} // namespace

int main() {
	using namespace Own;

	const auto merged = Policy::Merge({
		{ QStringLiteral("ghost_read"), true },
		{ QStringLiteral("cats_enabled"), true },
		{ QStringLiteral("maw_glass"), true },
		{ QStringLiteral("ws_proxy_port"), 1443 },
	});
	Check(!merged.value(QStringLiteral("ghost_read")).toBool(true),
		"ghost mode is off even if the parent turns it on");
	Check(!merged.value(QStringLiteral("cats_enabled")).toBool(true),
		"cats are off even if the parent turns them on");
	Check(!merged.value(QStringLiteral("maw_glass")).toBool(true),
		"our default replaces the parent one");
	Check(merged.value(QStringLiteral("ws_proxy_port")).toInt() == 1443,
		"other parent defaults are kept");
	Check(!Policy::IsLocked(QStringLiteral("maw_glass")),
		"glass can still be enabled by the user");
	Check(!Policy::IsLocked(QStringLiteral("streamer_mode"))
		&& !Policy::IsLocked(QStringLiteral("ws_proxy")),
		"streamer mode and proxy are not touched");

	auto overlap = false;
	for (const auto &key : Policy::Defaults().keys()) {
		overlap = overlap || Policy::IsLocked(key);
	}
	Check(!overlap, "no setting is both a default and locked");
	Check(Identity::ReleasesUrl().startsWith(Identity::RepositoryUrl()),
		"releases are in our repository");
	return Failed ? 1 : 0;
}
