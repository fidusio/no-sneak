package io.xlogistx.nosneak.app.ui;

import io.xlogistx.nosneak.ai.assistant.panels.HistoryMarker;
import io.xlogistx.nosneak.ai.model.AIChat;
import io.xlogistx.nosneak.ai.model.AIMessage;
import io.xlogistx.nosneak.ai.model.AIRequest;
import io.xlogistx.nosneak.ai.model.AIResponse;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.assistant.AssistantStorage;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The chat's history marker survives the store (2026-11-27): it is an entry on the chat's
 * property bag, so a chat saved with one reads back with it, and a chat saved after the marker
 * was cleared reads back without. A real installation, the app's own {@link AssistantStorage}.
 */
class ChatHistoryMarkerStoreTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static ShiroDSDomainSecurityManager dsm;

    @BeforeAll
    static void createStore() throws Exception {
        File dir = new File("target/no-sneak-setup-test/" + UUID.randomUUID().toString().substring(0, 8)).getAbsoluteFile();
        assertTrue(dir.mkdirs() || dir.isDirectory(), "cannot create " + dir);
        dsm = NoSneakStore.create(dir.getPath(), "V4ult-pass!".toCharArray(),
                new NoSneakStore.FirstRun(OPERATOR, OPERATOR_PWD.toCharArray(), "", null, null));
    }

    @AfterAll
    static void closeStore() {
        if (dsm != null) dsm.getDataStore().close();
    }

    @Test
    void theMarkerIsSavedWithTheChatAndClearedWithIt() {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            AssistantStorage storage = new AssistantStorage(ctx.session());
            AIChat chat = new AIChat("posture");
            for (int i = 1; i <= 3; i++) {
                AIMessage m = new AIMessage(new AIRequest("model", "q" + i, 1024));
                AIResponse r = new AIResponse();
                r.setContent("a" + i);
                m.setAIResponse(r);
                chat.addMessage(m);
            }
            HistoryMarker.set(chat, 2);
            AIChat saved = storage.saveChat(chat);

            AIChat read = storage.getAllChats().stream().filter(c -> saved.getGUID().equals(c.getGUID())).findFirst().orElseThrow();
            assertEquals(3, read.getMessages().size());
            assertEquals(2, HistoryMarker.startOf(read), "the marker comes back with the chat");

            HistoryMarker.clear(read);
            storage.saveChat(read);
            AIChat again = storage.getAllChats().stream().filter(c -> saved.getGUID().equals(c.getGUID())).findFirst().orElseThrow();
            assertEquals(0, HistoryMarker.startOf(again), "cleared, it stays cleared");
            assertEquals(3, again.getMessages().size(), "and no message went with it");
        } finally {
            ctx.session().logout();
        }
    }
}
