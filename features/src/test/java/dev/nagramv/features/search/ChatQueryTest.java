package dev.nagramv.features.search;

import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.Assert.*;

public class ChatQueryTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-29T21:30:00Z"), ZoneId.of("Europe/Berlin"));

    private ChatQuery<String> parse(String input) {
        return ChatQuery.parse(input, CLOCK, s -> s.equals("alex") || s.equals("me") ? s : null);
    }

    @Test public void combinesFiltersAnywhereInQuery() {
        ChatQuery<String> q = parse("итог FROM:@Alex after:2026-02-01 type:FILE договор before:2026-03-01");
        assertEquals("итог договор", q.text());
        assertEquals("alex", q.sender());
        assertEquals(ChatQuery.Type.FILE, q.type());
        assertEquals(Instant.parse("2026-01-31T23:00:00Z").getEpochSecond() - 1, q.minDate());
        assertEquals(Instant.parse("2026-02-28T23:00:00Z").getEpochSecond(), q.maxDate());
    }

    @Test public void dayIncludesMidnightAndHandlesDst() {
        ChatQuery<String> q = parse("date:today from:me");
        assertEquals("", q.text());
        assertEquals("me", q.sender());
        assertEquals(Instant.parse("2026-03-28T23:00:00Z").getEpochSecond() - 1, q.minDate());
        assertEquals(23 * 3600, q.maxDate() - q.minDate() - 1);
        assertEquals(q.minDate() + 1, parse("date:yesterday").maxDate());
        assertEquals(q, parse("from:me date:2026-03-29"));
    }

    @Test public void unknownWordsAndSendersRemainText() {
        ChatQuery<String> q = parse("from:unknown link:https://test type:new date:2026-02-29 type:url");
        assertNull(q.sender());
        assertEquals("from:unknown link:https://test type:new date:2026-02-29", q.text());
        assertEquals(ChatQuery.Type.LINK, q.type());
    }

    @Test public void normalSearchAndTagsStayUntouched() {
        for (String s : new String[]{"", "  a   b:c  ", "#trip type:video", " $USD from:me", "date:2044-01-01",
                "after:2026-03-29 before:2026-03-28", "from:alex@example.org", "type:"}) {
            assertEquals(ChatQuery.plain(s), parse(s));
        }
    }

    @Test public void everyTypeWorksWithoutKeywords() {
        for (ChatQuery.Type type : ChatQuery.Type.values()) {
            ChatQuery<String> q = parse("type:" + type);
            assertEquals("", q.text());
            assertEquals(type, q.type());
        }
        assertEquals(parse("type:doc"), parse("type:document"));
        assertEquals(parse("type:geo"), parse("type:location"));
    }
}
