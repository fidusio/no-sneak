package io.xlogistx.nosneak.ai.assistant.panels;

import io.xlogistx.nosneak.ai.model.AIChat;
import io.xlogistx.nosneak.ai.model.AIMessage;
import io.xlogistx.nosneak.ai.model.AIRequest;
import io.xlogistx.nosneak.ai.model.AIResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The chat's history marker (2026-11-27): a count of leading messages left out, kept on the
 * chat's property bag, clamped to the chat, and what goes on the wire from it on.
 */
public class HistoryMarkerTest {

    /** A chat of {@code turns} answered turns: q1/a1, q2/a2, … */
    public static AIChat chat(int turns) {
        AIChat chat = new AIChat("posture");
        for (int i = 1; i <= turns; i++) {
            AIMessage m = new AIMessage(new AIRequest("model", "q" + i, 1024));
            AIResponse r = new AIResponse();
            r.setContent("a" + i);
            m.setAIResponse(r);
            chat.addMessage(m);
        }
        return chat;
    }

    @Test
    public void theMarkerIsACountOnTheChatsPropertyBag() {
        AIChat chat = chat(3);
        assertEquals(0, HistoryMarker.startOf(chat), "no marker: the whole conversation");
        assertFalse(HistoryMarker.isSet(chat));
        assertEquals(0, HistoryMarker.startOf(null));

        HistoryMarker.set(chat, 2);
        assertEquals(2, HistoryMarker.startOf(chat));
        assertTrue(HistoryMarker.isSet(chat));
        assertEquals("2", String.valueOf((Object) chat.getProperties().getValue(HistoryMarker.KEY)), "saved with the chat");

        HistoryMarker.set(chat, 99);
        assertEquals(3, HistoryMarker.startOf(chat), "never past the end: from the next prompt on");

        HistoryMarker.clear(chat);
        assertEquals(0, HistoryMarker.startOf(chat));
        assertNull(chat.getProperties().get(HistoryMarker.KEY), "cleared, the entry is gone");

        chat.getProperties().build(HistoryMarker.KEY, "soon");
        assertEquals(0, HistoryMarker.startOf(chat), "an unreadable entry is no marker");
        chat.getProperties().build(HistoryMarker.KEY, "-4");
        assertEquals(0, HistoryMarker.startOf(chat));
    }

    @Test
    public void theWireStartsAtTheMarker() {
        AIChat chat = chat(3);
        AIMessage current = new AIMessage(new AIRequest("model", "now", 1024));
        chat.addMessage(current);

        assertEquals("Human: q1\n\nAssistant: a1\n\nHuman: q2\n\nAssistant: a2\n\nHuman: q3\n\nAssistant: a3\n\nHuman: now\n\nAssistant:",
                HistoryMarker.wire(chat, current, 0), "no marker: everything");
        assertEquals("Human: q3\n\nAssistant: a3\n\nHuman: now\n\nAssistant:",
                HistoryMarker.wire(chat, current, 2), "from the third turn on");
        assertEquals("Human: now\n\nAssistant:",
                HistoryMarker.wire(chat, current, 3), "from the next prompt on: the new prompt alone");
        assertEquals("Human: now\n\nAssistant:",
                HistoryMarker.wire(chat, current, 4), "the prompt being sent always goes");
    }
}
