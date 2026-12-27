package dev.nagramv.features.login;

/** The API identity used by all accounts until the next process restart. */
public final class TelegramApi {
    public final int id;
    public final String hash;
    public final boolean custom;

    private TelegramApi(int id, String hash, boolean custom) {
        this.id = id;
        this.hash = hash;
        this.custom = custom;
    }

    public static TelegramApi select(int builtInId, String builtInHash,
                                     boolean useCustom, int customId, String customHash) {
        if (useCustom && customId > 0 && validHash(customHash)) {
            return new TelegramApi(customId, customHash, true);
        }
        return new TelegramApi(builtInId, builtInHash, false);
    }

    public static int parseId(String value) {
        if (!value.matches("[1-9][0-9]{0,9}")) return 0;
        long id = Long.parseLong(value);
        return id <= Integer.MAX_VALUE ? (int) id : 0;
    }

    public static boolean validHash(String value) {
        return value != null && value.matches("[0-9a-fA-F]{32}");
    }
}
