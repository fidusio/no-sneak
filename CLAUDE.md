# no-sneak

> **Picking this project up?** `PENDING-ISSUES.md` at the repo root is the open-work index: its
> *Open now (2026-10-27)* section is the whole open list, and everything under *History* is the
> dated record (kept because sources cite its finding numbers). Since 2026-10-21 the app's store
> follows the datastore's deployment model: a first run is `H2PSetup command=create` (vault with the operator as
> super-admin, encrypted H2 file, the no-sneak app, `shiro.ini`), every run opens the vault and
> attaches the Shiro manager to the INI realm, and sign-up grants the app's `app_user` role so the
> app login gate lets the subject in (`no-sneak-app/NoSneakStore`). It lists the decisions taken
> on the maintainer's behalf and what is still open (old installations are refused). The **Mongo
> path is deprecated** (2026-10-25): the store is the encrypted H2 file, PostgreSQL is the next
> datastore target. The Swing UI was redesigned on 2026-10-24/25 — `no-sneak-app/UI-REDESIGN-PLAN.md`
> and the *Status check (2026-10-24)* section of `PENDING-ISSUES.md` carry it; committed on
> 2026-10-25. **After it, uncommitted (2026-10-25/26, same section, dated blocks):** MAC vendor
> names in scan reports (the Wireshark manuf file kept in the store as a `DataContent`, loaded into
> `NSNetUtil.MAC_VENDORS` after login, *Account → Settings → Sync* to refresh it), Delete all and
> multi-select on the scan history, **no probe ticked = no probing**, a Network adapter block
> (MAC, vendor) in the host detail pane, and (2026-10-26) a **Probe library** that shows every
> bundled and stored probe read-only, explains how to add one, shows `PROBE-DEFINITION.md` in
> the app and asks the assistant for a probe (*Save as probe* on the reply); probes carry an
> optional one-line `description`. Same day: the two unbundled probe files were deleted as
> redundant and `postgres-tls` was fixed with a new `tls-upgrade` action (SSLRequest, then TLS
> in place, then the version over it). **2026-10-27** (same section, dated block): Chat and Chat
> History merged into one Chat page, a MAC column on the Hosts tab, Help and About rewritten, a
> status bar that shows the MAC vendor list's state, the Profile, API Keys and Settings pages
> re-laid out, and gui-audio's **`ComponentRef`** under every enum-driven control (sidebar, View
> menu, segmented controls, assistant pages, navigator routes, tabs, list rows, chips) with
> descriptions on the UI enums as tooltips. **Later that day** the app's five *Hardening* items
> closed: one signed-in guard in `Session`, identifier rules left to the manager, chat delete
> cascade, a blank provider removes the entry, a copied API key wiped from the clipboard after 60 s.
> Same evening: a **Provider combo** on the conversation page switches the assistant inside a
> chat, and every reply says which provider · model answered it (`AIResponse.provider`); later,
> a **copy icon on every past prompt** puts its text back in the composer to send it again, and
> an **X icon** inside the input box empties the prompt. **2026-10-28:** the Model box and the
> model filter are one gui-audio **`FilterComboBox`** (type to narrow the drop-down), so a filter
> can no longer hide the new provider's models after a provider switch. **2026-10-29:** step-1
> tooltips and the NOT RECOVERABLE warning under the vault password on the unlock screen, and a
> **Hide window** box beside Capture (N) on the Capture page (ticked by default; clear, the
> application stays on screen while an area is drawn or shot, so it can capture itself).
> **2026-10-31:** an **Assistant block on the Settings page** with the **reply timeout** (seconds a
> provider may take to answer one request, 10 to 600, default 40, kept per installation in
> `AppPrefs`). The usual 40 s is right for a responsive endpoint; the setting is there to
> stretch it for a congested one, which zoxweb's shared http client gave no way to do.
> `AssistantContext` holds the value and **one shared
> `OkHttpClient`** built from it, rebuilt when the setting changes and pushed to every
> registered provider's endpoints (`applyHttpClient`); a provider built later gets it when it is
> registered, and a timed-out send names the setting in its error. **Same day, the scanner:**
> with no ports typed and probes ticked, the scan covers **the ticked probes' declared ports**
> (ssh + https-pqc = 22, 2222, 443, 8443; `NMapScanner.resolvePorts`, the Ports placeholder says
> which) instead of 1-1024; typed ports still win; and **`--probe-match first|all`** (a *Match*
> segment on the form) picks the checker's sweep on an open port — first, the default, stops the
> other probes once one has identified it, all keeps every identification (`PortReport.probes`,
> the JSON's `probes` list, an *Identifications* block in the host detail). **2026-11-01:** the
> Scan page is titled *Scan* like its sidebar item, and a **New scan** button on that page clears
> the form, the chips and the result (`ScanPanel.newScan`); the history page's button is unchanged.
> **Same day, probe groups** (`PLAN-probe-groups.md`): a subject saves named sets of probes
> (`ProbeGroup` in core, a set of probe *names*, an `NVStringSet`), ticks one in the Add probe popup's
> **GROUPS** section or keeps the chips as one with *Save ticked as group…*, and manages them on
> a **Probe groups** page behind the library bar's *Probe groups manager* button (table, member badges,
> an editor with a checklist). A group never reaches the engine: ticking it ticks its probes,
> the report records the probes; a deleted member is reported as missing, not lost
> (`ProbeGroupModel`, `no-sneak-app/CLAUDE.md` → *ScanPanel* → *Probe groups*). **Same evening,
> UI descriptors:** every component the app builds now has a constant in `no-sneak-app`'s
> `NSAppUtil` (36 enums implementing zoxweb's `GetNameDescriptionDisplay`: the page list `Screen`,
> the tabs, filters and table columns that lived beside their panels, and one enum per panel) and
> is rendered through gui-audio's `GUIUtil.applyProp` — no literal label, tooltip, placeholder or
> dialog title is left in a panel (`no-sneak-app/CLAUDE.md` → *ScanPanel* → *Probe groups*, last
> paragraph); `ai-assistant` has its twin, `AIAssistantUtil` (20 enums, the assistant's `Page`
> among them), so the whole Swing surface follows the one rule. **2026-11-02, one probe
> source** (`PLAN-single-probe-source.md`): the 18 bundled probes are copied into a subject's
> own `ProbeType` rows once, at their first login (`Session.seedBundledProbes`; the marker
> `probes-seeded` on the subject's property bag, `origin=bundled` on each copy — no new entity,
> no new param). From then on every probe is theirs to tick, edit, delete and group: the Add
> probe popup and the library have one section, *Restore bundled probes* on the library bar
> re-adds the missing ones and never overwrites, a probe's name is unique among the subject's
> rows and a rename follows into the groups. The engine takes exactly the ticked definitions
> with its bundled catalog switched off (`NMapConfig.bundledCatalog`, set in code, never on the
> command line, so the CLI is unchanged). No upgrade path, by decision: a bundled probe fixed in
> a later version reaches a seeded subject only through Restore, and only if they deleted theirs.
> **Later that day** the maintainer renamed the entity `ProbeContent` → **`ProbeType`** (param
> `content` → `definition`, table `probe_type`, `setName` lower-cases and trims); the app refuses
> a definition whose name is not already in that form (`ProbeSelection.nameForm`). A store from
> before the rename keeps its old `probe_content` table unread: its subjects, already marked as
> seeded, see an empty library until *Restore bundled probes*. **Same day, Appearance**
> (`PLAN-appearance.md`): an **Appearance** block on the Settings page — the **theme** (FlatLaf
> Light or Dark, `NSAppUtil.Theme`; Dark is FlatLaf's macOS Dark palette — the grey FlatDark and
> Darcula were tried first and dropped the same evening, one dark look being wanted) and the **control text size** (gui-audio's
> `FontSizeWidget` over `UIFontSize`, 8 to 32 points, Reset to 13), both per installation in
> `AppPrefs`, installed before the unlock screen. A theme choice applies at once by rebuilding the
> pages on the same session (`AppFrame.applyTheme`; refused while a scan runs), since panels keep
> the token colours they read when built; the `xlogistx.*` tokens get their dark values from
> `themes/FlatDarkLaf.properties`, shared by both dark cores. gui-audio followed: `ListSection`'s
> border and `MermaidRenderer`'s palette read the tokens.
> **2026-11-03, the engine left this repo** (commit `80cded0`): `no-sneak-core` and `no-sneak-net`
> are deleted here and live in **io-xlogistx** as **`xlogistx-scan`** and **`xlogistx-net`**, with
> new base packages — `io.xlogistx.nosneak.*` → **`io.xlogistx.scan.*`** (`ProbeChecker`, `nmap`,
> `model`, `data`, …) and `io.xlogistx.nosneak.net.*` → **`io.xlogistx.net.*`**. This reactor is
> now `no-sneak-app`, `ai-assistant` and `ai-model`; `no-sneak-app` takes both engine modules as
> `io.xlogistx:*:${xlogistx.version}` jars (`xlogistx-scan` itself depends on `xlogistx-net`), so
> an engine change is built and installed from io-xlogistx first. The engine's docs moved with it
> (`xlogistx-scan/CLAUDE.md`, `README.md`, `PROBE-DEFINITION.md`; `xlogistx-net/CLAUDE.md`,
> `README.md`). The two non-engine classes core carried — **`DMTool`** (the subject admin CLI) and
> **`NSCoreUtil`** (its cached `DomainSecurityManager` over `XlogistxMongoDataStore`) — moved to
> `no-sneak-app`'s `io.xlogistx.nosneak.app.tools`, which is why the app now declares
> `org.zoxweb:xlogistx-datastore`. Dated references above to `no-sneak-core`, "core" or
> `io.xlogistx.nosneak.data` read as `xlogistx-scan` / `io.xlogistx.scan.data`.
> **Same day, uncommitted:** a **Text size** row on the unlock screen (top-right of the
> right pane; the maintainer: "at start sometimes it is too small") — the same `FontSizeWidget`
> + Reset as Settings → Appearance, applied at once and remembered, so a subject fixes the size
> before signing in (`UnlockPanel.buildTextSizeRow`, `UnlockPage.TEXT_SIZE*`).
> **2026-11-04, uncommitted:** the **Password row and the change-password form moved from the
> API Keys page to the Profile page** (the maintainer: "in the api key panel there the password
> panel it should be under profile"): a Password block between Name and Identifiers, its Edit
> opening the form as a card of the profile stack; API Keys holds only the keys
> (`ProfilePage.PASSWORD`, `PasswordEditor`; `ApiKeysPage.PASSWORD_SECTION` deleted). **Same
> day**, the **API Keys page became a table page** like Probe groups and Scan history ("it is
> still like the old look, make it standard like the rest of the application"): search and
> count over a keys table (Label · Provider · Base URL · Scope · Description,
> `NSAppUtil.ApiKeyColumn`), a how-to or the selected key's facts with Edit / Delete on the
> right, the editor behind Edit (`no-sneak-app/CLAUDE.md` → *SubjectPanel* → *Credentials*).
> **2026-11-06, uncommitted (gui-audio):** the **Reset link beside Font size** on the Settings page
> and the unlock screen read *Re…* ("fix the Font size in setting"): FlatLaf's one-point MigLayout
> `visualPadding` on every button cut the toolbar-type link's text; `UITokens.link` now pins it to
> zero (`UITokensLinkTest`; `PENDING-ISSUES.md` → the 2026-11-06 block). **Later that day** the
> two rows (Settings, unlock) became one gui-audio part: `FontSizeWidget.withLabel().withReset()`
> carries the caption and the Reset link itself (`getLabel()` / `getResetButton()` take the app's
> constants); the PDF viewer's bare toolbar widget is unchanged. **Same evening, uncommitted:** a
> **Local networks** link beside the Scan form's Targets label ("add cidr block as helper in scan
> panel from `NetUtil.allV4CIDRBlocks()`"): a menu of this machine's IPv4 CIDR blocks, read off
> the EDT from zoxweb-core's new `NetUtil.allV4CIDRBlocks()` (install zoxweb-core from source
> first: the method is uncommitted there), a pick appending one to the targets, a **Refresh**
> item last for a network that came up since
> (`ScanFormPanel.networksMenu`, `no-sneak-app/CLAUDE.md` → *ScanPanel* → the form bullet).
> **Late that evening, uncommitted:** "+ New Sc.." — button text ending in dots on every page
> ("you cannot put dots, you have to be explicit to the user"): `Component.focusWidth` went from
> 1 to 0 in `themes/FlatLaf.properties`, because FlatLaf hands it to MigLayout as the button's
> visual padding and MigLayout clamps it at a row's edge, one point off every row-ending button
> (`ButtonTextNotClippedTest`; `PENDING-ISSUES.md` → the 2026-11-06 late block).
> **2026-11-10, uncommitted — Discovered hosts only:** a box on the Scan form and one beside
> *Scan again* on the history bar ("a check box for rerunning the scan on the discovered host …
> you always check if the host is alive before you probe, that is mandatory"). Ticked, the
> targets become the hosts the earlier report found up and **host discovery stays on**, so only
> those hosts are checked and only the ones that still answer are scanned and probed; `-Pn` and
> `-sn` are dropped from the rerun. App-only, no engine change (`ProbeSelection.rerunCommand`,
> `ReportView.Report.discoveredTargets`, `ScanFormPanel.setDiscoveredHosts`;
> `no-sneak-app/CLAUDE.md` → *ScanPanel* → the form bullet and *History*).
> **Same day, uncommitted:** the Scan form is **two cards** ("group target, Local networks, port
> and Name in a panel by itself and add clear target"): Targets (with the *Local networks* and
> the new *Clear* links), Ports and Name in the first, the options, timing, probes and command
> in the second (`ScanForm.TARGET_CARD` / `SETUP_CARD` / `TARGETS_CLEAR`,
> `ScanFormPanel.clearTargets`). **Then the Targets field became a text area** ("change target
> text field to text area … create it under xlogistx-gui-audio … call it TextAreaWidget"):
> gui-audio's new **`TextAreaWidget`** (three wrapping rows that scroll, Enter runs the scan,
> Shift+Enter breaks the line) over the card's full width, a count beside the links
> (*60 targets*). Install gui-audio from io-xlogistx first. **Last that day**, the card's head
> is one line ("next to Targets put Name (optional) [name], Ports [ports], Local networks,
> Clear"): Targets · count · Name · Ports · Local networks · Clear, the area under it; Name
> and Ports are a fixed 20 characters wide (15 at first). The **Command field is a `TextAreaWidget`** as
> well ("make command textarea as well"): two wrapping rows, Enter runs the scan; it is 80
> characters wide and the Targets area is as wide as the head line above it (one size group).
> An **unnamed scan** of more than three targets is named *first and N more*
> (`ScanPanel.defaultName`): the name is the result's title, and a rerun on 23 discovered
> hosts printed every address there ("why you are printing … all the ip"). A scan's name is
> **at most 30 characters** ("limit the scan name to 30 characters"): the Name field stops
> there (gui-audio's new `GUIUtil.limitLength`; install gui-audio first) and the made-up name
> is cut to fit (`ScanFormPanel.NAME_MAX`). **Run reads everything again** ("whenever I hit
> scan button read all the parameters and run the scan accordingly"): `ScanPanel.prepareRun`
> takes the command and every field as they stand, refuses a command that does not parse,
> lets the chips alone decide the probes, and the worker resolves the ticks against the
> store again; *Scan again* clears the result left on the Scan page
> (`ScanRunReadsTheFormTest`). The stale scan the maintainer reported was **not reproduced**.
> **2026-11-11, uncommitted:** Help, Run scan and Stop sit beside the **Command label**, on the
> line above the command area ("next to command move info, run scan and stop"), and the
> **Match** segment is a line of the options block ("Match section put under options").
> **Copy** follows Stop on that line and the page's **New scan** button sits on the left,
> beside the title ("move copy next to stop, and NewScan to the left"). The **Targets and
> Command areas have no fixed width** any more: both fill their card and follow the window
> ("the 2 text area remove length limitation and make their resize natural"). **Discovered
> hosts only is validated at every Run** ("when I check the box and click scan it should
> always be validated"): ticked, Run puts the discovered hosts in Targets with discovery on,
> whatever was typed since, and the tick survives a new result (the targets follow it).
> **The rule for that rerun** (the maintainer: "when the discovered host is checked and
> probes are selected you only scan the selected ones and the associated ports, unless the
> ports are set specifically"): only the ticked probes, on their declared ports, unless Ports
> is typed. One path broke it: the history bar's rerun of a scan that saved no probes (a
> host discovery) wiped the ticks, so the run was 1-1024 on every host with no probing; the
> ticks on the Scan page now stay (`ScanPanel.loadRerun`, `ScanRunReadsTheFormTest`).
> A temporary run log (`SCAN RUN` / `SCAN DONE`) found the slow scans: `https-scan` takes
> 48 s on one of the maintainer's hosts (a Pi Zero W), known and left alone; the log was
> removed the same day ("remove the logs printout").
> **2026-11-12, uncommitted:** on the Probe library page *Write with the assistant* and *New
> probe* sit on the left, on the title's line, and never shrink below their text; the same
> on the **Probe groups** page (the *Probe library* link, *New group*) and the **Scan
> history** page (*New scan*) (`ProbeLibraryHeadTest` covers the three). The **Scan history
> action bar** no longer runs past the page ("fix the scan history bar so the last button
> fits"): while the actions fit they stay on the search's line, at the right; when they do
> not, they take the line under it and wrap (gui-audio's `WrapLayout`). **Then the Chat,
> Capture, Skills and Providers pages** ("do the same for the chat, capture, skills and
> providers"): the change is in gui-audio's **`PagePanel`**, the frame those pages share, so
> every page built on it has its actions after the title now, API Keys and the pages'
> forms included (`PageHeadActionsTest`). Install gui-audio from io-xlogistx first. The
> **Scan page** was brought in line last ("the scan is done, double check it"): its *New
> scan* followed the title block, so it sat after the subtitle; it is on the title's line now.
> **Same day** ("fix the help button in dark theme and the scan form width, also in the new
> group and edit group the save and cancel button sometimes it shrinks"): the Scan form's
> Help icon is tinted with the theme's text colour (it painted nothing on Dark); the five
> option flags **wrap** instead of widening the form past a 1000-point page; in the probe
> group editor the checklist gives way first and Save / Cancel keep their size, and its
> Back and Cancel icons follow the theme too.
> **Same day, the unlock screen** ("when you open the vault step catch datastore open issues
> as when it fail the login window gets crooked"): a store that does not open is reported
> as a **wrapped reason under the store form** (`UnlockPanel.storeFailure`), a plain
> sentence for the common data store failures; before, the driver's long message went into
> a one-line label and stretched the form. Every `Throwable` of the opener is caught, and a
> failure while the application is built on the opened store closes the store and leaves
> step 1 usable (`UnlockPanelStoreFailureTest`). **Icons on the dark theme** ("fix the choose
> button icon and all other icons in dark theme"): fixed once, in gui-audio's
> `IconUtil.SVGIcon` — an icon built without a colour is painted in the theme's text colour
> under a dark look and feel (every bundled svg is one mid-grey stroke); the light theme is
> pixel-identical. Install gui-audio first. **The four Save buttons are accent-coloured**
> ("make the save buttons purple like the other primary buttons"): the probe group editor,
> the probe editor, the provider form and the skill editor used a Save icon that painted
> its button dark green. **Access Control left the View menu** ("under view there is access
> control remove it from menu but keep the code"): the item and its separator are commented
> out in `MenuBarFactory`; the page, its `Screen`, its route and the sidebar's Admin item
> for a super-admin are unchanged. **The window's header** ("on the main window on the top
> move user and sign out to the left and make sign out does not shrink"): gui-audio's
> `HeaderBar` is brand · subject · actions · status chip, all from the left; Sign out keeps
> its width and the chip (the store path) is what gives way. Install gui-audio first.
> **2026-11-14, uncommitted:** the Scan history actions, View to Delete all, are
> **left-aligned** ("push all the controls buttons from view to delete all left aligned"):
> on the search's line they follow the count instead of sitting at the right end. The
> **Probe library bar** the same ("do the same for the probe library bar"): *Restore bundled
> probes*, *Probe groups manager* and *Probe definition* follow the count. In the **detail
> pane** of a selected probe and of a selected group, Edit and Delete follow the name
> ("move edit and delete next to the name"); they were at the pane's right end. **The Chat
> page** ("do the same to chat window left align"): Open, Edit and Delete follow the count on
> the list's bar, and in an open conversation *Send history* and *Auto-copy code* follow the
> Model box. **Skills and Providers** the same ("do the same for skills and providers"): Edit
> and Delete / Remove follow the count, and the key picker's *Use* follows its count. **The
> Capture page** too ("do the same for the capture page"): in the Areas and the Captures
> column the buttons follow the count instead of sitting at the column's right end.
> **The Profile page** ("the profile look and feel is not consistent"): its content is white
> like every other page's card (it sat on a grey slab; Settings too), the Password,
> Identifiers and Addresses sections lost their boxes and read like the Name block, *Add
> identifier* / *Add address* follow the section title, and the Save icons on the purple
> buttons are white (gui-audio's `ListSection`; install gui-audio first). **The Settings
> page** ("do the same for the settings page"): the rules between its blocks are as wide as
> the text column, like Profile's (they ran the card's full width), and the Font size row
> lines up with the Theme row (it started two points in). **The API Keys page** ("do the
> same for the api keys page"): in the detail pane of a selected key, Edit and Delete follow
> the key's label; they were at the pane's right end.
> **2026-11-18, uncommitted — the unlock screen** ("in the login window left align the
> buttons"): Open (step 1) and Sign in (step 2) start at the form's left edge, the
> sign-in / register link following Sign in; they were at the right end (`UnlockPanel`).
> The **Font size row** at the top of that screen is left-aligned too (it was top-right).
> The **Sign in / Register button has one fixed size** ("make the sign in and register button
> fixed size, it's still getting shrunk"): as wide as the wider label needs, under both labels
> and in a narrow window; the link beside it gives way (`UnlockPanelSignButtonTest`). The
> **Open / Create button** the same ("do the same for the open button").
> **2026-11-25, uncommitted — the ticked probes are a read-only area** ("when I select too
> many probes … it's taking a lot of space in the GUI … replace it with a small read-only
> text area … there is no option to do unselect all"): the strip of chips on the Scan form
> is gui-audio's `TextAreaWidget`, two rows that scroll, listing the ticked names, with *Add
> probe* and a count (*18 probes*) above it; a probe is unticked in the popup, which has an
> **Unselect all** item under *All* (`ScanPanel.probeArea` / `untickAllProbes`,
> `ScanPage.PROBES_AREA`, `ProbeMenu.NONE`, `ScanProbeAreaTest`). Where the notes above say
> "chips", read "ticks".
> **2026-11-26 — OS detection explored, not implemented:** `PLAN-os-detection.md` records the
> options, what the engine already has (TTL in `xlogistx-net`, the capture open for the whole
> scan), the passive SYN-ACK fingerprint idea and its cost at scan time, and the open
> questions. No decision taken; nmap's active `-O` stays rejected.
> **2026-11-27, uncommitted — dictation in the chat** ("add like a voice to speech inside the AI
> chat … initially this is only for Windows"; then "inside the setting the user has to point to
> the model. The model could be URL or a file"): a **microphone icon** in the chat's input box —
> click, speak, click again, and the text lands in the prompt at the caret; nothing is sent by
> itself. The engine is io-xlogistx's **`xlogistx-s2t`** (whisper.cpp through FFM, offline; a new
> dependency of `ai-assistant`), so the audio never leaves the machine. The icon shows only where
> the module has a native library (Windows x86-64 today; asked of `NativePlatforms`, not of
> `os.name`), and so does the Settings row. **Settings → Assistant → Speech model** takes a file path (used in place) or a URL
> (downloaded once into the folder `speech-models` inside the store's directory since 2026-11-28, "they should be downloaded where the user selects to put his no-sneak database"; `~/.xlogistx/s2t/models` on the first day, whose files are moved over at the next start), kept in `AppPrefs`. `SpeechInput` in
> `ai-assistant` holds the model and the one session; `AppContext.speech()` keeps it across a
> theme switch and the frame closes it on exit (`ai-assistant/CLAUDE.md` → the dictation bullet;
> `no-sneak-app/CLAUDE.md` → *SubjectPanel* → the Assistant block). gui-audio gained `mic.svg`:
> install gui-audio and `xlogistx-s2t` from io-xlogistx first. **Send while listening** ("if I
> click send and it is recording, you stop recording, you transcribe, and you do the send
> automatically"): Send or Enter stops the microphone, waits for the text and sends, in one
> step (`ChatPanel.sendAfterDictation`, `ChatPanelSendWhileDictatingTest`). A **Language** combo
> under the model field: English (default) or Auto. The **Speech model** itself is a list
> since that day: the four whisper.cpp models (`ggml-base.en`, `tiny`, `base`, `small`) with a
> **Download** button that fetches the picked one into the models folder (OkHttp, streamed), any
> other file found there, and **Choose file** for a model elsewhere. On a machine whose HTTPS is
> inspected by an antivirus the download is refused (Java does not trust its root) and says so. **The app's default font is a composite of
> Roboto** since then (`FontUtils.getCompositeFont` in `NoSneakMain.installLookAndFeel`; "if the
> text is in Arabic, you should be able to display it inside the prompt area"): Roboto has no
> Arabic glyphs and a plain `new Font("Roboto")` drew none, so Arabic text in the prompt or a
> bubble was not shown; the composite takes missing glyphs from the system's fonts.
> **Same day, uncommitted — a history marker in the chat** ("sometimes there's a lot of stuff in
> the past that I'm not interested in … add a marker from where the history could be sent";
> then "add like a clear history regardless"): with *Send history* ticked, the conversation goes
> from the marker on instead of from the beginning. A **flag icon** on every prompt but the first
> sets it there, a rule in the transcript (*History is sent from here*, with an X) shows it,
> **Start history here** puts it after the last message, and **Clear history** takes off the
> marker and the tick in one click. No message is deleted and the stored chat is unchanged; the
> marker is the entry `history-start` on the chat's property bag, so no entity changed
> (`HistoryMarker` in `ai-assistant`; `ai-assistant/CLAUDE.md` → the history marker bullet).
> gui-audio gained `flag.svg`.
> **2026-11-28/29, uncommitted — the speech model download runs on zoxweb-core's `OkHTTPCall`**
> ("use a progress monitor class from zoxweb core", then "OkHTTPCall can take an external output
> stream … and a progress monitor. I want you to use this inside the speech download"):
> `SpeechInput.Progress` is deleted, and `SpeechInput.download` is an `HTTPMessageConfigInterface`
> with the `.part` file as its output stream and the caller's `ProgressMonitor` attached, sent
> with `OkHTTPCall.send`. Since 2026-11-30 the monitor is `ProgressMonitor<Long>.update(current, max)`: it hears the
> running sum of bytes and the size (-1 when unknown), the observers sum nothing (the earlier
> deltas rule is gone). Install zoxweb-core 2.4.1 from source first: the stream, the monitor,
> the generic `ProgressMonitor` and `OkHTTPCall` sending running sums are uncommitted there; see `ai-assistant/CLAUDE.md` → the
> dictation bullet.
> **2026-11-30, uncommitted — Open SSH on a scanned host** ("if one of the scans has an SSH
> port open, I want to be able to run it using JSSH"): a host the scan found an SSH port on has
> an **Open SSH** button in its detail pane (and a double-click on an SSH row); it opens
> **JSSH**, the maintainer's SSH client (`sshclient` project, `io.xlogistx:jssh`, a new
> dependency of `no-sneak-app`; install it from that project first), with its Connect dialog
> filled with the host and the port the scan detected. The subject signs in there by hand:
> NoSneak hands over no credential and starts no connection by itself. Hosts without SSH are
> offered nothing; JSSH is closed on sign out and on exit (`no-sneak-app/CLAUDE.md` →
> *ScanPanel* → *Open SSH*). **Tools → SSH** in the menu bar (a new Tools menu between View and
> Help) opens JSSH with no host chosen, for a connection on the fly.
> **2026-12-02, uncommitted — JSSH through its controller:** the app's four JSSH calls
> (`ScanPanel`, `MenuBarFactory`, `NoSneakMain` twice) go through `JSSHMain.controller()`
> (jssh 1.3.9), with the same behaviour as before. Step 1 of the SSH control plan; scripts and
> SSH logins are not built (`no-sneak-app/CLAUDE.md` → *ScanPanel* → *Open SSH*).
> **Same day, uncommitted — the Scripts page** ("copy the script from the file system into the
> no sneak DB, so we can select 1 or 2 or 3 scripts to inject into the SSH session"): a new
> **SSH** section in the sidebar with **Scripts**. A script is a subject-owned `DataContent`
> row marked `canonical_id = ssh-script` (no new entity), written in an editor or imported from
> files. The subject selects one or several, picks an open JSSH session and presses **Run**
> (typed into its terminal) or **Install** (written as files on its server), after one
> confirmation that names the scripts and the session. The scope section above gained the *SSH
> delivery* rules for it. Step 2 of the SSH control plan (`no-sneak-app/CLAUDE.md` →
> *ScriptsPanel*).
> **Same day, uncommitted — the SSH Logins page** (step 3 of the plan): the subject's remote
> logins, zoxweb-core's new **`SubjectCredential`** rows (a login name with a password or a key
> pair; the secret a sealed `byte[]`). A key pair is generated in the app (Ed25519, RSA, EC) or
> an existing private key file is imported; **Connect** opens a JSSH session to a typed host
> with the selected login; **Publish key** adds a key's public line to the `authorized_keys` of
> the account an open session is signed in to. **A login is tied to no host** (the maintainer:
> "I pick a subject and I pick a host. The login succeeds or fails … we should not tie remote
> host to a subject"): nothing records a pairing and nothing is retried. *Open SSH* on a scanned
> host now offers the subject's logins beside the Connect dialog. Needs zoxweb-core 2.4.1,
> h2p-datastore 1.0.0, jssh 1.3.9 and io-xlogistx's `xlogistx-opsec` (the SSH key methods of `OPSecUtil`) installed from source (`no-sneak-app/CLAUDE.md` →
> *SshLoginsPanel*).
> **Same day, uncommitted — the SSH Hosts page** (the maintainer: "have a list of hosts to
> connect to, like the host port … so we can build one or save ones and then we use them"): a
> third item in the SSH section. A saved host is zoxweb-core's existing **`IPAddress`** row (the
> label, the host, the port; no new entity), kept per subject. The subject selects one host,
> picks one of their logins in the **Login** box (or *Type the login in the SSH client*) and
> presses **Connect**. **A host is tied to no login**, as a login is tied to no host, and the
> page never goes over the list by itself (`no-sneak-app/CLAUDE.md` → *SshHostsPanel*).
> **2026-12-04, uncommitted — host groups** (the maintainer: "we did similar grouping inside the
> probes. It's the same concept"): a group is a name over saved SSH hosts, and a host can be in
> several (a `DataContent` row marked `ssh-host-group`, one host label per line: no entity
> changed). On the SSH Hosts page the Group box filters the table, *New group* / *Edit group*
> open a name and a checklist of the hosts, and **Connect group** signs in to every host of the
> picked group with the picked login, after one confirmation that names each host; the *SSH
> delivery* rules above were reworded for it (`no-sneak-app/CLAUDE.md` → *SshHostsPanel*).
> **2026-12-04, uncommitted — every displayed text is an `NSAppUtil` constant** (the maintainer: "all the GUI text and the stuff you need to display into the nsapputil"): the status lines, questions, refusals and counts of the three SSH pages moved out of the panels and the `ui.ssh` models into `ScriptsText`, `SshLoginsText` and `SshHostsText`; a text with values is a `String.format` template filled by `NSAppUtil.text(constant, values…)`. **The older pages followed the same day** ("yes, move the older pages too"): `UnlockText`, `AccountText` (Profile, API Keys, Settings), `ScanText` (Scan, history, probe library, probe groups), `ShellText` (window, menu, About), `SessionText` (the reasons `Session` refuses with) and `StoreText` (why a store is not created or opened). What stays a literal: console lines (`System.err`), argument checks meant for a developer, and data keys. New code follows this.
> **2026-12-04, uncommitted — a script from the chat** (the maintainer: "I can ask the AI
> assistant, I need a script for XYZ … move it to the script page as a new script"): every
> assistant reply has a **Save as script** button; it opens the Scripts page's editor on the
> reply's code as a new script. Nothing is stored until the subject names it and presses Save,
> and sending it is the Scripts page's own confirmed Run / Install; a **Write with the
> assistant** button on the Scripts page types the request into the open chat
> (`no-sneak-app/CLAUDE.md` → *ScriptsPanel*). **Same day, "select", never "tick"** (the
> maintainer: "replace tick with select everywhere"): every displayed text and the Help say
> select / unselect; new text follows this. Older notes in these files still say "tick".
> **2026-12-04, uncommitted, in io-xlogistx — a UDP probe runs on its declared port even when
> the port stayed silent** (the maintainer: "the scanner did not detect the OpenVPN protocol.
> Can you find out why?"): the UDP scan sends an empty datagram, OpenVPN ignores it, the port
> read `open|filtered` and the probe stage skipped it. Now a selected UDP probe that declares
> the port is run there (`io-xlogistx/xlogistx-scan/CLAUDE.md` → *UDP scan*). Install
> `xlogistx-scan` from io-xlogistx first. A server with `tls-auth` / `tls-crypt` still answers
> nobody, by design: the maintainer's own gateway is one (its profile has `tls-auth`; one plain
> reset sent to it on 2026-12-04 got no reply), so that probe cannot identify it. **Same day,
> the UDP scan sends one zero byte** where it sent an empty datagram: the empty one never left
> a connected Java datagram socket, so every UDP port but 53 and 123 read `open|filtered`, a
> closed one included.
> **2026-12-04, uncommitted — Statistics** (the maintainer: "added SSH statistics on SSH
> client. I want to do the same thing under no sneak"): **Help → Statistics** opens a
> read-only window in the house look, read every second (or every 3, 5 or 10, since
> 2026-12-05): memory, processor, threads and
> background tasks (zoxweb-core's `AppStatistics` through JSSH's `controller.statistics()`),
> the open SSH connections, and four figures of the app's own (the scan in flight, the store's
> size on disk, the time signed in, the speech model). A **Statistics** button on the status
> bar shows it or brings it back to the front; the window has no owner, so a click on the
> application puts it behind. Needs jssh 1.3.10 and zoxweb-core's
> uncommitted `AppStatistics` (`no-sneak-app/CLAUDE.md` → *StatisticsPanel*). **2026-12-05:**
> the panel moved to gui-audio as a generic `io.xlogistx.gui.StatisticsPanel` for other
> applications to reuse. It reads the `VMInfo` and draws the generic part by itself (memory,
> processor, the Application and Background tasks lists); an application adds its own to the
> snapshot's properties (a `NamedValue<String>` = a big figure, a labelled nested map = a
> list, an `NVGenericMapList` = the table). NoSneak adds its two figures, its list and the
> sessions table (`StatisticsModel.add`); JSSH's own window uses the same panel. The window has
> a *Refresh every* box (1, 3, 5 or 10 seconds); NoSneak remembers the pick in `AppPrefs`. Install gui-audio from io-xlogistx first.
> **2026-12-05, uncommitted — Settings → Memory** (the maintainer: "add a section to do memory
> clear, like when you invoke the garbage collector … you do it manually"): a **Free memory**
> button on the Settings page runs zoxweb-core's `RuntimeUtil.invokeGC()` off the event thread
> and says how much was in use before and after (`no-sneak-app/CLAUDE.md` → *SubjectPanel* →
> the Memory block).
> **2026-12-05, uncommitted — every Model box is searchable** (the maintainer, on the Edit chat
> form: "the model is not searchable … it should be standardized"): the Edit chat and New chat
> forms and the provider form's Default model use the same type-to-narrow box as the
> conversation, built in one place (`PanelSupport.modelBox`; `ai-assistant/CLAUDE.md`).
> **2026-12-05, uncommitted — Save as probe takes every probe of a reply** (the maintainer: "it
> returned two probes, one for TCP and one for UDP … it only added UDP"): every fenced JSON
> object of an assistant reply (or of a JSON array) is checked, then all are saved together;
> blocks that are not probes are skipped; two probes with one name are refused
> (`no-sneak-app/CLAUDE.md` → *ScanPanel* → *Write with the assistant*). §13 of
> `PROBE-DEFINITION.md` says the same: install `xlogistx-scan` from io-xlogistx first.
> **2026-12-04, uncommitted — Install in folder** (the maintainer: "pop up like a file window
> where the user could use the GUI to select where to install the script"): a button after
> Install on the Scripts page opens JSSH's remote folder window on the first picked session;
> the selected scripts are installed in the picked folder under their own file names, after the
> usual confirmation, that one time. Needs **jssh 1.3.10** (the controller's new
> `chooseDirectory`, uncommitted in `sshclient`; install it from there first)
> (`no-sneak-app/CLAUDE.md` → *ScriptsPanel*).
> **2026-12-04, uncommitted — a script goes to several sessions at once:** the Scripts page's
> session box is a list; several picked sessions get the selected scripts at the same time, after
> one confirmation that names every session (`no-sneak-app/CLAUDE.md` → *ScriptsPanel*). **2026-12-03:**
> zoxweb-core's `SubjectCredential` became a `CredentialInfo` with a mandatory `credential_status`;
> `Session.saveSubjectCredential` sets `ACTIVE`.
> **2026-12-02, uncommitted — Mongo is gone** (the maintainer: "Mongo is no longer supported or a
> candidate. We're only using H2DB and maybe Postgres in the future"; then, on converting the
> tool to the vault instead: "just delete it no need"): `DMTool`, `NSCoreUtil` and `DMToolTest`
> are deleted from `no-sneak-app` (the `tools` package is gone), and so is the
> `org.zoxweb:xlogistx-datastore` dependency, in the app's pom and in the parent's dependency
> management. There is no command-line subject admin tool now; the app's own screens do those
> jobs. Earlier notes that say Mongo is "deprecated" or "on standby" read as removed.
> **2026-12-06, uncommitted — which thread runs what** (the maintainer, after an audit of every
> store call site: "Whoever is controlling or making the call should use a thread. The task
> util is mainly for like service processing … We should not change it"): store reads and
> writes started from the GUI stay on Swing worker threads (gui-audio's `BackgroundTask` is a
> `SwingWorker`); TaskUtil's executor and scheduler run the scan (through the `NIOSocket`) and
> the assistant's provider calls. One fix came out of the audit: the four session listeners
> that touched components from the login worker now run on the event thread
> (`AppContext.onEventThread`; `no-sneak-app/CLAUDE.md` → *Session* → *Listeners and threads*).
> **Same day, uncommitted — the result's head and File → Exit:** the command in a scan result's
> head is a read-only field of a fixed width (it scrolls, it no longer shrinks to dots) and the
> badge, the counts and the buttons follow it from the left (the maintainer: "put the command in
> a read-only text box … all the buttons after it, you make them left aligned"); the **File**
> menu has **Exit** under Sign out, the same as closing the window (`no-sneak-app/CLAUDE.md` →
> *ScanPanel* → *The result's head*, and *MenuBarFactory*). **The Scan form is compact** (the
> maintainer: "use the real estate in a better way so we can have more for the result"): one
> card instead of two, one-line rows that wrap, the probes and the command side by side, and a
> **Hide parameters** link that folds the form to one line with Run scan and Stop. Every
> parameter is still there under its own name (`no-sneak-app/CLAUDE.md` → *ScanPanel* → *The
> compact form*; the drawing it was built from: https://claude.ai/artifact/HrvnCcxYxKRvP8jWpiE3Uq).
> **2026-12-07, uncommitted, in io-xlogistx — obsolete certificate warnings** (the maintainer:
> "I need to be able to detect if the server has obsolete certificates, so we can upgrade them";
> "expiring soon is 30 days"): the grade's advisories gained three: a certificate that expires
> within 30 days, one signed with SHA-1 or MD5, one with a small key (RSA under 2048 bits, EC
> under 224). The last two also lower the letter ("lower the grade for weak signature and small
> key like SSL Labs"): an obsolete signature or a key under 1024 bits (EC under 160) is **F**, a
> small key caps at **B**; expiring soon is a warning only. They show where the other advisories do, for
> any probe that records the certificate (`https-scan`, `https-pqc`, `tls-scan`, …). Obsolete
> protocol versions (SSLv3, TLS 1.0, 1.1) were already detected by `https-scan`. Install
> `xlogistx-scan` from io-xlogistx first (`io-xlogistx/xlogistx-scan/CLAUDE.md` → *Verdicts*).
> **Same day, the grade in the scan's JSON is fields** (the maintainer: "go ahead and implement
> it, use letter for the inner name"): a port's `grade` is an object — `letter`,
> `pqc-readiness`, `trust-verdict`, `trust-reason`, `advisories` as a list — where it was one
> line of text. `ReportView` reads both, so scans already in the history still open
> (`ReportViewTest`). The text and CSV outputs keep the one line.
> **2026-12-07, uncommitted — Free memory in the Statistics window** (the maintainer: "add a
> free memory button inside the statistic panel. So it has two ways to do it"): the button of
> *Settings → Memory* is also on the Statistics window's title line, with the same outcome
> line; the figures are read again as soon as it is done. The button is part of gui-audio's
> `StatisticsPanel` itself ("move it to gui-audio as permanent add-on"), so every application
> that shows the panel has it, JSSH's own window included once JSSH is rebuilt: install
> gui-audio from io-xlogistx first (`no-sneak-app/CLAUDE.md` → *StatisticsPanel*).
> **2026-12-07, uncommitted, in gui-audio — opening a chat no longer costs gigabytes** (the
> maintainer: "whenever I click on chat that's already existing, the memory of the application
> jumped … from 158 or 160 megabyte to 5 gigabyte", then the process ended with *insufficient
> memory*): a chat's attached scan report is drawn as one code block, and Java's HTML component
> allocates with the square of a code block's lines (300 KB about 4 GB, 1 MB about 33 GB,
> nearly all garbage). gui-audio's `MDViewerPanel` now draws a large code block as consecutive
> pieces of 100 lines; it looks the same and copies the same, and Save as probe, Copy and
> Auto-copy code read the stored reply, not the screen. Install gui-audio from io-xlogistx
> first (`ai-assistant/CLAUDE.md` → rough edges; `io-xlogistx/gui-audio/CLAUDE.md` →
> *MDViewerPanel*). A JVM crash file (`hs_err_pid*.log`) records the command line, passwords
> included: never commit one.
> **2026-12-07, uncommitted, in io-xlogistx — a bundled `rdp` probe, so 19 bundled probes**
> (the maintainer wrote it with the assistant, then: "add it to the bundled probes"): Remote
> Desktop on 3389, one connection request, the server's chosen security read, TLS in place when
> it chose TLS or CredSSP; no login. It records the TLS version and cipher only (no certificate
> facts for RDP yet). **A subject who signed in before gets it through *Restore bundled
> probes***; a new subject gets it at first login. Notes above that say "18 bundled" predate
> it. Install `xlogistx-scan` from io-xlogistx first (`io-xlogistx/xlogistx-scan/CLAUDE.md` →
> *The bundled `rdp` probe*). Not run against a live RDP server.
> **Same day, a bundled `telnet` probe, so 20** ("add the telnet probe to the bundled
> probes"): ports 23 and 2323; it sends nothing and recognises the server by its option
> negotiation or its login prompt; the open service is the finding (passwords travel
> unencrypted). The same Restore rule applies. Not run against a live Telnet server.
> **Same day, a bundled `ldaps` probe, so 21** ("add the ldaps probe to the bundled probes"):
> ports 636 and 3269 only; the full TLS assessment of `https-scan` (certificate, revocation,
> versions, ciphers, groups, grade), then one anonymous RootDSE search to confirm the service is
> LDAP; no bind, nothing read from the directory. Not run against a live directory server.
> With every probe selected and no port typed, a scan now also covers 23, 2323, 636, 3269 and
> 3389.
> **2026-12-14, uncommitted — a chat's PDF by email** (the maintainer: "add email client to
> send reports from the chat, so we can create a PDF … for the whole chat or for a specific
> section of the chat … store them inside the database with username and password, and the SMTP
> server as well"; then, on Google and Microsoft sign-in: "just make it simple with password").
> **Email**, a new page of the Account section, keeps the subject's mail servers: io-xlogistx's
> existing **`SMTPConfig`** rows (label, host, port, user, a password the store seals; no entity
> changed), with an editor and **Send test message**. On the Chat page, **Send by email** sends
> a PDF attached to a message: the whole chat (an envelope button on the line under the Model box; icon only, no text, since 2026-12-20: "no need for text"), the messages picked with the new **Select
> messages** mode (a box on every prompt, *PDF of selection* beside it), or one reply (an
> envelope icon under it). A form takes the server, From, To, Cc, the subject, a short text and
> the file name, *Preview PDF* shows the attachment, and **nothing is sent before one
> confirmation that names the server and every recipient**; one try, the server's answer as a
> plain sentence. The server is only the server (the maintainer: "SMTP config is just to
> configure the mail server"): the mail is io-xlogistx `common`'s **`SMTPMessage`**, which
> gained an **`attachments`** param (a list of zoxweb-core `DataContent`: name = the file name,
> data = its bytes; approved by the maintainer, "add the attachment to the SMTP message so it
> becomes more complete"), and **`SMTPSender`** now sends them as multipart, requires STARTTLS
> on any port but 465 (TLS from the start there) and sets timeouts. Install `xlogistx-common`
> and `xlogistx-gui-audio` (a new `mail.svg`) from io-xlogistx first. OAuth sign-in (Gmail,
> Microsoft 365) is out by decision; a service that gives an SMTP user and password (Mailgun)
> is what it is for. **Not done: a message sent to a real mail server**; the tests stop at the
> composed mail and a recording transport (`no-sneak-app/CLAUDE.md` → *MailPanel*;
> `ai-assistant/CLAUDE.md` → the Send by email bullet).
> **Same day, uncommitted — the sidebar scrolls** (the maintainer: "make the left-hand side
> scrollable … sometimes I'm running it on a laptop screen"): in a window too short for the
> page list on the left, the list scrolls; Help and the version line stay in view. **And it is
> resizable** ("make the sidebar resizable so I can drag it wider"): its right edge is dragged
> (160 to 520 pixels, a double click for the usual 232), the width kept per installation in
> `AppPrefs`. Both changes are gui-audio's `SideNavPanel`: install gui-audio from io-xlogistx first. Also that day, at
> the maintainer's request: zoxweb-core's `HTTPMediaType.APPLICATION_PDF` declares the
> extension `pdf` (it said `json`) and the `.pdf` special case left `SMTPSender`; install
> zoxweb-core, then `xlogistx-common`.
> **Same day, uncommitted — the store's pool ran out at sign-in** (the maintainer pasted
> `Connection is not available, request timed out after 30002ms (total=10, active=10)` and
> `execDDLQuiet failed: CREATE INDEX …` warnings 30 s apart): the first read of each table in a
> run holds its connection, takes the store's schema lock and borrows a second connection per
> step; ten such reads at once (the pages all load at sign-in) held all ten and waited on each
> other. The maintainer raised h2p-datastore's default `pool_max_size` to 20, and Email,
> Scripts, SSH Logins and SSH Hosts no longer read at sign-in: they read when opened, as they
> already did (`no-sneak-app/LOADING.md` → *Data reads*). Not reproduced in a test. The chat
> list is read on a worker since then (`ChatHistoryPanel.refreshHistory`; it ran on the event
> thread and froze the window while it waited).
> **2026-12-18, uncommitted — selected hosts as the next scan's targets** (the maintainer: "I
> want to be able to select like some hosts from that list … make those hosts available for the
> next scan", then "we should give option, add or replace"): several rows of a result's Hosts
> table can be selected (Ctrl-click, Shift-click), and **Replace targets** / **Add to targets**
> on the result's tab line put their addresses in the Scan form's Targets. It works the same on
> the Scan page's result and on a report opened from Scan history, which then goes to the Scan
> page. Probes, ports and options stand; *Discovered hosts only* and Skip ping are unselected,
> so each host is checked alive first; nothing runs until Run scan. App-only, no engine change
> (`no-sneak-app/CLAUDE.md` → *ScanPanel* → *Selected hosts as targets*). Not clicked in the
> running app.
> **Same day, uncommitted — sent mail history and remembered recipients** (the maintainer: "keep
> history of the sent emails so we can delete them later on … keep a history of the people we
> send email to, so … don't have to enter it every time"). The Email page has three tabs: *Mail
> servers* (as before), **Sent** and **Recipients**. A message sent from the chat is kept in the
> subject's encrypted store once the server accepted it: when, the server, From, To, Cc, the
> subject and the text, as an `SMTPMessage` row (the existing entity; nothing changed in it).
> **The attached PDF is not kept**, only its file name and size, and a failed or declined send
> and the test message are not recorded (the maintainer's picks). Sent messages are read beside
> the table and deleted one, several or all. Every address sent to is remembered in one
> `DataContent` row marked `mail-recipients` and offered while To or Cc is typed (gui-audio's
> new **`TokenSuggest`**; install gui-audio from io-xlogistx first); the two lists are apart:
> deleting a message forgets no address (`no-sneak-app/CLAUDE.md` → *MailPanel* → *Sent and
> Recipients*). Not done: the drop-down of addresses seen in the running app.
> **2026-12-20, uncommitted — a formatted message in Send by email** (the maintainer: "something
> more rich I can write as an email, not just plain", then "Word like editor, create the editor
> in gui-audio module", "do it automatically", "preview"). The Message box of the send form is
> gui-audio's new **`RichTextEditor`**: a toolbar (bold, italic, underline, two headings, bullet
> and numbered lists, link, text colour, clear) over text that looks as it will be read; no
> table and no picture. The mail's content is the HTML the editor writes out, and **no entity
> changed**: io-xlogistx's `SMTPSender` finds out by itself that a content is HTML and sends it
> in two forms together, the plain text it derives and the HTML, with the PDF attached as
> before. The confirmation shows the message as it will arrive, and so does the Sent tab.
> Install `xlogistx-common` and `xlogistx-gui-audio` from io-xlogistx first
> (`no-sneak-app/CLAUDE.md` → *MailPanel* → *A formatted message*). Not done: typed by hand in
> the running app, and a message read in a real mail program.
> **Same day, uncommitted, in gui-audio — New chat no longer cut off** (the maintainer: "the new
> chat … sometimes get chopped"): in an open chat with a long title, the buttons after the
> title (All chats, Edit, Chat as PDF, New chat) ran past the page's right edge and the last
> one, New chat, was cut. The title now gives way (cut with dots, whole in its tooltip) and
> the buttons keep their size. The change is gui-audio's `PagePanel`, so it holds for every
> page: install gui-audio from io-xlogistx first (`PagePanelLongTitleTest`). Not looked at in
> the running app. Also that day the whole-chat email button became an icon with no text.
> **Then the New scan buttons** ("do the same for the New scan button"): neither page's New
> scan was ever cut by the layout (every width and text size measured whole). What a test did
> reproduce: on a scaled screen (Windows at 125 % and up) the same text measures up to 6 points
> wider than at 100 %, and a button has no room to spare, so its text is cut with dots when it
> was measured at one scale and is drawn at another. Two changes, app-only: both New scan
> buttons are laid out 8 points wider than they ask (`ScanPanel.TEXT_ROOM`), and the window
> lays every page out again when it moves to a screen with another scale
> (`NoSneakMain.AppFrame`, the `graphicsConfiguration` listener), which covers every other
> button. **Not confirmed on the maintainer's screen**: whether that is what they saw
> (`no-sneak-app/CLAUDE.md` → *ScanPanel* → *New scan's room*).
> **Then the Scan form's Command line** ("fix the Stop and Copy buttons on the Command line"):
> with a large text size (18 points on a 1000-point page) Stop was cut and Copy was not shown.
> The line now wraps: a button that does not fit goes to a second line, whole. At the usual
> size nothing changed (`no-sneak-app/CLAUDE.md` → *ScanPanel* → *The Command line wraps*).
> **Then New chat again** (the maintainer: "the new chat is still cut … it's like half"): the
> morning's fix covered a long title only. Reproduced in the whole window this time
> (`PageHeadActionsTest.theOpenChatsHeadButtonsAreWhole`): at text size 18 in an 860-point
> window the four head buttons do not fit after even a short title, and the Provider / Model
> row (least widths 160 and 320) made the page wider than its room, so New chat read "New cha".
> Three changes: gui-audio's `PagePanel` lays its title line out itself (one line when it fits,
> the title shrinking first; otherwise the actions wrap whole under the title) and no row or
> card can make a page wider than its room; the chat's four head buttons are four page actions;
> the Provider and Model boxes give way in a narrow page. Install gui-audio from io-xlogistx
> first, then reload Maven in IntelliJ. Not looked at in the running app.
> **2026-12-24, uncommitted — a first run checks every answer before it writes** (the
> maintainer: "if a user try to put a username less than 8 characters … you create the vault and
> then the application stops … the key store vault that's blocking"): the set-up wrote the vault
> first and refused the operator's username at a later step, so the directory kept a vault with
> no database and the corrected retry was refused with *a vault already exists*. Now
> `NoSneakStore.firstRunProblem` asks the set-up's own rules first (vault password of 8
> characters or more; operator username an email address or 8 characters with no space; the
> operator password rules; no space in the database or encryption password) and nothing is
> created until all pass: the unlock screen says the reason inline, `create` refuses with it
> (`DataStoreSetupFlowTest.createRefusesABadOperatorAndWritesNothing`). **Then the
> clean-up** ("add the clean-up if the set-up fails later"): a set-up that fails after the
> checks removes what it wrote (the vault, `shiro.ini`, the database files), after shutting the
> database down with the vault's own credentials so Windows lets the file go; a file that was
> in the directory before the run is never touched, and one that cannot be deleted is named in
> the error (`NoSneakStore.removeFailedFirstRun`, `aSetUpThatFailsLaterRemovesWhatItWrote`).
> **Same day, uncommitted — the assistant's reply timeout defaults to 180 seconds** (the
> maintainer: "make the default timeout for the AI APIs to be 180 seconds instead of 40"):
> `AppPrefs.AI_TIMEOUT_DEFAULT` and `AssistantContext.DEFAULT_CALL_TIMEOUT_SECONDS`; the range
> (10 to 600) is unchanged. An installation where the value was changed on the Settings page
> keeps its stored value. Notes above that say "default 40" predate it.
> **Same day, uncommitted — Import probes** (the maintainer: "import a probe from the file
> system … it has to be validated. If it's invalid, you do not import it"): a button on the
> Probe library bar, before *Restore bundled probes*. One or several JSON files are picked; each
> is checked by the engine's own loader and stored as a probe of the subject. A file that is not
> a valid probe, is empty, over 1 MB, not named in lower case, or named like a probe the subject
> already has is not imported, and one dialog says which and why; nothing is overwritten
> (`no-sneak-app/CLAUDE.md` → *ScanPanel* → *Import probes*). Not clicked in the running app.
> **Then Export** ("add export probe to a file as well"): an **Export** button between Edit and
> Delete in a selected probe's detail pane writes its JSON to a file the subject picks
> (`<name>.json` offered, an existing file replaced only after a question); the file is what
> Import probes reads. **And Export all** ("add export all probes to a folder"): a button on the
> library bar after Import probes writes every probe of the library as `<name>.json` in a
> folder the subject picks, after one question when files of those names are already there.
> **The library bar wraps** ("make the probe library bar wrap so the buttons are never cut"):
> its five buttons stay on the search's line while they fit (the search box narrows first) and
> go under it, wrapping whole, when they do not; the title's line wraps the same way.
> **Same day, uncommitted, in io-xlogistx — six more bundled probes** (the maintainer: "generate
> ldap, vnc, x11, MSRPC, rpcbind probes", then "move them to the bundled probes"): `ldap` (389,
> 3268: a StartTLS request, TLS in place when accepted), `vnc` (5900-5903: the RFB greeting and
> the offered security types), `x11` (6000-6003: one setup request with no authorization),
> `msrpc` (135: one bind to the endpoint mapper), `rpcbind` and `rpcbind-udp` (111: one NULL
> call). Each identifies by an ordinary first exchange: no login, no credential, nothing listed
> or read. The loader's bundled list is 28 now. **A subject who signed in before gets them
> through *Restore bundled probes***; a new subject gets them at first login. Install
> `xlogistx-scan` from io-xlogistx first (`io-xlogistx/xlogistx-scan/CLAUDE.md` → *Six bundled
> network-service probes*). Only `msrpc` was run against a live service (this machine's 135).
> **2026-12-26, uncommitted, here and in io-xlogistx — Stop ends a scan at once** (the
> maintainer: "I cannot cancel the probe … the application hangs", then "fix the Stop hang
> with the three changes"). Three changes: the engine's gate hands its whole queue over when a
> scan is stopped (it kept letting queued connections through the rate cap just to mark them
> cancelled: 14 s for 28,000, minutes for a large scan; nothing is sent for them, so the cap is
> not weakened); one pass of a probe's `expect` patterns has a limit of one second, so a
> pattern that runs away fails its probe instead of holding it, and the stop, for good; and the
> Stop button's cancel runs on a worker, so the window never waits on the engine. Install
> `xlogistx-scan` from io-xlogistx first (`io-xlogistx/xlogistx-scan/CLAUDE.md` → *Stop ends a
> scan at once*; `no-sneak-app/CLAUDE.md` → *ScanPanel* → *Stop does not freeze the window*).
> Not clicked in the running app.
> **2026-12-27, uncommitted — Add API key keeps its dialog open until there is a key** (the
> maintainer: "It should have a non-empty API key. Otherwise, it doesn't make sense to save
> something that doesn't exist"): an empty key was never stored, but *Create key* closed the
> dialog with a warning and lost what was typed. The dialog now comes back with the answers
> kept and the reason under the form (the API key, then the label, then the scope pair) until
> they are complete or the subject cancels (`no-sneak-app/CLAUDE.md` → *SubjectPanel* →
> *Credentials*). Not opened in the running app.
> **2026-12-28, uncommitted, in io-xlogistx — three TLS probes where there were five** (the
> maintainer: "we have too many. We need to consolidate them", "rename TLS quick instead of
> HTTPS PQC because it's confusing"): `https-scan` and `tls-scan` now also report the NSA
> advisory findings; `nsa-advisory-scan` and `https-version` are removed; `https-pqc` is
> **`tls-quick`** (one handshake, service label `tls`). 26 bundled probes. A subject who signed
> in before keeps their old copies: delete `https-pqc`, `https-version`, `nsa-advisory-scan`,
> `https-scan` and `tls-scan` in the Probe library, then *Restore bundled probes*. Groups that
> name a removed probe show it as missing. Install `xlogistx-scan` from io-xlogistx first
> (`io-xlogistx/xlogistx-scan/CLAUDE.md` → *Three TLS probes where there were five*).
> **Same day, uncommitted — several probes deleted together** (the maintainer: "select
> multiple probes and delete them"): the Probe library table takes several rows (Ctrl-click,
> Shift-click); the pane on the right then lists them with one **Delete selected** button,
> which asks once, naming every probe. Edit and Export still need exactly one probe selected
> (`no-sneak-app/CLAUDE.md` → *ScanPanel* → *Several probes deleted together*). Not clicked
> in the running app.
> **Same day, uncommitted — several scans sent to the chat together** (the maintainer: "select
> multiple scans and send the result to the AI chat … one after the other"): with several rows
> selected on the Scan history page, *Send to assistant* attaches each selected report to the
> open chat as its own attachment, in the table's order; the subject then writes the prompt
> and sends. Reports leave the machine only on that send, as before
> (`no-sneak-app/CLAUDE.md` → *ScanPanel* → *Several scans sent to the chat together*). Not
> clicked in the running app.
> **Same day, uncommitted — extra attachments in Send by email, and scan results to and from
> files** (the maintainer: "add extra files from disk to the email form … attach scan results
> … attach probes definition … can I export probe result to the file system and import it as
> well?"). The send form has an **Also attach** row: *Add files* (from disk), *Add scan
> results* (picked from the history) and *Add probes* (picked from the library), each added as
> a file of its own after the chat's PDF, 20 MB together at most, listed in the confirmation.
> The Scan history bar has **Export** (the selected scans, one JSON file each, in a folder) and
> **Import scans** (JSON files back into the history; a file that is not a scan result is
> refused with its reason). Probes already had Import / Export / Export all (2026-12-24). The
> *Data handling* paragraph above was reworded for it (`no-sneak-app/CLAUDE.md` → *MailPanel*
> → *Extra attachments*, and *ScanPanel* → *Scan results to files and back*). Not clicked in
> the running app, and no message was sent to a real mail server.
> **Same day, uncommitted — the PDF is optional and an email can be written on the Email page**
> (the maintainer: "make the PDF optional in the email form also allow to create an email from
> the email window … a standalone email"): the chat's send form has an **Attach the PDF** box,
> selected to start with; unselected, the message goes without it and the PDF is not built.
> **New message** on the Email page opens the same form with no chat behind it: no PDF row,
> an empty text, the *Also attach* row as usual. The one confirmation still names the server,
> the sender, every recipient and every attached file (`no-sneak-app/CLAUDE.md` → *MailPanel*
> → *The PDF is optional*). Not clicked in the running app.

Assessment tooling for what a network endpoint exposes — TLS posture, **post-quantum
readiness**, and running services — plus a Swing front-end and an AI-assistant layer.

## Operating scope — read this before changing anything

no-sneak is **defensive assessment tooling**. It answers *"what does this endpoint expose, and how
good is its posture"* for an operator assessing infrastructure they own, administer, or have been
authorized to test. Everything it ships is observational: open a connection, complete an ordinary
protocol handshake, read what the peer volunteers, record it, report it.

**In scope** — TLS/PQC handshake assessment, certificate chain trust and revocation, protocol and
cipher enumeration, service/version identification through declared probes, ICMP/ARP/NDP host
discovery on a segment the operator controls, grading, and reporting.

**Out of scope, permanently.** These are design constraints, not backlog items:

- **No exploitation.** Vulnerability work here is *detection*: infer exposure from advertised
  versions, extension presence, negotiated parameters, and ordinary handshake behaviour. Never
  send input meant to read a peer's memory, corrupt its state, or execute code on it.
- **No credential attacks.** No password or key guessing, spraying, brute force, or capture.
- **No denial of service.** No flooding, amplification, resource exhaustion, or fuzzing of a live
  target. The rate limits, bounded concurrency, timeouts and soft-fails are safety properties —
  they are not overhead to optimise away.
- **No evasion.** Nothing is built to be hard to observe, log, or attribute. Traffic leaves under
  our own addresses. nmap's `-sS/-sF/-sX/-sN/-sA` flags and the word "stealth" appear in this repo
  only as **legacy nmap vocabulary** in pre-merge notes and CLI-compatibility text; the scanner rejects those flags
  with a clear error and those engine classes are deleted rather than implemented.
- **No persistence, C2, or exfiltration.** The tool runs, reports and exits. Results stay in the
  local encrypted store unless the operator deliberately sends them somewhere.

**Data handling.** Everything a subject produces is scoped to that subject in the encrypted H2
store. Scan reports carry network topology and are sensitive: they cross a trust boundary only when
the subject attaches one to a chat, under the subject's own provider credentials, or (since
2026-12-14) sends an email (a PDF made from a chat, or since 2026-12-28 a message written on
the Email page): through a mail server the subject saved, to
recipients the subject typed, after one confirmation that names them; nothing is mailed by
itself. Since 2026-12-28 (the maintainer: "I want to be able to attach scan results … and
probes definition") that message may also carry files the subject adds by hand on the send
form: files from disk, scan results of their history, probes of their library; the
confirmation lists every one by name and size. A scan result is still never mailed by itself
or from a scan. The same day scan results can be exported to JSON files in a folder the
subject picks: those files are outside the encrypted store, and the subject's to guard. Any path that
shows one subject's data to another is a defect, not a feature — see `PENDING-ISSUES.md` finding 1.

**SSH delivery (maintainer's decision, 2026-12-02).** One thing the app does is not
observational, and it is bounded like this:

- NoSneak delivers a script or a file to an SSH session of a host the subject administers,
  through JSSH, and only on the subject's confirmation for that host and that action.
- It never reads, stores or analyses what the shell does. The output stays in the JSSH terminal.
  The one thing read from a server (2026-12-04) is its folder names, shown in JSSH's folder
  window when the subject presses *Install in folder* on a session they picked, to choose
  where the scripts go; nothing of it is kept.
- Nothing is pushed by itself: no action follows a scan result automatically. A send covers
  only sessions the subject opened, signed in to and picked by hand (several since 2026-12-04,
  the maintainer: "select multi-SSH session, not one. So it will send simultaneously"), and the
  confirmation names each of them.
- A stored SSH credential is the subject's own, sealed in their store, and is
  used only to open the session they asked for. The subject picks one credential for one host,
  each time, or (since 2026-12-04, the maintainer: "we're going to create a group of hosts …
  to do login to all of them") one credential for the hosts of one **group**: hosts the subject
  saved and grouped by hand, each named in the confirmation, each tried once with that
  credential only. A refusal is reported and never retried, no second credential is tried, and
  no pairing is recorded. Guessing, spraying and trying credentials over hosts the subject did
  not list stay out of scope; so does a connection that follows a scan result by itself.

A change that would cross one of those lines is out of scope for this repo: say so, and propose the
detection-only or narrower-design version instead.

Three modules in this reactor, one-way dependencies (`no-sneak-app → ai-assistant → ai-model`),
plus the two engine modules `no-sneak-app` consumes as jars from **io-xlogistx**
(`no-sneak-app → xlogistx-scan → xlogistx-net`; the app also reads `xlogistx-net`'s
`NSNetUtil.MAC_VENDORS` directly, from `Session`):

| Module | Where | What it is | Orientation |
|---|---|---|---|
| **`no-sneak-app`** | here | Swing desktop front-end, session/access layer | `no-sneak-app/CLAUDE.md` |
| **`ai-assistant`** | here | Swing window to send network data to third-party AI models and compare | `ai-assistant/CLAUDE.md` |
| **`ai-model`** | here | The backend contract (DAOs + service interfaces, no implementations) | `ai-model/CLAUDE.md` |
| **`xlogistx-scan`** | io-xlogistx | The scanning engine (TLS/PQC + protocol probes + network scanner), package `io.xlogistx.scan` | `io-xlogistx/xlogistx-scan/CLAUDE.md` |
| **`xlogistx-net`** | io-xlogistx | Host discovery (ICMP/ARP/NDP over FFM), package `io.xlogistx.net` — built; verified on live hardware on Linux, Windows and macOS | `io-xlogistx/xlogistx-net/CLAUDE.md` |

`io-xlogistx/xlogistx-net/CLAUDE.md` is two documents in one: an authoritative build spec (base package
`io.xlogistx.net`, JDK 25 FFM, house libraries only) in §1–§12, and a running verification
log in §13. Anything in this repo that wants host discovery goes through **`HostScanner`** (§14.1) —
a session you open once and run many pings, resolves and sweeps through; `HostScan` is a CLI over
it. The code is real — three backends, that CLI, ~370 green tests in 39 classes — so §13 is where
you learn what has actually touched a wire versus what merely compiles, and it is worth reading
before trusting any claim in the earlier sections. **§13.21 is the open-items list, split per
platform** — start there if you are picking work up.

**Every platform now has a layer-2 backend**; macOS was the last, and goes through libpcap rather
than the kernel neighbour table §7.3 gated on — that ABI is retired, not measured (§13.14). macOS was
brought up on Apple Silicon on 2026-07-29 and now has runtime evidence like the others — active ARP,
sweep over wired and Wi-Fi, and passive observe all moved packets (§13.20). The last claim without a wire, **Linux IPv6/NDP**, was verified on live hardware on 2026-09-13 (§13.24), and the whole Linux backend was re-run against its 2026-07-28 baseline the same day after the September rewrite.

## `xlogistx-scan` is one code base now

Until 2026-09-12 the module carried two generations side by side: the original packages and a
from-scratch non-blocking rebuild under `io.xlogistx.nosneak.v2`. **The merge is done.** The
original packages (`nmap`, `probe`, `scanners`, `services`, `tools`) and their tests are deleted,
the rebuild lives at **`io.xlogistx.scan`** (`io.xlogistx.nosneak` until the 2026-11-03 move out of
this repo), and the 18 bundled probes are at `/probes/` on `xlogistx-scan`'s classpath. There is no
`v2` package, no `v2` class name and no frozen code left. The merge analysis and the pre-merge
action plan were deleted on 2026-10-26 as history; the vulnerability checklist the action plan
held is now in `io-xlogistx/xlogistx-scan/CLAUDE.md`. Read that file first; it routes to the
plan log, the probe definition, and the open-work list.

**2026-09-20 — the scan pipeline was made fast on a LAN.** Adaptive per-host connect deadline
(`--min-rtt-timeout` floor, `-t` ceiling), probes streamed from the connect callback under `-sV`,
a `ScanGate` that honours rate caps above 1000/s, NIOSocket's connect monitor released when the
scanner's own deadline wins, and `--up-only` to list live hosts only. A `/24 × 1024 ports` on the
maintainer's segment went from 136 s to 6 s; the design is `io-xlogistx/xlogistx-scan/CLAUDE.md` → *The scan
pipeline*.

## Build and test

```bash
mvn clean install                         # this reactor: no-sneak-app, ai-assistant, ai-model

# the engine is built in io-xlogistx — run this there and install it first when it changed
# (-am also builds xlogistx-net and the house modules it needs)
mvn clean install -pl xlogistx-scan -am

# tests are skipped by the parent pom (xlogistx-mvn); override to run them
mvn -pl no-sneak-app test -DskipTests=false
```

External dependencies are zoxweb (`org.zoxweb.*`, including zoxweb-datastore's `h2p-datastore`) and the `io-xlogistx` modules (`common`, `core`, `http`, `shiro`, `opsec`,
`gui-audio`, `scan`, `net`). **Bouncy Castle is the only cryptographic library**, and
reusable crypto/utility helpers belong in `opsec/OPSecUtil`, not in this repo.

If a TLS-intercepting proxy is installed locally, Maven can't reach central and every scanned
certificate reads `UNTRUSTED_ROOT` — neither is a code defect. Its mail shield also completes TCP
handshakes on the mail ports locally, so those read `open` on every host. Scan with it off. See
`io-xlogistx/xlogistx-scan/CLAUDE.md` → *Build, test, verify*.
