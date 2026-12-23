# NoSneak

Assessment tooling for what a network endpoint exposes — TLS posture, **post-quantum
readiness**, and running services — with an AI assistant for making sense of the results.

## What it does

| Area | What you get |
|---|---|
| **Scanning** | Host liveness, open ports, service and version probes, and the TLS / PQC posture of every TLS endpoint, graded per host |
| **Host discovery** | ICMP / ARP / NDP sweeps of a segment you control; the MAC of each host and its vendor name |
| **Probes** | The bundled service probes and your own, one JSON file each, with the definition they follow |
| **AI assistant** | Chats with the providers you configure, fed with the scan reports, captures and skills you attach; switch provider inside a chat |
| **Account** | Your profile, your API keys, the reference data this installation keeps, and the store's backup |

## Opening the store and signing in

The first screen has two steps. **Step 1** opens or creates the store: pick the installation
directory and type its **vault password**. On a first run the same step creates the vault, the
encrypted database and the operator account; every input there carries a tooltip. **Keep the
vault password safe: it is not recoverable.** There is no reset and nobody who can retrieve it;
lose it and the vault, the database and everything they hold are gone for good. **Step 2** signs
you in, or registers a new account, with your own username and password — a different password
from the vault's. The header shows which store is open; the status bar at the bottom shows who is
signed in and the state of the MAC vendor list.

## Where things live

Every page is in the sidebar on the left; the **View** menu lists the same pages. In a short
window the sidebar's list scrolls, and its right edge can be dragged to make it wider or
narrower (double-click the edge for the usual width; the width is remembered). Rest the
pointer on a sidebar item or a menu entry for a line on what the page is for; every button,
option, filter segment and tab carries the same kind of tooltip. The **File** menu has *Sign
out*, which returns to the unlock screen, and *Exit*, which closes NoSneak like closing the
window does.

### Scan

- **Scan** — targets (*Local networks* beside the label lists this machine's own IPv4 networks
  as CIDR blocks; pick one and it is added to the targets, *Refresh* at the bottom reads the
  networks again after one came up), ports, a name, the options (*Service detection*, *Host discovery only*,
  *Skip ping*, *Live hosts only*, *Open ports only*), a timing segment T0 to T5 (each says what
  it sets when you rest the pointer on it), the probes and the **command** they all build.
  The command is the truth: edit it and the form follows; change the form and the command is
  reprinted. Its box is two lines high and wraps, so a long list of targets stays readable;
  Enter runs the scan, Shift+Enter starts a new line. **Hide parameters**, beside *New scan*,
  folds the form to one line with *Run scan*, *Stop* and the command, so the result gets the
  room on a small screen; *Show parameters* brings the form back, and nothing of it is changed
  by folding. In a result's header the command sits in a box you can click and scroll.
  *Host discovery only* and *Ports* are exclusive — the last one you touched wins,
  and a note under the command says when typed ports are not scanned. **Leave Ports empty and
  the selected probes decide**: the scan covers the ports they declare (ssh and https selected:
  22, 2222, 443, 8443), and the field's placeholder names them; with no probe selected it is 1-1024. Type
  a range (`1-2048`) and every port of it is scanned, with the probes on each open one.
- **Probes.** *Add probe* selects the probes of the run (the popup stays open while
  you select several; click outside it when you are done); the selected ones are listed in the
  small read-only box under the button, which scrolls when there are many. Unselect a probe in
  the popup; **Unselect all**, under *All*, unselects every one. The popup's **Groups** section selects a saved group of probes in one go (its
  tooltip lists the members; unselecting it removes just those), and **Save selected as group…** at
  the bottom keeps the selected probes as they stand under a name — they stay individual probes, and
  the report records the probes, never the group. **No probe selected means no probing** — the scan then reports open ports only. The
  *Service detection* box is the shortcut: selecting it with no probe selected selects every probe,
  unselecting it clears them. The **Match** segment under the options says what happens once a
  probe has identified an open port: *First* (the default) stops the others, *All* lets every
  probe finish and keeps each identification — the host detail lists them.
- **The result** sits under the form: the counts (hosts up, open ports, TLS endpoints, PQC
  ready), then a **Hosts** tab — address, hostname, **MAC**, **vendor**, status, open ports,
  services, the worst TLS endpoint's version and key exchange, and the posture letter — with a
  detail pane per host (its ports, the TLS facts, a *Network adapter* block with MAC and vendor,
  and the verdict in words), a **Services** tab with every open port, and the **Raw JSON**.
  *Copy* takes the JSON, the text icon beside it the command the scan ran with, *Send to
  assistant* attaches the report to the open chat, *Scan again* puts the command back in the
  form. *Stop* ends a running scan and keeps the partial report, marked as not saved. **New
  scan**, at the top right of the page, clears the form, the probes and the result so the next
  scan starts from nothing; the previous report is already in Scan History if it completed.
  **Targets** is a box three lines high that wraps and scrolls, so a long list of addresses
  stays readable; separate targets with spaces or line breaks, press Enter to run
  (Shift+Enter for a new line), and use *Clear* beside *Local networks* to empty it. The count
  beside them says how many targets are typed. A scan's **name** is at most 30 characters;
  leave it empty and the scan is named after its targets (*10.0.0.1 and 22 more* when
  there are many).
  **Discovered hosts only**, under the options, narrows the next scan to the hosts the result
  on the page found up: they become the targets, each is checked again, and only the ones that
  still answer are scanned and probed. Unselect it to get the earlier targets back.
- **Scan History** — every report you ran, kept under your account, newest first, with a search
  over every column. Select a row to **View**, **Scan again**, copy its command or result,
  **Send to assistant**, or **Delete** it; select several rows to delete them together, or
  **Delete all** to clear the list after one confirmation.
  Select **Discovered hosts only** beside *Scan again* to load the scan with only the hosts it
  found up as targets; each is checked again before it is scanned.
- **Probe Library** — every probe of yours in one table (name, service, ports, transport,
  priority, origin); the search box matches name, service, description or an exact port. The
  probes that ship with the app were copied into your account the first time you signed in
  (origin *bundled copy*), so every one of them is yours to read, edit, delete and group; a
  probe's name is unique among yours, and renaming one in the editor renames it in your groups
  too. **Restore bundled probes** on the bar adds back any of the shipped probes you no longer
  have and never touches one you changed. Select a row to read its facts and its JSON in full,
  **Edit** or **Delete** it beside its name. Three ways to add one: edit any probe and change
  it, write one by hand with **New probe** against the *Probe definition* shown in the app (the
  editor's *Check* says whether it is valid and what it would probe), or **Write with the
  assistant** — name the service and port, the definition is attached and the request typed for
  you, and the reply carries a **Save as probe** button. A reply with several probes (one for
  TCP and one for UDP, each with its own name) saves them all in one click. The bar's **Probe groups manager**
  button opens **Probe groups**: your named sets of probes (name, how many resolve, description),
  each with its members, badged *missing* when a probe was deleted since. **New group** names one and selects its
  probes in a checklist; **Edit** and **Delete** sit beside the selected group's name; a group
  stores probe names, so it keeps working across edits and says what no longer exists.

### SSH

- **Scripts** — scripts you keep in your store, to send to an SSH session you opened. **New
  script** writes one in the editor (name, description, the path it is installed at, its
  permissions, the text); **Import files** copies one or several script files from this computer,
  each named after its file (a file whose name you already have, an empty one, a binary or one
  over 1 MB is skipped and said). The assistant can write one: press **Write with the assistant**, say what
  the script should do, and the request is typed into your open chat for you to send (or ask in
  any chat yourself); then press **Save as script** under the reply; the editor opens on the reply's code as a new script,
  for you to read, name and save. Connect to a host with **Open SSH** and sign in there; the
  session then shows in the **SSH sessions** list. Pick one session there, or several with Ctrl
  or Shift to send to all of them at the same time. Select one or several scripts and press
  **Run** (each is typed into the session's terminal, line by line) or **Install** (each is
  written as a file on the server at its install path; a path that does not start with `/` is
  under the login's home folder). **Install in folder** opens a window on the server's folders
  first (those of the first picked session): open folders with a double-click, press Select,
  and the scripts are written in that folder under their own file names, this one time; their
  install paths stay as they are. A confirmation names the scripts and every picked session first.
  On a session the scripts go one after the other; the first one that fails stops the rest for
  that session, and the other sessions carry on. What a script
  prints stays in the SSH terminal: NoSneak does not read it or keep it.
- **SSH Logins** — the logins you keep for remote hosts: a login name with a password, or with
  a key pair. **Generate key pair** makes a new pair here (Ed25519, RSA or EC); **New password
  login** stores a password; **Import key** reads an existing private key file (OpenSSH, PEM or
  PuTTY `.ppk`, asking for its passphrase when it has one); the public key comes from the same
  file, so a key a server already accepts works there at once. The password or the private key is sealed in your
  store and is never shown. **A login is tied to no host:** select a login, type a **Host** (and
  a port, 22 when empty) and press **Connect**; the SSH client opens the session and the host
  accepts the login or refuses it, and a refusal is shown as the host gave it. Nothing is tried
  by itself and no second login is tried after a refusal. A key login shows its **public key**
  line, with a copy button. **Publish key** adds that line to the authorized keys of the
  account an open session is signed in to (sign in there with a password first), after a
  confirmation; keys already on the server are kept. It is for a Linux or Unix server. **Open
  SSH** on a scanned host offers your logins as well as typing the login by hand.
- **SSH Hosts** — the hosts you keep to connect to: a label, a host name or address, and a port
  (22 when empty). **New host** adds one; Edit and Delete follow the selected host's label.
  **A host is tied to no login:** select a host, pick one of your logins in the **Login** box
  (or *Type the login in the SSH client*) and press **Connect**. A refusal is shown as the
  host gave it. Hosts can be put in **groups**: *New group* takes a name and the hosts you
  select, and a host can be in several. The Group box shows one group's hosts, and **Connect
  group** signs in to all of them with the picked login after one confirmation that names
  each host. Each host is tried once; a host that refuses is listed with its reason.

### Assistant

- **Chat** — the list of your chats is the page: open one to continue it, or **New chat** by
  naming it and picking the provider and model. Inside a chat:
  - the **Provider** box switches the assistant for the next message — the chat is rebound,
    the model list refilled with that provider's models, and the transcript stays; every reply
    says which **provider · model** answered it, so a chat that changed hands stays readable;
  - the **Model** box is a filter as well as a list: type to narrow it (`mini` matches
    anywhere, `gpt*` is a pattern, `!mini` excludes, `*` shows everything the provider
    discovered, audio and embedding models included). The Model box of the **Edit chat** and
    **New chat** forms, and the **Default model** of a provider, search the same way;
  - **Send history** sends the whole conversation with each message, unselected only the new
    message goes. To leave old turns out, set a **marker**: the flag icon on one of your
    prompts sends the history from that prompt on, and a line in the conversation shows where;
    **Start history here** puts the marker after the last message, so the next prompt starts
    fresh; **Clear history** removes the marker and unselects the box in one click. Nothing is
    deleted from the chat. **Auto-copy code** puts the fenced code of every reply on the clipboard;
  - the **+** button attaches to the next message: skills (an *md* skill goes with the message,
    a *prompt* skill is pasted into the composer), images from disk, and the **capture areas**
    to shoot when you press Send; what is attached shows as chips above the input box, each
    removable from its ×;
  - a report sent from the scanner shows in full at the end of the transcript with a *Delete*
    until it is sent;
  - the **copy icon** on a past prompt puts its text back in the composer to send it again,
    the **×** inside the input box empties the prompt;
  - the **microphone** inside the input box dictates the prompt (Windows only for now): click it,
    speak, click it again, and what you said is put in the prompt for you to review and send.
    Or press **Send** while it is still listening: it stops, the text is added and the message
    goes in one step.
    It runs on this machine, nothing you say is sent anywhere; it needs a speech model, set
    once under *Settings*;
  - every reply has *Copy*, a *PDF* button, **Save as skill** and **Save as probe**;
    **Chat as PDF** in the head prints the whole conversation, attachments included;
  - **Select messages**, on the line under the Model box, puts a box on every prompt: select the ones you want (a
    prompt goes with what was attached to it and its reply), then **PDF of selection** shows
    just those; **Done** leaves the selection and changes no message;
  - **Send by email** sends a PDF attached to an email, through a mail server you saved on the
    *Email* page: the whole chat with the envelope button on that same line (its tooltip says *Send the whole chat as a PDF attached to an email*), the selected messages from the selection's
    line, or one reply from the envelope icon under it. A form asks for the recipients, the
    subject and a message, which you write formatted with the toolbar over it (bold, italic,
    underline, headings, lists, a link, a text colour); **Preview PDF** shows what will be
    attached, and nothing is sent until you confirm a question that names the server and
    every recipient and shows the message as it will arrive. Once the
    message is sent the form closes; if the server refuses it, the form stays open and says why;
  - **Edit** renames the chat or rebinds its provider and model; **All chats** returns to the
    list.
- **Capture** — **Define area** drags out a region of the screen (on any monitor; Esc cancels)
  and keeps it as a named area for the session; **Capture (N)** shoots every area at once and
  keeps the captures under your account. The **Hide window** box beside it decides whether the
  application disappears while an area is drawn or shot: selected, the application hides so it
  never ends up in the picture; unselected, it stays on screen, so you can draw an area over it
  and capture the application itself. Rename, redraw or remove an area; open a capture, send it
  to the chat, rename or delete it, or **Delete all**.
- **Skills** — instructions the assistant can carry into a chat, written in markdown with a live
  preview; a reply can be saved as one with **Save as skill**.
- **Providers** — which of your API keys the assistant may use, each as a provider with a type,
  a base URL and a default model; one key can back several providers. **Add provider** picks a
  key or creates one, and adding it discovers its models. Removing a provider never deletes the
  key.

### Account

- **Profile** — name and date of birth, the password you sign in with (its pencil opens the
  change-password form; the vault password is a different one and is changed outside the app),
  the identifiers you sign in with, and your addresses.
- **API Keys** — the third-party keys the assistant borrows (import, edit, delete). The
  assistant holds none of its own. *Copy* on a key's secret clears the clipboard again a minute
  later.
- **Email** — the mail servers a PDF is sent through: a host, a port, a user and a password
  (what a service such as Mailgun gives you for SMTP), kept sealed in your store; the password
  is never shown again. The connection is always encrypted: port 465 uses TLS from the start,
  any other port (587 when left empty) must upgrade with STARTTLS. **Trust this host** accepts that server's certificate without checking it
  (the connection is still encrypted): select it only for a server with a self-signed
  certificate, or when a security program on this computer inspects encrypted connections.
  **Send test message** sends
  a short message through the selected server to an address you give, to check the settings.
  Sign-in through Google or Microsoft accounts is not supported; a service that gives you an
  SMTP user and password is.
- **Settings** — *Appearance* picks the theme (Light or Dark; it applies at once and
  reloads the pages, so finish a scan first) and the text size of the controls (applies at once,
  Reset returns to the usual 13 points); both are kept for this installation. *Assistant* holds
  the reply timeout and the **speech model** the chat's microphone uses. Pick one in the list:
  a model marked *not downloaded* is fetched by **Download** and kept in the
  `speech-models` folder inside your store's directory; a downloaded one is used as soon as you pick it. Smaller models are faster,
  larger ones more accurate. **Choose file** uses a model file you already have. **Language** is English unless you pick Auto, which lets the engine detect
  the language and is meant for a multilingual model (shown on Windows only, like the microphone). *Sync* refreshes the MAC vendor list (the Wireshark manufacturer file,
  downloaded once at the first sign-in; the status bar shows its state); *Memory* has a
  **Free memory** button that releases, now, the memory nothing uses any more (after a large
  scan or a long chat) and says how much was in use before and after; nothing is closed or
  lost; *Backup* writes the
  whole store to a zip archive and *Restore* reads one back — a backup carries your scan
  reports, which describe your network's layout, so keep it as safe as the store.
- **Access Control** — subjects, permissions, roles and grants; shown to the super-admin only.

### Statistics

**Help → Statistics**, or the **Statistics** button at the right end of the status bar, opens
a window of its own. Click the application and the window goes behind it; press the button
again and it comes back to the front. It shows what the
program is using right now and reads it again every second, or every 3, 5 or 10 seconds (the **Refresh every** box beside the title; your choice is remembered): the memory in use against the most
it may take, the share of the processor, the threads and the background tasks, whether a scan
is running and its name, the size of your store on disk, how long you have been signed in,
the speech model and whether it is loaded, and the SSH connections open in the SSH client
(session, host, port, user, connected or not). A **Free memory** button beside the refresh
box does what the one under *Settings → Memory* does: it releases the memory nothing uses any
more, says how much was in use before and after, and the figures are read again at once. The
rest is read-only; nothing in it is stored or sent, and it closes when you sign out.

## What it will and won't do

It looks, and it reports: TLS handshakes, certificates, service banners, host liveness. It does
not break into anything — no exploiting what it finds, no password guessing, no flooding a target,
nothing built to hide from a log. Traffic leaves under this machine's own address. Point it at
endpoints you own, administer, or have permission to test.

The SSH pages are the one place it acts on a host. Scripts sends a script or a file to an SSH
session you opened, or to several you picked, only when you confirm it for those sessions, and never reads what the shell
answers. SSH Logins opens a session with a login you stored, to the one host you picked, when
you press Connect; SSH Hosts does the same for the hosts of a group you built, once you
confirm the list. Nothing is sent or connected after a scan on its own, no login is tried
on hosts you did not list, and no password is guessed.

## Your data stays yours

Everything is kept in a local **encrypted H2 store** that is opened with your own credentials,
and every scan report, chat, capture, skill and probe is kept under your account alone. The
assistant holds no keys of its own — it borrows the ones you added under API Keys — and nothing
leaves the machine that you did not attach to a message: a report, a capture or a file crosses to
a provider only when you send it, under your own key. A PDF made from a chat leaves by email
only when you press Send on its form and confirm the recipients, through the mail server you
picked. Sign out and nothing of yours stays on screen.
