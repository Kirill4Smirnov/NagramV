package dev.nagramv.features.about;

import java.util.Locale;

/** Identifies the fork build and the Telegram release it was based on. */
public final class BuildLabel {
    private BuildLabel() {}

    public static String format(String version, int build, int telegramBuild,
                                String abi, String type, boolean logs, long timestamp) {
        if ("release".equals(type) && !logs) {
            version = version.split("-", 2)[0];
        }
        return "Nagram V v" + version + " (" + build + ", TG " + telegramBuild + ") "
                + abi.toLowerCase(Locale.ROOT) + " " + type
                + (logs && timestamp > 0 ? " " + timestamp : "");
    }
}
