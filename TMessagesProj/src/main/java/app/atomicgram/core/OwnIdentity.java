package app.atomicgram.core;

import org.telegram.messenger.BuildConfig;

import java.util.HashMap;

/** Who we are. The only place with our name, addresses and switches of our services. */
public final class OwnIdentity {

    public static final String NAME = "AtomicGram";

    /** Both are set in gradle.properties. Only BUILD decides what is newer. */
    public static final String VERSION = BuildConfig.OWN_VERSION;
    public static final int BUILD = BuildConfig.OWN_BUILD;

    /** Same value as APP_PACKAGE in gradle.properties, see tools/own/check.py. */
    public static final String PACKAGE = "io.github.prokurennyy.atomicgram";

    /** The system account. With the official value Android refuses the second app. */
    public static final String ACCOUNT_TYPE = PACKAGE;

    public static final String RELEASES_URL = "https://github.com/Prokurennyy/AtomicGram/releases";

    /** Only from our releases. Telegram would offer its own APK, not ours. */
    public static final boolean UPDATES_ENABLED = true;

    /**
     * Push needs our own Firebase project. Until then the app keeps a quiet
     * connection in the background, otherwise there would be no notifications.
     */
    public static final boolean PUSH_ENABLED = false;

    private static final String[] OWN_STRINGS = {"AppName", "AppNameBeta", "Page1Title", "TelegramVersion", "AppUpdate", "AppUpdateBeta"};

    private OwnIdentity() {}

    /** Translations come from the Telegram server and would bring the old name back. */
    public static HashMap<String, String> withoutOwnStrings(HashMap<String, String> strings) {
        HashMap<String, String> result = strings;
        for (String key : OWN_STRINGS) {
            if (result.containsKey(key)) {
                if (result == strings) {
                    result = new HashMap<>(strings);
                }
                result.remove(key);
            }
        }
        return result;
    }
}
