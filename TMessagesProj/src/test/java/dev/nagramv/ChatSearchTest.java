package dev.nagramv;

import org.junit.Test;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;

import java.time.Clock;
import java.time.Instant;

import dev.nagramv.features.search.ChatQuery;

import static org.junit.Assert.*;

public class ChatSearchTest {
    @Test public void serializesTopicSenderTypeAndTimeOnEveryPage() {
        ChatQuery<TLRPC.InputPeer> query = ChatQuery.parse("from:me type:file date:2026-10-01 договор",
                Clock.systemUTC(), name -> new TLRPC.TL_inputPeerSelf());
        for (int offset : new int[]{0, 42}) {
            TLRPC.TL_messages_search request = topicSearch(offset);
            ChatSearch.apply(request, query);
            TLRPC.TL_messages_search expected = topicSearch(offset);
            expected.from_id = new TLRPC.TL_inputPeerSelf();
            expected.flags |= 1;
            expected.q = "договор";
            expected.filter = new TLRPC.TL_inputMessagesFilterDocument();
            expected.min_date = (int) Instant.parse("2026-10-01T00:00:00Z").getEpochSecond() - 1;
            expected.max_date = (int) Instant.parse("2026-10-02T00:00:00Z").getEpochSecond();
            assertArrayEquals(serialize(expected), serialize(request));
        }
    }

    @Test public void ordinaryQueryPreservesSenderAndFilterFromUi() {
        TLRPC.TL_messages_search request = topicSearch(0);
        request.from_id = new TLRPC.TL_inputPeerSelf();
        request.q = "ручной поиск";
        byte[] expected = serialize(request);
        ChatSearch.apply(request, ChatQuery.plain(request.q));
        assertArrayEquals(expected, serialize(request));
    }

    private static TLRPC.TL_messages_search topicSearch(int offset) {
        var request = new TLRPC.TL_messages_search();
        request.peer = new TLRPC.TL_inputPeerChat();
        request.flags = 2;
        request.top_msg_id = 331;
        request.offset_id = offset;
        request.limit = 21;
        request.filter = new TLRPC.TL_inputMessagesFilterEmpty();
        return request;
    }

    private static byte[] serialize(TLRPC.TL_messages_search request) {
        SerializedData data = new SerializedData();
        request.serializeToStream(data);
        return data.toByteArray();
    }
}
