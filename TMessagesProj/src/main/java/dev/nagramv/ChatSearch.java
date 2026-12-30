package dev.nagramv;

import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;

import java.time.Clock;

import dev.nagramv.features.search.ChatQuery;
import xyz.nextalone.nagram.NaConfig;

public final class ChatSearch {
    private ChatSearch() {}

    public static ChatQuery<TLRPC.InputPeer> parse(String query, MessagesController controller) {
        if (!NaConfig.INSTANCE.getSearchOperators().Bool()) return ChatQuery.plain(query);
        return ChatQuery.parse(query, Clock.systemDefaultZone(), name -> name.equals("me")
                ? new TLRPC.TL_inputPeerSelf()
                : MessagesController.getInputPeer(controller.getUserOrChat(name)));
    }

    /** Typed filters take precedence over the corresponding picker, leaving topic and tags intact. */
    public static void apply(TLRPC.TL_messages_search request, ChatQuery<TLRPC.InputPeer> query) {
        request.q = query.text();
        request.min_date = query.minDate();
        request.max_date = query.maxDate();
        if (query.sender() != null) {
            request.from_id = query.sender();
            request.flags |= 1;
        }
        if (query.type() != null) {
            request.filter = switch (query.type()) {
                case PHOTO -> new TLRPC.TL_inputMessagesFilterPhotos();
                case VIDEO -> new TLRPC.TL_inputMessagesFilterVideo();
                case FILE -> new TLRPC.TL_inputMessagesFilterDocument();
                case VOICE -> new TLRPC.TL_inputMessagesFilterVoice();
                case ROUND -> new TLRPC.TL_inputMessagesFilterRoundVideo();
                case MUSIC -> new TLRPC.TL_inputMessagesFilterMusic();
                case GIF -> new TLRPC.TL_inputMessagesFilterGif();
                case LINK -> new TLRPC.TL_inputMessagesFilterUrl();
                case CONTACT -> new TLRPC.TL_inputMessagesFilterContacts();
                case GEO -> new TLRPC.TL_inputMessagesFilterGeo();
                case POLL -> new TLRPC.TL_inputMessagesFilterPoll();
                case MENTION -> new TLRPC.TL_inputMessagesFilterMyMentions();
                case PINNED -> new TLRPC.TL_inputMessagesFilterPinned();
            };
        }
    }
}
