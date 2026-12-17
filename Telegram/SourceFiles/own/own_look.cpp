// AtomicGram own core: the black and white look. GPL-3.0.
#include "own/own_look.h"

#include "core/application.h"
#include "core/core_settings.h"
#include "lang/lang_instance.h"
#include "window/themes/window_theme.h"

namespace Own::Look {
namespace {

constexpr auto kAppliedPref = "own_look_applied";

[[nodiscard]] QString Translated(
		const QString &en,
		const QString &ru,
		const QString &uk) {
	const auto id = Lang::GetInstance().id();
	return id.startsWith(u"ru"_q) ? ru : id.startsWith(u"uk"_q) ? uk : en;
}

} // namespace

QString BlackName() {
	return Translated(u"Black"_q, u"Чёрная"_q, u"Чорна"_q);
}

QString WhiteName() {
	return Translated(u"White"_q, u"Белая"_q, u"Біла"_q);
}

bool Monochrome(const QString &themePath) {
	return (themePath == Window::Theme::NightThemePath())
		|| (themePath == u":/gui/day-blue.tdesktop-theme"_q);
}

void ApplyOnFirstStart() {
	auto &settings = Core::App().settings();
	if (settings.readPref<bool>(kAppliedPref)) {
		return;
	}
	settings.writePref<bool>(kAppliedPref, true);
	settings.setSystemDarkModeEnabled(false);
	settings.setSystemAccentColorEnabled(false);
	if (Window::Theme::IsNightMode()) {
		Window::Theme::ResetToSomeDefault();
	} else {
		Window::Theme::ToggleNightMode(Window::Theme::NightThemePath());
	}
	Window::Theme::KeepApplied();
	Core::App().saveSettingsDelayed();
}

} // namespace Own::Look
