package io.xlogistx.nosneak.app.ui.scan;

import io.xlogistx.scan.nmap.NMapConfig;
import io.xlogistx.scan.nmap.PortState;
import io.xlogistx.scan.nmap.ScanReport;
import io.xlogistx.scan.nmap.output.OutputFormat;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The report model reads the engine's own JSON: hosts, ports, the per-port grade / PQC / trust the
 * engine wrote, and the derived counts and host posture the result tables show.
 */
public class ReportViewTest {

    private static final String SAMPLE = """
            {
              "scanner": "XNMap", "startTimeMs": 1761297242000, "startTime": "2026-10-24T09:14:02Z",
              "durationMs": 6210, "durationSec": 6.21, "targets": 3, "up": 2, "hostsDown": 1,
              "command": "10.0.0.0/24 -p 1-1024 -sV", "cancelled": false,
              "hosts": [
                {"host": "10.0.0.12", "ip": "10.0.0.12", "hostname": "nas.lan", "up": true, "reason": "arp-reply",
                 "mac": "00:11:22:33:44:55", "macVendor": "Example Networks Inc", "latencyMs": 1,
                 "portStats": {"open": 2, "closed": 1022, "filtered": 0},
                 "ports": [
                   {"port": 22, "protocol": "tcp", "state": "open", "reason": "connected", "rttMs": 2,
                    "service": "ssh", "version": "OpenSSH 9.8", "probe": {"probe": "ssh-version", "tls-state": "NONE"}},
                   {"port": 443, "protocol": "tcp", "state": "open", "service": "https", "version": "nginx 1.27",
                    "tls": "DIRECT_TLS", "pqc": "PQC", "certValidity": "VALID", "certChainTrust": "TRUSTED",
                    "grade": "grade=A pqc=PQC_READY trust=TRUSTED advisories=[CBC suites accepted: TLS_ECDHE_RSA_WITH_AES_128_CBC_SHA; prefer AEAD]",
                    "probe": {"probe": "https-scan", "tls-version": "TLSv1.3", "cipher-suite": "TLS_AES_256_GCM_SHA384",
                              "key-exchange-group": "X25519MLKEM768", "cert-subject": "CN=nas.lan", "cert-issuer": "CN=Internal CA",
                              "cert-not-after": "2026-12-04T00:00:00Z", "supported-groups": ["X25519MLKEM768", "X25519"],
                              "supported-protocol-versions": ["TLSv1.3", "TLSv1.2"]}}
                 ]},
                {"host": "10.0.0.23", "ip": "10.0.0.23", "up": true,
                 "ports": [
                   {"port": 631, "protocol": "tcp", "state": "open", "service": "ipp", "tls": "DIRECT_TLS", "pqc": "NOT_READY",
                    "certValidity": "EXPIRED", "grade": "grade=D pqc=CLASSICAL_ONLY trust=EXPIRED",
                    "probe": {"probe": "tls-scan", "tls-version": "TLSv1.2", "key-exchange-algorithm": "RSA"}},
                   {"port": 80, "protocol": "tcp", "state": "open", "service": "http"}
                 ]},
                {"host": "10.0.0.9", "up": false, "ports": []}
              ]
            }
            """;

    /** The grade as fields (2026-12-07): each advisory is one entry, a comma inside one does not cut it. */
    @Test
    void theGradeIsReadAsFieldsAndAsTheOlderOneLine() {
        String json = """
                {"hosts": [{"host": "10.0.0.5", "up": true, "ports": [
                  {"port": 443, "protocol": "tcp", "state": "open", "service": "https", "tls": "DIRECT_TLS",
                   "grade": {"letter": "B", "pqc-readiness": "PQC_CAPABLE", "trust-verdict": "TRUSTED",
                             "trust-reason": "Certificate chain anchors to a trusted Root CA [TRUSTED]",
                             "advisories": ["Certificate expires in 10 days (notAfter 2026-12-17T08:00:00Z) - renew it",
                                            "Server accepts no post-quantum key-exchange group (offered X25519MLKEM768, SecP256r1MLKEM768; accepted x25519)"]}},
                  {"port": 8443, "protocol": "tcp", "state": "open", "service": "https", "tls": "DIRECT_TLS",
                   "grade": {"pqc-readiness": "UNKNOWN", "trust-verdict": "UNKNOWN"}},
                  {"port": 9443, "protocol": "tcp", "state": "open", "service": "https", "tls": "DIRECT_TLS",
                   "grade": "grade=C pqc=CLASSICAL_ONLY trust=TRUSTED advisories=[Disable TLS 1.0 (deprecated)]"}
                ]}]}
                """;
        List<ReportView.Port> ports = ReportView.parse(json).hosts().get(0).openPorts();
        assertEquals("B", ports.get(0).gradeLetter());
        assertEquals("TRUSTED", ports.get(0).trust());
        assertEquals(2, ports.get(0).advisories().size(), ports.get(0).advisories().toString());
        assertTrue(ports.get(0).advisories().get(1).endsWith("accepted x25519)"));
        assertEquals(null, ports.get(1).gradeLetter(), "no letter awarded");
        assertTrue(ports.get(1).advisories().isEmpty());
        assertEquals("C", ports.get(2).gradeLetter(), "a report saved before the change");
        assertEquals(List.of("Disable TLS 1.0 (deprecated)"), ports.get(2).advisories());
    }

    /** {@code --probe-match all} (2026-10-31): a port's {@code probes} list reads as one identification per probe. */
    @Test
    void everyIdentificationOfAPortIsListed() {
        String json = """
                {"hosts": [{"host": "10.0.0.5", "up": true, "ports": [
                  {"port": 443, "protocol": "tcp", "state": "open", "service": "https",
                   "probe": {"probe": "https-scan", "service": "https", "service-version": "nginx 1.27"},
                   "probes": [
                     {"probe": "https-scan", "service": "https", "service-version": "nginx 1.27"},
                     {"probe": "https-version", "service": "https"},
                     {"probe": "tls-scan"}
                   ]},
                  {"port": 22, "protocol": "tcp", "state": "open", "service": "ssh",
                   "probe": {"probe": "ssh", "service": "ssh"}}
                ]}]}
                """;
        ReportView.Report r = ReportView.parse(json);
        List<ReportView.Port> ports = r.hosts().get(0).openPorts();
        assertEquals(List.of("https-scan · https nginx 1.27", "https-version · https", "tls-scan"),
                ports.get(0).identifications());
        assertTrue(ports.get(1).identifications().isEmpty(), "match-first: no list");
        // the sample report carries no probes list on any port
        for (ReportView.Host h : ReportView.parse(SAMPLE).hosts()) {
            for (ReportView.Port p : h.ports()) assertTrue(p.identifications().isEmpty(), p.portLabel());
        }
    }

    @Test
    void readsHostsPortsAndTheEngineGrades() {
        ReportView.Report r = ReportView.parse(SAMPLE);
        assertEquals("10.0.0.0/24 -p 1-1024 -sV", r.command());
        assertEquals(6210, r.durationMs());
        assertEquals("6.2 s", r.durationLabel());
        assertEquals(3, r.hosts().size());
        assertEquals(2, r.upHosts().size());
        assertEquals(4, r.openPortCount());
        assertEquals(2, r.tlsEndpointCount());
        assertEquals(1, r.pqcReadyCount());

        ReportView.Host nas = r.hosts().get(0);
        assertEquals("10.0.0.12", nas.address());
        assertEquals("nas.lan", nas.hostname());
        assertEquals("00:11:22:33:44:55", nas.mac());
        assertEquals("Example Networks Inc", nas.macVendor());
        assertNull(r.hosts().get(1).macVendor(), "no field in the report, nothing invented");
        assertEquals("ssh, https", nas.serviceList());
        ReportView.Port https = nas.ports().get(1);
        assertTrue(https.hasTls());
        assertEquals("A", https.gradeLetter());
        assertEquals("TRUSTED", https.trust());
        assertEquals(1, https.advisories().size());
        assertTrue(https.advisories().get(0).startsWith("CBC suites accepted"));
        assertEquals("TLS 1.3 · X25519MLKEM768", https.tlsSummary());
        assertEquals("nginx 1.27 · https-scan", https.detail());
        assertEquals("443/tcp", https.portLabel());
        assertEquals(List.of("X25519MLKEM768", "X25519"), https.supportedGroups());
        assertFalse(nas.ports().get(0).hasTls());
        assertEquals("OpenSSH 9.8 · ssh-version", nas.ports().get(0).detail());
    }

    @Test
    void hostPostureIsTheWorstTlsPortWithItsPqcWord() {
        ReportView.Report r = ReportView.parse(SAMPLE);
        ReportView.Posture nas = r.hosts().get(0).posture();
        assertEquals("A", nas.letter());
        assertEquals("A · Hybrid PQC", nas.label());
        assertEquals(ReportView.Tone.OK, nas.tone());

        ReportView.Posture printer = r.hosts().get(1).posture();
        assertEquals("D", printer.letter());
        assertEquals("D · Not ready", printer.label());
        assertEquals(ReportView.Tone.DANGER, printer.tone());
        assertEquals(631, r.hosts().get(1).worstTlsPort().port());

        ReportView.Posture down = r.hosts().get(2).posture();
        assertFalse(down.hasTls());
        assertEquals("No TLS", down.label());
        assertEquals(ReportView.Tone.NEUTRAL, down.tone());
    }

    @Test
    void readsWhatTheEngineRendersForReal() {
        ScanReport report = new ScanReport();
        report.config = new NMapConfig().target("10.0.0.1");
        report.commandLine = "10.0.0.1 -p 22";
        report.startTimeMs = 1000;
        report.endTimeMs = 3500;
        ScanReport.HostReport h = new ScanReport.HostReport("10.0.0.1");
        h.ip = "10.0.0.1";
        h.up = true;
        h.ports.add(new ScanReport.PortReport(22, PortState.OPEN));
        h.ports.add(new ScanReport.PortReport(23, PortState.CLOSED));
        report.hosts.add(h);
        String json = OutputFormat.formatter(OutputFormat.JSON).render(report);

        ReportView.Report r = ReportView.parse(json);
        assertEquals("10.0.0.1 -p 22", r.command());
        assertEquals(2500, r.durationMs());
        assertEquals(1, r.hosts().size());
        assertTrue(r.hosts().get(0).up());
        assertEquals(1, r.openPortCount());
        assertEquals("ssh", r.hosts().get(0).openPorts().get(0).service(), "well-known name from the engine");
        assertEquals("No TLS", r.hosts().get(0).posture().label());
    }

    /** The engine's own JSON for a graded TLS port (2026-12-07): the letter and every warning arrive whole. */
    @Test
    void readsTheGradeTheEngineRendersForATlsPort() {
        ScanReport report = new ScanReport();
        report.config = new NMapConfig().target("10.0.0.1");
        ScanReport.HostReport h = new ScanReport.HostReport("10.0.0.1");
        h.up = true;
        ScanReport.PortReport p = new ScanReport.PortReport(443, PortState.OPEN);
        p.probe = io.xlogistx.scan.result.ProbeResult.builder("10.0.0.1", 443, "tcp")
                .service("https")
                .tlsState(io.xlogistx.scan.result.ProbeResult.TlsState.DIRECT_TLS)
                .pqcStatus(io.xlogistx.scan.result.ProbeResult.PqcStatus.PQC)
                .tlsVersion("TLSv1.3")
                .certValidity("VALID")
                .certChainTrust("TRUSTED", "ok")
                .certKeyAnalysis("RSA", "SHA1withRSA", "RSA", 1024, false)
                .addProtocolVersion("TLSv1.3")
                .addProtocolVersion("TLSv1.1")
                .addCipherSuite("TLS_AES_256_GCM_SHA384")
                .complete(true).build();
        h.ports.add(p);
        report.hosts.add(h);
        String json = OutputFormat.formatter(OutputFormat.JSON).render(report);
        assertTrue(json.contains("\"letter\""), json);

        ReportView.Port port = ReportView.parse(json).hosts().get(0).openPorts().get(0);
        assertEquals("F", port.gradeLetter(), "a SHA-1 signature grades F");
        assertEquals("TRUSTED", port.trust());
        List<String> a = port.advisories();
        assertTrue(a.contains("Certificate is signed with an obsolete hash (SHA1withRSA) - reissue it with SHA-256 or stronger"), a.toString());
        assertTrue(a.contains("Certificate public key is too small (RSA 1024 bits) - reissue it with RSA 2048 or larger or an EC key"), a.toString());
        assertTrue(a.contains("Disable TLS 1.1 (deprecated, PCI DSS non-compliant)"), a.toString());
    }

    /** The targets of a rerun on the discovered hosts (2026-11-10): the up hosts' addresses, each once. */
    @Test
    void theDiscoveredTargetsAreTheUpHostsAddresses() {
        String json = """
                {"hosts":[
                  {"host":"10.0.0.1","ip":"10.0.0.1","up":true},
                  {"host":"10.0.0.2","ip":"10.0.0.2","up":false},
                  {"host":"gw.example","ip":"10.0.0.1","up":true},
                  {"host":"nas.example","up":true}
                ]}""";
        assertEquals(List.of("10.0.0.1", "nas.example"), ReportView.parse(json).discoveredTargets());
        assertEquals(List.of(), ReportView.parse("{}").discoveredTargets());
    }

    /**
     * 2026-11-30: an SSH session is offered on the open TCP ports the scan reports as ssh, whatever
     * their number, and on nothing else.
     */
    @Test
    void theSshPortsOfAHostAreTheOpenOnesReportedAsSsh() {
        String json = """
                {"hosts": [
                  {"host": "10.0.0.5", "up": true, "ports": [
                    {"port": 22, "protocol": "tcp", "state": "open", "service": "ssh"},
                    {"port": 2222, "protocol": "tcp", "state": "open", "service": "SSH",
                     "probe": {"probe": "ssh", "service": "ssh"}},
                    {"port": 2200, "protocol": "tcp", "state": "closed", "service": "ssh"},
                    {"port": 22, "protocol": "udp", "state": "open", "service": "ssh"},
                    {"port": 443, "protocol": "tcp", "state": "open", "service": "https"},
                    {"port": 8022, "protocol": "tcp", "state": "open"}
                  ]},
                  {"host": "10.0.0.6", "up": true, "ports": [
                    {"port": 80, "protocol": "tcp", "state": "open", "service": "http"}
                  ]}
                ]}
                """;
        ReportView.Report r = ReportView.parse(json);
        List<ReportView.Port> ssh = r.hosts().get(0).sshPorts();
        assertEquals(List.of(22, 2222), ssh.stream().map(ReportView.Port::port).toList());
        assertTrue(r.hosts().get(1).sshPorts().isEmpty(), "a host without ssh offers none");
    }

    @Test
    void refusesWhatIsNotAReport() {
        assertThrows(IllegalArgumentException.class, () -> ReportView.parse("not json"));
        assertThrows(IllegalArgumentException.class, () -> ReportView.parse("[1,2]"));
        ReportView.Report empty = ReportView.parse("{}");
        assertTrue(empty.hosts().isEmpty());
        assertEquals(0, empty.openPortCount());
    }
}
