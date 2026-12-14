package io.xlogistx.nosneak.ai.assistant.panels;

import io.xlogistx.gui.*;
import io.xlogistx.nosneak.ai.AIProvider;
import io.xlogistx.nosneak.ai.assistant.AIAPIProvider;
import io.xlogistx.nosneak.ai.assistant.AIAssistantUtil;
import io.xlogistx.nosneak.ai.assistant.AssistantCallback;
import io.xlogistx.nosneak.ai.assistant.AssistantContext;
import io.xlogistx.nosneak.ai.assistant.ModelFilter;
import io.xlogistx.nosneak.ai.assistant.SpeechInput;
import io.xlogistx.nosneak.ai.assistant.AssistantMDDecoder;
import io.xlogistx.nosneak.ai.assistant.AssistantUtil;
import io.xlogistx.nosneak.ai.model.*;
import io.xlogistx.s2t.S2TException;
import io.xlogistx.s2t.SpeechToText;
import io.xlogistx.s2t.Transcript;
import io.xlogistx.s2t.TranscriptListener;
import net.miginfocom.swing.MigLayout;
import org.zoxweb.server.io.UByteArrayInputStream;
import org.zoxweb.shared.security.AccessSecurityException;
import org.zoxweb.shared.util.GetNameDescriptionDisplay;
import org.zoxweb.shared.util.NVEntity;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static io.xlogistx.nosneak.ai.assistant.AssistantUtil.chatBubble;
import static io.xlogistx.nosneak.ai.assistant.panels.PanelSupport.fillModels;
import static io.xlogistx.nosneak.ai.assistant.panels.PanelSupport.fillProviders;
import static io.xlogistx.nosneak.ai.assistant.panels.PanelSupport.providerRenderer;
import static io.xlogistx.nosneak.ai.assistant.panels.PanelSupport.showErrorDialog;

/**
 * The Chat page (merged with Chat History on 2026-10-26, in the house list look): the list of
 * chats — {@link ChatHistoryPanel}, with its New chat / Edit chat forms — is the page, and the
 * open conversation is a page that replaces it (All chats goes back). The sidebar lands on the
 * conversation when a chat is open, on the list otherwise ({@link #showCurrent()}).
 */
public class ChatPanel extends JPanel {

    private final AssistantContext ctx;

    private Consumer<String> onSaveAsSkill;
    /** The host's save targets (label to handler), one "Save as &lt;label&gt;" button per assistant bubble. */
    private final Map<String, BiConsumer<String, String>> saveTargets = new LinkedHashMap<>();

    /** {@code list} = the chats (and their forms), {@code chat} = the open conversation. */
    private final CardStack chatCards = new CardStack();
    private final ChatHistoryPanel history;
    /** Holds the conversation page, rebuilt per {@link #showConversation()} (the title is the chat's). */
    private final JPanel chatHost = new JPanel(new BorderLayout());
    /** Set when a form (Edit, New chat) was opened from the conversation, so closing it returns there. */
    private boolean returnToConversation;
    /** The conversation page's once-built pieces, re-framed by every {@link #showConversation()}. */
    private JPanel headActions;
    private JPanel options;
    private JPanel surface;

    private JPanel transcript;
    private JScrollPane transcriptScroll;
    private JTextArea composer;

    /** The model combo is its own filter (2026-10-28, gui-audio {@code FilterComboBox}): typing narrows it through the {@code ModelFilter} grammar ({@code PanelSupport.modelBox}). */
    private FilterComboBox<String> modelSelector;
    private JComboBox<String> providerSelector;
    /** True while the provider combo is being set from the chat, so the pick handler stays quiet. */
    private boolean syncingProvider;

    private JButton sendButton;
    /** Empties the composer (2026-10-27): the X inside the input box, shown only while it holds text. */
    private JButton clearButton;
    /** Component name of {@link #clearButton}, for tests. */
    /** The clear X's component name: {@code AIAssistantUtil.Composer.CLEAR}. */
    public static final String CLEAR_PROMPT = AIAssistantUtil.Composer.CLEAR.getName();
    private JButton attachSkillButton;
    /** History marker controls (2026-11-27): the next prompt starts a fresh context; the marker and the tick are taken off. */
    private JButton startHistoryHere, clearHistory;
    /**
     * The chat the transcript was last drawn for. A chat that is opened with a saved history
     * marker gets <i>Send history</i> ticked (2026-11-27, the maintainer after a restart: "it
     * still shows that the history is coming from 5 or 6 prompts before, but it's not active …
     * it's kind of misleading"): what the rule in the transcript says is what is sent.
     */
    private AIChat drawnChat;
    /**
     * Select messages (2026-12-14; the maintainer: "create a PDF for the whole chat or for a
     * specific section of the chat"). While on, every prompt carries a box and {@link #picked}
     * holds the places, in the chat, of the selected messages (a message is a prompt, what was
     * attached to it and its reply). View state only: nothing is stored, and the selection ends
     * with the chat that is open.
     */
    private boolean selecting;
    private final java.util.TreeSet<Integer> picked = new java.util.TreeSet<>();
    private JToggleButton selectMessages;
    private JButton chatByEmail;
    private JPanel selectionBar;
    private JLabel selectionCount;
    private JButton selectionPDF, selectionEmail, selectionNone;
    /**
     * Dictation (2026-11-27): the microphone at the right end of the input box. A click starts
     * listening, a second click stops and the text lands in the prompt; hidden where the
     * platform has no speech engine ({@link SpeechInput#isSupported()}).
     */
    private JButton micButton;
    /** The microphone's component name: {@code AIAssistantUtil.Composer.MIC}. */
    public static final String MIC = AIAssistantUtil.Composer.MIC.getName();
    /** The line under the input box that says what the microphone is doing; hidden while it has nothing to say. */
    private JLabel speechStatus;
    private Icon micIcon, micStopIcon;
    /** The utterance the callbacks belong to: one from a cancelled or reset utterance is ignored. */
    private int speechRun;
    /** True while {@link #speechStatus} shows progress (loading, listening, transcribing), which the next idle state clears. */
    private boolean speechProgress;
    /** True from the microphone's click until its utterance has ended (text, silence, failure or reset). */
    private boolean speechActive;
    /**
     * Send was pressed while dictating (2026-11-27; the maintainer: "if I click send and it is
     * recording, you stop recording, you transcribe, and you do the send automatically"): the
     * utterance is stopped and the send runs once its text is in the prompt.
     */
    private boolean sendAfterDictation;
    private final List<AISkill> pendingSkills = new ArrayList<>();

    /**
     * The built-in skills (2026-10-30): reference texts the host offers in the {@code +} popup
     * under <i>Built-in skills</i>, next to the stored ones, so a subject can attach, say, the
     * probe definition to a message without first saving it as a skill. Each one is an
     * {@link AISkill} built once from its supplier the first time it is ticked (the text is
     * never stored); ticked, it travels like any md skill, as a {@code <skill>} block, and shows
     * as a chip. The app registers "Probe definition" through
     * {@code AssistantPanel.addBuiltInSkill}; this module never learns what a probe is.
     */
    private final Map<String, BuiltInSkill> builtInSkills = new LinkedHashMap<>();

    /** Component name prefix of a built-in skill's tick box in the popup: {@code built-in-skill:<name>}. */
    public static final String BUILT_IN_SKILL = "built-in-skill:";

    private static final class BuiltInSkill {
        final String name;
        final String description;
        final Supplier<String> content;
        AISkill skill;

        BuiltInSkill(String name, String description, Supplier<String> content) {
            this.name = name;
            this.description = description;
            this.content = content;
        }

        AISkill skill() {
            if (skill == null) {
                skill = new AISkill(name, description, content.get());
                skill.setSkillType(AISkill.SkillType.MD_SKILL);
            }
            return skill;
        }
    }

    /**
     * Offers {@code name} in the popup's <i>Built-in skills</i> section. {@code content} is read
     * once, the first time the skill is attached. A second registration under the same name
     * replaces the first.
     */
    public void addBuiltInSkill(String name, String description, Supplier<String> content) {
        if (name == null || name.isBlank() || content == null) return;
        builtInSkills.put(name, new BuiltInSkill(name, description, content));
    }

    /**
     * Attaches ({@code on}) or drops the built-in skill {@code name} for the next message, the
     * way its tick box in the popup does.
     *
     * @return {@code true} if the skill is attached after the call
     */
    public boolean attachBuiltInSkill(String name, boolean on) {
        BuiltInSkill b = builtInSkills.get(name);
        if (b == null) return false;
        AISkill skill = b.skill();
        if (on) {
            if (!pendingSkills.contains(skill)) pendingSkills.add(skill);
        } else {
            pendingSkills.remove(skill);
        }
        refreshSkillTooltip();
        return on;
    }

    /** @return whether the built-in skill {@code name} goes with the next message. */
    public boolean isBuiltInSkillAttached(String name) {
        BuiltInSkill b = builtInSkills.get(name);
        return b != null && b.skill != null && pendingSkills.contains(b.skill);
    }

    private final List<AISource> pendingSources = new ArrayList<>();
    /**
     * The pending sources as <b>conditional entries at the end of the transcript</b> — a scan
     * report sent from the scanner shows there in full, as a markdown view, so the subject sees
     * what the next prompt is about before typing it. Each view carries a Delete button; that
     * is the only time a source can be dropped, because once sent it is persisted on the
     * request and becomes part of the chat ({@link #addAttachments(List)} renders the same
     * view, without Delete). The entries live in the transcript's own scroll, never in a
     * panel of their own, so they can never cover the conversation. This list is what is
     * currently in the transcript; rebuilt by {@link #refreshPendingPanel()}, which every
     * pending-state change reaches through {@link #refreshSkillTooltip()}.
     */
    private final List<JComponent> pendingViews = new ArrayList<>();
    /** Height cap of one source view in the transcript. */
    private static final int SOURCE_VIEW_MAX_HEIGHT = 260;
    private static final String SOURCE_VIEW_CONSTRAINT = "growx, wmin 0, wmax 92%, alignx trailing";
    private static final int AREA_LIST_MAX_HEIGHT = 160;
    /**
     * Attachment rows carry a caller-supplied name, so they must be width-capped like the bubbles.
     * Unconstrained, one long name sets the transcript's preferred width past the viewport, and
     * since these rows and the user's bubbles are trailing-aligned they land off-screen — with
     * HORIZONTAL_SCROLLBAR_NEVER there is nothing to scroll back with.
     */
    private static final String ATTACHMENT_CONSTRAINT = "wmin 0, wmax 60%, alignx trailing";
    private static final int CHIP_MAX_CHARS = 48;
    private static final int COMPOSER_MIN_HEIGHT = 44;
    private static final int COMPOSER_MAX_ROWS = 8;

    private final JFileChooser imageChooser = new JFileChooser();
    private final JFileChooser fileChooser = new JFileChooser();
    private final Set<CaptureArea> tickedAreas = Collections.newSetFromMap(new IdentityHashMap<>());

    private final JCheckBox sendFullHistory = GUIUtil.applyProp(new JCheckBox("", false), AIAssistantUtil.ChatPage.SEND_HISTORY);
    /**
     * When ticked, the fenced code blocks of each new reply are copied to the system clipboard as
     * they arrive, so a generated config or command can be pasted without reaching for the bubble's
     * Copy button. Session-scoped view state: never persisted, cleared by {@link #reset()}.
     */
    private final JCheckBox autoCopyCode = GUIUtil.applyProp(new JCheckBox("", false), AIAssistantUtil.ChatPage.AUTO_COPY_CODE);

    public ChatPanel(AssistantContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout());

        history = new ChatHistoryPanel(ctx);
        history.setOnFormClosed(() -> {
            if (returnToConversation && ctx.currentChat() != null) showConversation();
            else returnToConversation = false;
        });
        buildConversation();

        chatHost.setName(AIAssistantUtil.ChatPage.PAGE.getName());
        chatCards.add(history, "list");
        chatCards.add(chatHost, "chat");
        chatCards.show("list");
        add(chatCards.view());

        ctx.onChange("currentChat", _ -> refreshPrompt());
    }

    public void setOnSaveAsSkill(Consumer<String> onSaveAsSkill) {
        this.onSaveAsSkill = onSaveAsSkill;
    }

    /**
     * Offers a host destination on every assistant reply (2026-10-26): the bubble gets a
     * "Save as &lt;label&gt;" button that hands the reply's markdown to {@code handler} as
     * {@code (name = "", content)}. A handler that throws has refused the content; its message
     * is shown and nothing else happens, so the reply stays where it is.
     */
    public void addSaveTarget(String label, BiConsumer<String, String> handler) {
        if (label != null && handler != null) saveTargets.put(label, handler);
    }

    /**
     * Fills the composer with {@code text} (2026-10-26), the way another screen prepares a
     * request for the subject to send: appended at the caret when something is already typed,
     * so nothing the subject wrote is lost. Blank text is ignored.
     */
    public void setComposerText(String text) {
        insertIntoComposer(text);
    }

    /**
     * Stores the image as a capture and attaches a reference to it, so the turn it goes out with
     * can record what was sent.
     */
    public void attachImage(BufferedImage image, String name) {
        if (image == null) return;

        BackgroundTask.run(this, null,
                () -> ctx.saveCapture(CaptureSupport.toCapture(image, name, name)),
                this::attachCapture);
    }

    /**
     * Attaches an already stored capture. The bytes stay in the store; the source only holds its GUID.
     */
    public void attachCapture(AICapture capture) {
        AISource source = SourceSupport.fromCapture(capture);
        if (source == null) return;

        pendingSources.add(source);
        refreshSkillTooltip();
    }

    /**
     * What the sidebar lands on: the open conversation when there is one, else the list of chats,
     * refreshed on the way in.
     */
    public void showCurrent() {
        if (ctx.currentChat() != null) {
            showConversation();
        } else {
            history.refreshHistory();
            chatCards.show("list");
        }
    }

    /**
     * Shows the current chat as a page (EDT-safe): a fresh {@link PagePanel} titled by the chat,
     * its facts line under it, the head actions, the options row and the transcript-and-composer
     * card. The pieces are built once and re-framed here, the way the Skills page re-frames its
     * one editor. With no current chat the list shows instead.
     */
    public void showConversation() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::showConversation);
            return;
        }
        AIChat chat = ctx.currentChat();
        if (chat == null) {
            chatCards.show("list");
            return;
        }
        returnToConversation = false;
        PagePanel page = new PagePanel(ChatHistoryModel.title(chat), history.facts(chat));
        page.action(headActions);
        page.row(options);
        page.card(surface);
        chatHost.removeAll();
        chatHost.add(page, BorderLayout.CENTER);
        chatHost.revalidate();
        chatHost.repaint();
        chatCards.show("chat");
    }

    /** Re-reads the chats into the list (EDT-safe). */
    public void refreshHistory() {
        history.refreshHistory();
    }

    /** Repopulates the provider combos: the New chat / Edit chat forms' and the conversation's. */
    public void refreshProviderCombos() {
        history.refreshProviderCombos();
        syncProviderSelector(ctx.currentChat());
    }

    public void clearModels() {
        if (modelSelector != null) modelSelector.removeAllItems();
        if (providerSelector != null) {
            syncingProvider = true;
            try {
                providerSelector.removeAllItems();
            } finally {
                syncingProvider = false;
            }
        }
    }

    /**
     * Fills the conversation's provider combo and selects the chat's provider (2026-10-27) without
     * running {@link #onProviderPicked()}. A chat bound to a provider that is not linked any more
     * shows no selection, so a stale name cannot sit there looking valid.
     */
    private void syncProviderSelector(AIChat chat) {
        if (providerSelector == null) return;
        syncingProvider = true;
        try {
            fillProviders(ctx, providerSelector);
            AIProvider p = chat != null ? ctx.lookupProvider(chat.getProvider()) : null;
            providerSelector.setSelectedItem(p != null ? p.getID() : null);
        } finally {
            syncingProvider = false;
        }
    }

    /**
     * The conversation's provider combo (2026-10-27, "can I switch between them"): the next
     * message goes to the picked provider, in this chat. The model list refills with that
     * provider's models and lands on its default model (else the first); the chat is saved with
     * the new binding; the facts line under the title follows. The transcript is untouched, and
     * whether the new provider sees it stays the <i>Send history</i> box's business.
     * <p>
     * Whatever was typed to narrow the old provider's list goes with the refill (2026-10-28: the
     * filter lives in the combo now and {@code removeAllItems} clears it), so the new provider's
     * list is never hidden behind a pattern meant for the old one.
     */
    private void onProviderPicked() {
        if (syncingProvider) return;
        AIChat chat = ctx.currentChat();
        String ref = (String) providerSelector.getSelectedItem();
        if (chat == null || ref == null || ref.equals(chat.getProvider())) return;
        chat.setProvider(ref);
        fillModels(ctx, modelSelector, ref);
        String preferred = ctx.lookupProvider(ref) instanceof AIAPIProvider api ? api.getConfig().getDefaultModel() : null;
        if (preferred != null && !preferred.isBlank()) modelSelector.setSelectedItem(preferred);
        else if (modelSelector.getItemCount() > 0) modelSelector.setSelectedIndex(0);
        else modelSelector.setSelectedItem(null);
        Object model = modelSelector.getSelectedItem();
        chat.setModel(model == null || model.toString().isBlank() ? null : model.toString());
        BackgroundTask.runCatching(this, null, () -> ctx.saveChat(chat), null);
        SwingUtilities.invokeLater(this::showConversation); // after the combo's event: the page is re-framed
    }

    public void dropPendingSkill(AISkill skill) {
        if (pendingSkills.remove(skill)) refreshSkillTooltip();
    }

    /** The chips above the composer: md skills, attached images, capture areas to shoot on send. */
    private final ChipPanel pendingChips = new ChipPanel();

    private void refreshPendingChips() {
        List<ChipPanel.Chip> chips = new ArrayList<>();
        for (int i = 0; i < pendingSkills.size(); i++) {
            chips.add(new ChipPanel.Chip("skill:" + i, pendingSkills.get(i).getName(), "skill"));
        }
        for (int i = 0; i < pendingSources.size(); i++) {
            AISource source = pendingSources.get(i);
            if (source.isImage()) chips.add(new ChipPanel.Chip("image:" + i, source.getName(), "image"));
        }
        CaptureArea[] areas = areasToSend();
        for (int i = 0; i < areas.length; i++) {
            chips.add(new ChipPanel.Chip("area:" + i, areas[i].getName(), "shot on send"));
        }
        pendingChips.setChips(chips);
        pendingChips.setVisible(!chips.isEmpty());
    }

    private void dropPendingChip(String key) {
        int colon = key.indexOf(':');
        if (colon < 0) return;
        int index;
        try {
            index = Integer.parseInt(key.substring(colon + 1));
        } catch (NumberFormatException e) {
            return;
        }
        switch (key.substring(0, colon)) {
            case "skill" -> {
                if (index < pendingSkills.size()) pendingSkills.remove(index);
            }
            case "image" -> {
                if (index < pendingSources.size()) pendingSources.remove(index);
            }
            case "area" -> {
                CaptureArea[] areas = areasToSend();
                if (index < areas.length) tickedAreas.remove(areas[index]);
            }
            default -> {
            }
        }
        refreshSkillTooltip();
    }

    /**
     * Builds the conversation page's pieces once: the head actions (All chats, Edit, Chat as PDF,
     * New chat — plain toolbar buttons, the page's one primary is Send), the options row (model,
     * filter, Send history, Auto-copy code) and the card (transcript over the composer bar).
     */
    private void buildConversation() {
        transcript = GUIUtil.applyProp(new JPanel(new MigLayout("wrap 1, insets 14, gapy 10", "[grow]")), AIAssistantUtil.ChatPage.TRANSCRIPT);
        transcript.setBackground(UITokens.surface());

        modelSelector = PanelSupport.modelBox(); // the module's one searchable model box
        GUIUtil.applyProp(modelSelector, AIAssistantUtil.ChatPage.MODEL_SELECTOR);

        providerSelector = new JComboBox<>();
        providerSelector.setEditable(false);
        providerSelector.setRenderer(providerRenderer(ctx));
        GUIUtil.applyProp(providerSelector, AIAssistantUtil.ChatPage.PROVIDER_SELECTOR);
        providerSelector.addActionListener(_ -> onProviderPicked());

        JButton allChats = GUIUtil.applyProp(new JButton(new IconUtil.BackIcon(16)), AIAssistantUtil.ChatPage.ALL_CHATS);
        allChats.addActionListener(_ -> {
            history.refreshHistory();
            chatCards.show("list");
        });
        JButton edit = GUIUtil.applyProp(new JButton(new IconUtil.EditIcon(16)), AIAssistantUtil.ChatPage.EDIT);
        edit.addActionListener(_ -> {
            AIChat chat = ctx.currentChat();
            if (chat == null) return;
            returnToConversation = true;
            history.editChat(chat);
            chatCards.show("list");
        });
        JButton chatToPDF = GUIUtil.applyProp(new JButton(new IconUtil.PDFIcon(16)), AIAssistantUtil.ChatPage.CHAT_AS_PDF);
        chatToPDF.addActionListener(_ -> showChatAsPDF(chatToPDF));
        JButton newChat = GUIUtil.applyProp(new JButton(new IconUtil.PlusIcon(16)), AIAssistantUtil.ChatPage.NEW_CHAT);
        newChat.addActionListener(_ -> {
            returnToConversation = true;
            history.startNewChat();
            chatCards.show("list");
        });
        // the whole chat by email, and the selection of a part of it (2026-12-14)
        chatByEmail = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/mail.svg", 16)), AIAssistantUtil.ChatPage.CHAT_BY_EMAIL);
        chatByEmail.addActionListener(_ -> mailChat(chatByEmail, false));
        selectMessages = GUIUtil.applyProp(new JToggleButton(new IconUtil.CheckIcon(16)), AIAssistantUtil.ChatPage.SELECT_MESSAGES);
        selectMessages.addActionListener(_ -> setSelecting(selectMessages.isSelected()));
        // both sit on the options' second line, which wraps: two more buttons in the head cut
        // All chats and New chat with dots at 1000 points
        for (AbstractButton b : new AbstractButton[]{allChats, edit, chatToPDF, chatByEmail, selectMessages, newChat}) b.putClientProperty("JButton.buttonType", "toolBarButton");
        headActions = new JPanel(new MigLayout("insets 0, gapx 8"));
        headActions.setOpaque(false);
        headActions.add(allChats);
        headActions.add(edit);
        headActions.add(chatToPDF);
        headActions.add(newChat);

        JLabel providerLabel = GUIUtil.applyProp(new JLabel(), AIAssistantUtil.ChatPage.PROVIDER);
        providerLabel.setForeground(UITokens.muted());
        JLabel modelLabel = GUIUtil.applyProp(new JLabel(), AIAssistantUtil.ChatPage.MODEL);
        modelLabel.setForeground(UITokens.muted());
        // the two boxes follow the Model box, on the left (2026-11-14); they were at the right end
        // since 2026-11-27 the boxes have a line of their own with the history marker's two
        // buttons: Send history, Start history here, Clear history, Auto-copy code
        startHistoryHere = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/flag.svg", 16)), AIAssistantUtil.ChatPage.HISTORY_START_HERE);
        clearHistory = GUIUtil.applyProp(new JButton(new IconUtil.CancelIcon(16)), AIAssistantUtil.ChatPage.HISTORY_CLEAR);
        for (JButton b : new JButton[]{startHistoryHere, clearHistory}) b.putClientProperty("JButton.buttonType", "toolBarButton");
        startHistoryHere.addActionListener(_ -> {
            AIChat chat = ctx.currentChat();
            if (chat != null) markHistory(chat.getMessages().size());
        });
        clearHistory.addActionListener(_ -> {
            sendFullHistory.setSelected(false);
            markHistory(0);
        });
        // the rule in the transcript says whether the marker is in use, so it follows the box
        sendFullHistory.addActionListener(_ -> {
            if (HistoryMarker.isSet(ctx.currentChat())) redrawKeepingScroll(false);
            else syncHistoryControls();
        });
        JPanel historyRow = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 2));
        historyRow.setOpaque(false);
        historyRow.add(sendFullHistory);
        historyRow.add(startHistoryHere);
        historyRow.add(clearHistory);
        historyRow.add(autoCopyCode);
        historyRow.add(selectMessages);
        historyRow.add(chatByEmail);

        options = new JPanel(new MigLayout("insets 0, gapx 8, gapy 4, wrap 4", "[][][][]push"));
        options.setOpaque(false);
        options.add(providerLabel);
        options.add(providerSelector, "wmin 160");
        options.add(modelLabel);
        options.add(modelSelector, "wmin 320");
        options.add(historyRow, "span, growx, wmin 0, pad 0 -8 0 0");

        // the selection's own line, shown only while Select messages is on
        selectionBar = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 2));
        selectionBar.setOpaque(false);
        selectionBar.setName(AIAssistantUtil.ChatPage.SELECTION_BAR.getName());
        selectionCount = GUIUtil.applyProp(new JLabel(), AIAssistantUtil.ChatPage.SELECTION_COUNT);
        selectionCount.setForeground(UITokens.muted());
        JButton selectionAll = GUIUtil.applyProp(new JButton(), AIAssistantUtil.ChatPage.SELECTION_ALL);
        selectionAll.addActionListener(_ -> pickAll(true));
        selectionNone = GUIUtil.applyProp(new JButton(), AIAssistantUtil.ChatPage.SELECTION_NONE);
        selectionNone.addActionListener(_ -> pickAll(false));
        selectionPDF = GUIUtil.applyProp(new JButton(new IconUtil.PDFIcon(16)), AIAssistantUtil.ChatPage.SELECTION_PDF);
        selectionPDF.addActionListener(_ -> showSelectionAsPDF(selectionPDF));
        selectionEmail = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/mail.svg", 16)), AIAssistantUtil.ChatPage.SELECTION_EMAIL);
        selectionEmail.addActionListener(_ -> mailChat(selectionEmail, true));
        JButton selectionDone = GUIUtil.applyProp(new JButton(), AIAssistantUtil.ChatPage.SELECTION_DONE);
        selectionDone.addActionListener(_ -> setSelecting(false));
        selectionBar.add(selectionCount);
        for (JButton b : new JButton[]{selectionAll, selectionNone, selectionPDF, selectionEmail, selectionDone}) {
            b.putClientProperty("JButton.buttonType", "toolBarButton");
            selectionBar.add(b);
        }
        selectionBar.setVisible(false);
        options.add(selectionBar, "span, growx, wmin 0, pad 0 -8 0 0, hidemode 3");

        transcriptScroll = new JScrollPane(transcript,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        transcriptScroll.setBorder(BorderFactory.createEmptyBorder());
        transcriptScroll.getViewport().setBackground(UITokens.surface());
        transcriptScroll.getVerticalScrollBar().setUnitIncrement(16);

        composer = GUIUtil.applyProp(new JTextArea(1, 20), AIAssistantUtil.Composer.INPUT);
        composer.setLineWrap(true);
        composer.setWrapStyleWord(true);
        composer.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        composer.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "chat-send");
        composer.getActionMap().put("chat-send", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                onSend();
            }
        });
        composer.getInputMap().put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK), "insert-break");

        JScrollPane composerScroll = new JScrollPane(composer, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER) {
            @Override
            public Dimension getPreferredSize() {
                Insets in = getInsets();
                Insets ci = composer.getInsets();
                int row = composer.getFontMetrics(composer.getFont()).getHeight();
                int max = row * COMPOSER_MAX_ROWS + ci.top + ci.bottom + in.top + in.bottom;
                int want = composer.getPreferredSize().height + in.top + in.bottom;
                return new Dimension(0, Math.max(COMPOSER_MIN_HEIGHT, Math.min(max, want)));
            }
        };
        composerScroll.setBorder(BorderFactory.createEmptyBorder());
        composerScroll.setOpaque(false);
        composerScroll.getViewport().setOpaque(false);

        attachSkillButton = GUIUtil.applyProp(new JButton(new IconUtil.PlusIcon(16)), AIAssistantUtil.Composer.ATTACH);

        attachSkillButton.addActionListener(_ -> showAttachPopup());

        attachSkillButton.putClientProperty("JButton.buttonType", "toolBarButton");
        attachSkillButton.setFocusable(false);
        refreshSkillTooltip();
        attachSkillButton.setMargin(new Insets(0, 0, 0, 0));
        attachSkillButton.setPreferredSize(new Dimension(28, 28));

        JPanel attachButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        attachButtons.setOpaque(false);
        attachButtons.add(attachSkillButton);

        JPanel addSkillHolder = new JPanel(new BorderLayout());
        addSkillHolder.setOpaque(false);
        addSkillHolder.add(attachButtons, BorderLayout.NORTH);

        // the X at the right end of the input box, the + button's twin (2026-10-27)
        clearButton = GUIUtil.applyProp(new JButton(new IconUtil.CancelIcon(16)), AIAssistantUtil.Composer.CLEAR);
        clearButton.putClientProperty("JButton.buttonType", "toolBarButton");
        clearButton.setFocusable(false);
        clearButton.setMargin(new Insets(0, 0, 0, 0));
        clearButton.setPreferredSize(new Dimension(28, 28));
        clearButton.setVisible(false);
        clearButton.addActionListener(_ -> clearComposer());

        // the microphone beside it (2026-11-27), only where the platform has a speech engine
        micIcon = IconUtil.svgIcon("io/xlogistx/gui/icons/mic.svg", 16);
        micStopIcon = IconUtil.svgIcon("io/xlogistx/gui/icons/stop.svg", 16, UITokens.danger());
        // the tooltip is read from the engine each time it is shown, so the language picked in
        // Settings is the one it names, never the one in force when this page was built
        micButton = GUIUtil.applyProp(new JButton(micIcon) {
            @Override
            public String getToolTipText() {
                String tip = super.getToolTipText();
                if (tip == null || !tip.equals(AIAssistantUtil.Composer.MIC.getDescription())) return tip;
                boolean auto = SpeechInput.LANGUAGE_AUTO.equals(ctx.getSpeech().language());
                return tip + ". " + (auto ? AIAssistantUtil.Composer.MIC_LANGUAGE_AUTO
                        : AIAssistantUtil.Composer.MIC_LANGUAGE_ENGLISH).getDisplayName();
            }
        }, AIAssistantUtil.Composer.MIC);
        micButton.putClientProperty("JButton.buttonType", "toolBarButton");
        micButton.setFocusable(false);
        micButton.setMargin(new Insets(0, 0, 0, 0));
        micButton.setPreferredSize(new Dimension(28, 28));
        micButton.setVisible(ctx.getSpeech().isSupported());
        micButton.addActionListener(_ -> onMic());

        JPanel inputActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        inputActions.setOpaque(false);
        inputActions.add(clearButton);
        inputActions.add(micButton);

        JPanel clearHolder = new JPanel(new BorderLayout());
        clearHolder.setOpaque(false);
        clearHolder.add(inputActions, BorderLayout.NORTH);

        JPanel inputBox = new JPanel(new BorderLayout(4, 0));
        inputBox.setBackground(composer.getBackground());
        inputBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIManager.getColor("Component.borderColor")),
                BorderFactory.createEmptyBorder(4, 6, 4, 4)));
        inputBox.add(addSkillHolder, BorderLayout.WEST);
        inputBox.add(composerScroll, BorderLayout.CENTER);
        inputBox.add(clearHolder, BorderLayout.EAST);

        sendButton = UITokens.primary(GUIUtil.applyProp(new JButton(), AIAssistantUtil.Composer.SEND));
        sendButton.addActionListener(_ -> onSend());

        // the card's footer: a line above it, the card's own ground
        JPanel composerBar = new JPanel(new BorderLayout(8, 6));
        composerBar.setBackground(UITokens.surface());
        composerBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITokens.border()),
                BorderFactory.createEmptyBorder(8, 14, 12, 14)));
        composerBar.add(inputBox, BorderLayout.CENTER);
        composerBar.add(sendButton, BorderLayout.EAST);
        // what goes with the next message, as removable chips inside the composer bar (2026-10-24):
        // skills, attached images, capture areas shot on send. Text sources keep their full view
        // at the end of the transcript, so they are not repeated here. Hidden while empty.
        pendingChips.setEmptyText(null);
        pendingChips.setVisible(false);
        pendingChips.onRemove(this::dropPendingChip);
        composerBar.add(pendingChips, BorderLayout.NORTH);
        // what the microphone is doing, under the input box; hidden while it has nothing to say
        speechStatus = GUIUtil.applyProp(new JLabel(), AIAssistantUtil.Composer.SPEECH_STATUS);
        speechStatus.setVisible(false);
        composerBar.add(speechStatus, BorderLayout.SOUTH);

        composer.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                composerChanged(composerBar);
            }

            public void removeUpdate(DocumentEvent e) {
                composerChanged(composerBar);
            }

            public void changedUpdate(DocumentEvent e) {
                composerChanged(composerBar);
            }
        });

        surface = new JPanel(new BorderLayout());
        surface.setOpaque(false);
        surface.add(transcriptScroll, BorderLayout.CENTER);
        surface.add(composerBar, BorderLayout.SOUTH);
    }

    /** The composer's text changed: the bar grows or shrinks with it, the X shows only while there is text. */
    private void composerChanged(JComponent composerBar) {
        clearButton.setVisible(!composer.getText().isEmpty());
        composerBar.revalidate();
    }

    /** The X in the input box (2026-10-27): drops the typed text only — chips and attachments stay — and keeps the focus in the composer. */
    private void clearComposer() {
        composer.setText("");
        composer.requestFocusInWindow();
    }

    /**
     * The microphone was clicked (2026-11-27). Listening: stop, and the text follows. Idle: start
     * an utterance off the event thread, since the first one loads the model. Every callback of
     * the engine hops to the event thread and is dropped when it belongs to an older utterance.
     */
    private void onMic() {
        SpeechInput speech = ctx.getSpeech();
        if (speech.state() == SpeechToText.State.LISTENING) {
            speech.stop();
            return;
        }
        if (speech.model() == null) {
            speechNote(AIAssistantUtil.Composer.SPEECH_NO_MODEL.getDisplayName(), true, false);
            return;
        }
        final int run = ++speechRun;
        speechActive = true;
        sendAfterDictation = false;
        micButton.setEnabled(false);
        speechNote(AIAssistantUtil.Composer.SPEECH_LOADING.getDisplayName(), false, true);
        TranscriptListener listener = new TranscriptListener() {
            @Override
            public void onTranscript(Transcript t) {
                SwingUtilities.invokeLater(() -> speechDone(run, t.text(), null));
            }

            @Override
            public void onError(S2TException error) {
                SwingUtilities.invokeLater(() -> speechDone(run, null, error));
            }

            @Override
            public void onStateChange(SpeechToText.State state) {
                SwingUtilities.invokeLater(() -> speechState(run, state));
            }
        };
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                speech.start(listener);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    speechState(run, speech.state());
                } catch (java.util.concurrent.ExecutionException e) {
                    speechDone(run, null, e.getCause());
                } catch (InterruptedException | java.util.concurrent.CancellationException e) {
                    speechDone(run, null, e);
                }
            }
        }.execute();
    }

    /** The microphone follows the session: a stop icon while listening, off while the engine works, itself again when idle. */
    private void speechState(int run, SpeechToText.State state) {
        if (run != speechRun) return;
        switch (state) {
            case LISTENING -> {
                micButton.setIcon(micStopIcon);
                micButton.setToolTipText(AIAssistantUtil.Composer.MIC_STOP.getDescription());
                micButton.setEnabled(true);
                speechNote(AIAssistantUtil.Composer.SPEECH_LISTENING.getDisplayName(), false, true);
                // Send was pressed while the model was still loading: nothing to wait for
                if (sendAfterDictation) ctx.getSpeech().stop();
            }
            case TRANSCRIBING -> {
                micIdle(false);
                speechNote(AIAssistantUtil.Composer.SPEECH_TRANSCRIBING.getDisplayName(), false, true);
            }
            case CLOSED -> {
                // the engine was rebuilt under this utterance (the model or the language changed in
                // Settings): the utterance is over, nothing of it is sent, the next click starts
                // on the new settings
                speechActive = false;
                sendAfterDictation = false;
                micIdle(true);
                speechNote(null, false, false);
            }
            default -> {
                micIdle(true);
                if (speechProgress) speechNote(null, false, false);
            }
        }
    }

    /** An utterance ended: its text goes into the prompt, or the line under the input box says why there is none. */
    private void speechDone(int run, String text, Throwable error) {
        if (run != speechRun) return;
        // a Send pressed while dictating runs now, with what was said in the prompt; a failed
        // utterance sends nothing, so the reason is read first
        boolean send = sendAfterDictation;
        speechActive = false;
        sendAfterDictation = false;
        micIdle(true);
        if (error != null) {
            String reason = error.getMessage() != null ? error.getMessage() : error.getClass().getSimpleName();
            speechNote(AIAssistantUtil.Composer.SPEECH_FAILED.getDisplayName() + " " + reason, true, false);
            return;
        }
        String said = SpeechInput.clean(text);
        if (said.isEmpty()) {
            speechNote(AIAssistantUtil.Composer.SPEECH_NOTHING.getDisplayName(), false, false);
        } else {
            speechNote(null, false, false);
            insertDictation(said);
        }
        if (send) onSend();
    }

    private void micIdle(boolean enabled) {
        micButton.setIcon(micIcon);
        micButton.setToolTipText(AIAssistantUtil.Composer.MIC.getDescription());
        micButton.setEnabled(enabled);
    }

    /** Sets or clears (null) the line under the input box. */
    private void speechNote(String text, boolean failure, boolean progress) {
        speechProgress = progress && text != null;
        speechStatus.setText(text == null ? "" : text);
        speechStatus.setForeground(failure ? UITokens.danger() : UITokens.muted());
        speechStatus.setVisible(text != null);
        speechStatus.getParent().revalidate();
    }

    /** Dictated text goes in at the caret like typing: a space before it when it follows a word, nothing sent. */
    private void insertDictation(String text) {
        String existing = composer.getText();
        int caret = Math.max(0, Math.min(composer.getCaretPosition(), existing.length()));
        boolean glue = caret > 0 && !Character.isWhitespace(existing.charAt(caret - 1));
        String piece = glue ? " " + text : text;
        composer.insert(piece, caret);
        composer.setCaretPosition(caret + piece.length());
        composer.requestFocusInWindow();
    }

    /** Sign-out or reset: an utterance in flight is discarded and its callbacks are ignored. */
    private void cancelDictation() {
        speechRun++;
        speechActive = false;
        sendAfterDictation = false;
        ctx.getSpeech().cancel();
        if (micButton != null) {
            micIdle(true);
            speechNote(null, false, false);
        }
    }

    /**
     * Puts the chat's history marker at message {@code start} (2026-11-27), or takes it off (0):
     * the entry on the chat's property bag is set and saved, <i>Send history</i> is ticked when a
     * marker is set (it does nothing without the tick), and the transcript is drawn again with
     * the rule in its new place, at the scroll position it had.
     */
    private void markHistory(int start) {
        AIChat chat = ctx.currentChat();
        if (chat == null) return;
        HistoryMarker.set(chat, start);
        if (HistoryMarker.isSet(chat)) sendFullHistory.setSelected(true);
        BackgroundTask.runCatching(this, null, () -> ctx.saveChat(chat), null);
        redrawKeepingScroll(start >= chat.getMessages().size());
    }

    /** Draws the transcript again where it was scrolled to, or at its end. */
    private void redrawKeepingScroll(boolean toEnd) {
        int at = transcriptScroll.getVerticalScrollBar().getValue();
        refreshPrompt();
        // after the scroll-to-bottom each redrawn bubble queued
        if (!toEnd) SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() -> transcriptScroll.getVerticalScrollBar().setValue(at)));
    }

    /** The rule in the transcript that shows where the history starts, with an X that removes the marker. */
    private void addHistoryMarker() {
        // unticked, the marker is kept but nothing before the new prompt is sent: the rule says so
        JLabel label = GUIUtil.applyProp(new JLabel(), sendFullHistory.isSelected()
                ? AIAssistantUtil.ChatPage.HISTORY_MARKER : AIAssistantUtil.ChatPage.HISTORY_MARKER_OFF);
        label.setForeground(UITokens.muted());
        JButton remove = GUIUtil.applyProp(new JButton(new IconUtil.CancelIcon(14)), AIAssistantUtil.ChatPage.HISTORY_MARKER_REMOVE);
        remove.putClientProperty("JButton.buttonType", "toolBarButton");
        remove.setFocusable(false);
        remove.setMargin(new Insets(0, 0, 0, 0));
        remove.addActionListener(_ -> markHistory(0));
        JPanel row = new JPanel(new MigLayout("insets 0, gapx 8", "[grow,fill][][][grow,fill]"));
        row.setOpaque(false);
        row.add(new JSeparator());
        row.add(label);
        row.add(remove);
        row.add(new JSeparator());
        transcript.add(row, "growx, wmin 0");
    }

    /** The box says when a marker narrows it; Clear history is offered while there is a marker or a tick. */
    private void syncHistoryControls() {
        AIChat chat = ctx.currentChat();
        boolean marker = HistoryMarker.isSet(chat);
        GetNameDescriptionDisplay ref = marker ? AIAssistantUtil.ChatPage.SEND_HISTORY_FROM_MARKER : AIAssistantUtil.ChatPage.SEND_HISTORY;
        sendFullHistory.setText(ref.getDisplayName());
        sendFullHistory.setToolTipText(ref.getDescription());
        if (startHistoryHere != null) {
            startHistoryHere.setEnabled(chat != null && chat.getMessages().size() > 0
                    && HistoryMarker.startOf(chat) < chat.getMessages().size());
            clearHistory.setEnabled(marker || sendFullHistory.isSelected());
        }
    }

    private void refreshPrompt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refreshPrompt);
            return;
        }

        AIChat chat = ctx.currentChat();
        // a chat opened with a saved marker: Send history on, so the marker is in force
        if (chat != drawnChat && HistoryMarker.isSet(chat)) sendFullHistory.setSelected(true);
        // a selection is about the chat it was made in
        if (chat != drawnChat) {
            selecting = false;
            picked.clear();
        }
        drawnChat = chat;
        syncProviderSelector(chat);
        fillModels(ctx, modelSelector, chat != null ? chat.getProvider() : null);

        transcript.removeAll();
        if (chat != null) {
            modelSelector.setSelectedItem(chat.getModel());
            // the history marker (2026-11-27): a rule above the message the history starts from,
            // or after the last one when the next prompt starts a fresh context
            int start = HistoryMarker.startOf(chat);
            int index = 0;
            for (NVEntity e : chat.getMessages().values()) {
                AIMessage m = (AIMessage) e;
                if (start > 0 && index == start) addHistoryMarker();
                if (selecting) addSelectionBox(index);
                AIRequest req = m.getAIRequest();
                if (req != null && req.getContent() != null) {
                    addMessage(req.getContent(), true, null, null, null, null, index);
                    addAttachments(req);
                }
                AIResponse res = m.getAIResponse();
                if (res != null && res.getContent() != null)
                    addMessage(res.getContent(), false, history.replyMeta(res), latencyOf(res), inTokensOf(res), outTokensOf(res));
                index++;
            }
            if (start > 0 && index == start) addHistoryMarker();
        }
        syncHistoryControls();
        syncSelection();
        // removeAll took the conditional entries with it; put the still-pending ones back last
        pendingViews.clear();
        refreshPendingPanel();
        transcript.revalidate();
        transcript.repaint();
        // "currentChat" fires on open / create (a chat), and on reset / delete of the open chat
        // (null): the first shows the conversation, the second the list
        if (chat == null) chatCards.show("list");
        else showConversation();
    }

    /**
     * The header's PDF button (2026-10-07): the whole chat — every stored request and response, in
     * order — rendered to one markdown document and shown through {@link AssistantUtil#showAsPDF},
     * the same path as a single bubble's PDF button. Image attachments are embedded under the
     * turn they went out with; other sources are listed by name. The markdown is built on the
     * background worker because the images come out of the store.
     */
    private void showChatAsPDF(JComponent owner) {
        AIChat chat = chatWithMessages(AIAssistantUtil.ChatPage.PDF_DIALOG);
        if (chat == null) return;
        String title = ChatHistoryModel.title(chat);
        AssistantUtil.showAsPDF(owner, AIAssistantUtil.text(AIAssistantUtil.ChatPage.TEXT_PDF_TITLE, title), () -> chatToMarkdown(ctx, chat, title));
    }

    /** The open chat when it has a message; else says why not under {@code dialog}'s title and returns null. */
    private AIChat chatWithMessages(GetNameDescriptionDisplay dialog) {
        AIChat chat = ctx.currentChat();
        if (chat != null && chat.getMessages().size() > 0) return chat;
        JOptionPane.showMessageDialog(this, (chat == null ? AIAssistantUtil.ChatPage.TEXT_NO_CHAT : AIAssistantUtil.ChatPage.TEXT_NO_MESSAGES).getDisplayName(),
                dialog.getDisplayName(), JOptionPane.INFORMATION_MESSAGE);
        return null;
    }

    // ── Select messages, and the chat by email (2026-12-14) ─────────────────────────────────

    /** Turns the selection on or off: the boxes on the prompts and the selection's line follow; off forgets the picks. */
    void setSelecting(boolean on) {
        if (on && chatWithMessages(AIAssistantUtil.ChatPage.SELECT_MESSAGES) == null) on = false;
        selecting = on;
        if (!on) picked.clear();
        redrawKeepingScroll(false);
    }

    boolean isSelecting() {
        return selecting;
    }

    /** The places, in the chat, of the selected messages, in order. */
    java.util.List<Integer> pickedMessages() {
        return new ArrayList<>(picked);
    }

    /** Selects or unselects the message at this place in the chat; for a box and for a test. */
    void pick(int index, boolean on) {
        AIChat chat = ctx.currentChat();
        if (chat == null || index < 0 || index >= chat.getMessages().size()) return;
        if (on) picked.add(index);
        else picked.remove(index);
        syncSelection();
    }

    private void pickAll(boolean on) {
        AIChat chat = ctx.currentChat();
        picked.clear();
        if (on && chat != null) for (int i = 0; i < chat.getMessages().size(); i++) picked.add(i);
        redrawKeepingScroll(false);
    }

    /** The box above a prompt while the selection is on. */
    private void addSelectionBox(int index) {
        JCheckBox box = GUIUtil.applyProp(new JCheckBox("", picked.contains(index)), AIAssistantUtil.ChatPage.SELECTION_BOX);
        box.setName(AIAssistantUtil.ChatPage.SELECTION_BOX.getName() + "." + index);
        box.setOpaque(false);
        box.setForeground(UITokens.muted());
        box.addActionListener(_ -> pick(index, box.isSelected()));
        transcript.add(box, "alignx leading");
    }

    /** The head buttons and the selection's line follow the state: no mail hook, no mail button. */
    private void syncSelection() {
        if (selectionBar == null) return;
        boolean mail = ctx.getReportMailer() != null;
        chatByEmail.setVisible(mail);
        selectionEmail.setVisible(mail);
        selectMessages.setSelected(selecting);
        selectionBar.setVisible(selecting);
        int n = picked.size();
        selectionCount.setText(n == 1 ? AIAssistantUtil.ChatPage.TEXT_SELECTED_ONE.getDisplayName()
                : AIAssistantUtil.text(AIAssistantUtil.ChatPage.TEXT_SELECTED_MANY, n));
        selectionPDF.setEnabled(n > 0);
        selectionEmail.setEnabled(n > 0);
        selectionNone.setEnabled(n > 0);
    }

    private void showSelectionAsPDF(JComponent owner) {
        AIChat chat = ctx.currentChat();
        if (chat == null || picked.isEmpty()) return;
        String title = AIAssistantUtil.text(AIAssistantUtil.ChatPage.TEXT_SELECTION_TITLE, ChatHistoryModel.title(chat));
        java.util.Set<Integer> include = new java.util.TreeSet<>(picked);
        AssistantUtil.showAsPDF(owner, AIAssistantUtil.text(AIAssistantUtil.ChatPage.TEXT_PDF_TITLE, title),
                () -> chatToMarkdown(ctx, chat, title, include::contains));
    }

    /**
     * Hands the chat, or its selected messages, to the host's mailer as a PDF to build. Nothing
     * is sent here: the host shows its own form and asks before it sends.
     */
    void mailChat(Component owner, boolean selection) {
        AssistantContext.ReportMailer mailer = ctx.getReportMailer();
        AIChat chat = chatWithMessages(AIAssistantUtil.ChatPage.CHAT_BY_EMAIL);
        if (mailer == null || chat == null || (selection && picked.isEmpty())) return;
        String chatTitle = ChatHistoryModel.title(chat);
        if (!selection) {
            mailer.mail(owner, chatTitle, () -> AssistantUtil.toPDF(chatToMarkdown(ctx, chat, chatTitle)));
            return;
        }
        String title = AIAssistantUtil.text(AIAssistantUtil.ChatPage.TEXT_SELECTION_TITLE, chatTitle);
        java.util.Set<Integer> include = new java.util.TreeSet<>(picked);
        mailer.mail(owner, title, () -> AssistantUtil.toPDF(chatToMarkdown(ctx, chat, title, include::contains)));
    }

    /** One reply by email, from its bubble's mail icon. */
    private void mailReply(String response) {
        AssistantContext.ReportMailer mailer = ctx.getReportMailer();
        AIChat chat = ctx.currentChat();
        if (mailer == null || response == null) return;
        mailer.mail(this, chat != null ? ChatHistoryModel.title(chat) : AIAssistantUtil.ChatBubble.PDF_DIALOG.getDisplayName(),
                () -> AssistantUtil.toPDF(response));
    }

    /**
     * Not for the EDT: image attachments are read back from the store through
     * {@code ctx.getCapture} and embedded as {@code data:image/png;base64} images, which
     * {@code MDToPDF} scales to the text width. A capture that is gone from the store, or a
     * non-image source, is listed by name instead.
     */
    static String chatToMarkdown(AssistantContext ctx, AIChat chat, String title) {
        return chatToMarkdown(ctx, chat, title, _ -> true);
    }

    /**
     * As {@link #chatToMarkdown(AssistantContext, AIChat, String)}, for the messages whose place
     * in the chat {@code include} accepts: the selection of the chat page.
     */
    static String chatToMarkdown(AssistantContext ctx, AIChat chat, String title, java.util.function.IntPredicate include) {
        int index = -1;
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(title).append("\n\n");
        if (chat.getProvider() != null || chat.getModel() != null) {
            sb.append('*');
            if (chat.getProvider() != null) sb.append(chat.getProvider());
            if (chat.getProvider() != null && chat.getModel() != null) sb.append(" · ");
            if (chat.getModel() != null) sb.append(chat.getModel());
            sb.append("*\n\n");
        }
        for (NVEntity e : chat.getMessages().values()) {
            AIMessage m = (AIMessage) e;
            if (!include.test(++index)) continue;
            AIRequest req = m.getAIRequest();
            AIResponse res = m.getAIResponse();
            if (req != null && req.getContent() != null) {
                sb.append("---\n\n### You\n\n").append(req.getContent().trim()).append("\n\n");
                for (NVEntity a : req.getAttachments().values()) {
                    AISource source = (AISource) a;
                    byte[] png = source.isImage() ? captureImage(ctx, source.getCaptureGUID()) : null;
                    if (png != null) {
                        sb.append("![").append(source.getName()).append("](data:image/png;base64,")
                                .append(Base64.getEncoder().encodeToString(png)).append(")\n\n");
                        continue;
                    }
                    if (source.isImage()) continue;
                    // a text source is part of the chat: its content goes in, not just its name
                    sb.append("**Attached: ").append(source.getName()).append("**");
                    String sub = SourceSupport.sublabel(source);
                    if (!sub.isEmpty()) sb.append("  \n*").append(sub).append('*');
                    sb.append("\n\n").append(sourceMarkdown(source)).append("\n\n");
                }
            }
            if (res != null && res.getContent() != null) {
                sb.append("### Assistant");
                String who = ChatHistoryModel.replyMeta(ref -> {
                    AIProvider p = ctx.lookupProvider(ref);
                    return p != null ? p.getName() : null;
                }, res);
                if (who != null) sb.append(" · ").append(who);
                sb.append("\n\n").append(res.getContent().trim()).append("\n\n");
            }
        }
        return sb.toString();
    }

    private static byte[] captureImage(AssistantContext ctx, String guid) {
        if (guid == null) return null;
        AICapture capture = ctx.getCapture(guid);
        return capture != null ? capture.getImage() : null;
    }

    private void onSend() {

        if (sendButton == null || !sendButton.isEnabled()) return;

        // dictating (2026-11-27): stop the microphone and send when its text has arrived
        if (speechActive) {
            sendAfterDictation = true;
            if (ctx.getSpeech().state() == SpeechToText.State.LISTENING) ctx.getSpeech().stop();
            return;
        }

        final List<AISource> sources = new ArrayList<>(pendingSources);
        final List<AISource> imageSources = sources.stream().filter(AISource::isImage).toList();
        final List<AISource> textSources = sources.stream().filter(s -> !s.isImage()).toList();
        final CaptureArea[] areas = areasToSend();

        String typed = composer.getText().trim();
        if (typed.isEmpty() && sources.isEmpty() && areas.length == 0) return;
        final String text = typed.isEmpty() ? defaultPrompt(imageSources, textSources, areas) : typed;

        AIChat chat = ctx.currentChat();
        if (chat == null) {
            JOptionPane.showMessageDialog(this, "Open a chat first (Chat > New chat)",
                    AIAssistantUtil.ChatPage.SEND_DIALOG.getDisplayName(), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Object sel = modelSelector.getSelectedItem();
        if (sel == null || sel.toString().isBlank()) {
            JOptionPane.showMessageDialog(this, "Pick a model first",
                    AIAssistantUtil.ChatPage.SEND_DIALOG.getDisplayName(), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        AIProvider p = ctx.lookupProvider(chat.getProvider());
        if (p == null) {
            JOptionPane.showMessageDialog(this,
                    "Provider \"" + chat.getProvider() + "\" is not linked. Add its key on the Providers page.",
                    AIAssistantUtil.ChatPage.SEND_DIALOG.getDisplayName(), JOptionPane.WARNING_MESSAGE);
            return;
        }

        AIRequest request = new AIRequest();
        request.setContent(text);
        request.setMaxTokens(1024);
        request.setModel(sel.toString());
        chat.setModel(sel.toString());

        for (AISource source : sources) request.addAttachment(source);

        AIMessage msg = new AIMessage(request);
        chat.addMessage(msg);
        // Persist before dispatch: the response callback is the only other save point, so a turn
        // that never gets answered (provider down, logout while in flight) would otherwise vanish.
        BackgroundTask.runCatching(this, null, () -> ctx.saveChat(chat), null);
        // the pending entries become the sent turn: out with the conditional views, in with the
        // message and its attachments as part of the chat
        removePendingViews();
        addMessage(text, true, null, null, null, null, chat.getMessages().size() - 1);
        addAttachments(sources);

        composer.setText("");
        composer.requestFocusInWindow();

        StringBuilder sb = new StringBuilder();

        if (sendFullHistory.isSelected()) {
            // from the history marker on (2026-11-27), the whole conversation without one
            sb.append(HistoryMarker.wire(chat, msg, HistoryMarker.startOf(chat)));
        } else {
            sb.append(text);
        }

        AIRequest wire = new AIRequest();
        wire.setModel(request.getModel());
        wire.setMaxTokens(request.getMaxTokens());
        wire.setProviderSessionID(chat.getProviderSessionID());
        wire.setContent(sb.toString());

        StringBuilder skillSb = new StringBuilder();
        for (AISkill s : pendingSkills) {
            if (s.getContent() == null || s.getContent().isEmpty()) continue;
            if (!skillSb.isEmpty()) skillSb.append("\n\n");
            skillSb.append("<skill>").append(s.getContent()).append("</skill>");
        }
        String sourceBlock = SourceSupport.block(textSources);
        if (!sourceBlock.isEmpty()) {
            if (!skillSb.isEmpty()) skillSb.append("\n\n");
            skillSb.append(sourceBlock);
        }

        final AIChat sending = chat;
        sendButton.setEnabled(false);
        AssistantCallback callback = new AssistantCallback(ctx, sending, msg, p.getID(),
                resp -> {
                    sendButton.setEnabled(true);
                    if (sending == ctx.currentChat() && resp.getContent() != null && !resp.getContent().isEmpty()) {
                        addMessage(resp.getContent(), false, history.replyMeta(resp), latencyOf(resp), inTokensOf(resp), outTokensOf(resp));
                        if (autoCopyCode.isSelected()) copyCode(resp.getContent());
                    }
                }, err -> {
            sendButton.setEnabled(true);
            BackgroundTask.runCatching(this, null, () -> ctx.saveChat(sending), null);
            if (sending == ctx.currentChat()) {
                refreshPrompt();
                if (composer.getText().isBlank()) composer.setText(text);
            }
            showErrorDialog(this, AIAssistantUtil.ChatPage.SEND_DIALOG.getDisplayName(), "Send failed: " + err.getMessage(), err);
        });

        String skill = skillSb.toString();
        if (imageSources.isEmpty() && areas.length == 0) {
            try {
                p.asyncSend(wire, skill, callback);
            } catch (Exception e) {
                failSend(sending, msg, text, e);
                return;
            }
        } else {
            Window window = SwingUtilities.getWindowAncestor(this);
            BackgroundTask.run(this, null, () -> {
                try {
                    AICapture[] shot = (areas.length > 0)
                            ? CaptureSupport.shootAndSave(ctx, window, areas)
                            : new AICapture[0];

                    List<AISource> shotSources = new ArrayList<>();
                    for (AICapture capture : shot) {
                        AISource source = SourceSupport.fromCapture(capture);
                        if (source != null) shotSources.add(source);
                    }

                    List<UByteArrayInputStream> streams = new ArrayList<>();
                    for (AISource source : imageSources) {
                        UByteArrayInputStream stream = imageStream(source);
                        if (stream != null) streams.add(stream);
                    }
                    for (AICapture capture : shot)
                        if (capture.getImage() != null) streams.add(new UByteArrayInputStream(capture.getImage()));

                    if (streams.isEmpty()) p.asyncSend(wire, skill, callback);
                    else p.asyncImageSend(wire, skill, callback, streams.toArray(new UByteArrayInputStream[0]));

                    return shotSources;
                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> failSend(sending, msg, text, e));
                    return null;
                }
            }, shotSources -> {
                if (shotSources == null || shotSources.isEmpty()) return;
                for (AISource source : shotSources) request.addAttachment(source);
                addAttachments(shotSources);
                BackgroundTask.runCatching(this, null, () -> ctx.saveChat(sending), null);
            });
        }
        // No save here: the chat was persisted before dispatch (above), the response is
        // persisted by AssistantCallback, and a capture-carrying send saves once more after the
        // attachments land. A second unconditional save on another worker raced the first for a
        // chat with no GUID yet and inserted a duplicate row.
        pendingSkills.clear();
        clearPendingSources();
    }

    private UByteArrayInputStream imageStream(AISource source) {
        AICapture capture = ctx.getCapture(source.getCaptureGUID());
        return (capture != null && capture.getImage() != null)
                ? new UByteArrayInputStream(capture.getImage())
                : null;
    }

    private static String defaultPrompt(List<AISource> imageSources, List<AISource> textSources, CaptureArea[] areas) {
        if (!imageSources.isEmpty() || areas.length > 0) return "Describe this image.";
        return textSources.size() == 1 ? "Review the attached source." : "Review the attached sources.";
    }

    private void failSend(AIChat sending, AIMessage msg, String text, Exception e) {
        sendButton.setEnabled(true);
        sending.getMessages().remove(msg);
        BackgroundTask.runCatching(this, null, () -> ctx.saveChat(sending), null);
        if (sending == ctx.currentChat()) {
            refreshPrompt();
            if (composer.getText().isBlank()) composer.setText(text);
        }
        showErrorDialog(this, AIAssistantUtil.ChatPage.SEND_DIALOG.getDisplayName(), "Send failed: " + e.getMessage() + timeoutHint(e, ctx.getCallTimeoutSeconds()), e);
    }

    /**
     * A send that ran out of time names the setting that raises the limit (2026-10-31): a
     * {@link java.io.InterruptedIOException} anywhere in the chain (a socket timeout is one), or
     * a message that says so. Any other failure adds nothing.
     */
    public static String timeoutHint(Throwable e, long timeoutSeconds) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            String m = t.getMessage();
            if (t instanceof java.io.InterruptedIOException || (m != null && m.toLowerCase(Locale.ROOT).contains("timeout")))
                return "\n\nThe provider did not answer within " + timeoutSeconds
                        + " s. Account > Settings > Assistant raises the reply timeout.";
        }
        return "";
    }

    /**
     * Puts the reply's fenced code blocks on the system clipboard, joined by a blank line; a reply
     * with no code block leaves the clipboard untouched. Runs on the EDT (it is called from the
     * send callback's EDT half); a clipboard that is held by another application is not an error
     * worth a dialog, so the failure is swallowed.
     */
    static String codeToCopy(String response) {
        List<String> blocks = AssistantMDDecoder.codeBlocks(response);
        return blocks.isEmpty() ? null : String.join("\n\n", blocks);
    }

    private void copyCode(String response) {
        String code = codeToCopy(response);
        if (code == null) return;
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(code), null);
        } catch (IllegalStateException ignored) {
            // the clipboard is currently unavailable; the bubble's Copy button is still there
        }
    }

    /** @param who the reply's {@code provider · model} line ({@link ChatHistoryModel#replyMeta}); null for a user bubble */
    private void addMessage(String response, boolean user, String who, Integer latency, Integer inTokens, Integer outTokens) {
        addMessage(response, user, who, latency, inTokens, outTokens, -1);
    }

    /** @param index the message's place in the chat, for a prompt that can carry the history marker; -1 for none */
    private void addMessage(String response, boolean user, String who, Integer latency, Integer inTokens, Integer outTokens, int index) {
        final boolean marked = user && index > 0 && index == HistoryMarker.startOf(ctx.currentChat());
        Map<String, Runnable> saveAs = null;
        if (!user && !saveTargets.isEmpty()) {
            saveAs = new LinkedHashMap<>();
            for (Map.Entry<String, BiConsumer<String, String>> target : saveTargets.entrySet()) {
                String label = target.getKey();
                BiConsumer<String, String> handler = target.getValue();
                saveAs.put(label, () -> {
                    try {
                        handler.accept("", response);
                    } catch (RuntimeException refused) {
                        JOptionPane.showMessageDialog(this, refused.getMessage(),
                                AIAssistantUtil.ChatPage.NOT_VALID_DIALOG.getDisplayName() + " " + label, JOptionPane.ERROR_MESSAGE);
                    }
                });
            }
        }
        // a user bubble carries a copy icon that puts the prompt back in the composer (2026-10-27)
        JComponent bubble = chatBubble(response, who, user, latency, inTokens, outTokens,
                user ? null : () -> {
                    if (onSaveAsSkill != null) onSaveAsSkill.accept(response);
                }, saveAs,
                user ? () -> insertIntoComposer(response) : null,
                // the first prompt carries no flag: history from it on is the whole conversation
                user && index > 0 ? () -> markHistory(marked ? 0 : index) : null, marked,
                // a reply carries a mail icon when the host can send (2026-12-14)
                !user && ctx.getReportMailer() != null ? () -> mailReply(response) : null);
        String cons = user
                ? "wmin 0, wmax 60%, alignx trailing"
                : "growx, wmin 0, wmax 92%, alignx leading";
        transcript.add(bubble, cons);
        transcript.revalidate();
        transcript.repaint();

        SwingUtilities.invokeLater(() -> {
            JScrollBar v = transcriptScroll.getVerticalScrollBar();
            v.setValue(v.getMaximum());
        });
    }

    /**
     * Renders what a turn was sent with. Image sources get an empty thumbnail slot up front and the
     * pixels loaded into it off the EDT, so the rows keep their order whatever the store does.
     */
    private void addAttachments(List<AISource> sources) {
        for (AISource source : sources) {
            if (!source.isImage()) {
                // part of the chat now: the same full view as the pending area, without Delete
                transcript.add(sourceView(source, null), SOURCE_VIEW_CONSTRAINT);
                continue;
            }

            JLabel thumb = new JLabel();
            thumb.setBorder(BorderFactory.createLineBorder(UIManager.getColor("Component.borderColor")));
            thumb.setToolTipText(source.getName());
            transcript.add(thumb, ATTACHMENT_CONSTRAINT);

            String guid = source.getCaptureGUID();
            BackgroundTask.run(this, null, () -> {
                AICapture capture = ctx.getCapture(guid);
                return (capture != null) ? CaptureSupport.toImage(capture.getThumbnail()) : null;
            }, image -> {
                if (image == null) return;
                thumb.setIcon(CaptureSupport.scaledIcon(image, 240, 240));
                thumb.revalidate();
                thumb.repaint();
            });
        }
        transcript.revalidate();
        transcript.repaint();
    }

    private void addAttachments(AIRequest request) {
        List<AISource> sources = new ArrayList<>();
        for (NVEntity e : request.getAttachments().values()) sources.add((AISource) e);
        if (!sources.isEmpty()) addAttachments(sources);
    }

    /** The non-image sources persisted on a request, in attachment order. */
    static List<AISource> textSourcesOf(AIRequest request) {
        List<AISource> out = new ArrayList<>();
        if (request == null || request.getAttachments() == null) return out;
        for (NVEntity e : request.getAttachments().values()) {
            AISource source = (AISource) e;
            if (!source.isImage()) out.add(source);
        }
        return out;
    }

    private static String ellipsize(String text, int max) {
        if (text == null) return "";
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    /**
     * A text source rendered in full: a header line (name, then type · origin · size, muted) over
     * an {@link MDViewerPanel} of the content, height-capped with its own scrollbar so a 50 KB
     * scan report does not swallow the transcript. {@code onDelete} non-null adds a Delete button
     * to the header — only the pending area passes one; in the transcript the source is part of
     * the chat and stays.
     */
    private JComponent sourceView(AISource source, Runnable onDelete) {
        JLabel name = new JLabel(ellipsize(source.getName(), CHIP_MAX_CHARS));
        name.setFont(name.getFont().deriveFont(Font.BOLD));
        name.setToolTipText(source.getName());
        JLabel detail = new JLabel(SourceSupport.sublabel(source));
        detail.setFont(detail.getFont().deriveFont(detail.getFont().getSize2D() - 2f));
        detail.setForeground(UIManager.getColor("Label.disabledForeground"));

        JPanel header = new JPanel(new MigLayout("insets 6 10 2 6, gapx 10", "[][grow][]"));
        header.setOpaque(false);
        header.add(name);
        header.add(detail, "wmin 0");
        if (onDelete != null) {
            JButton delete = GUIUtil.applyProp(GUIUtil.iconButton(new IconUtil.DeleteIcon(16), true), AIAssistantUtil.Composer.DROP_SOURCE);
            delete.setFocusable(false);
            delete.addActionListener(_ -> onDelete.run());
            header.add(delete, "alignx trailing");
        }

        MDViewerPanel viewer = new MDViewerPanel();
        viewer.setMarkdown(sourceMarkdown(source));
        JEditorPane pane = viewer.getEditorPane();
        pane.setOpaque(false);
        pane.setBorder(BorderFactory.createEmptyBorder(0, 10, 8, 10));
        JScrollPane body = new JScrollPane(pane,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(d.width, Math.min(d.height, SOURCE_VIEW_MAX_HEIGHT));
            }
        };
        body.setBorder(BorderFactory.createEmptyBorder());
        body.setOpaque(false);
        body.getViewport().setOpaque(false);
        body.getVerticalScrollBar().setUnitIncrement(16);

        JPanel view = new JPanel(new BorderLayout());
        Color bg = UIManager.getColor("Button.background");
        view.setBackground(bg != null ? bg : new Color(0xE6E6E6));
        view.setBorder(BorderFactory.createLineBorder(UIManager.getColor("Component.borderColor")));
        view.add(header, BorderLayout.NORTH);
        view.add(body, BorderLayout.CENTER);
        return view;
    }

    /**
     * The markdown shown for a source: JSON (every scan report is one) goes into a {@code json}
     * fence so it renders as code; anything else is shown as the markdown it is.
     */
    static String sourceMarkdown(AISource source) {
        String content = source.getContent();
        if (content == null) return "";
        String trimmed = content.trim();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return "```json\n" + trimmed + "\n```";
        }
        return content;
    }

    private static Integer latencyOf(AIResponse res) {
        return (res != null && res.getLatency() > 0) ? (int) res.getLatency() : null;
    }

    private static Integer inTokensOf(AIResponse res) {
        return (res != null && res.getInTokens() > 0) ? res.getInTokens() : null;
    }

    private static Integer outTokensOf(AIResponse res) {
        return (res != null && res.getOutTokens() > 0) ? res.getOutTokens() : null;
    }

    private void showAttachPopup() {
        JPopupMenu popup = buildAttachPopup();
        popup.show(attachSkillButton, 0, -popup.getPreferredSize().height);
    }

    /** The {@code +} popup, built fresh on every open (public for the tests and the render harness). */
    public JPopupMenu buildAttachPopup() {
        JPopupMenu popup = new JPopupMenu();
        JPanel content = new JPanel(new MigLayout("wrap 1, insets 10 12 10 12, gapy 4", "[grow]"));
        content.setOpaque(false);

        content.add(sectionLabel(AIAssistantUtil.Composer.SECTION_SKILLS));
        List<AISkill> skills = ctx.getAllSkills();
        if (skills.isEmpty()) {
            JLabel none = GUIUtil.applyProp(new JLabel(), AIAssistantUtil.Composer.EMPTY_SKILLS);
            none.setEnabled(false);
            content.add(none);
        } else {
            Map<AISkill.SkillType, List<AISkill>> byType = groupByType(skills);
            boolean showHeaders = byType.size() > 1;

            for (Map.Entry<AISkill.SkillType, List<AISkill>> group : byType.entrySet()) {
                if (showHeaders) {
                    AISkill.SkillType type = group.getKey();
                    content.add(sectionLabel(type != null ? type.getName() : "other"), "gaptop 6");
                }

                for (AISkill skill : group.getValue()) {
                    content.add(skill.getSkillType() == AISkill.SkillType.PROMPT_SKILL
                            ? promptSkillRow(skill, popup)
                            : attachSkillRow(skill));
                }
            }
        }

        if (!builtInSkills.isEmpty()) {
            content.add(sectionLabel(AIAssistantUtil.Composer.SECTION_BUILT_IN), "gaptop 6");
            for (BuiltInSkill b : builtInSkills.values()) content.add(builtInSkillRow(b));
        }

        content.add(sectionLabel(AIAssistantUtil.Composer.SECTION_SOURCES), "gaptop 10");
        for (AISource source : pendingSources) content.add(sourceRow(source));
        content.add(attachImageRow(popup));
        content.add(attachFileRow(popup));
        content.add(attachURLRow(popup));

        content.add(sectionLabel(AIAssistantUtil.Composer.SECTION_CAPTURE), "gaptop 10");
        content.add(defineAreaRow(popup));
        content.add(areaSection(popup), "growx");

        popup.add(content);
        return popup;
    }

    /** A built-in skill's row: a tick box like an md skill's; ticked, it goes with the next message. */
    private JCheckBox builtInSkillRow(BuiltInSkill b) {
        JCheckBox box = new JCheckBox(b.name, isBuiltInSkillAttached(b.name));
        box.setName(BUILT_IN_SKILL + b.name);
        box.setOpaque(false);
        if (b.description != null && !b.description.isEmpty()) box.setToolTipText(b.description);
        box.addActionListener(_ -> attachBuiltInSkill(b.name, box.isSelected()));
        return box;
    }

    private JComponent areaSection(JPopupMenu popup) {
        CaptureArea[] all = ctx.getCaptureAreaSet().getCaptureAreas();
        if (all.length == 0) {
            JLabel none = GUIUtil.applyProp(new JLabel(), AIAssistantUtil.Composer.EMPTY_AREAS);
            none.setEnabled(false);
            return none;
        }

        JPanel areas = new JPanel(new MigLayout("wrap 1, insets 0, gapy 2", "[grow]"));
        areas.setOpaque(false);

        List<JCheckBox> rowBoxes = new ArrayList<>();
        JCheckBox allBox = GUIUtil.applyProp(new JCheckBox("", areasToSend().length == all.length), AIAssistantUtil.Composer.ALL_AREAS);
        allBox.setOpaque(false);
        allBox.addActionListener(_ -> {
            boolean on = allBox.isSelected();
            tickedAreas.clear();
            if (on) Collections.addAll(tickedAreas, ctx.getCaptureAreaSet().getCaptureAreas());
            for (JCheckBox box : rowBoxes) box.setSelected(on);
            refreshSkillTooltip();
        });

        for (CaptureArea area : all) {
            JCheckBox box = new JCheckBox(area.getName(), tickedAreas.contains(area));
            box.setOpaque(false);
            box.setToolTipText(CaptureSupport.areaSublabel(area) + ", captured when the message is sent");
            box.addActionListener(_ -> {
                if (box.isSelected()) tickedAreas.add(area);
                else tickedAreas.remove(area);
                allBox.setSelected(rowBoxes.stream().allMatch(AbstractButton::isSelected));
                refreshSkillTooltip();
            });
            rowBoxes.add(box);

            JButton remove = GUIUtil.applyProp(GUIUtil.iconButton(new IconUtil.DeleteIcon(14), true), AIAssistantUtil.Composer.REMOVE_AREA);
            remove.setFocusable(false);

            JPanel row = new JPanel(new BorderLayout());
            row.setOpaque(false);
            row.add(box, BorderLayout.CENTER);
            row.add(remove, BorderLayout.EAST);

            remove.addActionListener(_ -> {
                ctx.getCaptureAreaSet().removeCaptureAreas(area);
                tickedAreas.remove(area);
                rowBoxes.remove(box);
                areas.remove(row);
                allBox.setSelected(rowBoxes.stream().allMatch(AbstractButton::isSelected));
                areas.revalidate();
                areas.repaint();
                popup.pack();
                refreshSkillTooltip();
            });
            areas.add(row, "growx");
        }

        JScrollPane areaScroll = new JScrollPane(areas);
        areaScroll.setBorder(BorderFactory.createEmptyBorder());
        areaScroll.getViewport().setOpaque(false);
        areaScroll.setOpaque(false);
        areaScroll.getVerticalScrollBar().setUnitIncrement(16);
        areaScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        areaScroll.setPreferredSize(new Dimension(
                areas.getPreferredSize().width + 16,
                Math.min(areas.getPreferredSize().height + 4, AREA_LIST_MAX_HEIGHT)));

        JPanel section = new JPanel(new MigLayout("wrap 1, insets 0, gapy 2", "[grow]"));
        section.setOpaque(false);
        section.add(allBox);
        section.add(areaScroll, "growx");
        return section;
    }

    private JCheckBox sourceRow(AISource source) {
        JCheckBox box = new JCheckBox(source.getName(), true);
        box.setOpaque(false);
        box.setToolTipText(SourceSupport.sublabel(source) + ", uncheck to drop it");
        box.addActionListener(_ -> {
            pendingSources.remove(source);
            refreshSkillTooltip();
        });
        return box;
    }

    private JButton attachFileRow(JPopupMenu popup) {
        JButton button = GUIUtil.applyProp(new JButton(), AIAssistantUtil.Composer.ATTACH_FILE);
        button.putClientProperty("JButton.buttonType", "borderless");
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFocusable(false);
        button.addActionListener(_ -> {
            popup.setVisible(false);
            chooseFile();
        });
        return button;
    }

    private JButton attachURLRow(JPopupMenu popup) {
        JButton button = GUIUtil.applyProp(new JButton(), AIAssistantUtil.Composer.ADD_URL);
        button.putClientProperty("JButton.buttonType", "borderless");
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFocusable(false);
        button.addActionListener(_ -> {
            popup.setVisible(false);
            promptForURL();
        });
        return button;
    }

    private JButton attachImageRow(JPopupMenu popup) {
        JButton button = GUIUtil.applyProp(new JButton(), AIAssistantUtil.Composer.ATTACH_IMAGE);
        button.putClientProperty("JButton.buttonType", "borderless");
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFocusable(false);
        button.addActionListener(_ -> {
            popup.setVisible(false);
            chooseImage();
        });
        return button;
    }

    private JButton defineAreaRow(JPopupMenu popup) {
        JButton button = GUIUtil.applyProp(new JButton(new IconUtil.AreaIcon(14)), AIAssistantUtil.Composer.CAPTURE_AREA);
        button.putClientProperty("JButton.buttonType", "borderless");
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFocusable(false);
        button.addActionListener(_ -> {
            popup.setVisible(false);
            Window window = SwingUtilities.getWindowAncestor(this);
            BackgroundTask.run(this, null, () -> CaptureSupport.select(ctx, window), selection -> {
                if (selection == null) return;
                CaptureArea area = new CaptureArea(
                        "Area " + (ctx.getCaptureAreaSet().getCaptureAreas().length + 1),
                        selection.display(), selection.bounds());
                ctx.getCaptureAreaSet().addCaptureAreas(area);
                tickedAreas.add(area);
                refreshSkillTooltip();
            });
        });
        return button;
    }

    private CaptureArea[] areasToSend() {
        List<CaptureArea> out = new ArrayList<>();
        for (CaptureArea area : ctx.getCaptureAreaSet().getCaptureAreas())
            if (tickedAreas.contains(area)) out.add(area);
        return out.toArray(new CaptureArea[0]);
    }

    private void chooseImage() {
        imageChooser.setDialogTitle(AIAssistantUtil.Composer.ATTACH_IMAGE.getDisplayName());
        imageChooser.setAcceptAllFileFilterUsed(false);
        imageChooser.setFileFilter(new FileNameExtensionFilter(AIAssistantUtil.Composer.IMAGE_FILTER.getDisplayName(), "png", "jpg", "jpeg", "gif", "bmp"));
        imageChooser.setMultiSelectionEnabled(true);
        if (imageChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        for (File file : imageChooser.getSelectedFiles()) {
            BackgroundTask.run(this, null, () -> ImageIO.read(file), image -> {
                if (image == null) {
                    JOptionPane.showMessageDialog(this, "\"" + file.getName() + "\" is not a readable image.",
                            AIAssistantUtil.Composer.ATTACH_IMAGE.getDisplayName(), JOptionPane.WARNING_MESSAGE);
                    return;
                }
                attachImage(image, file.getName());
            });
        }
    }

    private void chooseFile() {
        fileChooser.setDialogTitle(AIAssistantUtil.Composer.ATTACH_FILE.getDisplayName());
        fileChooser.setMultiSelectionEnabled(true);
        if (fileChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File[] files = fileChooser.getSelectedFiles();
        BackgroundTask.run(this, null, () -> {
            List<AISource> read = new ArrayList<>();
            for (File file : files) {
                if (SourceSupport.isImageFile(file)) {
                    BufferedImage image = ImageIO.read(file);
                    if (image != null)
                        read.add(SourceSupport.fromCapture(
                                ctx.saveCapture(CaptureSupport.toCapture(image, file.getName(), file.getName()))));
                } else {
                    read.add(SourceSupport.fromFile(file));
                }
            }
            return read;
        }, sources -> {
            if (sources == null) return;
            for (AISource source : sources) if (source != null) pendingSources.add(source);
            refreshSkillTooltip();
        });
    }

    private void promptForURL() {
        String url = JOptionPane.showInputDialog(this, "Fetch a page and attach its text", AIAssistantUtil.Composer.ADD_URL.getDisplayName(),
                JOptionPane.PLAIN_MESSAGE);
        if (url == null || url.isBlank()) return;

        String trimmed = url.trim();
        String target = trimmed.matches("(?i)^https?://.*") ? trimmed : "https://" + trimmed;
        BackgroundTask.run(this, null, () -> SourceSupport.fromURL(target), source -> {
            if (source == null) return;
            pendingSources.add(source);
            refreshSkillTooltip();
        });
    }

    private void clearPendingSources() {
        pendingSources.clear();
        refreshSkillTooltip();
    }

    private JCheckBox attachSkillRow(AISkill skill) {
        JCheckBox box = new JCheckBox(skill.getName(), pendingSkills.contains(skill));
        box.setOpaque(false);
        if (skill.getDescription() != null && !skill.getDescription().isEmpty())
            box.setToolTipText(skill.getDescription());
        box.addActionListener(_ -> {
            if (box.isSelected()) {
                if (!pendingSkills.contains(skill)) pendingSkills.add(skill);
            } else {
                pendingSkills.remove(skill);
            }
            refreshSkillTooltip();
        });
        return box;
    }

    private JButton promptSkillRow(AISkill skill, JPopupMenu popup) {
        JButton insert = new JButton(skill.getName());
        insert.putClientProperty("JButton.buttonType", "borderless");
        insert.setHorizontalAlignment(SwingConstants.LEFT);
        insert.setFocusable(false);
        insert.setToolTipText(skill.getDescription() != null && !skill.getDescription().isEmpty()
                ? skill.getDescription() + " (inserts into the message)"
                : AIAssistantUtil.Composer.INSERT_SKILL.getDescription());
        insert.addActionListener(_ -> {
            popup.setVisible(false);
            insertIntoComposer(skill.getContent());
        });
        return insert;
    }

    private void insertIntoComposer(String text) {
        if (text == null || text.isBlank()) return;

        String existing = composer.getText();
        if (existing.isBlank()) {
            composer.setText(text);
        } else {
            int caret = Math.min(composer.getCaretPosition(), existing.length());
            String before = existing.substring(0, caret);
            composer.insert(before.endsWith("\n") ? text : "\n\n" + text, caret);
        }

        composer.setCaretPosition(composer.getDocument().getLength());
        composer.requestFocusInWindow();
    }

    private static Map<AISkill.SkillType, List<AISkill>> groupByType(List<AISkill> skills) {
        Comparator<AISkill> byName =
                Comparator.comparing(AISkill::getName, Comparator.nullsLast(String::compareToIgnoreCase));
        Map<AISkill.SkillType, List<AISkill>> byType = new LinkedHashMap<>();

        for (AISkill.SkillType type : AISkill.SkillType.values()) {
            List<AISkill> ofType = skills.stream()
                    .filter(s -> s.getSkillType() == type)
                    .sorted(byName)
                    .toList();
            if (!ofType.isEmpty()) byType.put(type, ofType);
        }

        List<AISkill> untyped = skills.stream()
                .filter(s -> s.getSkillType() == null)
                .sorted(byName)
                .toList();
        if (!untyped.isEmpty()) byType.put(null, untyped);

        return byType;
    }

    /** A popup section header named for its constant; the text is the display name in capitals. */
    private static JLabel sectionLabel(GetNameDescriptionDisplay ref) {
        JLabel label = sectionLabel(ref.getDisplayName());
        label.setName(ref.getName());
        return label;
    }

    private static JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text.toUpperCase());
        label.setFont(label.getFont().deriveFont(Font.BOLD, label.getFont().getSize2D() - 2f));
        label.setForeground(UIManager.getColor("Label.disabledForeground"));
        return label;
    }

    private void refreshSkillTooltip() {
        if (attachSkillButton == null) return;
        // first, so removing the last pending source clears the area (the early return below
        // used to skip it and the deleted view stayed on screen)
        refreshPendingPanel();
        refreshPendingChips();
        CaptureArea[] areas = areasToSend();
        if (pendingSkills.isEmpty() && pendingSources.isEmpty() && areas.length == 0) {
            attachSkillButton.setToolTipText(AIAssistantUtil.Composer.ATTACH.getDescription());
            return;
        }
        StringBuilder names = new StringBuilder();
        for (AISkill s : pendingSkills) {
            if (!names.isEmpty()) names.append(", ");
            names.append(s.getName());
        }
        for (AISource source : pendingSources) {
            if (!names.isEmpty()) names.append(", ");
            names.append(source.getName());
        }
        for (CaptureArea area : areas) {
            if (!names.isEmpty()) names.append(", ");
            names.append(area.getName());
        }
        attachSkillButton.setToolTipText(AIAssistantUtil.Composer.ATTACHED.getDisplayName() + " " + names);
    }

    /**
     * Rebuilds the conditional entries at the end of the transcript: one full
     * {@link #sourceView} per pending text source, each with Delete. Images stay in the
     * {@code +} popup (they are shown as thumbnails once sent). Scrolls to the bottom so a
     * freshly attached report is in view.
     */
    private void refreshPendingPanel() {
        if (transcript == null) return;
        removePendingViews();
        for (AISource source : new ArrayList<>(pendingSources)) {
            if (source.isImage()) continue;
            JComponent view = sourceView(source, () -> {
                pendingSources.remove(source);
                refreshSkillTooltip();
            });
            transcript.add(view, SOURCE_VIEW_CONSTRAINT);
            pendingViews.add(view);
        }
        transcript.revalidate();
        transcript.repaint();
        if (!pendingViews.isEmpty()) {
            SwingUtilities.invokeLater(() -> {
                JScrollBar v = transcriptScroll.getVerticalScrollBar();
                v.setValue(v.getMaximum());
            });
        }
    }

    /** Takes the conditional entries out of the transcript; the pending sources themselves stay. */
    private void removePendingViews() {
        for (JComponent view : pendingViews) transcript.remove(view);
        pendingViews.clear();
    }

    public void attachText(String text, String name) {
        if (text == null || text.isBlank())
            throw new AccessSecurityException("There is nothing to send.");
        if (ctx.currentChat() == null)
            throw new AccessSecurityException("Open a chat first (Chat > New chat)");
        pendingSources.add(SourceSupport.fromText(text, name));
        refreshSkillTooltip();
        composer.requestFocusInWindow();
    }

    public void reset() {
        selecting = false;
        picked.clear();
        sendFullHistory.setSelected(false);
        autoCopyCode.setSelected(false);
        pendingSkills.clear();
        tickedAreas.clear();
        clearPendingSources();
        cancelDictation();
        composer.setText("");
        history.reset();
        returnToConversation = false;
        chatCards.show("list");
    }
}
