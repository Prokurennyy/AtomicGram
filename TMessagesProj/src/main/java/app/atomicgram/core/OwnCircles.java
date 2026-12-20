package app.atomicgram.core;

import android.os.Build;

import androidx.media3.common.Format;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.VideoPlayer;
import org.telegram.ui.LaunchActivity;

/**
 * A round video that does not start: Telegram only logs the error and leaves its first, often black, frame on the screen
 * as if it played. Here it is started once more, and if that does not help either, the reason is shown.
 */
public final class OwnCircles {

    private static final int READY_MS = 4000, LOADING_MS = 15000;

    private static MessageObject retried;

    private OwnCircles() {}

    /** The player has just been started. */
    public static void watch(VideoPlayer player, MessageObject message) {
        AndroidUtilities.runOnUIThread(() -> check(player, message, false), READY_MS);
        AndroidUtilities.runOnUIThread(() -> check(player, message, true), LOADING_MS);
    }

    private static void check(VideoPlayer player, MessageObject message, boolean loading) {
        if (player.player == null || !player.isPlaying() || player.getCurrentPosition() > 0 || !isCurrent(message)) {
            return;
        }
        final int state = player.getPlaybackState();
        if (state == Player.STATE_READY) {
            failed(player, message, "READY, 0 ms", true);
        } else if (loading && state == Player.STATE_BUFFERING) {
            failed(player, message, "BUFFERING", false); // a slow network: starting again would only lose time
        }
    }

    public static void failed(VideoPlayer player, MessageObject message, Throwable error) {
        if (isCurrent(message)) {
            failed(player, message, describe(error), true);
        }
    }

    private static boolean isCurrent(MessageObject message) {
        return MediaController.getInstance().isPlayingMessage(message) && !MediaController.getInstance().isMessagePaused();
    }

    private static void failed(VideoPlayer player, MessageObject message, String reason, boolean again) {
        final String text = reason + "\n" + describe(player, message);
        FileLog.e("round video: " + text);
        if (again && retried != message && !message.isRoundOnce()) {
            retried = message;
            MediaController.getInstance().cleanupPlayer(true, true);
            AndroidUtilities.runOnUIThread(() -> MediaController.getInstance().playMessage(message), 150);
            return;
        }
        retried = null;
        if (again) {
            MediaController.getInstance().cleanupPlayer(true, true); // the preview is back instead of a black circle
        }
        final BaseFragment fragment = LaunchActivity.getLastFragment();
        if (fragment != null && fragment.getParentActivity() != null) {
            fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider())
                .setTitle("Кружок не запустился")
                .setMessage(text)
                .setPositiveButton(LocaleController.getString(R.string.OK), null)
                .create());
        }
    }

    private static String describe(Throwable error) {
        final StringBuilder text = new StringBuilder();
        for (int i = 0; error != null && i < 4; i++, error = error.getCause()) {
            if (i > 0) {
                text.append("\n");
            }
            if (error instanceof PlaybackException) {
                text.append(((PlaybackException) error).getErrorCodeName()).append(": ");
            }
            final String message = String.valueOf(error.getMessage());
            text.append(message, 0, Math.min(message.length(), 200));
        }
        return text.toString();
    }

    private static String describe(VideoPlayer player, MessageObject message) {
        String formats = "";
        if (player.player != null) {
            formats = name(player.player.getVideoFormat()) + ", " + name(player.player.getAudioFormat());
        }
        final boolean saved = FileLoader.getInstance(message.currentAccount).getPathToMessage(message.messageOwner).exists();
        return formats + (saved ? ", file" : ", stream") + "\n" + Build.MODEL + ", Android " + Build.VERSION.SDK_INT;
    }

    private static String name(Format format) {
        return format == null ? "-" : format.sampleMimeType + " " + format.codecs;
    }
}
