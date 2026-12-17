// AtomicGram own core: which inherited settings we change. GPL-3.0.
#include "own/own_policy.h"

namespace Own::Policy {

const QJsonObject &Locked() {
	static const auto result = QJsonObject{
		// Ghost mode, forbidden by section 1.4 of the Telegram API terms.
		{ QStringLiteral("ayu_features"), false },
		{ QStringLiteral("ayu_ghost"), false },
		{ QStringLiteral("ghost_read"), false },
		{ QStringLiteral("ghost_stories"), false },
		{ QStringLiteral("ghost_online"), false },
		{ QStringLiteral("ghost_typing"), false },
		{ QStringLiteral("ghost_offline"), false },
		// Keeping self-destructing media, same section.
		{ QStringLiteral("exd_save_ttl"), false },
		// Sponsored messages have to stay visible, section 3.3.
		{ QStringLiteral("premium_no_ads"), false },
		// There is one update channel, with signed files.
		{ QStringLiteral("exd_update_beta"), false },
		// The AI chat is not compiled in, see own_ai_chat_off.cpp.
		{ QStringLiteral("ai_chat_main"), false },
		{ QStringLiteral("ai_chat_llm_provider"), 0 },
		{ QStringLiteral("transcribe_provider"), 0 },
		// Moves the pages in use to the disk for a nice number in Task Manager.
		{ QStringLiteral("maw_ram_limiter_hard"), false },
		// Cats and interface sounds.
		{ QStringLiteral("cats_enabled"), false },
		{ QStringLiteral("cat_notify"), false },
		{ QStringLiteral("maw_bass_sounds"), false },
		// Settings sync went through a bot of the parent project.
		{ QStringLiteral("exd_sync_auto"), false },
		{ QStringLiteral("exd_sync_keys"), false },
	};
	return result;
}

bool IsLocked(const QString &key) {
	return Locked().contains(key);
}

const QJsonObject &Defaults() {
	static const auto result = QJsonObject{
		// Monochrome base: no glass, no wallpaper motion, neutral accent.
		{ QStringLiteral("maw_glass"), false },
		{ QStringLiteral("maw_base_md3"), true },
		{ QStringLiteral("maw_glass_unified_bg"), false },
		{ QStringLiteral("maw_accent_color"), QStringLiteral("#8C8C8C") },
		{ QStringLiteral("maw_opt_static_md3e"), true },
		{ QStringLiteral("maw_motion_blur"), false },
		{ QStringLiteral("maw_ram_limiter_enabled"), true },
		{ QStringLiteral("maw_opt_lite_glass"), true },
		{ QStringLiteral("maw_opt_video_lite"), true },
		{ QStringLiteral("maw_anim_splash"), false },
		{ QStringLiteral("maw_anim_hover"), false },
		{ QStringLiteral("maw_anim_messages"), false },
		{ QStringLiteral("maw_anim_intensity"), 1 },
		// Repainted the message field 12 times a second while it had focus.
		{ QStringLiteral("maw_typing_anim"), false },
		{ QStringLiteral("maw_typing_smooth_caret"), false },
		{ QStringLiteral("maw_onboarding_done"), true },
		{ QStringLiteral("md3_intro_shown"), true },
		// Less clutter.
		{ QStringLiteral("maw_lite_hide_wallet"), true },
		{ QStringLiteral("maw_lite_hide_stars"), true },
		{ QStringLiteral("maw_lite_hide_gifts"), true },
		{ QStringLiteral("maw_lite_hide_premium"), true },
		{ QStringLiteral("maw_lite_hide_business"), true },
		// Sensitive features are opt-in.
		{ QStringLiteral("ayu_keep_deleted"), false },
		{ QStringLiteral("ayu_save_deleted"), false },
		{ QStringLiteral("ayu_edit_history"), false },
		{ QStringLiteral("ayu_save_bots"), false },
		{ QStringLiteral("ayu_bypass_protection"), false },
		// Plugins run inside of the client, so they start only by choice.
		{ QStringLiteral("plugins_enabled"), false },
		{ QStringLiteral("plugins_developer_mode"), false },
		{ QStringLiteral("plugins_unknown_sources"), false },
	};
	return result;
}

QJsonObject Merge(QJsonObject parent) {
	for (const auto &layer : { Defaults(), Locked() }) {
		for (auto i = layer.begin(); i != layer.end(); ++i) {
			parent.insert(i.key(), i.value());
		}
	}
	return parent;
}

} // namespace Own::Policy
