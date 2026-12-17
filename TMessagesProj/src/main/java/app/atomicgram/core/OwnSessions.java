package app.atomicgram.core;

import java.util.Locale;

/** Our own sessions in Settings, Devices. */
public final class OwnSessions {

    private OwnSessions() {}

    /**
     * The server takes the platform from the registration of the API key. Windows
     * and Android share one key, so the system of the device is more reliable.
     */
    public static String platform(String platform, String appName, String systemVersion) {
        if (appName == null || systemVersion == null
                || !appName.toLowerCase(Locale.ROOT).contains("atomicgram")) {
            return platform;
        }
        String system = systemVersion.toLowerCase(Locale.ROOT);
        if (system.startsWith("sdk ") || system.contains("android")) {
            return "android";
        } else if (system.contains("windows")) {
            return "windows";
        }
        return platform;
    }
}
