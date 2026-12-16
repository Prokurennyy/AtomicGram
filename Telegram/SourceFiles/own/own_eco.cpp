// AtomicGram own core: quiet work in background. GPL-3.0.
#include "own/own_eco.h"

#include "base/timer.h"
#include "calls/calls_instance.h"
#include "core/application.h"
#include "core/memory_trimmer.h"
#include "media/audio/media_audio.h"
#include "media/player/media_player_instance.h"
#include "own/own_eco_platform.h"
#include "window/main_window.h"
#include "window/window_controller.h"

namespace Own::Eco {
namespace {

constexpr auto kEnterDelay = 5 * crl::time(1000);
constexpr auto kBusyRecheck = 30 * crl::time(1000);
constexpr auto kLowMemoryPause = 60 * crl::time(1000);

struct State {
	base::Timer enter;
	base::Timer rearm;
	bool quiet = false;
};

[[nodiscard]] State &Instance() {
	static auto result = State();
	return result;
}

[[nodiscard]] bool AllHidden() {
	auto result = true;
	Core::App().enumerateWindows([&](not_null<Window::Controller*> window) {
		const auto widget = window->widget();
		if (widget->isVisible() && !widget->isMinimized()) {
			result = false;
		}
	});
	return result;
}

// A slow processor would be heard here.
[[nodiscard]] bool Busy() {
	auto &calls = Core::App().calls();
	if (calls.inCall() || calls.inGroupCall()) {
		return true;
	}
	for (const auto type : {
		AudioMsgId::Type::Voice,
		AudioMsgId::Type::Song,
	}) {
		const auto state = Media::Player::instance()->getState(type).state;
		if (Media::Player::IsActive(state)) {
			return true;
		}
	}
	return false;
}

void Apply() {
	auto &state = Instance();
	const auto hidden = AllHidden();
	const auto busy = hidden && Busy();
	const auto quiet = hidden && !busy;
	if (state.quiet != quiet) {
		state.quiet = quiet;
		Platform::SetQuiet(quiet);
		// A hidden client is already cleaned, there is nothing to watch.
		Core::PauseRamLimiter(quiet);
	}
	if (busy) {
		// The only case when we look again by timer.
		state.enter.callOnce(kBusyRecheck);
	}
}

void WatchLowMemory() {
	// Windows tells us itself, nothing is polled.
	Platform::OnLowMemory([] {
		crl::on_main([] {
			Core::RunMemoryTrimNow(AllHidden());
			Instance().rearm.callOnce(kLowMemoryPause);
		});
	});
}

} // namespace

void Start() {
	auto &state = Instance();
	state.enter.setCallback([] { Apply(); });
	state.rearm.setCallback([] { WatchLowMemory(); });
	WatchLowMemory();
}

void HiddenChanged() {
	auto &state = Instance();
	if (AllHidden()) {
		if (!state.quiet) {
			state.enter.callOnce(kEnterDelay);
		}
	} else {
		state.enter.cancel();
		if (state.quiet) {
			Apply();
		}
	}
}

} // namespace Own::Eco
