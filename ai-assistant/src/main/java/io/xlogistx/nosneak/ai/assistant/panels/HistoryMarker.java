package io.xlogistx.nosneak.ai.assistant.panels;

import io.xlogistx.nosneak.ai.model.AIChat;
import io.xlogistx.nosneak.ai.model.AIMessage;
import io.xlogistx.nosneak.ai.model.AIRequest;
import io.xlogistx.nosneak.ai.model.AIResponse;
import org.zoxweb.shared.util.NVEntity;

/**
 * Where a chat's history starts when <i>Send history</i> is ticked (2026-11-27; the maintainer:
 * "sometimes there's a lot of stuff in the past that I'm not interested in … add a marker from
 * where the history could be sent"). Pure rules, no Swing.
 * <p>
 * The marker is a count: the number of leading messages that are <b>not</b> sent. 0 is no marker
 * (the whole conversation); the chat's size is "from the next prompt on". It is kept as the entry
 * {@value #KEY} on the chat's own property bag, so it is saved with the chat and no entity
 * changes. A count and not a message id, because a prompt just sent has no id until the store
 * has saved it, and messages are never removed from the middle of a chat.
 */
public final class HistoryMarker {

    /** The property-bag entry on the {@link AIChat}. */
    public static final String KEY = "history-start";

    private HistoryMarker() {
    }

    /** How many leading messages are left out, between 0 and the chat's size; 0 for no chat, no entry or an unreadable one. */
    public static int startOf(AIChat chat) {
        if (chat == null) return 0;
        Object value = chat.getProperties().getValue(KEY);
        if (value == null) return 0;
        try {
            int start = Integer.parseInt(value.toString().trim());
            return Math.max(0, Math.min(start, chat.getMessages().size()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static boolean isSet(AIChat chat) {
        return startOf(chat) > 0;
    }

    /** History starts at message {@code start} (0-based); 0 or less removes the marker. */
    public static void set(AIChat chat, int start) {
        if (chat == null) return;
        if (start <= 0) chat.getProperties().remove(KEY);
        else chat.getProperties().build(KEY, Integer.toString(Math.min(start, chat.getMessages().size())));
    }

    public static void clear(AIChat chat) {
        set(chat, 0);
    }

    /**
     * The conversation as it goes on the wire with <i>Send history</i> ticked: every turn from
     * {@code start} on as {@code Human:} / {@code Assistant:} lines, closed by the
     * {@code Assistant:} cue. A past turn's text attachments go with its {@code Human:} line;
     * the current turn's ({@code current}) travel separately, with the skills.
     */
    public static String wire(AIChat chat, AIMessage current, int start) {
        StringBuilder sb = new StringBuilder();
        int index = 0;
        for (NVEntity e : chat.getMessages().values()) {
            AIMessage m = (AIMessage) e;
            // the prompt being sent always goes, whatever the marker says
            if (index++ < start && m != current) continue;
            AIRequest req = m.getAIRequest();
            AIResponse res = m.getAIResponse();
            if (req != null && req.getContent() != null) {
                sb.append("Human: ").append(req.getContent()).append("\n\n");
                if (m != current) {
                    String past = SourceSupport.block(ChatPanel.textSourcesOf(req));
                    if (!past.isEmpty()) sb.append(past).append("\n\n");
                }
            }
            if (res != null && res.getContent() != null)
                sb.append("Assistant: ").append(res.getContent()).append("\n\n");
        }
        return sb.append("Assistant:").toString();
    }
}
