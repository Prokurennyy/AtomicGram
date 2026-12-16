package app.atomicgram.core;

/** What the app does by itself, without being asked. */
public final class OwnPolicy {

    /**
     * Effects start in the power saving preset on every phone, also on a fast one.
     * Only the default: each effect can be turned on in Settings - Power Saving.
     */
    public static final boolean ECONOMY_BY_DEFAULT = true;

    /** "Premium for SMS": the phone sends paid SMS for Telegram. Removed. */
    public static final boolean SMS_JOBS = false;

    private OwnPolicy() {}
}
