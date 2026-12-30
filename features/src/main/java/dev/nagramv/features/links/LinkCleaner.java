package dev.nagramv.features.links;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Remove only known tracking fields. Never decode and re-encode a retained value. */
public final class LinkCleaner {
    private LinkCleaner() {}

    private static final Pattern URL = Pattern.compile(
            "(?i)(?<![\\p{L}\\p{N}_./@=%+-])(?:https?://|(?:www\\.|m\\.|music\\.)?(?:youtube\\.com|youtu\\.be)/)"
                    + "[^\\s\\p{Z}<>\\\"‘’“”«»`]+");

    public record Removal(int start, int end) {}

    public static String clean(String text) {
        List<Removal> ranges = removals(text);
        if (ranges.isEmpty()) return text;
        StringBuilder result = new StringBuilder(text.length());
        int pos = 0;
        for (Removal range : ranges) {
            result.append(text, pos, range.start());
            pos = range.end();
        }
        return result.append(text, pos, text.length()).toString();
    }

    /** UTF-16 offsets, also usable on Android spans when applied from right to left. */
    public static List<Removal> removals(String text) {
        if (text == null || text.indexOf('?') < 0) return List.of();
        List<Removal> ranges = new ArrayList<>();
        Matcher links = URL.matcher(text);
        while (links.find()) {
            int end = links.end();
            while (end > links.start() && ".,;:!?)]}…'".indexOf(text.charAt(end - 1)) >= 0) end--;
            inspect(text.substring(links.start(), end), links.start(), ranges);
        }
        return ranges;
    }

    private static void inspect(String url, int offset, List<Removal> ranges) {
        if (url.indexOf('?') < 0) return;
        URI uri;
        try {
            uri = new URI(url.regionMatches(true, 0, "http", 0, 4) ? url : "https://" + url);
        } catch (URISyntaxException invalidUrl) {
            return;
        }
        String raw = uri.getRawQuery();
        if (uri.getHost() == null || uri.getRawUserInfo() != null || raw == null || raw.isEmpty()) return;
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        boolean youtube = domain(host, "youtu.be") || domain(host, "youtube.com") || domain(host, "youtube-nocookie.com");
        int start = offset + url.indexOf('?') + 1;
        int mark = ranges.size();
        int dropStart = -1;
        for (int p = 0; p <= raw.length();) {
            int end = raw.indexOf('&', p);
            if (end < 0) end = raw.length();
            String field = raw.substring(p, end);
            int eq = field.indexOf('=');
            String key = (eq < 0 ? field : field.substring(0, eq)).toLowerCase(Locale.ROOT);
            if (protectedQuery(key)) {
                ranges.subList(mark, ranges.size()).clear();
                return;
            }
            boolean drop = key.startsWith("utm_") || switch (key) {
                case "fbclid", "gclid", "dclid", "yclid", "msclkid", "twclid", "ttclid",
                        "gbraid", "wbraid", "mc_cid", "mc_eid", "_ga", "_gl" -> true;
                case "si" -> youtube || domain(host, "spotify.com");
                case "feature", "ab_channel" -> youtube;
                case "igsh", "igshid" -> domain(host, "instagram.com");
                default -> false;
            };
            if (drop && dropStart < 0) dropStart = p;
            if (!drop && dropStart >= 0) {
                ranges.add(new Removal(start + dropStart, start + p));
                dropStart = -1;
            }
            p = end + 1;
        }
        // For a final run remove its leading '&' (or '?' if the entire query is gone).
        if (dropStart >= 0) ranges.add(new Removal(start + dropStart - 1, start + raw.length()));
    }

    private static boolean protectedQuery(String key) {
        return key.startsWith("x-amz-") || key.startsWith("x-goog-") || switch (key) {
            case "sig", "signature", "hmac", "oauth_signature", "key-pair-id", "token",
                    "access_token", "id_token", "code", "state", "redirect_uri" -> true;
            default -> false;
        };
    }

    private static boolean domain(String host, String domain) {
        return host.equals(domain) || host.endsWith("." + domain);
    }
}
