package dev.nagramv.features.links;

import org.junit.Test;

import static org.junit.Assert.*;

public class LinkCleanerTest {
    private void check(String expected, String original) {
        assertEquals(expected, LinkCleaner.clean(original));
        assertSame(expected, LinkCleaner.clean(expected));
        StringBuilder spans = new StringBuilder(original);
        var edits = LinkCleaner.removals(original);
        for (int i = edits.size() - 1; i >= 0; --i) {
            spans.delete(edits.get(i).start(), edits.get(i).end());
        }
        assertEquals(expected, spans.toString());
    }

    @Test public void youtubeSharing() {
        check("https://youtu.be/abc_123", "https://youtu.be/abc_123?si=0123_ab-c");
        check("https://www.youtube.com/watch?v=vID&t=90&list=PL123&index=7#here",
                "https://www.youtube.com/watch?si=xx&v=vID&feature=shared&t=90&list=PL123&index=7&ab_channel=example#here");
        check("music.youtube.com/watch?v=abc", "music.youtube.com/watch?v=abc&si=xx");
        check("https://m.youtube.com/shorts/id?t=1m2s", "https://m.youtube.com/shorts/id?si=ab&t=1m2s");
        check("youtu.be/id#t=1m", "youtu.be/id?si=test#t=1m");
    }

    @Test public void preservesProseEmojiAndPunctuation() {
        check("🎥 Смотри (https://youtu.be/a), потом «https://site.org/p?q=а».",
                "🎥 Смотри (https://youtu.be/a?si=abc), потом «https://site.org/p?utm_source=x&q=а&fbclid=id».");
        check("a https://site.org?id=1!\nhttps://site.org/", "a https://site.org?id=1&gclid=a!\nhttps://site.org/?UTM_TERM=b");
    }

    @Test public void leavesUsefulParametersByteForByte() {
        check("https://example.org/p?a=a+b%2F3&ref=abc&a=55#utm_source=fragment",
                "https://example.org/p?a=a+b%2F3&utm_source=1&ref=abc&a=55&yclid=x#utm_source=fragment");
        check("https://youtu.be/x?t=40", "https://youtu.be/x?si=abc&si=def&t=40&fbclid=1&gclid=2");
        check("https://instagram.com/reel/id/", "https://instagram.com/reel/id/?igsh=abc");
    }

    @Test public void onlyAppliesSiteRulesToMatchingHosts() {
        for (String url : new String[]{"https://notyoutube.com/watch?v=1&si=2", "https://youtube.com.example.org/?si=x",
                "https://youtube.com@other.org/?si=x", "https://example.org/?si=id&feature=1",
                "tg://resolve?domain=bot&start=utm_source", "https://x.org/?next=https://youtu.be/id?si=abc",
                "https://site.org/#?utm_source=1", "not-a-url?utm_source=x", "https://a.org?utm_source=%zz"}) {
            assertSame(url, LinkCleaner.clean(url));
        }
    }

    @Test public void preservesSignedAndLoginLinks() {
        for (String name : new String[]{"X-Amz-Signature", "sig", "Signature", "X-Goog-Credential", "code", "state", "token"}) {
            String link = "https://example.org/?utm_medium=a&q=b&" + name + "=c&gclid=d";
            check("https://youtu.be/x " + link, "https://youtu.be/x?si=one " + link);
        }
    }
}
