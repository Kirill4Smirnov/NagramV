package dev.nagramv.features.search;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses the text once per search so relative dates and senders stay stable across pages. */
public record ChatQuery<T>(String text, T sender, Type type, int minDate, int maxDate) {
    public enum Type {
        PHOTO, VIDEO, FILE, VOICE, ROUND, MUSIC, GIF, LINK, CONTACT, GEO, POLL, MENTION, PINNED;

        static Type parse(String value) {
            return switch (value) {
                case "doc", "document" -> FILE;
                case "url" -> LINK;
                case "location" -> GEO;
                default -> {
                    for (Type t : values()) if (t.name().equalsIgnoreCase(value)) yield t;
                    yield null;
                }
            };
        }
    }

    private static final Pattern TOKEN = Pattern.compile("\\S+");
    private static final Pattern USER = Pattern.compile("@?[a-z0-9_]{1,32}");

    public static <T> ChatQuery<T> plain(String text) {
        return new ChatQuery<>(text, null, null, 0, 0);
    }

    public boolean filtered() {
        return sender != null || type != null || minDate != 0 || maxDate != 0;
    }

    public static <T> ChatQuery<T> parse(String input, Clock clock, Function<String, T> resolve) {
        String trimmed = input.trim();
        if (trimmed.startsWith("#") || trimmed.startsWith("$") || !input.contains(":")) {
            return plain(input);
        }
        T sender = null;
        Type type = null;
        int min = 0, max = 0;
        StringBuilder text = new StringBuilder();
        Matcher tokens = TOKEN.matcher(input);
        while (tokens.find()) {
            String token = tokens.group();
            int colon = token.indexOf(':');
            if (colon > 0 && colon < token.length() - 1) {
                String op = token.substring(0, colon).toLowerCase(Locale.ROOT);
                String value = token.substring(colon + 1).toLowerCase(Locale.ROOT);
                switch (op) {
                    case "from" -> {
                        if (USER.matcher(value).matches()) {
                            T peer = resolve.apply(value.startsWith("@") ? value.substring(1) : value);
                            if (peer != null) {
                                sender = peer;
                                continue;
                            }
                        }
                    }
                    case "type" -> {
                        Type parsed = Type.parse(value);
                        if (parsed != null) {
                            type = parsed;
                            continue;
                        }
                    }
                    case "date", "after", "before" -> {
                        try {
                            LocalDate day = switch (value) {
                                case "today" -> LocalDate.now(clock);
                                case "yesterday" -> LocalDate.now(clock).minusDays(1);
                                default -> LocalDate.parse(value);
                            };
                            // messages.search excludes both bounds. Include midnight on the first day.
                            long start = day.atStartOfDay(clock.getZone()).toEpochSecond();
                            long end = day.plusDays(1).atStartOfDay(clock.getZone()).toEpochSecond();
                            if (start > 0 && end <= Integer.MAX_VALUE) {
                                if (!op.equals("before")) min = (int) start - 1;
                                if (!op.equals("after")) max = (int) (op.equals("date") ? end : start);
                                continue;
                            }
                        } catch (DateTimeException ignored) {
                            // Invalid dates, like other unknown operators, remain searchable text.
                        }
                    }
                }
            }
            if (text.length() != 0) text.append(' ');
            text.append(token);
        }
        ChatQuery<T> result = new ChatQuery<>(text.toString(), sender, type, min, max);
        return result.filtered() && (max == 0 || max > min + 1) ? result : plain(input);
    }
}
