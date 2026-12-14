package io.xlogistx.nosneak.ai.assistant;

import io.xlogistx.common.util.NVColor;
import io.xlogistx.gui.GUIUtil;
import io.xlogistx.gui.IconUtil;
import io.xlogistx.gui.BackgroundTask;
import io.xlogistx.gui.MDToPDF;
import io.xlogistx.gui.MDViewerPanel;
import io.xlogistx.gui.pdf.PDFViewerPanel;
import org.zoxweb.shared.util.NVGenericMap;

import javax.swing.*;
import java.awt.*;
import java.util.Map;
import java.util.concurrent.Callable;

public class AssistantUtil {

    /** Component name of the user bubble's copy icon (puts the prompt back in the composer). */
    /** The reuse-prompt icon's component name: {@code AIAssistantUtil.ChatBubble.REUSE}. */
    public static final String REUSE_PROMPT = AIAssistantUtil.ChatBubble.REUSE.getName();

    public static JComponent chatBubble(NVGenericMap response, boolean user, Integer latency,
                                        Integer inTokens, Integer outTokens) {
        return chatBubble(AssistantMDDecoder.SINGLETON.decode(response), user, latency, inTokens, outTokens);
    }

    public static JComponent chatBubble(String markdown, boolean user, Integer latency,
                                        Integer inTokens, Integer outTokens) {
        return chatBubble(markdown, user, latency, inTokens, outTokens, null);
    }

    /**
     * @param latency   milliseconds, or null / 0 to omit
     * @param inTokens  prompt tokens the provider reported, or null / 0 to omit
     * @param outTokens completion tokens the provider reported, or null / 0 to omit
     *                  (2026-09-23: the detail line shows in and out separately, no total)
     */
    public static JComponent chatBubble(String markdown, boolean user, Integer latency,
                                        Integer inTokens, Integer outTokens, Runnable onSaveAsSkill) {
        return chatBubble(markdown, user, latency, inTokens, outTokens, onSaveAsSkill, null);
    }

    /**
     * @param saveAs the host's save targets (2026-10-26): label to action, rendered after
     *               <i>Save as skill</i> as one borderless <i>Save as &lt;label&gt;</i> button each,
     *               on assistant bubbles only. The app registers "probe", so a reply that is a
     *               probe definition lands in the probe library in one click. Null or empty = none.
     */
    public static JComponent chatBubble(String markdown, boolean user, Integer latency,
                                        Integer inTokens, Integer outTokens, Runnable onSaveAsSkill,
                                        Map<String, Runnable> saveAs) {
        return chatBubble(markdown, null, user, latency, inTokens, outTokens, onSaveAsSkill, saveAs);
    }

    /**
     * @param who the reply's {@code provider · model} (2026-10-27, the conversation's provider
     *            switch), shown first on the detail line; null for a user bubble or when unknown
     */
    public static JComponent chatBubble(String markdown, String who, boolean user, Integer latency,
                                        Integer inTokens, Integer outTokens, Runnable onSaveAsSkill,
                                        Map<String, Runnable> saveAs) {
        return chatBubble(markdown, who, user, latency, inTokens, outTokens, onSaveAsSkill, saveAs, null);
    }

    /**
     * @param onReuse what a click on the user bubble's copy icon does (2026-10-27): the host puts
     *                the prompt back in the composer so it can be sent again. User bubbles only;
     *                null = no icon. The button is named {@code REUSE_PROMPT} for tests.
     */
    public static JComponent chatBubble(String markdown, String who, boolean user, Integer latency,
                                        Integer inTokens, Integer outTokens, Runnable onSaveAsSkill,
                                        Map<String, Runnable> saveAs, Runnable onReuse) {
        return chatBubble(markdown, who, user, latency, inTokens, outTokens, onSaveAsSkill, saveAs, onReuse, null, false);
    }

    /**
     * @param onMark what a click on the user bubble's flag icon does (2026-11-27): the host puts
     *               the chat's history marker on this message, or takes it off when
     *               {@code marked}. User bubbles only; null = no icon. The button is named
     *               {@code ChatBubble.MARK} or, on the marked message, {@code ChatBubble.UNMARK}.
     * @param marked this message is where the history starts
     */
    public static JComponent chatBubble(String markdown, String who, boolean user, Integer latency,
                                        Integer inTokens, Integer outTokens, Runnable onSaveAsSkill,
                                        Map<String, Runnable> saveAs, Runnable onReuse,
                                        Runnable onMark, boolean marked) {
        return chatBubble(markdown, who, user, latency, inTokens, outTokens, onSaveAsSkill, saveAs, onReuse, onMark, marked, null);
    }

    /**
     * @param onMail what a click on the reply's mail icon does (2026-12-14): the host sends the
     *               reply as a PDF attached to an email. Assistant bubbles only; null = no icon.
     *               The button is named {@code ChatBubble.EMAIL}.
     */
    public static JComponent chatBubble(String markdown, String who, boolean user, Integer latency,
                                        Integer inTokens, Integer outTokens, Runnable onSaveAsSkill,
                                        Map<String, Runnable> saveAs, Runnable onReuse,
                                        Runnable onMark, boolean marked, Runnable onMail) {

        boolean targets = !user && saveAs != null && !saveAs.isEmpty();
        boolean reuse = user && onReuse != null && markdown != null;
        boolean mark = user && onMark != null && markdown != null;
        MDViewerPanel mdViewerPanel = new MDViewerPanel();
        mdViewerPanel.setMarkdown(markdown);

        JEditorPane pane = mdViewerPanel.getEditorPane();
        pane.setOpaque(false);
        pane.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        Color accent = UIManager.getColor("Component.accentColor");
        Color bg = user
                ? (accent != null ? accent : new Color(0x2D7FF9))
                : UIManager.getColor("Button.background");
        if (bg == null) bg = new Color(0xE6E6E6);

        if (user) pane.setForeground(Color.WHITE);

        Bubble bubble = new Bubble(bg);
        bubble.add(pane, BorderLayout.CENTER);
        String detail = user ? null : detailLine(who, latency, inTokens, outTokens);
        if (detail != null || (!user && onSaveAsSkill != null) || targets || reuse || mark) {
            JPanel south = new JPanel(new FlowLayout(user ? FlowLayout.RIGHT : FlowLayout.LEFT, 8, 0));
            south.setOpaque(false);
            south.setBorder(BorderFactory.createEmptyBorder(0, 12, 6, 12));
            if (detail != null) {
                JLabel label = GUIUtil.applyProp(new JLabel(detail), AIAssistantUtil.ChatBubble.DETAIL);
                label.setFont(label.getFont().deriveFont(label.getFont().getSize2D() - 2f));
                label.setForeground(UIManager.getColor("Label.disabledForeground"));
                south.add(label);
            }
            if (onSaveAsSkill != null) {
                JButton saveAsSkill = GUIUtil.applyProp(new JButton(), AIAssistantUtil.ChatBubble.SAVE_AS_SKILL);
                saveAsSkill.putClientProperty("JButton.buttonType", "borderless");
                saveAsSkill.setFont(saveAsSkill.getFont().deriveFont(saveAsSkill.getFont().getSize2D() - 2f));
                saveAsSkill.setForeground(UIManager.getColor("Label.disabledForeground"));
                saveAsSkill.setFocusable(false);
                saveAsSkill.addActionListener(_ -> onSaveAsSkill.run());
                south.add(saveAsSkill);
            }
            if (targets) {
                for (Map.Entry<String, Runnable> target : saveAs.entrySet()) {
                    JButton saveAsTarget = GUIUtil.applyProp(new JButton(), AIAssistantUtil.ChatBubble.SAVE_AS);
                    saveAsTarget.setName(AIAssistantUtil.ChatBubble.SAVE_AS.getName() + "." + target.getKey());
                    saveAsTarget.setText(AIAssistantUtil.ChatBubble.SAVE_AS.getDisplayName() + " " + target.getKey());
                    saveAsTarget.putClientProperty("JButton.buttonType", "borderless");
                    saveAsTarget.setFont(saveAsTarget.getFont().deriveFont(saveAsTarget.getFont().getSize2D() - 2f));
                    saveAsTarget.setForeground(UIManager.getColor("Label.disabledForeground"));
                    saveAsTarget.setFocusable(false);
                    saveAsTarget.setToolTipText(AIAssistantUtil.ChatBubble.SAVE_AS.getDescription() + " " + target.getKey());
                    saveAsTarget.addActionListener(_ -> target.getValue().run());
                    south.add(saveAsTarget);
                }
            }
            if (reuse) {
                JButton reusePrompt = GUIUtil.applyProp(new JButton(new IconUtil.CopyIcon(16, Color.WHITE)), AIAssistantUtil.ChatBubble.REUSE);
                reusePrompt.putClientProperty("JButton.buttonType", "borderless");
                reusePrompt.setOpaque(false);
                reusePrompt.setContentAreaFilled(false);
                reusePrompt.setFocusable(false);
                reusePrompt.addActionListener(_ -> onReuse.run());
                south.add(reusePrompt);
            }
            if (mark) {
                JButton markHistory = GUIUtil.applyProp(
                        new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/" + (marked ? "check" : "flag") + ".svg", 16, Color.WHITE)),
                        marked ? AIAssistantUtil.ChatBubble.UNMARK : AIAssistantUtil.ChatBubble.MARK);
                markHistory.putClientProperty("JButton.buttonType", "borderless");
                markHistory.setOpaque(false);
                markHistory.setContentAreaFilled(false);
                markHistory.setFocusable(false);
                markHistory.addActionListener(_ -> onMark.run());
                south.add(markHistory);
            }
            if (!user && markdown != null) {
                JButton copyMarkdown = GUIUtil.applyProp(new JButton(new IconUtil.CopyIcon(16)), AIAssistantUtil.ChatBubble.COPY);
                copyMarkdown.putClientProperty("JButton.buttonType", "borderless");
                copyMarkdown.setFont(copyMarkdown.getFont().deriveFont(copyMarkdown.getFont().getSize2D() - 2f));
                copyMarkdown.setForeground(UIManager.getColor("Label.disabledForeground"));
                copyMarkdown.setFocusable(false);
                copyMarkdown.addActionListener(_ -> copyResponse(pane));
                south.add(copyMarkdown);

                JButton convertMDToPDF = GUIUtil.applyProp(new JButton(new IconUtil.PDFIcon(16, Color.WHITE)), AIAssistantUtil.ChatBubble.PDF);
                convertMDToPDF.putClientProperty("JButton.buttonType", "borderless");
                convertMDToPDF.setFont(convertMDToPDF.getFont().deriveFont(convertMDToPDF.getFont().getSize2D() - 2f));
                convertMDToPDF.setForeground(UIManager.getColor("Label.disabledForeground"));
                convertMDToPDF.setFocusable(false);
                convertMDToPDF.addActionListener(_ -> showAsPDF(convertMDToPDF, AIAssistantUtil.ChatBubble.PDF_DIALOG.getDisplayName(), markdown));
                south.add(convertMDToPDF);

                if (onMail != null) {
                    JButton mail = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/mail.svg", 16)), AIAssistantUtil.ChatBubble.EMAIL);
                    mail.putClientProperty("JButton.buttonType", "borderless");
                    mail.setFocusable(false);
                    mail.addActionListener(_ -> onMail.run());
                    south.add(mail);
                }
            }
            bubble.add(south, BorderLayout.SOUTH);
        }

        return bubble;
    }

    /** The markdown as a PDF document's bytes; slow (fonts embedded, layout), so never on the event thread. */
    public static byte[] toPDF(String markdown) throws java.io.IOException {
        return MDToPDF.mdToPDF(markdown == null ? "" : markdown).toByteArray();
    }

    /**
     * The bubble's PDF button (2026-09-23): renders the response's markdown to PDF with the
     * toolkit's {@link MDToPDF} off the EDT, then opens it in a {@link PDFViewerPanel} inside a
     * modeless dialog. The conversion is the slow part (fonts embedded, PDFBox layout), so the
     * button is disabled while it runs and {@code BackgroundTask} reports a failure in its own
     * dialog. Everything else — Save, Print, Insert, Delete pages — is the viewer's own toolbar
     * (page editing lives in the toolkit, not here), so the dialog only asks the viewer's
     * {@code confirmDiscard()} before closing on unsaved edits. Also used by the chat header's
     * PDF button (2026-10-07) with the whole chat rendered to one markdown document, hence the
     * {@code title} parameter.
     */
    public static void showAsPDF(JComponent owner, String title, String markdown) {
        String md = markdown == null ? "" : markdown;
        showAsPDF(owner, title, () -> md);
    }

    /**
     * As {@link #showAsPDF(JComponent, String, String)}, but the markdown is produced by
     * {@code markdown} on the same background worker as the conversion — for documents that
     * have to read the store first (the whole-chat PDF pulls capture images out of it).
     */
    public static void showAsPDF(JComponent owner, String title, Callable<String> markdown) {
        showPDF(owner, title, () -> toPDF(markdown.call()));
    }

    /**
     * Shows a PDF document, built by {@code document} on a background worker, in the viewer
     * dialog (2026-12-14): the Send by email form previews what it attaches with it.
     */
    public static void showPDF(JComponent owner, String title, Callable<byte[]> document) {
        BackgroundTask.run(owner, owner, document::call, pdf -> {
            Window parent = SwingUtilities.getWindowAncestor(owner);
            JDialog dialog = new JDialog(parent, title, Dialog.ModalityType.MODELESS);
            dialog.setIconImages(IconUtil.windowIcons(IconUtil.PDFIcon::new, Color.WHITE, NVColor.BOOTSTRAP_RED.getValue()));
            PDFViewerPanel viewer = new PDFViewerPanel(true);
            dialog.setContentPane(viewer);
            dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            dialog.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosing(java.awt.event.WindowEvent e) {
                    if (viewer.confirmDiscard()) dialog.dispose();
                }

                @Override
                public void windowClosed(java.awt.event.WindowEvent e) {
                    viewer.close();
                }
            });
            dialog.setSize(900, 940);
            dialog.setLocationRelativeTo(parent);
            dialog.setVisible(true);
            viewer.setPDF(pdf);
        });
    }

    private static void copyResponse(JEditorPane pane) {
        boolean selected = pane.getSelectionStart() != pane.getSelectionEnd();
        if (!selected) pane.selectAll();
        pane.copy();
        if (!selected) pane.select(0, 0);
    }

    /**
     * {@code 120 ms · 57 in / 203 out tokens}; a missing or zero part is left out, all missing → null.
     */
    static String detailLine(Integer latency, Integer inTokens, Integer outTokens) {
        return detailLine(null, latency, inTokens, outTokens);
    }

    /** {@code who · latency · tokens}: the reply's provider · model leads when given. */
    static String detailLine(String who, Integer latency, Integer inTokens, Integer outTokens) {
        StringBuilder sb = new StringBuilder();
        if (who != null && !who.isBlank()) sb.append(who.trim());
        if (latency != null && latency > 0) {
            if (!sb.isEmpty()) sb.append(" · ");
            sb.append(latency).append(" ms");
        }
        boolean in = inTokens != null && inTokens > 0;
        boolean out = outTokens != null && outTokens > 0;
        if (in || out) {
            if (!sb.isEmpty()) sb.append(" · ");
            if (in) sb.append(inTokens).append(" in");
            if (in && out) sb.append(" / ");
            if (out) sb.append(outTokens).append(" out");
            sb.append(" tokens");
        }
        return sb.isEmpty() ? null : sb.toString();
    }


    private static class Bubble extends JPanel {
        Bubble(Color bg) {
            setOpaque(false);
            setBackground(bg);
            setLayout(new BorderLayout());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
