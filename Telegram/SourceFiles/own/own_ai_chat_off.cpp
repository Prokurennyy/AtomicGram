// AtomicGram own core: the AI chat is not part of the build. GPL-3.0.
//
// The parent chat sent the list of chats to an outside service, could read
// messages and open links by itself. CMakeLists.txt compiles this file instead
// of extera/extera_ai_chat.cpp and extera/exd_ai_chat_section.cpp, so there is
// no code to turn on: not by a setting, an import, a preset or a tg:// link.
// Bringing it back needs its own privacy design and tests first.
#include "extera/exd_ai_chat_section.h"
#include "extera/extera_ai_chat.h"

namespace Exd {

void ShowAiChatSection(not_null<Window::SessionController*>) {
}

} // namespace Exd

namespace Extera {

void ShowAiChat(not_null<Window::SessionController*>) {
}

std::vector<AiChatMessage> AiChatHistory() {
	return {};
}

void TrimAiChatMemory(bool) {
}

QString AiChatPartial() {
	return QString();
}

bool AiChatWaiting() {
	return false;
}

QString AiChatModel() {
	return QString();
}

rpl::producer<> AiChatUpdates() {
	return rpl::never<>();
}

void AiChatClear() {
}

bool AiChatSend(not_null<Window::SessionController*>, const QString &) {
	return false;
}

void ShowKeyBox(not_null<Window::SessionController*>) {
}

QStringList OpenCodeModels() {
	return {};
}

void RefreshOpenCodeModels(Fn<void()> done) {
	if (done) {
		done();
	}
}

void ShowModelPicker(not_null<Window::SessionController*>) {
}

// Voice messages went to Google through the same code. Telegram's own
// transcription keeps working.
bool CanTranscribe() {
	return false;
}

void Transcribe(
		const QByteArray &,
		const QString &,
		Fn<void(QString text, bool ok)> done) {
	if (done) {
		done(QString(), false);
	}
}

} // namespace Extera
