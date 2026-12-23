package io.xlogistx.nosneak.app.ui.scan;

import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.gui.BadgeLabel;
import io.xlogistx.gui.GUIUtil;
import io.xlogistx.gui.IconUtil;
import io.xlogistx.gui.KeyValuePanel;
import io.xlogistx.gui.Tables;
import io.xlogistx.gui.UITokens;
import io.xlogistx.gui.WrapLabel;
import net.miginfocom.swing.MigLayout;

import io.xlogistx.gui.ComponentRef;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A scan result as tables (board 2 of the redesign canvas, 2026-10-24): a header with the
 * scan's name, command, duration and the four counts, then <b>Hosts</b> (a table with a detail
 * pane for the selected host: its ports, the TLS posture of its worst-graded endpoint, and the
 * engine's verdict), <b>Services</b> (every open port flat) and <b>Raw JSON</b> (the report as the
 * engine rendered it, which is what Copy and Send carry). One instance shows a fresh run on the
 * scanner page, another a stored report opened from history.
 */
public class ScanResultView extends JPanel {

    /** One ref per tab: the tab's content is the component, the constant the source. */
    private final Map<NSAppUtil.ScanResultTab, ComponentRef<NSAppUtil.ScanResultTab>> tabRefs = new EnumMap<>(NSAppUtil.ScanResultTab.class);

    private void tab(JTabbedPane tabs, NSAppUtil.ScanResultTab t, JComponent content) {
        ComponentRef<NSAppUtil.ScanResultTab> ref = new ComponentRef<>(content, t);
        tabRefs.put(t, ref);
        tabs.addTab(ref.getDisplayName(), null, content, ref.getDescription());
    }

    /** The tab's ref: its content as the component, its title and tooltip the constant's. */
    public ComponentRef<NSAppUtil.ScanResultTab> tab(NSAppUtil.ScanResultTab t) {
        return tabRefs.get(t);
    }

    private static final String EMPTY = "empty";
    private static final String CONTENT = "content";

    private final CardLayout cards = new CardLayout();
    // every component is named, worded and described by NSAppUtil.ScanResult / HostDetail (the maintainer's rule, 2026-11-01)
    private final JLabel title = GUIUtil.applyProp(new JLabel(), NSAppUtil.ScanResult.TITLE);
    /**
     * The command, the time and the duration in a read-only field of a fixed width (the
     * maintainer, 2026-12-06: "put the command in a read-only text box … it will not wrap. It
     * will have fixed size, and the user could click on it and move the cursor forward"): a
     * long command scrolls inside it and can be selected and copied.
     */
    private final JTextField meta = GUIUtil.applyProp(new JTextField(META_COLUMNS), NSAppUtil.ScanResult.META);
    /** The width of the command field, in characters. */
    static final int META_COLUMNS = 40;
    private final BadgeLabel state = GUIUtil.applyProp(new BadgeLabel("", BadgeLabel.Tone.NEUTRAL), NSAppUtil.ScanResult.STATE);
    private final JLabel counts = GUIUtil.applyProp(new JLabel(), NSAppUtil.ScanResult.COUNTS);
    private final JButton copy = GUIUtil.applyProp(new JButton(new IconUtil.CopyIcon(16)), NSAppUtil.ScanResult.COPY);
    private final JButton send = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/chat.svg", 16, UITokens.text())), NSAppUtil.ScanResult.SEND);
    /** Shown only once {@link #onRerun} gives it something to do (a stored report). */
    private final JButton rerun = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/refresh.svg", 16, UITokens.text())), NSAppUtil.ScanResult.RERUN);
    /**
     * The hosts selected in the Hosts table as the next scan's targets (2026-12-18): Replace
     * targets and Add to targets, shown once {@link #onUseTargets} gives them something to do.
     */
    private final JButton targetsReplace = GUIUtil.applyProp(new JButton(), NSAppUtil.ScanResult.TARGETS_REPLACE);
    private final JButton targetsAdd = GUIUtil.applyProp(new JButton(), NSAppUtil.ScanResult.TARGETS_ADD);
    private final JPanel targetButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
    private final HostsModel hostsModel = new HostsModel();
    private final ServicesModel servicesModel = new ServicesModel();
    private final JTable hosts = GUIUtil.applyProp(Tables.style(new JTable(hostsModel)), NSAppUtil.ScanResult.HOSTS_TABLE);
    private final JTable services = GUIUtil.applyProp(Tables.style(new JTable(servicesModel)), NSAppUtil.ScanResult.SERVICES_TABLE);
    private final JTextArea raw = GUIUtil.applyProp(new JTextArea(), NSAppUtil.ScanResult.RAW_TEXT);
    private final JPanel detail = GUIUtil.applyProp(new JPanel(new MigLayout("insets 16 20 20 20, wrap 1, gapy 14, fillx, hidemode 3", "[grow,fill]")), NSAppUtil.HostDetail.PANE);
    private final JLabel emptyLabel = GUIUtil.applyProp(new JLabel(), NSAppUtil.ScanResult.EMPTY);

    private String json;
    private String name;
    private ReportView.Report report;

    /**
     * @param onCopy receives the raw JSON when Copy is pressed
     * @param onSend receives (json, name) when Send to assistant is pressed
     */
    public ScanResultView(Consumer<String> onCopy, BiConsumer<String, String> onSend) {
        super(null);
        GUIUtil.applyProp(this, NSAppUtil.ScanResult.VIEW);
        setLayout(cards);
        setBackground(UITokens.surface());
        setBorder(BorderFactory.createLineBorder(UITokens.border()));

        emptyLabel.setForeground(UITokens.muted());
        emptyLabel.setHorizontalAlignment(SwingConstants.CENTER);
        add(emptyLabel, EMPTY);

        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);

        // header
        // everything from the left, each piece at its own width (2026-12-06, "all the buttons
        // after it, you make them left aligned"): nothing shrinks, and in a window too narrow
        // for the line the last pieces take a second line
        JPanel head = new JPanel(new io.xlogistx.gui.WrapLayout(FlowLayout.LEFT, 12, 4));
        head.setBorder(BorderFactory.createEmptyBorder(10, 8, 4, 8));
        head.setOpaque(false);
        // a wrapping panel knows its height only once it has its width: lay out again then
        head.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                head.revalidate();
            }
        });
        meta.setEditable(false);
        title.setFont(UITokens.font(Font.BOLD, 3f));
        meta.setFont(UITokens.mono(-1f));
        meta.setForeground(UITokens.muted());
        counts.setFont(UITokens.font(Font.PLAIN, -0.5f));
        head.add(title);
        head.add(meta);
        head.add(state);
        head.add(counts);
        copy.addActionListener(_ -> {
            if (json != null) onCopy.accept(json);
        });
        send.addActionListener(_ -> {
            if (json != null) onSend.accept(json, name);
        });
        rerun.setVisible(false);
        head.add(rerun);
        head.add(copy);
        head.add(send);
        content.add(head, BorderLayout.NORTH);

        // tabs
        JTabbedPane tabs = GUIUtil.applyProp(new JTabbedPane(), NSAppUtil.ScanResult.TABS);
        tabs.putClientProperty("JTabbedPane.tabAreaInsets", new Insets(0, 12, 0, 12));
        tabs.putClientProperty("JTabbedPane.showContentSeparator", true);
        // Replace targets / Add to targets sit on the tabs' line, at its end: they act on the Hosts
        // table under it and take no height from the result (a second head line pushed the table down)
        targetsReplace.setEnabled(false);
        targetsAdd.setEnabled(false);
        targetsReplace.addActionListener(_ -> useTargets(true));
        targetsAdd.addActionListener(_ -> useTargets(false));
        for (JButton b : new JButton[]{targetsReplace, targetsAdd}) {
            b.putClientProperty("JButton.buttonType", "toolBarButton");
            targetButtons.add(b);
        }
        targetButtons.setOpaque(false);
        targetButtons.setVisible(false);
        tabs.putClientProperty("JTabbedPane.trailingComponent", targetButtons);

        // several hosts can be selected (Ctrl-click, Shift-click); the detail pane shows the last one clicked
        hosts.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        hosts.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            showHost(selectedHost());
            boolean any = hosts.getSelectedRowCount() > 0;
            targetsReplace.setEnabled(any);
            targetsAdd.setEnabled(any);
        });
        hosts.getColumnModel().getColumn(HostsModel.COL_POSTURE).setCellRenderer(new PostureRenderer());
        hosts.getColumnModel().getColumn(HostsModel.COL_MAC).setCellRenderer(new MonoRenderer(true));
        hosts.getColumnModel().getColumn(HostsModel.COL_VENDOR).setCellRenderer(new MonoRenderer(false));
        Tables.width(hosts, 0, 170);
        Tables.width(hosts, HostsModel.COL_MAC, 150);
        Tables.width(hosts, HostsModel.COL_VENDOR, 150);
        // the split pane shares the width out by preferred size; an address and a MAC must stay
        // readable whole, the rest is in the detail pane
        hosts.getColumnModel().getColumn(0).setMinWidth(105);
        hosts.getColumnModel().getColumn(HostsModel.COL_MAC).setMinWidth(135);
        hosts.getColumnModel().getColumn(HostsModel.COL_VENDOR).setMinWidth(100);
        Tables.width(hosts, HostsModel.COL_STATUS, 60);
        Tables.width(hosts, HostsModel.COL_OPEN, 50);
        Tables.width(hosts, HostsModel.COL_SERVICES, 180);
        Tables.width(hosts, HostsModel.COL_TLS, 160);
        Tables.width(hosts, HostsModel.COL_POSTURE, 140);
        JScrollPane hostsScroll = new JScrollPane(hosts);
        hostsScroll.setBorder(BorderFactory.createEmptyBorder());
        detail.setBackground(UITokens.surfaceAlt());
        JScrollPane detailScroll = new JScrollPane(detail, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        detailScroll.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, UITokens.border()));
        detailScroll.getVerticalScrollBar().setUnitIncrement(16);
        // a split pane's minimum is the sum of its halves'; without this the hosts table and the
        // detail pane push the whole card past the window's edge
        hostsScroll.setMinimumSize(new Dimension(0, 0));
        detailScroll.setMinimumSize(new Dimension(0, 0));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, hostsScroll, detailScroll);
        split.setResizeWeight(0.62);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setDividerSize(6);
        split.setMinimumSize(new Dimension(0, 0));
        tab(tabs, NSAppUtil.ScanResultTab.HOSTS, split);

        Tables.width(services, 0, 160);
        Tables.width(services, 1, 90);
        Tables.width(services, 2, 140);
        Tables.width(services, 3, 300);
        Tables.width(services, 4, 200);
        // a double-click on an SSH row opens a session on that host and port (2026-11-30)
        services.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = services.rowAtPoint(e.getPoint());
                if (e.getClickCount() != 2 || row < 0) return;
                ServicesModel.Row r = servicesModel.at(services.convertRowIndexToModel(row));
                openSsh(r.host(), r.port());
            }
        });
        JScrollPane servicesScroll = new JScrollPane(services);
        servicesScroll.setBorder(BorderFactory.createEmptyBorder());
        tab(tabs, NSAppUtil.ScanResultTab.SERVICES, servicesScroll);

        raw.setEditable(false);
        raw.setFont(UITokens.mono(-1f));
        raw.setMargin(new Insets(12, 16, 12, 16));
        JScrollPane rawScroll = new JScrollPane(raw);
        rawScroll.setBorder(BorderFactory.createEmptyBorder());
        rawScroll.setMinimumSize(new Dimension(0, 0));
        servicesScroll.setMinimumSize(new Dimension(0, 0));
        tab(tabs, NSAppUtil.ScanResultTab.RAW, rawScroll);
        tabs.setMinimumSize(new Dimension(0, 0));

        content.add(tabs, BorderLayout.CENTER);
        add(content, CONTENT);
        cards.show(this, EMPTY);
    }

    // ---- API ----

    /**
     * Shows a report.
     *
     * @param name    the scan's name (the history row label, the attachment label)
     * @param json    the raw report, exactly as rendered; what Copy and Send carry
     * @param stopped when not null, the scan was stopped and this is why; nothing was saved
     * @param saved   whether the report is in the store (a fresh run is marked once its save lands)
     */
    public void setReport(String name, String json, String stopped, boolean saved) {
        this.name = name;
        this.json = json;
        ReportView.Report parsed = null;
        try {
            parsed = ReportView.parse(json);
        } catch (IllegalArgumentException ignore) {
            // the raw tab still shows it
        }
        this.report = parsed;
        if (onReport != null) onReport.accept(parsed);
        title.setText(name != null && !name.isBlank() ? name : NSAppUtil.ScanResult.TITLE_DEFAULT.getDisplayName());
        if (parsed != null) {
            String when = parsed.startTime() != null ? parsed.startTime().replace('T', ' ').replaceAll("(\\.\\d+)?Z$", "") : "";
            meta.setText((parsed.command() != null ? parsed.command() : "") + (when.isEmpty() ? "" : "  ·  " + when) + "  ·  " + parsed.durationLabel());
            // shown from its beginning; the whole text is the tooltip
            meta.setCaretPosition(0);
            meta.setToolTipText(meta.getText());
            counts.setText(NSAppUtil.text(NSAppUtil.ScanText.RESULT_COUNTS, parsed.upHosts().size(), parsed.openPortCount(),
                    parsed.tlsEndpointCount(), parsed.pqcReadyCount()));
        } else {
            meta.setText("");
            counts.setText("");
        }
        if (stopped != null) {
            state.setText(NSAppUtil.ScanResult.STATE_STOPPED.getDisplayName());
            state.setTone(BadgeLabel.Tone.WARN);
            state.setToolTipText(stopped);
        } else {
            markSaved(saved);
        }
        send.setEnabled(stopped == null);
        hostsModel.setHosts(parsed != null ? parsed.hosts() : List.of());
        servicesModel.setHosts(parsed != null ? parsed.hosts() : List.of());
        raw.setText(json != null ? json : "");
        raw.setCaretPosition(0);
        if (hostsModel.getRowCount() > 0) hosts.setRowSelectionInterval(0, 0);
        else showHost(null);
        cards.show(this, CONTENT);
    }

    /** Flips the state badge once the report's save has landed (or not). */
    public void markSaved(boolean saved) {
        state.setText((saved ? NSAppUtil.ScanResult.STATE_SAVED : NSAppUtil.ScanResult.STATE_NOT_SAVED).getDisplayName());
        state.setTone(saved ? BadgeLabel.Tone.OK : BadgeLabel.Tone.NEUTRAL);
        state.setToolTipText(null);
    }

    /** Back to the empty state; nothing of the previous report remains. */
    public void clear() {
        json = null;
        name = null;
        report = null;
        if (onReport != null) onReport.accept(null);
        hostsModel.setHosts(List.of());
        servicesModel.setHosts(List.of());
        raw.setText("");
        showHost(null);
        cards.show(this, EMPTY);
    }

    private Consumer<ReportView.Report> onReport;

    /**
     * Told the parsed report each time one is shown, and null when the view is cleared or the
     * text is not a report (2026-11-10: the Scan form's <i>Discovered hosts only</i> box follows
     * the hosts of the result on the page).
     */
    public void onReportChange(Consumer<ReportView.Report> listener) {
        this.onReport = listener;
    }

    public boolean hasReport() {
        return json != null;
    }

    /**
     * Gives the header a <b>Scan again</b> button that runs {@code action} (2026-10-25, asked for
     * by the maintainer while viewing a stored report: the saved command, probes and name go back
     * into the New scan form so the same scan can be run again). Null removes the button.
     */
    public void onRerun(Runnable action) {
        for (java.awt.event.ActionListener l : rerun.getActionListeners()) rerun.removeActionListener(l);
        rerun.setVisible(action != null);
        if (action != null) rerun.addActionListener(_ -> action.run());
    }

    public String getJson() {
        return json;
    }

    // ---- detail pane ----

    private BiConsumer<List<String>, Boolean> onUseTargets;

    /**
     * Gives the tabs' line <b>Replace targets</b> and <b>Add to targets</b> (2026-12-18): {@code action}
     * receives the addresses of the hosts selected in the Hosts table, in the table's order, and
     * true for replace, false for add. Null takes the buttons away.
     */
    public void onUseTargets(BiConsumer<List<String>, Boolean> action) {
        this.onUseTargets = action;
        targetButtons.setVisible(action != null);
    }

    /** The addresses of the hosts selected in the Hosts table, in the table's order. */
    List<String> selectedAddresses() {
        List<String> out = new java.util.ArrayList<>();
        for (int row : hosts.getSelectedRows()) out.add(hostsModel.at(hosts.convertRowIndexToModel(row)).address());
        return out;
    }

    private void useTargets(boolean replace) {
        List<String> picked = selectedAddresses();
        if (onUseTargets != null && !picked.isEmpty()) onUseTargets.accept(picked, replace);
    }

    /** The host the detail pane shows: the last one clicked while it is selected, else the first selected. */
    private ReportView.Host selectedHost() {
        int lead = hosts.getSelectionModel().getLeadSelectionIndex();
        int row = lead >= 0 && lead < hosts.getRowCount() && hosts.isRowSelected(lead) ? lead : hosts.getSelectedRow();
        if (row < 0) return null;
        return hostsModel.at(hosts.convertRowIndexToModel(row));
    }

    private void showHost(ReportView.Host h) {
        detail.removeAll();
        if (h != null) {
            JLabel addr = GUIUtil.applyProp(new JLabel(h.address()), NSAppUtil.HostDetail.ADDRESS);
            addr.setFont(UITokens.mono(3f));
            addr.setFont(addr.getFont().deriveFont(Font.BOLD));
            // Open SSH follows the address, only on a host the scan found an SSH port on (2026-11-30)
            List<ReportView.Port> sshPorts = h.sshPorts();
            if (onOpenSsh != null && !sshPorts.isEmpty()) {
                JPanel head = GUIUtil.applyProp(new JPanel(new MigLayout("insets 0, gapx 12", "[][]push")), NSAppUtil.HostDetail.HEAD);
                head.setOpaque(false);
                head.add(addr);
                JButton ssh = GUIUtil.applyProp(new JButton(), NSAppUtil.HostDetail.SSH_OPEN);
                ssh.addActionListener(_ -> {
                    if (sshPorts.size() == 1) openSsh(h, sshPorts.get(0));
                    else sshMenu(h, sshPorts).show(ssh, 0, ssh.getHeight());
                });
                head.add(ssh);
                detail.add(head);
            } else {
                detail.add(addr);
            }
            String sub = (h.hostname() != null ? h.hostname() + " · " : "") + NSAppUtil.text(NSAppUtil.ScanText.HOST_OPEN_PORTS, h.openPorts().size())
                    + (h.latencyMs() >= 0 ? NSAppUtil.text(NSAppUtil.ScanText.HOST_LATENCY, h.latencyMs()) : "");
            JLabel subLabel = GUIUtil.applyProp(new JLabel(sub), NSAppUtil.HostDetail.SUBTITLE);
            subLabel.setForeground(UITokens.muted());
            detail.add(subLabel, "gaptop -8");

            // network adapter (2026-10-26): the MAC when discovery learnt one, its vendor when the
            // engine named it (put skips a null vendor)
            if (h.mac() != null) {
                detail.add(section(NSAppUtil.HostDetail.ADAPTER));
                KeyValuePanel adapter = new KeyValuePanel(110);
                adapter.putMono(NSAppUtil.HostDetail.ADAPTER_MAC.getDisplayName(), h.mac());
                adapter.put(NSAppUtil.HostDetail.ADAPTER_VENDOR.getDisplayName(), h.macVendor());
                detail.add(adapter, "growx");
            }

            // ports
            detail.add(section(NSAppUtil.HostDetail.PORTS));
            PortsModel pm = new PortsModel(h.openPorts());
            JTable ports = GUIUtil.applyProp(Tables.style(new JTable(pm)), NSAppUtil.HostDetail.PORTS_TABLE);
            ports.setRowHeight(28);
            ports.setAutoCreateRowSorter(false);
            Tables.width(ports, 0, 80);
            Tables.width(ports, 1, 100);
            Tables.width(ports, 2, 200);
            ports.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    int row = ports.rowAtPoint(e.getPoint());
                    if (e.getClickCount() == 2 && row >= 0) openSsh(h, pm.at(ports.convertRowIndexToModel(row)));
                }
            });
            JPanel portsBox = new JPanel(new BorderLayout());
            portsBox.setOpaque(false);
            portsBox.add(ports.getTableHeader(), BorderLayout.NORTH);
            portsBox.add(ports, BorderLayout.CENTER);
            detail.add(portsBox, "growx");

            // identifications (2026-10-31, --probe-match all): a port several probes identified
            // lists each of them; under match-first the table's detail column already says it
            KeyValuePanel ids = null;
            for (ReportView.Port p : h.openPorts()) {
                if (p.identifications().size() < 2) continue;
                if (ids == null) {
                    detail.add(section(NSAppUtil.HostDetail.IDENTIFICATIONS));
                    ids = new KeyValuePanel(110);
                }
                boolean first = true;
                for (String id : p.identifications()) {
                    ids.putMono(first ? p.portLabel() : "", id);
                    first = false;
                }
            }
            if (ids != null) detail.add(ids, "growx");

            // TLS posture
            ReportView.Port tls = h.worstTlsPort();
            if (tls != null) {
                JLabel tlsHead = section(NSAppUtil.HostDetail.TLS);
                tlsHead.setText(NSAppUtil.HostDetail.TLS.getDisplayName() + " · " + tls.portLabel());
                detail.add(tlsHead);
                KeyValuePanel kv = new KeyValuePanel(110);
                kv.putMono(NSAppUtil.HostDetail.TLS_PROTOCOL.getDisplayName(), tls.tlsVersion() != null ? tls.tlsVersion() : tls.tls());
                kv.putMono(NSAppUtil.HostDetail.TLS_KEY_EXCHANGE.getDisplayName(), tls.kexGroup() != null ? tls.kexGroup() : tls.kexAlgorithm());
                kv.putMono(NSAppUtil.HostDetail.TLS_CIPHER.getDisplayName(), tls.cipherSuite());
                kv.put(NSAppUtil.HostDetail.TLS_CERTIFICATE.getDisplayName(), cert(tls));
                kv.put(NSAppUtil.HostDetail.TLS_CHAIN.getDisplayName(), chain(tls));
                if (!tls.supportedGroups().isEmpty()) kv.putMono(NSAppUtil.HostDetail.TLS_GROUPS.getDisplayName(), String.join(", ", tls.supportedGroups()));
                if (!tls.supportedProtocols().isEmpty()) kv.putMono(NSAppUtil.HostDetail.TLS_VERSIONS.getDisplayName(), String.join(", ", tls.supportedProtocols()));
                detail.add(kv, "growx");

                ReportView.Posture posture = h.posture();
                JPanel verdict = GUIUtil.applyProp(new JPanel(new MigLayout("insets 10 12 10 12, gapx 10", "[]0[grow,fill]")), NSAppUtil.HostDetail.VERDICT);
                verdict.setBackground(UITokens.surface());
                verdict.add(GUIUtil.applyProp(new BadgeLabel(posture.label(), tone(posture.tone())), NSAppUtil.HostDetail.VERDICT_BADGE), "aligny top");
                WrapLabel text = GUIUtil.applyProp(new WrapLabel(verdict(tls)), NSAppUtil.HostDetail.VERDICT_TEXT);
                text.setFont(UITokens.font(Font.PLAIN, -0.5f));
                verdict.add(text, "growx, wmin 0");
                detail.add(verdict, "growx");
            } else {
                JLabel none = GUIUtil.applyProp(new JLabel(), NSAppUtil.HostDetail.TLS_NONE);
                none.setForeground(UITokens.muted());
                detail.add(none);
            }
        }
        detail.revalidate();
        detail.repaint();
    }

    // ---- SSH ----

    private BiConsumer<String, Integer> onOpenSsh;

    /**
     * Gives the view something to open an SSH session with (2026-11-30): {@code launcher}
     * receives the host's address and the port. With one, a host the scan found an SSH port on
     * ({@link ReportView.Port#isSsh}) gets an <b>Open SSH</b> button after its address — a menu
     * of the ports when it has several — and a double-click on an SSH row of the detail pane's
     * Ports table or of the Services tab opens that port. Nothing is offered on a host without
     * one. Null takes the button away.
     */
    public void onOpenSsh(BiConsumer<String, Integer> launcher) {
        this.onOpenSsh = launcher;
        showHost(selectedHost());
    }

    /** Hands the launcher the host and the port, when the port is an SSH one; anything else is ignored. */
    void openSsh(ReportView.Host h, ReportView.Port p) {
        if (onOpenSsh == null || h == null || p == null || !p.isSsh()) return;
        onOpenSsh.accept(h.address(), p.port());
    }

    /** One item per SSH port of the host, {@code 22/tcp}, each opening that port. */
    JPopupMenu sshMenu(ReportView.Host h, List<ReportView.Port> sshPorts) {
        JPopupMenu menu = GUIUtil.applyProp(new JPopupMenu(), NSAppUtil.HostDetail.SSH_MENU);
        for (ReportView.Port p : sshPorts) {
            JMenuItem item = new JMenuItem(p.portLabel());
            item.addActionListener(_ -> openSsh(h, p));
            menu.add(item);
        }
        return menu;
    }

    private static String cert(ReportView.Port p) {
        StringBuilder sb = new StringBuilder();
        if (p.certSubject() != null) sb.append(p.certSubject());
        if (p.certIssuer() != null) sb.append(sb.isEmpty() ? "" : " · ").append(NSAppUtil.text(NSAppUtil.ScanText.CERT_ISSUED_BY, p.certIssuer()));
        if (p.certNotAfter() != null) sb.append(sb.isEmpty() ? "" : " · ").append(NSAppUtil.text(NSAppUtil.ScanText.CERT_EXPIRES, p.certNotAfter().replaceAll("T.*$", "")));
        if (p.certValidity() != null) sb.append(sb.isEmpty() ? "" : " · ").append(p.certValidity().toLowerCase());
        return sb.toString();
    }

    private static String chain(ReportView.Port p) {
        StringBuilder sb = new StringBuilder();
        if (p.certChainTrust() != null) sb.append(p.certChainTrust().replace('_', ' ').toLowerCase());
        if (p.chainMessage() != null) sb.append(sb.isEmpty() ? "" : " · ").append(p.chainMessage());
        return sb.toString();
    }

    /** The engine's verdict in words: PQC status, trust, then its advisories. */
    static String verdict(ReportView.Port p) {
        StringBuilder sb = new StringBuilder();
        String pqc = p.pqc() != null ? p.pqc().toUpperCase() : "";
        if (pqc.startsWith("PQC")) sb.append(NSAppUtil.ScanText.VERDICT_PQC.getDisplayName());
        else if (pqc.equals("CLASSICAL")) sb.append(NSAppUtil.ScanText.VERDICT_CLASSICAL.getDisplayName());
        else if (pqc.equals("NOT_READY")) sb.append(NSAppUtil.ScanText.VERDICT_NOT_READY.getDisplayName());
        if (p.trust() != null && !"TRUSTED".equals(p.trust()) && !"UNKNOWN".equals(p.trust())) {
            sb.append(sb.isEmpty() ? "" : " ").append(NSAppUtil.text(NSAppUtil.ScanText.VERDICT_CERT, p.trust().replace('_', ' ').toLowerCase()));
        }
        for (String a : p.advisories()) sb.append(sb.isEmpty() ? "" : " ").append(a).append(a.endsWith(".") ? "" : ".");
        return sb.isEmpty() ? NSAppUtil.ScanText.VERDICT_NONE.getDisplayName() : sb.toString();
    }

    private static JLabel section(NSAppUtil.HostDetail ref) {
        JLabel l = GUIUtil.applyProp(new JLabel(), ref);
        l.setFont(UITokens.font(Font.BOLD, -1f));
        return l;
    }

    static BadgeLabel.Tone tone(ReportView.Tone t) {
        return switch (t) {
            case OK -> BadgeLabel.Tone.OK;
            case WARN -> BadgeLabel.Tone.WARN;
            case DANGER -> BadgeLabel.Tone.DANGER;
            case NEUTRAL -> BadgeLabel.Tone.NEUTRAL;
        };
    }

    // ---- models ----

    private static final class HostsModel extends AbstractTableModel {
        /**
         * MAC (2026-10-27, "show the mac and macVendor if they are not null") and Vendor
         * (2026-10-25) sit next to the host they describe, blank when the report has none; the
         * PQC verdict stays last.
         */
        private static final NSAppUtil.ScanResultHostColumn[] COLS = NSAppUtil.ScanResultHostColumn.values();
        static final int COL_MAC = NSAppUtil.ScanResultHostColumn.MAC.ordinal();
        static final int COL_VENDOR = NSAppUtil.ScanResultHostColumn.VENDOR.ordinal();
        static final int COL_STATUS = NSAppUtil.ScanResultHostColumn.STATUS.ordinal();
        static final int COL_OPEN = NSAppUtil.ScanResultHostColumn.OPEN.ordinal();
        static final int COL_SERVICES = NSAppUtil.ScanResultHostColumn.SERVICES.ordinal();
        static final int COL_TLS = NSAppUtil.ScanResultHostColumn.TLS.ordinal();
        static final int COL_POSTURE = NSAppUtil.ScanResultHostColumn.POSTURE.ordinal();
        private List<ReportView.Host> rows = List.of();

        void setHosts(List<ReportView.Host> hosts) {
            rows = hosts;
            fireTableDataChanged();
        }

        ReportView.Host at(int row) {
            return rows.get(row);
        }

        public int getRowCount() {
            return rows.size();
        }

        public int getColumnCount() {
            return COLS.length;
        }

        public String getColumnName(int c) {
            return COLS[c].getDisplayName();
        }

        public Object getValueAt(int r, int c) {
            ReportView.Host h = rows.get(r);
            return switch (COLS[c]) {
                case HOST -> h.hostname() != null ? h.address() + "  " + h.hostname() : h.address();
                case MAC -> h.mac() != null ? h.mac() : "";
                case VENDOR -> h.macVendor() != null ? h.macVendor() : "";
                case STATUS -> (h.up() ? NSAppUtil.ScanText.HOST_UP : NSAppUtil.ScanText.HOST_DOWN).getDisplayName();
                case OPEN -> h.openPorts().size();
                case SERVICES -> h.serviceList();
                case TLS -> {
                    ReportView.Port t = h.worstTlsPort();
                    yield t != null ? t.tlsSummary() : "";
                }
                case POSTURE -> h.posture();
            };
        }

        public Class<?> getColumnClass(int c) {
            return c == COL_OPEN ? Integer.class : c == COL_POSTURE ? ReportView.Posture.class : String.class;
        }
    }

    private static final class ServicesModel extends AbstractTableModel {
        private static final NSAppUtil.ScanResultServiceColumn[] COLS = NSAppUtil.ScanResultServiceColumn.values();
        private record Row(ReportView.Host host, ReportView.Port port) {
        }

        private List<Row> rows = List.of();

        void setHosts(List<ReportView.Host> hosts) {
            List<Row> out = new java.util.ArrayList<>();
            for (ReportView.Host h : hosts) for (ReportView.Port p : h.openPorts()) out.add(new Row(h, p));
            rows = out;
            fireTableDataChanged();
        }

        Row at(int row) {
            return rows.get(row);
        }

        public int getRowCount() {
            return rows.size();
        }

        public int getColumnCount() {
            return COLS.length;
        }

        public String getColumnName(int c) {
            return COLS[c].getDisplayName();
        }

        public Object getValueAt(int r, int c) {
            Row row = rows.get(r);
            return switch (c) {
                case 0 -> row.host.address();
                case 1 -> row.port.portLabel();
                case 2 -> row.port.service() != null ? row.port.service() : "";
                case 3 -> row.port.detail();
                default -> row.port.tlsSummary();
            };
        }
    }

    private static final class PortsModel extends AbstractTableModel {
        private static final NSAppUtil.HostDetail[] COLS = {NSAppUtil.HostDetail.PORT_COL_PORT, NSAppUtil.HostDetail.PORT_COL_SERVICE, NSAppUtil.HostDetail.PORT_COL_VERSION};
        private final List<ReportView.Port> rows;

        PortsModel(List<ReportView.Port> rows) {
            this.rows = rows;
        }

        ReportView.Port at(int row) {
            return rows.get(row);
        }

        public int getRowCount() {
            return rows.size();
        }

        public int getColumnCount() {
            return COLS.length;
        }

        public String getColumnName(int c) {
            return COLS[c].getDisplayName();
        }

        public Object getValueAt(int r, int c) {
            ReportView.Port p = rows.get(r);
            return switch (c) {
                case 0 -> p.portLabel();
                case 1 -> p.service() != null ? p.service() : "";
                default -> p.detail();
            };
        }
    }

    /** The posture column: the label in its tone's colour, bold. */
    /**
     * The MAC column in the mono face, like the detail pane's, and the Vendor column in the plain
     * one; both carry the full value as a tooltip, since the split pane truncates them at narrow
     * window widths.
     */
    private static final class MonoRenderer extends DefaultTableCellRenderer {
        private final boolean mono;

        MonoRenderer(boolean mono) {
            this.mono = mono;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (mono) setFont(UITokens.mono(-1f));
            setToolTipText(value != null && !value.toString().isEmpty() ? value.toString() : null);
            return this;
        }
    }

    private static final class PostureRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (value instanceof ReportView.Posture p) {
                setText(p.label());
                setFont(UITokens.font(Font.BOLD, -0.5f));
                if (!isSelected) {
                    setForeground(switch (p.tone()) {
                        case OK -> UITokens.ok();
                        case WARN -> UITokens.warn();
                        case DANGER -> UITokens.danger();
                        case NEUTRAL -> UITokens.neutral();
                    });
                }
            }
            return this;
        }
    }
}
