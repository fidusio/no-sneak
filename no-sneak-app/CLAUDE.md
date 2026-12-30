# io.xlogistx.nosneak.app

Swing desktop front-end for the NoSneak assessment tooling. Contains the application entry point
and the **`ui`** package that wires together the screens, navigation, and the session/access
layer. It began as a UX prototype but now runs a **real** session/access layer and a **working
network scanner screen** over `xlogistx-scan`; the PQC file-sharing screen is still a placeholder.

> **2026-10-25/26 — after the redesign (uncommitted).** Four additions on the maintainer's
> instructions, each documented in its section below and in `PENDING-ISSUES.md` → *Status check
> (2026-10-24)*: **MAC vendors** — after a login `Session.loadMacVendors()` finds or downloads the
> Wireshark manuf file as the store's app-wide `DataContent` *Mac-Vendor-Content* and loads it into
> `NSNetUtil.MAC_VENDORS`, so the engine's `mac` / `macVendor` show as MAC and Vendor columns (MAC since 2026-10-27) and a *Network
> adapter* block; *Account → Settings → Sync* (`SECTION_SETTINGS`, `syncMacVendors`) refreshes it on
> demand, and since 2026-10-26 **Backup and Restore are blocks of that Settings page** (the
> separate Backup page, `BACKUP` screen and sidebar item are gone). **Scan history** is
> multi-select, Delete takes the selection and *Delete all* the whole list. **No probe ticked = no probing**: the chips are the only source of probing, the Service
> detection box is their all / none shortcut, and the engine probes nothing for a tick set that
> matches nothing. **The Probe library** (2026-10-26, "the bundled probes can't be read, and it
> doesn't explain how to create one") is a table of every probe, bundled and stored, with a
> read-only detail pane, a how-to block, an editor with inline Check, the probe definition
> (`PROBE-DEFINITION.md`) shown in the app, and *Write with the assistant* (the definition
> attached, the request typed, *Save as probe* on the reply) — see *ScanPanel* below. Since
> 2026-10-30 the definition is also a *Built-in skill* in the chat composer's `+` popup
> (`AppShell`, below). Live
> checks still owed by the maintainer are listed in `PENDING-ISSUES.md`.
>
> **2026-10-24 — UI redesign, Phase 1 (setup and login).** The maintainer asked for a more
> intuitive UI, reviewed the nine-board design canvas, and approved the execution plan in
> **`UI-REDESIGN-PLAN.md`** (read it before continuing the redesign). Phase 1 is done: one window
> from the start, whose content pane is the new **`UnlockPanel`** — step 1 opens or creates the
> store (every `DataStoreSetupPanel` behaviour kept, through `NoSneakStore.openOrCreate`), step 2
> signs in or registers — until the session authenticates, when `NoSneakMain.AppFrame` swaps in
> the `AppShell`; `LoginPanel`, `DataStoreSetupPanel`, the setup frame, the DomainAppID combo,
> the passkey stub and the favicon fetch are gone. The reusable pieces (`StepperPanel`,
> `FormPanel`, `DirectoryField`, `InlineMessage`, `BadgeLabel`, `SplashSidePanel`, `UITokens`,
> four icons) went into **io-xlogistx/gui-audio** per the maintainer's rule: *generic panels go to
> xlogistx-gui-audio, only no-sneak screens and wiring stay here.* Phases 2–5 (sidebar shell,
> form-driven scan with tabular results, lists and assistant pages, polish) followed the same day
> and the next; the plan file carries a status block per phase, and the redesign was committed on
> 2026-10-25.
>
> **2026-10-21 — the store follows the datastore's deployment model.** User instruction: *the
> model how to set up the local H2 database changed, read it from the datastore project*. The
> model (zoxweb-datastore `h2p-datastore/CLAUDE.md` → `H2PSetup`, `ShiroIniRealmMain`; io-xlogistx
> `shiro`): a deployment is a vault with **mandatory** `master-key`, `super-admin-id`,
> `super-admin-password`, `db.url` (+ `db.*`, `app-id`), set up once by `H2PSetup command=create`
> (vault, H2 file, `bootstrap-super-admin`, `create-app`, `shiro.ini`); at run time the application
> sets nothing up — vault → key maker → store with controller, registered under
> `ResourceManager.Resource.DATA_STORE` → `ShiroUtil.loadSecurityManager(shiro.ini)` as the global
> security manager → `ShiroDSDomainSecurityManager.fromGlobal(store)` (attached) with the
> super-admin id from the vault; and a login scoped to an app passes only with `app:login` in that
> app (the **app login gate**, user rule 2026-10-20: `app_user` carries it, the super-admin's
> wildcard applies everywhere). Absorbed here, superseding the 2026-10-05 block below where they differ:
>
> - **`NoSneakStore`**: an installation directory holds `no-sneak.store`, `no-sneak.mv.db` and
>   **`shiro.ini`**. `create(location, vaultPassword, FirstRun)` = `H2PSetup command=create`
>   in-process (`db.path` = the directory, `db.name=no-sneak`, `CIPHER=AES`,
>   `app.id=xlogistx.com-nosneak`, INI beside the vault); the **operator typed on the setup screen
>   is the super-admin** (`FirstRun.adminID` / `adminPassword`, password rules enforced first;
>   since 2026-12-24 `firstRunProblem(vaultPassword, firstRun)` checks every answer before a
>   file is written — `SecretStore.MIN_PASSWORD_LENGTH` on the vault password,
>   `SecConst.SubjectIDFilter` on the operator's username, the password rules, no space in the
>   database or encryption password (H2 joins the two with a space) — because the set-up keeps
>   a vault it wrote when a later step refuses a value, and that vault blocked the retry;
>   `UnlockPanel` shows the reason inline before the worker starts, texts in `StoreText`; and a
>   set-up that still fails later is undone by `removeFailedFirstRun`: `SHUTDOWN` on the
>   database through the vault's `db.*` entries (the URL's `DB_CLOSE_DELAY=-1` keeps the file
>   open in the process), then the files that did not exist before the run are deleted, any
>   that stay named in the error, `StoreText.SETUP_LEFT`);
>   an empty DB password / encryption password is generated and lives only in the vault; the
>   app's registrar `registrar.xlogistx.com-nosneak` (owner + `app_admin` of the app, "the app
>   super-admin", user 2026-10-21) gets the **operator's password** as a login beside its JWT
>   (`setRegistrarPassword`, kept when one exists; `registrarPrincipal(dsm)` names it); the
>   registrar's signing key the set-up prints once is discarded. `open(location, vaultPassword)` is the
>   run-time model above; it refuses a vault lacking a mandatory entry (an installation from before
>   this model) or a missing INI, verifies the no-sneak app exists, seeds nothing. `bootstrap` is
>   kept for stores not set up by `H2PSetup` (mock-store tests, `createDomainSecManager`).
>   `grantAppUser(dsm, subject)` gives the app's `app_user` role, idempotently.
> - **`Session.registerUsernamePassword`** grants `app_user` after `createSubjectID` — without it
>   the realm refuses the scoped login. `loginUsernamePassword` passes the password as `char[]`
>   (the `String` token constructor is deprecated upstream).
> - **`DataStoreSetupPanel`** on a directory without a vault asks for the operator username,
>   password + confirmation, DB user (default `sa`), DB password and encryption password (empty =
>   generated); its factory takes a `NoSneakStore.FirstRun` (null = open).
> - Tests: `TestSecurity.createUser` (create + grant) in the eight mock-store suites;
>   `DataStoreSetupFlowTest` rewritten on the new path (vault entries, INI, attached manager,
>   operator login, registrar password login, ungranted subject refused, sign-up login,
>   isolation, wrong password, reopen,
>   a refusal case), in `target/no-sneak-setup-test/<id>` because the set-up's URL carries
>   `DB_CLOSE_DELAY=-1` (a `@TempDir` cleanup would hit the locked file). **79 / 79** through
>   IntelliJ, 10 classes. Installations written before this session are refused by `open` with
>   the reason: the `/data/ds` one in the IntelliJ run configuration `NoSneakMain` is one of them.
>
> **2026-10-05 — the app runs on the Shiro manager, through a vault.** The upstream "major
> code update" of that day (zoxweb-core deleted `DomainSecurityManagerDefault`; the Shiro manager,
> realm and `SecuritySetup` moved from `zoxweb-datastore/xlogistx-shiro-ds` into io-xlogistx's
> `shiro` module; the h2p store refuses every connection without a `SecurityController` **and** a
> `KeyMaker` holding the master key) is absorbed here. What changed, in one place each:
>
> - **`NoSneakStore`** (new, beside `NoSneakMain`) is how the store opens. An installation is a directory
> with `no-sneak.store` (an opsec `SecretStore` vault: AES master key `master-key` + `db.url` /
> `db.user` / `db.password` / `db.enc-password`) and the encrypted H2 file `no-sneak.mv.db`.
> `create(location, vaultPassword, dbUser, dbPassword, dbEncPassword)` is the first run (writes
> the vault, then opens); `open(location, vaultPassword)` is every later run — the vault password
> is the one secret the subject types. Both load the master key into `KeyMakerProvider.SINGLETON`,
> put the `ShiroSecurityController` + that key maker on the `APIConfigInfo` (`secure`), connect,
> and `bootstrap` the manager: catalog seeded, the app **`xlogistx.com-nosneak`** created when
> missing (its registrar + sealed key are left unused), Shiro session timeout set to never. No
> super-admin, no `super-admin-id` in the vault: a desktop store has one operator and permission
> enforcement stays off. `NoSneakMain` takes `ds.location=` + `ds.store-password=`; the setup screen
> shows the three database fields only while the chosen directory has no vault.
> - **`Session` logs in a Shiro `Subject`, unbound** (`loginUsernamePassword` builds the subject on
>   the manager's security manager and logs it in with a `DomainUsernamePasswordToken` scoped to the
>   no-sneak app; the manager has no password variant of `loginUnboundSubjectJWT`, so the four
>   lines live here). The store checks every row against the *thread-bound* subject and the panels
>   work on `SwingWorker` threads, so `Session.getDataStore()` is a **`Proxy` over the store that
>   wraps each call in xlogistx-shiro's `SubjectSwap`** of the kept subject; `asSubject(...)` does
>   the same for arbitrary work and `runAsSystem(...)` lifts the check for the backup/restore
>   dump. `AssistantStorage` reads that view, never the manager's raw store. `logout` ends the
>   subject. Manager calls need no binding (system view inside, enforcement off).
> - **No API-key login anywhere.** `Session.loginAPIKey` and the login screen's API-key card are
>   gone; the manager refuses `loginApiKey`. A third-party key's vendor domain/app is **metadata**
>   (`APIKeyInfo.VENDOR_DOMAIN` / `VENDOR_APP`, read with `vendorDomainOf` / `vendorAppOf`): the
>   key's own `app_id` is an app-model scope the Shiro manager resolves to an app record of this
>   store, which a vendor's app never is — that closed the 3 failing `APIKeyRoundTripTest` cases. A
>   key no-sneak issues keeps the `xlogistx.com-nosneak` scope, not editable.
> - `registerUsernamePassword` says "already taken" only for a duplicate; any other failure
>   carries the store's own reason (the principal filter wants ≥ 8 characters — `alice` is refused).
> - Tests: `TestSecurity` (throw-away vault key, mock store configured like the real one,
>   `NoSneakStore.bootstrap`) under the 7 round-trip suites, and **`DataStoreSetupFlowTest`** —
>   the proof on a real vault + encrypted H2 file with the controller on: two users, rows and a
>   sealed key saved and read from pool threads, the second user sees nothing, logout leaves no
>   thread bound, wrong vault password = no store, reopen through the vault. **78 / 78** through
>   the `.claude/tools` launcher (its `cp.txt` moved to JUnit 6.1.3). Plan and upstream log:
>   `zoxweb-datastore/h2p-datastore/no-sneak-plan.md`.
>
> **Status.** The session layer (`ui.utility.Session`) is backed by io-xlogistx's
> **`ShiroDSDomainSecurityManager`** over an **encrypted H2** `H2PDataStore`
> (`jdbc:h2:file:<dir>/no-sneak;MODE=PostgreSQL;CIPHER=AES`, built by `H2PDSCreator`), opened
> through the installation's vault and `shiro.ini` (`NoSneakStore`, manager attached to the INI
> realm since 2026-10-21). `NoSneakMain` opens the store from either `ds.*` launch parameters or
> the first-run **Data Store Setup** screen. The store **persists across restarts**; the first run
> (`H2PSetup`) seeds the catalog, creates the no-sneak app and **one account, the operator's**
> (the super-admin) — further accounts register from the login screen.
>
> Working end-to-end: username/password **register + login**, **change password**,
> **add/remove identifiers**, **profile save/load** (name/DOB), a **multi-address book**, and the
> **third-party API-key lifecycle** (generate or import → edit → rotate → delete; never a login).
> API keys are **sealed at rest** by the store (an `ENCRYPT` field under the owner's key chain) and
> served in clear to their logged-in owner; imported keys also carry AI-assistant metadata
> (`provider`, `base-url`, `auth-type`, `header-name`, `vendor-domain`, `vendor-app`) on their
> property bag. All blocking `Session` calls run **off the EDT** via `BackgroundTask.runCatching`
> (failures surface as a dialog from the thrown `AccessSecurityException`).
>
> **The `SCAN` screen is real now.** `ScanPanel` fronts the `xlogistx-scan` engine: the command
> box takes the full `NMap` CLI surface through `NMap.parseCommand`, a probe selector ticks
> bundled and subject-authored probes into the run, results persist as `ReportContent` rows, and
> probes persist as `ProbeType` rows (both DAOs live in `xlogistx-scan`'s
> `io.xlogistx.scan.data`). It is also wired to the assistant **both ways** — a scan result
> can be sent into a chat, and a chat response can be saved back as a probe. See `ScanPanel` below.
>
> **Still stubbed:** passkey (login/register are empty `void` no-ops), the ACL admin
> tables, the PQC file-sharing screen, and — in the AI assistant — the Job-queue page and
> the multi-model compare path. (The assistant's provider discovery,
> the user-picked provider flow — a provider is now its own persisted **`AIProviderConfig`**
> record borrowing a credential by GUID, so one key can back several providers and
> `assistant-enabled` is derived from whether any config still uses it — single-provider chat
> send **with message persistence** and rendered markdown replies, per-message skill attachment,
> the **screen-capture page** (multi-monitor drag-select, reusable areas, persisted `AICapture`
> rows) with **multi-image attachment** from the composer, and full
> **History + Skills + Provider CRUD** are wired now — see `ai-assistant/CLAUDE.md`.)

**`LOADING.md`** (this directory) maps *when* the running app does work — what is built or fetched
eagerly at startup and login, what is deferred, and what is re-queried on every call — across
`no-sneak-app` + `ai-assistant` + `ai-model`. Read it before diagnosing startup or login latency,
a stale list, or before adding another projected store read; its §5 is the set of rules those
decisions have to keep.

## Data boundary

Two properties this module owns, and every screen has to keep them: **the store is encrypted and
opened with the subject's own credentials**, and **everything in it is scoped to the subject who
created it** — scan reports, probes, chats, captures, keys. The one setting outside
the store is `ui.utility.AppPrefs` (`java.util.prefs` of the OS user, 2026-10-22): the directory
of the last successful open or create, the last backup/restore directory and, since 2026-10-31,
the assistant's reply timeout in seconds (`aiTimeoutSeconds`, clamped to 10–600, default 40).
Directories, that number, since 2026-12-05 the Statistics window's refresh rate in seconds
(`statisticsRefreshSeconds`), and since 2026-11-02 the theme name and the control text size
(`theme`, `uiFontSize`; the Settings page's Appearance block); the vault password is never written there. Logout must leave nothing of the
previous subject on screen or in a panel field; `ScanPanel.resetPanel()` runs on *every* auth
change for exactly this reason (the gap `PENDING-ISSUES.md` finding 1 described, closed
2026-09-11), and a scan whose subject signed out before it finished is discarded, not shown to
whoever signed in next. Scan reports are network topology: they leave the machine only
when the subject attaches one to a chat themselves. Nothing here uploads, phones home, or syncs.

## Layout

```
io.xlogistx.nosneak.app
├── NoSneakMain.java               ← entry point; ds.location/ds.store-password (+ subject=/password=) or the unlock screen; AppFrame swaps unlock ↔ shell, loads the MAC vendors after login (2026-10-25); installs the stored theme + text size before the unlock screen and rebuilds the pages on a theme switch (installLookAndFeel / applyTheme, 2026-11-02)
├── NoSneakStore.java              ← vault + encrypted H2 + shiro.ini: create (H2PSetup) / open (attached manager) / secure / bootstrap / grantAppUser / setRegistrarPassword (2026-10-21)
├── NSAppUtil.java                 ← the UI descriptors (2026-11-01): 36 enums, one per panel/feature/table, each wrapping zoxweb GetNameDescriptionDisplayImpl; EVERY component the app builds (every panel, label, button, field, tab, column, dialog title) has a constant here and gui-audio's GUIUtil.applyProp(component, ref) maps it on; the page enum Screen, ScanResultTab, AclView, ProbeLibraryColumn live here too (NSAppUtilTest finds the enums by reflection)
│                                  (the tools/ package, DMTool and NSCoreUtil over the Mongo store, was deleted on 2026-12-02 with the xlogistx-datastore dependency: Mongo is out of scope, the store is H2 and maybe PostgreSQL later)
└── ui/                            ← UI (screens, menu, session/access wiring)
    ├── AppShell.java              ← the signed-in window: HeaderBar + SideNavPanel + CardLayout host (2026-10-24), mounts ai-assistant's AssistantPanel
    ├── UnlockPanel.java           ← the pre-auth screen (2026-10-24): step 1 open/create the store, step 2 sign in / register; replaced LoginPanel + DataStoreSetupPanel. 2026-10-29: every step-1 input has a tooltip and a warning row under the vault password says it is NOT RECOVERABLE (`Form.VAULT_PASSWORD_WARNING`). 2026-11-03: a Text size row (FontSizeWidget + Reset, `UnlockPage.TEXT_SIZE*`) in the right pane's top-right corner, under the scrolling card, so a size that reads too small is fixed before sign-in. 2026-11-12: a store that does not open is reported as a wrapped reason under the store form (`storeFailure`, `storeFailureReason`, `breakLongWords`; every `Throwable` caught, a host failure too), so the screen keeps its shape (`UnlockPanelStoreFailureTest`). 2026-11-18: both steps' buttons are left-aligned ("in the login window left align the buttons"): Open under the store form's left edge, and Sign in first with the sign-in / register link after it (they were at the right end, the link on the left), and the Text size row sits at the top-left of the right pane (it was in the top-right corner; "on the top where the font and size, make them left aligned"). Same day the Sign in / Register button got one fixed size ("make the sign in and register button fixed size, it's still getting shrunk"): `signButton` reports as its preferred and minimum width what the wider of its two labels needs at the current font, so it does not change when the mode flips and the link beside it (`wmin 0`) is what gives way; then the Open / Create button the same ("do the same for the open button"), both being a `UnlockPanel.FixedSizeButton` built with their labels (`UnlockPanelSignButtonTest`)
    ├── PQCRegistryPanel.java      ← PQC file-sharing registry view
    ├── SubjectPanel.java          ← Account pages in the PagePanel frame: Profile (name, password since 2026-11-04, identifiers, addresses), Credentials (API keys), Settings (Appearance: theme + text size (2026-11-02), Sync of the MAC vendor list, Assistant reply timeout, Backup, Restore)
    ├── SubjectSecManagerPanel.java← Access control (admin) page; tabs are stubs
    ├── ScanPanel.java             ← scanner wiring: ScanFormPanel + ScanResultView, probe chips (the only source of probing, 2026-10-26), history JTable (multi-select, Delete / Delete all), probe editor
    ├── scan/
    │   ├── ScanFormPanel.java     ← the form that generates the command line (and follows an edited one); Service detection = all / none of the chips
    │   ├── ScanResultView.java    ← header counts + Hosts (MAC and Vendor columns, blank when the report has none) / Services / Raw JSON, host detail with the Network adapter block
    │   ├── ProbeSelection.java    ← the scanner card's pure rules: ticks → NMapConfig (bundled catalog off), s: keys, keysForNames / keysForMembers, nameTaken, the origin property, portsPlaceholder (moved out of ScanPanel 2026-11-01; ScanPanelTest)
    │   ├── ProbeLibraryModel.java ← the Probe library's table: rows over the subject's probes, the Origin column, the search (pure; ProbeLibraryModelTest)
    │   ├── ProbeGroupModel.java   ← probe groups (2026-11-01): the groups table, names ↔ tick keys, tick/untick, missing members, a rename followed into the groups (pure; ProbeGroupModelTest)
    │   └── ReportView.java        ← the engine's JSON parsed into records (pure; ReportViewTest)
    ├── MailPanel.java             ← the Email page (2026-12-14): the subject's mail servers (SMTPConfig rows), Send test message, and the chat's Send by email form
    ├── mail/                      ← MailModel (pure rules), MailSender (reads the server whole, sends once), MailSendForm (the form: recipients, preview, one confirmation)
    ├── MenuBarFactory.java        ← builds the application menu bar; owns the Statistics window (showStatistics, 2026-12-04)
    ├── StatisticsModel.java       ← Help → Statistics: what NoSneak adds to the snapshot (two big figures, its list, the sessions table); the panel and the generic figures are gui-audio's (2026-12-05)
    ├── assistant/                 ← app-side bindings for the ai-assistant module
    │   ├── SessionAICredentialSource.java ← the subject's API keys + which are assistant-enabled (AICredentialSource)
    │   └── AssistantStorage.java  ← AIRepository impl (chats + skills + provider configs), GUID-keyed over the H2P APIDataStore
    └── utility/
        ├── AppContext.java        ← per-app service locator (Session + Navigator + the theme switcher the frame registers, 2026-11-02)
        ├── Session.java           ← auth (unbound Shiro subject) + identifiers + credentials + profile + addresses + the subject view of the store + the app-wide MAC vendor record (loadMacVendors / syncMacVendors, system context) + the one-time copy of the bundled probes at a first login (seedBundledProbes, 2026-11-02)
        ├── Navigator.java         ← top-level screen switching over a CardLayout
        └── AppPrefs.java          ← java.util.prefs of the OS user: last store location + last chooser directory (2026-10-22) + the assistant's reply timeout (2026-10-31) + the theme and the text size (2026-11-02) + the Statistics window's refresh rate (2026-12-05)

(The `CardStack` / `PanelBuilder` / `ListSection` / `BackgroundTask` helpers live in the shared
`io.xlogistx.gui` toolkit — `xlogistx-gui-audio` — not in this module.)
```

## Entry point

### `NoSneakMain`
Bootstraps the app. `main` first parses `ds.*` launch parameters (`ParamUtil.parse("=", args)`):
`ds.location` (the installation directory) and `ds.store-password` (its vault password). If
**both** are present it opens the installation directly — `NoSneakStore.open(location,
password)` reads the vault, loads the master key, opens the encrypted H2 store with the Shiro
controller + key maker, builds the realm from the directory's `shiro.ini` and returns the
`ShiroDSDomainSecurityManager` attached to it; a failure prints the reason and exits with status 2.
It then installs the stored theme — `installLookAndFeel(AppPrefs.theme())`: FlatLaf's Light or
Dark (`NSAppUtil.Theme`; Dark is FlatLaf's `FlatMacDarkLaf`, a near-black palette that works on
every system: the grey `FlatDarkLaf` and Darcula were tried first that evening — in FlatLaf 3.7
Darcula shares Dark's palette and differs only in focus rings and arrows, so the maintainer saw
no difference — and dropped for one dark look), then Roboto at `DEFAULT_FONT_SIZE` 13 as the default font, always
13 so `UIFontSize.getBase()` reads the size the app ships with — applies the stored text size on
the EDT (`UIFontSize.apply(AppPrefs.uiFontSize())`, before any window exists, and registers
`AppPrefs::uiFontSize` as the listener that remembers every later change) and calls
`launchApp(dsm, location, subject, password)` — with a null manager when there were no
parameters. The custom defaults live in `src/main/resources/themes/`: `FlatLaf.properties`
(shapes, margins, the accent) for every theme, `FlatLightLaf.properties` for the light core and
`FlatDarkLaf.properties` for Dark (FlatLaf applies every file of the class chain, and
`FlatMacDarkLaf extends FlatDarkLaf`, so it needs none of its own); each defines the **`xlogistx.*` token keys** gui-audio's `UITokens`
reads before its fallbacks — the light file pins today's values, the dark file derives them from
`@background` / `@foreground` (`tint`, `shade`, `mix`), plus the two ad-hoc keys `xlogistx.chip`
and `xlogistx.navHover` that only the dark file needs. One trap: `xlogistx.border` must be
written `{color}…`, because FlatLaf parses a key ending in *border* as a `Border`. **No focus
ring (`Component.focusWidth=0`, 2026-11-06; it was 1):** the maintainer saw "+ New Sc.." and
other buttons ending in dots ("you cannot put dots, you have to be explicit to the user"). FlatLaf
hands the focus width to MigLayout as every button's *visual padding* and MigLayout clamps that
padding at the container's edge, so a button that ends a row flush with its container (the page
heads' New scan, the command row's Stop, the Copy beside the command label) was laid out one
point narrower than it asked for and FlatLaf clipped its text with an ellipsis — in both themes,
since the base file applies to every theme (FlatLaf's macOS Dark palette would set 2 of its own;
the base file, read after FlatLaf's, wins). Keyboard focus still shows by the border colour.
`ButtonTextNotClippedTest` installs each theme **with the app's theme files registered**
(`FlatLaf.registerCustomDefaultsSource("themes")`, as `main` does) and checks the width of every
button that ends one of the Scan page's rows; a harness that skips the registration measures
stock FlatLaf and sees nothing — which is how a first render of the Scan form was misread as
"a harness artifact" that day. Any render or measurement of the app's look must register the
source and install the Roboto font first. **`subject=<username>` + `password=<password>`** (2026-10-25, asked for during the
run-through; `username=` is an alias for `subject=`) sign that subject in once the window is up,
through `UnlockPanel.signIn`, the same path as typing on the sign-in step: success lands in the
shell, a refusal stays on the sign-in step with the reason inline and the username kept. They need
the `ds.*` pair (the store must be open) and are ignored with a message on stderr otherwise.
`UnlockPanelSignInTest` pins both outcomes on a real store.
(`createDomainSecManager(store)` is still there for a store opened elsewhere and not set up by
`H2PSetup`: it builds a self-managed manager and bootstraps it, `OPSecUtil.singleton()` first.)

**One window from the start (2026-10-24, Phase 1 of the UI redesign — plan in
`UI-REDESIGN-PLAN.md`).** `launchApp` creates `AppFrame` — a `JFrame` titled "NoSneak", sized
**relative to the primary display** (60 % × 70 % of `Toolkit.getScreenSize()`, then centred; on a
multi-monitor setup the frame is sized off the primary regardless of where it opens), with the
shield badge as its window icon — whose content pane is the **`UnlockPanel`**. The application is
built lazily around the store:

- **`AppFrame.storeOpened(dsm)`** — called on the EDT by the unlock panel after a successful
  Open / Create, or by `launchApp` when the manager came from the parameters — creates the single
  `AppContext`, builds the menu bar via `MenuBarFactory`, constructs `AppShell` (every signed-in
  screen), hands the panel its `Session` (`unlock.bindSession`) and subscribes to
  `session().onAuthChange(...)`: **authenticated** → `loadMacVendorsThenShow()` (2026-10-25: a
  `BackgroundTask` runs `Session.loadMacVendors()` with *Loading MAC vendors…* under the sign-in
  fields, then) menu bar installed, content pane = the `AppShell` — a failed download is shown
  once as a warning and the app still starts; **signed out** → menu bar removed, `unlock.resetForSignIn()`, content pane = the
  unlock panel again, at its sign-in step. A second `storeOpened` is ignored: **the store is fixed
  for the life of the process**; switching installations means a restart, as before.
- With parameters, `launchApp` also calls `unlock.markStoreOpened(location)`, so the window opens
  on the sign-in step with step 1 already collapsed to `<location> · vault unlocked`.
- `AppFrame` is `EXIT_ON_CLOSE`; its `windowClosing` handler calls `ctx.session().closeNio()` and
  `ctx.session().logout()` when a context exists, then `domainSecurityManager.getDataStore().close()`
  when a store was opened, so the encrypted H2 store is flushed/closed on exit rather than left to
  the JVM teardown. (The datastore is closed on **app close only**, not on logout — logout keeps
  it open for the next sign-in.)

There is no separate "NoSneak - Setup" frame and no `showSetup` any more; `DataStoreSetupPanel`
and `LoginPanel` were deleted with it. The IntelliJ run configuration `NoSneakMain` points
`ds.location=/data/ds` at an installation written before the 2026-10-21 model (no super-admin in
its vault, no INI): `open` refuses it with the reason — delete it, run without arguments for the
unlock screen, then put the new vault password back in the configuration.

> Passing the vault password via `ds.store-password`, or a subject's password via `password=`, on
> the command line exposes it (process list, shell history, run-config files), so treat that path
> as a dev convenience and prefer the unlock screen. A **wrong vault password** fails the keystore's integrity check (`IOException` from
> `SecretStore.open`, shown inline under the location on step 1); the database passwords never
> leave the vault.

## `ui` — UI screens & wiring

### `AppShell`
The signed-in application (rebuilt 2026-10-24, Phase 2 of the redesign): a `BorderLayout` of
gui-audio's **`HeaderBar`** (north; **since 2026-11-12 the order is brand, subject, Sign out,
then the chip, all from the left**, Sign out never narrower than its text — the sentence below
lists the pieces in their earlier order: shield + "NoSneak", a mono chip with the open store's
directory from `AppPrefs.storeLocation()` and "vault open" — its tooltip is
`MenuBarFactory.STORE_NOTE`, the About card's Store row, plus a pointer to *Settings > Backup*
(2026-10-27) —, then the subject — initial avatar,
principal, a *super-admin* badge when `ShiroDSDomainSecurityManager.isSuperAdminSubject` says so —
and a **Sign out** button that confirms and calls `session().logout()`), one **`SideNavPanel`**
(west), the `CardLayout` content host (centre) and the status bar (south — 2026-10-27: *Signed
in as …* / *Signed out* on the left; on the right the MAC vendor list's state in the Settings
page's words, `MAC vendors: 52,000 vendors loaded · stored 2026-10-21 …`, *loading…* until
`Session.onMacVendorsChange` fires, blank when signed out; the old static *Ready* is gone).

**One navigation layer now.** The sidebar's sections and items are the whole page list; since
2026-10-26 the item labels come from the enum itself (`Screen implements GetDisplayName` — and
`GetDescription` since 2026-10-27: one line per page, the tooltip of its sidebar item
(`AppShell.item(screen, icon)` → `SideNavPanel.item(screen, icon)`, a `ComponentRef` over the
constant: its name is the key, so `navigator.onShow(nav::select)` syncs by the `Screen` itself)
and of its View-menu entry; `ScreenLabelsTest` pins that every
screen has one and that the assistant's `Page` says the same —, the
maintainer's cleanup: `NEW_SCAN` — `SCAN` since 2026-10-27 — and `CHAT_HISTORY` replaced `SCAN_NEW` and `CHATS`; later that
day `CHAT_HISTORY` went altogether when Chat History merged into the Chat page), and so do
**the page titles and the View-menu items** (one exception: the View menu calls `CHAT`
*Assistant chat*, 2026-10-27): `ScanPanel`'s three headers, the Profile and
Settings `PagePanel`s, the API Keys header and the Access Control page all read
`Screen.<X>.getDisplayName()`, so one string names a page in the sidebar, at the top of the page
and in the menu. The assistant's own pages (`ai-assistant`, which cannot see `Navigator`) take
their titles from `AssistantPanel.Page.getDisplayName()`, and `ScreenLabelsTest` pins that each
assistant page and its `Screen` (`AppShell.screenFor`, package-private for the test) carry the same
words, that every screen label is distinct, and that the segment enum `NMapConfig.Timing` labels
itself (the library's All / Bundled / Mine segment, `NSAppUtil.ProbeLibraryFilter`, went on 2026-11-02 with the bundled source). The remaining GUI enums are not label sources:
`ReportView.Tone` is a colour, `Session.APIKeyInfo` is a property key.

| Section | Items (`Screen.getDisplayName()`) → `NSAppUtil.Screen` → card · section |
|---|---|
| Scan | Scan → `SCAN` → `ScanPanel.show(SECTION_SCAN)`; Scan History → `SCAN_HISTORY` → `SECTION_HISTORY`; Probe Library → `PROBES` → `SECTION_PROBES` |
| Assistant | Chat / Capture / Skills / Providers → `CHAT` / `CAPTURE` / `SKILLS` / `PROVIDERS` → `AssistantPanel.showPage(Page.CHAT …)`; Chat is the list of chats and the open conversation in one page (merged 2026-10-26) |
| Account | Profile / API Keys / Settings → `PROFILE` / `API_KEYS` / `SETTINGS` → `SubjectPanel.show(SECTION_PROFILE / SECTION_CREDENTIALS / SECTION_SETTINGS)`; Email (2026-12-14, between API Keys and Settings) → `EMAIL` → `MailPanel.showPage` |
| Admin | Access Control → `ACL` → `SubjectSecManagerPanel` (visible only for the super-admin: `nav.setSectionVisible("admin", …)` on every login; since 2026-11-12 the sidebar is the only way in: its View-menu item is commented out in `MenuBarFactory`, the code kept) |

**The sidebar's items scroll (2026-12-14;** the maintainer: "make the left-hand side
scrollable … sometimes I'm running it on a laptop screen"**).** In a window too short for the
sections, the list of items gets a vertical scroll bar; Help and the version line stay under
it, and a page shown from elsewhere (the View menu, a link) has its item brought into view.
The change is gui-audio's `SideNavPanel` (install gui-audio from io-xlogistx first);
`PageHeadActionsTest` checks it on a 520-point window in both themes
(`page-settings-<theme>-short.png`). Not tried in the running app.

**The sidebar is resizable (same day;** "make the sidebar resizable so I can drag it wider"**).**
Its right edge is a 5-pixel handle (a left-right arrow cursor, the tooltip
`Shell.SIDEBAR_RESIZE`): dragged, the sidebar goes from 160 to 520 pixels and the page takes
the rest; a double click puts 232 back. The width is kept for this installation
(`AppPrefs.sidebarWidth`, 0 = never dragged) and survives a theme switch and a restart:
`AppShell.rememberSidebarWidth()` applies it and stores every later drag, and only the frame
calls it (both places `NoSneakMain` builds a shell), so a shell built by a test keeps 232 and
never reads or writes the preferences. The handle is gui-audio's (`SideNavPanelTest`);
`PageHeadActionsTest` drags it in the app's shell (`page-settings-<theme>-wide.png`). The drag
was not done by hand in the running app.

Footer of the sidebar: **Help** (`MenuBarFactory.showDescription`) and the version line, a muted
link that opens About (`showAbout`; since 2026-10-27 the line is name + version only, the Java /
platform / store facts are in the About card).
`navigator.onShow` keeps the sidebar highlight in step; a click on an item is
`navigator.show(Screen.byName(key))` (the key is the constant's component name, `nav.scan`, since the enum moved to `NSAppUtil` on 2026-11-01). When the assistant moves itself (a chat opened from
history, a capture sent to the chat, `sendToChat` from the scanner) `AssistantPanel.setOnPageShown`
→ `navigator.sync(screen)` updates the highlight without re-running the route. The per-screen
toggle columns (`PanelBuilder.buildDefaultSplitPanel`) are gone from every panel; each keeps its
`CardStack` and exposes `show(section)` with `SECTION_*` constants. The `PQCRegistryPanel`
placeholder is **no longer registered** as a card (the class remains, unreferenced).

Every panel is constructed here, when the store opens and before anyone signs in — the navigator
controls visibility only, never construction. On **login** the shell sets the header subject,
shows or hides the Admin section, calls `assistantPanel.reloadProviders()` + `refreshHistory()` +
`refreshSkills()` and lands on **`SCAN`**; on **logout** it clears the subject,
`refreshHistory()` + `refreshSkills()` (empty-owner → cleared) + `clearProviders()` +
`resetPanel()` and returns the cards to `SCAN`, so nothing of the previous subject is on
screen when `NoSneakMain.AppFrame` swaps the shell back in. `menuBar()` hands the frame the
`MenuBarFactory` menu that goes with the shell.

**`AppShell` is also where the scanner and the assistant are joined**, and the order matters:
`assistantPanel` is built first, then `ScanPanel` takes `assistantPanel::sendToChat`, then
`assistantPanel.addSaveTarget("probe", scanPanel::saveProbeFromEditor)` registers the reverse
direction, and `assistantPanel.addBuiltInSkill("Probe definition", …,
ProbeDefinitionLoader::probeDefinition)` (2026-10-30, the maintainer: "in the chat panel where +
attachment put a section to attach probe definition when selected it will be attached to prompt
as skill") offers `PROBE-DEFINITION.md` in the composer's `+` popup under *Built-in skills*:
ticked, it goes with the message as an md skill, so a probe can be asked for from any chat
without going through the library's *Write with the assistant* (which still attaches the
definition as a text source and types the request). All three are plain callbacks, so the
dependency stays one-way (`no-sneak-app → ai-assistant`) in both directions of the data flow. The `ASSISTANT` card is the `ai-assistant`
module's `AssistantPanel`, constructed with an `AssistantContext`:
`new AssistantPanel(new AssistantContext(new SessionAICredentialSource(ctx.session()), new
AssistantStorage(ctx.session())))` — the **only** coupling point.

### `PQCRegistryPanel`
A placeholder with no settled specification (two "PLACEHOLDER" toggles over an empty card). Since
2026-10-24 it is **not registered** as a card and has no sidebar item; the class stays in the tree
until a product decision exists for it.

### `SubjectPanel`
The `SUBJECT` screen — the signed-in subject's own account view, a **master–detail**
(`JToggleButton` selectors + `CardStack`, assembled by `buildDefaultSplitPanel`). Both sections
are wired to `Session` for real. Because the panel is built once (before login), it subscribes to
`onAuthChange` and, on **both** login and logout, calls `identifiers.refresh()` /
`credentials.refresh()` / `populateProfile()` — repopulating on login, clearing on logout (the
`Session` getters return empty when signed out).

Since 2026-10-24 (Phase 5 of the redesign) the Profile and Settings sections sit in gui-audio's
`PagePanel` — page title and description over the ground, the existing content in one white card
that scrolls — and the old in-form "Profile" title and description line are gone; Credentials
has its own two-card layout (Phase 4).

**Settings** (`SECTION_SETTINGS`, sidebar *Account → Settings*, 2026-10-25, asked for by the
maintainer) is a `PagePanel` with five blocks separated by rules: **Appearance** (2026-11-02, below),
**Sync**, **Assistant** (2026-10-31, below), **Backup** and
**Restore** — the last two moved here from their own Backup page on 2026-10-26 on the
maintainer's instruction (the `BACKUP` screen, its sidebar item and its View-menu entry are
gone). On 2026-10-27 `buildDBBackup` / `buildDBRestore` took the Sync block's shape (`blockNote`, a
`WrapLabel` at 480 px, and `blockStatus`, muted), their notes list what the store holds (accounts
and API keys, scan reports, chats, captures, skills, probes, the MAC vendor list), Backup warns
that reports carry the network's layout, and the default archive name carries the day
(`<db>-backup-<yyyy-MM-dd>.zip`). Each block is a note, one button and a
muted status line. Sync's button runs `Session.syncMacVendors()` on a `BackgroundTask` (download the current Wireshark list, replace the
stored row, load it into the live table); a failure is the usual error dialog with the reason and
the stored copy is kept. The status line (`syncStatusText`: *58,575 vendors loaded · stored
2026-10-25 · last sync …*, or *No stored list yet*; the status bar at the bottom of the window
shows the same text) is re-read off the EDT each time the page is shown (`show(SECTION_SETTINGS)`
→ `refreshSyncStatus`, a projected read that skips the 3 MB body) and, since 2026-10-27, on every
`Session.onMacVendorsChange` event (the post-login load, a sync), with *Loading the vendor list…*
while the table is not filled yet. The note names where the vendor shows up (Hosts tab columns,
Network adapter block) and points at the status bar.
Other reference data this installation keeps belongs in further blocks on this page.

The **Memory** block (2026-12-05; the maintainer: "add a section to do memory clear, like
when you invoke the garbage collector … if you click on the button, you do it manually") sits
between Assistant and Backup, so the page has six blocks now: a note, the button **Free
memory** and a status line. A press reads the memory in use, runs the collection on a
`SwingWorker` (the button is disabled meanwhile, the line reads *Freeing memory…*), reads again
and says *Freed 40.0 MB: 210.0 MB in use before, 170.0 MB now.* or *Nothing to free: 170.0 MB
in use.* (`SubjectPanel.memoryResult`; a figure that grew meanwhile is never reported as
freed). Nothing of the application is closed or reset. **Both calls are zoxweb-core's
`RuntimeUtil`** (the maintainer: "runtime class has that feature … just reuse the code"):
`invokeGC()` for the collection and `vmSnapshot().getUsedMemory()` for the reading, handed to
the static factory `memoryBlock(LongSupplier used, Runnable collect)` so
`SettingsMemoryBlockTest` (1; paints `settings-memory.png` with `-Drender.dir`) answers with its
own. Texts: `SettingsPage.MEMORY_*`, `AccountText.MEMORY_*`. The JVM decides what a collection
really frees; the button was not pressed in the running app.

The **Appearance** block (2026-11-02, `PLAN-appearance.md`; the maintainer: "we add 2 things in
settings, app level font size and gui themes") is two rows under a note. **Theme** — a
`JComboBox<NSAppUtil.Theme>` (Light, Dark, rendered by display name, preselected from
`AppPrefs.theme()`) with a status line that reads *Switching the theme reloads the pages*. A
choice is stored and handed to `setOnThemeChange`, which `AppShell` binds to
`AppContext.switchTheme` → the frame's `applyTheme` (registered by `storeOpened`): install the
theme, `FlatLaf.updateUI()`, `Session.removeListeners()` (the old shell's panels stop hearing the
session; the frame's own `authListener` goes back on), a fresh `AppShell` and a fresh
`UnlockPanel` (bound to the session, marked open) on the same context, then
`Session.replayAuthenticated()` — the authenticated event fired once more, so the new panels load
the subject's rows exactly as on a login and the frame shows the shell through
`loadMacVendorsThenShow` (the first live run showed an empty library and history: the rebuilt
shell had never seen a login) — and Settings shown again — the move the
frame makes on login, chosen because every panel keeps the token colours it read when built, so
a refresh alone leaves about 124 of them stale (the maintainer's route A, live switch over
a restart; what a page held in memory is lost, which the note says). While
`ScanPanel.isScanning()` (bound through `setThemeSwitchBlocked`) the combo snaps back, stores
nothing and the line reads *Finish or stop the scan first*. **Text size** — gui-audio's
`FontSizeWidget` (application scope, 8 to 32 points) with a *Reset* link →
`UIFontSize.reset()`; it applies at once through `UIFontSize` (every look-and-feel font scaled,
open windows refreshed) and is remembered by the listener `NoSneakMain` registers, so any knob
counts. The *Reset* link read *Re…* from the day it was built until 2026-11-06 (the maintainer:
"fix the Font size in setting"): FlatLaf marks every button with a one-point MigLayout
`visualPadding` for the focus ring of a regular button, MigLayout laid the link out two points
narrower than it asked, and the toolbar-type link had no slack to give — the fix is in
gui-audio's `UITokens.link`, which pins the padding to zero (`io-xlogistx/gui-audio/CLAUDE.md` →
*UITokens*). `SettingsAppearanceBlockTest` renders under Metal, which
sets no padding, so the clip never showed there; it showed under FlatLaf with the app's theme.
**Later that day the row became the widget itself** (the maintainer, asked whether the two rows
were built the same way: "do it in gui-audio with the withReset and left side optional label"):
`new FontSizeWidget().withLabel().withReset()`, the caption and the link being parts of the
widget, named here through `getLabel()` / `getResetButton()` with the same `TEXT_SIZE_LABEL` /
`TEXT_SIZE_RESET` constants, so the harness names and the tests are unchanged; the eight-line
label + widget + link triad that Settings and the unlock screen each carried is gone. Both values are per installation (`AppPrefs.theme` / `uiFontSize`), because they are
about this screen and are needed on the unlock screen. **The text size is also on the unlock
screen** (2026-11-03; the maintainer: "at start sometimes it is too small"): `UnlockPanel.buildTextSizeRow`
puts the same `FontSizeWidget` (application scope; since 2026-11-06 `withLabel().withReset()`, the
caption muted through `getLabel()`) in the right pane's top-right corner, above the scrolling card and outside it, so it is on
screen whatever the window's height; a turn applies at once to the whole application and is
remembered through the same `NoSneakMain` listener. Its constants are `UnlockPage.TEXT_SIZE_LABEL` /
`TEXT_SIZE` / `TEXT_SIZE_RESET` (component names `UnlockPanel.TEXT_SIZE` / `TEXT_SIZE_RESET`);
`UnlockPanelTextSizeTest` builds a real `UnlockPanel`, turns the spinner, checks the look-and-feel
fonts follow and Reset returns to the base, and paints the screen with `-Drender.dir`.
`appearanceBlock(current, onTheme,
blocked)` is a static factory for `SettingsAppearanceBlockTest` (the combo's order and
preselection, the hand-over, the busy refusal, the size applied and reset against the
look-and-feel base); `AppPrefsAppearanceTest` pins `Theme.of` and the clamping,
`StartupLookAndFeelTest` the start-up order (the 13-point default, a size applied after the
theme surviving a switch, every `xlogistx.*` key present in dark with near-black dark values).
Renders: `RenderAll` with `-Dtheme=dark` in the scratchpad;
Light before/after pixel-identical on every page but Settings.

The **Assistant** block (2026-10-31, the maintainer: "the ai apis call sometimes they timeout
can we set the timeout as parameter in setting") is one row, **Reply timeout** — a `JSpinner`
(component name `SubjectPanel.REPLY_TIMEOUT`, 10 to 600 in steps of 10, a typed value commits
as soon as it is valid) with "seconds" after it — under a note in the Sync block's shape. Every
change is stored at once through `AppPrefs.aiTimeoutSeconds(int)` (per installation, not per
account: a timeout is about this machine's connection) and handed to the listener
`setOnAssistantTimeoutChange` holds, which `AppShell` binds to
`AssistantContext.setCallTimeoutSeconds`, so the next request of every provider uses it; at
start-up `AppShell` seeds the context from `AppPrefs.aiTimeoutSeconds()` (default 180 s since
2026-12-24, on the maintainer's instruction; it was 40 s, the http library's own limit). What happens on the wire is the assistant's business
(`ai-assistant/CLAUDE.md`, *A send has a reply timeout*): the context builds one shared http
client from the value and pushes it to every provider's endpoints; before 2026-10-31 zoxweb's
shared client gave no way to change its 40 s. `assistantBlock(seconds, IntConsumer)` is a static factory so
`SettingsAssistantBlockTest` (2) can build the block on its own: the spinner starts on the
value, reports a change in seconds, keeps the bounds and the step, and an out-of-range stored
value is clamped before the spinner sees it (`AppPrefs.clampAiTimeout`); with `-Drender.dir`
the test paints the block to `settings-assistant.png`. The OS preferences are never written by a test.

**Speech model (2026-11-27;** the maintainer, on the chat's microphone: "inside the setting the
user has to point to the model. The model could be URL or a file. If it's a file, you just
load it. If it's URL, you download it and put it somewhere where the application is"**).** The
Assistant block has a second part under the reply timeout (`addSpeechRows`): a note, a
**Speech model** field (a file path or a URL, 372 px), **Choose file** and **Apply**, and a
wrapped status line. Apply (also Enter in the field, and a picked file) runs
`SpeechInput.prepare` on a `SwingWorker`: a file must exist and is used where it is; a URL is
downloaded once into **`<store directory>/speech-models`** (2026-11-28; the maintainer: "they
should be downloaded where the user selects to put his no-sneak database and file" —
`AppContext.setSpeechModelsDirectory(AppPrefs.storeLocation())`, called by
`AppFrame.storeOpened` before the shell is built; `AppContext.speechBeside` builds the engine on
that folder and first moves in any `.bin` of `~/.xlogistx/s2t/models`, where the first day's
version downloaded, so nothing is fetched twice; `SpeechModelsDirectoryTest`, on temporary
folders only). It was `~/.xlogistx/s2t/models` at first (the folder beside the one the speech module
unpacks its DLLs into), the line reading *Downloading… 43 of 141 MB*. Only a source that
worked is stored (`AppPrefs.speechModel`, per installation; blank forgets it) and the line
then reads *Ready: ggml-base.en.bin (141 MB)*, the full path in its tooltip; a refusal is
shown in the danger colour and nothing is stored. **Where the platform has no speech engine the
rows are not built at all** (the maintainer: "it is also hidden in the setting as well");
the block is then the reply timeout alone. `AppContext.speech()` is the application's one `SpeechInput`:
`AppShell` hands it to the assistant's context and calls `use(AppPrefs.speechModel())` (no
download at start-up; a URL whose file is gone reads *Not on disk yet: Apply fetches it*),
and `AppFrame.windowClosing` closes it. `assistantBlock(seconds, onChange)` still builds the
block without these rows; the five-argument factory adds them. `SettingsSpeechModelTest` (3):
Apply with a file and with a missing one, the stored source and the absent rows, and with
`-Drender.dir` the block in both themes. Constants: `SettingsPage.SPEECH_*`.
**The model is picked from a list (same day, superseding the field and Apply above;** the
maintainer gave four whisper.cpp URLs: "use those options to download these models, and once
they're downloaded you put them in a specific directory and the user can select them … it's
basically like a get"**).** The rows are now a **Speech model** combo, the Language box,
**Download** and **Choose file**, and the status line. The combo (`SubjectPanel.speechChoices`,
entries are `SpeechChoice` records) lists *None*, the catalog (`SpeechInput.CATALOG`:
`ggml-base.en.bin`, `ggml-tiny.bin`, `ggml-base.bin`, `ggml-small.bin`, each as
*name · English only | multilingual · downloaded | N MB, not downloaded*), any other `.bin` found
in the models folder (*in the models folder*), and the stored source when it is none of those
(*your file*, or *not found*). Picking an entry whose file is on disk uses and stores it at once;
picking one that is not downloaded changes nothing — the status reads *Not downloaded yet: press
Download to fetch it into <folder>* — until **Download** has fetched it, after which it is in
use, stored, and the list is refilled. What is stored is still one source string: a catalog
model's URL (it resolves to its file in the models folder) or a file's path. The download is a
GET through OkHttp built by zoxweb's `OkHTTPCall.createOkHttpBuilder`, streamed to disk
(`SpeechInput.download`); `OkHTTPCall.send` itself reads a whole response into memory, too much
for a 466 MB model. **Since 2026-11-29 the download is `OkHTTPCall.send` itself**: zoxweb-core's
message config now takes an output stream and a `ProgressMonitor`, so the body is streamed to
the `.part` file by the call; the monitor hears the bytes written so far (a running sum, since
2026-11-30; no longer a delta) and the Settings worker shows it as is (`ai-assistant/CLAUDE.md` → the dictation bullet). **The line is a percentage and a size in its own unit since 2026-11-30** (the maintainer: "it's written in a very crooked way. What if the max is less than a megabyte?"): *Downloading… 37% of 141 MB* when the server announced the size, *Downloading… 512 KB* when it did not (`SubjectPanel.speechDownloadText`, zoxweb's `PercentConverter`; `sizeText` picks B, KB or MB from `Const.SizeInBytes`), refreshed when its text changes. Before, both numbers were whole megabytes (`>> 20`), so a download under one megabyte read *0 of 0 MB* from start to end; the *Ready: name (size)* line uses `sizeText` too (`SettingsSpeechModelTest.theDownloadLineShowsProgressForAFileOfAnySize`). The certificate check is never relaxed: where it fails the status says the
host's certificate is not trusted and to use a browser and Choose file. **That is the case on the
dev box with Avast's HTTPS scanning on** (its root is in the Windows store, not in Java's): the
real download of `ggml-tiny.bin` (77,691,713 bytes, 2.8 s, then loaded by the engine) was done
with `-Djavax.net.ssl.trustStoreType=Windows-ROOT` on the command line; with Java's own store it
was refused and left no file. `SettingsSpeechModelTest` (5) runs the list, the pick, the
download and the folder's own file against a local server.
**The default font is a composite (same day;** the maintainer, on Auto: "if the text is in
Arabic, you should be able to display it inside the prompt area"**).** `installLookAndFeel` puts
`FontUtils.getCompositeFont(FlatRobotoFont.FAMILY, PLAIN, 13)` under `defaultFont`, not
`new Font(...)`: Roboto has no Arabic glyphs and a font built by family name has no fallback
(`canDisplayUpTo` said 0 for an Arabic string), so the text was not drawn. FlatLaf's composite
draws Latin in Roboto as before and takes the rest from the system's fonts; the size and
`UIFontSize` are unchanged. It covers every page, not only the chat. A harness that installs the
look itself must use the same call (ai-assistant's `ChatPanelMicTest.arabicIsShownInThePrompt`
does, and paints the prompt and a bubble with `-Drender.dir`). Known and older than this change:
`UnlockPanelSignButtonTest.theOpenButtonKeepsOneSizeAsOpenAndAsCreate` passes alone and fails
(79 against 72) when run in one JVM after the other look-and-feel tests, with the old font too.
**Language** (same day; the maintainer: "add two options, auto and English … English is the
default one"): a combo under the model field, *English* and *Auto*, stored at once in
`AppPrefs.speechLanguage` (`en` / `auto`; anything else reads as English) and handed to
`SpeechInput.setLanguage` off the event thread; `AppShell` seeds it at start-up. The seven-argument
`assistantBlock` takes the language and its store; the five-argument one is English with nothing
stored. `SettingsSpeechModelTest.theLanguageIsEnglishByDefaultAndAutoIsStoredAndHandedToTheEngine`.

The **Profile** screen is itself a nested `CardStack` (`profileCards`, built by
`buildProfileArea`, a 480 px column like the Settings blocks) with a **profile** card and an
**editAddress** detail card. Re-laid out on 2026-10-27 in the Settings page's shape. The same day
gui-audio's `ListSection` description became a `WrapLabel` wrapped at the section's width (it was
a wrapping `JTextArea`: one line high until laid out once, and stretched by BoxLayout after).

- **Profile** (card key `profile`) — four blocks separated by rules, in the Settings page's
  shape (`blockNote` / `blockStatus`). **2026-11-14** ("the profile look and feel is not
  consistent"): `SubjectPanel.scroll` makes every panel inside a page's content paint no
  background, so Profile and Settings are white like the other pages' cards (the blocks were
  opaque and showed as a grey slab); gui-audio's `ListSection` paints no background and no
  box and puts its add button after the title; the four primary Save buttons of this panel
  (profile, address, password, API key) carry the white `save.svg` icon, the untinted
  `SaveIcon` being grey on the accent colour in the light theme. Then Settings ("do the
  same for the settings page"): `buildSettingsArea` adds its rules `width 504!` (480 + the
  block insets, Profile's rule width) and the Font size widget with `pad 0 -2 0 -2`, so it
  lines up with the Theme row. `PageHeadActionsTest` paints both pages whole
  (`page-<screen>-<theme>-tall.png`, a 1900-point window):
  - **Name** — a `FormPanel` (First name, Last name, Date of birth with the *yyyy-mm-dd* hint),
    the page's one primary button **Save changes** (`Session.saveProfile(...)`, name/DOB only;
    `populateProfile()` reads them back via `Session.loadProfile`) and a muted status line
    (*Saving…* / *Saved.*) in place of the old dialog.
  - **Password** (moved here from the API Keys page on 2026-11-04; the maintainer: "in the api
    key panel there the password panel it should be under profile") — a `ListSection` with no
    add button over the subject's one `CIPassword` (`passwordLabel`: *Password — set · last
    changed N days ago*) and the description that the vault password is a different one
    (`ProfilePage.PASSWORD`). The row's **Edit** (pencil) flips `profileCards` to the
    **changePassword** card (`buildChangePassword`, `PanelBuilder.detail` with a back arrow to
    the profile card): a `FormPanel` (current / new / confirm, all required, with a note that
    the vault password is changed outside the app; `NSAppUtil.PasswordEditor`) and the primary
    **Change password** → `Session.changePassword` via `BackgroundTask`, then back to the
    profile card and the row refreshed. The section still refreshes on the `credentials` event
    with the key list.
  - **Identifiers** — a `ListSection` bound to `Session.getAllPrincipalIDForLoggedInUser()`, with
    a description (the names you sign in with; deleting the current one moves the account to
    another). **+ Add identifier** prompts for a value → `Session.addIdentifier`; per-row
    **Remove** (trash icon) → `Session.removeIdentifier`. Both surface the thrown
    `SecurityException`'s message on failure.
  - **Addresses** — a `ListSection` bound to `Session.getAllAddresses()`, with a description
    (for your own records; nothing reads them). **+ Add address** opens the **editAddress** card
    blank; each row's **Edit** (pencil) opens it pre-filled; **Remove** (trash) confirms then
    `Session.deleteAddress`. The editAddress card (`buildEditAddress`, via `PanelBuilder.detail`
    for a back arrow) is a `FormPanel` — Label (hint *Home, Work…*) / Street / City /
    State-region / Postal code / a **Country** combo (from `DataConst.COUNTRIES`) — with a note
    that a label or a street is enough and the primary **Save address**: Add stores a fresh
    `NVGenericMap` via `Session.addAddress`, Edit mutates the selected map in place and persists
    via `Session.changeAddressDetails`. Save requires at least a **Label or Street** (blocks
    with a "Missing information" dialog otherwise).
- **Credentials** (card key `Credentials`; the sidebar's **API Keys** page). **A table page since
  2026-11-04** (the maintainer, after the Password row left it: "the api key panel it is still like
  the old look, make it standard like the rest of the application"), in the shape of the Probe
  groups and Scan history pages: the `PagePanel` frame (title, the description "Keys of
  third-party AI providers the assistant borrows, kept sealed under your account.", the one
  primary action **Add API key** in the head), a bar with a **search box** (label, description,
  provider, base URL; `KeyRow.matches`) and the **count** (*2 keys*, *1 of 2 keys*, *No API keys
  yet*), then a split card: on the left the keys **table** (`SubjectPanel.ApiKeyTableModel`, rows
  of `KeyRow`, columns from `NSAppUtil.ApiKeyColumn` — Label · Provider · Base URL (mono) · Scope
  · Description —, styled by gui-audio's `Tables`, sorted by label), on the right the detail stack
  `credentialCards` (since 2026-11-14 the selected key's Edit and Delete follow its label,
  header `[][][]push`, as in the probe and group panes; "do the same for the api keys page";
  `PageHeadActionsTest` stores a key, selects it and checks it): **howto** with nothing selected (what a key is for, *Add API key* and *Link
  it on the Providers page* as link buttons), **key** for the selected row (its label with **Edit**
  and **Delete** toolbar buttons, a `KeyValuePanel` of Description / Provider / Base URL / Scope /
  Auth / Kind / Secret — the secret is never shown here, the row says *Hidden here; Edit shows or
  copies it*) and **editAPI**, the editor below, which Edit and a double-click open; its back
  arrow returns to the selected key's detail. `reloadApiKeys()` reads the keys off the EDT
  (`BackgroundTask.run`; the session's metadata readers walk each key's property bag), rebuilds
  the table and keeps the selection by GUID; it runs on every auth change, on the `credentials`
  event (a key created or deleted from the assistant's Providers page) and after every add, save,
  rotate or delete here. The old two-column list of `ListSection`s, its *Select a key to edit it*
  placeholder and the `"list"` card are gone (`ApiKeysPage.PLACEHOLDER` / `KEYS_SECTION` deleted;
  `SEARCH`, `COUNT`, `TABLE`, `HOWTO_*`, `KEY_TITLE`, `EDIT`, `FACT_*`, `KIND_*` added).
  - **Add API key** (page head, and the how-to's link) opens the add dialog. The
    **Generate local** path is hidden, so the dialog opens on the **Add a third-party API key**
    form — `SubjectPanel.AddKeyForm`, a `FormPanel` 480 px wide with section headers `Key` /
    `Scope` / `Provider endpoint` (the render harness paints it through `newAddKeyForm()`):
    **Label** (required), **Description**, the **API key** (required) in a masked
    `JPasswordField` (reveal button), App ID / Domain ID (hint: both, or neither), a
    **Provider** editable combo (Claude / OpenAI / Gemini / Grok, or type your own), and a
    **Base URL**. On **Create key** it stores via `Session.storeAPIKey(label, description,
    domainID, appID, rawKey, provider, baseURI, authScheme, headerName, external)` with
    `external = true`; the AppID filters validate the optional domain/app-id pair (invalid →
    `SecurityException`), provider/baseURI go to the property bag, and the list refreshes.
    `storeAPIKey` enforces a non-blank key.
    **No key without the API key itself (2026-12-27;** the maintainer: "It should have a
    non-empty API key. Otherwise, it doesn't make sense to save something that doesn't
    exist"**).** The store always refused a blank key, but the dialog closed on *Create key*,
    showed a warning and lost everything typed. Now `onAddAPIKey` shows the dialog again with
    the answers kept and the reason in an `InlineMessage` under the form
    (`ApiKeysPage.ADD_MESSAGE`) until `SubjectPanel.addKeyProblem(label, key, appID, domainID)`
    returns null or the subject cancels: the API key first (empty or spaces only,
    `AccountText.KEY_NO_KEY`), then the label, then the App ID / Domain ID pair.
    `AccountText.KEY_MISSING` is gone. `AddApiKeyRulesTest` (2) pins the rule; the dialog
    itself was not opened in the running app. The Providers page's own key form already
    refused an empty key and keeps its fields.
  - The `editAPI` card (the same `FormPanel` sections as the add form since 2026-10-27, the secret with its Copy — wiped from the clipboard after 60 s, see *Hardening* — and Show buttons on one line, the primary **Save** beside **Delete**) is fully wired
    **Show/Hide** toggle (`VisibleIcon`/`InvisibleIcon`, re-masked on every open) and a **Copy**
    button; editable **Label** / **Description**, **App ID** / **Domain ID**, and **Provider**
    (its own editable `keyProvider` combo — **not** the add dialog's `inProvider`; see the
    review note below) / **Base URI** — all populated from the key on open. **Label and
    Description are required**. Saved via `Session.changeAPIDetails(key, label, description,
    domainID, appID, provider, baseURI, authScheme, headerName)` — App ID / Domain ID persist
    when both non-blank (re-validated through the AppID filters); `authScheme`/`headerName` are
    not on the form but round-trip unchanged from the stored key. **Delete** sits beside Save in
    the card's action row (and on every list row) and runs the same `onDeleteAPIKey`:
    `Session.deleteAPIKey` after a confirm, off the EDT, then refresh — and when the deleted key
    is the one the card is editing it clears `selectedKey`, blanks the revealed secret, and flips
    back to the list, so the card can't be left showing a row that no longer exists. **Rotate**
    (`Session.rotateAPIKey`, disabled for external keys) is wired but **commented out of the
    card** (`keyView.add(rotateKey)`) — read the `external`-flag hazard under
    *Hardening* before putting it back.

> **Icon buttons.** Actions render as `io.xlogistx.gui.IconUtil` SVG icons with tooltips, and the
> vocabulary is deliberately one-meaning-per-icon: **EditIcon** (pencil), **DeleteIcon** (trash),
> **RefreshIcon** (rotate/regenerate **only** — restore-from-backup uses **RollbackIcon**),
> **CopyIcon** → **CheckIcon** on success, **TextBoxIcon** (copy the command a scan ran with,
> beside the result's CopyIcon), **VisibleIcon/InvisibleIcon** (reveal, and as a pair
> they are the mask toggle), **VisibleIcon** alone = view/open a row, **NextIcon** = advance with
> this row (open chat, send to chat), **SearchIcon**, **BackIcon** (`PanelBuilder.detail`),
> **InfoIcon** (usage), **RunIcon** (run a scan), **AreaIcon** (define/redraw a capture area),
> **CancelIcon** (discards edits — distinct from BackIcon, which promises not to).
> Icon-only buttons come from **`GUIUtil.iconButton(Icon)`**, which sizes tight to the icon; the
> back arrow is **32×32**, action icons **16×16**. Primary/confirming buttons keep their text; the
> save-style ones (Save Changes, Change password, Save address) also carry a **SaveIcon**.
> `SVGIconButtonTest` (test sources) is a runnable visual check. The app-bundled
> `src/main/resources/icons/*.svg` files are no longer referenced and can be removed.

### `SubjectSecManagerPanel`
The `ACL` page (sidebar: Admin → Access control, super-admin only) — an admin view over the
access-control model (the UI front for zoxweb's `DomainSecurityManager`). Since 2026-10-24 its
five views are **tabs** of one `JTabbedPane` in a `PagePanel` card instead of a toggle column (since
2026-10-27 an enum `View implements GetDisplayName, GetDescription` names and explains them: title and
tooltip through a `ComponentRef` per tab, `view(View)`), each a header +
description + search bar + `JTable` (wrapped in a `JScrollPane`, with a trailing unlabeled
actions column reserved for per-row controls):

- **Subjects** — subjects and their principals, credentials, grants (Name, Primary principal, Owns).
- **Permissions** — permission definitions, scoped by AppID (Permission, Description).
- **Roles** — named bundles of permissions (Role, Description).
- **Role groups** — bundles of roles granted together (Role Group, Roles).
- **Grants** — permission/role/role-group grants bound to subjects (Subject, Grant Type, Granted).

All tables are empty `DefaultTableModel` stubs; search and the actions column are not wired.

> Scope: `SubjectPanel` manages **your own** account; `SubjectSecManagerPanel` is the **admin**
> view over all subjects/permissions/roles/grants.

### `ScanPanel`
The scanner pages — the front end for the `xlogistx-scan` scanning engine. Eight cards: the three the
sidebar routes to (`SECTION_SCAN` = Scan, `SECTION_HISTORY` = History, `SECTION_PROBES` = Probe
library, through `show(section)`) and five reached from within (a stored report, the probe editor,
the probe definition, and since 2026-11-01 the probe groups page and the group editor).
**Rebuilt on 2026-10-24 (Phase 3 of the redesign; board 2 of the canvas).** The pure half of the
scanner card, **`ui.scan.ProbeSelection`** (ticks → config, identity keys, `keysForNames`,
`portsPlaceholder`, the timeout and cancel messages, `existingByName`), was a package-private
nested class of this panel until 2026-11-01, when it moved out so `ProbeGroupModel` could share
one `keysForNames`; `ScanPanelTest` pins it as before.
Constructed as `new ScanPanel(ctx, assistantPanel::sendToChat)`; the second argument is a
`ScanPanel.ChatHandoff` — `(text, name, composerText)`, the assistant's three-argument
`sendToChat` since 2026-10-26 (a `BiConsumer` of content and name before) — so the panel can hand
a report, or a request, to the assistant without `no-sneak-app` reaching into it for anything else.

**Scan card.** A page header — titled `Screen.SCAN.getDisplayName()` since 2026-11-01 (it said
*New scan*; the maintainer: "under scan panel first you are calling it new scan, fix that") with
the page's one primary button, **New scan**, on its right (same day, same instruction: "I want to
create a new scan, create a button for it in the scan panel, I don't need to go back to the scan
history to do it, leave scan history as it is"): `newScan()` runs `form.reset()`, clears the
ticks and the chips, and `resultView.clear()`, so the next scan starts from nothing; it is
disabled while a scan runs, and it touches neither the history page (whose own *New scan*
button still navigates here) nor a stored report open on its card — then
**`ui.scan.ScanFormPanel`** over a **`ui.scan.ScanResultView`**.

- **The form generates the command, and the command refills the form.** Targets (whitespace
  separated; **Local networks**, a link at the right end of the Targets label since 2026-11-06,
  the maintainer: "add cidr block as helper in scan panel from `NetUtil.allV4CIDRBlocks()`" —
  a click reads this machine's IPv4 CIDR blocks off the EDT (zoxweb-core's
  `NetUtil.allV4CIDRBlocks`: the up, non-loopback interfaces' `network/prefix` entries, each
  once) and drops a menu of them under the link, mono, one item per block; a pick appends the
  block to the targets unless it is already one of them and the command follows as for typing
  (`ScanFormPanel.networksMenu` / `addTarget`, package-private for the test); no IPv4 interface
  is one disabled line, *No IPv4 network on this machine*; last, under a separator, **Refresh**
  (the maintainer, same evening: "add refresh button to local network, in case a network gets
  activated") reads the interfaces again and reopens the menu, so a VPN or a Wi-Fi that came up
  while the menu was open shows at once; and a failure to read the interfaces
  is said inline under the command (`NSAppUtil.ScanForm.NETWORKS*`;
  `ScanFormPanelTest.aLocalNetworkPickAppendsItToTheTargets`). The method is new in zoxweb-core
  the same day, so the app needs a zoxweb-core 2.4.0 jar installed from that source), Ports (a `-p` spec; empty = the ticked probes' declared ports, else the engine's
  default list — 2026-10-31, below), Name, the option boxes
  (Service detection `-sV`, Host discovery only `-sn`, Skip ping `-Pn`, Live hosts only
  `--up-only`, Open ports only `--open`), a `SegmentedControl` built from `NMapConfig.Timing.values()`
  for the `-T` template (the enum's display name is its `-T` token; `timing.selected(values())` gives
  the template back, 2026-10-26), Max in flight,
  Min RTT timeout, the probe chips, and the **Command** field. The command is the truth and the form
  a view over it: `toConfig()` parses the field (`NMap.parseCommand`) so flags the form has no
  control for — `-PR`, `--dns-servers`, `-sU` — survive, then lays the fields over it; every field
  change re-prints the command with **`NMap.formatCommand`** (core, same day; the inverse of
  `parseCommand`, pinned by `NMapFormatCommandTest`); every command edit re-parses into the fields,
  a guard stopping the echo. A command that does not parse shows the engine's reason inline under
  the field and leaves the fields alone; `--help` text is behind the ⓘ button. Picking a `-T`
  template resets Max in flight to the template's value; a template with one knob overridden prints
  as `-T5 --max-inflight 4096` (`Timing.closest`). `ScanFormPanelTest` (headless) pins the round
  trips. Enter in the command or the targets runs the scan. **Host discovery only and Ports are
  exclusive, last action wins** (2026-10-25, the maintainer's first run: `80,443` typed with the
  box ticked ran `-sn` and said 0 open ports with nothing explaining why): typing ports unticks the
  box; ticking the box with ports typed keeps the text and an inline note under the command says
  those ports are not scanned. Nothing is ever greyed: a first fix disabled the field under `-sn`
  and the maintainer read it as "I can no longer specify the port range". A parsed command is not
  typing: `-sn` in the command ticks the box and empties the field without unticking anything.
  **Discovered hosts only** (2026-11-10; the maintainer: "a check box for rerunning the scan on
  the discovered host, I don't want to execute host discovery again", then, on the first plan's
  `-Pn`: "you always check if the host is alive before you probe, that is mandatory, or we
  create targeted discovery of the list of hosts, whoever is alive we probe") is a box on its
  own line under the option flags. It is a form helper, not an engine flag, so it prints
  nothing of its own into the command: a tick replaces Targets with the hosts the result on the
  page found up (`ReportView.Report.discoveredTargets`, handed over by
  `ScanResultView.onReportChange` → `ScanFormPanel.setDiscoveredHosts`) and unticks Skip ping
  and Host discovery only, so the engine checks exactly those hosts again (its per-host
  discovery; a listed address is not swept) and scans and probes only the ones that answer — a
  host that went offline is reported down and gets no connection. An untick puts back the
  targets and the two boxes as they were, unless the targets were edited meanwhile, which then
  stand. The box is greyed with *No discovered host yet: run a scan first* until a result with
  a host up is on the page, and a new result unticks it (the targets then describe the scan
  that just ran). `ScanFormPanelTest.discoveredHostsOnlySwapsTheTargetsAndKeepsDiscoveryOn`.
  **Two cards (2026-11-10, the maintainer: "group target, Local networks, port and Name in a
  panel by itself and add clear target").** The form is no longer one bordered card: it is a
  transparent column of two (`ScanFormPanel.card`, `ScanForm.TARGET_CARD` / `SETUP_CARD`) —
  Targets, Ports and Name in the first, everything else in the second. Beside *Local networks*
  a **Clear** link (`ScanForm.TARGETS_CLEAR`, `clearTargets()`) empties the targets, unticks
  Discovered hosts only, re-prints the command without targets and shows no error (Run still
  refuses an empty Targets); `ScanFormPanelTest.clearEmptiesTheTargetsAndKeepsTheRest`.
  **An unnamed scan's name** (`ScanPanel.defaultName`, same day): its targets when there
  are three or fewer, *first and N more* beyond that — the name is the result's title and
  the history row, and a rerun on the discovered hosts must not print every address there.
  A name is **at most 30 characters** (`ScanFormPanel.NAME_MAX`): the Name field is capped
  with gui-audio's `GUIUtil.limitLength`, and `defaultName` cuts what it makes up.
  **Run reads everything at the press** (2026-11-10; the maintainer: "whenever I hit scan
  button read all the parameters and run the scan accordingly"): `ScanPanel.prepareRun`
  returns a `RunRequest` (the config, the command and probe names the report records, the
  name) from `ScanFormPanel.toRunConfig` — the command and every field as they stand, a
  command that does not parse refused rather than dropped — and the ticks; `applyTo` clears
  any `--probes` the command carried, so the chips alone decide; the worker then resolves
  the ticks against `Session.getAllProbes()` again before it scans. *Scan again* clears the
  Scan page's result. `ScanRunReadsTheFormTest` drives it on a real store.
  **Help, Run scan and Stop are on the Command label's line** (2026-11-11; the maintainer:
  "next to command move info, run scan and stop"): Command · Help · Run scan · Stop · the
  hint, Copy at the right end; the command area has the row under it to itself. This
  supersedes "sit at the top of its row" / "right beside the command" below.
  **Match is under the options** (same day; "Match section put under options"): the Match
  label and its First / All segment are a line of the options block, under Discovered hosts
  only; the Probes head carries only its label (supersedes "beside the Probes label" below).
  **Copy follows Stop** on the Command line (it was at the line's right end), and the page
  head's **New scan** is on the left, right after the title block (`[][]push`; "move copy
  next to stop, and NewScan to the left"). The history page's New scan is unchanged.
  **Neither text area has a fixed width** (same day; "the 2 text area remove length
  limitation and make their resize natural"): the 80-column Command and the `sgx targets`
  size group are gone, both areas are `growx, wmin 0` and follow the card (supersedes the
  "fixed 80 characters wide" / size-group text below). Name and Ports stay 20 columns.
  **Discovered hosts only is enforced at Run** (same day; "when I check the box and click
  scan it should always be validated"): `toRunConfig` calls `applyDiscovered()` while the box
  is ticked — targets = the discovered hosts, Skip ping and Host discovery only off, the
  command re-printed — so targets or a command edited after the tick are overruled; and
  `setDiscoveredHosts` keeps the tick over a new result that has hosts, the targets
  following the new list (it unticks only when no host is left; this supersedes "a new
  result unticks it" below). `ScanFormPanelTest.discoveredHostsOnlySwapsTheTargetsAndKeepsDiscoveryOn`.
  **Discovered hosts + ticked probes = those probes on their ports** (same day; the
  maintainer: "you only scan the selected ones and the associated ports, unless the ports
  are set specifically"). The engine rule was already that (`NMapScanner.resolvePorts`), but
  the history bar's discovered rerun replaced the ticks with the stored scan's probes, and a
  host discovery stores none: the chips vanished and the run was the default 1-1024 on every
  host, unprobed. `loadRerun(scan, command, keepTicksWhenNoneSaved)` now keeps the page's
  ticks when the rerun is on discovered hosts and the stored scan has no probes; a plain
  *Scan again* still loads the scan as it was defined.
  `ScanRunReadsTheFormTest.discoveredHostsWithProbesScanOnlyTheProbesAndTheirPorts` pins the
  rule through both boxes, and that typed ports win. **`LiveDiscoveredRerunTest`** (opt-in:
  runs only with the environment variable `LIVE_SCAN_TARGET`, e.g. `127.0.0.1`) drives the
  real pages, the real Run button and the real engine on a throw-away store: a host
  discovery, probes ticked, the history bar's discovered rerun, Run; it prints each run's
  command, probes, duration and open ports. Run on 127.0.0.1 on 2026-11-11: 18 probes ticked,
  18 reached the engine, no 1-1024 warning. The run logging added that day to find a slow scan (`SCAN RUN` / `SCAN TIMING` / `SCAN
  DONE` console lines) was **removed the same day** on the maintainer's instruction once the
  cause was known: `https-scan` takes 48 s on one host of his, a Pi Zero W.
  from (IntelliJ's Run window).
  **Targets is a text area** (same day; the maintainer, on the one-line field holding a
  discovered list: "the text field is ugly and confusing … change target text field to text
  area, if you need to create the widget create it under xlogistx-gui-audio … call it
  TextAreaWidget"): gui-audio's `TextAreaWidget(3)` — three wrapping rows in the mono face that
  scroll, so the card keeps its height with 60 addresses — over the card's full width, with
  Ports and Name on a row beneath it. Enter still runs the scan, Shift+Enter breaks the line,
  and a line break separates targets like a space (the split was always on whitespace). A
  muted count sits before the links (`ScanForm.TARGETS_COUNT`: *1 target*, *60 targets*,
  nothing when empty; a range or a block counts as one). `targetsField()` hands the tests the
  widget. The app needs the gui-audio jar installed from io-xlogistx with the widget in it.
  **The card's head is one line** (last that day; the maintainer: "next to Targets put the
  following: Targets, Name (optional) [name text field], Ports [ports text field], Local
  Network, Clear"): the Targets label and its count, the Name label and field, the Ports label
  and field, then the *Local networks* and *Clear* links; the targets area fills the width
  under it and the hint sits below. The Ports-and-Name row beneath the area is gone. The Name
  and Ports fields are a **fixed 20 characters wide** (15 at first; "make text field of fixed size 15
  character", then "make the name and ports fields 20 characters"; `setColumns(20)`, no grow); longer text scrolls inside the field.
  **The Command field is a `TextAreaWidget` too** (same day; "make command textarea as
  well"): two wrapping rows that scroll, so a long target list no longer runs off one line;
  Enter still runs the scan, Shift+Enter breaks the line (`NMap.parseCommand` splits on any
  whitespace), and Help / Run scan / Stop sit at the top of its row. Both areas carry a
  tooltip (`TARGETS_FIELD` / `COMMAND_FIELD` descriptions: what goes in, Enter runs,
  Shift+Enter breaks the line); neither field had one before. Both areas are a **fixed 80
  characters wide** ("fix the length of the scroll area to 80 char": `getTextArea().setColumns(80)`,
  `wmax pref`, no grow), so they no longer stretch with the card and Help / Run scan / Stop sit
  right beside the command. **Then the Targets area alone** became exactly as wide as the head
  line above it ("make the target text area equal to the length of the Targets line above
  it"): head and area share a MigLayout size group (`sgx targets`), the head's width winning;
  the Command area stays at 80 characters.
- **The ticked probes are a read-only area, not chips** (2026-11-25; the maintainer: "when I
  select too many probes … it's taking a lot of space in the GUI … replace it with a small
  read-only text area … inside the selection I want to do unselect all"). The `ChipPanel`
  in the form's probe slot is replaced by a small panel `ScanPanel` builds: the *Add probe*
  button and a muted count (*1 probe*, *18 probes*, nothing when none) on one line, and under
  it gui-audio's `TextAreaWidget(2)`, not editable, mono, listing the ticked probes' names
  comma separated in catalog order (`probeArea`, `probeCount`, `addProbe`;
  `ScanPage.PROBES_AREA` / `PROBES_COUNT` / `ADD_PROBE`; `PROBES_EMPTY` is gone, its text is
  the area's placeholder, *none · no probing*). Two rows that scroll, so the form keeps its
  height with every probe ticked. There is no × per probe any more: a probe is unticked in
  the popup, which opens under the button and has an **Unselect all** item right under *All*
  (`ProbeMenu.NONE`, `untickAllProbes()`; a check item that never stays ticked, so the popup
  stays open; greyed with nothing ticked). `refreshProbeChips` kept its name and now fills
  the area. `ScanProbeAreaTest` (a real store, both themes): the names listed, read-only, the
  height unchanged with all 18 ticked, every tick in the run, Unselect all = no probing; with
  `-Drender.dir` it paints the page. The popup item itself was not clicked in the running
  app. Everything below that says "chips" describes these ticks.
- **The Add probe popup is multi-select** (2026-11-10; "when I select a probe make it multi
  select"): a click on a check item (a probe, *All*, a group) leaves the popup open
  (`CheckBoxMenuItem.doNotCloseOnMouseClick`, `ScanPanel.stayOpen`) and every other item
  re-reads its tick (`probeTicked`); it closes on a click outside, Escape or *Save ticked as
  group*. Not yet clicked through in the running app.
- **Probes are chips, not checkboxes.** *Add probe* opens a popup with a check item per probe
  (one section with an *All* since 2026-11-02, the tooltip service · ports); ticked probes
  show as chips (`ChipPanel`) and a chip's × unticks it. The
  ticks are still `tickedProbes`, keyed by the stored row's identity (`s:<guid>`; the `b:<name>`
  keys went with the bundled source on 2026-11-02), still applied to the
  parsed config by `ProbeSelection.applyTo` — never spliced into the command, and with the
  engine's bundled catalog switched off (`NMapConfig.bundledCatalog`), so the run is exactly the ticks. **The ticks are the
  only source of probing (maintainer, 2026-10-26): no chip, no probing.** `applyTo` with an empty
  selection sets `probeScan` false and clears any `--probes` the command carried (a bare `-sV`
  would otherwise run the engine's whole catalog); a non-empty one implies `-sV` and names the
  set. **Chips decide the ports when the Ports field is empty (2026-10-31, the maintainer: "if
  the ports are not set and probes were selected we scan the probe default port per probe; if
  ports were defined all the ports are scanned with probes").** The rule is the engine's
  (`NMapScanner.resolvePorts`: typed ports win, else the named probes' declared ports, else
  1-1024 — `io-xlogistx/xlogistx-scan/CLAUDE.md`, *The scan pipeline*); the form only says so:
  `refreshProbeChips` sets the Ports field's **placeholder** to
  `ProbeSelection.portsPlaceholder(tickedDefinitions())` — `22,443,2222,8443 (ticked probes)`,
  `U:53 (ticked probes)` for a UDP probe, back to `ScanFormPanel.PORTS_DEFAULT_HINT` with no
  chip or chips that declare no port — through `ScanFormPanel.setPortsPlaceholder`, which also
  puts the full text in the field's tooltip (the field is narrow). Beside the Probes label a
  **Match** segment (`NMapConfig.ProbeMatch.values()`, *First* / *All*, tooltips from the enum)
  is `--probe-match`: first, the default, prints nothing; all prints `--probe-match all` into the
  command, and the command sets the segment back. `ScanPanelTest.thePortsPlaceholderNamesTheTickedProbesPorts`
  and `ScanFormPanelTest.theMatchSegmentFollowsTheCommandBothWays` / `thePortsPlaceholderIsSetByTheOwner`
  pin it. The *Service detection* box mirrors the chips both ways (`refreshProbeChips`) and is the
  all / none shortcut when the user clicks it: a tick with no chips ticks every probe (`tickAllProbes`, through `ScanFormPanel.onServiceDetectionToggled`, which programmatic
  `setServiceDetection` does not fire), an untick clears them. The empty chip strip says so. The
  engine side of the rule is in `NMapScanner.buildChecker`: a requested set that matches nothing
  now probes nothing (null checker, warning *nothing probed*) instead of falling back to all.
  `ScanPanelTest.noTicksMeanNoProbingWhateverTheCommandSays` / `allTickedNamesEveryProbe` and
  core `ExtraProbeCatalogTest.onlyUnknownNamesProbeNothing` pin it.
- **Run.** `onRun` builds `form.toConfig()`, applies the ticks, and records as the report's `command`
  the field's text (or the config's print when the field was empty). Invalid input is an inline
  message, not a dialog. The worker is `runScan` as before (wait budget, Stop through the handle, a
  partial report on cancel). The outcome goes to `resultView.setReport(name, json, stopped, saved)`:
  a stopped scan shows its partial report with a *stopped · not saved* badge and the reason inline;
  a completed one shows *not saved* until the store insert lands (`BackgroundTask.runCatching`,
  off the EDT), then `markSaved(true)` and the history list reloads. The departed-subject rule is
  unchanged: a scan whose subject signed out is not saved.
- **The compact form (2026-12-06).** The maintainer: "if you're running this on a laptop with
  a small screen, the result is on the bottom … rearrange the screen so all the parameters on
  the top are all the same. We're just gonna use the real estate in a better way so we can
  have more for the result." **Where the notes above describe two cards, a hint line, labels
  above fields or a subtitle, read this instead; no parameter was removed or renamed.**
  - *One card* (`ScanFormPanel.formCard`, 12/16 insets) holding two transparent sections that
    keep the names `TARGET_CARD` and `SETUP_CARD`.
  - *Lines that wrap* (`wrapLine()` = gui-audio's `WrapLayout`; `group(…)` keeps a label and
    its field together): Targets · count · Name · Ports · Local networks · Clear · the hint;
    then the targets area, **two rows**; then Options with the five flags and Discovered hosts
    only; then Match · Timing · Max in flight · Min RTT, each label left of its control.
  - *Probes and Command side by side* under a rule, one grid so the two lines and the two
    areas are level. `ScanPanel` hands the form its Add probe line and its area separately
    (`setProbeControl(line, area)`) and puts the form's `getProbesLabel()` on that line. The
    command hint is the Command label's tooltip.
  - *The page:* title, New scan and the link on one line; the subtitle is the title's tooltip;
    insets `12 24 16 24`, 10 between blocks. **The form never shrinks** (`shrinky 0`; the
    result has `hmin 0`): on a short page MigLayout shared the shortage over every row and cut
    the form's last line.
  - *The message* (`InlineMessage`) sits under the card and takes its line only while it says
    something.
  - *Hide parameters / Show parameters* (`ScanPage.PARAMETERS` / `PARAMETERS_SHOW`, a link
    after New scan; `ScanPanel.showParameters`, `ScanFormPanel.setParametersVisible`): folds
    the form to one line, `FOLDED_BAR`, with Run scan, Stop (the same two buttons, moved) and
    the command in a read-only field. Run reads the same fields either way. Nothing folds by
    itself, and New scan and every sign-in show the whole form (`resetPanel`).
  - *Checked:* `ProbeLibraryHeadTest` renders the page at 1300, 1000 and 900 wide in both
    themes, and on a 1336 × 696 page (what a 1536 × 864 screen leaves) asserts the form is at
    most 300 high, the hosts table starts by 450, folding gives the result 150 more, and Min
    RTT stays visible when its line wraps. Measured there: the hosts table starts at 440 of
    696 open and about 217 folded; before, the form alone was about 530 high.
- **New scan's room (2026-12-20).** The maintainer, after the chat's New chat: "do the same
  for the New scan button". The layout never cut either New scan button (`ProbeLibraryHeadTest`,
  1400 to 420 points wide, and now text sizes 10, 18 and 24 on the Scan page). What
  `ButtonTextNotClippedTest.aButtonsTextFitsOnAScaledScreen` reproduced: a button asks for
  exactly its text's width, and the same text measured at a screen scale of 125 % to 300 % is
  up to 6 points wider than at 100 %, so a button measured at one scale and drawn at another
  reads *New s...* (819 cases per theme over text sizes 8 to 32, none with 6 points to spare).
  - *The buttons*: the Scan page's and the Scan history page's New scan are added with
    `ScanPanel.TEXT_ROOM` (`w pref+8, wmin pref+8`; MigLayout's points, so the room grows
    with the text size).
  - *The window*: `NoSneakMain.AppFrame` listens to its `graphicsConfiguration` property (the
    window moved to a screen with another scale, or the scale changed) and marks every
    component for layout again (`invalidateAll`), hidden pages included; Swing does not do
    that for lightweight components by itself. This is the part that covers every other
    button.
  - **Not confirmed:** that this is what the maintainer saw; a headless test cannot change a
    screen's scale, so the listener itself has no test. Seen in the same renders and not
    fixed: the history's action bar passes the page's edge at 420 points at text size 18.
- **The Command line wraps (2026-12-20).** The maintainer: "fix the Stop and Copy buttons on
  the Command line". At text size 18 and a 1000-point page the line (Command, Help, Run scan,
  Stop, Copy) was wider than its half of the card: Stop was cut and Copy was not shown. The
  line is now a `wrapLine()` of whole pieces (`ScanFormPanel.piece`, each never narrower than
  it asks), so what does not fit takes a second line; at the usual size it is one line as
  before. Run scan and Stop sit in `runSlot` / `stopSlot`, which the folded bar borrows them
  from and gives them back to. `ProbeLibraryHeadTest` checks Run scan, Stop and Copy whole and
  inside the card at text sizes 10, 18 and 24, at 1300, 1000 and 900 points, in both themes
  (`scan-command-<theme>-size<n>-<width>.png`). Not looked at in the running app.
- **The result's head (2026-12-06).** The maintainer: "put the command in a read-only text box
  … it will not wrap. It will have fixed size, and the user could click on it and move the
  cursor forward, so it doesn't shrink. And all the buttons after it, you make them left
  aligned." The command (with the time and the duration) is a read-only `JTextField` of
  `ScanResultView.META_COLUMNS` (40) characters, shown from its beginning, its whole text as
  the tooltip; a long command scrolls inside it and can be selected. It was a label that gave
  way and cut the text with dots. The head is gui-audio's `WrapLayout`, everything from the
  left at its own width: name, command, badge, counts, *Scan again*, Copy, *Send to
  assistant*; in a window too narrow for one line the last pieces take a second line.
  `ScanResultHeadTest` lays it out at 1300 and 620 points with a short and a long command
  (`NOSNEAK_RENDER_DIR` or `-Dnosneak.render.dir` makes it write the pictures).
- **Selected hosts as targets (2026-12-18).** The maintainer: "I want to be able to select
  like some hosts from that list … put them as the discovery host for the next scan", then
  "we should give option, add or replace", the same from the history. The Hosts table is
  multi-select; the detail pane shows the last host clicked (`selectedHost` reads the lead
  row). Two buttons follow the tabs on their line, from the left ("move the two target buttons to the left of the tab line"; Hosts / Services / Raw JSON; FlatLaf's
  `JTabbedPane.trailingComponent`, so they take no height: in the head they made a second
  line and `ProbeLibraryHeadTest` caught the hosts table starting 12 points lower), **Replace targets** and **Add to targets**
  (`ScanResult.TARGETS_REPLACE` / `TARGETS_ADD`), shown once `ScanResultView.onUseTargets`
  gives them an action and enabled while a host is selected; they hand over
  `selectedAddresses()`, in the table's order, a down host included (the run checks it).
  `ScanPanel.useTargets` is that action for both views (the Scan page's result and a stored
  report): it shows the whole form, calls `ScanFormPanel.useTargets(hosts, replace)`, says
  what was done under the command (`ScanText.TARGETS_REPLACED` / `TARGETS_ADDED`) and shows
  the Scan page. The form replaces the targets or adds each host once, unselects
  *Discovered hosts only* (Run would put every discovered host back) and Skip ping (each
  host is checked alive first), and leaves the probes, ports, name and every other option;
  the command follows. Nothing runs. `ScanResultTargetsTest` (3: the buttons and the detail
  pane, the form's replace and add, the buttons on the tabs' line at 1300 and 700 points in both themes;
  `NOSNEAK_RENDER_DIR` writes `result-targets-*.png`). `ScanPanel.useTargets` itself and a
  click in the running app were not exercised.
- **The result as tables.** `ScanResultView` parses the JSON with **`ui.scan.ReportView`** (pure;
  `ReportViewTest` reads a hand-written sample and a report the engine itself rendered; since
  2026-10-31 a port's `identifications` — one `probe · service version` per entry of the JSON's
  `probes` list under `--probe-match all`, empty otherwise, `everyIdentificationOfAPortIsListed` —
  and the host detail pane lists them in an **Identifications** block when a port has more than
  one): header with
  name, command, time, duration, the state badge, the four counts (hosts up, open ports, TLS
  endpoints, PQC ready), Copy (the raw JSON) and Send to assistant; then **Hosts** (address and
  hostname, the MAC's **vendor** when the engine named it — the report's `macVendor`, 2026-10-25,
  blank otherwise; the detail pane has a **Network adapter** block (2026-10-26) with MAC and
  Vendor rows when a MAC was learnt —, status, open count,
  services, the worst TLS endpoint's version · key exchange, and the
  **posture** — the engine's own letter from the port's `grade` field, with *Hybrid PQC* /
  *Classical* / *Not ready* from `pqc`, coloured by tone; selecting a row fills the detail pane:
  ports with version · probe, the worst TLS port's protocol / key exchange / cipher / certificate /
  chain / groups offered, and the verdict in words from the PQC status, the trust verdict and the
  engine's advisories — since 2026-12-07 the port's `grade` is an object (`letter`,
  `trust-verdict`, `advisories` as a list) and `ReportView.port` reads that, falling back to the
  one-line text of a report saved earlier; `ReportViewTest.theGradeIsReadAsFieldsAndAsTheOlderOneLine`
  and `readsTheGradeTheEngineRendersForATlsPort`), **Services** (every open port flat) and **Raw JSON** — the three are the
  enum `NSAppUtil.ScanResultTab` (2026-10-27, in `NSAppUtil` since 2026-11-01): title and tooltip through a `ComponentRef` per tab,
  `tab(Tab)` hands the content back. Nothing here grades:
  `grade.Grade` in the core wrote the letter per port; the view only picks the worst per host.
- **Open SSH (2026-11-30).** "If one of the scans has an SSH port open, I want to be able to run
  it using JSSH … start a connection for the SSH that contains the port and host." A host the
  scan found an SSH port on has an **Open SSH** button after its address in the detail pane
  (`HostDetail.SSH_OPEN`; a menu of the ports, `22/tcp`, when it has several), and a double-click
  on an SSH row of the pane's Ports table or of the Services tab does the same. A host without
  one is offered nothing. An SSH port is `ReportView.Port.isSsh()`: an **open TCP port whose
  `service` is `ssh`** — the name the ssh probe gave it on whatever port it answered, or the
  engine's well-known name for port 22 when nothing was probed (so SSH on an unusual port needs
  the probe); `Host.sshPorts()` lists them. The view knows no SSH client: `ScanPanel` gives both
  views a launcher (`ScanResultView.onOpenSsh`), **`io.xlogistx.jssh.JSSHMain::open`** — JSSH, the
  maintainer's Swing SSH client (the `sshclient` project, artifact `io.xlogistx:jssh`, a
  dependency of this module; install it from that project first). It shows JSSH's one window
  and its Connect dialog filled with the host's address and the port the scan detected; the
  subject types their own credentials there. NoSneak passes no user name, holds no credential
  and starts no connection by itself: host keys and profiles are JSSH's own (`~/.jssh`). The
  frame closes JSSH and its sessions on **sign out** and on exit (`JSSHMain.close()` in
  `NoSneakMain.AppFrame`); closing the JSSH window never ends NoSneak. It works on a stored
  report too. `ReportViewTest.theSshPortsOfAHostAreTheOpenOnesReportedAsSsh`,
  `ScanResultViewSshTest` (a recording launcher, so no window opens). **Tools → SSH** (same
  day, "from the menu item, like tools and SSH there, so we can start it directly … on the
  fly"): a **Tools** menu between View and Help whose **SSH** item opens JSSH's window with no
  host chosen (`JSSHMain.open()`), for a connection to any host; `MenuBar.TOOLS` /
  `TOOLS_SSH`, `MenuBarFactory.sshLauncher`, `MenuBarToolsSshTest`. **Since 2026-12-02 every
  JSSH call goes through its controller** (`JSSHMain.controller()`, an
  `io.xlogistx.jssh.control.SSHClientController`; jssh 1.3.10 since 2026-12-04): `open(host, port, null)` from
  both result views, `open()` from Tools → SSH, `close()` on sign out and on exit. The
  behaviour is the same as before; the static `JSSHMain.open` / `close` are no longer called
  from this module. It is step 1 of the SSH control plan
  (https://claude.ai/artifact/Qpqfxm4TgftdijDjARZjL3); scripts and SSH logins are not built.

**History / stored report (Phase 4, same day; board 3).** A `JTable` over
`Session.getAllScanResults()` — Scan (name), Command (mono, muted), When, Hosts up, Open ports —
sorted newest first, a search box that filters every column (`RowFilter`), a count label, and a
toolbar acting on the selected row: View, Scan again, Copy command, Copy result, Send to
assistant, Delete (confirmed). **The table is multi-select** (2026-10-25): with several rows
selected the single-row actions grey out and Delete reads *Delete N*, confirms once and removes
them all (`Session.deleteScanResults`); `selectedHistoryRow()` is null unless exactly one row is
selected. And **Delete all** (2026-10-25), enabled whenever the list has
rows rather than by the selection: after a confirm naming the count, `Session.deleteAllScanResults()`
deletes every projected row through the subject view (so only this subject's scans go) and the
list reloads empty (`SessionScanHistoryTest`). Double-click views. **Scan again** (2026-10-25, asked for during
the run-through; also a header button on the stored report's view, `ScanResultView.onRerun`)
puts the report's saved `command`, `probes` (names mapped back to ticks by
`ProbeSelection.keysForNames` among the subject's rows, deleted ones dropped) and name
into the New scan form and navigates there; nothing runs until Run is pressed, so the command can
be adjusted first. **Discovered hosts only** (2026-11-10), a box beside Scan again on the bar,
enabled with one row selected: ticked, Scan again re-reads the stored report off the EDT (a row
carries no content), takes the hosts it found up and loads
`ProbeSelection.rerunCommand(command, hosts)` — those hosts as the targets, host discovery on
(a `-Pn` dropped), a discovery-only `-sn` dropped so the ports are scanned, everything else
kept — with the saved probes and name; a report with no host up says so and loads nothing. The
stored report's own Scan again button loads the scan as it was defined. The bar's search box
now gives way first in a narrow window (120 to 260 px), since the box made the bar wider.
`ScanRerunDiscoveredTest` drives both boxes on a real store and, with `-Drender.dir` or the
environment variable `RENDER_DIR` (`RENDER_WIDTH` for the width), paints both pages in each
theme; `ScanPanelTest.aRerunOnDiscoveredHostsKeepsDiscoveryOnAndTheRestOfTheCommand` and
`ReportViewTest.theDiscoveredTargetsAreTheUpHostsAddresses` pin the two pure rules. be adjusted first. A report without a `command` property falls back to its description cut before
the `· probes:` suffix. Rows are still projections re-fetched by GUID before their
content is read; the two counts come from the `hostsUp` / `openPorts` properties a run now records
on the `ReportContent` (parsed from the report at save time), so older rows show a dash. *View*
opens the stored report in a second `ScanResultView` with a *Back to history* link — the same
tables as a fresh run. `showResult(name, json)` feeds the scanner page a report from outside
(renders, tests).

**Probe library (2026-10-26, on the maintainer's instruction).** `buildProbePanel` is the same
shape as the history page: a head (title, *Write with the assistant*, the primary *New probe*;
since 2026-11-12 the two buttons sit **on the left, on the title's line**, the subtitle on the
line under them, and each has `wmin pref` so a narrow window never cuts its text — the
maintainer: "move write with assistant and New Probe to the left and make sure the New probe
button does not shrink"; the Probe groups and Scan history pages have the same head since
that day; `ProbeLibraryHeadTest` checks the three, and the Scan history **action bar**,
which since then is one `WrapLayout` panel: beside the search while it fits (at the right
until 2026-11-14, left-aligned after the count since: "push all the controls buttons from
view to delete all left aligned"),
on the line under it and wrapping when it does not — a resize listener on the bar swaps
the MigLayout constraint; the pages on gui-audio's `PagePanel` — Chat, Capture, Skills,
Providers, API Keys and their forms — got the same head from `PagePanel` itself,
`PageHeadActionsTest`; the Scan page's own head follows the same shape since then, *New
scan* on the title's line; same day the Scan form's five option flags became wrapping
pieces, `ScanFormPanel.flag` in a `WrapLayout`, its Help icon is tinted with
`UITokens.text()`, and the group editor's checklist row shrinks before Save / Cancel), a
bar (search, the count, *Restore bundled probes*, *Probe groups manager*, *Probe definition*; the
three buttons follow the count on the left since 2026-11-14, they were at the right end), and a split
card — left a table on `ui/scan/ProbeLibraryModel` (rows = the subject's probes, every one of
them theirs since 2026-11-02, below; columns Name · Service · Ports · Transport · Priority · Origin,
Origin a `BadgeLabel` *bundled copy* / *mine* from the row's `origin` property, sorted by
priority then name as the engine orders its catalog; `ProbeLibraryModel.matches` is the row filter:
a query against name, service, description and exact port), right a detail
`CardStack`: **howto** with nothing selected (what a probe is, and the three ways to add one as
link buttons: edit any probe, write with the assistant, new probe) and **probe** for a
selected row (the name with *Edit* and a confirmed *Delete* on the same header row, directly
after the name since 2026-11-14, the group detail pane the same; moved from
under the JSON to the top on 2026-10-30 because a reader looks for them beside the name — then a
`KeyValuePanel` of its facts — Description, service, transport, ports, priority, port-scoped,
watchdog, states and start, origin — and the JSON read-only in the mono font; double-click
edits). `reloadProbes()` (public, for the render harness) reads the subject's rows off the EDT
and parses each once into `libraryRows`, which the popup, the chips and the Ports placeholder
read too. A probe whose JSON no longer parses keeps its row with the loader's reason in the
detail pane. The selection survives a reload by name.

**One probe source (2026-11-02, `PLAN-single-probe-source.md`; the maintainer: "convert the
bundled at startup time as user probe, it is a one time setup").** Until then a probe had two
sources — the 18 bundled files on core's classpath, read-only, keyed `b:<name>`, and the
subject's `ProbeType` rows, keyed `s:<guid>` — with a stored probe shadowing a bundled one of
the same name. Now there is one: at a subject's **first login** `Session.seedBundledProbes(false)`
copies every bundled definition they do not have, by name, into their own rows (the definition's
name and description, the file's JSON as the content, the property `origin=bundled` —
`ProbeSelection.markBundledCopy`) and writes the marker `probes-seeded` (the day) on the
subject identifier's property bag, where the profile fields live; it runs inside
`loginUsernamePassword`, before the `authenticated` event, so every listener already sees the
copies, and a failure is printed and does not stop the login (the marker stays unset, the next
login tries again). It is a one-time copy, **not** a start-up sync: a later login copies nothing,
a deleted probe stays deleted, and a bundled probe fixed in a later version does not reach a
seeded subject — by the maintainer's decision. The one escape hatch is **Restore bundled
probes** on the library bar (`seedBundledProbes(true)`): the marker is ignored, every bundled
name the subject no longer has comes back, nothing they changed is touched, and a dialog says how
many. No new entity and no new param: the origin and the marker are property-bag entries. What
changed with it: the `b:` keys, the All / Bundled / Mine segment (`NSAppUtil.ProbeLibraryFilter`),
*Copy to my probes*, the editor's shadow note and the *bundled* / *mine* badges on a group's
members are gone; every library row has *Edit* and *Delete*; the popup and the group editor's
checklist have one PROBES section; the engine is handed exactly the ticked definitions with its
bundled catalog switched off (`ProbeSelection.applyTo` → `NMapConfig.bundledCatalog(false)`,
set in code like `extraProbes`, never printed into or parsed from the command, so
`formatCommand` / `parseCommand` and the CLI are untouched — `io-xlogistx/xlogistx-scan/CLAUDE.md`, *Engine
reference*). **A probe's name is unique among the subject's rows** (the engine's catalog, a
group's members and a report's `probes` all know a probe by its name): `probeToSave` refuses to
rename a stored row to a name another row holds (`ProbeSelection.nameTaken`; *A probe of yours
already has the name "x"*, inline and in the dialog), while a new draft whose name exists still
updates that row, as the assistant's *Save as probe* relies on; and **a rename follows into the
groups** (`ProbeGroupModel.renamed`, saved off the EDT with the probe, then `reloadProbeGroups`).
**A name must already be lower-case and trimmed** (later that day the maintainer renamed the
entity `ProbeContent` → `ProbeType`, param `content` → `definition`, table `probe_type`, and
its `setName` now lower-cases and trims): the JSON's `name` and the row's must stay one
string, so `ProbeSelection.nameForm` makes `probeToSave` and the Check button
(`ProbeLibraryModel.checkMessage`) refuse *Probe names are lower-case and trimmed: name it
"x"* instead of storing a re-cased row the dedupe rules and the reports would not find.
Pinned by `SessionProbeSeedTest` (a real store: first login copies 18 with the origin and the
marker, a later login copies nothing even after a delete, Restore brings back exactly the missing
one and leaves an edited one alone, each subject is seeded on their own and sees only their
rows), `ScanPanelTest` (every key `s:`, the bundle off, `nameTaken`, the origin), core's
`ExtraProbeCatalogTest.withoutTheBundleTheCatalogIsExactlyTheExtras`, `ProbeLibraryModelTest`
(the origin column, the search) and `ProbeGroupModelTest` (`renamed`).

**Stop does not freeze the window (2026-12-26;** the maintainer: "I cannot cancel the probe …
the application hangs"**).** `onStop` hands `ScanHandle.cancel()` to a worker
(`BackgroundTask`) and returns: the cancel closes every connection in flight and takes each
running probe's lock, which the event thread must never wait on. The two engine causes (a
queue still paced after a stop, a probe held by a runaway pattern) are fixed in the engine:
`io-xlogistx/xlogistx-scan/CLAUDE.md` → *Stop ends a scan at once*. Sign out stops a running
scan the same way. No test of its own in the app; not clicked in the running app.

**Scan results to files and back (2026-12-28;** the maintainer: "can I export probe result
to the file system and import it as well?"**).** Two buttons on the Scan history bar
(`ScanHistoryPage.EXPORT` / `IMPORT`). **Export**, enabled with one or more rows selected:
a folder chooser, then `ScanPanel.exportScans(rows, folder)` reads each report whole off the
event thread and writes it as `<name>.json`, the JSON exactly as stored; scans of one name are
told apart with `-2` (`ScanTransfer.fileNames`), files already there are replaced only after
one question. **Import scans**, always enabled: one or several files;
`ScanTransfer.importScan(text, fileName)` (pure, `ui.scan`) makes the scan — named after the
file, cut to 30 characters, its command read from the report, the `hostsUp` / `openPorts`
counts computed — and `importScans` stores it. Refused with a reason, nothing stored: an empty
file, one over 20 MB, unreadable, not JSON, or JSON with no `hosts` list (a probe file, for
one). An imported scan's time is the import's; importing a file twice gives two scans (a
scan's name is not unique). One dialog says what was imported and what was not.
`ScanHistoryExportImportTest` (the rules; and on a real store three scans exported, deleted,
imported back whole, four other files refused). The exported files are outside the encrypted
store. The choosers and dialogs were not opened in the running app.

**Several scans sent to the chat together (2026-12-28;** the maintainer: "select multiple
scans and send the result to the AI chat … you put them one after the other"**).** On the
Scan history bar *Send to assistant* is enabled with one or more rows selected and reads
*Send to assistant 3* with several (as Delete does); View, Scan again and the two Copy buttons
still need exactly one. `onSendScanResults` reads each selected report whole off the event
thread (a row carries no content) and `sendScansToChat` hands them to the chat hand-off one
after the other, in the table's order: **each scan is its own attachment** under its name,
nothing is typed into the prompt and nothing is sent to a provider. With no chat open the
first attach is refused with the assistant's *Open a chat first* and nothing is attached; a
scan deleted since the list was read is counted in one message (`ScanText.SCANS_NOT_AVAILABLE`).
`ScanHistorySendSeveralTest` (a real store, a recording hand-off: three of four rows, two
apart, the same three whole and in order; one row as before). Not clicked in the running app,
so the attachments were not seen in the real chat's composer.

**Several probes deleted together (2026-12-28;** the maintainer: "In the probe library, I
would like to be able to select multiple probes and delete them"**).** The library table is
multi-select (Ctrl-click, Shift-click). With several rows selected the detail pane is a third
card, `several`: *N probes selected*, a **Delete selected** button and the names, one per
line (`buildLibrarySeveralCard`, `showLibrarySelection`; `ProbeLibraryPage.SEVERAL_*`,
`ScanText.PROBES_SELECTED` / `PROBES_DELETE_QUESTION`). The button asks one question that
names every probe, then `removeProbes` deletes them off the event thread
(`Session.deleteProbes`) and reloads. `selectedLibraryRow()` is null unless exactly one row is
selected, so Edit, Export and a double-click stay single-probe actions; where notes here say
the table is single-select, read this. A deleted probe is reported as missing by a group that
names it, as before. `ProbeLibraryMultiDeleteTest` (a real store, both themes: three rows
selected, two of them apart, exactly those deleted; `RENDER_DIR` writes
`probes-several-<theme>.png`, looked at). The question dialog was not opened and nothing was
clicked in the running app.

**Import probes (2026-12-24;** the maintainer: "import a probe from the file system … it has
to be validated. If it's invalid, you do not import it"**).** The first button of the library
bar (`ProbeLibraryPage.IMPORT`, a multi-select chooser on `AppPrefs.fileDirectory`).
`ScanPanel.importProbes(files)` runs off the event thread: each file is read as UTF-8 and
handed to the pure `ProbeLibraryModel.importProbe(text, known)`, which parses it with
`ProbeDefinitionLoader` (a markdown fence around the JSON is tolerated), requires the name in
the stored form and refuses a name the subject already has; the row is then saved and added to
`known`, so two files of one name give one probe. Refused with a reason, and nothing stored for
it: an empty file, one over 1 MB (`IMPORT_MAX_BYTES`), one that cannot be read, an invalid
definition, a name not lower-case and trimmed, a name already in the library. **An import never
overwrites** (unlike *Save as probe*, which updates by name): to replace a probe, delete or
rename it first. One file is one probe; a JSON array is refused. The outcome is one dialog
(`ImportOutcome.text()`: *2 probes imported: a, b.* then *Not imported:* and one line per file,
`ScanText.IMPORT_*`). An imported probe has no `origin` property, so it reads *mine*.
`ProbeImportTest` (a real store: one valid file in, seven refused, the subject's own `ssh`
untouched); `ProbeLibraryHeadTest` checks the bar still fits at 1000 points. The chooser and
the dialog were not opened in the running app.
**Export (same day;** "add export probe to a file as well"**).** In a selected probe's detail
pane the header is name · Edit · **Export** · Delete (`ProbeLibraryPage.EXPORT`).
`onExportProbe` opens a save chooser on `AppPrefs.fileDirectory` with `<name>.json` offered
(`.json` added to a name typed without an extension), asks before replacing an existing file,
and `ScanPanel.exportProbe(json, file)` writes the row's stored JSON as UTF-8, unchanged; one
dialog says where it went or why it failed (`ScanText.EXPORT_*`). One probe at a time: the
table is single-select. `ProbeImportTest` exports a probe, deletes it and imports the file
back; `ProbeLibraryHeadTest` checks the three buttons are whole and inside a 1000-point page.
The save chooser was not opened in the running app.
**Export all (same day;** "add export all probes to a folder"**).** The bar's second button
(`ProbeLibraryPage.EXPORT_ALL`). `onExportAllProbes` takes every row of the library, whatever
the search shows, asks for a folder, and `ProbeLibraryModel.exportFiles(rows)` names the files:
`<name>.json` each, a character a file name cannot carry replaced by `_`, a clash told apart
with `-2`. When some of those files already exist in the folder one question says how many
before they are replaced; `ScanPanel.exportProbes(files, folder)` creates the folder when
missing and writes off the event thread; one dialog says how many went where. A probe whose
stored JSON no longer parses is exported as it is (Import will refuse it).
**The bar and the title's line wrap** ("make the probe library bar wrap so the buttons are
never cut"): the five bar buttons are one `WrapLayout` panel placed by
`ScanPanel.followOrWrap`, the rule the Scan history bar had and now shares — on the search's
line while they all fit, the search box giving way first (260 down to 120), else on the line
under it and wrapping. The head's title, *Write with the assistant* and *New probe* are a
`WrapLayout` line too: with fixed cells the head made the page wider than its room, so the bar
was laid out past the page's edge and never wrapped. `ProbeLibraryHeadTest` checks every bar
and head button whole, inside the page and above the table at 1400, 1000, 640 and 420 points
in both themes; the renders were looked at. `ProbeImportTest` exports the library, deletes every probe and imports the folder back
whole. The folder chooser was not opened in the running app.

**The probe editor** (`buildEditProbe`, card `Edit_probe`, opened by `openProbeEditor(row, title)`:
*New probe* / *Edit probe* / *Copy of <name>*) is a mono, non-wrapping text area under a help
line (*See the Probe definition, or let the assistant write it*, two link buttons). *Check* runs
`ProbeLibraryModel.checkMessage` — the loader's verdict, *Valid: ssh · tcp 22, 2222 · 5 states from
connect* or its reason — into an `InlineMessage`; the name is a label read from the JSON
(`refreshEditName`), no field to disagree with it; Save goes through `probeToSave` as before
(name from the JSON, update-by-name, a modal only on failure; since 2026-11-02 a stored row
renamed to a name another row holds is refused, and a rename follows into the groups).
`saveProbeFromEditor` is still the assistant's route in.

**Probe definition** (`showProbeDefinition`, card `Probe_definition`): `PROBE-DEFINITION.md`
in gui-audio's `MDViewerPanel`, loaded from the classpath on first use
(`ProbeDefinitionLoader.probeDefinition()`; core's pom serves the module-root file at
`/probes/PROBE-DEFINITION.md`), reached from the bar and the editor, back link to the library.

**Write with the assistant** (`onWriteProbeWithAssistant`): a small dialog asks for the service
and the port, then `sendToChat.send(probeDefinition, "Probe definition",
ProbeLibraryModel.assistantPrompt(service, port))` attaches the definition and types the request
(one JSON object in a fence, section 13 of the definition, a one-line description) into the
composer, and the app goes to Chat. With no chat open the assistant's "Open a chat first" shows and
the app goes to Chat all the same, which then lands on the list of chats (New chat is there, since
the merge of 2026-10-26). The reply carries a **Save as probe** button (the assistant's bubble
save targets, registered by `AppShell.addSaveTarget("probe", scanPanel::saveProbeFromEditor)`),
so the loop is: ask, send, click. Pinned by `ProbeLibraryModelTest` (rows, order, the broken
stored row, the filter, the check message, the prompt).
**A reply with several probes saves them all (2026-12-05;** the maintainer: "it returned two
probes, one for TCP and one for UDP … it only added UDP"**).** The save path read the first
fenced block only. Now `ProbeLibraryModel.probeBlocks(reply)` returns every definition of the
reply: each fenced block that is a JSON object, each object of a block that is a JSON array;
any other block (a shell example) is skipped, and a reply with no fence is one definition as
before. `saveProbeFromEditor` checks every one with `probeToSave` **before saving any**: an
invalid one is refused as *Probe 2 of 3: reason*, two with one name are refused (a probe is
known by its name; the message says to name them apart, `x-tcp` / `x-udp`), fences with no
JSON object say *No probe definition was found*, and in each case nothing is saved. The
result is one dialog, *2 probes saved: openvpn-tcp, openvpn-udp (updated)*. The typed request
(`ScanText.PROMPT`) and §13 of `PROBE-DEFINITION.md` now ask for one object per transport,
each in its own fence with its own name. A reply with one probe behaves as before; the skill
editor's *Save as: probe* goes the same way.
`ProbeLibraryModelTest.everyProbeOfAReplyIsReadAndOtherBlocksAreSkipped`; the save loop itself
ends in a dialog and was not run headless or in the running app.

**Probe groups (2026-11-01, plan `PLAN-probe-groups.md` at the repo root).** A subject saves
named sets of probes and ticks a whole group when setting up a scan. The entity is core's
`io.xlogistx.scan.data.ProbeGroup` (`PropertyImpl` like `ProbeType`; the DAO's name
and description, one param `probes` = a set of probe **names** — an `NVStringSet`, `Set<String>`
in insertion order, since the maintainer's change of 2026-11-01 (it was a csv `String`); the store
keeps it as a JSON column; `setProbes(Set)` replaces the members, `setProbes(String csv)` and
`parseNames` still take a comma-separated list);
`Session.saveProbeGroup` / `deleteProbeGroup` / `getProbeGroup` / `getAllProbeGroups` are the
probe methods' shape (subject-scoped, empty when signed out; `SessionProbeGroupTest` on a real
store). **The rule: a group never reaches the engine and never changes what a report stores.**
`tickedProbes` stays the only source of probing; a group resolves to tick keys the moment it is
used, through `ProbeSelection.keysForMembers` (by name among the subject's rows, a deleted member
dropped — exactly as *Scan again* resolves a report's `probes`), so a re-saved probe does not
break it, a renamed one is followed (2026-11-02) and a missing member is reported, not silently lost. The pure rules are
**`ui.scan.ProbeGroupModel`** (the groups table, Name · Probes = `4` or `4 (1 missing)` ·
Description, sorted by name; `members` (the entity's set, empty for null), `memberKeys`,
`missing`, `namesFromTicks` — the inverse, an ordered set of names in catalog order, by
priority then name —, `describe` (that set as `ssh, https-pqc`), `renamed` (the groups a probe
rename changes, for the caller to save), `applyTick` (a tick adds
exactly the members, an untick removes exactly them), `isTicked` (every live member ticked and
at least one), `missingNote`, `existingByName` (case-insensitive, stored rows only), `validate`
(a name and a probe), `matches`; `rows(mine, presets, …)` keeps a seam for bundled groups,
none ship yet). Three places in the panel:
- **The Add probe popup** opens with a **GROUPS** section over the PROBES section: one check
  item per group, ticked when `isTicked`, tooltip = the members with ` (missing)` suffixed;
  `tickGroup` applies the tick and, for a group with missing members, puts
  `Group "<name>": N probe(s) no longer exist (…)` under the command through the form's new
  `showNote` (an info `InlineMessage`, not a refusal). With no group the section says so. A
  footer, **Save ticked as group…** (enabled with ≥ 1 tick), asks for a name and a description,
  stores `namesFromTicks` of the chips, updates a group of the same name instead of adding one,
  and reloads (`reloadProbeGroups`, public, off the EDT, called on login beside `reloadProbes`;
  `resetPanel` clears the list and the editor draft).
- **The Probe groups page** (card `Probe_groups`, `buildProbeGroupsPanel`, the library bar's
  **Probe groups manager** button → `showProbeGroups()`): the library's shape — head (title, a *Probe library*
  back link, the primary *New group*), bar (search over name, description and member names;
  count), a split card with the table on `ProbeGroupModel` left and a detail `CardStack` right:
  **howto** with nothing selected (what a group is, *New group*, *Save ticked as group on the
  Scan page*) and **group** for a selected row — name with *Edit* and a confirmed *Delete* on
  the header row, a `KeyValuePanel` (Description, Probes, Missing, Source) and the member list,
  one line per name, a *missing* `BadgeLabel` where the name matches no probe. Double-click edits; the
  selection survives a reload by name; `reloadProbes` refreshes the rows too, since the resolved
  count follows the probes known now.
- **The group editor** (card `Edit_probe_group`, `buildEditProbeGroup`, `openGroupEditor(group
  | null)`): Name, Description, a search box over a checklist of every probe (one section with
  an *All*, the same `probeRows()` as the popup), a live *N probes ticked*
  label, an `InlineMessage` (a stored group's members that no longer exist are named and
  dropped on save; validation errors land there), *Save* / *Cancel*. Save goes through
  `validate`, dedupes by name, `Session.saveProbeGroup` off the EDT, then back to the groups
  page with the row selected; a failure is the usual dialog and the draft stays.

**Every string of the three places above lives in `NSAppUtil`** (the maintainer's rule, set
the same day right after the feature landed: "any gui component or panel you create: a public
enum in `NSAppUtil`, the enum implements `GetName`, `GetDescription` and `GetDisplayName`, and
you use those interfaces to render the component name and description or display name"). It
started with four enums — `ProbeGroupsPage` (the page, its bar, the how-to, the detail pane, the
badges), `ProbeGroupEditor`, `ProbeGroupMenu` (the popup's GROUPS section and the Save-as dialog)
and `ProbeGroupColumn` (the table's headers; `ProbeGroupModel.COL_*` are its ordinals) — and
**the same evening every other panel of the module was converted** (see the end of this
section). Each enum implements zoxweb's `GetNameDescriptionDisplay` by wrapping a `GetNameDescriptionDisplayImpl`
(the maintainer's change the same evening; **its constructor is `(name, description,
displayName)`**, the enum constructors stay `(name, displayName, description)` — passing them
through in enum order once swapped every label with its tooltip). The name is the AWT component name (dotted,
`probeGroups.new`), the display name the text shown (a field's placeholder, a label's or
button's text), the description the tooltip. gui-audio's `GUIUtil.applyProp(component, ref)` is the one
mapping (name always, tooltip when described, text for a button or label unless the display
name is blank — a count label the panel fills — placeholder for a text field). `NSAppUtilTest`
pins the interfaces, distinct non-blank names across every enum, and the mapping; it finds the
enums by reflection, so a new one is covered the moment it is declared.

**The whole module follows the rule (2026-11-01, evening).** `NSAppUtil` holds 36 enums. The
UI enums that lived beside their panels moved in — `Screen` (was `Navigator.Screen`; the
sidebar's key is now the constant's component name, `nav.scan`, resolved by `Screen.byName`),
`ScanResultTab` (was `ScanResultView.Tab`), `AclView` (was `SubjectSecManagerPanel.View`),
`ProbeLibraryFilter` (was `ProbeLibraryModel.Filter`; deleted on 2026-11-02 with the bundled
source) and `ProbeLibraryColumn` (was the `COLS` array; `COL_*` are its ordinals) — and every panel got its own: `Shell`, `StatusBar`,
`MenuBar`, `UnlockPage`, `SignInForm`, `MainWindow`, `ScanPage`, `ScanForm`, `ScanResult`
(+ `ScanResultHostColumn`, `ScanResultServiceColumn`, `HostDetail`), `ProbeMenu`,
`ProbeLibraryPage`, `ProbeDefinitionPage`, `AskProbe`, `ScanHistoryPage` (+ `ScanHistoryColumn`),
`ViewScanPage`, `ProbeEditor`, `ProfilePage`, `AddressEditor`, `PasswordEditor`, `ApiKeysPage`,
`SettingsPage`, `AclPage`, `PQCRegistryPage`. Conventions: a dotted, globally unique name per
constant with one prefix per enum (`scanForm.*`, `apiKeys.*`); the panel or card itself has a
`PAGE`/`PANEL`/`EDITOR` constant and is `setName`d; **a row label and its field never share a
constant** — the field gets a `*_FIELD` twin with a blank display name (else the label's text
becomes a placeholder the field never had; the profile and address forms shipped that way for an
hour); a table's headers are an enum and its model switches on it; a fixed status text
("Saving…", "Saved.") is a constant, a run-time composed one keeps its fixed prefix as a constant;
dialog titles are constants, dialog bodies, validation messages, `setText("")` clears and data
values ("mine" as a model value, the Email/Username identifier kinds) stay as they were. Verified
by painting every page before and after (11 pages pixel-identical, except the Access Control
view subtitles, which now read the same sentence as their tab tooltips). The ai-assistant module
cannot see `NSAppUtil` (the dependency runs the other way), so it got its own twin the same
evening: `AIAssistantUtil` (20 enums; the assistant's `Page` moved there from `AssistantPanel`,
and the app refers to it as `AIAssistantUtil.Page`) — `ai-assistant/CLAUDE.md` → *Source map*.

Pinned by `ProbeGroupModelTest` (the names ↔ keys round trip and its ordering, bundled-first /
mine / unknown-dropped, a group whose members are all gone ticks nothing and says so, the
rows and columns, the seam for presets, `existingByName`, `validate`, `matches`),
`ScanPanelTest.aGroupTicksItsProbesAndNothingElseReachesTheEngine` (a ticked group puts exactly
its probes in the config and the report, and unticking leaves the other ticks) and
`SessionProbeGroupTest`. Out of scope in this pass, by the plan: bundled preset groups, a group
chip in the strip, export / import.

> **Two-way assistant wiring.** Out: the result views and the history rows call
> `setSendToChat(content, name)` → the injected `ChatHandoff` → `AssistantPanel.sendToChat`, then
> `ctx.nav().show(Screen.CHAT)`. A missing chat throws a `SecurityException` whose message the
> panel shows. In: `AppShell` registers `assistantPanel.addSaveTarget("probe",
> scanPanel::saveProbeFromEditor)`, which puts **probe** in the skill editor's "Save as" combo —
> choosing it routes the editor's content here instead of to the skill store; on success the
> navigator shows `PROBES`.

### `ScriptsPanel`
The **Scripts** page (2026-12-02, step 2 of the SSH control plan,
https://claude.ai/artifact/Qpqfxm4TgftdijDjARZjL3; the maintainer: "copy the script from the
file system into the no sneak DB, so we can select 1 or 2 or 3 scripts to inject into the SSH
session"). Sidebar section **SSH** (`Shell.SECTION_SSH`, between Scan and Assistant), screen
`Screen.SCRIPTS`, route `scriptsPanel::showPage`; the View menu lists it too. Built as
`new ScriptsPanel(ctx, JSSHMain.controller())`: the controller is a constructor argument so
`ScriptsPanelTest` drives the page with a recording one and no SSH window opens.

- **A script is a `DataContent` row, no new entity** (`ui.ssh.ScriptModel`, pure):
  `canonical_id` = `ssh-script` on every one (what the read filters on), `name` (unique among
  the subject's scripts, at most 60 characters), `description`, `data` = the text as UTF-8,
  `full_name` = the install path (`scripts/<name>` when left empty), `source_id` = the imported
  file's name or `nosneak`, and the property `permissions` (octal text, default `0755`).
  `Session.saveScript` / `deleteScript` / `getAllScripts` are the probe methods' shape;
  `saveScript` and `deleteScript` refuse a `DataContent` that is not marked as a script, so they
  cannot touch the MAC vendor row. `getAllScripts` is **not** projected: bodies are small and
  the page shows them.
- **The page** is a table page like API Keys: head (*New script*, *Import files*), a bar
  (search, count), a **send bar** (the *SSH session* combo, *Run*, *Install*, an *Open SSH*
  link), a status line, then the table (Name · Install path · Mode · Size · Description,
  multi-select) beside a detail stack — a how-to with nothing selected, the script's facts and
  its text read-only for one row, the names and paths for several. Edit and Delete follow the
  name; a double-click edits.
- **The editor** is a card of the panel: Name, Description, Install path, Permissions, the text
  in a mono area, Save / Cancel; `ScriptModel.validate` refuses inline (no name, a taken name,
  an empty text, a path that names no file, a mode that is not octal).
- **Import files** (`importFiles`, a multi-select chooser on `AppPrefs.fileDirectory`): each
  file becomes a script named after it. A file is skipped with its reason, and nothing is
  overwritten, when the name exists, it is empty, over 1 MB, or has a NUL byte.
- **Install in folder** (2026-12-04; the maintainer: "pop up like a file window where the user
  could use the GUI to select where to install the script"): a button after Install.
  `installInFolder` calls the controller's new `chooseDirectory(sessionId, null, window)`
  (jssh 1.3.10: JSSH's own remote folder dialog, modal over the NoSneak window, on the
  **first** picked session), then sends `ScriptModel.inFolder(selectedRows(), folder)`
  through the ordinary Install: rows copied with the path `<folder>/<file name of the stored
  path>`, so the confirmation names each new path and every picked session, and all sessions
  get the same folder (created where missing). The folder holds for that one install; the
  stored path is not changed and nothing is remembered. Cancel does nothing; a session
  whose folders cannot be read is said on the status line (`ScriptsText.BROWSE_FAILED`).
  Only folder names are listed, on the subject's own session. `ScriptModelTest.
  installInFolderKeepsTheFileNameAndLeavesTheRowAlone`, a step of `ScriptsPanelTest` with the
  fake controller answering; JSSH's side is tested there (`JSSHControllerTest`,
  `JSSHControllerLiveTest`). The real folder window was not opened from the running app.
- **From the chat** (2026-12-04; the maintainer: "I can ask the AI assistant, I need a script
  for XYZ … move it to the script page as a new script"): `AppShell` registers
  `assistantPanel.addSaveTarget("script", scriptsPanel::newScriptFromChat)`
  (`ScriptsText.CHAT_TARGET`), so every assistant reply has a **Save as script** button (and
  the skill editor's *Save as* combo offers it). `newScriptFromChat` goes to the Scripts page
  and opens the editor as a new script on `ScriptModel.fromReply(reply)`: the reply's fenced
  code block, the longest when there are several, or the whole reply when it has none; LF line
  breaks. An info line says to read it, name it and Save. Nothing is stored before Save and
  nothing is sent; an empty reply is refused with a message in the chat.
  `ScriptModelTest.theScriptOfAnAssistantReplyIsItsCode`, and a step of `ScriptsPanelTest`
  (render `scripts-from-chat.png`). The button was not clicked in the running app.
  **Write with the assistant** (same day; "add a write with the assistant button on the
  scripts page"): a third head button. A small dialog asks what the script should do
  (`askWhat`, a field so a test can answer), `ScriptModel.assistantPrompt` builds the request
  (`ScriptsText.CHAT_PROMPT`: one fenced block, `#!/bin/sh`) and the hook `AppShell` sets,
  `setAskAssistant(assistantPanel::askInChat)`, types it into the open chat's prompt and the
  app goes to Chat. Nothing is sent: the subject presses Send. With no chat open the
  assistant's "Open a chat first" shows and the app still goes to Chat.
- **Sessions** come from the controller: `refreshSessions()` fills the **list** (a multi-select
  `JList` since 2026-12-04; the maintainer: "select multi-SSH session, not one. So it will send
  simultaneously") from `sessions()`, keeps the picks by id, else takes `currentSession()`; a
  session that opens later is not picked by itself. The panel listens to the
  controller only while it is in a window (`addNotify` / `removeNotify`), so a theme switch's
  rebuilt shell leaves no listener behind.
- **Run / Install** (`send(install)`): enabled with at least one row selected and a session
  picked; one confirmation (`ScriptModel.confirmText`: what, how many, every picked session by name,
  and for Install each path and mode), then **the picked sessions are served at the same
  time**, and on each session the scripts go **one after the other** — `run(sessionId,
  text)` or the **text** form of `install` (it stores LF line breaks on a non-Windows server,
  so a script imported from a Windows file still runs). The first failure stops the rest for that
  session only and is shown with the controller's message (*Sent to 2 of 3 sessions. Stopped
  on admin@host at name: reason*). The page opens no connection, holds no credential
  and never reads the terminal: success means delivered.
- **Sign out** empties the table, the editor and the status line (`resetPanel`).
- Strings: `NSAppUtil.ScriptsPage`, `ScriptEditor`, `ScriptColumn`, and since 2026-12-04 **`ScriptsText`**: every message the page says (refusals, questions, status lines, counts). The rule for all three SSH pages: no text literal in a panel or in a `ui.ssh` model; a text with values is a `String.format` template filled by `NSAppUtil.text(constant, values…)`. The same day the rule was applied to the whole module: `UnlockText`, `AccountText`, `ScanText`, `ShellText`, `SessionText`, `StoreText` hold the messages of the older pages, of `Session` and of `NoSneakStore`. Only console lines, developer-facing argument checks and data keys stay literal. Tests: `ScriptModelTest`
  (5, the pure rules), `ScriptsPanelTest` (2, a real store and a fake controller: per-subject
  storage, import, the editor's refusal and save, Run of two, Install of one with its path and
  mode, no send without the confirmation, a failure stops the rest, sign out; renders in both
  themes with `-Drender.dir`). **Not done:** a run against a real server from the running
  app.

### `SshLoginsPanel`
The **SSH Logins** page (2026-12-02, step 3 of the SSH control plan). Sidebar section **SSH**,
screen `Screen.SSH_LOGINS`, route `sshLoginsPanel::showPage`; built as `new SshLoginsPanel(ctx,
JSSHMain.controller(), new SshLauncher(ctx.session(), JSSHMain.controller()))`.

- **A login is zoxweb-core's `SubjectCredential`** (`org.zoxweb.shared.security`, created that
  day on the maintainer's request; `PropertyImpl`; a `CredentialInfo` with a mandatory `credential_status` since the maintainer's
  change of 2026-12-03, which `Session.saveSubjectCredential` sets to `ACTIVE` when a row has
  none; its class is not registered with the security manager (`addCredentialType`), so the realm
  never treats it as a login to NoSneak and `SubjectAPIKey` is untouched): `name` = the label
  (unique among the subject's logins), `subject_id` = the login name on the remote host,
  `credential_type` = `PASSWORD` or `PUBLIC_KEY`, `secret` = a `byte[]` under
  `FilterType.ENCRYPT` (the password as UTF-8, or the private key as PKCS#8), `public_data` =
  the public key as X.509 bytes, `algorithm` = `PKInfo`'s canonical form (`EdDSA:Ed25519`).
  **A login names no host** (the maintainer: "they should not be tied to a host"): no host,
  port or host list is kept anywhere, on the row or its property bag.
- **`Session`**: `saveSubjectCredential` / `deleteSubjectCredential` /
  `getSubjectCredential(guid)` / `getAllSubjectCredentials()`, through the subject view of the
  store. **The list is a projected read without `secret`**, so nothing on screen holds a
  password or a private key; `saveSubjectCredential` refuses a row with no secret (a listed
  row would write that absence over the stored one), so an edit reads the whole row first.
- **`ui.ssh.SshLoginModel`** (pure): which credentials are SSH logins (a password, or a key
  whose algorithm is RSA, EC on a NIST curve, or Ed25519; an ML-KEM or ML-DSA row is left
  out), the table (Label · Login name · Kind · Algorithm · Description), `validate`,
  `validateEndpoint`, `keyComment`, and **`publishScript`**: one line that adds a public key
  line to `~/.ssh/authorized_keys` once (`grep -qxF … || echo … >>`), creating the folder and
  the file private when missing; it refuses a line with any character outside a public key
  line's alphabet, so nothing typed in a label can reach a shell.
- **The key work is in io-xlogistx's `OPSecUtil`** (moved there the same day on the
  maintainer's word, "move it to OPSecUtil"; the app's `ui.ssh.SshKeys` is deleted):
  `generateKeyPairInto(sc, PKInfo)` (zoxweb's `CryptoUtil.generateKeyPair`, Bouncy Castle),
  `importSSHPrivateKeyInto(sc, keyFile, passphrase)` (a private key file, OpenSSH or PEM),
  `toPKCS8PEM(sc)` (PKCS#8 PEM in a wipeable `byte[]`, what JSSH's `connect` takes),
  `toPublicKey(sc)`, `toSSHPublicKeyLine(sc, comment)` and `sshKeyAlgorithm(publicKey)`. The
  SSH forms are read and written with MINA SSHD, the library JSSH logs in with, so what is
  written is what JSSH reads. An imported EC key is re-encoded with its curve by name and its
  public point inside: the form a key file gives was refused by the SSH client's PEM reader,
  and the import proves the stored form reads back before anything is saved. Install
  `xlogistx-opsec` from io-xlogistx first: the methods are uncommitted there.
  **PuTTY `.ppk` files are imported too** (same day; the maintainer: "add ppk import support,
  use Mina if it's already supporting it"): `importSSHPrivateKeyInto` sends a file whose first
  line starts `PuTTY-User-Key-File-` (`isPuttyKeyFile`) to MINA's `PuttyKeyUtils`, from the
  `sshd-putty` module, a new dependency of opsec (managed in io-xlogistx's parent pom at
  `apache-ssh.version`, 2.16.0). It reads version 2 and version 3 (Argon2) files. The page
  asks for a passphrase when the file's `Encryption:` line is not `none`.
  `SshLoginModelTest.aPuttyKeyFileIsImported` runs it on five sample files from MINA SSHD's
  own tests (`src/test/resources/ssh-keys`, Apache License 2.0; throw-away keys): Ed25519,
  RSA and EC P-256 plain, a version 2 file under a passphrase and a version 3 Argon2id one.
- **`ui.ssh.SshLauncher`**: `connect(guid, host, port)` (blocking, off the event thread) reads
  the whole row, hands the secret to the controller's `connect` (a `char[]` password or a
  `BytesArray` private key, both copied by JSSH before the call returns) and wipes its copies;
  `open(parent, host, port)` is **Open SSH on a scanned host** (`ScanPanel` uses it for both
  result views): with no stored login it is the Connect dialog as before; with some, a chooser
  lists them and *Type the login in the SSH client*. One pick, one connection; a refusal is a
  message with the host's reason, and no other login is tried.
- **The page** is a table page: head (*Generate key pair*, *New password login*, *Import
  key*), search and count, a **Connect bar** (Host, Port, Connect: the selected login to the
  typed host), a **publish bar** (the open sessions, *Publish key*), a status line, the table
  beside a detail stack (a how-to; the login's facts, and for a key its public line with
  *Copy public key*). The editor card has four modes: a new password, a key pair to generate
  (the type combo, Ed25519 first), an imported key waiting for its label and login name, and
  an edit (label, login name, description; a password login can take a new password, a key
  pair is kept).
- **Publish key**: a key login selected and a session picked, one confirmation, then
  `controller.run(sessionId, publishScript(line))`. The page learns only that the line was
  typed; whether the server took the key shows at the next login with it.
- **Sign out** empties the table, the host, the editor and the status line.
- Strings: `NSAppUtil.SshLoginsPage`, `SshLoginEditor`, `SshLoginColumn`, **`SshLoginsText`** (its messages, and those of `SshLauncher`), and
  `HostDetail.SSH_CHOOSE_*` / `SSH_BY_HAND` / `SSH_FAILED_DIALOG`. Tests: `SshLoginModelTest`
  (14: the rules, the publish script, and for all seven key types that the PEM handed to JSSH
  is read by JSSH's loader as the same key; OpenSSH key files imported plain and under a
  passphrase), `SshLoginsPanelTest` (2, a real store and a recording controller: the secret
  sealed per subject and absent from the list, the three ways to add a login, Connect to two
  different hosts with one login, a refusal shown with no second try, Publish key, an edit
  that keeps the secret, Open SSH's chooser, sign out; renders in both themes).
  **Not done:** a login against a real SSH server from the running app; a Windows server's
  publish script; the maintainer's review of `SubjectCredential`.

### `SshHostsPanel`
The **SSH Hosts** page (2026-12-02; the maintainer: "have a list of hosts to connect to, like
the host port … so we can build one or save ones and then we use them"). Sidebar section
**SSH**, screen `Screen.SSH_HOSTS` (icon `list`), route `sshHostsPanel::showPage`; the View menu
lists it; built as `new SshHostsPanel(ctx, JSSHMain.controller(), new SshLauncher(…))`.

- **A saved host is zoxweb-core's `IPAddress`** (`org.zoxweb.shared.net`, an existing entity,
  so nothing new to review): `name` = the label (unique among the subject's hosts; the host
  itself when none is typed), `inet_address` = the host name or address, `port` = the SSH port
  (22 when left empty). `Session.saveSshHost` / `deleteSshHost` / `getAllSshHosts`, through
  the subject view of the store. Every `IPAddress` row of a subject is a saved SSH host: the
  app stores that entity for nothing else.
- **A host names no login**, as a login names no host: no pairing is stored on either row.
- **Groups** (2026-12-04; the maintainer: "we did similar grouping inside the probes. It's
  the same concept. We're going to create a group of hosts"). A group is a name over hosts,
  and a host can be in several. It is a subject-owned **`DataContent` row** marked
  `canonical_id = ssh-host-group` (`SshHostModel.GROUP_ID`): `name` = the group, data = one
  host **label** per line (names, like a probe group; no entity changed).
  `Session.saveSshHostGroup` / `deleteSshHostGroup` / `getAllSshHostGroups`. A host renamed is
  renamed in its groups and a host deleted is dropped from them (`relabelInGroups`); a member
  that is no host any more is ignored. The **Group box** beside the search (*All hosts*, then
  the groups) filters the table; *New group* / *Edit group* open the group editor card (a name,
  at most 40 characters and unique, and a checklist of every host; at least one ticked);
  *Delete group* asks first and leaves the hosts. The table has a Groups column and the
  search reads it. **Connect group** (`connectGroup`) needs a picked group and a stored login
  (not *Type the login*): one confirmation names the login and every host of the group, then
  each host gets one `SshLauncher.connect` at the same time (a `SwingWorker` each). A refusal
  is listed with its reason in the status line and nothing is tried again; no other login is
  tried. Pure rules in `SshHostModel`: `Group`, `groups`, `fillGroup`, `hostsOf`,
  `membersAfter`, `validateGroup`, `confirmConnect`, `groupResult`.
- **`ui.ssh.SshHostModel`** (pure): the table (Label · Host · Port), `rows`, `labelFor`,
  `validate` (a host, a port from 1 to 65535, a free label), `countText`.
- **The page** is a table page: head (*New host*), search and count, a **Connect bar** (the
  **Login** box: the subject's logins, then *Type the login in the SSH client*; *Connect*), a
  status line, the table beside a detail stack (a how-to; the host's label with Edit / Delete,
  its host and port). The editor card is Host, Port, Label; Enter saves.
- **Connect** (`connectSelected`): the one selected host with the picked login through
  `SshLauncher.connect` (the host's answer shown as it came, no second login tried), or
  `controller.open(host, port, null)`, JSSH's own Connect dialog, for a login typed there. The
  table is single-select; only *Connect group* goes over several hosts (the *SSH delivery*
  rules of the root file).
- **Sign out** empties the table, the Login box, the editor and the status line.
- Strings: `NSAppUtil.SshHostsPage`, `SshHostEditor`, `SshHostGroupEditor`, `SshHostColumn`, **`SshHostsText`** (its messages). Test:
  `SshHostsPanelTest` (5; the two of 2026-12-04 cover the group rules and a group built in
  its editor, connected after one confirmation, declined, with one host refusing, a host
  renamed and deleted, the group deleted, sign out; a real store and a recording controller: the pure rules, a host kept
  per subject, the editor's refusal and saves, Connect with a login to one host then the
  other, a refusal, the client's dialog, an edit in place, delete, sign out; renders in both
  themes with `-Drender.dir`). **Not done:** a click-through in the running app; the SSH
  Logins page still takes a typed host and does not offer the saved ones.

### `MailPanel`
The **Email** page (2026-12-14; the maintainer: "add email client to send reports from the chat
… we can store them inside the database with username and password, and the SMTP server as
well", then "just make it simple with password. No need for Gmail or Outlook for now").
Sidebar section **Account**, after API Keys: screen `Screen.EMAIL` (icon `mail`), route
`mailPanel::showPage`; the View menu lists it. Built as `new MailPanel(ctx, new
MailSender(ctx.session()))`, and `AppShell` hands `mailPanel::mail` to the assistant as its
`ReportMailer`, which is the whole coupling to the chat.

- **A mail server is io-xlogistx's `SMTPConfig`** (`io.xlogistx.shared.data`, an existing
  entity, unchanged): `name` = the label (unique among the subject's servers; the host when
  none is typed), `host`, `port` (587 when left empty), `user`, and `password`, a `String`
  under `FilterType.ENCRYPT`, which the h2p store seals (`H2PFieldCrypto`). `token` is not used and not
  shown. **`trust` is the editor's *Trust this host* box** (2026-12-14, later; the maintainer:
  "you should add the trust field to set to true or false"): selected, `SMTPSender` sets
  `mail.smtp.ssl.trust` to the host, so its certificate is accepted without being checked and
  the connection is still encrypted (a self-signed server, or an antivirus that inspects TLS);
  unselected, the default, the certificate is checked. The detail pane says which
  (*Certificate*). **The server is only the server** (the maintainer: "SMTP config
  is just to configure the mail server"): the sender, the recipients and the attachment belong
  to the message.
- **Extra attachments (2026-12-28;** the maintainer: "add extra files from disk to the email
  form … attach scan results … attach probes definition"**).** Under the PDF's row the send
  form has **Also attach**: three links, *Add files* (a multi-select chooser), *Add scan
  results* and *Add probes* (a list of the subject's history / library to pick several from;
  shown only when the form was given the `Session`, which `MailPanel.mail` does), a list of
  what was added (*name (size)*) and *Remove* for the selected ones. A scan is attached as
  `<scan name>.json` (the report read whole by GUID), a probe as `<name>.json` (its
  definition). `MailModel.Extra(name, data)`; `extraName` gives each a file name no other
  attachment of the message has (`notes-2.txt`); a batch that would take the extras past
  `EXTRAS_MAX_BYTES` (20 MB together) is refused whole; an empty or unreadable file is left
  out and said. `MailModel.message(…, extras)` adds them after the PDF and
  `confirmText(…, extras)` lists each under *Also attached:*, the last line then reading *The
  PDF and these files leave this computer and your encrypted store*. The Sent list already
  kept every attachment's name and size and no bytes. The PDF stays mandatory: the form is
  still opened from a chat. `MailExtraAttachmentsTest` (a real store, a recording transport;
  `RENDER_DIR` writes `mail-send-extras-<theme>.png`, looked at). Not done: the choosers and
  the pick list opened in the running app; a message sent to a real mail server.
- **The PDF is optional, and New message (2026-12-28;** the maintainer: "make the PDF optional
  in the email form also allow to create an email from the email window … a standalone
  email"**).** Where the notes here say the PDF is mandatory or the form is only opened from
  a chat, read this. On the chat's form the Attachment row starts with an **Attach the PDF**
  box (`MailSendForm.PDF_INCLUDE`, selected); unselected, the file name field and Preview are
  greyed, no file name is asked for and the PDF is never built. The Email page's head has
  **New message** (`MailPage.COMPOSE`, `MailPanel.compose()` = `mail(this, "", null)`): the
  form with a null PDF source, so the Attachment row is not shown and the text starts empty;
  a subject is still required. `MailSendForm.withPdf()` decides;
  `MailModel.validateSend(…, withPdf)` and `confirmText(…, extras, withPdf)` follow it: with
  no PDF the question starts *Send this message by email?* and ends *These files leave this
  computer and your encrypted store* or, with nothing attached, *The message leaves this
  computer*. `MailExtraAttachmentsTest.aMessageGoesWithoutThePdfAndAStandaloneOneHasNone`,
  a step of `MailPanelTest`; renders `mail-send-standalone.png`, `mail-send-empty-*.png`,
  `mail-empty-*.png` looked at. Not clicked in the running app.
- **`Session`**: `saveMailServer` / `deleteMailServer` / `getMailServer(guid)` /
  `getAllMailServers()`, through the subject view of the store. **The list is a projected read
  without `password`**, so nothing on screen holds one; `saveMailServer` refuses a row with no
  password (a listed row would erase the stored one), so an edit reads the whole row first.
- **`ui.mail.MailModel`** (pure): the table (Label · Host · Port · User · Encryption), `rows`,
  `validate` (a host, a port, a user, a free label, and a password unless the edited row keeps
  its own), `security(port)` (*TLS from the start* for 465, *STARTTLS required* otherwise: the
  sender's rule, said here), `addresses` (commas, semicolons or spaces; each once, through
  zoxweb's email filter), `validateSend`, `attachmentName` (a title made into a safe `.pdf`
  name), `message` (the `SMTPMessage`: From left unset when blank so the server's user is
  used, To, Cc, subject, text, one attachment), `testMessage`, `confirmText`, and
  `failureText`: a failed send as a plain sentence (a refused login, a host not found, no
  connection, a timeout, a TLS failure, an address the server refused; anything else with its
  own reason).
- **`ui.mail.MailSender`**: `send(row, message)` (blocking, off the event thread) reads the
  stored row whole, password included, and hands it to the transport,
  `SMTPSender::sendEmail` in the application and a recorder in the tests. One message, one
  try. It is the one place a mail server's password is read.
- **The page** is a table page: head (*New mail server*), search and count, a status line, the
  table beside a detail stack (a how-to; the server's label with Edit / Delete / **Send test
  message**, then its host, port, user, encryption and *Stored sealed; never shown*). The
  editor card is Host, Port, User, Password, Label; the password field is always empty on
  open, and left empty on an edit it keeps the stored one. **Send test message** asks for an
  address (the last sender used, else the server's user, is offered) and sends one short
  message with no attachment.
- **Send by email** (`mail(owner, title, pdf)`, what the chat calls): the servers are read off
  the event thread; with none saved a dialog says so and the app goes to this page; otherwise
  `ui.mail.MailSendForm` opens in a modeless dialog: Mail server, From (empty = the server's
  user, shown as the placeholder), To, Cc, Subject (the chat's title), Message, Attachment
  (the title as a file name) with *Preview PDF*. Send checks the fields, builds the PDF once
  off the event thread, asks **one confirmation that names the attachment and its size, the
  server, the sender and every recipient**, then sends on a `SwingWorker`. Declined, nothing
  leaves; refused, the reason is said on the form and nothing is sent again. After a send the
  typed From is remembered for this installation (`AppPrefs.mailFrom`; an address, not a
  secret) and **the window closes by itself** (2026-12-14, later; the maintainer: "after the
  email is successfully sent, you should close the window"): `MailSendForm.setOnSent` hands
  the *Sent to … through …* sentence to the Email page's status line, then the form runs its
  close hook. A refused or declined send leaves the window open. (It stayed open at first,
  with Cancel reading Close; `MailSendForm.CLOSE` is deleted.)
- **Sign out** empties the table, the editor and the status line (`resetPanel`).
- **A formatted message (2026-12-20).** The maintainer: "can you make it a little bit more
  rich … something more rich I can write as an email, not just plain", then "Word like editor,
  create the editor in gui-audio module", "do it automatically", "preview".
  - *The form*: the Message box of `MailSendForm` is gui-audio's **`RichTextEditor`** (a
    toolbar: bold, italic, underline, two headings, bullet and numbered lists, link, colour,
    clear; no table, no picture). Its buttons take their names and tooltips from
    `NSAppUtil.MailSendForm.TOOL_*`, the link question from `LINK_DIALOG` and
    `MailText.LINK_PROMPT`.
  - *What is sent*: the message's content is the HTML document the editor writes out
    (`note.getHTML()`), or empty. **No entity changed**: io-xlogistx's `SMTPSender` finds out
    by itself (`isHTML`: the content starts with `<html` or `<!doctype html`) and sends both
    forms, `multipart/alternative` (the plain text it derives with `htmlToText`, then the
    HTML), inside the `multipart/mixed` that carries the PDF. *Send test message* is plain
    text as before.
  - *The confirmation* shows, under the sentence that names the server and every recipient,
    the message as it will arrive (`MailSendForm.confirmBody`, `RichTextEditor.viewer`, on
    white as a mail program shows it).
  - *The Sent tab* shows the selected message the same way (`RichTextEditor.show`); a row
    stored before this day is plain text and is shown as paragraphs.
  - Install `xlogistx-common` and `xlogistx-gui-audio` from io-xlogistx first. Tests:
    `SMTPSenderTest` (4 new, in io-xlogistx), `RichTextEditorTest` (gui-audio),
    `MailSendFormTest` (the composed content, both forms on the wire, the confirmation's
    preview), `MailPanelHistoryTest` (the Sent tab's view). **Not done:** typed by hand in the
    running app, and a message read in a real mail program.
- **Sent and Recipients (2026-12-18).** The maintainer: "keep history of the sent emails so we
  can delete them later on … keep a history of the people we send email to, so … don't have to
  enter it every time". The list page is a `JTabbedPane` (`MailPage.TABS`): *Mail servers*
  (the table above), **Sent** and **Recipients**; a tab reads its list off the event thread
  when it comes to the front (`reloadTab`), nothing at sign-in.
  - *What is kept* (`ui.mail.MailHistory`, pure; `MailSender.record`): after the transport
    accepted a message, the send form's worker stores `MailHistory.record(server, mail, now)`,
    an **`SMTPMessage` row** (the existing entity, unchanged): From (the one typed, else the
    server's user when it is an address), To, Cc, subject, text, creation time = when sent,
    `canonical_id` = the server (`Label (host:port)`), `description` = the attachment's
    `name (size)`. **No attachment bytes** (the maintainer's pick: a PDF may carry scan
    results and would make the store grow). A declined or refused send and *Send test
    message* record nothing. A history row that cannot be stored does not turn the send into
    a failure: the form says *Sent … It could not be added to the Sent list: reason*.
  - *The recipients* are one `DataContent` row marked `canonical_id = mail-recipients`
    (`MailHistory.RECIPIENTS_ID`), one address per line, sorted, each once; the To and Cc of
    every recorded message are added. The two lists are apart: deleting a sent message forgets
    no address, forgetting an address deletes no message.
  - *`Session`*: `saveSentMail` / `deleteSentMails` / `getAllSentMails` (every `SMTPMessage`
    row of a subject is a sent message: the app stores that entity for nothing else),
    `getMailRecipients` / `saveMailRecipients`, all through the subject view of the store.
  - *The Sent tab*: search, count, **Delete** (the selection, multi-select) and **Delete
    all**, each after one question; the table (Sent · To · Subject · Mail server ·
    Attachment, newest first; `NSAppUtil.MailSentColumn`) beside the selected message: its
    facts and its text, read-only.
  - *The Recipients tab*: a note, the count, **Delete** over a multi-select list.
  - *The send form* is given the addresses (`MailSendForm.setKnownRecipients`, read with the
    servers by `MailPanel.mail`) and offers them while To or Cc is typed, through gui-audio's
    **`TokenSuggest`**: the piece at the caret is matched, an address already in the field is
    not offered, a click or Down / Up then Enter puts it in.
  - Tests: `ui/mail/MailHistoryTest` (3: the row kept, the recipients' rules, and on a real
    store a declined and a refused send keep nothing, a sent one is kept without the PDF, the
    next form offers the addresses, each list is deleted apart, another subject sees neither),
    `MailPanelHistoryTest` (1: both tabs, Delete, Delete all, an address forgotten, sign out;
    `-Drender.dir` writes `mail-sent-*.png` and `mail-recipients-*.png`). **Not done:** the
    drop-down of addresses was not seen on screen (a headless test cannot show a popup); a
    click-through in the running app.
- **The sender is io-xlogistx `common`'s** (`io.xlogistx.common.smtp`): `SMTPMessage` gained
  the param `attachments` (a list of `DataContent`, `addAttachment(name, bytes)`,
  `getAttachments()`; the maintainer approved the entity change) and `SMTPSender` composes a
  `multipart/mixed` mail when there are any (plain text otherwise, as before), turns on
  `mail.smtp.ssl.enable` for port 465 and `starttls.enable` + `starttls.required` for every
  other port (it was implicit TLS always, so 587 could not work), and sets a 15 s connect and
  60 s read / write timeout. An attachment's type comes from its file name, through
  zoxweb-core's `HTTPMediaType.lookupByExtension`; its `APPLICATION_PDF` listed the extension
  `json` until the maintainer had it fixed the same day, so install zoxweb-core first.
  `SMTPSenderTest` there (10). Install `xlogistx-common` from io-xlogistx after it.
- Strings: `NSAppUtil.MailPage`, `MailEditor`, `MailColumn`, `MailSendForm`, **`MailText`**
  (every message), `SessionText.MAIL_NO_PASSWORD`. Tests: `ui/mail/MailModelTest` (8, the pure
  rules, and the mail the sender composes from a form's message), `ui/mail/MailSendFormTest`
  (1, a real store and a recording transport: refused while incomplete, nothing sent when the
  question is declined, one message with the PDF and the stored password read for it, the PDF
  built once, From remembered only after a send, a refusal said once, a server deleted
  meanwhile), `MailPanelTest` (2: a server kept per subject, its password absent from the
  list and read back by its owner; the editor, an edit that keeps the password, the test
  message, Send by email with and without a server, delete, sign out). Both store tests paint
  the page and the form in both themes with `-Drender.dir`.
- **Not done:** a message sent to a real mail server (no account on the dev box: the tests
  stop at the composed mail and at the transport); a click-through in the running app. On a
  machine whose HTTPS is inspected by an antivirus the TLS check may fail, as it does for the
  speech model download; the form then says the encrypted connection could not be set up.
  Out by decision: OAuth sign-in (Gmail, Microsoft 365) and unencrypted SMTP.

### `StatisticsPanel` (Help → Statistics)
**2026-12-05: the panel is gui-audio's, and it draws the generic part itself** (the
maintainer: "move the panel to gui-audio"; "replace Tile, Group, Table and Data with zoxweb
types too"; then, on what belongs where: "the whole idea of app statistics, so it have a NV
generic map addition, is to add customization per application"). `io.xlogistx.gui.StatisticsPanel`
reads the `VMInfo` and shows, by itself, memory, processor and the Application and Background
tasks lists; `gui-audio/CLAUDE.md` has the contract. The app's own `ui/StatisticsPanel.java` is
deleted. **NoSneak only adds its own** to the snapshot's properties, in
`StatisticsModel.add(info, own)`: two big figures (`TILE_SSH`, `TILE_SCAN`), one list
(`GROUP_NOSNEAK`: scan, store size, signed in, speech model, as `NVPair` lines) and the
sessions table (`sessionTable`, each session's cells under the `COL_*` names). The window is
`new StatisticsPanel(Statistics.WINDOW, () -> StatisticsModel.add(statisticsSource.get(),
ownStatistics()), Statistics.values())`: the enum is the labels, found by name. The generic
words left `NSAppUtil` with it: `TILE_MEMORY`, `TILE_PROCESSOR`, `MEMORY_OF`,
`MEMORY_NO_LIMIT`, `CORES`, `CORES_IN_USE`, `GROUP_APPLICATION`, `GROUP_TASKS`,
`SESSIONS_TITLE` and `SESSIONS_COUNT` are gone, and `SESSIONS_NONE` is named
`statistics.sessions.table.empty`. On screen the NoSneak list now comes after Application and
Background tasks (it was first). **The refresh rate** is picked in the window (the panel's
*Refresh every* box: 1, 3, 5 or 10 seconds) and kept for this installation in
`AppPrefs.statisticsRefreshSeconds` (`MenuBarFactory.showStatistics` builds the panel with the
stored rate and stores every pick through `setOnRefreshChange`). **A Free memory button is on
the title's line since 2026-12-07** (the maintainer: "add a free memory button inside the
statistic panel. So it has two ways to do it. You can do it from setting and inside the
statistics panel as well"; then, the same day, "move it to gui-audio as permanent add-on"):
the button and its outcome line are **gui-audio's own**, part of `StatisticsPanel` on every
application's page (`gui-audio/CLAUDE.md` → *StatisticsPanel*), so this module adds nothing
for it: no `NSAppUtil` constant, and the Settings block keeps its own code and texts
(`SubjectPanel.memoryBlock`). Both run zoxweb-core's `RuntimeUtil.invokeGC()` and say the same
sentence. `MenuBarFactory.statisticsPanel(refreshMs)` builds the panel;
`StatisticsPanelTest.freeMemoryRunsTheCollectionSaysWhatWasFreedAndReadsTheFiguresAgain`
presses the button on NoSneak's page with `setMemoryActions` answering (renders
`statistics-free-memory-*.png`). Not pressed in the running app.
Install gui-audio from io-xlogistx first. The bullets below
are the first day's account: where they describe the model building the memory, processor,
application or task figures, read gui-audio's panel.

2026-12-04 (the maintainer: "added SSH statistics on SSH client. I want to do the same thing
under no sneak"; then "theme of no sneak, not the one SSH. It's very bland"). A modeless,
read-only window in the house look, read again every second while it shows (every 1, 3, 5
or 10 seconds since 2026-12-05, the reader's pick, kept in `AppPrefs`; a Swing timer
that skips a hidden window). Nothing is stored or sent.

- **One snapshot, from JSSH.** `SSHClientController.statistics()` (jssh 1.3.10) returns
  zoxweb-core's `VMInfo`: memory and cores in its fields, `cpu_load`, threads, uptime and the
  `task-processor` / `task-scheduler` maps in its properties (`AppStatistics.runtime()`), plus
  JSSH's `ssh` map (`sessions_open`, `sessions_connected`, `sessions`). It answers without
  the SSH window ever opened. `MenuBarFactory.statisticsSource` is that call, a field so a
  test answers.
- **NoSneak's own four figures** are `StatisticsModel.Own`, read by
  `MenuBarFactory.ownStatistics()`: the scan in flight (`ScanPanel.runningScanName()`, handed
  over by `AppShell` as `menus.runningScan`), the size of `no-sneak.mv.db` in
  `AppPrefs.storeLocation()`, the time since `Session.signedInAt()`, and the speech model's
  file name with `SpeechInput.isLoaded()` (new, never blocks). They are **not** added to the
  `VMInfo`: its generic rows print raw values, and these need a size and a duration format.
- **`StatisticsModel`** (pure) turns the two into what is shown: four tiles (`NamedValue<String>`:
  memory with its share of the limit, processor, SSH connected / open, scan), three blocks
  (`NVGenericMap`: NoSneak,
  Application = `AppStatistics.rows` minus every nested map's lines, so a figure added in
  zoxweb-core shows by itself; Background tasks = the two task maps) and the session lines.
  The application and task labels are zoxweb-core's own text (`AppStatistics`), the one
  displayed text here that is not an `NSAppUtil` constant; everything else is
  `NSAppUtil.Statistics`.
- **`StatisticsPanel`**: the tiles (a thin bar under a share, amber from 75 %, red from
  90 %), the three blocks (a value keeps its width, the label gives way: nothing is cut with
  dots), the sessions table. A source that throws or returns null leaves the last figures up.
- **The window is a `JFrame` with no owner** (`statisticsWindow`, 1060 × 720; the maintainer,
  same day: "it should go to the background, so I can click on it again to come back up
  front"). The first version was a dialog owned by the application window, which the system
  keeps above its owner. `showStatistics` shows it, restores it from minimized and brings it
  to the front; the Help item and the **Statistics** link at the right end of the status bar
  (`StatusBar.STATISTICS`, `AppShell.buildFooter`) both call it. It is one per application
  (a static field): the menu bar a theme switch builds disposes the earlier window and opens
  it again at the same place if it was showing. Closing hides it, and so does a sign out,
  since it names the subject's scan and SSH hosts.
- **Tests:** `StatisticsPanelTest` (3): the figures from a snapshot shaped like JSSH's, the
  window following the next reading (renders `statistics-*.png` in both themes; the harness
  registers the `themes` defaults source or the page ground is the light fallback), and the
  Help menu's item; `PageHeadActionsTest` checks the status bar's button on every page. The
  window itself cannot be built headless: going behind the application and coming back was
  not tried in the running app.

### `MenuBarFactory` & the navigation model
Builds the `JMenuBar` of the signed-in window: **File** (Sign out, with the same confirmation
as the header button; a separator; **Exit** since 2026-12-06, the maintainer: "add to the file
menu item exit option. It has only sign out now" — `MenuBarFactory.exitAction` sends the window
a `WINDOW_CLOSING` event, so the frame's own listener closes JSSH, the session and the store and
`EXIT_ON_CLOSE` ends the process, exactly as the window's X does and with no question asked;
`NSAppUtil.MenuBar.EXIT`, `MenuBarFileExitTest`), **View** (one item per `NSAppUtil.Screen`, in sidebar order, for keyboard
discoverability — it mirrors the sidebar and adds nothing; since 2026-10-27 each item is a
`ComponentRef` over its `Screen` (`page(screen)` / `page(label, screen)` for the one reworded
item: the ref's display name is the text, its description the tooltip, its source the screen the
click shows; `viewItems()` lists them), **Help** (Help = the bundled
`app-description.md` in an `MDViewerPanel`, titled *NOSNEAK — Help* — rewritten 2026-10-27 to the
sidebar's pages: one paragraph per page, what the tool will not do, where the data stays; made
richer on 2026-10-29 ("update the help content make richer to reflect the recent update"): an
*Opening the store and signing in* section (the two steps, the vault password NOT RECOVERABLE),
the pages grouped under Scan / Assistant / Account headings, and the recent work spelled out —
the command-is-the-truth rule and the `-sn` / ports exclusivity, no chip = no probing, the MAC
and vendor columns and the Network adapter block, Scan again and Stop, multi-select Delete and
Delete all, the Probe library's three ways to add a probe (one source of probes since 2026-11-02), the Provider box and the provider ·
model line on replies, the Model box filter grammar, Send history / Auto-copy code, the chips,
the copy icon on past prompts and the × in the input box, Chat as PDF, the Capture page's Hide
window box, one key backing several providers, the clipboard wipe on Copy, Backup / Restore; About =
a 460 px card in the house look (same day): name, `TAGLINE`, the `SUMMARY` paragraph that repeats
the Help's "what it will and won't do", a `KeyValuePanel` of Version / Java / Platform / Vault
(the directory) / Store (`STORE_NOTE`),
a muted line that every page, button, option and tab carries a tooltip (same day, when the
enums gained descriptions), and a `UITokens.link` button that opens Help. The Help text says the
same under *Where things live* and names the T0 to T5 segment. Keep
both in step when a page is added or merged.)
Both dialogs are modeless and owned by the application window. `showDescription()` / `showAbout()`
are public so the sidebar's footer (*Help*, and the version line for About) can open them. The old *Tools* / *Mode* menus and
the never-wired *Technical Mode* checkbox were removed on 2026-10-24.

**There is one navigation layer** (2026-10-24). The sidebar in `AppShell` chooses the page; a
page is a `NSAppUtil.Screen`, routed to a card on the content host plus a section inside that
card's panel. A panel's internal `CardStack` still exists (the scan panel's result and probe
detail cards, the subject panel's edit cards) but is driven by the panel's own buttons and by
`show(section)`, never by a second column of toggles.

### Access-control backend — `ShiroDSDomainSecurityManager` (io-xlogistx `shiro`)
`NoSneakStore.bootstrap(new ShiroDSDomainSecurityManager(store))` (also behind
`Main.createDomainSecManager`) builds io-xlogistx's Shiro-backed `DomainSecurityManager` over the
encrypted H2 `H2PDataStore` and passes it to `AppContext` → `Session`. It registers `CIPassword`
and `SubjectAPIKey` itself, creates every subject **with its subject key** (so the store's
configuration must carry the `KeyMaker` with the master key — `NoSneakStore.secure`), runs its own
store access in the system context, and implements the full model — subject/principal/credential
CRUD, the per-app permission/role/role-group catalog, grants, the app model. The keying the code
relies on: a password login resolves the principal to its subject and verifies the `PASSWORD`
`CIPassword`; identifiers are keyed by **subjectGUID**, credentials by **principalID** or
**subjectGUID**. Its catalog rows belong to the common app `xlogistx.com-common`, which is why the
bootstrap seeds the catalog before anything else; no-sneak's own app is `xlogistx.com-nosneak`.
Its notes and session log: `zoxweb-datastore/h2p-datastore/SHIRO-DS.md`.

- **Persistent, bootstrapped, no accounts** — data lives in the encrypted H2 file store and
  survives restarts; the catalog and the two apps exist from the first open, subjects do not.
- **`createSubjectID` throws on a duplicate** principal (`"Principal ID already exists"`);
  `registerUsernamePassword` maps that one to `"That username is already taken"` and lets any
  other reason through as `"Registration failed: <root cause>"`.
- **`loginApiKey` always refuses** (user rule 2026-10-03).

> Profile fields (name/DOB) and the address book are stored in the `SubjectIdentifier`'s inherited
> `PropertyImpl` property bag (`getProperties()` → `NVGenericMap`) — name/DOB as flat keys,
> addresses as a nested `NVGenericMapList` — persisted via `updateSubjectID`; the schema itself
> has no such fields.
>
> **Tests** (`src/test/...`, over an in-memory `MockAPIDataStore` built by `TestSecurity`: a
> throw-away vault's master key in the `KeyMakerProvider`, the controller + key maker on the mock's
> configuration as `NoSneakStore.secure` sets them, `NoSneakStore.bootstrap` run). Success paths
> assert `assertDoesNotThrow`, failures assert the thrown `AccessSecurityException` (message = the
> reason): `RegisterRoundTripTest`, `ProfileRoundTripTest`, `APIKeyRoundTripTest` (generate →
> create → read back as the owner, never a login; edit/clear; delete; rotate; vendor domain/app
> normalization + validation on external keys, the fixed scope of internal ones; external-flag +
> provider/base-url/auth-type/header-name metadata), `ChangePasswordRoundTripTest`,
> `IdentifierRoundTripTest`, `AddressRoundTripTest`, `AssistantStorageTest`,
> `SessionAICredentialSourceTest`, `AppIDDefaultTest` (the domain + app-id filters directly), and
> **`DataStoreSetupFlowTest`** on a real installation set up by `H2PSetup` (vault + encrypted H2
> file + `shiro.ini`, access check on, manager attached to the INI realm — the suites where
> the subject binding and the app login gate are enforced), and **`StoreHardeningTest`** on the
> same kind of installation (the chat delete cascade and the duplicate identifier, two rules the
> mock store cannot exercise; 2026-10-27). Subjects the mock-store suites need
> come from `TestSecurity.createUser`, which creates and grants `app_user` as sign-up does.
> Surefire cannot fetch its provider offline here; run them per class in IntelliJ (10 classes,
> 79 tests on 2026-10-21), or through the `.claude/tools` launcher with the app classpath (module
> output dirs + the jars IntelliJ lists for `no-sneak-app`, JUnit 6.1.3).

## `ui.utility` — application services

### `AppContext`
Lightweight per-application service locator. Constructed in `Main.AppFrame` with the
`ShiroDSDomainSecurityManager`, from which it builds the single `Session`; also holds the `Navigator`
(injected by `AppShell` once the card host exists) and, since 2026-11-02, the **theme switcher**
the frame registers (`setThemeSwitcher` / `switchTheme`), so the Settings page can ask for the
pages to be rebuilt without knowing the frame. Accessors: `session()`, `nav()`,
`setNavigator(...)`. Passed down to screens and the menu factory so they share one session and one
navigator.

### `Session`
Authentication/session state built on `PropertyChangeSupport`, holding the shared
`ShiroDSDomainSecurityManager`, the current `principalID` (the username, *not* the GUID; accessor
`getPrincipalID()`), its `subjectIdentifier`, and — since 2026-10-05 — the logged-in Shiro
`Subject`, **kept unbound**. Three things hang off that subject:
- `getDataStore()` — a `java.lang.reflect.Proxy` over the store's interfaces whose every call
  runs inside `try (SubjectSwap swap = new SubjectSwap(subject))`: the h2p store judges each row
  against the subject bound to the *calling* thread, and the callers are `SwingWorker` pool
  threads, so the binding is per call and the pool never keeps a subject. Every screen and
  `AssistantStorage` use this view; the manager's `getDataStore()` is for system work only.
- `asSubject(Supplier|Runnable)` — the same swap around arbitrary work.
- `runAsSystem(Supplier)` — the store controller's system context, for the whole-store
  dump/restore in `SubjectPanel` (the store refuses those from a subject) and for the one
  **app-wide record** below.
Signed out, `subject` is null, the swap binds nothing, and the store returns no rows.

**MAC vendors (2026-10-25, maintainer's spec).** `loadMacVendors()` runs after a login, before
the shell is shown (`NoSneakMain.AppFrame.loadMacVendorsThenShow`): in the system context it
looks for the `DataContent` whose `full_name` is `Mac-Vendor-Content` (`MAC_VENDOR_CONTENT_NAME`);
missing → `OUIDB.getRawContent(OUIDB.XLOG_MANUF_URL)` downloads the Wireshark manuf file
(3.2 MB, ~58k entries), which is stored as that row (`source_id` = the URL, `data` = the bytes)
after a throw-away `OUIDB` has parsed it to at least one entry (an error page is refused and not
stored); either way the bytes go into `NSNetUtil.MAC_VENDORS.load(...)`, the process-wide table
`ScanReport` consults for the host JSON's `macVendor`. The row has **no owner** on purpose: read
and written under `runAsSystem`, so every subject shares it and the first one to log in does not
own it — the one exception to the "everything is subject-scoped" rule in *Data boundary*. Loads
once per process; a download failure throws `IOException`, nothing is stored, the next login tries
again. The download sits behind a package-private seam (`setMacVendorSource`) so
`SessionMacVendorsTest` runs against a real store without reaching wireshark.org.
`syncMacVendors()` (the Settings page's Sync button) downloads again on demand, replaces the row's
bytes (`update` on the full row, a `synced_ts` property stamped on it — the store sets
`last_update_ts` on insert too, so that column cannot tell a sync from the first store) or creates
it, and `load`s the live table — which only adds or replaces entries, so a scan running at that
moment keeps resolving. `macVendorStatus()` is the projected read behind the page's status line
(entries in the live table, `creation_ts`, the `synced_ts` property).

**Listeners and threads (2026-12-06).** A login fires `authenticated` on the worker thread
that ran it (`UnlockPanel`'s `BackgroundTask`); a sign-out and the theme switch's replay fire on
the event thread. A listener that touches components wraps its body in
**`AppContext.onEventThread(Runnable)`**: run at once on the event thread, queued to it
otherwise. Four listeners did not hop and changed components from the login worker until that
day: `AppShell`'s two (header, sidebar and cards; the status bar), `SubjectPanel`'s (the
Password, Identifiers and Addresses lists and the name fields) and the frame's `authListener`
in `NoSneakMain`. The other panels already used `invokeLater`. Sign-out and the theme switch
run exactly as before. Checked with `PageHeadActionsTest`, `ThemeSwitchReloadTest`,
`UnlockPanelSignInTest` and `SessionListenersTest`; a login was not tried in the running app.
The thread rule that goes with it (the maintainer, same day): store calls started from the GUI
stay on Swing workers (`BackgroundTask`), TaskUtil is for the scan and the provider calls.
Stated in full later that day: TaskUtil takes **short tasks that end** (under about 45 to 60
seconds, a deterministic outcome: a connect, a close, incoming data), whose worker is released
and reused; work that lasts for the life of a session or of the application gets a regular
dedicated thread, never a pool worker. JSSH was audited against it the same day
(`sshclient/CLAUDE.md` → *Conventions and gotchas* → *Which thread runs what*). Five
store reads still run on the event thread itself (the chat list, the skills list, the chat's
`+` popup, the provider key picker, the Password and Identifiers lists); left as they are by
decision, to be revisited only if a page visibly stalls.

Result convention: the account/auth mutators return **`void`** and **throw
`AccessSecurityException`** on failure — the exception message is the human-readable reason the
panel shows; success returns normally. This covers `loginUsernamePassword`,
`registerUsernamePassword`, `addIdentifier`, `removeIdentifier`, `changePassword`, `storeAPIKey`,
`changeAPIDetails`,
`rotateAPIKey`, `deleteAPIKey`, `saveProfile`, and the address mutators. `SecurityException` is
**unchecked**, so callers aren't forced to catch it — `BackgroundTask.runCatching` centralizes the
error dialog off the EDT. Failure is thrown, never a broadcast event. Two exceptions:
- **No-op / `void` stubs** — `loginPasskey` / `registerPasskey` are empty stubs; `logout` always
  succeeds.
- **`generateAPIKey()`** returns a `SubjectAPIKey` value and **throws** `SecurityException` when
  signed out (`"Not signed in"`) or on a crypto failure (`"Could not generate a key"`).

Auth (username/password is real against the store):
- `loginUsernamePassword` builds `new Subject.Builder(dsm.getSecurityManager()).buildSubject()`
  and logs it in with a `DomainUsernamePasswordToken(principal, password, false, null,
  NO_SNEAK_DOMAIN_ID, NO_SNEAK_APP_ID)` — the login is scoped to `xlogistx.com-nosneak` (the realm
  loads only the grants of that app; a scoped password login needs no grant to succeed). Any
  failure (unknown or inactive principal, bad password, an invalid principal id from the manager)
  becomes `AccessSecurityException("Invalid Credentials")`. On success it resolves the
  `SubjectIdentifier` by the subject's GUID, keeps the Shiro subject (ending a previous one),
  stores the `principalID` as the realm normalized it, flips `authenticated`, fires the event.
  Nothing is bound to the calling thread. Use `new String(password)`, **not** `Arrays.toString`.
- `registerUsernamePassword` gates on `FilterType.PASSWORD` (throws the rules message on failure),
  persists a bcrypt `CIPassword` via `createSubjectID` (the manager creates the subject key with
  it) and maps the duplicate-principal failure to `"That username is already taken"`; every other
  reason surfaces as `"Registration failed: <root cause>"`. It does **not** auto-login. Sign-up is
  this direct creation, not the manager's registrar path; since 2026-10-21 it grants the no-sneak
  app's **`app_user`** role (`NoSneakStore.grantAppUser`), the one grant the app login gate needs.
- `logout` ends the kept Shiro subject and clears the state; `loginAPIKey` **no longer exists**.

API-key lifecycle (failures throw `AccessSecurityException`; the raw key is sealed by the store
and read back in clear by its owner):
- `generateAPIKey()` — a fresh AES-256 key, URL-Base64 encoded, wrapped in a `SubjectAPIKey`; no
  persistence. Throws `"Not signed in"` when signed out and `"Could not generate a key"` on a
  crypto failure.
- `storeAPIKey(label, description, domainID, appID, rawKey, provider, baseURI, authScheme,
  headerName, external)` — stores the raw key verbatim (`setAPIKey(rawKey)`, no hashing) in a
  `SubjectAPIKey` (`STATUS` = ACTIVE) via `createCredential`. The `external` flag drives the
  scope: when **external** it sets the `external` property `true` and, when **both**
  `domainID`/`appID` are non-blank, records the **vendor's** domain and app as the properties
  `vendor-domain` / `vendor-app` (normalized and validated through an `AppIDDefault`:
  `FilterType.DOMAIN` + `AppIDNameFilter`, lower case) — never as the key's `app_id`, which the
  Shiro manager resolves to an app record of this store; when **not** external it scopes the key
  to `xlogistx.com-nosneak`. An invalid domain/app id → `AccessSecurityException("Invalid domain
  or app ID")`. AI-assistant metadata is written to the property bag via a `putIfPresent` helper
  keyed by the `Session.APIKeyInfo` enum: `provider`, `base-url`, `auth-type`, `header-name`,
  each only when non-blank. Guards: `"Not signed in"` / `"Key cannot be empty"`. *(No key-format
  validation — a malformed paste is accepted as a third-party secret.)*
- `changeAPIDetails(key, label, description, domainID, appID, provider, baseURI, authScheme,
  headerName)` — updates the key in place via `updateCredential`. Unlike create it **sets**
  blanks (passing empty clears label/description) and **rewrites** the metadata properties every
  save — a blank or null value **removes** the entry (`putOrRemove`, 2026-10-27; it used to write
  `""`, a provider the assistant could not resolve any better than a missing one); when both
  `domainID`/`appID` are non-blank **and the key is external** it records them as
  the vendor properties (invalid pair → thrown); an internal key's scope is not editable.
- `isExternalKey(key)` / `providerOf(key)` / `baseUrlOf(key)` / `authTypeOf(key)` /
  `headerNameOf(key)` / `vendorDomainOf(key)` / `vendorAppOf(key)` — read the metadata back off
  the property bag via the `APIKeyInfo` enum.
- `rotateAPIKey(key)` — generates a fresh secret, replaces the stored one via `updateCredential`
  (old key stops working). Guards against persisting a `null` secret.
- `deleteAPIKey(key)` — deletes the credential via `deleteCredential`. Guards: `"Not signed in"` /
  `"Empty Key"`.

Addresses (stored as an `NVGenericMapList("addresses")` in the subject's property bag — each
address its own `NVGenericMap` with keys `label`/`street`/`city`/`state`/`postal`/`country`).
`NVGenericMapList` was chosen because it was the one list container the property-bag serializer
round-tripped — an `NVEntityReferenceList` of `AddressDAO` was silently dropped on write. *(Worth
re-verifying the round-trip on the H2P datastore.)*
- `getAllAddresses()` — the live `List<NVGenericMap>` (empty when signed out); returned maps are
  the stored instances, so mutating one and calling `changeAddressDetails` persists the edit.
- `addAddress(NVGenericMap)` — creates the list on first use, appends, persists via
  `updateSubjectID`.
- `changeAddressDetails(NVGenericMap)` — persists after an in-place mutation. Guarded: the map
  must be in the stored list (identity check), else throws `"Address not found"`.
- `deleteAddress(NVGenericMap)` — removes by reference and persists.
  All throw `"Not signed in"` when signed out (the one guard, `requireSignedIn`, 2026-10-27).

Account data (backed by `DomainSecurityManager`, keyed off the signed-in subject):
- `getAllPrincipalIDForLoggedInUser()` — identifiers, via
  `lookupAllPrincipalIdentifiers(subjectIdentifier.getGUID())`; empty when signed out.
- `getAllCredentialForLoggedInUser()` — credentials, via `lookupAllPrincipalCredentials(principalID)`.
- `getAllCredentialForUserByType(CredentialInfo.Type)` — credentials of one type, via
  `lookupCredentialsBySubjectGUID(subjectIdentifier.getSubjectGUID(), type)`; guards both null args.
- `addIdentifier` — the signed-in guard, then `addPrincipalID`; validation is the manager's (a
  blank is `"Invalid principal ID: …"`, one already in use — by any subject — is
  `"Principal ID already exists: …"`, backed by the store's unique index), so the session adds no
  guard of its own (the commented-out ones went on 2026-10-27; `StoreHardeningTest` pins the
  duplicate on a real store, the mock cannot refuse one).
- `removeIdentifier` — rejects a `null` principal (`"Identifier cannot be empty"`), the signed-in
  guard, then `"Cannot remove the only identifier"` when the subject has one left (the manager
  refuses that too, under a row lock, as a bare `false` → `"Could not remove identifier"`), then
  `deletePrincipalID`. If you remove the identifier you logged in as, it **repoints `principalID`**
  to a survivor so credential lookups keep working.
- `changePassword` — verifies the current password, validates the new one, then updates the
  existing `CIPassword` **in place** via `updateCredential(subjectIdentifier, credential)`
  (the entity keeps its GUID) — atomic, never a password-less window. Also refreshes the
  credential's **`canonicalID`** (the `$2a$…` bcrypt string validation reads); updating only
  salt/hash/rounds would leave the old password working.
- `saveProfile(Map)` / `loadProfile(String...)` — name/DOB only (flat keys) in the subject's
  property bag, persisted via `updateSubjectID`.

Scan data (`ReportContent` / `ProbeType`, both from `xlogistx-scan`'s
`io.xlogistx.scan.data`, owner-scoped by subjectGUID and stored in the same H2P
`APIDataStore`). `saveScanResult` / `saveProbe` branch on `getGUID()` — non-empty updates and
stamps `lastTimeUpdated`, empty stamps the owner and inserts — the same upsert-by-GUID shape
`AssistantStorage` uses, and for the same reason (see the timestamp note in `ai-model/CLAUDE.md`).
`getAllScanResults` / `getAllProbes` return empty when signed out. `ProbeGroup`
(2026-11-01, the probe groups: name, description, a set of probe names) has the same four
methods — `saveProbeGroup` / `deleteProbeGroup` / `getProbeGroup` / `getAllProbeGroups` — in
the same shape; `SessionProbeGroupTest` pins save, update-in-place, delete and the subject scope
on a real store. **`seedBundledProbes(force)`** (2026-11-02) is the one-time copy of the bundled
probes into the subject's rows — run by `loginUsernamePassword` with `force=false` (the marker
`PROBES_SEEDED` on the subject identifier's bag makes it a no-op after the first time), by the
library's *Restore bundled probes* with `true` (only the missing names, never an overwrite);
`probesSeeded()` reads the marker. See *ScanPanel* → *One probe source*.

> **`getAllScanResults()` is a projected read** — it names its columns and **omits `content`**,
> because a single `/24` report is ~53 KB of JSON and the list only renders a name, the command
> and a timestamp. That creates the same save-path obligation `getAllCaptures` has:
> `saveScanResult`'s update branch is `ds.update`, which writes every column, so it **throws**
> rather than nulling `content` if handed a row that came from the list. Anything that needs the
> body — view, send-to-chat — must re-read through `getScanResult(guid)` first and handle a miss.
> `getAllProbes` is deliberately *not* projected: probe bodies are small and the editor needs them.

The scanner also borrows a **shared `NIOSocket`** from the session. `getNio()` opens it on first
use (a subject who never scans never pays for a selector and its reader threads) and throws an
`IllegalStateException` if it cannot, rather than leaving a null field for a later NPE;
`closeNio()` is called from `AppFrame`'s `windowClosing` alongside the datastore. It is built on
`TaskUtil.default*`, so this class is the app's composition root for those pools in the same way
`NMap.main` is the CLI's.

State changes fire an `"authenticated"` property event; listeners subscribe via `onAuthChange(...)`;
`replayAuthenticated()` fires it again as true while signed in and `removeListeners()` drops every
listener of the session (2026-11-02, both for the theme switch's rebuild of the pages;
`SessionListenersTest`, `ThemeSwitchReloadTest`)
— how `AppFrame` toggles the menu bar and `AppShell`/`SubjectPanel` react on login/logout.
API-key mutations (`storeAPIKey` / `changeAPIDetails` / `rotateAPIKey` / `deleteAPIKey`) also fire
a `"credentials"` event (`onCredentialsChange(...)`), which is how a key created or deleted from
the **AI assistant's** Providers page shows up in `SubjectPanel`'s Credentials list without a
re-login. `loadMacVendors()` and `syncMacVendors()` fire a `"macVendors"` event
(`onMacVendorsChange(...)`, new value = the table's size; 2026-10-27) that the shell's status bar
follows. The mutators run off the EDT, so those events fire off the EDT too — listeners hop via
`SwingUtilities.invokeLater` before touching Swing. **`setAssistantEnabled` deliberately does not
fire it**: the assistant flips that property on every provider add/remove and nothing on the
Credentials page renders it, so broadcasting would be a refresh storm for no visible change. `SubjectPanel`'s logout branch also resets
the section selector back to **Profile** (`cardStack.show("Profile")` + re-selecting the toggle),
so a re-login always lands on the profile view rather than whatever section was open at logout.

### `SessionAICredentialSource` (in `ui.assistant`)
The adapter that lets the `ai-assistant` module reach NoSneak's keys without depending on
`no-sneak-app` — it implements `io.xlogistx.nosneak.ai.AICredentialSource` over a `Session`. Its
`APIKeys()` walks `getAllCredentialForUserByType(CredentialInfo.Type.API_KEY)` and returns every
API key as a `List<APIKey<String>>` (the module reads the AI metadata off each key's property bag
itself, e.g. `getProperties().getValue("provider")`). Returns an empty list when signed out. It
also implements `enabledAPIKeys()` (the subset the subject has linked to the assistant) and
`setEnabled(key, on)`, which persists the choice on the credential's `assistant-enabled` property
via `Session.setAssistantEnabled` — so a key is used only once picked, never auto-added. Together
with `AssistantStorage` this is where the app meets the AI-assistant module; the dependency is
one-way.

### `AssistantStorage` (in `ui.assistant`)
The `io.xlogistx.nosneak.ai.AIRepository` implementation — persistence for chats, skills,
**`AIProviderConfig` rows** (a configured provider: key GUID + type + base URL + default model +
enabled label; see `ai-model/CLAUDE.md`), **and `AICapture` rows** (saved screenshots) —
constructed from the `Session` and reading **`Session.getDataStore()`** off it (the subject view:
each call binds the signed-in Shiro subject, which the store's access check and field encryption
need on the assistant's own executor threads too), owner-scoped by `subjectGUID`. `saveChat` / `saveSkill` /
`saveProviderConfig` / `saveCapture` all branch on **`getGUID()`**: non-empty → `ds.update`,
empty → stamp the owner and `ds.insert` (the store assigns the GUID). This must be `getGUID()`,
**not `getReferenceID()`** — `referenceID` is deprecated in zoxweb and the H2P store never sets
it, so branching on it made every save an insert and duplicated the row on each edit. The same
GUID keying is what `AssistantContext`'s canonical caches rely on; see the identity note in
`ai-model/CLAUDE.md`. `getAllChats` / `getAllSkills` return empty when signed out.

> **`getAllCaptures` is a projected read** — it names its columns explicitly and **omits
> `image`**, so list rows carry a thumbnail but no full png. Since `saveCapture`'s update branch
> is `ds.update`, which writes every column, saving a row that came from `getAllCaptures` nulls
> the stored image. Anything that mutates a capture must re-read it through `getCapture(guid)`
> first — and must handle that read returning **null** (signed out, or deleted meanwhile) rather
> than falling back to the projected instance.

Both saves also **stamp `lastTimeUpdated` on the update branch only**. The store's
`MetaUtil.initTimeStamp` writes a timestamp *only when the current value is 0*, so it sets
creation once and never advances "last updated" — the History rows' `updated` column would
otherwise show the insert time forever. Stamping only on update (not insert) keeps creation and
update from landing a millisecond apart on a fresh row. See the timestamp note in
`ai-model/CLAUDE.md`.

> **Every delete cascades** (`withReference=true` on all four; since 2026-10-27 for chats and
> skills). The H2P cascade is DB-driven: it collects the stored row's references before deleting
> it and follows them down, keeping any child another row still references, so a deleted chat
> takes its `ai_message` / `ai_request` / `ai_response` (and attachment) rows with it. Until that
> day `deleteChat` passed `false` and every message row of a deleted chat stayed in the database.
> `StoreHardeningTest` pins the cascade on a real `H2PSetup` installation (the mock store has no
> references to follow).
>
> **Tests** (`AssistantStorageTest`, 9 green, over `TestSecurity`'s mock store): insert assigns GUID +
> owner, update stamps `lastTimeUpdated`, save is an upsert by GUID (an edit must not duplicate
> the row), skills mirror chats, signed-out reads return empty, and — for provider configs — a
> full field round-trip, **one key backing several configs**, upsert-by-GUID, and delete.

### `Navigator`
Routes a `Screen` (`SCAN, SCAN_HISTORY, PROBES, CHAT, CAPTURE, SKILLS, PROVIDERS, PROFILE,
API_KEYS, SETTINGS, ACL` — the sidebar's items, in order; each carries its sidebar label through
zoxweb's `GetDisplayName` (2026-10-26) and a one-line purpose through `GetDescription` (2026-10-27,
the sidebar and View-menu tooltips); `CHAT_HISTORY` went on the 26th with the merge of Chat
History into Chat) to a `Route(ref, card, section)` — since 2026-10-27 the shell registers the
hosting *panel* (`register(screen, panel, section)`), the navigator adds it to the content host as
a card the first time a screen names it and keeps a `ComponentRef<Screen>` over it (`ref(screen)`,
`isShowing(panel)`; the shell's `CARD_*` names are gone):
`show(screen)` flips the `CardLayout` to the card, runs the section `Runnable` (the panel's
`show(section)` / `showPage(page)`), records `current()` and tells the `onShow` listeners;
`sync(screen)` records a move a panel made by itself and tells the listeners without running the
route. `AppShell` registers every route; a screen without one throws. EDT only.

### `CardStack`
A small wrapper around a `CardLayout` + backing `JPanel` for **in-panel** section switching
(distinct from the top-level `Navigator`). API: `view()` returns the card host, `add(Component,
name)` registers a card, `show(name)` flips to it. Used by `LoginPanel`, `SubjectPanel`, and
`SubjectSecManagerPanel`.

### `PanelBuilder`
Shared Swing layout helpers:
- `buildHorizontalSplitView(left, right, divLocation, resizeWeight)` — a configured `JSplitPane`.
- `buildDefaultSplitPanel(content, JComponent...)` — the master–detail shell: a left sidebar of
  sidebar rows and the supplied `content` on the right. Every `JToggleButton` joins one
  `ButtonGroup`; **anything else** (a `JSeparator`, a header label) is laid out but not grouped,
  which is how the assistant divides its nav into sections. Do not also build your own
  `ButtonGroup` over the same buttons — a button model holds exactly one group reference, so the
  second `add` silently replaces the first.
- `row(label, JButton...)` / `row(label, subtitle, JButton...)` — a list row; the subtitle
  variant stacks label over a muted second line in a `BoxLayout` (this is what `ListSection`'s
  `.sublabel(...)` renders through). A null/empty subtitle returns the single-line row.
- `buildJPanelWithFields(JComponent...)` — a single-column `GridBagLayout` form.
- `detail(title, onBack, content)` — a back-linked detail view (change-password, edit-API-key). Its
  body is a `MigLayout` single left-aligned column so fields keep their preferred size.
- `title(text)` — a heading `JLabel` styled via FlatLaf `STYLE_CLASS` `h2`.
- **Two-column form helpers** (used by the sectioned Add-API-key form): `textField(placeholder[,
  width])`, `sectionHeader(title)`, `addRow(form, label, field)` (into a `MigLayout("wrap 2",
  "[left][grow,fill]")` grid), `addSection(form, title)` (full-width header + `JSeparator`).
- Also `row(...)`, `group(...)`, and `listPage(...)` — the last superseded by `ListSection` for
  data-driven lists, kept only for static ones.

### `ListSection`
A titled, refreshable list component, built through a fluent builder:
`ListSection.of(Supplier<List<T>>)` plus `.title(...)`, `.description(...)`,
`.label(Function<T,String>)`, `.sublabel(Function<T,String>)`, `.addButton(label, onAdd)`,
`.onEdit(...)` / `.onRemove(...)`, extra `.action(RowAction)`s, `.emptyText(...)`, and
`.scrollable()` / `.search(placeholder)`. `refresh()` rebuilds every row from the supplier — call
it after any mutation. Omitting `.addButton` omits the add button (the read-only Password
section); a row with no handlers is a plain label line (empty states).

- **`.description(...)`** is a panel-level blurb under the title (a wrapping `JTextArea`, not a
  `JLabel`, so long copy wraps to the panel width instead of stretching it). Per *item* detail is
  `.sublabel(...)`, which is a different thing.
- **`.sublabel(...)`** renders a muted second line **under the row's own label** — 2pt smaller,
  `Label.disabledForeground`, via `PanelBuilder.row(label, subtitle, buttons...)`. A null or empty
  result falls through to the single-line row, so one list can mix one- and two-line rows; a
  two-line row also drops the fixed 36px height cap.
- **Convention: the label is the identity, the sublabel is the metadata.** Don't cram
  `name · type · date` into one label — split it. `filter()` matches label **or** sublabel, so
  nothing falls out of search when you move it down a line.
- **A sublabel lambda runs per row, on the EDT, on every refresh and every keystroke in the search
  box.** Keep it to fields already in memory — no store queries.

> `.label(...)` **assigns**, it does not accumulate — calling it twice silently drops the first
> lambda. `.search(...)` filters client-side over the supplier's list, which is why History and
> Skills can search without any store support.

### `BackgroundTask`
A `SwingWorker` helper so blocking work never runs on the EDT. `run(owner, toDisable, work,
onDone)` runs `work` (a `Callable<T>`) off the EDT and delivers the result to `onDone` on the EDT,
disabling `toDisable` while in flight. If `work` throws, it shows an error dialog instead — a
`SecurityException`'s message as-is (expected validation failure), anything else prefixed
`"Unexpected error: "`. `runCatching(owner, toDisable, work, onSuccess)` runs a throwing `work` and
**only on success** runs `onSuccess` on the EDT. Post-work UI (refresh, navigation, confirmation
dialogs) belongs in the `onSuccess` callback so it runs after the work completes.

## How it fits together

```
Main.AppFrame
  └─ AppContext ── Session (auth state, PropertyChange events)
                └─ Navigator (CardLayout screen switching)
  ├─ MenuBarFactory.buildMenu(ctx)   → View menu drives Navigator; File → Sign out, Exit
  └─ AppShell(ctx)                   → CardLayout host for all screens
        ├─ LoginPanel           (LOGIN)   → Session.login*/register*  ──┐
        ├─ PQCRegistryPanel     (MAIN)                                  │ onAuthChange
        ├─ SubjectPanel         (SUBJECT)                               │  → nav to SUBJECT
        ├─ SubjectSecManagerPanel (MANAGER)                            │  + show menu bar
        ├─ ScanPanel            (SCAN)     → xlogistx-scan engine       │  (logout → LOGIN)
        │        │      ▲                                              │
        │        │      └── addSaveTarget("probe", …)  ── response → probe
        │        └───────── sendToChat(content, name) ── report → chat  │
        └─ AssistantPanel       (ASSISTANT) ← AssistantContext          │
                                                              Session ◄─┘
```

The flow is event-driven through `Session`'s property-change events: screens and the frame react
to auth changes rather than calling each other directly, with `AppContext` providing the shared
`Session`/`Navigator` and `Navigator` centralizing top-level screen transitions (in-panel section
transitions go through each panel's own `CardStack`).

## Target behaviour (not yet built)

Design intent for the parts of `SubjectPanel` that aren't built yet.

### Tier toggle (Simple / Technical)
A single Technical-mode flag mirrored in two synced controls: the `Mode` menu's "Technical Mode"
checkbox and a top-right toggle in `SubjectPanel` — **neither wired yet**. **Technical** reveals
underlying detail (schema field names, `NS*` tokens, SPKI fingerprints, KEM/algorithm specifics);
**Simple** hides them. Presentational only — it changes *how much* is shown, never *what you can
do*.

### Login-credential types
Intended per-type behaviour (today **Password** and the **full API-key lifecycle** are built;
**passkey** is not):
- **Password** — *write-only*: never shown or recovered; the only op is *replace*. Stored as a
  verifier.
- **API key** — built: create → edit → rotate → delete; **not a login** since 2026-10-05. The
  store seals the secret at rest under the owner's key chain and serves it in clear to its
  logged-in owner, so the `editAPI` card can still reveal/copy it on demand.
- **Passkey** — only the *public key* is held; manage = view device + remove.

> **API-key ↔ subject linkage.** A key is keyed by **`sak.getSubjectGUID()`** — the same
> subjectGUID keying password credentials. So an API key **survives identifier churn**: removing
> the identifier it was minted under does not orphan it. The keys no-sneak generates itself
> (`generateAPIKey`, the hidden "Generate local" path, `rotateAPIKey`) existed for the API-key
> login that is gone; they still work as plain stored secrets scoped to `xlogistx.com-nosneak`,
> and whether to drop them or turn them into signing keys is decision D5 of the plan, open.

### Identifier & profile metadata
All target-only, because the model has nowhere to store them: per-identifier **status**
(primary/alias/verified) and **type** (email/username/handle), identifier **rename**,
**verification-before-active**, a minimum-one-email rule, and a gated **Canonical ID** field.
`PrincipalIdentifier` carries just the id string.

## Needed fixes / updates

### Register flow (`UnlockPanel`, step 2)
- **Confirmation warning on Register.** Clicking **Register** should prompt a confirmation dialog
  before proceeding (e.g. "Register using this email / username?"). Register currently proceeds
  straight to the filter/persist call.

### Subject panel (`SubjectPanel`)
- **Tier toggle not wired.** The `Mode` menu's "Technical Mode" `JCheckBoxMenuItem` has no action
  listener, and `SubjectPanel` has no toggle. Add the toggle, back both controls with a single
  shared flag, and make Simple/Technical actually show/hide the underlying detail.
- **Principal ID needs a status.** Each identifier should carry a status (primary / alias /
  verified / pending) shown in the Identifiers `ListSection` and settable from its edit
  affordance. Blocked on the model: `PrincipalIdentifier` holds only the id string.
- **Address mandatory-field convention.** The address card blocks saving unless at least a **Label
  or Street** is filled. Still target-only: a consistent convention across profile + address forms
  marking mandatory fields with a trailing `*` and everything else explicitly optional.

### Scan panel (`ScanPanel`)
- **`ProbeType` carries one param.** Just `definition` (`ProbeContent` with a `content` param
  until the maintainer renamed it on 2026-11-02, table `probe_type`); the Probe library parses every stored
  blob once per reload (`ProbeLibraryModel.rows`, off the EDT) to show service, ports and
  priority. Adding columns is no longer a store hazard — H2P has done `ALTER TABLE ADD COLUMN`
  for a new param since 2026-09-23 — so the only reason left to add them is a search that
  should not parse. Not pressing.
- ~~**A scan cannot be cancelled.**~~ **Done 2026-09-11:** the Stop button cancels through
  `NMapScanner.ScanHandle`, and a timeout cancels too.
- **Reports go on the wire as JSON.** `send to chat` attaches the stored render verbatim, so a
  `/24` is ~53 KB (~15k tokens). The `NORMAL` render is far more compact and more legible to a
  model, but the `ScanReport` is not stored — only its JSON — so switching means also persisting
  the normal render at scan time. Cheaper to decide before the store fills up.
- ~~**`ScanPanelTest` is an empty `try {} catch {}`**~~ — it pins `ProbeSelection` (ticks → config,
  identity keys, no-ticks = no probing) since 2026-10-24.
- **The probe editor's title field is now output, not input** — `fillProbe` overwrites it from the
  parsed definition. **Done 2026-10-26:** the field is gone; the editor shows the parsed name as a label.

### ACL Tool (`SubjectSecManagerPanel`)
- **All tables are empty stubs** and **search is not wired.** Bind the Subjects / Permissions /
  Roles / Role groups / Grants tables to the `DomainSecurityManager` catalog (`getPermissions()`,
  `getRoles()`, `getRoleGroups()`, the grant getters) and make the per-section search bars filter.
  The backend exists; the H2 store has no seeded catalog data.

### Hardening
From a review pass over the app's own code (issues fixable here, not in the zoxweb dependency),
ordered by priority.

- ~~**A third-party key can be stored without the `external` flag**~~ — **fixed.**
  `Session.storeAPIKey` now writes the `external` property unconditionally in the external
  branch (the AppID attachment stays conditional on both parts being present), so an imported
  vendor key always reads external and `rotateAPIKey` can never overwrite a secret NoSneak did
  not mint. Guarded by `APIKeyRoundTripTest.createSkipsAppIDWhenOnlyOnePartProvided` and
  `SessionAICredentialSourceTest`. `storeAPIKey` also **returns the created `SubjectAPIKey`**
  now — `SessionAICredentialSource.addAPIKey` (the assistant Providers page's New Key path)
  needs it to enable the key and hand it back for discovery.
- ~~**`loginAPIKey` can authenticate with a null principal**~~ — **fixed.** Zero identifiers now
  clears `subjectIdentifier` and throws instead of flipping `authenticated`.
- ~~**Clipboard secret never cleared**~~ — **fixed 2026-10-27.** Both **Copy** actions of
  `SubjectPanel` go through gui-audio's `GUIUtil.copyToClipboard(text, SECRET_CLIPBOARD_MILLIS)`:
  a one-shot Swing `Timer` wipes the clipboard after 60 s, and only when it still holds exactly
  that secret (`clearClipboardIfHolding`; a later copy by the user is left alone). The tooltip
  says so. `GUIUtilClipboardTest` pins the guard on a private clipboard.
- **`char[]` secrets are never zeroed** (`LoginPanel`/`SubjectPanel`). Wipe the arrays
  (`Arrays.fill(pwd, '\0')`) in a `finally`. Partial only: `Session` immediately does `new
  String(secret)` for the backend API, and that immutable copy can't be wiped — so this shrinks
  the exposure window but can't close it without a `char[]`-accepting backend.
- ~~**Inconsistent signed-in guards in `Session`.**~~ — **fixed 2026-10-27.** One private
  `requireSignedIn()` (both fields, one wording `"Not signed in"`) replaced the twelve inline
  checks and their three spellings; the tests that pinned `"Not Logged in"` follow.
- ~~**Identifier validation was dropped.**~~ — **settled 2026-10-27.** The backend enforces both:
  `addPrincipalID` refuses a blank and a duplicate (store unique index), `deletePrincipalID`
  refuses the last principal in a transaction. The commented-out guards are deleted;
  `addIdentifier` gained the signed-in guard it lacked and `removeIdentifier` a readable
  `"Cannot remove the only identifier"` ahead of the manager's refusal. `StoreHardeningTest`
  covers the duplicate on a real store.
- ~~**`showEditAPIKey` calls `setText(null)`**~~ — gone; no `setText(null)` remains in `SubjectPanel`
  (verified 2026-10-26).
- ~~**External favicon fetch on the login screen** (`LoginPanel`)~~ — gone with the redesign: the
  app fetches nothing at start-up and `LoginPanel` is `UnlockPanel` now (verified 2026-10-26).

### Correctness issues found in the last review pass (`no-sneak-app`)

- ~~**The Edit-API-key card shared the Add dialog's provider combo**~~ — **fixed.** `inProvider`
  was on both the add input card (rebuilt per dialog open) and the edit card (built once), so
  Swing's one-parent rule let Add steal the control, the edit card read *its* selection on save
  (silently rewriting the key's `provider`, which is what `AIAPIProvider.resolveType` keys off),
  and `Objects.requireNonNull(getSelectedItem())` threw after a cancelled Add. `keyProvider` is
  now an editable `JComboBox` owned by the edit card — it was already being populated, just
  never displayed. Both call sites read through `comboText(...)`, which takes the **editor's**
  item when the combo is editable, so a typed custom provider is not dropped when you click
  Save without committing.
- ~~**Deleting a chat orphans its message rows.**~~ — **fixed 2026-10-27**: `deleteChat` passes
  `withReference=true`; the cascade semantics were read off `H2PDataStore.deleteByGuid` (DB-driven,
  shared children kept) and `StoreHardeningTest` pins the result on a real store.
- **Clearing the Provider field unlinks a key from the assistant** — by design, and reported:
  `reloadProviders` says "unrecognized provider type" at login while `assistant-enabled` stays
  `true`. Since 2026-10-27 `changeAPIDetails` removes the entry instead of writing `""`, so the
  key reads as *no provider* rather than an empty one; same behaviour, clean property bag.
- ~~**Every registration failure reads "That username is already taken"**~~ — **fixed 2026-10-05**:
  only the duplicate-principal failure maps to it; anything else reads
  `"Registration failed: <root cause>"` (which is how the ≥ 8-character principal rule showed up).
- ~~**`Main.main` does not handle a failed `connect()`** on the `ds.*` param path~~ — the param
  path now prints the reason and exits with status 2 (no stack trace, no window); the setup
  screen still surfaces it in a dialog.
- ~~**`LoginPanel`'s Enter binding always runs `passwordAction()`**~~ — obsolete: `LoginPanel` was
  replaced by `UnlockPanel` in the 2026-10-24 redesign, which has one password form and no
  ancestor-level Enter binding (verified 2026-10-26).

> Considered and **not** treated as issues: menu items are unreachable while signed out (the whole
> `JMenuBar` is hidden until auth); values render in `JTextField`s with no HTML, and AppID/domain
> are filter-validated. **Re-check for the H2 store:** the store is now **SQL** (H2), so injection
> safety rests on `H2PDataStore` issuing parameterized JDBC rather than string-built SQL — confirm
> that before relying on it. Store location/credentials come from the `ds.*` params or the setup
> screen, not a hardcoded URL.
