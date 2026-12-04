package io.xlogistx.nosneak.app.ui.ssh;

import io.xlogistx.opsec.OPSecUtil;
import org.apache.sshd.common.NamedResource;
import org.apache.sshd.common.config.keys.PublicKeyEntry;
import org.apache.sshd.common.config.keys.writer.openssh.OpenSSHKeyEncryptionContext;
import org.apache.sshd.common.config.keys.writer.openssh.OpenSSHKeyPairResourceWriter;
import org.apache.sshd.common.util.security.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.zoxweb.server.security.CryptoUtil;
import org.zoxweb.shared.crypto.CryptoConst;
import org.zoxweb.shared.security.CredentialInfo;
import org.zoxweb.shared.security.SubjectCredential;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The rules and the key forms of the SSH Logins page (2026-12-02): which credentials are SSH
 * logins, the checks before a save and a connection, the publish script, and — for every key
 * type the page offers — that the private key text handed to JSSH is read back by the loader
 * JSSH uses, and that the public key line is the one that loader derives.
 */
class SshLoginModelTest {

    private static SubjectCredential password(String label, String login) {
        SubjectCredential sc = new SubjectCredential();
        sc.setName(label);
        sc.setSubjectID(login);
        sc.setCredentialType(CredentialInfo.Type.PASSWORD);
        sc.setSecret("not-a-real-password".getBytes(StandardCharsets.UTF_8));
        return sc;
    }

    private static SubjectCredential key(String label, CryptoConst.PKInfo type) throws GeneralSecurityException {
        SubjectCredential sc = new SubjectCredential();
        sc.setName(label);
        sc.setSubjectID("root");
        OPSecUtil.singleton().generateKeyPairInto(sc, type);
        return sc;
    }

    @Test
    void theTableListsPasswordsAndSshKeysOnly() throws Exception {
        SubjectCredential pqc = key("kem", CryptoConst.PKInfo.ML_KEM_768);
        List<SshLoginModel.Row> rows = SshLoginModel.rows(List.of(password("zeta", "admin"), pqc, key("Alpha", CryptoConst.PKInfo.ED_25519)));
        assertEquals(List.of("Alpha", "zeta"), rows.stream().map(SshLoginModel.Row::label).toList(), "an ML-KEM key is not an SSH login");
        assertTrue(rows.get(0).key());
        assertEquals("EdDSA:Ed25519", rows.get(0).algorithm());
        assertEquals("Alpha · root · EdDSA:Ed25519", rows.get(0).summary());
        assertEquals("zeta · admin · password", rows.get(1).summary());

        SshLoginModel model = new SshLoginModel();
        model.setRows(rows);
        assertEquals("Key pair", model.getValueAt(0, SshLoginModel.COL_KIND));
        assertEquals("Password", model.getValueAt(1, SshLoginModel.COL_KIND));
        assertEquals("—", model.getValueAt(1, SshLoginModel.COL_ALGORITHM));
        assertEquals("admin", model.getValueAt(1, SshLoginModel.COL_LOGIN));
        assertTrue(rows.get(1).matches("ADMIN") && rows.get(1).matches("password") && !rows.get(1).matches("root"));

        assertTrue(SshLoginModel.sshAlgorithm("RSA:3072") && SshLoginModel.sshAlgorithm("EC:secp384r1"));
        assertFalse(SshLoginModel.sshAlgorithm("EC:secp256k1"));
        assertFalse(SshLoginModel.sshAlgorithm("ML-DSA:ML-DSA-65"));
        assertFalse(SshLoginModel.sshAlgorithm(null));
    }

    @Test
    void aSaveAndAConnectionAreRefusedWithTheReason() {
        List<SshLoginModel.Row> existing = SshLoginModel.rows(List.of(password("lab", "admin")));
        existing.getFirst().login().setGUID("guid-1");
        assertNull(SshLoginModel.validate("new", "root", existing, null));
        assertEquals("Give the login a label.", SshLoginModel.validate(" ", "root", existing, null));
        assertTrue(SshLoginModel.validate("LAB", "root", existing, null).contains("already has the label"));
        assertNull(SshLoginModel.validate("lab", "root", existing, "guid-1"), "its own label is not taken");
        assertTrue(SshLoginModel.validate("x", "", existing, null).contains("login name"));
        assertTrue(SshLoginModel.validate("x", "ro ot", existing, null).contains("no spaces"));

        assertNull(SshLoginModel.validateEndpoint("10.0.0.5", ""));
        assertNull(SshLoginModel.validateEndpoint("host.example", "2222"));
        assertTrue(SshLoginModel.validateEndpoint(" ", "22").contains("host"));
        assertTrue(SshLoginModel.validateEndpoint("a b", "22").contains("no spaces"));
        assertTrue(SshLoginModel.validateEndpoint("h", "70000").contains("1 to 65535"));
        assertEquals(22, SshLoginModel.parsePort(" "));
        assertEquals(-1, SshLoginModel.parsePort("ssh"));
        assertEquals("root@10.0.0.5:22", SshLoginModel.endpoint("root", " 10.0.0.5 ", 22));
    }

    @Test
    void thePublishScriptAddsTheKeyOnceAndTakesNothingElse() {
        assertEquals("nosneak-lab-router", SshLoginModel.keyComment(" lab router "));
        assertEquals("nosneak", SshLoginModel.keyComment("';$("), "nothing of a hostile label reaches the line");
        assertEquals("nosneak-rm--rf", SshLoginModel.keyComment("'; rm -rf '"), "only letters, digits, dot, dash and underscore");
        String line = "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIIV8 nosneak-lab";
        String script = SshLoginModel.publishScript(line);
        assertFalse(script.contains("\n"), "one line: Run types a line and presses Enter");
        assertTrue(script.contains("grep -qxF '" + line + "' ~/.ssh/authorized_keys || echo '" + line + "' >> ~/.ssh/authorized_keys"), script);
        assertFalse(script.contains("> ~/.ssh/authorized_keys;") && !script.contains(">> "), "appends, never replaces");
        assertThrows(IllegalArgumentException.class, () -> SshLoginModel.publishScript("ssh-ed25519 AAAA'; rm -rf ~"));
        assertThrows(IllegalArgumentException.class, () -> SshLoginModel.publishScript("ssh-ed25519 AAAA\nrm"));
        assertThrows(IllegalArgumentException.class, () -> SshLoginModel.publishScript(" "));
    }

    @ParameterizedTest
    @EnumSource(value = CryptoConst.PKInfo.class, names = {"ED_25519", "RSA_2048", "RSA_3072", "RSA_4096", "EC_256", "EC_384", "EC_521"})
    void theKeyFormsAreTheOnesTheSshClientReads(CryptoConst.PKInfo type) throws Exception {
        assertTrue(SshLoginModel.KEY_TYPES.contains(type));
        SubjectCredential sc = key("k", type);
        assertEquals(CredentialInfo.Type.PUBLIC_KEY, sc.getCredentialType());
        assertEquals(type.toCanonicalID(), sc.getAlgorithm());
        assertTrue(SshLoginModel.sshUsable(sc));

        // the private key text, read by the loader JSSH logs in with
        byte[] pem = OPSecUtil.singleton().toPKCS8PEM(sc);
        assertTrue(new String(pem, StandardCharsets.US_ASCII).startsWith("-----BEGIN PRIVATE KEY-----\n"));
        Iterable<KeyPair> loaded = SecurityUtils.getKeyPairResourceParser().loadKeyPairs(null, NamedResource.ofName("k"), null, new ByteArrayInputStream(pem));
        KeyPair kp = loaded.iterator().next();
        String line = OPSecUtil.singleton().toSSHPublicKeyLine(sc, null);
        assertEquals(PublicKeyEntry.toString(kp.getPublic()), line, "the published line is the loaded key's own");
        assertEquals(line + " nosneak-k", OPSecUtil.singleton().toSSHPublicKeyLine(sc, "nosneak-k"));
        assertEquals(2, line.split(" ").length, "type and key, no stray text");
        // and the script takes it
        assertNotNull(SshLoginModel.publishScript(OPSecUtil.singleton().toSSHPublicKeyLine(sc, SshLoginModel.keyComment("k"))));
    }

    @ParameterizedTest
    @EnumSource(value = CryptoConst.PKInfo.class, names = {"ED_25519", "RSA_2048", "EC_256", "EC_521"})
    void anOpenSshKeyFileIsImported(CryptoConst.PKInfo type) throws Exception {
        KeyPair original = CryptoUtil.generateKeyPair(type);
        // via the loader first, so the file is written from the key classes an SSH tool would hold
        SubjectCredential source = new SubjectCredential();
        source.setSecret(original.getPrivate().getEncoded());
        KeyPair asSsh = SecurityUtils.getKeyPairResourceParser().loadKeyPairs(null, NamedResource.ofName("k"), null,
                new ByteArrayInputStream(OPSecUtil.singleton().toPKCS8PEM(source))).iterator().next();
        String expectedLine = PublicKeyEntry.toString(asSsh.getPublic());

        ByteArrayOutputStream plain = new ByteArrayOutputStream();
        OpenSSHKeyPairResourceWriter.INSTANCE.writePrivateKey(asSsh, "test", null, plain);
        SubjectCredential sc = new SubjectCredential();
        OPSecUtil.singleton().importSSHPrivateKeyInto(sc, plain.toByteArray(), null);
        assertEquals(type.toCanonicalID(), sc.getAlgorithm());
        assertEquals(expectedLine, OPSecUtil.singleton().toSSHPublicKeyLine(sc, null));
        KeyPair again = SecurityUtils.getKeyPairResourceParser().loadKeyPairs(null, NamedResource.ofName("k"), null,
                new ByteArrayInputStream(OPSecUtil.singleton().toPKCS8PEM(sc))).iterator().next();
        assertEquals(expectedLine, PublicKeyEntry.toString(again.getPublic()), "the imported key logs in as the same key");

        // the same file under a passphrase: refused without it, read with it
        OpenSSHKeyEncryptionContext context = new OpenSSHKeyEncryptionContext();
        context.setPassword("file-passphrase");
        context.setCipherName("AES");
        context.setCipherMode("CTR");
        context.setCipherType("256");
        ByteArrayOutputStream sealed = new ByteArrayOutputStream();
        OpenSSHKeyPairResourceWriter.INSTANCE.writePrivateKey(asSsh, "test", context, sealed);
        assertThrows(Exception.class, () -> OPSecUtil.singleton().importSSHPrivateKeyInto(new SubjectCredential(), sealed.toByteArray(), null));
        SubjectCredential fromSealed = new SubjectCredential();
        OPSecUtil.singleton().importSSHPrivateKeyInto(fromSealed, sealed.toByteArray(), "file-passphrase");
        assertEquals(expectedLine, OPSecUtil.singleton().toSSHPublicKeyLine(fromSealed, null));

        assertThrows(Exception.class, () -> OPSecUtil.singleton().importSSHPrivateKeyInto(new SubjectCredential(), "not a key".getBytes(StandardCharsets.UTF_8), null));
    }

    /** A PuTTY sample key from MINA SSHD's own tests (src/test/resources/ssh-keys, Apache License 2.0). */
    private static byte[] ppk(String name) throws Exception {
        try (java.io.InputStream in = SshLoginModelTest.class.getResourceAsStream("/ssh-keys/" + name)) {
            assertNotNull(in, name);
            return in.readAllBytes();
        }
    }

    @Test
    void aPuttyKeyFileIsImported() throws Exception {
        OPSecUtil op = OPSecUtil.singleton();
        String[][] plain = {
                {"PuttyKeyUtilsTest-ssh-ed25519-KeyPair.ppk", "EdDSA:Ed25519", "ssh-ed25519 "},
                {"PuttyKeyUtilsTest-ssh-rsa-KeyPair.ppk", "RSA:", "ssh-rsa "},
                {"PuttyKeyUtilsTest-ecdsa-sha2-nistp256-KeyPair.ppk", "EC:secp256r1", "ecdsa-sha2-nistp256 "},
        };
        for (String[] f : plain) {
            byte[] file = ppk(f[0]);
            assertTrue(op.isPuttyKeyFile(file), f[0]);
            SubjectCredential sc = new SubjectCredential();
            op.importSSHPrivateKeyInto(sc, file, null);
            assertTrue(sc.getAlgorithm().startsWith(f[1]), f[0] + " " + sc.getAlgorithm());
            assertTrue(SshLoginModel.sshUsable(sc), f[0]);
            String line = op.toSSHPublicKeyLine(sc, null);
            assertTrue(line.startsWith(f[2]), line);
            // the public key inside the PuTTY file is the one the stored key gives
            String publicLines = new String(file, StandardCharsets.US_ASCII).replace("\r", "");
            publicLines = publicLines.substring(publicLines.indexOf("\n", publicLines.indexOf("Public-Lines:")) + 1,
                    publicLines.indexOf("Private-Lines:")).replace("\n", "");
            assertEquals(f[2] + publicLines, line, f[0]);
            // and the stored private key is read by the SSH client's loader as that key
            KeyPair kp = SecurityUtils.getKeyPairResourceParser().loadKeyPairs(null, NamedResource.ofName("k"), null,
                    new ByteArrayInputStream(op.toPKCS8PEM(sc))).iterator().next();
            assertEquals(line, PublicKeyEntry.toString(kp.getPublic()), f[0]);
        }

        // version 2 under a passphrase, and version 3 (Argon2id) under a passphrase
        String[][] sealed = {
                {"super-secret-passphrase-AES-256-CBC-ssh-ed25519-KeyPair.ppk", "super secret passphrase", "EdDSA:Ed25519"},
                {"PuttySpecialKeysTest-ssh-rsa-argon2id-KeyPair-123456.ppk", "123456", "RSA:"},
        };
        for (String[] f : sealed) {
            byte[] file = ppk(f[0]);
            assertThrows(Exception.class, () -> op.importSSHPrivateKeyInto(new SubjectCredential(), file, null), f[0] + " without its passphrase");
            assertThrows(Exception.class, () -> op.importSSHPrivateKeyInto(new SubjectCredential(), file, "wrong"), f[0] + " with a wrong passphrase");
            SubjectCredential sc = new SubjectCredential();
            op.importSSHPrivateKeyInto(sc, file, f[1]);
            assertTrue(sc.getAlgorithm().startsWith(f[2]), f[0] + " " + sc.getAlgorithm());
            assertNotNull(op.toSSHPublicKeyLine(sc, null));
        }
        assertFalse(op.isPuttyKeyFile("-----BEGIN OPENSSH PRIVATE KEY-----".getBytes(StandardCharsets.US_ASCII)));
    }
}
