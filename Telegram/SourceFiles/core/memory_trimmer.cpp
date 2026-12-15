/*
This file is part of Telegram Desktop,
the official desktop application for the Telegram messaging service.

For license and copyright information please follow this link:
https://github.com/telegramdesktop/tdesktop/blob/master/LEGAL
*/
#include "core/memory_trimmer.h"

#include "core/application.h"
#include "main/main_domain.h"
#include "main/main_account.h"
#include "main/main_session.h"
#include "data/data_session.h"
#include "dialogs/dialogs_inner_widget.h"

#include "extera/maw_glass.h"
#include "extera/maw_video_bg.h"
#include "extera/exd_cats_on_composer.h"
#include "extera/extera_plugins.h"
#include "extera/extera_views.h"
#include "extera/exd_plugin_guard.h"
#include "extera/extera_ai_chat.h"
#include "extera/extera_config.h"

#include "ui/style/style_core_icon.h"
#include "ui/emoji_config.h"
#include "ui/image/image_prepare.h"

#include <QtCore/QCoreApplication>
#include <QtCore/QTimer>
#include <QtGlobal>

#ifdef Q_OS_WIN
#include "platform/win/memory_trim_win.h"
#endif

namespace Core {
namespace {

QTimer &TrimmerTimer() {
	static QTimer timer;
	return timer;
}

bool &TimerConnected() {
	static bool connected = false;
	return connected;
}

bool &PendingAggressive() {
	static bool aggressive = false;
	return aggressive;
}

} // namespace

void ScheduleMemoryTrim(bool aggressive, crl::time delayMs) {
	if (!QCoreApplication::instance()) {
		return;
	}
	PendingAggressive() = aggressive;
	auto &timer = TrimmerTimer();
	if (!TimerConnected()) {
		QObject::connect(&timer, &QTimer::timeout, [] {
			RunMemoryTrimNow(PendingAggressive());
		});
		TimerConnected() = true;
	}
	timer.setSingleShot(true);
	timer.start(int(delayMs));
}

void CancelScheduledMemoryTrim() {
	if (TimerConnected()) {
		TrimmerTimer().stop();
	}
}

void RunMemoryTrimNow(bool aggressive) {
	if (!QCoreApplication::instance()) {
		return;
	}
	CancelScheduledMemoryTrim();

	// M1 hooks: custom UI, wallpapers, network-bound helpers.
	Maw::Glass::TrimMemory(aggressive);
	Maw::VideoBg::TrimMemory(aggressive);
	Extera::Cats::TrimMemory();

	// M2 hooks: plugin host, views, guard model and AI/config caches.
	Extera::Plugins::TrimMemory(aggressive);
	Extera::Views::TrimMemory(aggressive);
	Exd::PluginGuard::InvalidateLoadedModel();
	Extera::TrimAiChatMemory(aggressive);
	Extera::Config::Instance().clearResolvedCache();

	// M3 hooks: bounded lib_ui/icon/emoji/mask caches.
	style::TrimIconCaches(aggressive);
	Ui::Emoji::TrimCache(aggressive);
	Images::TrimMaskCache();

	// M4 hooks: session, custom emoji, history and dialogs caches.
	Dialogs::InnerWidget::TrimAllOffscreenCaches(aggressive);
	for (const auto &[index, account] : Core::App().domain().accounts()) {
		if (const auto session = account->maybeSession()) {
			auto &data = session->data();
			data.trimExteraMemoryCaches(aggressive);
			data.trimMemoryCaches(aggressive);
		}
	}

#ifdef Q_OS_WIN
	// Return freed heap pages to Windows after all caches are released.
	Platform::TrimProcessMemory(aggressive);
#endif
}

} // namespace Core
