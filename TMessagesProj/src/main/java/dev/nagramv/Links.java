package dev.nagramv;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.URLSpan;

import org.telegram.ui.Components.URLSpanReplacement;

import java.util.List;

import dev.nagramv.features.links.LinkCleaner;
import xyz.nextalone.nagram.NaConfig;

public final class Links {
    private Links() {}

    public static String clean(String text) {
        return text != null && text.indexOf('?') >= 0 && NaConfig.INSTANCE.getCleanTrackingLinks().Bool()
                ? LinkCleaner.clean(text) : text;
    }

    /** Clean a copy before Telegram computes entity offsets. Never edit the original message. */
    public static CharSequence cleanText(CharSequence text) {
        if (text == null || !NaConfig.INSTANCE.getCleanTrackingLinks().Bool()) return text;
        String plain = text.toString();
        if (!(text instanceof Spanned spans)) return LinkCleaner.clean(plain);

        List<LinkCleaner.Removal> ranges = LinkCleaner.removals(plain);
        SpannableStringBuilder result = null;
        for (URLSpan span : spans.getSpans(0, text.length(), URLSpan.class)) {
            String url = span.getURL();
            String cleaned = LinkCleaner.clean(url);
            if (url == null || url.equals(cleaned)) continue;
            if (result == null) result = new SpannableStringBuilder(text);
            result.removeSpan(span);
            URLSpan replacement = span instanceof URLSpanReplacement link
                    ? new URLSpanReplacement(cleaned, link.getTextStyleRun()) : new URLSpan(cleaned);
            result.setSpan(replacement, spans.getSpanStart(span), spans.getSpanEnd(span), spans.getSpanFlags(span));
        }
        if (ranges.isEmpty()) return result != null ? result : text;
        if (result == null) result = new SpannableStringBuilder(text);
        for (int i = ranges.size() - 1; i >= 0; i--) {
            LinkCleaner.Removal range = ranges.get(i);
            result.delete(range.start(), range.end());
        }
        return result;
    }
}
