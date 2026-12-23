# Pending issues

*The open-work index for the repo. The first section is the whole open list as of 2026-10-27;
everything under* History *is the dated record of how it got here and is not an open list. Per-area
detail lives in the module `CLAUDE.md` files, named below.*

> **Operating scope first:** the repo root `CLAUDE.md` → *Operating scope* states what this tooling
> does and does not do (assessment and detection only — no exploitation, credential attacks, DoS,
> or evasion). Nothing on this list may cross that line.

## Open now (2026-10-27)

**Maintainer's own items**
1. **Live checks owed**, in the order the features landed:
   - (2026-12-14, a chat's PDF by email) *Account → Email*: add the Mailgun server (host, 587 or
     465, the SMTP user and password), **Send test message** to your own address arrives; on the
     Chat page the envelope button (under the Model box; icon only since 2026-12-20) sends the whole chat as a PDF, **Select messages**
     then *Send selection by email* sends only the selected ones, the envelope under a reply
     sends that reply; the question names the server and every recipient and Cancel sends
     nothing; a wrong password reads *The mail server refused the user name or the password*.
     No message has gone to a real mail server yet. zoxweb-core: `HTTPMediaType.APPLICATION_PDF`
     listed the extension `json` instead of `pdf`: fixed in zoxweb-core's source on 2026-12-14
     at the maintainer's request and its jar reinstalled; the `.pdf` check in
     `SMTPSender.attachmentType` is removed, so install zoxweb-core first.
   - first sign-in downloads the Wireshark vendor list and a LAN scan names vendors; the next
     sign-in does not download; *Account → Settings → Sync MAC vendors* replaces the list;
   - a scan with no probe chips sends no probe traffic; ticking *Service detection* fills the strip;
   - Probe library: *Write with the assistant* on an open chat, then *Save as probe* on the reply;
     (2026-11-02, one probe source) a first sign-in on a fresh installation lists the 18 bundled
     probes as *bundled copy*, a scan with `ssh` ticked identifies as before and its report carries
     no shadow warning, Delete `ssh` then *Restore bundled probes* brings it back alone, renaming
     `http` in the editor renames it in its group, renaming it to `ssh` is refused inline; after
     the `ProbeType` rename (same day) a draft named `My-Redis` is refused by Check and Save with
     *name it "my-redis"*, and a store from before the rename (old `probe_content` table, subject
     already marked as seeded) shows an empty library that *Restore bundled probes* refills;
     (2026-11-02, appearance) a switch to Dark on the Settings page with a chat
     open rebuilds the pages and lands on Settings with nothing light left on screen, the
     sign-out screen after a switch is dark too, a switch during a scan snaps back with *Finish
     or stop the scan first*, a text size of 18 survives a restart and Reset returns to 13, a
     Light start after a dark session looks exactly as before;
     (2026-11-03, unlock text size) the unlock screen's *Text size* row in the top-right corner
     grows the whole screen as it is turned, survives a restart (the unlock screen opens at it)
     and its Reset returns to 13, exactly like the Settings control;
     (2026-11-04, password under Profile) the Profile page shows the Password row under Name,
     its pencil opens the change-password form with a back arrow to the profile, a changed
     password signs in and the row reads *changed today*; (2026-11-04, API Keys table page) the
     page lists the keys in a table with the count, the search narrows it, selecting a row shows
     its facts with Edit and Delete on the right, Edit and a double-click open the editor whose
     back arrow returns to the facts, a key added from the assistant's Providers page appears in
     the table without a re-login, and Delete empties the pane back to the how-to;
     (2026-11-06, Reset link) the *Reset* beside Font size on the Settings page and on the unlock
     screen reads *Reset* in full at 13 and at 20, and so do the other links in MigLayout rows
     (*Change*, *Create another account in this store*, the probe library's actions);
     (2026-11-06, Local networks) the link beside Targets on the Scan page opens a menu of this
     machine's IPv4 blocks (the Wi-Fi and wired segments, a VPN's, each once; no loopback), a
     pick lands in Targets and the command, a second pick of the same block adds nothing, and
     *Refresh* at the bottom of the menu shows a VPN or Wi-Fi connected while the menu was open;
     (2026-11-06, no dots) every button reads in full on every page in Light and in Dark, at 13
     and at a larger text size — *New scan*, *Stop*, *Copy*, *New probe*, *New group*, *Add API
     key*, the Sign out button — and a focused button or field is still told apart by its border;
     (2026-11-10, Discovered hosts only) after a discovery scan of the segment, the box on the
     Scan form puts the hosts found up in Targets and the rerun with a probe ticked checks only
     those hosts, names MAC and vendor again, and probes only the ones that answer (power one
     off first: it reads down, with no port line); the same from Scan History with the box
     beside *Scan again* ticked;
   - `postgres-tls` against a real PostgreSQL with `ssl = on` (the version needs `trust` auth for
     the probe's user; otherwise `postgresql-tls-auth-required`, still a completed identification);
   - (2026-10-27, hardening) *Copy* of an API-key secret: the clipboard is blank a minute later
     unless something else was copied since; a deleted chat leaves no message rows behind on the
     installation (`StoreHardeningTest` proves it on a fresh store);
   - (2026-10-27, provider switch) a chat with two linked providers: pick the other one in the
     conversation's *Provider* combo, Send, and the reply's line reads that provider · model
     while the earlier replies keep theirs; with *Send history* ticked the new provider answers
     in context, unticked it sees the new message only;
   - (2026-10-27, send again) the copy icon at the bottom-right of a past prompt puts its text
     in the composer (appended after what is already typed) and Send sends it as a new turn;
     the X at the right end of the input box empties the typed text, leaves the chips, and
     disappears when the prompt is empty;
   - (2026-10-28, model combo) type in the Model box: `mini` narrows the drop-down as you type,
     `gpt*` and `!mini` follow the grammar, `*` shows the embedding and audio models too;
     arrows + Enter and a mouse click pick, Escape puts the chosen model's name back, and
     switching provider with text typed shows the other provider's full list;
   - (2026-10-30, built-in skill) in a chat press +: a *Built-in skills* section offers *Probe
     definition*; ticked, a *Probe definition · skill* chip sits over the composer and the
     reply to "write a redis probe" carries *Save as probe*; the chip's × drops it;
   - (2026-10-30, probe actions) select one of your probes in the Probe library: *Edit* and
     *Delete* sit right of the name at the top of the detail pane; a bundled probe shows *Copy
     to my probes* in the same place;
   - (2026-10-29, hide window) on the Capture page untick *Hide window* and press Capture (N):
     the application stays on screen and an area drawn over it shoots the application; ticked
     again, the window disappears for the sweep as before; the chat's send-time sweep follows
     the same box; with it unticked *Define area* draws over the application too (the overlay
     sits on top of it);
   - (2026-11-01, probe groups) on the Scan page tick ssh and https-pqc, Add probe › *Save
     ticked as group…*, name it `web`: Add probe now shows `web` ticked under GROUPS, unticking
     it clears those two chips and leaves any other; Probe library › *Groups*: the row reads
     `2` probes, its members are badged *bundled*; *New group* with one of your own probes,
     then delete that probe in the library: the group reads `1 (1 missing)`, the member is
     badged *missing*, and ticking the group on the Scan page ticks what exists and puts the
     "no longer exist" note under the command; a scan with the group ticked lists the probes'
     names in the report's `probes`, never the group's.
   - (2026-11-01 evening, UI descriptors) every label, tooltip, placeholder and dialog title now
     comes from an `NSAppUtil` enum through `GUIUtil.applyProp`; headless renders of 11 pages were
     pixel-identical before and after, but the popups and dialogs (Add probe, Save ticked as group,
     Add API key, Add identifier, the Help/About cards, the file choosers) cannot be painted
     headless: open each once and read its labels and tooltips; the Access Control view
     subtitles were reworded to their tab tooltips on purpose. The assistant's pages went the
     same way through `AIAssistantUtil` (nine views rendered identical before and after,
     including the composer's + popup); open the New provider key page, the provider form,
     the Edit chat form and the capture preview once.
   - (2026-12-04, Install in folder) on the Scripts page select a script and an open session,
     press *Install in folder*: JSSH's folder window opens on the server, a picked folder leads
     to the usual confirmation and the file lands there under its own name; Cancel does nothing.
     Tested with a fake controller and JSSH's own live test only, never in the running app.
   - (2026-12-04, Statistics) *Help → Statistics* and the status bar's *Statistics* button open
     the window in the house look, the figures move every second (pick 5 seconds in *Refresh
     every* and they move every 5; the pick is still there after a restart), a click on NoSneak puts the
     window behind and the button brings it back, sign out hides it. The panel was rendered
     headless in both themes; the window itself was never opened (a frame cannot be built headless).
     Since 2026-12-05 the panel is gui-audio's generic `StatisticsPanel`: same check, after a
     Maven reload in IntelliJ.
   - (2026-12-04, UDP scan, in io-xlogistx) a UDP scan on a real network: a closed port reads
     `closed`, a silent one `open|filtered`, 53 and 123 as before; an OpenVPN server **without**
     `tls-auth` is named by the `openvpn-udp` probe. Loopback on Windows only so far; Linux and
     macOS not run.
   - (2026-12-05, several probes in one reply) ask the assistant for a probe of a service on
     TCP and UDP, press *Save as probe* on the reply: both appear in the Probe library and one
     dialog names them; a reply whose two probes share a name is refused with nothing saved.
   - (2026-12-05, searchable Model boxes) Chat › Edit on a chat, and New chat: type `mini` in
     the Model box and the drop-down narrows as in the conversation; the same in Providers ›
     Edit › Default model.
   - (2026-12-05, Settings › Memory) press *Free memory* after a large scan: the line under it
     says what was freed, and the Statistics window's memory figure drops with it.
2. **Run-through on a display** of the pages not yet tried since the redesign: a stored report
   opened from history, API keys, Providers, a chat with chips, a capture, Profile, Settings
   (Backup and Restore), Access control. Since 2026-10-27 that includes what was re-laid out or
   added that day and only checked by headless renders: the merged Chat page, the Profile and
   API Keys forms, the Settings blocks, the About card and Help text, the status bar's vendor
   line after a real *Sync*, and the **tooltips** (sidebar items, View menu, T0 to T5, the
   All / Bundled / Mine and result tabs, Access Control tabs), which a static render cannot show.
3. **Decisions parked with the maintainer:** run tier 2 only after tier 1 fails (the match-first
   sweep's ~18 simultaneous connections lose the `ssh` verdict on hosts with OpenSSH
   `MaxStartups 10:30:100`; measured 2 of 13 SSH hosts on the `/24`); the sibling TCP-ping aborts
   in `NMapScanner.discoverHost` that print a harmless `ClosedChannelException`; P17, the SSL Labs
   vulnerability checklist (pinned, not scheduled); a CI runner that can reach Maven Central.
   (2026-12-04) The two uncommitted UDP changes in `xlogistx-scan` (a selected UDP probe runs on
   its declared silent port; the scan sends one zero byte where the empty datagram never left):
   keep or take out, the maintainer has not said. They do not help with the maintainer's own
   OpenVPN gateway, which has `tls-auth` and answers nobody without its key; a probe signed with
   that key is not planned and the probe format cannot compute one.
4. **Needs a Mac:** `xlogistx-net` M1 (the `observe 60` measurement after the BPF filter fix) and
   M9 (an IPv6 neighbour answering multicast; the arena-shutdown race under sustained capture).

**no-sneak-app**
- Access control page: every table is an empty stub and search is not wired; the
  `DomainSecurityManager` catalog is there to bind to (`SubjectSecManagerPanel`).
- The assistant's job-queue page is a stub and is not offered in the sidebar.
- Register needs a confirmation dialog; the Technical / Simple tier toggle is not wired; an
  identifier has no status (primary / alias / verified; blocked on `PrincipalIdentifier` holding
  only the id string); the required marks (`FormPanel.requiredField`) are on the password and
  API-key forms only, the Profile name form marks nothing and the address form says in a note
  that a label or a street is enough.
- A scan report goes to the assistant as its full JSON (a `/24` is ~53 KB, ~15k tokens); the
  compact `NORMAL` render would need to be stored at scan time. Decide before stores fill up.
- `char[]` passwords are never zeroed after use (`UnlockPanel`, `SubjectPanel`); a partial fix
  only, since `Session` turns them into Strings for the manager.
- Installations written before 2026-10-21 (vault without super-admin, no `shiro.ini`, old table
  names) are refused by `open`: start fresh or write a migration.
- PostgreSQL is the next datastore target (Mongo deprecated 2026-10-25; the Mongo branch of
  `NSCoreUtil` is not to be extended).

**ai-assistant** — the full list is `ai-assistant/CLAUDE.md` → *Known rough edges*; the ones that
lose data or hang: no send cancel (the reply timeout is a Settings value since 2026-10-31, so a
provider that never answers frees Send when it runs out; cancelling in flight belongs in `ai-model`); a failed send loses the attached images;
`CapturePanel.full()` can write an image-less row over a stored capture when the store misses;
`maxTokens` never reaches the wire (commented out upstream in `xlog-api-ai`); auto-named capture
areas can collide; the compare (multi-model) path and chat-scoped skills are unbuilt.

**no-sneak-core**
- The vulnerability-scanning backlog (`xlogistx-scan` → *Vulnerability-scanning
  backlog*): nothing implemented; P17 above.
- HTTP security-header analysis and CNSA 2.0 compliance rules.
- `service/Checker`'s private-IP guard is a literal-prefix match that lets loopback, link-local
  and inward-resolving names through — fix before exposing the REST endpoint.
- An `-O`-style open-port heuristic would need its own flag (`-O` is rejected as nmap's
  fingerprint flag); a native raw-socket layer for accurate port state; end-to-end runtime
  testing of the DM tools.

**no-sneak-net**
- N3: IPv6 unicast-NS re-solicit (the v6 twin of the unicast ARP), small; needs a `dst16`
  overload of `Icmp6.neighborSolicitation`. The Linux v6 wire exists since 2026-09-13.
- M1 and M9 above (Mac).

**Declined, do not reopen:** an antivirus / interception-proxy detection heuristic (Avast's mail
shield fakes open mail ports on every host; scan with it off).

## Where per-area detail lives

| Area | Authoritative detail |
|---|---|
| Scanning engine, deferrals and the vulnerability backlog | `xlogistx-scan` → *Engine reference*, *Vulnerability-scanning backlog*, *Next up* |
| Probe format | `xlogistx-scan` (the one probe-format document; the app shows it and hands it to the assistant) |
| Host discovery | `xlogistx-net` §13.21 (open items per platform; every code item fixed, M1/M9 need a Mac, N3 open) |
| Desktop app | `no-sneak-app/CLAUDE.md` → *Needed fixes / updates*; `no-sneak-app/LOADING.md` for what loads when |
| Assistant | `ai-assistant/CLAUDE.md` → *Known rough edges*; `ai-model/CLAUDE.md` for the interface-shape gaps |

---

## History

*Dated status checks and the 2026-08-13 code review, kept because the Java sources and tests cite
their finding numbers (P6, P14, P23, findings 7 to 10). The checks are not in date order. Nothing
below is an open list; the open list is above.*

*The original handoff note (2026-08-13):* this file was the index of known open work at handoff
time; the "Code review findings" section records issues found in the uncommitted working tree on
that date (scan panel + AI assistant changes, post-`bf072b9`). All ten findings were fixed on
2026-09-11 (wave 1, group ζ). The store followed the datastore's deployment model on 2026-10-21
(`H2PSetup` on a first run, vault + `shiro.ini` + attached manager on every run, `app_user` granted
at sign-up); the 2026-10-05 and 2026-09-20 checks are the two sessions before it.

## Code review findings (2026-08-13, uncommitted working tree)

Ten verified findings from a full review of the pending scan-panel and AI-assistant changes.
Nine confirmed, one plausible. Ordered by severity; the first two are the ones to fix before
anything ships.

### no-sneak-app — ScanPanel

1. **Cross-subject data leak on logout** — `ScanPanel.java:98` *(confirmed)*
   The `onAuthChange` handler only calls `reloadScanResults()`/`reloadProbes()`. It never clears
   `resultText`, `viewScanTextArea`, `nameText`/`commandText`, `lastScanName`, `selectedScan`, or
   `tickedProbes`, and `sendResultToChatButton` stays enabled once set (line 180). Subject A runs a
   scan and logs out; subject B logs in, sees A's full JSON network report, and one click sends A's
   network topology into B's chat and persists it there. `AppShell.java:58-64` resets only the
   assistant on logout — ScanPanel needs a `resetPanel()` like SubjectPanel/AssistantPanel have.

2. **Scan report saved to the encrypted store on the EDT** — `ScanPanel.java:186` *(confirmed)*
   `ctx.session().saveScanResult(r)` runs inside the Run action's done-consumer, which
   `SwingWorker.done()` invokes on the EDT (`BackgroundTask.java:44-58`; `onDone.accept` is outside
   the try/catch). A ~53 KB /24 report is AES-encrypted and inserted while the UI is frozen, and if
   the subject logged out mid-scan, `getSubjectGUID()` is null and the save throws — an uncaught EDT
   exception with no dialog, and the `reloadScanResults()` on line 187 never runs. Violates the
   module rule that all blocking Session calls go through `BackgroundTask.runCatching`; every other
   Session call in this file does it correctly.

3. **Probe names with spaces/commas become scan targets** — `ScanPanel.java:224` *(confirmed)*
   `ProbeDefinitionLoader.validate` only rejects null/empty names (`ProbeDefinitionLoader.java:141-143`),
   and probes now arrive from the AI assistant's editor, where a model writing
   `"name": "Redis TLS handshake"` is ordinary. `effectiveCommand` splices the name into
   `--probes ...`; `NMap.parseCommand` splits on whitespace (`NMap.java:141-145`), so `TLS` and
   `handshake` become scan **targets** — the scanner probes hosts the user never asked for — and a
   comma fans out into bogus probe names. The mangled string is also persisted as the report's
   description and `command` property, so the saved report claims a scan that never ran. Fix at
   depth: apply ticks to the parsed `NMapConfig` directly (`cfg.probeScan(true)`, `cfg.probe(name)`)
   and derive the command string for display only — or forbid whitespace/commas in `validate()`.

4. **Tick state keyed by bare probe name conflates duplicates** — `ScanPanel.java:207` *(confirmed)*
   `tickedProbes` is a `Set<String>` spanning both selector sections, and `fillProbe` accepts a
   stored probe named identically to a bundled one. Ticking either checkbox selects both
   definitions; unticking either deselects both while the other box still looks checked. Worse:
   with 18 bundled probes plus one duplicate-named stored probe, ticking only the 18 bundled boxes
   makes `selected.size() == bundledProbes.size() + countNamedProbes()` (line 223), so the
   all-ticked shortcut emits bare `-sV` and the engine runs the **entire catalog** against a live
   network — probes the user never ticked, with the stored command not reflecting it. Renames also
   orphan ticks (`fillProbe` rewrites the name from the JSON), and the set is never pruned on
   reload or logout.

5. **Re-saving a probe always inserts, and duplicates then run twice per port** — `ScanPanel.java:505` *(confirmed)*
   `saveProbeFromEditor` has no lookup by name or GUID; `Session.saveProbe` inserts whenever the
   GUID is empty. Ask the model to fix a probe and pick "Save as: probe" a second time: the Probe
   Library shows two rows with one name, one tick selects both (lines 210-217), `effectiveCommand`
   emits `--probes X,X`, `buildChecker`'s subset gains both catalog entries
   (`NMapScanner.java:556-563`), and FirstSweep launches both concurrently — two
   connections/handshakes per open port. There is also currently no way to *update* an
   assistant-authored probe at all.

6. **Scan timeout surfaces as `Unexpected error: null`** — `ScanPanel.java:558` *(confirmed)*
   `future.get(timeout, ms)` on a CompletableFuture throws a `TimeoutException` with a null
   message; `BackgroundTask.done()` renders every non-SecurityException as
   `"Unexpected error: " + cause.getMessage()` (`BackgroundTask.java:50-55`) and nothing in
   ScanPanel translates it. Run `10.0.0.0/24 -sV` on a slow network: after the full wait budget the
   subject gets `Unexpected error: null` with no hint it timed out — and the scan keeps running
   unreferenced in the background (no cancel path exists). **Fixed 2026-09-11 (waves 1 + 4): the timeout now shows a clear message AND cancels the scan through `ScanHandle` (row P6); a Stop button cancels on demand.**

### ai-assistant

7. **`ProvidersPanel.reloadIssues` is raced by overlapping reloads** — `ProvidersPanel.java:282` *(confirmed)*
   `Session.loginUsernamePassword` fires `authenticated` synchronously from inside LoginPanel's
   BackgroundTask callable (`Session.java:162`), so AppShell's listener calls `reloadProviders()` —
   and `reloadIssues.clear()` — on the login worker thread, not the EDT. If a provider is blocked
   in `getModelCatalog().refresh()` (HTTP timeout) from the startup reload, a login starts a second
   pass: the `clear()` wipes issues the first pass collected (the "credential no longer available"
   warning is lost), the first `done()` can show the second pass's issues, and two threads
   appending to a plain ArrayList can throw `ArrayIndexOutOfBoundsException` out of the Callable —
   BackgroundTask then skips `onDone`, so `ctx.clearProviders()`/registration never runs and the
   subject signs in with **zero providers**.

8. **Editor commits its baseline before the save target accepts** — `MDEditorPanel.java:518` (now `io.xlogistx.gui.MDEditorPanel` in io-xlogistx/gui-audio, 2026-10-22) *(confirmed)*
   `onSave` runs validator → `commit()` (sets dirty=false, line 540) → `onCommit`. On the
   "Save as: probe" branch, `ScanPanel.fillProbe` can show "Not a valid probe" and return with
   nothing persisted, but the editor already reads clean. The skill branch compensates with
   `skillEditor.markDirty()` on failure (`SkillsPanel.java:153-156`); the probe branch has no
   equivalent, so the next "Save as skill" from a chat bubble sees `isDirty()` false
   (`SkillsPanel.java:183`), skips the "Discard the unsaved skill edits?" prompt, and silently
   overwrites the rejected-but-unsaved probe draft. Related: selecting "probe" while editing an
   existing *skill* routes the skill's edits to the probe handler and discards the skill changes
   with no message.

9. **Every chat send persists the whole chat twice on unordered workers** — `ChatPanel.java:504` *(confirmed)*
   The new pre-dispatch save at line 399 makes the pre-existing unconditional save at line 504
   strictly redundant (same object, no intervening mutation — the response is persisted separately
   in `AssistantCallback.java:46`). The entire AIMessage/AIRequest/AIResponse graph (53 KB+ with a
   scan report attached) is written twice per turn on two independent SwingWorkers with no ordering;
   for a chat whose GUID is still empty, both can take `AssistantContext.saveChat`'s insert branch —
   a **duplicated chat row**, not just doubled I/O. Fix: delete the line-504 save.

10. **Skill validator blocks "Save as: probe" with a misleading error** — `SkillsPanel.java:116` *(plausible)*
    `MDEditorPanel.onSave` runs `validateSkill` (line 517) before the save-target dispatch, and it
    rejects a blank Name with "Give the skill a name before saving." / title "Skill" regardless of
    the selected target. A valid probe JSON saved via "Save as: probe" with Name empty is refused
    with a skill-worded error — even though `fillProbe` passes the typed name to
    `ProbeDefinitionLoader.parse` only as an error-message label and always stores the name from
    the parsed JSON, so the forced input is used for nothing.

## Also known at handoff (pre-existing, tracked elsewhere)

- ~~v1 packages in `xlogistx-scan` are frozen~~ **Merged 2026-09-12; the old packages are gone.** (was: never fix v1 bugs; anything v1 has that v2 lacks
  is a regression. See `xlogistx-scan` for the routing.
- **Vulnerability scanning (A11)** is still the largest v2 gap — checklist in
  `xlogistx-scan` → *Vulnerability-scanning backlog*.
- ~~Named-group enumeration (A12)~~ **Done** — `enumerate-groups` ships (`supported-groups`, `server-group-preference`).
- ~~Stale Mongo default (C1)~~ **FIXED 2026-09-12.** `DMTool` carries no datastore URL at all: it is
  resolved from `db-url=` → `NOSNEAK_DB_URL` → `-Dnosneak.db.url`, and with none set the tool prints
  usage and exits without touching a database (`tools/DMToolTest` pins the order and greps the source
  for any `mongodb://localhost` or `replicaSet=` creeping back).
- ~~**Linux IPv6/NDP** in `xlogistx-net` compiles and has tests but has never been verified on real
  hardware~~ **Verified 2026-09-13** on a segment with 18 v6 neighbours (`xlogistx-net` §13.24).
## Status check (2026-09-09, commit `c082f11`)

A read of the tree against this file and the per-module lists, with the code grepped and the build
run rather than taken from the docs. Nothing below changes the ordering above; it records what has
and has not moved since 2026-08-13.

### Build and test state on the Windows dev box

| Check | Result |
|---|---|
| `mvn -o compile`, all five modules | passes |
| `xlogistx-net` tests (`-DskipTests=false`) | **260 run, 0 failures** on 2026-09-09. On 2026-09-11 Maven could no longer run them either (`surefire-junit-platform:3.5.6` is not cached); the suite — now 38 classes / ~359 tests after §13.22–§13.23 — was run class-by-class through IntelliJ, all green. |
| `xlogistx-scan` v2, `ai-model`, `ai-assistant`, `no-sneak-app` tests | **could not run** — surefire's `surefire-junit-platform:3.2.5` provider is not in the local repository and the local TLS-intercepting proxy blocks the download (`PKIX path building failed`). Environment, not code; `xlogistx-net` runs because its pom pins a surefire configuration that is already cached. |
| CI | **none.** `.github/workflows/no-sneak-net-gates.yml` was deleted in `b21d050` (2026-08-18) and no workflow replaced it. Tests are skipped by the parent pom, so a green build proves compilation only. |

### The ten code-review findings above — all still open at `c082f11`; **all ten fixed 2026-09-11 (wave 1 ζ)**, see the matrix below

Verified in the code, not the doc, at `c082f11`:

- **1, 2** — `ScanPanel.onAuthChange` (line 98) still only calls `reloadScanResults()` /
  `reloadProbes()`; no `resetPanel()`. `saveScanResult(r)` is still on the EDT at line 186.
- **3** — `ProbeDefinitionLoader.validate` (v2, lines 137–143) still rejects only null/empty
  names; whitespace and commas in a probe name still reach `NMap.parseCommand`.
- **4, 5, 6** — `tickedProbes` is still a bare `Set<String>` (line 77), `effectiveCommand` still
  splices names (line 221), and `TimeoutException` is still imported but never translated.
- **7** — `ProvidersPanel.reloadIssues.clear()` at line 282, still unguarded against an overlapping
  reload.
- **8, 10** — `MDEditorPanel.onSave` still runs `commit()` (line 518) before the save target accepts.
- **9** — `ChatPanel` still saves the chat at both line 399 and line 504.

### What the five commits since 2026-08-13 did touch

`5203f0d`, `bfa9bd1` (UDP callback one-liners), `b21d050` (docs + CI deletion), `c082f11`:
empty `sslUpgraded(SSLConfigInt)` overrides added to **twelve** callbacks in v1 and v2 to compile
against an upstream `TCPSessionCallback` change, and `v2/service/Checker` rewritten to reuse the
incoming `ProtoSession` (a `SimpleProtoSession` for anonymous requests) instead of its own
`ScanSession` keep-alive class.

**New item from that commit worth a look:** the twelve `sslUpgraded` overrides are all empty. If
the house library now signals a TLS upgrade through that hook, the `starttls` / `tls-connect`
paths in `v2/runtime/ProbeTCPCallback` and `ProbeSecureCallback` may need to react rather than
ignore it. Unverified either way — check the upstream `TCPSessionCallback` contract before
assuming the no-op is correct.

### Size of the v1 → v2 cut-over

| Slice of `xlogistx-scan` | Files | LOC |
|---|---|---|
| `v2` | 61 | 7.6k |
| v1 (`nmap`, `probe`, `scanners`, `services`, `tools`) | 95 | 16.0k |

~~Four of the fourteen core test files (`scanners/`, `probe/`) target v1 and go with it at merge.~~ Gone with the 2026-09-12 merge; the table above is the pre-merge size.

### Suggested order

1. Findings **1 and 2** (ScanPanel logout reset + save off the EDT) — the data-boundary defects.
2. Findings **3–6** together; all sit in ScanPanel's probe-selection path, and the fix at depth is
   to apply ticks to the parsed `NMapConfig` rather than splicing the command string.
3. Findings **7–10** in the assistant, starting with deleting the line-504 save.
4. ~~`xlogistx-net` §13.21 shared items **S1–S3** (runnable on this box)~~ — **done 2026-09-11**,
   along with every other code item in §13.21 (`xlogistx-net` §13.22–§13.23). See the
   priority matrix below for what is next.
5. Restore a CI workflow that runs the suites somewhere without the proxy.

## Status check (2026-09-12, commits `d1be5f7` Phase 1 update + `20a54f2` Phase 2 update, pushed)

**Start here if you are picking the project up.** Everything from the 2026-09-11 review and the four
fix waves that followed is committed and pushed on top of `9fb8bde`; the tree is clean. Build:
whole project green through IntelliJ (`mcp__idea__build_project`; Maven still cannot fetch the
surefire JUnit provider on this box, so tests run class-by-class through the IDE). Test suite at
these commits: `xlogistx-net` 39 classes / ~372 tests, `xlogistx-scan` 29 / ~309 (v2 alone 25 / ~272),
`no-sneak-app` 13 / ~92, `ai-assistant` 9 / ~61 — the 18 classes touched by the waves were re-run
after the merge, 213 tests, 0 failures. Live checks the same day: `xlogistx.io -p 22,443 -sV`
(SSH version, grade A with the CBC advisory), `hostscan sweep 10.0.0.0/24` (254 probed, 26 alive).

**Open, in full (7 rows; the matrix below has the detail):**
- Yours: a CI runner that can reach Maven Central (row 2 of the matrix page).
- Hardware: M1 and M9 need a Mac. ~~L1 needs the Linux appliance on a v6 segment~~ closed 2026-09-13 (§13.24).
- N3 (IPv6 unicast re-solicit — small code; the Linux dev box now has the v6 wire to prove it on). ~~C1~~ closed
  2026-09-12 by removing the default rather than choosing a value.
- Pinned by the maintainer, not scheduled: P17, the SSL-Labs posture checklist.

**Conventions set during that work, binding for anything new** (also in the module docs):
no thread ever blocks a pool thread; executors are injected parameters obtained from `TaskUtil`
only at the composition root; `NIOSocket` for every Java socket; every rate cap is zoxweb
`RateController` TIME mode on the injected scheduler (`xlogistx-net` `SweepDriver`, `xlogistx-scan`
`ScanGate` — formerly `RateLimiter`); JSON is `NVGenericMap` + `GSONUtil` with `printNull=true`,
never a hand-written writer. ~~The BCJSSE `tls-connect` engine comes from SunJSSE because the
published `bctls` 1.86 jar is broken on JDK 9+ — `BcjsseEngineCreationTest`'s canary fails the day
a fixed jar is on the classpath, which is the signal to remove that workaround.~~ **Removed
2026-09-20:** the canary fired on the local repository's `bctls` 1.85; the pin and the canary are
gone, `tls-connect` uses the JCA default (BCJSSE), `TlsConnectContextTest` pins engine creation.

**Merge done (2026-09-12, later the same day):** the original packages, their five test files
and `src/main/resources/probes/` (old set) plus the orphan `services-categories-info.json` are
deleted; the rebuild's package collapsed to `io.xlogistx.nosneak`; bundled probes are at
`/probes/`; `PLAN.md`/`PROBE-CONFIG.md` (both deleted 2026-10-26) moved to the module root (the old authoring tutorial is
`PROBE-DEFINITION.md`); the app, the server test config and the docs are retargeted. Whole repo
compiles; 365 tests green under the new package; CLIs verified live.

**Merge analysis and parity pass (2026-09-12):** `xlogistx-scan` (deleted
2026-10-26 as history) was the code-verified v1-vs-v2 comparison. Verdict: keep v2, delete v1. The 18 regressions its §4 listed
(stapled-OCSP fallthrough, the TLS-1.3-classical vs ≤1.2 PQC split, enumeration toggles, down
hosts in Normal/CSV, CLI aliases, per-octet ranges, XML metadata, reverse DNS, …) were **all
closed the same day** — see its "Status after the fix pass" section. v2 is now 365 pure tests in
31 classes, all green; the whole repo compiles. **What is left is the merge itself**: delete the
five v1 packages and their five test files, collapse `v2` → `io.xlogistx.nosneak`, move
`/probes/` → `/probes/`, and retarget the files in that document's §2.

The filterable matrix page (same rows, live-updated during the work):
https://claude.ai/code/artifact/ad7da1cc-7807-4109-ad77-cb166e70596e

## Status check (2026-09-13, Linux dev box) — the September rewrite re-verified on Linux, L1 closed

The §13.22–§13.23 rewrite of the Linux backend had been done entirely from the Windows box. Run on
Linux hardware as root on 2026-09-13 (`xlogistx-net` §13.24): every 2026-07-28 baseline
number reproduces (ARP resolve, local-interface short-circuit, loopback RTT, off-link ping, a /24
sweep now at 254 probed), the unprivileged failure is still the honest `EPERM` pair, and Maven
runs the module suite on this box — **39 classes / 401 tests, 0 failures**. This segment has 18
IPv6 neighbours, so **L1 is closed**: `ACTIVE_NDP` in 1–8 ms, ICMPv6 echo 4/4, segment discovery
18 of 18 by ICMP after fixing a first-reply snapshot defect the wire exposed (Linux only; the
Darwin twin is M9's). One shared-code change: the `HostScan` host row says `ndp` rather than `arp`
for an IPv6 neighbour not proved by ICMP. A root-gated live class, `platform/linux/LinuxLiveTest`
(8), now exercises the real Linux sockets and is skipped without root — as root the module is
40 classes / 409 tests. Uncommitted at the time of writing.

## Status check (2026-09-20, Windows dev box) — scan pipeline speed, `-sV` correctness, handoff

**Start here if you are picking the project up.** One long session on the Windows box (the same
machine that is 10.0.0.61 on the maintainer's `/24`; Avast installed, Npcap installed). The
design is `xlogistx-scan` → *The scan pipeline* (the dated log that held the measured
record was deleted 2026-10-26). At the time of writing **43 files were modified
and uncommitted** (35 M, 4 A, 1 D, 1 R) — the maintainer commits; nothing here was.

**What changed (all in `xlogistx-scan` unless noted):**
- `--up-only` — every formatter lists only live hosts (`ScanReport.hostsToRender()`); counts still cover the range.
- Adaptive connect deadline — 10 × the host's discovery RTT, clamped to [`--min-rtt-timeout` (500 ms), `-t`]; unmeasured on-link hosts inherit the segment's median RTT; `PortScanCallback` has a millisecond constructor.
- Probes streamed from the connect callback (`CountdownMonitor.addChild`), admitted on the gate's **priority lane** (`ConnectionGate.submitFirst`); `probeStage` is UDP-only now.
- `ScanGate` honours caps ≥ 1000/s (per-slot quantum over zoxweb `RateController`; was capped at ~990/s whatever `-T` said). `ScanGateThroughputTest` measures it.
- NIOSocket's `NIOChannelMonitor` appointment released when the callback's deadline wins (`PortScanCallback.releaseWith` → `abortClientSocket`); "Connection timed out" classifies as `timeout`.
- Per-host discovery decides at the **first positive** unit instead of the slowest.
- `ParallelJoin` → **`CountdownMonitor`** (rename, maintainer's request).
- BCJSSE/SunJSSE pin (P23) and its canary **removed**; `tls-connect` uses the JCA default provider; `TlsConnectContextTest` replaces the canary.
- **Gated probes never ran OCSP/CRL** (`UNKNOWN`/`none` since P14) — registry built contexts without the socket; fixed (`ProbeContext(ProbeTransport, NIOSocket, …)`, `GatedContextRevocationTest`).
- `postgres-db.json`: `^S$`/`^N$` (an SSH banner matched `^S`), failed TLS handshake → `fail`, not an identification.
- `https-scan.json` now ends with `tls-connect` + `GET /` to capture `Server:` as `service-version`; every failure of that tail records `no-server-header` and still delivers the posture.
- `NMap` usage text regrouped (Discovery / Timing / Output) and documents the above.
- App (`no-sneak-app`): copy icon beside *Send to chat* on the scanner card and a *Copy* row action in the result list.

**Measured on the maintainer's `/24`, 25 hosts up, ~24,500 filtered ports:** 136 s → 39.8 → 13.9
→ 8.25 → **6.17 s** (`-T5 --min-rtt-timeout 200 --max-inflight 4096 --up-only --open`). First
`-sV` run 68.9 s at `-T3`, before the priority lane. Single host `10.0.0.1 -p T:53,U:53 -sV`: 7.9 s
→ 6.1 s (the remaining 5 s is the 53/tcp fallback sweep waiting one `-t`; `-t 2` halves it).
`xlogistx.io -p 443 -sV --probes https-scan`: 5.0 s, grade A, `GOOD`/`crl`, `Server: NOYFB`.

**Test state:** core **399 tests in 36 classes, all green** through the hand-rolled launcher
(`.claude/tools/`, whole suite ≈ 16 s; its `cp.txt` drifts — a wave of `NoClassDefFoundError`
means the snapshot, not the code) and per class through IntelliJ. `no-sneak-app` builds; its Swing
changes have no tests.

**Open, in full:**
1. **Parked by the maintainer:** aborting the sibling TCP-pings at the first discovery positive
   races zoxweb's connect completion on the executor and prints a `ClosedChannelException` stack
   trace (`TCPSessionCallback.connected` → `getRemoteAddress` on a closed channel; harmless to the
   result, noisy). Fix when picked up: stop aborting them in `NMapScanner.discoverHost` (they finish
   on their own in ms, or hold one slot for ≤ `-t`); keep the first-positive verdict.
2. **Design question for the maintainer:** the match-first sweep launches every candidate at once —
   ~18 connections to one sshd plus the port scan's banner grab — and OpenSSH `MaxStartups 10:30:100`
   drops past ten, so the tier-1 `ssh` probe can lose to a fallback (seen on 10.0.0.8/.12 before the
   postgres fix). Proposal: run tier 2 only if tier 1 yields nothing. Not started.
3. ~~`https-scan`'s header tail hit its timeout on a TLS-1.2-only host (10.0.0.8: `no-server-header`
   in 9.5 s vs 5.0 s elsewhere). Posture delivered, header missing; cause not investigated.~~
   **Closed 2026-09-22** — a reverse DNS lookup inside the tail's deadline, not TLS 1.2; see the
   *Status check (2026-09-22)* below.
4. **Declined, do not reopen:** an antivirus/interception-proxy detection warning (Avast Mail Shield
   made 25/110/119/143/465/563/587/993/995 read `open` on every host). Scan with the shield off.
5. Unchanged from the matrix below: CI runner (maintainer's), M1/M9 (need a Mac), N3 (IPv6 unicast
   re-solicit), P17 pinned. App backlog in `no-sneak-app/CLAUDE.md` → *Needed fixes*.

**Environment facts that will mislead you on this box:** Avast's mail shield fakes open ports and
its TLS proxy fakes `UNTRUSTED_ROOT`; with Avast off, Windows Firewall stealth mode turns the
scanning host's own closed ports into `filtered`. Every host on the segment drops rather than
resets, so nearly every port pays the full adaptive deadline.

## Status check (2026-09-22, Windows dev box) — item 3 closed, one upstream note for zoxweb

Short session on the same box; everything from 2026-09-20 was committed as `b327232` before it
started. One code change, three new tests, uncommitted at the time of writing (maintainer commits).

**Item 3 was never about TLS 1.2.** The `tls-connect` tail builds the framework's connect address
from the target string, and zoxweb's `SSLContextInfo.newInstance()` mints the engine with
`clientAddress.getHostName()` — a **reverse DNS lookup** when the address came from an IP literal.
On this segment an address without a PTR record costs 4.6 s, paid between the TCP connect and
the ClientHello, inside the probe's one 5 s `arm()` window; the handshake then ran out of time
one step from finishing. Name targets never paid it (the resolver stores the name), which is why
xlogistx.io was fine. Fix: `ProbeSecureCallback.namedAddress` pins the host string on the resolved
address (`InetAddress.getByAddress`), pinned by `TlsConnectContextTest` (+3). Measured:
`https-scan` on 10.0.0.8 9.4–10.1 s → **4.8–5.3 s**, tail alone 2.3–3.0 s, all complete; the host
sends no `Server:` header at all, so `no-server-header` is the *right* answer there. Suite
**402 / 402**. A first reading of the log as a two-worker race in `NIOSocket` was wrong and was
withdrawn after the maintainer pushed back — the key's interest is zeroed before every dispatch
and only the finishing worker restores it; the "second thread" was the probe's own timeout.

**Later the same day:** the header `GET` moved to HTTP/1.1 (maintainer's request); a `/24 -sV`
run (20 up, 23.5 s at `-T5`) surfaced one banner defect, fixed — dropbear's binary KEXINIT arrives
in the same read as its greeting and its printable fragments were glued onto the row; the greeting
now ends at the first binary byte (`PortScanCallback.cleanBanner`, `PortScanCallbackTest` +1).
Suite **403 / 403**. The Web Shield was on for that
run and its proxy caps this process at **100 concurrent connections** (it says so in the mail-port
banners: `421 concurrent connection limit in Avast exceeded`), which is a second reason, besides
the fake open ports, to scan with it off.

**ai-assistant, same day:** the maintainer found the model-selection defect ("the first selection
is correct, any other selection is null"): Gemini's OpenAI-compatible model listing returns
`models/<name>` ids, its chat calls take `<name>`, and the prefixed id went to the wire as picked.
`AIAPIProvider.MODEL_NAME` (zoxweb `ReplacementFilter("models/", "")`) now strips it where the
catalog is stored and on all three send paths, so chats saved with the prefix still work.
`ModelNameTest` (+4); module suite **65 / 65**. Note zoxweb's `FilterType` has no such constant
and `TokenFilter` keeps the part *before* a separator, so neither fitted; `ReplacementFilter`
already existed and needed no zoxweb change.

**Open, in full:**
1. Unchanged — parked: the sibling TCP-ping aborts in `discoverHost` (harmless
   `ClosedChannelException` noise; five traces on the `/24 -sV` run).
2. Design question, now measured: tier 2 only after tier 1 fails. On the shields-off `/24 -sV`
   (19 up, 20.3 s) the sweep lost the `ssh` verdict on 2 of 13 SSH hosts (10.0.0.9 fell back to
   its banner, 10.0.0.12 got nothing); both identify on every standalone run, sweep or `ssh`
   alone (`OpenSSH_7.9p1`, `dropbear_2016.74`). Load-only, every time. Still the maintainer's call.
3. Closed (above).
4. Unchanged — declined, do not reopen: AV interception heuristic.
5. Unchanged: CI runner, M1/M9, N3, P17. App backlog in `no-sneak-app/CLAUDE.md`.
6. **Upstream fix applied by the maintainer, same day, verified here:** zoxweb-core 2.4.0
   `SSLContextInfo.newInstance()` line 436 now calls `clientAddress.getHostString()` (JDK 7+,
   never a lookup). The rebuilt jar (installed 08:06) measured on *unpinned* bare-IP addresses:
   `newInstance()` 10.0.0.8 4604 ms → **23 ms**, 10.0.0.1 → 0 ms; no-sneak suite 402 / 402 against
   it; live `https-scan` on 10.0.0.8 4.4–4.7 s, xlogistx.io 4.1 s. The zoxweb change was
   uncommitted in that repo when this was written. no-sneak's own `namedAddress` pin stays as
   belt and braces. `NIOSocket` line 272 still calls `getHostName()` on a resolver path; not on
   this probe's route, not measured.
7. **Observations, not chased:** 10.0.0.8 sits on the *first* connection after a quiet spell
   (seen from `curl` 8 s, and twice from the CLI as the first run of a series, before and after
   the fix; back-to-back runs never stall). After a forced 120 s idle, a plain `openssl s_client`
   handshake — no Java, no client-side lookup — took 2.4 s where a warm one is well under a
   second, and the CLI right after it was clean. That points at the server doing its own
   per-connection work (a reverse lookup of the client is the usual suspect); server-side, not
   ours. And BCJSSE 1.0.24 on a plain blocking
   `SSLSocket` times out against xlogistx.io's TLS 1.3 while SunJSSE completes it — the probe
   path succeeds there under both providers, so nothing in the product is affected today.

## Status check (2026-10-24, Windows dev box) — UI redesign Phase 1: setup and login

The maintainer found the UI unintuitive and asked for a redesign to review visually first. The
design is a nine-board canvas (https://claude.ai/artifact/Ln8xCjHgxDrnRo1joeurpE: unlock, new scan
with tabular results, history, assistant chat with PDF buttons and the attach popup, API keys,
capture, skills with the Save-as combo, providers, the PDF dialog); the execution plan is
**`no-sneak-app/UI-REDESIGN-PLAN.md`**. Two rules were set on the way: the implementation stays
Java Swing (FlatLaf + MigLayout), and **any reusable widget that does not reference a no-sneak type
goes into io-xlogistx/gui-audio (`io.xlogistx.gui`, Java 8)**.

**Phase 1 is implemented** (uncommitted at the time of writing):

- gui-audio: `UITokens`, `BadgeLabel`, `InlineMessage`, `DirectoryField`, `FormPanel`,
  `StepperPanel`, `SplashSidePanel`, icons `KeyIcon` / `LockIcon` / `LogoutIcon` / `ShieldIcon`;
  `FormPanelTest` (6 headless tests, green through the `.claude/tools/RunTests` launcher — the
  launcher's `cp.txt` lacks MigLayout, add the two `com.miglayout` jars from the local repository),
  `StepperPanelDemo`. Installed to the local repository; reload the Maven projects in IntelliJ.
- no-sneak-app: `ui/UnlockPanel` replaces `LoginPanel` + `DataStoreSetupPanel` (both deleted);
  `NoSneakMain` is one `AppFrame` whose content pane swaps between the unlock panel and the
  `AppShell` on the session's `authenticated` event; `NoSneakStore.openOrCreate`; `Navigator.Screen`
  lost `LOGIN` / `REGISTER`; the footer's "mock-build" text is gone. Tests: `UnlockFormTest`,
  `NoSneakStoreOpenOrCreateTest`; `DataStoreSetupFlowTest` unchanged.
- Decisions taken (listed in the plan): the DomainAppID combo and the passkey stub left the login
  screen; the store is fixed once step 1 completes (restart to switch); the `AppShell` is built when
  the store opens; the landing page after sign-in stays the profile until Phase 2.

**Phase 2 (the shell) is implemented the same day**, after the maintainer ran Phase 1 ("it looks
fine now"): gui-audio `SideNavPanel` + `HeaderBar` + navigation SVGs; `AppShell` = header,
sidebar (Scan / Assistant / Account / Admin, the last only for the super-admin), card host,
footer; `Navigator` routes `Screen` → card + section and `sync`s moves the assistant makes by
itself; every panel lost its toggle column (`show(SECTION_*)` instead, `SubjectSecManagerPanel`
is tabs, `PQCRegistryPanel` unregistered); `MenuBarFactory` is File / View / Help; the assistant's
`AssistantPanel` is wiring only with `Page` / `showPage` / `setOnPageShown`. Screens were
rendered headless on a throw-away store and checked before hand-over (lesson from Phase 1's
first cut, whose stepper did not wrap rows).

**Phase 3 (the scanner page) is implemented the same day**: core `NMap.formatCommand` (inverse of
`parseCommand`, `NMapFormatCommandTest`), gui-audio `ChipPanel` / `SegmentedControl` /
`KeyValuePanel` / `Tables`, app `ui.scan.ReportView` (reads the engine's per-port grade / PQC /
trust; no new grader), `ScanFormPanel` (form ⇄ command) and `ScanResultView` (Hosts / Services /
Raw JSON with a detail pane), wired into `ScanPanel` as targeted edits after a full-file rewrite was
stopped by the safety classifier mid-write (the truncated file was restored by writing HEAD's
content back; `git checkout` is off limits — the maintainer's rule: *I modify, they approve and
commit*). Rendered with a sample report and checked.

**Phase 4 (lists and the assistant pages) is implemented the same day**: scan history as a table
with search and a selection toolbar; API keys, Providers and Skills as list-left / editor-right
(each `CardStack` keeps its card names with `"list"` as the placeholder, so no call site moved);
Capture areas and captures side by side; composer chips for skills, images and areas-on-send.
Rendered and checked.

**Phase 5 (remaining pages) is implemented the same day**: gui-audio `PagePanel` (the shared page
frame) wraps Profile, Backup and Access control. JetBrains Mono is **optional, not open work**
(maintainer's call, 2026-10-25): the app ships with the logical monospaced font; `UITokens.mono`
honours `UIManager "xlogistx.monoFamily"`, so if the fallback looks dated the FlatLaf font
artifact plus two lines in `NoSneakMain` switch it over. The unreferenced `icons/*.svg` were
already gone.

**Run-through findings (2026-10-25).** First report from the maintainer: a scan with `80,443` in
Ports and "Host discovery only" ticked ran `-sn` and showed 0 open ports, the form giving no sign
that the ports were dropped. Fixed in `ScanFormPanel`: the box and the Ports field are exclusive,
last action wins. Typing ports unticks the box; ticking the box keeps the typed list and an
inline note says those ports are not scanned (`ScanFormPanelTest.discoveryOnlyAndPortsAreExclusiveLastActionWins`;
a first cut greyed the field, which the maintainer read as the port range being disabled). The
engine and the result parser were verified on the same segment with the CLI: 22 hosts up, 12
with port 80 open, counted as 12 by `ReportView`. Second request the same day: **Scan again** on a
stored report (history toolbar and the stored view's header) loads its command, probes and name
back into the New scan form (`ScanPanel.rerunScan`, `ProbeSelection.keysForNames`). Third:
**`subject=` + `password=` launch parameters** sign in directly when `ds.location=` +
`ds.store-password=` opened the store (`NoSneakMain` → `UnlockPanel.signIn`; a refusal stays on
the sign-in step with the reason inline; `UnlockPanelSignInTest`).

**Decisions (2026-10-25, maintainer):** JetBrains Mono is dropped for good (the
`xlogistx.monoFamily` hook stays, nothing more). **The Mongo datastore path is deprecated**: the
app's store is the encrypted H2 file today and **PostgreSQL is the next datastore target**;
`xlogistx-scan` `NSCoreUtil`'s Mongo branch (D9) is legacy, not to be extended. The redesign
is closed; new work starts after this session.

**MAC vendors (2026-10-25, built to the maintainer's spec, uncommitted):** the maintainer added
`NSNetUtil.MAC_VENDORS` (a zoxweb `OUIDB`) and a `macVendor` field in `ScanReport`'s host JSON
(now the manuf *description*: the short name is an 8-char abbreviation). The table is filled
**after a login**, before the shell shows (`AppFrame.loadMacVendorsThenShow` →
`Session.loadMacVendors`): the store's `DataContent` named `Mac-Vendor-Content` holds the Wireshark
manuf file (`source_id` = `OUIDB.XLOG_MANUF_URL`, `data` = the bytes); missing → downloaded once
with `OUIDB.getRawContent`, parsed in a throw-away table to make sure it is a manuf file, stored,
loaded; present → loaded, no network. The row is app-wide (system context, no owner) so every
subject shares it. A failed download warns once and the app still starts. The result view shows a
**Vendor** column and `mac (vendor)` in the host detail. Tests: `ScanReportMacVendorTest`,
`SessionMacVendorsTest` (real store, download behind a seam), `ReportViewTest`. **Still to do by the
maintainer:** one live run (first login downloads, a LAN scan names vendors, the next login does
not download, and **Account → Settings → Sync MAC vendors** replaces the stored list). The Settings
page (new `SETTINGS` screen, `SubjectPanel.SECTION_SETTINGS`, gear icon added to gui-audio) holds
the **Sync** section: `Session.syncMacVendors()` downloads, replaces the row (`last_update_ts`
stamped) and re-loads the live table in place — `OUIDB.load` only adds or replaces entries, so a
scan in flight keeps resolving; `macVendorStatus()` feeds the page's status line. Same day, on
request: **Delete all** on the scan history toolbar (`Session.deleteAllScanResults`, confirmed,
subject-scoped; `SessionScanHistoryTest`), and the history table is **multi-select**: Delete
removes every selected row after one confirm (`Session.deleteScanResults`), the single-row
actions grey out while several rows are selected.

**2026-10-26, maintainer's spec, uncommitted:** (1) **no probe ticked, no probing** —
`ProbeSelection.applyTo` turns `-sV` off and drops any `--probes` when the chip set is empty; the
*Service detection* box mirrors the chips and, clicked by the user, means all (every bundled and
stored probe ticked) or none; the chip strip's empty text says nothing is probed. Engine side:
`NMapScanner.buildChecker` with a requested set that matches nothing returns a null checker
(nothing probed, warning) instead of the whole catalog. (2) The host detail pane shows a
**Network adapter** block (MAC, Vendor) when a MAC was learnt; the MAC left the subtitle. Tests:
`ScanPanelTest` (two new), `ExtraProbeCatalogTest.onlyUnknownNamesProbeNothing`. Live run owed:
no chips → a scan with no probe traffic; tick Service detection → all chips appear. (3) **Backup
moved under Settings** — the Backup and Restore blocks follow Sync on the Settings page;
`Screen.BACKUP`, `SECTION_BACKUP`, the sidebar item and the View-menu entry are removed. Rendered
and checked; no test touched the screen. (4) **The Probe library** ("very plain; the bundled
probes can't be read; it doesn't explain how to create a probe; I can use the AI assistant"):
core gained `ProbeDefinition.description` (optional; the 18 bundled files carry one),
`ProbeDefinitionLoader.bundledSource(name)` / `probeDefinition()` and a pom resource that serves
`PROBE-DEFINITION.md` from the classpath; the assistant gained the three-argument
`sendToChat(text, name, composerText)` and a *Save as <target>* button on every reply
(`ChatPanel.addSaveTarget`); the app's Probe library is a table (bundled + stored, filter and
search) with a read-only detail pane, a how-to block, an editor with inline Check, the definition
card and *Write with the assistant*. Tests: `ProbeDefinitionLoaderTest` (three new),
`ChatBubbleSaveAsSkillTest` (two new), `ProbeLibraryModelTest` (new, 5). Rendered in five states
and checked. Live checks owed: *Write with the assistant* on an open chat, then *Save as probe* on
the reply; *Copy to my probes* of `ssh`, Save, and a scan reports the shadow warning. (5) **Probe
set audit** ("are any of the default probe definitions redundant?"): the two unbundled files
(`https-classical`, `smtp-starttls`) are deleted; `postgres-tls` never sent the SSLRequest and so
only worked against PostgreSQL 17 direct-SSL servers — it now does SSLRequest → `S` →
**`tls-upgrade`** (new action: JSSE handshake in place on a `connect` with `upgradable: true`)
→ StartupMessage → version over TLS; `TlsUpgradeEndToEndTest` (loopback PostgreSQL-style TLS
negotiation) pins it. Live check owed: `postgres-tls` against a real PostgreSQL with `ssl = on`
(the version arrives only when `trust` auth applies to the probe's user; otherwise the note is
`postgresql-tls-auth-required`, which is still a completed identification).

**2026-10-27, maintainer's requests, uncommitted:** (1) **Chat and Chat History merged** into
one Chat page (the list is the page, a row opens the conversation as a page with *All chats*,
*Edit*, *Chat as PDF* and *New chat* in its head; `Page.HISTORY` and `Screen.CHAT_HISTORY` are
gone; the duplicated *Save as probe* on every reply fixed on the way); `NEW_SCAN` renamed `SCAN`
by the maintainer. (2) The Hosts tab shows a **MAC** column beside Vendor. (3) **Help** rewritten
to the sidebar's pages; **About** rebuilt as a card (tagline, the summary of what it will and
won't do, Version / Java / Platform / Vault / Store, a line about the tooltips, a Help link);
the sidebar footer's version line opens About; the header chip's tooltip and the About Store row
share `MenuBarFactory.STORE_NOTE`; the **status bar** shows *Signed in as …* and the MAC vendor
list's state (the new `Session.onMacVendorsChange` event after the login-time load and every
sync; the Settings Sync line follows the same event); the Settings **Backup / Restore** notes
list what the store holds and the archive name carries the day; the **Profile** page is three
blocks (Name form with a status line, Identifiers and Addresses with descriptions) and **API
Keys** is a page frame with *Add API key* in the head and stacked forms for change-password,
edit-key and the add dialog; the sign-in splash's tagline comes from `MenuBarFactory.TAGLINE`.
(4) gui-audio: `ListSection`'s description became a `WrapLabel` (it was a JTextArea one line
high on first show); `HeaderBar.setStatus` takes a tooltip. (5) **`ComponentRef`** (the
maintainer's class, reshaped: a source accessor, live read-through of `GetName` /
`GetDescription` / `GetDisplayName` with fallbacks, display-name and description overrides) is
now what every enum-driven control is built on: `SegmentedControl` (text = display name, tooltip
= description, `selectedSource()`), `SideNavPanel.item(option, icon)`, the View menu, the
assistant's page cards, the navigator's routes (the shell registers panels, the navigator adds
the cards), the scan result tabs (`ScanResultView.Tab`) and the Access Control tabs
(`SubjectSecManagerPanel.View`), `ListSection.rowRefs()` and `ChipPanel.chipRefs()`. The four
UI enums (`Navigator.Screen`, `AssistantPanel.Page`, `ProbeLibraryModel.Filter`,
`NMapConfig.Timing`) implement `GetDescription`, so the sidebar, the View menu and the T0 to T5
segments carry tooltips. Tests: gui-audio `ComponentRefTest`, `SegmentedControlTest`,
`SideNavPanelTest`, `RowRefsTest` (14); app `ScreenLabelsTest` pins every description;
`SessionMacVendorsTest` pins the event. Every page rendered headless and read. **Live checks
owed:** the tooltips appear on hover; the status bar after a real *Sync*; *Save changes* on
Profile shows *Saved.*; a backup lands as `<db>-backup-<date>.zip`.

**2026-10-27 (later), hardening, uncommitted:** the five items the open list carried under
*Hardening* are closed. `Session` has one signed-in guard (`requireSignedIn`, checks both
`subjectIdentifier` and `principalID`, one wording *Not signed in*; the tests that pinned *Not
Logged in* follow); `addIdentifier` runs it and leaves validation to the manager, which already
refuses a blank (*Invalid principal ID*) and a duplicate (*Principal ID already exists*, the
store's unique index) — the commented-out guards are gone; `removeIdentifier` answers *Cannot
remove the only identifier* ahead of the manager's own row-locked refusal; `changeAPIDetails`
removes a metadata entry handed a blank instead of writing `""` (`putOrRemove`), so a cleared
provider reads as absent; `AssistantStorage.deleteChat` (and `deleteSkill`) pass
`withReference=true` — the H2P cascade is DB-driven and keeps a child another row still
references, so a deleted chat takes its `ai_message` / `ai_request` / `ai_response` rows with
it; a copied API-key secret is wiped from the clipboard after 60 s if it is still there (gui-audio
`GUIUtil.copyToClipboard(text, millis)` on a one-shot Swing `Timer`, `clearClipboardIfHolding`
guards it; jar reinstalled, reload Maven in IntelliJ). Tests: `StoreHardeningTest` (a real
`H2PSetup` installation under `target/`: the cascade and the duplicate identifier, two rules the
mock store cannot exercise), `IdentifierRoundTripTest.addAndRemoveRejectedWhenSignedOut`,
`APIKeyRoundTripTest.changeApiDetailsRemovesBlankAssistantMetadata`, gui-audio
`GUIUtilClipboardTest` (3); the seven app classes 58 / 58 through the CLI launcher. Left under
*Hardening* in the app `CLAUDE.md`: the `char[]` secrets are never zeroed.

**2026-10-27 (evening), switching assistants inside a chat, uncommitted:** the maintainer asked
"if I have 2 ai assistant can I switch between them" and chose, when asked, a **Provider combo
in the conversation's options row**, *Send history* keeping its meaning unchanged, and replies
labelled by provider and model. Built: `ChatPanel` has a Provider combo beside Model
(`onProviderPicked`: rebind the chat, refill the models, land on the provider's default model,
save, re-frame the facts line; `syncProviderSelector` fills and selects it from the chat on every
`refreshPrompt` / `refreshProviderCombos` / `clearModels` under a guard; a provider no longer
linked shows no selection); `AIResponse.provider` (new param, the config id) is stamped by
`AssistantCallback`, which now takes the provider id the request goes to; the bubble's detail
line and the PDF's `### Assistant` heading read `provider · model` (`ChatHistoryModel.replyMeta`:
name when known, raw reference otherwise, model alone on older rows; `AssistantUtil.detailLine`
has a leading *who*); invariant 4 of the assistant's *Hard rules* (key + model immutable) is
dropped. Tests: `ChatHistoryModelTest.replyMeta`, `DetailLineTest.whoAnsweredLeads`; the
assistant's unit classes 33 / 33. Rendered headless with two linked providers and a chat answered
by both, then the combo driven: the chat rebinds and lands on the other provider's default
model. Live check owed above.

**2026-10-27 (evening, later), sending a past prompt again, uncommitted:** the maintainer asked
for "a copy icon for every past prompt" that, clicked, "insert[s] in the main prompt so I could
send it again". Built: every user bubble carries one white copy icon at its bottom-right
(`AssistantUtil.chatBubble` nine-argument form with an `onReuse` runnable, button named
`AssistantUtil.REUSE_PROMPT`); `ChatPanel.addMessage` wires it to `insertIntoComposer`, the path
a skill insert and `setComposerText` already use (blank composer replaced, otherwise appended at
the caret, focus to the composer), so nothing goes out until Send. Reply bubbles are unchanged;
the Copy / PDF buttons stay on replies only (the user row never built them before and now says
so in code). Test `ChatBubbleReuseTest` (3); the four bubble classes 17 / 17 through the CLI
launcher. Rendered headless in both themes: white glyph on the accent bubble, right-aligned
under the text. Live check owed above.

**2026-10-27 (evening, last), Clear on the composer, uncommitted:** the maintainer asked for a
"clear button to the main prompt area", then "an icon instead of a text button". Built: an
**X icon** (`IconUtil.CancelIcon`, toolbar style, 28 px, the + button's twin) at the right end
of the input box (`ChatPanel.clearButton`, named `CLEAR_PROMPT`); it empties the typed text only
(chips and attachments stay), returns focus to the composer, and is shown only while the
composer holds text (the svg glyph has no dimmed look, so it hides rather than greys) — the
document listener that already resized the bar now also syncs it (`composerChanged`). A text *Clear* button beside Send came first and was replaced the same
evening. Test `ChatPanelClearTest` over a real `ChatPanel` on the context
test's in-memory repository (made package-private); rendered headless empty (no X) and
filled (X at the right end of the box). Live check owed above.

**2026-10-28, provider switch kept the model filter (bug, fixed, uncommitted):** the maintainer:
"when I [switch] providers ie claude to chatgpt the model filter should be updated properly, now it
hangs on the old one". Cause: the *Filter models* text is a session filter (`ctx.getModelFilter`),
and `onProviderPicked` refilled the model combo through it, so "sonnet" typed for Claude hid every
ChatGPT model. Fix: `onProviderPicked` blanks the filter field before refilling (the field's
document listener runs `applyModelFilter` against the new binding; an already blank field falls
through to the explicit `fillModels`). Opening another chat bound to a different provider still
keeps the filter — that is the session-filter design and was not changed. Test
`ChatPanelProviderSwitchTest` (2) over a real `ChatPanel` with two fake providers; the assistant
suite 85 / 85. Live check: type a Claude-only filter, switch to ChatGPT, the filter is blank and
the list is ChatGPT's.

**2026-10-28, one filterable model combo (uncommitted, both repos):** the maintainer: "the
model widget and filter widget [could be] one widget like a combo and put it in the xlogistx-io
gui package". Built in gui-audio: `io.xlogistx.gui.FilterComboBox<T>` — an editable `JComboBox`
whose own model keeps the full list and a visible, filtered view; typing in the editor narrows
the drop-down through a pluggable `Matcher` (default `CONTAINS`; the matcher also sees blank
text), the popup reopens sized to the matches, Enter takes the highlighted item or resolves the
typed text (exact name ignoring case, else free text when `setFreeText(true)`, else no change),
Escape restores the selected item's text, and the filter is dropped when the popup closes, on a
pick with the list closed and on `removeAllItems`. Hooks survive a look-and-feel change
(`setEditor` / `updateUI` re-install them once per editor). `FilterComboBoxTest` (6, headless);
jar installed 10:16, reload Maven in IntelliJ. In the assistant: `ChatPanel.modelSelector` is one
of these with the `ModelFilter` grammar as matcher and free text on; the `Filter models` field,
`applyModelFilter`, and the session filter on `AssistantContext` (`getModelFilter` /
`setModelFilter`, the `"modelFilter"` event, the reset line) are gone; `PanelSupport.fillModels`
takes a `Predicate<String>` (the conversation's combo takes everything, the three-arg form is
chat models only for the History and Providers forms). The morning's "filter hangs on the old
provider" fix is subsumed: the refill clears the combo's own filter. Tests: the assistant suite
85 / 85 (`ChatPanelProviderSwitchTest` now types into the combo); rendered headless with two
fake providers — the options row is Provider · Model · the two boxes, the model editor shows the
bound model, typed text narrows the visible count. Live check owed: type in the Model box
(`mini`, `gpt*`, `!mini`, `*`), pick with the mouse and with arrows + Enter, Escape, and switch
provider with text typed.

**2026-10-29, vault password warning and step-1 tooltips (uncommitted):** the maintainer: "in the
vault setup panel add tooltip for the input field and put emphasis on the vault password it is
crucial for the user to keep it safe because IT IS NOT RECOVERABLE". In `UnlockPanel` step 1 every
input carries a tooltip (location and its path field and Choose button, vault password, operator
username / password / confirm, database username / password / encryption password), and a
warning row sits under the vault password field in both modes: alert glyph, bold text in the
warning colour on the `warnSoft` tint — `Form.VAULT_PASSWORD_WARNING` ("Keep the vault password
safe. IT IS NOT RECOVERABLE: there is no reset, no recovery and nobody who can retrieve it. Lose
it and the vault, the database and everything they hold are gone for good."). The first-run note
under the card and the warning share one `callout(icon, text, background)` helper. Rendered
headless in create and open mode; `UnlockFormTest` + `UnlockPanelSignInTest` 6 / 6. Live check
owed: hover each step-1 field for its tooltip.

**2026-10-29, Hide window box on the Capture page (uncommitted):** the maintainer: "when I click
on capture to an area in the current design by default the app window is hidden add a check to
enable it is set you hide the application if not it stays". `CapturePanel` carries a **Hide
window** check box beside Capture (N) (component name `CapturePanel.HIDE_WINDOW`, tooltip *Hide
this window while the areas are shot; untick to capture the application itself*), ticked by
default. It drives `AssistantContext.hideWindowOnCapture` (a session preference, kept across
sign-out, not persisted), which `CaptureSupport.shootAndSave` reads: set, the owner window is
hidden and restored around the sweep as before; clear, it is left where it is and the areas are
shot with the application on screen. The chat's send-time sweep goes through the same method, so
the box governs it too. The maintainer's first try ("if I uncheck the hide window it is not
working"): the sweep honoured the box but *Define area*, *Redraw* and the chat's *Capture
area...* still hid the window for the drag, so no area could be drawn over the application in
the first place; `CaptureSupport.select(ctx, owner)` now reads the same flag (the overlay is
always on top, so the drag works over the application).
`CapturePanelHideWindowTest` (2) drives the box on a real `CapturePanel`; rendered headless in
both states (the box sits right of Capture (1), ticked and clear). Live check owed: item 1.

**2026-10-29, Help made richer (uncommitted):** the maintainer: "update the help content make
richer to reflect the recent update". `app-description.md` (Help in the sidebar footer and the
Help menu) gained an *Opening the store and signing in* section (step 1 / step 2, the vault
password NOT RECOVERABLE, the header and status bar), the pages grouped under Scan / Assistant /
Account, and the work since 2026-10-25 in the user's words: the command-is-the-truth rule, `-sn`
versus ports, no chip = no probing, MAC and vendor, Scan again, Stop, multi-select Delete and
Delete all, the Probe library's three routes, the Provider box and the provider · model line,
the Model box grammar (`mini`, `gpt*`, `!mini`, `*`), Send history, Auto-copy code, the chips,
the copy icon and the ×, Chat as PDF, Hide window on Capture, several providers on one key, the
clipboard wipe, Backup / Restore. About's `SUMMARY` still says the same thing in one paragraph
and was left alone; the note in the app module's `CLAUDE.md` follows. Rendered through
`MDViewerPanel` at the dialog's width (2175 px tall, two pages): table, headings and nested
lists come out right. Live check owed: open Help from the sidebar footer and scroll it.

**2026-10-30, Probe library actions moved to the top (committed 2f2a9b0):** the maintainer: "move the
edit and delete to the top it is confusing on the bottom for a human user". The detail pane's
action row (*Copy to my probes* for a bundled probe, *Edit* and the confirmed *Delete* for a
stored one) left its place under the read-only JSON and now sits on the title row, right of the
probe's name (`ScanPanel.buildLibraryProbeCard`, a header `MigLayout` with the title growing and
the three buttons under `hidemode 3`). Nothing else changed: the same buttons, the same
visibility rule, the same confirm dialog, the same store call. Rendered headless through a real
`ScanPanel` on a fresh store with one stored probe: the stored state shows *Edit · Delete* beside
"my-redis", the bundled state shows *Copy to my probes* beside "https-scan". Live check owed:
select a probe of yours in the library, Delete is now at the top right of the pane.

**2026-10-30, the probe definition as a built-in skill in the chat (uncommitted):** the
maintainer: "in the chat panel where + attachment put a section to attach probe definition when
selected it will be attached to prompt as skill". `ChatPanel` gained a built-in skill registry
(`addBuiltInSkill(name, description, Supplier<String>)`, through
`AssistantPanel.addBuiltInSkill`): the `+` popup shows a *Built-in skills* section after the
stored skills, one tick box per entry; ticked, the text becomes an `MD_SKILL` `AISkill` built once
from its supplier (never stored), joins `pendingSkills`, goes out as a `<skill>` block, shows as a
*skill* chip over the composer and leaves from the chip's ×. `AppShell` registers "Probe
definition" with `ProbeDefinitionLoader::probeDefinition`. `showAttachPopup` was split into the
public `buildAttachPopup()` plus the show, so `ChatPanelBuiltInSkillTest` (1, green with
`ChatPanelClearTest` and `ChatPanelProviderSwitchTest`) drives the real popup. Rendered headless:
the popup with a stored skill and the built-in row unticked and ticked, and the conversation page
with the *Probe definition · skill* chip. The library's *Write with the assistant* is unchanged
(it attaches the definition as a text source and types the request). Live check owed: open a
chat, press +, tick *Probe definition*, ask for a probe, *Save as probe* on the reply.

**2026-10-31, the assistant's reply timeout on the Settings page (uncommitted):** the maintainer:
"the ai apis call sometimes they timeout can we set the timeout as parameter in setting", and,
on the framing: "the 40s is a correct timeout, the problem if user is using a congested aiapi
endpoint we need to stretch it has nothing to do with the default". Found in zoxweb:
`OkHTTPCall` sends every ordinary call (no proxy, redirects on) on one shared `OkHttpClient`
with a 40 s read timeout and ignores the message config's own timeout on that path, so there
was no way to stretch it. Built: an **Assistant** block on *Account → Settings* (between Sync
and Backup) with a **Reply timeout** spinner, 10 to 600 s in tens, default 40 (first 120,
corrected the same day), stored per installation in `AppPrefs.aiTimeoutSeconds` and pushed
through `SubjectPanel.setOnAssistantTimeoutChange` → `AssistantContext.setCallTimeoutSeconds`,
which builds **one shared `OkHttpClient`** for the value (`OkHTTPCall.createOkHttpBuilder`) and
pushes it to every registered provider's endpoints (`applyHttpClient` →
`HTTPAPICaller.updateOkHttpClient`; the two registration sites in `ProvidersPanel` apply it to a
provider built later) — the maintainer's shape, after a first cut that read the value through a
supplier before every call was reworked the same day (`AIAPIProvider` is untouched; note
`HTTPAPICaller.setOkHttpClient` is a field nothing reads, `update…` is what reaches the
endpoints); a timed-out send's error names the setting (`ChatPanel.timeoutHint`). `CallTimeoutTest` (6, assistant)
and `SettingsAssistantBlockTest` (2, app, paints the block) green with their neighbours through
the `.claude/tools` launcher; the block rendered and read. Live check owed: against a congested
endpoint, a send that times out at 40 s comes back with the timeout stretched, and the error
names the setting with it lowered to 10 s. Not built: cancelling a send in flight (`AIProvider.asyncSend` returns void).

**2026-10-31, ports follow the ticked probes; a first / all probe-match flag (uncommitted):**
the maintainer: "when you run the scan and no port is defined you run from 1-1024 … we have to
change it: the ports are scanned if they are set; if the ports are not set and probes were
selected we scan the probe default port per probe — I select ssh and https on the target host,
we probe ssh on 22 and https on 443; if ports were defined, i.e. 1-2048, all the ports are
scanned with probes; if a probe is successful on host:port we don't need to probe the rest, or
we could specify a flag on first succeed or all". Built in the engine: `NMapScanner.resolvePorts`
(typed `-p` wins; else `NMap.probePorts` over the named definitions, per transport, a UDP
probe's ports joining the UDP list; else 1-1024, with a warning when the named set declares no
port), the catalog resolved first (`selectedCatalog`), `tcpPortsScanned` / `udpPortsScanned` on
the report; `--probe-match first|all` (`NMapConfig.ProbeMatch`), `launchProbe` calling
`checkAll` under all and keeping every identification on `PortReport.probes` (JSON `probes`).
"First" was already the behaviour: `ProbeChecker.check` tears the other candidates down once
one wins. In the app: the Ports placeholder names the ticked probes' ports (and the tooltip
carries the full text), a *Match* segment beside the Probes label, an *Identifications* block
in the host detail. `ProbePortsTest` (9), the parse/format round trip, two end-to-end cases on
the loopback listener, `ScanPanelTest`, `ScanFormPanelTest`, `ReportViewTest` green through the
`.claude/tools` launcher (core 123 / 123 over the touched classes, app 26 / 26); the form
rendered and read. Decisions taken: no probes ticked and no ports stays 1-1024; a bare CLI
`-sV` (whole catalog) stays 1-1024 too; `maxWaitMs` still budgets for 1024 ports (an upper
bound). Live checks owed: ssh + https ticked and Ports empty → the result's Hosts tab shows
the four ports only; `1-2048` typed → all scanned; *All* on a TLS host → the detail pane lists
every identification.

**2026-11-01, the Scan page named Scan, with its own New scan button (uncommitted):** the
maintainer: "under scan panel first you are calling it new scan, fix that, and I want to create
a new scan, create a button for it in the scan panel, I don't need to go back to the scan
history to do it, leave scan history as it is". The page title is `Screen.SCAN.getDisplayName()`
(*Scan*, the sidebar's word, as `AppShell` says every page title is); a primary **New scan**
button on the header's right (`ScanPanel.newScan`: `form.reset()`, ticks and chips cleared,
`resultView.clear()`; disabled while a scan runs) starts the next scan from an empty form. The
history page's own *New scan* button, which navigates to the Scan page, is as it was. Help
says so under *Scan*. No new test: `ScanPanel` needs a store-backed `AppContext` to build, and
the button is three calls on methods `resetPanel()` already exercises; the page was compiled
and rendered. Live check owed: run a scan, press New scan, see the form, chips and result
empty, run again.

**2026-11-04, the Password row moved to the Profile page (uncommitted):** the maintainer: "in
the api key panel there the password panel it should be under profile". `SubjectPanel.buildProfile`
builds the Password `ListSection` (the one `CIPassword`, `passwordLabel`, no add button, the
description now `NSAppUtil.ProfilePage.PASSWORD`) as a block between Name and Identifiers, and
`buildChangePassword` is the third card of `profileCards` (`changePassword`): the row's Edit
shows it, its back arrow and a successful change return to the `profile` card. The API Keys
page keeps the key list and the `editAPI` card only; its description and the `Screen.API_KEYS`
tooltip no longer mention the password, the Profile ones do (`ApiKeysPage.PASSWORD_SECTION`
deleted, `ProfilePage.PASSWORD` added). The password section still refreshes on the
`credentials` event beside the key list. No new test: the row label (`PasswordLabelTest`) and
the change itself (`ChangePasswordRoundTripTest`) are pinned already and nothing but the
placement changed; the app suite is 165 / 166 (the one failure, `DMToolTest`'s source-file
read at the old `no-sneak-core` path, predates this change), and the three states were rendered
(Profile, its change-password card, API Keys). Help says so under *Account*.

**2026-11-04, the API Keys page as a table page (uncommitted):** the maintainer, on seeing the
page after the move: "the api key panel it is still like the old look, make it standard like the
rest of the application". It was the one list page left — two bordered columns with a
`ListSection` of rows on the left and a *Select a key to edit it* placeholder on the right — while
Probe library, Probe groups and Scan history are table pages. `SubjectPanel.buildCredentials` now
builds that shape: the page frame with **Add API key**, a bar with a search box and the count, a
split card with the keys table (`ApiKeyTableModel` over `KeyRow`, columns `NSAppUtil.ApiKeyColumn`:
Label · Provider · Base URL · Scope · Description) and the detail stack — a how-to with nothing
selected, the selected key's facts with Edit / Delete (the secret stays hidden there), the editor
behind Edit or a double-click, its back arrow returning to the facts. `reloadApiKeys` reads the
keys off the EDT and keeps the selection by GUID; every add, save, rotate, delete, the
`credentials` event and the auth change go through it. The enum lost `PLACEHOLDER` and
`KEYS_SECTION` and gained the bar, how-to, detail and column constants (`NSAppUtilTest` covers
the new `ApiKeyColumn` by reflection). No new test beyond that: the page needs a store-backed
`AppContext`, and the add / edit / delete paths are the session's, pinned by
`APIKeyRoundTripTest`; the five states were rendered on a real store (empty, two keys, a selected
key, its editor, a search), app suite 165 / 166 as above. Live check owed: listed in the open
list above.

**2026-11-06, the Reset link beside Font size (uncommitted, gui-audio):** the maintainer: "fix
the Font size in setting". Rendered under FlatLaf with the app's theme, the Settings page's Font
size row read `Font size  Aa [13]  Re…` — the *Reset* link clipped at every text size, and the
unlock screen's row with it. Cause: FlatLaf's `FlatButtonUI` installs a one-point MigLayout
`visualPadding` on every button (the focus ring it paints outside a regular button; the app's
themes set `Component.focusWidth` 1), and MigLayout lays a component out that much narrower than
its preferred size on each side. A regular button has 16-point margins and never shows it; the
link is a toolbar-type button with 5-point insets around text measured exactly, so the two
points came out of the text. Fixed where the link is made, gui-audio's `UITokens.link`: the
property is pinned to a plain zero `Insets`, which FlatLaf's `MigLayoutVisualPadding` leaves
alone (it only replaces null or its own insets), so a UI update after a text size change keeps
it. `UITokensLinkTest` (gui-audio) pins the behaviour under FlatLaf; the app's Settings and
unlock tests render under Metal, which sets no padding, which is why they never caught it. The
Appearance block was re-rendered under FlatLaf at 13, 20, 8 and 32 with *Reset* in full; gui-audio
reinstalled (`mvn -o install -pl gui-audio`), app suite and gui-audio's `io.xlogistx.gui` tests
green (counts in the memory note). Live check owed: listed in the open list above.
**Later the same day, one widget instead of two rows:** asked whether the Settings row and the
unlock row were built the same way, the answer was "the same eight lines twice" (widget, Reset
link wired to `UIFontSize.reset()`, label pointed at the spinner, a MigLayout row); the
maintainer: "do it in gui-audio with the withReset and left side optional label, that widget is
also used in the pdf panels". gui-audio's `FontSizeWidget` gained `withLabel()` / `withLabel(text)`
(caption on the left, `setLabelFor` the spinner) and `withReset()` / `withReset(text, tooltip)`
(an inline link on the right calling the new `reset()`, which respects the widget's scope: the
application back to the base, or a scoped tree back to the application size — the PDF viewer's
scoped toolbar widget is untouched, it asks for neither), with `getLabel()` / `getResetButton()`
for naming. Both app rows are now `new FontSizeWidget().withLabel().withReset()` with the
constants applied to the parts, the harness names unchanged, so `SettingsAppearanceBlockTest`
and `UnlockPanelTextSizeTest` pass as they were; `UIFontSizeTest` gained the widget-row case.
Rendered under FlatLaf at 13 and 20 (caption, Aa, spinner, Reset on one baseline); app 165 / 166
(DMToolTest as before), gui-audio `io.xlogistx.gui` 110 / 110.

**2026-11-06, evening — Local networks on the Scan form (uncommitted):** the maintainer: "add
cidr block as helper in scan panel from `NetUtil.allV4CIDRBlocks()`". zoxweb-core gained
`NetUtil.allV4CIDRBlocks()` the same day (uncommitted there: the IPv4 `network/prefix` blocks of
every up, non-loopback interface, each once, in interface order, `null` when there is none;
`toV4CIDRBlocks(NetworkInterface)` for one interface) — the jar installed that morning did not
have it, so zoxweb-core was reinstalled from source (`mvn -o install -DskipTests -Dgpg.skip
-Dmaven.javadoc.skip`; the plain install stops at the GPG signing step). In the app: a **Local
networks** link (`UITokens.link`, zero margin so the Targets label line stays as high as the
Ports and Name ones) at the right end of the Targets label; a click runs the read on a
`BackgroundTask` (enumerating the interfaces can take a moment on Windows) and shows
`ScanFormPanel.networksMenu(blocks)` under the link — one mono item per block, a pick going
through `addTarget` (appended unless already a target; the Targets document listener reprints
the command) —, one disabled *No IPv4 network on this machine* line when there is none, and an
`IOException` from the read as an inline error under the command; last, under a separator, a
**Refresh** item (`NETWORKS_REFRESH`, the maintainer right after: "add refresh button to local
network, in case a network gets activated") that runs the read again and reopens the menu. Four
`NSAppUtil.ScanForm` constants (`NETWORKS`, `NETWORKS_EMPTY`, `NETWORKS_FAILED`, `NETWORKS_REFRESH`); `field(...)` grew a four-argument
form that puts a helper on the label's line. `ScanFormPanelTest.aLocalNetworkPickAppendsItToTheTargets`
feeds the menu two blocks: the items, a pick in the targets and the command, no duplicate on a
second pick, the second block appended, appended after typed targets with the rest of the
command kept, the empty line for `null` and for an empty array. Rendered under FlatLaf light and
dark with the menu open and with the empty line (the dark render's white command field and
clipped *Copy* / *Stop* were first read as a harness artifact; the field was — the harness had
not registered the app's theme files — the clipping was real, see the next block; and the Ports
and Name columns sit a few points lower than Targets in both renders because the row centres
them against the Targets column's hint line, as before). App suite 166 / 167 (DMToolTest's `no-sneak-core` path, as
before). Live check owed: listed in the open list above.

**2026-11-06, late — button text clipped with dots (uncommitted):** the maintainer: "you are
truncating the text of several buttons, you cannot do that, example '+ New Sc..', you cannot put
dots, you have to be explicit to the user, a lot of button text is truncated, fix it". Measured
with the app's theme files registered (a harness that skips
`FlatLaf.registerCustomDefaultsSource("themes")` measures stock FlatLaf — margins 2,14, the
default blue accent, focus width 0 in light — and shows none of it): FlatLaf installs
`Component.focusWidth` on every button as MigLayout's *visual padding*; MigLayout takes it off
the preferred size, hands it back when it places the component, and clamps it at the container's
edge (`Grid.transferBounds`), so a button that ends a row flush with its container is laid out
that much narrower than it asked for — the page heads' *New scan*, the command row's *Stop*,
the *Copy* at the end of the command label's row (111 asked, 110 laid out; the text room one
point short of the text) — and FlatLaf's clipped label ends in an ellipsis. The app's
`themes/FlatLaf.properties` set the width to 1 for every theme (the 2026-10-24 "breathing
room" block), so the clip was in both themes, at every text size, since the redesign; the
2026-11-06 *Re…* was the same defect on a link. Fix: `Component.focusWidth=0` in that file,
with the reason beside it (the macOS Dark palette's own 2 is overridden by it too, the base
file being read after FlatLaf's); keyboard focus still shows by the border colour. Not touched:
gui-audio's `UITokens.link` pin, still right for a link under any theme. Measured after:
every button of the Scan page's head and form is laid out at its preferred width under Light
and Dark at 13 and 16 points; rendered in Dark with *New scan*, *Copy* and *Stop* in full.
`ButtonTextNotClippedTest` (2, one per theme) registers the theme files, installs the theme,
lays out the head, the command label row and the command row as the Scan page does, and checks
each row-ending button's width and text room; with the copied resource flipped back to 1 it
names the three buttons. App suite 168 / 169 (DMToolTest's `no-sneak-core` path, as before). Live
check owed: listed in the open list above.

**Open after Phase 5 (updated 2026-10-27):** the rest of the maintainer's run-through on a
display (unlock, the scan form and history are done; still to try: a stored report from history,
API keys, Providers, a chat with chips, a capture, Profile, Settings with Backup and Restore,
Access control, and the 2026-10-27 re-layouts and tooltips above); the **live
checks owed** for the 2026-10-25/26 additions — first login downloads the vendor list and a LAN
scan names vendors, the next login does not download, *Settings → Sync* replaces the list, a scan
with no chips sends no probe traffic and ticking Service detection fills the strip, the Probe
library's assistant round trip (ask, send, Save as probe) and a copied bundled probe; and, from
before the redesign, the ACL tables are still empty stubs and the job-queue page is not offered.

**2026-11-10 — Discovered hosts only (uncommitted):** the maintainer: "in the scan and scan
history I want a check box for rerunning the scan on the discovered host, I don't want to
execute host discovery again, so if I specify any probe it will execute on the discovered host,
if a host went offline meanwhile the probes will not be executed". The first plan skipped
discovery with `-Pn`; refused: "you always check if the host is alive before you probe, that is
mandatory, or we create targeted discovery of the list of hosts, whoever is alive we probe". So
the rerun keeps discovery **on** and narrows the **targets** to the hosts the earlier report
found up: the engine then checks only those addresses (per host, no range sweep) and its port
and probe stages already skip a host that is down. App-only, no engine change: a box on the
Scan form (follows the result on the page; tick swaps the targets and unticks Skip ping and
Host discovery only, untick restores) and one beside *Scan again* on the history bar (re-reads
the stored report, `ProbeSelection.rerunCommand`). New tests: `ScanRerunDiscoveredTest` (real
store, both boxes, renders), one each in `ScanFormPanelTest`, `ScanPanelTest`, `ReportViewTest`.
Rendered in Light and Dark. Live check owed: see *Open now*.

**2026-11-10, later — the Scan form's target card (uncommitted, here and in gui-audio):** "group
target, Local networks, port and Name in a panel by itself and add clear target", then "change
target text field to text area … create it under xlogistx-gui-audio … call it TextAreaWidget".
The form is two cards; the first holds Targets as gui-audio's new `TextAreaWidget` (three
wrapping rows that scroll; Enter runs, Shift+Enter breaks the line) with a count, *Local
networks* and *Clear* on its label line, and Ports and Name beneath. First render showed the
area squeezed to a line when the page was short of height: the widget's minimum height is now
its preferred height. `ScanFormPanelTest` 10 (Clear, the count, a line break as a separator),
`ScanRerunDiscoveredTest` renders the area with 60 addresses and empty, in both themes.
`TextAreaWidgetTest` (gui-audio, 3) is written; run it from the io-xlogistx project.
Last that day: the card's head is one line (Targets · count · Name · Ports · Local networks ·
Clear), Name and Ports a fixed 20 characters wide (15 at first), and the **Command field is a
`TextAreaWidget`** as well ("make command textarea as well"): two wrapping rows, Enter runs the
scan. `ScanFormPanelTest` 10/10 and `ScanRerunDiscoveredTest` 1/1 after it, rendered in both
themes. Then: Command 80 characters wide with Help / Run scan / Stop beside it, and the
Targets area exactly as wide as the head line (MigLayout size group `targets`).

**2026-11-10, night — every address in the result's title (uncommitted):** "why you are
printing 10.0.0.1 10.0.0.4 … all the ip in the scan result area". An unnamed scan was named
after its joined targets (`ScanPanel.reportName`), harmless for one CIDR block, a full line
of addresses once Discovered hosts only made the targets a list. `ScanPanel.defaultName`:
up to three targets as before, more than three *first and N more*; the command line beside
the title still carries them all and gives way with an ellipsis. `ScanPanelTest` 15/15.
Reports already in the history keep the long name they were saved with.
Then "limit the scan name to 30 characters": `ScanFormPanel.NAME_MAX` = 30, the Name field
capped by gui-audio's new `GUIUtil.limitLength` (typing stops, a paste or `setText` is cut),
`defaultName` never longer either. `ScanPanelTest` 15/15, `ScanFormPanelTest` 10/10;
`GUIUtilLimitLengthTest` (gui-audio, 1) is written, not run here.
Same message: "why the ports sometimes is not editable". The field is never disabled or
made read-only in the code. **Not confirmed**, the likely cause: empty, it shows a grey
placeholder (`1-1024 (default when empty)`, or the ticked probes' ports and
`(ticked probes)`), which cannot be selected or deleted and has been cut off since the
field went to 20 characters. Open: the maintainer to say what is on screen when it happens.

**2026-11-10, late night — "the scan is stale" (uncommitted, NOT reproduced):** "when I run a
saved probe the scan is stale it is not reading all the parameters like port, probes it
ignore them, whenever I hit scan button read all the parameters and run the scan
accordingly". `ScanRunReadsTheFormTest` (new, real store) loads a stored scan with *Scan
again* and checks what Run hands the engine after each change: the stored ports and probes,
ports typed in the field, the field emptied, the command edited, a probe edited in the
library. All of it reached the run **before any fix**, so the cause of what the maintainer
saw is still unknown. Three gaps on the Run path were closed all the same:
1. a command that did not parse was dropped silently and the fields scanned without what it
   carried; Run now refuses it with the engine's reason (`ScanFormPanel.toRunConfig`);
2. a `--probes` typed in the command was added to the chips' probes; the chips now replace
   it (`ProbeSelection.applyTo` clears first);
3. the probes came from the list the page loaded; the worker now resolves the ticks against
   the store again (`ScanPanel.onRun`).
Also: *Scan again* clears the result left on the Scan page, which belonged to another scan
and may be what read as stale. `ScanPanel.prepareRun` / `RunRequest` is the seam the test
uses. Tests: `ScanRunReadsTheFormTest` 1/1, `ScanRerunDiscoveredTest` 1/1, `ScanPanelTest`
15/15, `ScanFormPanelTest` 10/10. **Open:** the maintainer's exact steps (which page the scan
was loaded from, what was changed, what the result showed) if it happens again.

**2026-11-11 — command row cleanup (uncommitted):** "next to command move info, run scan and
stop": Help, Run scan and Stop moved from beside the command area to the Command label's line
(`ScanFormPanel`, `cmdLabels`). Rendered in both themes; `ScanFormPanelTest` 10/10,
`ScanRerunDiscoveredTest` 1/1. Not checked in the running app. Then "Match section put under
options": the Match label and segment moved from the Probes head to a line of the options
block; rendered, same two test classes green. Then "move copy next to stop, and NewScan to
the left": Copy follows Stop on the Command line; the Scan page's New scan moved from the
head's right end to beside the title (my reading of "to the left"; the maintainer to confirm).
Then "the 2 text area remove length limitation and make their resize natural": the Targets
and Command areas lost their fixed widths and fill their card. `ScanFormPanelTest` 10/10,
`ScanRerunDiscoveredTest` 1/1, rendered; not checked in the running app.

**2026-11-11 — Discovered hosts only validated at Run (uncommitted):** the maintainer saw a
ticked rerun take 8 s one time and 48 s another, then: "when I check the box and click scan
it should always be validated". Two app gaps closed: the box was a one-time swap (targets or
a command edited after the tick were scanned as edited, box still ticked) and a new result
unticked it silently. Now Run enforces it and the tick survives a result. **Open, engine:**
the 8 s / 48 s swing itself is not explained; the lead is `NMapScanner`'s per-host discovery
for listed addresses (a host that stopped answering waits out every unit), not measured.

**2026-11-11 — discovered hosts + probes (uncommitted):** the maintainer's rule: "when the
discovered host is checked and probes are selected you only scan the selected ones and the
associated ports, unless the ports are set specifically". Found: *Scan again* with the
history bar's box on a scan that saved no probes (a host discovery) cleared the ticked
probes, so the rerun covered 1-1024 on every discovered host with no probing: a likely
source of the 48 s runs and of "it ignores the probes" (2026-11-10). Fixed: the ticks on
the Scan page stay in that case. `ScanRunReadsTheFormTest` 2/2 (new method, both boxes,
typed ports win), `ScanRerunDiscoveredTest` 1/1. Not checked in the running app.
Then "log the command you send when I click scan": `SCAN RUN` / `SCAN DONE` console lines
per run (`ScanPanel.runLine`), so the next slow run can be read off the log.
**Open, unexplained:** the maintainer's log shows 23 listed hosts, probes https-scan + ssh,
4 ports (92 port tests) taking **49 s**, so the ports are not the cause. A `SCAN TIMING`
block (`ScanPanel.timingLines`) now prints per host and per probe when each finished;
waiting for the maintainer's next run to read where the time goes (discovery of a listed
host, a silent port, or a probe that waits out its timeout).
**Read from the maintainer's SCAN TIMING (same day):** all 23 hosts up within ~20 ms, every
port decided and every first probe answer in by +806 ms, the scan ending at +48.5 s. What runs
in between is `https-scan` on the 11 TLS endpoints: its definition goes on after the first
handshake to revocation, version, cipher (weak and insecure included) and group enumeration
and the Server header, 8 connections at a time per port, `overallTimeoutSec` 90. So the
~48 s is that probe's depth, not the Discovered hosts box, the ports or discovery. Inferred
from the log and the definition, not measured per stage; the report carries no probe end
time (`observedAtMs` is the first answer, and the log line now says so).
**Measured (same day, `LiveDiscoveredRerunTest` on the maintainer's 23 hosts, then on one):**
the log now prints each probe's `took=` (the result's `duration-ms`). `https-scan` takes 0.8 to
7.3 s on ten of the eleven TLS endpoints and **48.0 s on 10.0.0.40:443** (scanned alone:
total 49.1 s, `took=47997 ms`). When that host's first handshake fails (seen once: 5 s
timeout, no enumeration) the whole 23-host scan is 8.5 s; when it succeeds, 48.5 s: the
maintainer's "sometimes 8 sec, sometimes 48 sec". Hosts run in parallel; the scan waits for
its slowest probe. **Open, engine (`xlogistx-scan`):** why the enumeration against that one
server takes 48 s (my guess, not verified: it stays silent on a ClientHello it does not
support, so each such attempt waits the 5 s timeout, 8 at a time), and whether to bound it.
Also open: the `SCAN TIMING` first version threw a `ClassCastException` (my
`String.valueOf` on a generic value) and cost one harness run its result; the line is now
guarded by a try/catch so a log failure can never lose a scan.
**Closed by the maintainer (same day):** "I know the issue 10.0.0.40, it is a Pi Zero W, don't
worry about it, remove the logs printout". The `SCAN RUN` / `SCAN TIMING` / `SCAN DONE`
lines, `ScanPanel.runLine` / `timingLines` and the logger are deleted; nothing is open here.
`LiveDiscoveredRerunTest` (opt-in, `LIVE_SCAN_TARGET`, `LIVE_SCAN_PROBES`) stays for a live check.

**2026-11-12 — Probe library head (uncommitted):** "in the probe library move write with
assistant and New Probe to the left and make sure the New probe button does not shrink".
*Write with the assistant* and *New probe* follow the title on its own line, the subtitle (a
sentence as wide as the page, which is why the buttons could not simply follow the title
block) is on the line under them; both buttons have `wmin pref`. `ProbeLibraryHeadTest` (new,
1/0) checks the order and that neither button is narrower than its preferred width at 1000,
640 and 420 points, in both themes; rendered and read. Not clicked in the running app.
**Then** "do the same for the probe groups page and scan history page": the same head on
`buildProbeGroupsPanel` (title · *Probe library* link · *New group*, subtitle under) and
`buildResultPanel` (title · *New scan*, subtitle under); the test checks the three pages
(1/0), rendered and read. Seen in the render: at a 1000-point page the history bar's last
button ran past the right edge. **Fixed the same day** ("fix the scan history bar so the
last button fits"): the eight row actions are one panel on gui-audio's `WrapLayout`; a
resize listener on the bar keeps it beside the search, right-aligned, while one line holds
everything (search at its 120 minimum), and otherwise moves it to the line under the
search, left-aligned, where it wraps. The bar has `wmin 0`, so it no longer widens the
page. `ProbeLibraryHeadTest` checks every action whole, inside the margins and above the
table at 1400, 1000, 640 and 420 points in both themes (1/0); rendered and read; not
clicked in the running app.
**Then** "do the same for the chat, capture, skills and providers": those pages are built
on gui-audio's `PagePanel`, so the change is there (io-xlogistx, uncommitted, installed
with `mvn -o -pl gui-audio install -DskipTests`): `action(...)` adds to the title's line
after the title with `wmin pref`, the description is the line under. It reaches **every**
`PagePanel` page, not only the four named: the conversation page, the New chat / skill /
provider forms, the capture preview, the key picker, API Keys. New `PageHeadActionsTest`
builds a real `AppShell` (not headless: the skill editor needs the toolkit's shortcut key)
and checks Chat, Capture, Skills, Providers and API Keys at 1280 and 760 points in both
themes (1/0, about four minutes); rendered and read. The forms and the conversation page
were not rendered. ai-assistant's own suite was not rerun.
**Then** "the scan is done double check it" (read as: check the Scan page against the
others): it was not the same. *New scan* followed the title *block*, so it sat to the
right of the subtitle and a 420-point page pushed it off the edge. `buildScanPanel`'s head
is now title · *New scan* (`wmin pref`), subtitle under; `ProbeLibraryHeadTest` checks the
Scan page too (1/0), rendered and read. Seen in those renders, not touched: the Scan
form's cards run past the right edge of a 1000-point page (the options row is wider), and
in the dark theme the Help (i) button beside Command paints as a blank grey square.
**Both fixed the same day, with the group editor** ("fix the help button in dark theme and
the scan form width, also in the new group and edit group the save and cancel button
sometimes it shrinks"):
- *Help icon:* `ScanFormPanel.help` used `IconUtil.InfoIcon(16)`, the svg's own dark
  stroke; it is `IconUtil.svgIcon(info.svg, 16, UITokens.text())` now. The same cause made
  the group editor's Back and Cancel icons blank on Dark; fixed the same way. **Not
  swept:** every other `new IconUtil.XxxIcon(size)` without a colour (Back on the probe
  editor and the stored-result page, Save, Delete, …) may have the same fault on Dark.
- *Form width:* the five flags sat on one fixed MigLayout line wider than the page. They
  are five pieces (`ScanFormPanel.flag`: box + spelling, the gap as the piece's right
  inset) in a gui-audio `WrapLayout`, so they wrap; both cards end inside a 1000- and a
  900-point page. Narrower than about 900 the Targets head line is the next thing that
  does not fit; not touched.
- *Group editor:* every row of the page shrank together when the checklist was taller
  than the page, the buttons' row included. The checklist's row has `shrinkprio 200` and
  `hmin 60`, Save / Cancel and their row `hmin pref` (and `wmin pref`).
- MigLayout ignored the negative `gapright` / `gapleft` used for the history bar's
  `WrapLayout` panel earlier that day; it is `pad` now, and the end button is on the
  table's edge.
`ProbeLibraryHeadTest` checks all of it (cards and flags inside the page at 1000 and 900,
Save / Cancel at page heights 760, 420 and 300, both themes; 1/0), rendered and read.
**Unexplained, seen in the renders only:** the editor's Save paints dark green instead of
the accent on the second and third open of the editor in one test run; nothing in the
app sets that colour. Not checked in the running app.

**2026-11-12 — a store that does not open bent the unlock screen (uncommitted):** "when you
open the vault step catch datastore open issues as when it fail the login window gets
crooked". Three causes found by reading, the first is the one that bends the window:
1. `storeMessage` is a one-line `InlineMessage` (a `JLabel`), and the failure's own message
   was put in it. A data store failure is long (H2 through the pool: "Database may be
   already in use: <path>. Possible solutions: …"), so the label, the form and the card
   grew as wide as the sentence.
2. The worker caught `Exception` only; an `Error` (a missing driver class, a static
   initialiser) left the worker with nothing shown.
3. `onStoreOpened` (the frame's `storeOpened`: `AppContext`, `AppShell`) ran uncaught on
   the EDT, and the frame kept its context when the shell failed, so the next Open was
   ignored (`if (ctx != null) return`).
**Now:** the one-line message says *The store could not be opened.* (or *created*, or *The
store opened, but the application could not start on it.*) and a `WrapLabel` row under the
form (`UnlockPage.STORE_FAILURE`, hidden while empty, wrapped at the form's width from a
resize listener) carries the reason: `UnlockPanel.storeFailureReason` walks the cause chain
and answers with a plain sentence for a file in use (90020), refused credentials (28000),
a wrong encryption password (90049) and a damaged file (90030), otherwise the failure's
first line, at most 400 characters; `breakLongWords` gives a path a line break after a
separator, since a word with no space is cut at the form's edge. The worker catches
`Throwable` and the stack trace goes to the console. `NoSneakMain.AppFrame.storeOpened`
keeps nothing until the shell is built and closes the store when it is not.
`UnlockPanelStoreFailureTest` (2/0): the reasons, and a real panel on a real installation
with an opener that throws a pool-wrapped SQL failure, a long message with a path, a
`NoClassDefFoundError`, and a host that fails, in both themes — the form's position, width
and the screen's preferred width are the same before and after, Open is enabled, step 1
is still the open one. Rendered and read. **Not reproduced on the real failure:** the
maintainer's actual failing store was not at hand, so which message bent the window is
inferred from the code, and the H2 wording matched by `storeFailureReason` was written
from H2's error codes, not captured from a failing run. Seen in the dark render, not
touched: the folder icon of the Location field's *Choose…* button paints nothing
(gui-audio `DirectoryField`, the same untinted-icon fault as Help).

**2026-11-12 — icons on the dark theme, all of them (uncommitted, gui-audio):** "fix the
choose button icon and all other icons in dark theme". Cause: all 70 bundled svgs are one
`#5A5A5A` stroke, and every icon built without a colour painted that grey on a dark
button. Fixed in one place instead of per call site: `IconUtil.SVGIcon.paintIcon` uses
`UITokens.text()` for an untinted icon while `FlatLaf.isLafDark()`, the colour being part
of its raster cache key. gui-audio reinstalled (`mvn -o -pl gui-audio install
-DskipTests`). Checked: five light renders are byte-identical before and after; the dark
renders of the unlock screen (Choose…), Scan history bar and Probe library bar show their
icons; `UnlockPanelStoreFailureTest` 2/0, `ProbeLibraryHeadTest` 1/0. Not looked at one by
one: the assistant's pages, the PDF viewer's toolbar and the host detail pane in dark;
they use the same class. Icons that are not `SVGIcon`s (anything painted by hand) are not
covered; none was seen.
**The green Save, explained (not changed):** `new IconUtil.SaveIcon(16, Color.WHITE)` is a
tinted `SVGIconWidget`, and those set the **host's background** when they paint, dark
green for Save. That is why Save turns green after its first paint on the probe group
editor, the probe editor (`ScanPanel`), the provider form and the skill editor
(ai-assistant), although `UITokens.primary` styles them in the accent colour. Left for
the maintainer to decide: `IconUtil.svgIcon("io/xlogistx/gui/icons/save.svg", 16,
Color.WHITE)` in those four places keeps them accent-coloured.
**Decided and done the same day** ("make the save buttons purple like the other primary
buttons"): that replacement is in `ScanPanel` (group editor, probe editor),
`ProvidersPanel.providerFormSave` and `SkillsPanel` (the editor's Save). Build clean,
`ProbeLibraryHeadTest` 1/0; the group editor rendered on its second and third open, where
it used to be green, is accent-coloured in both themes. The probe editor, the provider
form and the skill editor were changed the same way but not rendered; ai-assistant's own
suite was not rerun.

**2026-11-12 — Access Control off the View menu (uncommitted):** "under view there is access
control remove it from menu but keep the code". `MenuBarFactory`: the `Screen.ACL` item and
the separator before it are commented out with the two lines that put them back. Nothing
else changed: `SubjectSecManagerPanel`, `Screen.ACL`, the navigator route and the
sidebar's Admin section (shown to a super-admin) are as they were, so the page is still
reachable from the sidebar. Build clean; no test covers the menu; not looked at in the
running app.

**2026-11-12 — the header: subject and Sign out on the left (uncommitted, gui-audio):** "on
the main window on the top move user and sign out to the left and make sign out does not
shrink". `HeaderBar` was brand · chip · push · subject · actions; it is brand · subject ·
actions · chip, nothing pushed right. Brand, subject and each action have `wmin pref`; the
chip has `wmin 0`, so a long store path is what a narrow window cuts. The order (subject
before the chip) is the assistant's reading of "to the left". gui-audio reinstalled.
`PageHeadActionsTest` also checks Sign out on every page it opens (not shrunk, inside the
window, ending left of 640) at 1280 and 760 points in both themes: 1/0; rendered and
read. Not clicked in the running app.

**2026-11-14 — Scan history actions left-aligned (uncommitted):** "in the scan history push
all the controls buttons from view to delete all left aligned". `ScanPanel.buildResultPanel`:
the actions' `WrapLayout` is always `LEFT`; on the search's line they follow the count (they
were right-aligned there). `ProbeLibraryHeadTest` also checks View starts in the left half.
Then the Probe library bar ("do the same for the probe library bar"): `buildProbePanel`'s
bar columns are `[260!][][][][]push`, so the three buttons follow the count; the test checks
Restore bundled probes starts right after the count at 1400 and 1000, and Probe definition
is whole and inside the page. The Probe groups bar had nothing to move (search and count
only). Then "move edit and delete next to the name": in `buildLibraryProbeCard`'s and
`buildGroupCard`'s header (`[][][]push`, the name `wmin 0`, the buttons `wmin pref`) Edit
and Delete follow the name. The test selects a probe, then saves a group and selects it,
and checks both panes; both rendered and read.

**2026-11-14 — the Chat page left-aligned (uncommitted, ai-assistant):** "do the same to chat
window left align". `ChatHistoryPanel`'s bar: Open / Edit / Delete follow the count.
`ChatPanel.options`: Send history and Auto-copy code follow the Model box. `PageHeadActionsTest`
checks Open follows the count at 1280. The conversation's options row is not rendered by any
test (no chat is open in it). Then "do the same for skills and providers": the Skills and
Providers bars have Edit and Delete / Remove after the count, the provider key picker's Use
after its count. `PageHeadActionsTest` checks the Chat, Skills and Providers bars at 1280;
the key picker is not opened by any test and was not rendered.
`PageHeadActionsTest` took about four minutes ("why PageHeadActionsTest takes so long to run"):
its `layoutAll` helper recursed into every child twice per level, doubling the work with each
level of nesting. It is one invalidate pass and one top-down layout pass now: 6 s, and its 20
pictures are byte-identical to the slow run's. `ProbeLibraryHeadTest` has the same helper
(a smaller tree, about 10 s) and was left as it is.
Then "do the same for the capture page": `CapturePanel.column` puts the Areas and Captures
buttons right after each column's note, in one `WrapLayout` line that wraps in a narrow
column (at 760 the buttons were cut with dots). `PageHeadActionsTest` checks, at 1280 and
760, that the first button of each column follows the note and that every button is whole.

**2026-11-14 — the Profile page's look (uncommitted, gui-audio too):** "the profile look and
feel is not consistant". The maintainer did not say which part; what the render showed and
what was changed, the assistant's reading: (1) the content was a grey slab 480 points wide
on the white card: `SubjectPanel.scroll` now clears the opacity of every panel in a page's
content (Settings had the same slab); (2) Password, Identifiers and Addresses were boxed
`ListSection`s beside an unboxed Name block: `ListSection` paints no background and no
border; (3) its add button follows the title; (4) the Save icon on the four primary buttons
of `SubjectPanel` is the white `save.svg`. `PageHeadActionsTest` paints Profile and
Settings at 1280 and 760 in both themes (painted only, nothing asserted); read at 1280.
Not rendered: the address editor, the change-password card, the API key editor. The row
actions (pencil, trash) are still at the right end of each row.

**2026-11-14 — the Settings page (uncommitted):** "do the same for the settings page". The
grey slab was already gone with the Profile change and Settings has no boxed section and
no add button, so what was left, the assistant's reading of the full-page render: the
rules between the blocks ran the card's full width where Profile's are as wide as the
text column (now `width 504!`), and the Font size row started two points to the right of
the Theme row (now `pad 0 -2 0 -2`). `PageHeadActionsTest` paints both pages whole in a
1900-point window (`-tall.png`). Not changed: *Export backup* keeps its outline look (it
is not a primary button).

**2026-11-14 — the API Keys page (uncommitted):** "do the same for the api keys page". In
the detail pane of a selected key (`SubjectPanel.buildKeyCard`) Edit and Delete follow the
key's label (`[][][]push`, buttons `wmin pref`), like the probe and probe group panes; they
were at the right end. The assistant's reading: the page's head, bar and grey detail pane
already matched the other table pages. `PageHeadActionsTest` stores a key, selects it and
checks Edit follows the label and Delete follows Edit, both whole, at 1280 and 760 in both
themes (`page-api_keys-selected-*.png`). Not rendered: the key editor, the Add key dialog.

**2026-11-10, evening — "none of the hoverover are showing" (uncommitted, cause not confirmed):**
a real `AppFrame` on a throwaway store, hovered with `java.awt.Robot`, showed every tooltip of
the Scan form while the window was active, so no code path drops them. The one condition that
did suppress them is FlatLaf's `ToolTipManager.enableToolTipMode=activeApplication` (Swing shows
no tooltip while no window of the app has the focus); `themes/FlatLaf.properties` now sets
`allWindows`. The Targets and Command areas also got tooltips (`TARGETS_FIELD` /
`COMMAND_FIELD` descriptions), which they never had. **Open:** the maintainer to confirm in the
running app; if tooltips are still missing, note what was done just before (a menu, a dialog,
a capture) — that is the next lead.

## Status check (2026-10-21, Windows dev box) — the store follows the datastore's deployment model

The maintainer's instruction: *"the model how to setup the local h2 database changed, read it from
the datastore project"*. What changed upstream between 2026-10-09 and 2026-10-21 (zoxweb-datastore
`e46b7b8`, io-xlogistx `1147986`, jars installed 00:34–00:35 on 2026-10-21; record:
`zoxweb-datastore/h2p-datastore/CLAUDE.md` → the `H2PSetup` row and the `ShiroIniRealmMain`
paragraph, `SHIRO-DS.md` → the 2026-10-20 entries):
- A **deployment** is a `SecretStore` vault whose **mandatory** entries are `master-key`,
  `super-admin-id`, `super-admin-password` and `db.url` (plus `db.user`, `db.password`,
  `db.enc-password`, `app-id`), set up once by **`H2PSetup command=create`** (vault, H2 file,
  `SecurityAdminTool bootstrap-super-admin` = catalog + super-admin + common app with its
  registrar, `create-app` for the deployment's default app, `shiro.ini` written and loaded once).
- At **run time** an application sets nothing up (`ShiroIniRealmMain.build`): vault → master key
  into `KeyMakerProvider`, `H2PDSCreator.toAPIConfigInfo` + controller + key maker, the store
  registered under `ResourceManager.Resource.DATA_STORE`, `ShiroUtil.loadSecurityManager(shiro.ini)`
  installed as the global security manager, `ShiroDSDomainSecurityManager.fromGlobal(store)`
  (attached, not self-managed), `setSuperAdminPrincipalID` from the vault.
- The **app login gate** (user rule 2026-10-20): a login carrying a domain and app succeeds only
  when the subject's grants in that app imply `app:login` — the `app_user` starter role carries
  it, the super-admin's wildcard applies in every login. no-sneak's login is scoped to
  `xlogistx.com-nosneak`, so a subject created by a bare `createSubjectID` can no longer log in.
- Dual ownership (`app_guid` on every entity, app-owned registered classes) is in the store but
  touches no-sneak only through the schema: no no-sneak class is registered on the app.

**Done in `no-sneak-app`** (record: `no-sneak-app/CLAUDE.md` → the 2026-10-21 block); all
uncommitted, the maintainer commits:
- `NoSneakStore` rewritten. An installation directory holds `no-sneak.store`, `no-sneak.mv.db`
  and **`shiro.ini`**. `create(location, vaultPassword, FirstRun)` runs `H2PSetup command=create`
  in-process with every answer given (`db.path` = the directory, `db.name=no-sneak`, encrypted,
  `app.id=xlogistx.com-nosneak`, INI beside the vault) — the **operator is the super-admin**
  (`FirstRun.adminID/adminPassword` → `super-admin-id/password`, password rules enforced before
  the run); empty DB passwords are generated by the set-up and live only in the vault. The
  app's registrar `registrar.xlogistx.com-nosneak` (the app's owner and `app_admin`; user,
  2026-10-21: *"this is the app super-admin and he should have a password too"*) gets the
  **operator's password** as a second login beside its JWT one (`setRegistrarPassword` =
  `createCredential(registrar, CIPassword)`, kept when one exists); its signing key, printed
  once by the set-up, is discarded (no-sneak never signs up through a registrar JWT).
  `open(location, vaultPassword)` is the `ShiroIniRealmMain` model above, refuses a vault lacking a
  mandatory entry ("predates the current set-up model") or a missing INI, and verifies the no-sneak
  app exists; it no longer seeds or creates anything. `bootstrap` stays for stores not set up by
  `H2PSetup` (the mock-store tests, `NoSneakMain.createDomainSecManager`). New
  `grantAppUser(dsm, subject)` = the no-sneak app's `app_user` role, idempotent.
- `Session.registerUsernamePassword` grants `app_user` after `createSubjectID` (else the realm
  refuses the login); `loginUsernamePassword` uses the `char[]` token constructor (the `String`
  one is deprecated upstream).
- `DataStoreSetupPanel`: on a directory without a vault it asks for the **operator username,
  password and confirmation** and the DB user (default `sa`) / password / encryption password
  (empty = generated); the factory takes a `NoSneakStore.FirstRun`. `NoSneakMain` wiring updated;
  `ds.location=` + `ds.store-password=` unchanged.
- Tests: `TestSecurity.createUser` (create + grant) replaces the bare `createSubjectID` in the
  eight mock-store suites; `DataStoreSetupFlowTest` rewritten on the new path (vault entries,
  INI, attached manager, operator login through the wildcard, the registrar's password login
  into the app, an ungranted subject refused, sign-up login through `app_user`, pool-thread
  isolation, wrong password, reopen) plus a
  refusal case; it uses `target/no-sneak-setup-test/<id>` rather than `@TempDir` because the
  set-up's URL carries `DB_CLOSE_DELAY=-1`. **79 / 79** through IntelliJ (10 classes).

**Decisions taken here, the maintainer may overrule:** the operator typed on the setup screen is
the store's super-admin (the model makes the entry mandatory; a desktop store has one operator)
and the registrar's password is that same password (one operator, one secret to remember; it can
be changed later through `updateCredential` or the admin tool);
further accounts still sign up from the login screen through the direct `createSubjectID` +
`app_user` grant, not the registrar path; no DB password is asked for by default (generated).

**Not done / to know:**
- Installations written before this session (vault without super-admin, no `shiro.ini`, tables of
  the pre-2026-10-19 class names) are refused by `open` with the reason — the one at `/data/ds` in
  the IntelliJ run configuration `NoSneakMain` is one of them: delete it and run without arguments
  for the setup screen, then put its vault password back in the run configuration.
- The app was not launched with a window this session (tests only).
- `xlogistx-scan` `NSCoreUtil` (Mongo path, D9) and D5/D6 of the 2026-10-05 check unchanged
  (Mongo deprecated 2026-10-25: H2 now, PostgreSQL next).

## Status check (2026-10-05, Windows dev box) — the app absorbed the upstream security update

The maintainer's "major code update" of 2026-10-05 across zoxweb-core, zoxweb-datastore and
io-xlogistx (all three committed 18:18–18:20, jars installed 18:13–18:14): `DomainSecurityManagerDefault`
deleted from core; the Shiro manager, realm and `SecuritySetup` moved from
`zoxweb-datastore/xlogistx-shiro-ds` (module removed) into io-xlogistx `shiro`, the admin CLI into
`opsec`; the h2p store refuses every connection without a `SecurityController` **and** a `KeyMaker`
with the master key loaded, and checks every row against the thread-bound Shiro subject. Before
this session the repo compiled against the new jars but the app could not open its store at
runtime. Everything below is uncommitted (the maintainer commits).

**Done in `no-sneak-app`** (record: `no-sneak-app/CLAUDE.md` → the 2026-10-05 block):
- `NoSneakStore` (new): an installation = a directory with the vault `no-sneak.store` (opsec
  `SecretStore`: master key + `db.*` entries) and the encrypted H2 file. `create` (first run) /
  `open` (every run, vault password is the one secret) → master key into `KeyMakerProvider`,
  `ShiroSecurityController` + key maker on the config, connect, `bootstrap` (catalog seeded, app
  `xlogistx.com-nosneak` ensured, Shiro sessions never time out). `NoSneakMain` takes `ds.location=` +
  `ds.store-password=`; `DataStoreSetupPanel` asks for the vault password and shows the DB
  fields only on a directory without a vault.
- `Session`: unbound Shiro subject login scoped to the no-sneak app; `getDataStore()` is a
  `Proxy` wrapping each store call in `SubjectSwap` (the panels and the assistant run on pool
  threads); `asSubject` / `runAsSystem`; `logout` ends the subject; `loginAPIKey` removed with the
  login screen's API-key card; a vendor's domain/app on an external key is metadata
  (`vendor-domain` / `vendor-app`), not the key's `app_id` — the 3 pending `APIKeyRoundTripTest`
  cases are closed by that decision; `registerUsernamePassword` reports the real reason.
- `AssistantStorage` reads the subject view; `SubjectPanel` runs backup/restore in the system
  context and shows the vendor fields.
- Tests: `TestSecurity` + 7 round-trip suites on the mock store, `DataStoreSetupFlowTest` on a
  real vault + encrypted H2 with the access check on (two users, pool threads, isolation, logout,
  wrong vault password, reopen). **78 / 78** through the `.claude/tools` launcher; `cp.txt` moved
  to JUnit 6.1.3 (6.1.2 is gone from the local repository). Whole reactor `test-compile` green.

**Decisions taken here, the maintainer may overrule** (the plan's D1/D3/D4/D5/D7 in
`zoxweb-datastore/h2p-datastore/no-sneak-plan.md`): vault next to the database, its own password;
sign-up stays the direct `createSubjectID` with BCrypt, no registrar, no `app_user` grant (a scoped
password login needs none); no super-admin and no `super-admin-id` entry in a desktop vault
(enforcement off); the keys no-sneak generates itself stay as they are (D5 open). The manager
has no `loginUnboundSubject(principal, password, domain, app)`; the four lines live in
`Session.loginUsernamePassword` — upstream's call whether to add it.

**Not done / to know:**
- The app was not launched with a window this session (tests only). The IntelliJ run
  configuration `NoSneakMain` still carries the old `ds.user=… ds.enc-password=…` arguments; change it
  to `ds.location=<dir> ds.store-password=<pw>`, or run without arguments for the setup screen.
- Existing no-sneak databases (pre-vault, subjects without subject keys, keys in clear) do not
  open through the new path — D6, start fresh or write a migration.
- `xlogistx-scan` `NSCoreUtil` (Mongo path) builds the Shiro manager but opens its store without
  a controller/key maker; Mongo is on standby (D9). **Deprecated 2026-10-25** — the store is H2,
  PostgreSQL is next; the Mongo branch is not to be extended.

## Priority matrix (2026-09-11) — discovery closed out; port detection and protocol identification next

*Supersedes the "Suggested order" above for everything that touches scanning.* Host discovery
(`xlogistx-net`) was reviewed on 2026-09-11, and every code item that review and the earlier
§13.21 list raised has been fixed, unit-tested and live-checked on the Windows box in three work
packages (`xlogistx-net` §13.22 and §13.23-A/B/C). What remains there is hardware-gated
or by design (rows N1–N5). The rest of this matrix is the scan pipeline in `xlogistx-scan` v2:
stage 1 (live ports, `NMapScanner.portScanStage` → `PortScanCallback` on `NIOSocket`) and stage 2
(protocol identification, `probeStage` → `ProbeChecker` → JSON probe FSMs). Rows come from a
read-only exploration of that code on the same date; none of the P-rows has been fixed.

**Rules every slice inherits** (set by the maintainer): no thread ever blocks a pool thread
(no semaphore / sleep / join / blocking `get()` on injected executors); `ScheduledExecutorService`
and `ExecutorService` are constructor or method parameters, obtained from `TaskUtil` only at the
composition root; `NIOSocket` is the transport for every Java socket and is passed in, never
looked up; assessment only — detection from advertised versions, extensions and ordinary
handshake behaviour, never exploitation (repo root `CLAUDE.md`, *Operating scope*).

Columns: **sev** C = correctness, W = wire discipline, D = diagnosability, H = hygiene/coverage,
P = parity (v1 had it, so it is a regression at merge). **effort** S < 1 day, M 1–3 days, L > 3.
**here** = unit-testable on the Windows dev box with no live target.

### `xlogistx-net` — what is still open after packages A–C

| id | defect | sev | effort | needs | here | files |
|---|---|---|---|---|---|---|
| ~~N1~~ | **FIXED 2026-09-11 (wave 1).** A probe registered but never sent (the sender threw before arming its deadline) left the call incomplete; `PendingCall.failRemaining` closes every open slot and each `ping()` calls it from its abort path. Pinned by `PendingCallTest.aCallWhoseProbeWasNeverSentStillCompletes`. §13.23-E. | — | — | — | — | `util/PendingCall`, three `ping()` methods |
| ~~N2~~ | **FIXED 2026-09-11 (wave 1).** `hostscan observe [seconds] [--cache]` reports events and cached neighbours separately and prints `cache().snapshot()` per interface. First wire evidence of the IPv6 learner: a neighbour's `fe80::` learned from frame headers alone. §13.23-E. | — | — | — | — | `tools/HostScan`, `tools/HostScanFormat` |
| N3 | IPv6 unicast-NS re-solicit (the v6 twin of §13.13's unicast ARP) deliberately not built; a passive v6 sighting while a v6 resolve is pending gets no re-solicit. Needs a `dst16` overload of `Icmp6.neighborSolicitation`; the wire exists since 2026-09-13 (Linux dev box, §13.24). | P | M | — | codec test + live on the Linux box | `codecs/Icmp6`, three backends' `learnSender` |
| N4 | Hardware-gated measurements: M1 (Mac `observe 60` before/after `ip6` in the filter), M9 (v6 neighbour + arena-shutdown race on a Mac). ~~L1 (Linux NDP never on a wire)~~ **closed 2026-09-13 (§13.24)**, which also found and fixed a first-reply snapshot defect in Linux `discoverIpv6Segment`; Darwin has the same shape and is M9's to fix. | D | S each | a Mac | N | — |
| ~~N5~~ | **FIXED 2026-09-11 (§13.23-D).** S6: futures completed inline on reader threads, so a blocking user continuation could stall that NIC's capture (or ICMP JVM-wide). Completions now hop to the injected dispatcher; the reader never runs a continuation; RTTs are unchanged because they are computed before the hop. Pinned by `CompletionThreadTest`. | — | — | — | — | `util/PendingResolve`, `util/PendingCall` |

### `xlogistx-scan` stage 1 — live ports

| id | defect | sev | effort | depends on | here | files |
|---|---|---|---|---|---|---|
| ~~P1~~ | **FIXED 2026-09-11 (wave 1).** `PortScanCallback.exception` uses the v1 table: refused → CLOSED `conn-refused`, reset → CLOSED `reset`, unreachable/no-route → FILTERED `no-route`, deadline → FILTERED `timeout`, **anything else → FILTERED `error:<Class>`**. The callback reports `Result(state, reason, rttMs, banner)`; the scanner no longer guesses. `PortScanCallbackTest` (17). | — | — | — | — | `v2/nmap/PortScanCallback.java` |
| ~~P2~~ | **FIXED 2026-09-11 (wave 1).** RTT measured to `connectedFinished`; the socket stays open for min(1 s, timeout) on the injected scheduler and the first volunteered bytes (≤ 1024, ISO-8859-1) become `PortReport.banner`. TTL stays −1: a connect scan cannot see it. Live: xlogistx.io:443 rtt 1 ms, google.com:443 rtt 25 ms, no banner on TLS ports as expected. **Not yet rendered**: see P20. | — | — | — | — | `PortScanCallback.java`, `NMapScanner.scanHostPorts` |
| ~~P3~~ | **FIXED 2026-09-11 (wave 1).** `NMapConfig` defaults are 256 in flight / 2000 per second (matching `SweepOptions.defaults()`); explicit 0 still means unlimited. `NMapParseCommandTest.defaultsAreBoundedNotUnlimited`. | — | — | — | — | `v2/nmap/NMapConfig.java` |
| ~~P5~~ | **FIXED 2026-09-11 (wave 1).** `PortScanCallbackTest` (17 cases) and `UnitTest` (exactly-once, limiter released once). | — | — | — | — | tests |
| ~~P6~~ | **FIXED 2026-09-11 (wave 4).** `NMapScanner.scan(...)` returns a `ScanHandle` with `cancel()`/`isCancelled()`/`completion()`. Cancel flips a flag checked at every stage boundary and before every launch, aborts each in-flight `PortScanCallback`/`UdpScanCallback` (`abort()` -> `FILTERED/cancelled`), tears down each `ProbeChecker` sweep (delivers a `cancelled` result so barriers drain), and closes the `HostScanner` session; the report is delivered once with `ScanReport.cancelled` and a progress warning. `NMap.main` cancels on Ctrl-C (shutdown hook) and on the wait-budget timeout; `ScanPanel` has a Stop button (`IconUtil.StopIcon`) and its timeout path now cancels. Idempotent, nothing blocks. `ScanCancelTest` (8). Live: cancel 500 ms into a `-Pn` scan -> 7 ports completed, 1 `filtered/cancelled`, exit 0.55 s; full run unaffected. | -- | -- | -- | -- | `NMapScanner`, `NMap`, `PortScanCallback`, `UdpScanCallback`, `ProbeChecker`, `ScanPanel` |
| ~~P7~~ | **FIXED 2026-09-11 (wave 3 δ).** `-sU` UDP scan (`nmap/UdpScanCallback`, `UdpProbePayloads`): connected ephemeral datagram socket per host:port, one datagram + one retransmit at half budget; reply → `open/udp-response` (+RTT); ICMP port-unreachable → `closed/port-unreach`; other unreachable → `filtered/no-route`; silence → `open|filtered/no-response`. DNS and NTP payloads, empty datagram elsewhere, **no SNMP** (a community string is a credential guess). Probe stage runs `dns.json` on UDP ports that answered. Paced by the same limiter. Live: `xlogistx.io -sU -p U:53 -sV` → `53/udp open udp-response 6 ms dns`. `UdpScanCallbackTest` (10), `UdpProbePayloadsTest` (3). | — | — | — | — | `v2/nmap/UdpScanCallback`, `UdpProbePayloads`, `NMapScanner`, `NMap`, `NMapConfig` |
| ~~P9~~ | **FIXED 2026-09-11 (wave 1).** `--top-ports N`, `T:`/`U:` prefixes, `--open` (config flag, see P21), `-T0..-T5` mapped onto in-flight/rate/timeout; `-sS -sF -sX -sN -sA -sW -sM -O --stealth` rejected with a message naming the flag and the assessment-only rule. Live: `xlogistx.io --top-ports 10` (5 open), `google.com -p T:80,443 -T3`, `xlogistx.io -sS` → exit 2 with the message. `-O` is rejected rather than mapped to a heuristic. | — | — | — | — | `NMap.java`, `NMapConfig.java` |
| ~~P19~~ | **FIXED 2026-09-11 (wave 1).** OPEN reason is `connected` (was the false `syn-ack`); the engine reference's test count corrected (145 in 11 classes; that file was deleted 2026-10-26); the plan log (also deleted 2026-10-26) no longer named `PortScanner`. | — | — | — | — | docs, `NMapScanner.scanHostPorts` |

### `xlogistx-scan` stage 2 — protocol identification

| id | defect | sev | effort | depends on | here | files |
|---|---|---|---|---|---|---|
| ~~P4~~ | **FIXED 2026-09-11 (wave 3 δ).** The probe stage is paced by the scan's `ScanGate` (formerly `RateLimiter`; same class, renamed when its token-bucket pacer was replaced by zoxweb `RateController` so both modules pace with one leaky-bucket rule) through `ProbeChecker(nio, probes, ConnectionGate)` + `GatedProbeTransport.Registry`: a candidate holds one slot from admitted `start()` to delivery/cancel (unadmitted candidates are not started, so no timer runs while they wait); a deep probe's enumeration children are counted but never blocked, so a probe never waits on itself; cancelled losers hand slots back. `ProbePacingTest`, `GatedProbeTransportTest`. Live: `google.com -p 80,443 -sV --max-inflight 2` completes with full detail in 19 s vs ~6 s uncapped. | — | — | — | — | `v2/runtime/GatedProbeTransport`, `ProbeChecker`, `RateLimiter`, `NMapScanner.probeStage` |
| ~~P8~~ | **FIXED 2026-09-11 (wave 3 δ).** The probe stage runs UDP probes (`dns.json`) on UDP ports that answered the UDP scan, via `ProbeChecker.check(host, port, "udp", cb)`. Live: `xlogistx.io -sU -p U:53 -sV` → `53/udp open dns`. | — | — | — | — | `NMapScanner.probeStage` |
| ~~P10~~ | **FIXED 2026-09-11 (wave 2 γ).** `ProbeContext` runs the user callback after releasing its monitor (`guarded` depth counter; `deliver` parks the result), so `FirstSweep.onResolve` and the losers' `cancel()` never run under a context monitor. `ProbeContextTest.theUserCallbackRunsOutsideTheContextMonitor` and two siblings. | — | — | — | — | `v2/runtime/ProbeContext.java` |
| ~~P11~~ | **FIXED 2026-09-11 (wave 2 γ).** `ProbeTransport` seam (`NioProbeTransport` in production) + injected scheduler/executor; `ScriptedTransport` and `ManualScheduler` drive the FSM with no socket or timer. `ProbeContextTest` (18): banner match/capture, split reads, nomatch, error, both wait timeouts, watchdog, unmapped outcome, failed write, reconnect, STARTTLS → handshake start, cancel, exactly-once, stale `armGen` timer. Still live-only: the BC handshake, enumeration children, JSSE `tls-connect`. | — | — | — | — | `v2/runtime/*` |
| ~~P12~~ | **FIXED 2026-09-11 (wave 2 γ).** `ProbeCheckerTest` (14): two-tier ordering, portScoped exclusion, election waits for higher priority, immediate win + cancel, none-identified fallback, `checkAll` order. `SendBytesTest` (7) pins the codecs and text-only templating; `MongoPayloadTest` (3) verifies both hex payloads against OP_QUERY/OP_MSG. Live: xlogistx.io 22 (OpenSSH 8.2p1), 25 (JAMES, STARTTLS → PQC X25519MLKEM768), 443 (PQC, TRUSTED, TLS 1.3 only, grade A); google.com 443 (PQC, TLS 1.0–1.3, grade C). | — | — | — | — | tests |
| ~~P13~~ | **FIXED 2026-09-11 (wave 3 ε).** `enumerate-groups` action: one single-group TLS 1.3 handshake per candidate (3 ML-KEM hybrids, 5 curves, 2 FFDHE) → `supported-groups` + `server-group-preference`; in `https-scan`/`tls-scan`; report-only advisory when no hybrid is accepted. Live: xlogistx.io accepts 8 groups, google.com 3, both prefer X25519MLKEM768. `GroupProbeCallbackTest`, `GradeTest`. | — | — | — | — | `analysis/GroupProbeCallback`, `ProbeContext.enumerateGroups` |
| ~~P14~~ | **FIXED 2026-09-11 (wave 3 ε).** `NetworkRevocationChecker`: OCSP POST to the AIA responder, then CRL from the CDP, non-blocking on the injected `HTTPNIOSocket`, bounded by `revocationTimeoutMs` (default 5 s), exactly-once, soft-fail `UNKNOWN/<method>-unreachable`; `revocation-date`/`-reason` kept; CRL signature and freshness verified. Live: both hosts GOOD via crl (neither CA publishes an OCSP responder any more; the OCSP branch is covered by the BC fixture). `RevocationCheckerTest` (9). **Addendum 2026-09-20:** the live verification was on the ungated `ProbeChecker` CLI; the gated path (`NMapScanner`, the app) built its contexts without a socket and reported `UNKNOWN`/`none` on every scan until `GatedProbeTransport.Registry.create` was fixed to keep it (`GatedContextRevocationTest`). | — | — | — | — | `analysis/*RevocationChecker`, `ProbeContext.checkRevocation`, `GatedProbeTransport.Registry` |
| ~~P15~~ | **FIXED 2026-09-11 (wave 3 ε).** `enumerate-ciphers` offers opsec's strong + weak + insecure TLS 1.2 sets (39) and all 5 TLS 1.3 suites; each accepted suite recorded with version/strength/key-exchange/forward-secrecy; `server-cipher-preference` from two ordered offers; RC4/NULL/EXPORT/DES/anon cap the letter at C. Enumeration budget: at most 64 child connections per deep probe. Live: google.com shows TLS_RSA_* and 3DES. See P24 for the grading side effect. | — | — | — | — | `ProbeContext.enumerateCiphers`, `Grade`, `ProbeResult` |
| ~~P16~~ | **FIXED 2026-09-11 (wave 1).** `Checker.TargetGuard`: resolves once on the pool, rejects loopback, link-local, site-local/ULA, unspecified, multicast and anything resolving to them; REST path answers 401/400 via `Responder`. `CheckerPrivateIpTest` (6). | — | — | — | — | `v2/service/Checker.java` |
| P17 📌 | **PINNED 2026-09-11 by the maintainer — recorded, deliberately not scheduled.** the SSL-Labs-parity posture checklist (`xlogistx-scan` → *Vulnerability-scanning backlog* since 2026-10-26; ACTION-PLAN item 1 before) (padding-oracle family, named-CVE evidence from version/extension presence only, renegotiation, downgrade/SCSV, compression, ALPN, resumption, 0-RTT, DH hygiene, intolerance, HSTS/pinning). Detection-only by design; anything not decidable without an exploit attempt stays unimplemented. | P | L (many S/M) | P11, P13 | mostly live | new actions + probe JSON |
| ~~P18~~ | **FIXED 2026-09-11 (wave 1).** Ticks are applied to the parsed `NMapConfig` (`ScanPanel.ProbeSelection`), keyed by stored-record GUID, never spliced into the command; re-save updates the existing row. **Remaining, nmap side (P22):** a stored probe named exactly like a bundled one still runs both. | — | — | — | — | `ScanPanel.java` |
| ~~P23~~ | **FIXED 2026-09-11 (wave 4 λ).** Not a classpath mismatch — every BC artifact is 1.86 — but a defect inside `bctls-jdk18on` 1.86 as published: its multi-release `versions/9/SSLEngineUtil` returns `ProvSSLEngine` while the un-versioned `ProvSSLContextSpi` calls the `SSLEngine` descriptor, so `createSSLEngine` throws on JDK ≥ 9 whenever BCJSSE (registered at position 2 by `SecUtil`) resolves `"TLS"`. `ProbeSecureCallback` now mints the `tls-connect` engine from `SunJSSE` explicitly; PQC stays on the BC TLS-API path. Also fixed: `sslUpgraded` was empty while zoxweb 2.4.0 signals handshake completion only there, so `https-version` could never complete. Live: `Server: gws` on google.com, `NOYFB` on xlogistx.io. `BcjsseEngineCreationTest` (3) includes a canary that fails once a consistent bctls is on the classpath — then remove the explicit provider. **Canary fired and workaround removed 2026-09-20** (`bctls` 1.85 on the classpath); `TlsConnectContextTest` (2) replaces it. | — | — | — | — | `runtime/ProbeSecureCallback.java` |
| ~~P24~~ | **FIXED 2026-09-11 (wave 4 μ).** `Grade.CipherPosture` applies SSL Labs' tiers: insecure (RC4/NULL/EXPORT/DES/anon) → C; no forward secrecy (static RSA/ECDH) or 3DES → B; forward-secret CBC → advisory "CBC suites accepted: …; prefer AEAD", letter unchanged. Forward secrecy from `supported-cipher-suite-details`, name-inferred otherwise. `Grade.toString()` prints advisories. Live: xlogistx.io back to A with the CBC advisory; google.com stays C. `GradeTest` (37). | — | — | — | — | `grade/Grade.java` |
| ~~P20~~ | **FIXED 2026-09-11 (wave 2 ο).** Every formatter renders per-port `reason` and, when measured, the RTT (Normal columns, JSON `reason`/`rttMs`, XML `rttms` on `<port>` + `<extraports>`, CSV trailing `reason,rttms`, gnmap owner/rpc slots). Live on xlogistx.io in all five formats. `FormattersTest` (11). | — | — | — | — | `v2/nmap/output/*` |
| ~~P21~~ | **FIXED 2026-09-11 (wave 2 ο).** One shared rule, `HostReport.portsToRender(cfg)`: `--open` lists only potentially-open ports and keeps the hidden counts; without it a non-open state is listed up to 10 entries and collapsed beyond, as nmap does. | — | — | — | — | `ScanReport.RenderSelection`, all formatters |
| ~~P22~~ | **FIXED 2026-09-11 (waves 2 ο + 3 δ).** `U:` ports are scanned by the UDP stage with or without `-sU`; `buildChecker` keeps one definition per name (stored shadows bundled with a warning). | — | — | — | — | `NMap`, `NMapScanner` |

### Divide-and-conquer slices — no two slices edit the same file

| slice | rows | files owned | order note |
|---|---|---|---|
| α port callback | P1, P2, P5 | `PortScanCallback.java`, `PortScanCallbackTest`, `UnitTest` | first; α's `scanHostPorts` edit is the one touch on `NMapScanner` — δ waits for it |
| β config / CLI | P3, P9, P19 | `NMapConfig.java`, `NMap.java`, `WellKnownPorts.java`, docs | parallel with α |
| γ probe orchestration | P10, P11, P12, P4 | `ProbeContext.java`, `ProbeChecker.java`, their tests | P11's seam first, then P10, P12, then P4 (also touches `NMapScanner.probeStage` — after α) |
| δ UDP | P7, P8 | new `UdpScanCallback`, `NMapScanner` stage insertion, `NMap` flag | after α and β land |
| ε posture | P13, P14, P15, P17 | `ProbeContext` TLS methods, `analysis/`, probe JSON | after γ's P11 seam; each item is its own PR |
| ζ app + REST | P16, P18 | `Checker.java`, `ScanPanel.java` | parallel with everything |
| η discovery leftovers | N1, N2, N3 | `util/PendingCall`, `tools/HostScan`, `codecs/Icmp6` | parallel with everything; N4 waits for hardware |
| — cancel | P6 | `NMapScanner`, `NMap`, `ScanPanel` | last: cuts across α, δ and ζ |

Recommended first wave: **α + β + ζ + η in parallel** (all small, all unit-testable here), then
γ, then δ and ε, then P6.
