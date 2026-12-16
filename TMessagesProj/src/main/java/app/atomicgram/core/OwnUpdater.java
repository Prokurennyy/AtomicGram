package app.atomicgram.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.text.TextUtils;
import android.util.Log;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BetaUpdate;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.LaunchActivity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;

/**
 * Updates from our GitHub releases. Runs only when the app is opened: no timers
 * and no service. Public methods are called from the UI thread.
 *
 * The file is checked twice: its SHA-256 here and its signature by Android, which
 * refuses an update signed with another key.
 */
public final class OwnUpdater {

    private static final long CHECK_INTERVAL = 60 * 60 * 1000L;
    private static final int MAX_MANIFEST = 64 * 1024;
    private static final long MAX_APK = 300L * 1024 * 1024;

    private static final String TAG = "AtomicGram";

    private static OwnUpdater instance;

    public static OwnUpdater getInstance() {
        if (instance == null) {
            instance = new OwnUpdater();
        }
        return instance;
    }

    private String version;
    private int build;
    private String changelog;
    private String url;
    private String sha256;
    private boolean downloaded;
    private long lastCheck;

    private final ArrayList<Runnable> waiting = new ArrayList<>();
    private boolean checking;
    private boolean lastCheckOk = true;
    private volatile Download download;

    private OwnUpdater() {
        final SharedPreferences prefs = prefs();
        version = prefs.getString("version", null);
        build = prefs.getInt("build", 0);
        changelog = prefs.getString("changelog", null);
        url = prefs.getString("url", null);
        sha256 = prefs.getString("sha256", null);
        downloaded = prefs.getBoolean("downloaded", false);
        lastCheck = prefs.getLong("lastCheck", 0);
        if (build != 0 && build <= OwnIdentity.BUILD) {
            // This update is already installed.
            forget();
            save();
        }
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("own_updates", Context.MODE_PRIVATE);
    }

    /** Inside the app, in a folder that FileProvider may hand to the installer. */
    private static File target() {
        return new File(ApplicationLoader.getFilesDirFixed("cache"), "own_update.apk");
    }

    private static File partial() {
        return new File(ApplicationLoader.getFilesDirFixed("cache"), "own_update.part");
    }

    private void forget() {
        version = null;
        build = 0;
        changelog = null;
        url = null;
        sha256 = null;
        downloaded = false;
        target().delete();
        partial().delete();
    }

    private void save() {
        prefs().edit()
            .putString("version", version)
            .putInt("build", build)
            .putString("changelog", changelog)
            .putString("url", url)
            .putString("sha256", sha256)
            .putBoolean("downloaded", downloaded)
            .putLong("lastCheck", lastCheck)
            .apply();
    }

    public BetaUpdate getUpdate() {
        return build > OwnIdentity.BUILD ? new BetaUpdate(version, build, changelog) : null;
    }

    public File getFile() {
        if (!downloaded) {
            return null;
        }
        final File file = target();
        if (!file.exists()) {
            downloaded = false;
            save();
            return null;
        }
        return file;
    }

    public boolean isDownloading() {
        return download != null;
    }

    public float getProgress() {
        final Download current = download;
        return current == null ? 0 : current.progress;
    }

    public boolean isLastCheckOk() {
        return lastCheckOk;
    }

    public void check(boolean force, Runnable whenDone) {
        final long sinceCheck = Math.abs(System.currentTimeMillis() - lastCheck);
        if (!checking && (isDownloading() || !force && sinceCheck < CHECK_INTERVAL)) {
            if (whenDone != null) {
                whenDone.run();
            }
            return;
        }
        if (whenDone != null) {
            // Android may recreate the screen during the first check. The new one
            // has to wait for the same answer, the old one cannot show anything.
            waiting.add(whenDone);
        }
        if (checking) {
            return;
        }
        checking = true;
        final Thread thread = new Thread(() -> {
            JSONObject json = null;
            try {
                json = new JSONObject(readManifest());
            } catch (Throwable e) {
                FileLog.e(e);
            }
            final JSONObject result = json;
            AndroidUtilities.runOnUIThread(() -> {
                checking = false;
                lastCheckOk = result != null;
                if (result != null) {
                    apply(result);
                }
                Log.i(TAG, "update check: " + (result == null ? "failed" : "build " + build + ", here " + OwnIdentity.BUILD));
                final ArrayList<Runnable> callbacks = new ArrayList<>(waiting);
                waiting.clear();
                for (Runnable callback : callbacks) {
                    callback.run();
                }
            });
        }, "own-update-check");
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }

    private void apply(JSONObject json) {
        lastCheck = System.currentTimeMillis();
        final int newBuild = json.optInt("build");
        final String newVersion = json.optString("version");
        final String newUrl = json.optString("url");
        final String newSha = json.optString("sha256").toLowerCase();
        if (newBuild <= OwnIdentity.BUILD) {
            if (build != 0) {
                forget();
            }
        } else if (TextUtils.isEmpty(newVersion) || !isOurs(newUrl) || !newSha.matches("[0-9a-f]{64}")) {
            FileLog.e("own update: bad manifest");
        } else {
            if (!newSha.equals(sha256)) {
                forget();
            }
            build = newBuild;
            version = newVersion;
            url = newUrl;
            sha256 = newSha;
            changelog = json.optString("changelog");
        }
        save();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateAvailable);
    }

    /** The APK must lie next to the manifest: same server, same repository. */
    private static boolean isOurs(String address) {
        final String manifest = BuildConfig.OWN_UPDATE_URL;
        final int end = manifest.indexOf("/android-channel/");
        return end > 0 && address.startsWith(manifest.substring(0, end + 1)) && !address.contains("..");
    }

    public void download() {
        if (isDownloading() || build <= OwnIdentity.BUILD || getFile() != null) {
            return;
        }
        final Download current = new Download(url, sha256);
        download = current;
        final Thread thread = new Thread(() -> {
            boolean ok = false;
            try {
                current.run();
                ok = true;
            } catch (Throwable e) {
                FileLog.e(e);
            }
            final boolean success = ok;
            AndroidUtilities.runOnUIThread(() -> {
                if (download != current) {
                    return;
                }
                download = null;
                downloaded = success && partial().renameTo(target());
                if (!downloaded) {
                    partial().delete();
                }
                save();
                Log.i(TAG, "update download: " + (downloaded ? "ok" : "failed"));
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateAvailable);
                if (downloaded && !ApplicationLoader.mainInterfacePaused && LaunchActivity.instance != null) {
                    // Offers to install it right away.
                    ApplicationLoader.applicationLoaderInstance.showCustomUpdateAppPopup(LaunchActivity.instance, getUpdate(), UserConfig.selectedAccount);
                }
            });
        }, "own-update-download");
        thread.start();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateLoading);
    }

    public void cancel() {
        final Download current = download;
        if (current != null) {
            current.cancelled = true;
            download = null;
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateAvailable);
        }
    }

    private static HttpURLConnection open(String address) throws IOException {
        final HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(30000);
        connection.setUseCaches(false);
        connection.setRequestProperty("User-Agent", OwnIdentity.NAME + "/" + OwnIdentity.VERSION);
        if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
            final int code = connection.getResponseCode();
            connection.disconnect();
            throw new IOException("own update: HTTP " + code);
        }
        return connection;
    }

    private static String readManifest() throws IOException {
        final HttpURLConnection connection = open(BuildConfig.OWN_UPDATE_URL);
        try (InputStream in = connection.getInputStream()) {
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            final byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
                if (out.size() > MAX_MANIFEST) {
                    throw new IOException("own update: manifest is too big");
                }
            }
            return out.toString("UTF-8");
        } finally {
            connection.disconnect();
        }
    }

    private static final class Download {
        private final String url;
        private final String sha256;
        volatile boolean cancelled;
        volatile float progress;

        Download(String url, String sha256) {
            this.url = url;
            this.sha256 = sha256;
        }

        void run() throws Exception {
            if (cancelled) {
                throw new IOException("own update: cancelled");
            }
            // A cancelled download may still write to the old file for a moment.
            partial().delete();
            final File file = partial();
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            final HttpURLConnection connection = open(url);
            try (InputStream in = connection.getInputStream(); OutputStream out = new FileOutputStream(file)) {
                final long total = connection.getContentLength();
                final byte[] buffer = new byte[64 * 1024];
                long done = 0;
                int shown = 0;
                int read;
                while ((read = in.read(buffer)) > 0) {
                    if (cancelled) {
                        throw new IOException("own update: cancelled");
                    }
                    out.write(buffer, 0, read);
                    digest.update(buffer, 0, read);
                    done += read;
                    if (done > MAX_APK) {
                        throw new IOException("own update: file is too big");
                    }
                    if (total > 0) {
                        progress = done / (float) total;
                        final int percent = (int) (progress * 100);
                        if (percent != shown) {
                            shown = percent;
                            AndroidUtilities.runOnUIThread(() -> NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateLoading));
                        }
                    }
                }
            } finally {
                connection.disconnect();
            }
            final StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest()) {
                hex.append(String.format("%02x", b));
            }
            if (!hex.toString().equals(sha256)) {
                throw new IOException("own update: wrong checksum");
            }
            final PackageManager manager = ApplicationLoader.applicationContext.getPackageManager();
            final PackageInfo info = manager.getPackageArchiveInfo(file.getAbsolutePath(), 0);
            if (info == null || !ApplicationLoader.applicationContext.getPackageName().equals(info.packageName)) {
                throw new IOException("own update: not our application");
            }
        }
    }
}
