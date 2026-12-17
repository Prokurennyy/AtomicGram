// Checks the own core without building the client: tools/own/check.sh
#include "own/own_budget.h"
#include "own/own_identity.h"
#include "own/own_plugin_net.h"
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
	Check(Budget::FileThreads(2) == 2
		&& Budget::FileThreads(1) == 2
		&& Budget::FileThreads(4) == 4
		&& Budget::FileThreads(16) == Budget::kFileThreads,
		"file threads do not grow with the processor");
	Check(Budget::NextLimitPause(20'000, 500., 400.) == Budget::kLimitPause
		&& Budget::NextLimitPause(20'000, 500., 495.) == 40'000
		&& Budget::NextLimitPause(400'000, 500., 500.) == Budget::kLimitPauseMax,
		"useless memory cleanings become rare");
	Check(Policy::IsLocked(QStringLiteral("maw_ram_limiter_hard")),
		"pages in use are never thrown out to the disk");
	Check(Policy::Locked().value(QStringLiteral("ai_chat_main")) == false
		&& Policy::Locked().value(QStringLiteral("transcribe_provider")) == 0,
		"AI chat and Google transcription can not be turned on");
	Check(Policy::Locked().value(QStringLiteral("premium_no_ads")) == false,
		"sponsored messages can not be hidden");
	Check(Policy::Defaults().value(QStringLiteral("plugins_enabled")) == false
		&& !Policy::IsLocked(QStringLiteral("plugins_enabled")),
		"plugins are off until the user turns them on");

	const auto rules = [](const QString &key, const QString &rule) {
		return QJsonValue(QJsonObject{ { QStringLiteral("net"), QJsonArray{
			QJsonObject{
				{ QStringLiteral("key"), key },
				{ QStringLiteral("rule"), rule },
			},
		} } });
	};
	const auto deny = QStringLiteral("deny");
	const auto all = rules(QStringLiteral("*"), deny);
	const auto one = rules(QStringLiteral("evil.com"), deny);
	const auto allow = rules(QStringLiteral("evil.com"), QStringLiteral("allow"));
	const auto none = QJsonValue(QJsonObject{
		{ QStringLiteral("net"), QJsonArray() } });
	Check(PluginNet::HostDenied(all, QStringLiteral("example.org"))
		&& PluginNet::HostDenied(all, QString())
		&& PluginNet::PageOffline(all),
		"a plugin without internet can not use the browser");
	Check(PluginNet::HostDenied(one, QStringLiteral("EVIL.com."))
		&& PluginNet::HostDenied(one, QStringLiteral("api.evil.com"))
		&& !PluginNet::HostDenied(one, QStringLiteral("notevil.com"))
		&& PluginNet::PageOffline(one),
		"a denied site covers its subdomains and nothing else");
	Check(!PluginNet::HostDenied(allow, QStringLiteral("evil.com"))
		&& !PluginNet::HostDenied(none, QStringLiteral("evil.com"))
		&& !PluginNet::PageOffline(none),
		"other plugins keep their access");
	Check(PluginNet::HostDenied(QJsonValue(), QStringLiteral("example.org"))
		&& PluginNet::HostDenied(QJsonValue(false), QStringLiteral("a.b"))
		&& PluginNet::PageOffline(QJsonValue(QJsonObject())),
		"no answer from the sandbox means no network");
	const auto defaults = Policy::Defaults();
	Check(!defaults.value(QStringLiteral("maw_typing_smooth_caret")).toBool(true)
		&& defaults.value(QStringLiteral("maw_opt_static_md3e")).toBool(),
		"nothing repaints by itself by default");
	return Failed ? 1 : 0;
}
