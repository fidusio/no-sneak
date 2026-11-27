# OS detection — exploration notes

**Status: explored on 2026-11-26, nothing implemented, no decision taken.** This file records
what was discussed with the maintainer and what was found in the code, so the feature can be
assessed later. The question to settle then is whether it is worth having and what it costs
**at scan time** (packets, duration, load); the coding effort is secondary.

Constraints given by the maintainer:

- It is **part of the normal scan**. No separate OS scan, no extra pass.
- libpcap / Npcap is treated as a **requirement** of the scanner. The system runs without it,
  but scanning is poor; the code already detects it automatically.
- The result is a **guess**, and must be shown as one.

## 1. What can and cannot be known from outside

No remote method is certain. The only certain answer comes from the host itself: a login with
the operator's own credentials (SSH, WMI, SNMP) or an agent on the host. That is a different
feature (credentialed inventory) and was not explored.

From outside, the realistic result is:

- the **family** (Windows, Linux, macOS/BSD, network gear) on most hosts that answer;
- a rough **generation** (recent Linux kernel, Windows 10/11) on some;
- the **distribution or version** only when a service announces it in a banner.

## 2. The options that were looked at

| # | Method | Gives | Extra packets | Verdict |
|---|---|---|---|---|
| 1 | Service banners (SSH greeting, HTTP `Server`, …) | Name and often version, when a service says it | none | **Keep — main source for the version** |
| 2 | TTL of a reply | Family only (64 / 128 / 255) | none | **Keep — family check** |
| 3 | MAC vendor | Maker of the network card | none | **Dropped** (maintainer) |
| 4 | Open-port pattern | A hint (135/445/3389 → Windows) | none | Supporting evidence only |
| 5 | Passive TCP fingerprint of the host's SYN-ACK | Family and rough generation | none | **Candidate — see §4** |
| 6 | nmap `-O` (active stack fingerprinting) | Best remote guess | about 16 crafted packets per host | **Rejected by project policy** |

### Why 3 was dropped

A MAC prefix names who made the network card, not what runs on it. An Intel PC runs Windows or
Linux alike, and the prefix says nothing about a version. It can point at a Raspberry Pi or an
Apple device, but that is not a guarantee. It stays in the report's *Network adapter* block and
takes no part in the OS guess.

### Why 4 is only supporting evidence

Port 22 alone proves little now that Windows ships OpenSSH. A port pattern may raise or lower
confidence in a guess made from other evidence; it never makes the guess.

### What 6 does, and why it stays rejected

Real nmap, with `-O`, needs raw packet access and one open plus one closed port, then sends:

- six SYN packets to the open port, 100 ms apart, each with a different set of TCP options
  (reads sequence-number and IP-ID generation, timestamp clock, window sizes, option order);
- two ICMP echo requests with unusual settings and one UDP packet to a closed port (reads how
  the error reply is built);
- one SYN requesting ECN;
- six TCP packets with flag combinations no normal client sends (no flags; SYN+FIN+URG+PSH;
  a bare ACK), to the open and the closed port.

The answers are condensed into a fingerprint and matched against `nmap-os-db`. It is still a
guess: a firewall, NAT device or load balancer in front of the host answers part of it.

It stays out because those packets are deliberately abnormal, sent only to provoke a reaction,
and they are what an intrusion detection system flags. The project's rule is to observe
ordinary handshakes only (root `CLAUDE.md` → *Operating scope*). The engine refuses `-O` at
parse time (`NMap.java`, the rejected-flags list) and `ScanReport`'s class comment says OS
fingerprinting is refused by policy. nmap's database licence also does not allow bundling it.

Options 1, 2, 4 and 5 only read what a host sends back to ordinary traffic. Adopting any of
them means rewording that `ScanReport` comment: the policy against **active** fingerprinting
stays, a **passive** guess is allowed.

## 3. What the code already has (checked 2026-11-26)

- **TTL is half built.** `xlogistx-net` has `codecs/TtlDistance` (`initialTtl`, `hopCount`,
  `osHint`: 64 → Linux/macOS/BSD, 128 → Windows, 255 → network gear/Solaris), and
  `PingProbe` / `HostRecord` carry `ttlOrHopLimit`. Linux reports it (`LinuxIcmpPing`), Windows
  reports it when the pcap reader is alive (`WindowsPcapBackend`), the macOS ICMP path does
  not (`DarwinIcmpPing`: `ttlAvailable` is false).
- **The scan report does not show it.** `NMapScanner` never reads the TTL; `HostReport` has no
  field for it.
- **The capture is already open for the whole scan.** `NMapScanner` opens one `HostScanner`
  session before discovery and closes it after the last stage, so it is live during the port
  scan.
- **TCP frames already reach the capture.** On Windows and macOS the pcap filter is
  `PcapHandle.DISCOVERY_FILTER` = `arp or ip or ip6`. The reader then drops everything that is
  not ARP or ICMP (`WindowsPcapBackend`: `if (!ip.isIcmp())`).
- **Linux:** the maintainer reports capture works on Raspberry Pi and on Linux boxes. The Linux
  backend's capture path was not read during this exploration; confirm it sees TCP frames.
- **Banners are already collected.** The port scan keeps an open port's socket up to one second
  for a volunteered greeting (`PortScanCallback`, `PortReport.banner`), and the probes record
  what a service says.
- A connect scan cannot see the reply packet itself: a `SocketChannel` hides the IP and TCP
  headers (`PortScanCallback` class comment). The headers are only available from the capture.

## 4. Option 5 in detail — passive TCP fingerprint

When the scanner connects to an open port, the host's kernel builds the first reply (SYN-ACK).
Each kernel family builds it differently. The capture already sees that packet; the idea is to
parse it and compare it with a table of known patterns. Nothing is sent for it.

What the reply shows:

| Field | Why it differs |
|---|---|
| TTL | Starts at 64, 128 or 255 by family |
| TCP options and their order | Each stack lists MSS, window scale, SACK and timestamps in its own order with its own padding. The strongest signal: it separates Linux from macOS/BSD, which TTL cannot |
| Window size, window scale | Defaults differ by family and change between generations |
| Don't-fragment bit, IP ID | Some stacks send ID 0 with DF, others count upward |

Known limits:

1. **Needs one open TCP port.** A closed port answers with a reset, which carries the TTL and
   little else. A host with no open port gets the TTL-only family guess.
2. **The reply depends on what the scanner offers.** A host only answers options the
   scanner's own SYN proposed. Windows does not offer TCP timestamps by default, so a scan from
   Windows loses a signal a scan from Linux or macOS has. The pattern table has to be per
   scanning OS, or built only from fields that do not depend on it.
3. **Family and generation, never the version.**
4. **It identifies whichever machine answers.** Behind a proxy or load balancer that is the
   proxy. Behind a port forward each port may be a different inner machine, so the fingerprint
   is per port. Two ports on one address with different fingerprints reveal the forwarding,
   which is worth reporting rather than hiding.
5. **The pattern table is the real work.** Capture and parsing are small. The patterns have to
   be collected and kept current; p0f's SYN-ACK list exists but is old, and no current freely
   bundled one was identified.
6. **The capture must be on the interface the traffic uses.** For a routed target that is the
   interface of the route, not necessarily the one discovery opened.
7. **The scanner's own address and loopback** are not captured.

## 5. How the evidence would combine

- A banner gives the name and version when a service says it.
- The fingerprint, or the TTL alone, gives the family when nothing talks.
- Both agree → high confidence. They disagree (an Ubuntu SSH banner with a Windows
  fingerprint) → say so; it usually means a forward or a proxy.
- Thin or contradictory evidence → *unknown*, never a forced answer.
- The report shows the guess **with its evidence** (for example *Linux (Ubuntu), high — SSH
  banner, TTL 64*), so the reader can judge it.

## 6. Cost at scan time

This is the part to assess before deciding. Estimates from reading the code, not measured.

| Source | Extra packets | Extra scan time | Other load |
|---|---|---|---|
| Banners | none | none (the banner window and the probes already run) | none |
| TTL from the ICMP reply | none | none | none |
| Port pattern | none | none | none |
| Passive fingerprint | none | none | capture and parsing, see below |

The passive fingerprint's load is all local:

- **Frames to look at.** With the present filter every IP frame on the interface reaches the
  reader: the scan's own traffic (a /24 over 1024 ports is about 21,500 connects, each with
  outgoing and returning frames) plus whatever else the machine is doing. A narrower capture
  filter that passes only inbound SYN-ACKs would leave the kernel to discard the rest. Whether
  that needs a second pcap handle or a changed filter on the existing one is open.
- **Memory.** One small record per host, or per open port if forwarding is to be detected.
- **Dropped frames.** A busy capture can drop packets. A missed SYN-ACK costs only that host's
  fingerprint; it must never affect port state, which comes from the socket.
- **No effect on the limits.** Nothing is sent, so the rate cap and the in-flight cap are
  untouched.

Things that would add packets or time, and are therefore **not** proposed: an extra connect to
a host just to get a reply, a retry when the capture missed it, any probe aimed at a closed
port.

To measure before deciding: scan duration and CPU with and without the wider parsing on a /24,
and the capture's drop count during it.

## 7. Open questions for the later discussion

1. Is the family, plus the version when a banner gives it, enough, or is the version the point?
   If the version is the point, only the credentialed route delivers it.
2. Are the targets mostly on the LAN or remote? TTL and fingerprints are less reliable across
   NAT and the internet.
3. Banners and TTL first (small, no new capture work), the fingerprint later? Or all at once?
4. Always on as part of the scan, or behind an option? If a flag is wanted it needs its own
   name: `-O` is rejected as nmap's flag.
5. Where the guess lives in the report (host level, per port, or both), and how a saved report
   stores it. If that touches an NVEntity, it is reviewed first.
6. Who builds and maintains the pattern table, and from which hosts.
7. Confirm the Linux capture path sees TCP frames, and what the macOS backend can give without
   a TTL from ICMP (the captured SYN-ACK does carry one).

## 8. A first experiment, when the time comes

Before any design: capture the SYN-ACK of a few hosts whose OS is known (a Raspberry Pi, a
Linux box, a Windows PC, a Mac, the router), from the Windows dev box and from a Linux scanner,
and compare the fields in §4. That shows how distinct the patterns really are and how much the
missing timestamp signal costs when scanning from Windows. It is a throwaway check, not product
code.
