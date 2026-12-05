package io.xlogistx.nosneak.ai.assistant.panels;

import io.xlogistx.nosneak.ai.AIException;
import io.xlogistx.nosneak.ai.AIProvider;
import io.xlogistx.nosneak.ai.assistant.AIAPIProvider;
import io.xlogistx.nosneak.ai.assistant.AssistantContext;
import io.xlogistx.gui.FilterComboBox;
import io.xlogistx.gui.UITokens;
import io.xlogistx.nosneak.ai.assistant.ModelFilter;
import org.zoxweb.server.util.ServerUtil;
import org.zoxweb.shared.util.SUS;

import javax.swing.*;
import java.awt.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.Predicate;

public final class PanelSupport {

    private static final DateTimeFormatter ROW_TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private PanelSupport() {
    }

    /**
     * An error dialog that can hold a whole stack trace: {@code summary} as a one-line label,
     * the trace below it in a read-only mono text area inside a scroll pane of fixed size. A
     * plain {@code showMessageDialog} with the trace in the message grows to the trace's height
     * and can run off the screen (2026-09-23, the {@code Send failed} dialogs). Selectable, so
     * the trace can be copied out.
     */
    public static void showErrorDialog(Component parent, String title, String summary, Throwable error) {
        String trace = error == null ? "" : ServerUtil.throwableToString(error);
        JTextArea area = new JTextArea(trace, 18, 80);
        area.setEditable(false);
        area.setLineWrap(false);
        area.setFont(UITokens.mono(-1f));
        area.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(720, 320));

        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.add(new JLabel(summary), BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);
        JOptionPane.showMessageDialog(parent, body, title, JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Providers are carried in the combo by id, not label — two providers can share a name, and a
     * label can be edited after a chat is already bound to it.
     */
    public static void fillProviders(AssistantContext ctx, JComboBox<String> box) {
        box.removeAllItems();
        for (AIProvider p : ctx.getProviders().getCacheMap().values()) box.addItem(p.getID());
    }

    public static ListCellRenderer<Object> providerRenderer(AssistantContext ctx) {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                AIProvider p = (value instanceof String id) ? ctx.lookupProvider(id) : null;
                return super.getListCellRendererComponent(list,
                        p != null ? p.getName() : value, index, selected, focused);
            }
        };
    }

    /**
     * Selects the entry a chat is bound to, resolving a legacy provider name to its id.
     */
    public static void selectProvider(AssistantContext ctx, JComboBox<String> box, String ref) {
        AIProvider p = ctx.lookupProvider(ref);
        box.setSelectedItem(p != null ? p.getID() : ref);
    }

    /**
     * The one model box of the module (2026-12-05; the maintainer, on the Edit chat form: "the
     * model is not searchable … it should be standardized"): gui-audio's {@code FilterComboBox}
     * with the {@link ModelFilter} grammar. Typing narrows the drop-down ({@code mini},
     * {@code gpt*}, {@code !mini}; {@code *} lists everything the provider discovered), blank
     * shows the chat models, and a typed name the list does not offer is kept. The conversation,
     * the New chat and Edit chat forms and the provider form all build theirs here, and fill it
     * with {@link #fillModels(AssistantContext, JComboBox, String)}.
     */
    public static FilterComboBox<String> modelBox() {
        FilterComboBox<String> box = new FilterComboBox<>();
        box.setFreeText(true);
        ModelFilter grammar = new ModelFilter();
        box.setMatcher((typed, model) -> {
            if (!typed.trim().equals(grammar.getPatterns())) grammar.setPatterns(typed);
            return grammar.accepts(model);
        });
        return box;
    }

    /** Every model the provider discovered, for a {@link #modelBox()}: what shows is its matcher's call. */
    public static void fillModels(AssistantContext ctx, JComboBox<String> box, String providerRef) {
        fillModels(ctx, box, providerRef, _ -> true);
    }

    /**
     * Refills {@code box} with the provider's cached catalog, keeping the models {@code accept}
     * says (2026-10-28: the conversation's combo takes everything and filters as the subject
     * types, so the rule is the caller's). An unknown provider or no catalog leaves it empty.
     */
    public static void fillModels(AssistantContext ctx, JComboBox<String> box, String providerRef,
                                  Predicate<String> accept) {
        box.removeAllItems();
        AIProvider p = ctx.lookupProvider(providerRef);
        if (p == null) return;
        try {
            String[] models = p.getModelCatalog().models();
            if (models != null) for (String m : models) {
                if (accept.test(m)) box.addItem(m);
            }
        } catch (AIException _) {
        }
    }

    /**
     * Repopulates the model combo when the provider changes, preselecting that provider's default.
     */
    public static void bindProviderModels(AssistantContext ctx, JComboBox<String> providerBox,
                                          JComboBox<String> modelBox) {
        providerBox.setEditable(false);
        providerBox.setRenderer(providerRenderer(ctx));
        providerBox.addActionListener(_ -> {
            String ref = (String) providerBox.getSelectedItem();
            fillModels(ctx, modelBox, ref);
            AIProvider p = ctx.lookupProvider(ref);
            if (p instanceof AIAPIProvider api) {
                String preferred = api.getConfig().getDefaultModel();
                if (preferred != null && !preferred.isBlank()) modelBox.setSelectedItem(preferred);
            }
        });
    }

    public static String deleteConfirm(String name, String noun) {
        String subject = (name == null || name.isBlank()) ? "this " + noun : "'" + name + "'";
        return "Delete " + subject + "? This permanently removes it.";
    }

    public static String timestamp(long millis) {
        if (millis <= 0) return "n/a";
        return ROW_TIMESTAMP.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
    }

    public static String blankTo(String value, String fallback) {
        String trimmed = SUS.trimOrNull(value);
        return (trimmed != null) ? trimmed : fallback;
    }
}