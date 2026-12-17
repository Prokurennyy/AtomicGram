package app.atomicgram.core;

/** What the app does by itself, without being asked. */
public final class OwnPolicy {

    /**
     * Effects start in the power saving preset on every phone, also on a fast one.
     * Only the default: each effect can be turned on in Settings - Power Saving.
     */
    public static final boolean ECONOMY_BY_DEFAULT = true;

    /** The same, but the panels are glass where the phone can draw it. */
    public static final boolean GLASS_BY_DEFAULT = true;

    /** "Premium for SMS": the phone sends paid SMS for Telegram. Removed. */
    public static final boolean SMS_JOBS = false;

    /**
     * Speech does not turn into text while a voice message is being recorded.
     * Only the default: Settings - Chat Settings - Dictation and captions turns it on.
     * While it is off the microphone has no gestures of dictation either.
     */
    public static final boolean LIVE_TEXT_BY_DEFAULT = false;

    private OwnPolicy() {}
}
