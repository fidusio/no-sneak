package io.xlogistx.nosneak.app.ui.utility;

import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.scan.data.ProbeType;
import io.xlogistx.scan.data.ProbeGroup;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.ui.ssh.ScriptModel;
import io.xlogistx.nosneak.app.ui.ssh.SshHostModel;
import org.zoxweb.shared.security.SubjectCredential;
import io.xlogistx.scan.data.ReportContent;
import io.xlogistx.nosneak.app.ui.scan.ProbeSelection;
import io.xlogistx.scan.model.ProbeDefinition;
import io.xlogistx.scan.model.ProbeDefinitionLoader;
import io.xlogistx.net.util.NSNetUtil;
import io.xlogistx.shiro.SubjectSwap;
import io.xlogistx.shiro.authc.DomainUsernamePasswordToken;
import io.xlogistx.shiro.ds.DSAuthorizingRealm;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.apache.shiro.subject.Subject;
import org.zoxweb.server.net.NIOSocket;
import org.zoxweb.server.net.OUIDB;
import org.zoxweb.server.security.CryptoUtil;
import org.zoxweb.server.security.HashUtil;
import org.zoxweb.server.task.TaskUtil;
import org.zoxweb.shared.api.APIConfigInfo;
import org.zoxweb.shared.api.APIDataStore;
import org.zoxweb.shared.app.AppIDDefault;
import org.zoxweb.shared.crypto.CIPassword;
import org.zoxweb.shared.crypto.CryptoConst;
import org.zoxweb.shared.data.DataContent;
import org.zoxweb.shared.data.PropertyImpl;
import org.zoxweb.shared.db.QueryMatchString;
import org.zoxweb.shared.filters.FilterType;
import org.zoxweb.shared.io.SharedIOUtil;
import org.zoxweb.shared.security.*;
import org.zoxweb.shared.util.*;

import javax.crypto.SecretKey;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.function.Supplier;


/**
 * Authentication and account state for the signed-in subject, backed by a
 * {@link ShiroDSDomainSecurityManager}. Tracks the current principalID (login identifier) and its
 * subject, and fires an {@code "authenticated"} property-change event on every login/logout.
 *
 * <p><b>The login is a Shiro subject login, kept unbound (2026-10-05).</b> The h2p store checks
 * every read and write against the subject bound to the calling thread, and the panels run their
 * work on {@code SwingWorker} pool threads — a thread-bound login would leave a subject on
 * whichever pool thread happened to run it. So {@link #loginUsernamePassword} logs the Shiro
 * {@link Subject} in without binding it ({@link #subject}), and every datastore call made through
 * this class goes through {@link #getDataStore()} — a view of the store that binds that subject
 * for the duration of the call with xlogistx-shiro's {@link SubjectSwap} and restores the thread's
 * previous state afterwards. {@link #asSubject} does the same for arbitrary work. The manager's
 * own calls (credentials, principals, profile) need no binding: the manager runs its store access
 * in the system context and permission enforcement is off in a desktop store.</p>
 *
 * <p>Result convention: the account-edit methods throw {@link AccessSecurityException} with a
 * human-readable reason and return normally on success.</p>
 */
public class Session {
    private static final String PASSWORD_RULES_MESSAGE = """
            Your password must meet all of the following requirements:
            
            • Be at least 8 characters long.
            • Include at least one uppercase letter (A–Z).
            • Include at least one number (0–9).
            • Include at least one special character (such as !, @, #, $, %, &, *).
            • Cannot be empty or contain only spaces.""";
    private static final String ADDRESSES = "addresses";
    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    /** The app no-sneak is in the app model: {@code xlogistx.com-nosneak} (user, 2026-10-05). */
    public static final String NO_SNEAK_DOMAIN_ID = "xlogistx.com";
    public static final String NO_SNEAK_APP_ID = "nosneak";

    private final ShiroDSDomainSecurityManager domainSecurityManager;
    /** The store as configured: what the manager uses, and what system-context work (backup) needs. */
    private final APIDataStore<?, ?> rawStore;
    /** The subject view of {@link #rawStore}: every call runs with {@link #subject} bound. */
    private final APIDataStore<?, ?> ds;
    /** The logged-in Shiro subject, never bound to a thread outside a {@link SubjectSwap}; null when signed out. */
    private volatile Subject subject;
    private boolean authenticated;
    private String principalID;
    private SubjectIdentifier subjectIdentifier;
    private NIOSocket nio;

    public ShiroDSDomainSecurityManager getDomainSecurityManager() {
        return domainSecurityManager;
    }

    /**
     * The datastore as the signed-in subject sees it: each call binds the Shiro subject to the
     * calling thread for its duration ({@link SubjectSwap}), so the store's access check and its
     * field encryption see the owner, on whatever worker thread the call lands. Signed out, the
     * calls go through unbound and the store returns nothing (and refuses writes). This is the
     * store every screen and {@code AssistantStorage} must use — never the manager's raw one.
     */
    public APIDataStore<?, ?> getDataStore() {
        return ds;
    }

    /** Runs {@code work} with the signed-in subject bound to the calling thread (a no-op binding when signed out). */
    public <V> V asSubject(Supplier<V> work) {
        try (SubjectSwap swap = new SubjectSwap(subject)) {
            return work.get();
        }
    }

    /** {@link #asSubject(Supplier)} for work without a result. */
    public void asSubject(Runnable work) {
        try (SubjectSwap swap = new SubjectSwap(subject)) {
            work.run();
        }
    }

    /**
     * Runs {@code work} in the store's system context — the datastore access checks are lifted
     * for it. For whole-store operations only (backup, restore), never for a screen's own reads.
     */
    public <V> V runAsSystem(Supplier<V> work) {
        APIConfigInfo cfg = rawStore.getAPIConfigInfo();
        SecurityController sc = cfg != null ? cfg.getSecurityController() : null;
        return sc != null ? sc.runAsSystem(work) : work.get();
    }

    // ---------------------------------------------------------------- MAC vendors (2026-10-25)

    /** {@code full_name} of the one {@link DataContent} row that holds the Wireshark manuf file. */
    public static final String MAC_VENDOR_CONTENT_NAME = "Mac-Vendor-Content";
    /** Property event fired after the live vendor table was (re)filled: by the post-login load or a sync. */
    public static final String MAC_VENDORS_EVENT = "macVendors";

    /** A supplier that may fail with I/O, for the manuf download seam. */
    @FunctionalInterface
    interface IOSupplier<T> {
        T get() throws IOException;
    }

    /** Where the manuf bytes come from when the store has none; a test replaces it so it never reaches wireshark.org. */
    private IOSupplier<byte[]> macVendorSource = () -> OUIDB.getRawContent(OUIDB.MAIN_URL, OUIDB.BACKUP_URL);
    private volatile boolean macVendorsLoaded;

    void setMacVendorSource(IOSupplier<byte[]> source) {
        this.macVendorSource = Objects.requireNonNull(source);
    }

    /** True once {@link #loadMacVendors()} has filled the table in this process. */
    public boolean macVendorsLoaded() {
        return macVendorsLoaded;
    }

    /**
     * Fills {@link NSNetUtil#MAC_VENDORS} from the store, after a login (maintainer, 2026-10-25):
     * the store holds one {@link DataContent} named {@link #MAC_VENDOR_CONTENT_NAME} with the
     * Wireshark manuf file as its data and {@link OUIDB#MAIN_URL} as its source id. When
     * the row is missing the file is downloaded once, stored, and loaded; when present its bytes
     * are loaded without any download. The row is app-wide, shared by every subject: it is read and
     * written in the store's system context ({@link #runAsSystem}), so it has no owner and the
     * subject who happened to log in first does not own it. Loads once per process; later calls
     * return at once.
     *
     * @throws IOException when the store has no copy and the download fails or is not a manuf file
     *                     (nothing is stored then; the next login tries again)
     */
    public void loadMacVendors() throws IOException {
        if (macVendorsLoaded) return;
        byte[] data;
        try {
            data = runAsSystem(this::macVendorData);
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
        NSNetUtil.MAC_VENDORS.load(data);
        macVendorsLoaded = true;
        pcs.firePropertyChange(MAC_VENDORS_EVENT, null, NSNetUtil.MAC_VENDORS.size());
    }

    /**
     * What the Settings page shows about the stored vendor list: the entries in the live table,
     * when the row was first stored and when a sync last replaced it (0 = never synced).
     */
    public record MacVendorStatus(int entries, long storedTs, long syncedTs) {
        public boolean stored() {
            return storedTs > 0;
        }
    }

    /** Property on the row stamped by {@link #syncMacVendors()}; the store's own {@code last_update_ts} is set on insert too. */
    private static final String MAC_VENDOR_SYNCED_TS = "synced_ts";

    /** The stored list's timestamps (a projected read, the 3 MB body is not loaded) and the live table's size. */
    public MacVendorStatus macVendorStatus() {
        long[] ts = runAsSystem(() -> {
            List<DataContent> rows = rawStore.search(DataContent.NVC_DATA_CONTENT,
                    List.of("full_name", "source_id", "creation_ts", "properties"), macVendorQuery());
            DataContent row = rows != null && !rows.isEmpty() ? rows.get(0) : null;
            return row != null ? new long[]{row.getCreationTime(), syncedTs(row)} : new long[]{0, 0};
        });
        return new MacVendorStatus(NSNetUtil.MAC_VENDORS.size(), ts[0], ts[1]);
    }

    private static long syncedTs(DataContent row) {
        Object v = row.getProperties() != null ? row.getProperties().getValue(MAC_VENDOR_SYNCED_TS) : null;
        return v instanceof Number n ? n.longValue() : 0;
    }

    /**
     * On demand, from the Settings page's Sync section (2026-10-25): downloads the current list,
     * replaces the stored row's bytes (or creates the row), and loads them into the live table.
     * A body that is not a manuf file is refused and the stored copy is kept.
     *
     * @throws IOException when the download fails or is not a manuf file
     */
    public MacVendorStatus syncMacVendors() throws IOException {
        byte[] data;
        try {
            data = runAsSystem(this::downloadAndStoreMacVendors);
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
        NSNetUtil.MAC_VENDORS.load(data);
        macVendorsLoaded = true;
        pcs.firePropertyChange(MAC_VENDORS_EVENT, null, NSNetUtil.MAC_VENDORS.size());
        return macVendorStatus();
    }

    private static QueryMatchString macVendorQuery() {
        return new QueryMatchString("full_name", MAC_VENDOR_CONTENT_NAME, Const.RelationalOperator.EQUAL);
    }

    /** The stored row with its body, or null. System context only. */
    private DataContent macVendorRow() {
        List<DataContent> rows = rawStore.search(DataContent.NVC_DATA_CONTENT, null, macVendorQuery());
        return rows != null && !rows.isEmpty() ? rows.get(0) : null;
    }

    /** The stored manuf bytes, or the freshly downloaded and stored ones. System context only. */
    private byte[] macVendorData() {
        DataContent row = macVendorRow();
        byte[] data = row != null ? row.getData() : null;
        return data != null && data.length > 0 ? data : downloadAndStoreMacVendors();
    }

    /** Downloads, checks, and stores the list as the one row (created or replaced). System context only. */
    private byte[] downloadAndStoreMacVendors() {
        byte[] data;
        try {
            data = macVendorSource.get();
            // an error page or a captive portal answers 200 with something that is not a manuf file
            if (data == null || new OUIDB().load(data).size() == 0) {
                throw new IOException(NSAppUtil.text(NSAppUtil.SessionText.VENDOR_LIST_EMPTY, OUIDB.MAIN_URL));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        DataContent row = macVendorRow();
        if (row == null) {
            row = new DataContent();
            row.setName(MAC_VENDOR_CONTENT_NAME);
            row.setFullName(MAC_VENDOR_CONTENT_NAME);
        }
        row.setSourceID(OUIDB.MAIN_URL);
        row.setData(data);
        if (SUS.isEmpty(row.getGUID())) {
            rawStore.insert(row);
        } else {
            long now = System.currentTimeMillis();
            row.setLastTimeUpdated(now);
            row.getProperties().add(new NVLong(MAC_VENDOR_SYNCED_TS, now));
            rawStore.update(row);
        }
        return data;
    }

    /** A {@link Proxy} over the store's interfaces that wraps each call in a {@link SubjectSwap} of the current subject. */
    private APIDataStore<?, ?> subjectView(APIDataStore<?, ?> store) {
        Set<Class<?>> interfaces = new LinkedHashSet<>();
        for (Class<?> c = store.getClass(); c != null; c = c.getSuperclass()) {
            Collections.addAll(interfaces, c.getInterfaces());
        }
        interfaces.add(APIDataStore.class);
        return (APIDataStore<?, ?>) Proxy.newProxyInstance(store.getClass().getClassLoader(),
                interfaces.toArray(new Class<?>[0]),
                (proxy, method, args) -> {
                    try (SubjectSwap swap = new SubjectSwap(subject)) {
                        return method.invoke(store, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }

    /**
     * The scanning socket, shared by every scan and opened on first use — a subject who never
     * opens the scan screen never pays for a selector or its reader threads.
     * <p>
     * Callers run off the EDT, so a failure to open surfaces as an {@link IllegalStateException}
     * that {@code BackgroundTask} turns into a dialog, rather than leaving a null field for a
     * later NPE somewhere unrelated.
     *
     * @see #closeNio()
     */
    public synchronized NIOSocket getNio() {
        if (nio == null) {
            try {
                nio = new NIOSocket(TaskUtil.defaultTaskProcessor(), TaskUtil.defaultTaskScheduler());
            } catch (Exception e) {
                throw new IllegalStateException(NSAppUtil.text(NSAppUtil.SessionText.NO_SCAN_SOCKET, e.getMessage()), e);
            }
        }
        return nio;
    }

    /**
     * Closes the scanning socket if it was ever opened; a later {@link #getNio()} reopens it.
     * Called from the frame's window-closing handler beside the datastore close — not on logout,
     * since the store stays open across sign-outs too.
     */
    public synchronized void closeNio() {
        SharedIOUtil.close(nio);
        nio = null;
    }

    /**
     * Keys for the AI-assistant metadata kept on an API key's property bag.
     * <p>
     * <b>Only some of these are live.</b> {@code PROVIDER} and {@code BASE_URL} seed a new
     * {@code AIProviderConfig} when a key is first linked, and {@code ASSISTANT_ENABLED} records
     * whether the subject has linked the key at all.
     * <p>
     * {@code AUTH_SCHEME} and {@code HEADER_NAME} are <b>vestigial</b>: they are still written by
     * the Add/Edit key forms and round-tripped unchanged, but nothing reads them when building a
     * request — the provider resolves everything from its {@code AIProviderConfig} now. Setting
     * them has no effect on what goes over the wire.
     */
    public enum APIKeyInfo implements GetName {
        PROVIDER("provider"),
        BASE_URL("base-url"),
        AUTH_SCHEME("auth-type"),
        HEADER_NAME("header-name"),
        ASSISTANT_ENABLED("assistant-enabled"),
        /**
         * The vendor's domain and app of an <b>external</b> key, kept as metadata (2026-10-05): the
         * key's own {@code app_id} field is an app-model scope that the Shiro manager resolves to
         * an app record of this store, which a third party's app never is.
         */
        VENDOR_DOMAIN("vendor-domain"),
        VENDOR_APP("vendor-app");

        private final String name;

        APIKeyInfo(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }
    }

    public String getSubjectGUID() {
        return subjectIdentifier != null ? subjectIdentifier.getSubjectGUID() : null;
    }

    /**
     * Creates a session over the given security manager; starts signed out.
     */
    public Session(ShiroDSDomainSecurityManager domainSecurityManager) {
        this.domainSecurityManager = domainSecurityManager;
        rawStore = domainSecurityManager.getDataStore();
        ds = subjectView(rawStore);
    }


    /**
     * @return {@code true} if a subject is currently signed in.
     */
    public boolean isAuthenticated() {
        return authenticated;
    }

    /** When the subject signed in, in epoch milliseconds; 0 when nobody is. For the Statistics window. */
    public long signedInAt() {
        return signedInAt;
    }

    private volatile long signedInAt;


    /**
     * @return the signed-in principalID (login identifier), or {@code null} when signed out.
     */
    public String getPrincipalID() {
        return principalID;
    }


    /**
     * Logs in with a username/password as a Shiro subject scoped to the no-sneak app
     * ({@code xlogistx.com-nosneak}). The subject is logged in <b>unbound</b> — the same thing the
     * manager's {@code loginUnboundSubjectJWT} does for a token, built here for a password because
     * the manager has no password variant: a {@link Subject} from the manager's security manager,
     * logged in with a {@link DomainUsernamePasswordToken}, never put on the calling thread. It is
     * bound per call by {@link #getDataStore()} / {@link #asSubject}.
     *
     * @throws AccessSecurityException {@code "Invalid Credentials"} on any authentication failure
     */
    public void loginUsernamePassword(String subject, char[] password) throws AccessSecurityException {
        if (SUS.isEmpty(subject) || password == null) throw new AccessSecurityException(NSAppUtil.SessionText.INVALID_CREDENTIALS.getDisplayName());

        Subject shiro = new Subject.Builder(domainSecurityManager.getSecurityManager()).buildSubject();
        SubjectIdentifier si;
        try {
            shiro.login(new DomainUsernamePasswordToken(subject.trim(), password, false, null,
                    NO_SNEAK_DOMAIN_ID, NO_SNEAK_APP_ID));
            si = domainSecurityManager.lookupSubjectByGUID(DSAuthorizingRealm.subjectGUIDOf(shiro.getPrincipals()));
        } catch (RuntimeException e) {
            // AuthenticationException (unknown or inactive principal, bad password) or an invalid
            // principal id from the manager: one answer for all
            throw new AccessSecurityException(NSAppUtil.SessionText.INVALID_CREDENTIALS.getDisplayName(), e);
        }
        if (si == null) {
            shiro.logout();
            throw new AccessSecurityException(NSAppUtil.SessionText.INVALID_CREDENTIALS.getDisplayName());
        }

        Subject previous = this.subject;
        this.subject = shiro;
        this.subjectIdentifier = si;
        Object principal = shiro.getPrincipal();
        this.principalID = principal != null ? principal.toString() : subject.trim();
        if (previous != null) endSubject(previous);
        // 2026-11-02: the bundled probes become the subject's own at their first login, before
        // any listener loads the probe list. A failure is reported and does not stop the login;
        // the marker stays unset, so the next login tries again.
        try {
            seedBundledProbes(false);
        } catch (RuntimeException e) {
            System.err.println("no-sneak: the bundled probes could not be copied for " + this.principalID + ": " + e.getMessage());
        }
        boolean old = this.authenticated;
        this.authenticated = true;
        this.signedInAt = System.currentTimeMillis();
        pcs.firePropertyChange("authenticated", old, true);
    }

    private static void endSubject(Subject s) {
        try {
            s.logout();
        } catch (RuntimeException ignore) {
            // the session may already be gone; the subject is dropped either way
        }
    }

    /**
     * The one signed-in guard every mutation runs. {@code subjectIdentifier} and {@code principalID}
     * are set together by a login and cleared together by {@link #logout()}, so checking both is
     * belt and braces, not a second state.
     *
     * @throws AccessSecurityException {@code "Not signed in"} when no subject is signed in
     */
    private void requireSignedIn() throws AccessSecurityException {
        if (subjectIdentifier == null || principalID == null) throw new AccessSecurityException(NSAppUtil.SessionText.NOT_SIGNED_IN.getDisplayName());
    }

    /**
     * Mock passkey login; not implemented yet. @return {@code false}.
     */
    public void loginPasskey() {

    }


    /**
     * Creates a new username/password account (does not log in) and grants it the no-sneak app's
     * {@code app_user} role: since the app login gate (upstream, 2026-10-20) a login scoped to
     * {@link #NO_SNEAK_APP_ID} needs {@code app:login}, which that role carries
     * ({@link NoSneakStore#grantAppUser}). Throws {@link AccessSecurityException} with the reason on failure.
     */
    public void registerUsernamePassword(String subject, char[] password) throws AccessSecurityException {
        // TBD change the signature to void explicitly declare thrown exception
        if (!FilterType.PASSWORD.isValid(new String(password))) throw new AccessSecurityException(PASSWORD_RULES_MESSAGE);
        try {
            SubjectIdentifier created = domainSecurityManager.createSubjectID(subject, HashUtil.toBCryptPassword(new String(password)));
            NoSneakStore.grantAppUser(domainSecurityManager, created);
        } catch (AccessSecurityException e) {
            // only a duplicate principal reads as "taken"; a store failure keeps its own reason
            String reason = e.getMessage() == null ? "" : e.getMessage();
            if (reason.contains("already exists")) throw new AccessSecurityException(NSAppUtil.SessionText.USERNAME_TAKEN.getDisplayName(), e);
            throw new AccessSecurityException(NSAppUtil.text(NSAppUtil.SessionText.REGISTRATION_FAILED, rootMessage(e)), e);
        } catch (RuntimeException e) {
            throw new AccessSecurityException(NSAppUtil.text(NSAppUtil.SessionText.REGISTRATION_FAILED, rootMessage(e)), e);
        }
    }

    /** The innermost message of a cause chain: what a dialog should show for a store failure. */
    private static String rootMessage(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        return root.getMessage() != null ? root.getMessage() : root.toString();
    }

    /**
     * Generates a fresh AES-256 key as a URL-Base64 string (not stored). @return the key, or {@code null} when signed out or generation fails.
     */
    public SubjectAPIKey generateAPIKey() throws AccessSecurityException {
        // TBD return api key, or null if it cannot
        // principalID should be changed to support security model of logged-in user
        // refer to MN
        requireSignedIn();
        SecretKey secretKey;

        try {
            secretKey = CryptoUtil.generateSecretKey(CryptoConst.CryptoAlgo.AES, 256);
        } catch (NoSuchAlgorithmException e) {
            throw new AccessSecurityException(NSAppUtil.SessionText.KEY_NOT_GENERATED.getDisplayName(), e);
        }

        SubjectAPIKey sak = new SubjectAPIKey();
        sak.setAPIKeyAsBytes(secretKey.getEncoded());
        return sak;
    }

    /**
     * Stores a new API key (plain) with an optional label/description.
     *
     * @return the created credential
     */
    public SubjectAPIKey storeAPIKey(String label, String description, String domainID, String appID, String rawKey,
                                     String provider, String baseURI, String authScheme, String headerName, Boolean external) throws AccessSecurityException {


        requireSignedIn();
        if (rawKey == null || rawKey.isBlank()) throw new AccessSecurityException(NSAppUtil.SessionText.KEY_EMPTY.getDisplayName());

        SubjectAPIKey key = new SubjectAPIKey();
        NVGenericMap props = key.getProperties();

        if (external) {
            // external is stamped unconditionally: a vendor key stored without a domain/app-id
            // pair must still read as external, or rotate could overwrite its real secret
            props.build(new NVBoolean("external", true));
            // the vendor's domain/app is metadata, never the key's app-model scope (see APIKeyInfo)
            putVendor(props, domainID, appID);
        } else {
            AppIDDefault noSneakAppID = new AppIDDefault();
            noSneakAppID.setDomainAppID(NO_SNEAK_DOMAIN_ID, NO_SNEAK_APP_ID);
            props.build(new NVBoolean("external", false));
            key.setAppID(noSneakAppID);
        }

        key.setAPIKey(rawKey);
        key.setCredentialStatus(SecConst.SecStatus.ACTIVE);

        putIfPresent(props, APIKeyInfo.PROVIDER, provider);
        putIfPresent(props, APIKeyInfo.BASE_URL, baseURI);
        putIfPresent(props, APIKeyInfo.AUTH_SCHEME, authScheme);
        putIfPresent(props, APIKeyInfo.HEADER_NAME, headerName);

        if (label != null && !label.isBlank()) key.setName(label.trim());
        if (description != null && !description.isBlank()) key.setDescription(description.trim());
        domainSecurityManager.createCredential(subjectIdentifier, key);
        pcs.firePropertyChange("credentials", null, key);
        return key;
    }

    private static void putIfPresent(NVGenericMap props, GetName name, String value) {
        if (value != null && !value.isBlank()) props.build(name, value.trim());
    }

    /** Writes the trimmed value, or removes the entry when the value is null or blank. */
    private static void putOrRemove(NVGenericMap props, GetName name, String value) {
        if (value == null || value.isBlank()) props.remove(name);
        else props.build(name, value.trim());
    }

    /**
     * Stores a vendor's domain and app on an external key's property bag when both are given,
     * normalized and validated through the same filters an {@link AppIDDefault} applies (lower
     * case, {@code FilterType.DOMAIN}, the app-id name filter); one part alone is ignored.
     *
     * @throws AccessSecurityException {@code "Invalid domain or app ID"} when a part fails its filter
     */
    private static void putVendor(NVGenericMap props, String domainID, String appID) throws AccessSecurityException {
        if (appID == null || appID.isBlank() || domainID == null || domainID.isBlank()) return;
        AppIDDefault vendor;
        try {
            vendor = new AppIDDefault(domainID.trim(), appID.trim());
        } catch (IllegalArgumentException e) {
            throw new AccessSecurityException(NSAppUtil.SessionText.KEY_BAD_SCOPE.getDisplayName(), e);
        }
        props.build(APIKeyInfo.VENDOR_DOMAIN, vendor.getDomainID());
        props.build(APIKeyInfo.VENDOR_APP, vendor.getAppID());
    }

    /** @return the vendor domain recorded on an external key, or null. */
    public String vendorDomainOf(APIKey<String> key) {
        NVGenericMap p = key == null ? null : key.getProperties();
        Object v = p == null ? null : p.getValue(APIKeyInfo.VENDOR_DOMAIN);
        return v == null ? null : v.toString();
    }

    /** @return the vendor app id recorded on an external key, or null. */
    public String vendorAppOf(APIKey<String> key) {
        NVGenericMap p = key == null ? null : key.getProperties();
        Object v = p == null ? null : p.getValue(APIKeyInfo.VENDOR_APP);
        return v == null ? null : v.toString();
    }

    private static NVGenericMap propertiesOf(APIKey<String> key) throws AccessSecurityException {
        NVGenericMap props = key.getProperties();
        if (props == null) {
            if (!(key instanceof PropertyImpl dao)) throw new AccessSecurityException(NSAppUtil.SessionText.KEY_NO_PROPERTIES.getDisplayName());
            props = new NVGenericMap();
            dao.setValue(PropertyImpl.Param.PROPERTIES, props);
        }
        return props;
    }

    /**
     * Permanently deletes an API key. @return {@code null} on success, else an error message.
     */
    public void deleteAPIKey(APIKey<String> key) throws AccessSecurityException {

        // signature to void, throw security exception
        requireSignedIn();
        if (key == null) throw new AccessSecurityException(NSAppUtil.SessionText.KEY_NONE.getDisplayName());

        domainSecurityManager.deleteCredential(key);
        pcs.firePropertyChange("credentials", null, key);
    }


    public void rotateAPIKey(APIKey<String> key) throws AccessSecurityException {

        requireSignedIn();
        if (key == null) throw new AccessSecurityException(NSAppUtil.SessionText.KEY_NONE.getDisplayName());

        if (isExternalKey(key)) throw new AccessSecurityException(NSAppUtil.SessionText.KEY_EXTERNAL.getDisplayName());

        SubjectAPIKey fresh = generateAPIKey();

        key.setAPIKey(fresh.getAPIKey());

        domainSecurityManager.updateCredential(subjectIdentifier, key);
        pcs.firePropertyChange("credentials", null, key);
    }

    public boolean isExternalKey(APIKey<String> key) {
        if (key == null) return false;
        NVGenericMap p = key.getProperties();
        return p != null && Boolean.TRUE.equals(p.getValue("external"));
    }


    /**
     * @return the stored AI provider type (e.g. "anthropic"), or null.
     */
    public String providerOf(APIKey<String> key) {
        NVGenericMap p = key == null ? null : key.getProperties();
        Object v = p == null ? null : p.getValue(APIKeyInfo.PROVIDER);
        return v == null ? null : v.toString();
    }

    public boolean isAssistantEnabled(APIKey<String> key) {
        NVGenericMap p = key == null ? null : key.getProperties();
        Object v = p == null ? null : p.getValue(APIKeyInfo.ASSISTANT_ENABLED);
        return v != null && Boolean.parseBoolean(v.toString());
    }

    public void setAssistantEnabled(APIKey<String> key, boolean enabled) throws AccessSecurityException {
        requireSignedIn();
        if (key == null) throw new AccessSecurityException(NSAppUtil.SessionText.KEY_NONE.getDisplayName());

        propertiesOf(key).build(APIKeyInfo.ASSISTANT_ENABLED, Boolean.toString(enabled));
        domainSecurityManager.updateCredential(subjectIdentifier, key);
    }

    /**
     * @return the stored AI endpoint base URL, or null.
     */
    public String baseUrlOf(APIKey<String> key) {
        NVGenericMap p = key == null ? null : key.getProperties();
        Object v = p == null ? null : p.getValue(APIKeyInfo.BASE_URL);
        return v == null ? null : v.toString();
    }

    /**
     * @return the stored auth scheme name (e.g. "Bearer"), or null.
     */
    public String authTypeOf(APIKey<String> key) {
        NVGenericMap p = key == null ? null : key.getProperties();
        Object v = p == null ? null : p.getValue(APIKeyInfo.AUTH_SCHEME);
        return v == null ? null : v.toString();
    }

    public String headerNameOf(APIKey<String> key) {
        NVGenericMap p = key == null ? null : key.getProperties();
        Object v = p == null ? null : p.getValue(APIKeyInfo.HEADER_NAME);
        return v == null ? null : v.toString();
    }

    /**
     * Mock passkey registration; not implemented yet. @return {@code false}.
     */
    public void registerPasskey() {
        //loginPasskey();

    }

    /**
     * Signs the subject out and fires the {@code "authenticated"} change event. @return {@code true}.
     */
    public void logout() {
        boolean old = this.authenticated;
        Subject s = this.subject;
        this.subject = null;
        this.authenticated = false;
        this.signedInAt = 0;
        this.principalID = null;
        this.subjectIdentifier = null;
        if (s != null) endSubject(s); // the kept subject can do nothing from here on
        pcs.firePropertyChange("authenticated", old, false);
    }

    /**
     * @return the signed-in subject's identifiers, or an empty list when signed out.
     */
    public List<PrincipalIdentifier> getAllPrincipalIDForLoggedInUser() {
        if (subjectIdentifier == null) return List.of();
        return Arrays.asList(domainSecurityManager.lookupAllPrincipalIdentifiers(subjectIdentifier.getGUID()));
    }

    /**
     * @return the signed-in subject's credentials, or an empty list when signed out.
     */
    public List<CredentialInfo> getAllCredentialForLoggedInUser() {
        if (principalID == null) return List.of();
        return Arrays.asList(domainSecurityManager.lookupAllPrincipalCredentials(principalID));
    }

    /**
     * @return the signed-in subject's credentials of the given type, or an empty list when signed out or {@code type} is null.
     */
    public List<CredentialInfo> getAllCredentialForUserByType(CredentialInfo.Type type) {
        if (subjectIdentifier == null) return List.of();
        if (type == null) return List.of();

        return Arrays.asList(domainSecurityManager.lookupCredentialsBySubjectGUID(subjectIdentifier.getSubjectGUID(), type));
    }

    /**
     * Adds a new identifier to the signed-in subject. The manager validates the value: a blank
     * one is refused as {@code "Invalid principal ID: …"}, one already in use (by any subject,
     * this one included) as {@code "Principal ID already exists: …"}; the session adds nothing
     * to those rules.
     *
     * @throws AccessSecurityException {@code "Not signed in"}, or the manager's reason
     */
    public void addIdentifier(String principalID) throws AccessSecurityException {
        requireSignedIn();
        domainSecurityManager.addPrincipalID(subjectIdentifier, principalID);
    }


    /**
     * Removes an identifier, never the only one; if it was the identifier you logged in as, the
     * active principalID is repointed to a survivor.
     *
     * @throws AccessSecurityException {@code "Identifier cannot be empty"}, {@code "Not signed in"},
     *                                 {@code "Cannot remove the only identifier"}, or
     *                                 {@code "Could not remove identifier"} when the manager refuses
     *                                 (unknown principal, or the last one under its row lock)
     */
    public void removeIdentifier(PrincipalIdentifier principal) throws AccessSecurityException {

        if (principal == null) throw new AccessSecurityException(NSAppUtil.SessionText.IDENTIFIER_EMPTY.getDisplayName());
        requireSignedIn();
        // the manager refuses the last principal as well, in a transaction; this is the readable answer
        if (getAllPrincipalIDForLoggedInUser().size() <= 1) {
            throw new AccessSecurityException(NSAppUtil.SessionText.IDENTIFIER_ONLY.getDisplayName());
        }

        if (!domainSecurityManager.deletePrincipalID(principal)) {
            throw new AccessSecurityException(NSAppUtil.SessionText.IDENTIFIER_NOT_REMOVED.getDisplayName());
        }

        if (principal.getPrincipalID().equals(principalID)) {
            List<PrincipalIdentifier> remaining = getAllPrincipalIDForLoggedInUser();
            if (!remaining.isEmpty()) {
                principalID = remaining.getFirst().getPrincipalID();
            }
        }
    }


    /**
     * Verifies the current password and replaces it in place. @return {@code null} on success, else an error message.
     */
    public void changePassword(char[] current, char[] next) throws AccessSecurityException {
        requireSignedIn();

        // 1. verify the current password (no login: works while a password reset is pending too)
        if (!domainSecurityManager.verifyPassword(principalID, new String(current))) {
            throw new AccessSecurityException(NSAppUtil.SessionText.PASSWORD_WRONG.getDisplayName());
        }

        // 2. validate the new password against the policy
        if (!FilterType.PASSWORD.isValid(new String(next))) {
            throw new AccessSecurityException(NSAppUtil.SessionText.PASSWORD_RULES.getDisplayName());
        }

        // 3. replace the PASSWORD credential. Hash first, then update the existing entity
        // in place (single update, keyed by GUID) so the subject is never left password-less.
        CIPassword fresh = HashUtil.toBCryptPassword(new String(next));
        CredentialInfo existing = domainSecurityManager.lookupCredential(principalID, CredentialInfo.Type.PASSWORD);
        if (existing instanceof CIPassword existingPw) {

            existingPw.setCanonicalID(fresh.getCanonicalID());
            existingPw.setAlgorithm(fresh.getAlgorithm());
            existingPw.setRounds(fresh.getRounds());
            existingPw.setSalt(fresh.getSalt());
            existingPw.setHash(fresh.getHash());
            // the store's MetaUtil only stamps creation, never updates — stamp here so
            // "last changed" on the credentials list reflects this change
            existingPw.setLastTimeUpdated(System.currentTimeMillis());
            domainSecurityManager.updateCredential(subjectIdentifier, existingPw);
        } else {
            // No existing password credential (shouldn't happen for a normal account) — create one.
            domainSecurityManager.createCredential(principalID, fresh);
        }
    }

    /**
     * Updates an API key's label, description, and AI-assistant metadata (provider, base URL,
     * auth scheme, header name). Blanks clear the text fields and <b>remove</b> the metadata
     * entries: a blank provider used to be stored as {@code ""}, which the assistant's
     * {@code resolveType} could not map any more than an absent one, so the entry goes instead
     * and the key reads as unlinked rather than carrying an empty string.
     */
    public void changeAPIDetails(APIKey<String> apiKey, String label, String description,
                                 String domainID, String appID,
                                 String provider, String baseURI, String authScheme, String headerName) throws AccessSecurityException {

        requireSignedIn();
        if (apiKey == null) throw new AccessSecurityException(NSAppUtil.SessionText.KEY_INVALID.getDisplayName());

        if (label != null) apiKey.setName(label.trim());
        if (description != null) apiKey.setDescription(description.trim());

        NVGenericMap props = propertiesOf(apiKey);
        // only an external key carries a vendor domain/app; a key no-sneak issued keeps its
        // xlogistx.com-nosneak scope, which is not editable
        if (isExternalKey(apiKey)) putVendor(props, domainID, appID);
        putOrRemove(props, APIKeyInfo.PROVIDER, provider);
        putOrRemove(props, APIKeyInfo.BASE_URL, baseURI);
        putOrRemove(props, APIKeyInfo.AUTH_SCHEME, authScheme);
        putOrRemove(props, APIKeyInfo.HEADER_NAME, headerName);

        domainSecurityManager.updateCredential(subjectIdentifier, apiKey);
        pcs.firePropertyChange("credentials", null, apiKey);
    }

    /**
     * Saves the given profile fields into the subject's property bag. @return {@code null} on success, else an error message.
     */
    public void saveProfile(Map<String, String> fields) throws AccessSecurityException {
        requireSignedIn();
        NVGenericMap props = subjectIdentifier.getProperties();
        if (props == null) {
            props = new NVGenericMap();
            subjectIdentifier.setValue(PropertyImpl.Param.PROPERTIES, props);
        }
        NVGenericMap finalProps = props;
        fields.forEach((k, v) -> finalProps.build(k, v == null ? "" : v));
        domainSecurityManager.updateSubjectID(subjectIdentifier);
    }


    /**
     * @return the given profile keys mapped to their stored values (empty string when unset or signed out).
     */
    public Map<String, String> loadProfile(String... keys) {
        Map<String, String> out = new LinkedHashMap<>();
        NVGenericMap props = subjectIdentifier == null ? null : subjectIdentifier.getProperties();
        for (String key : keys) {
            Object v = (props == null) ? null : props.getValue(key);
            out.put(key, v == null ? "" : v.toString());
        }
        return out;
    }


    public List<NVGenericMap> getAllAddresses() {
        if (subjectIdentifier == null) return new ArrayList<>();
        NVGenericMap props = subjectIdentifier.getProperties();
        if (props == null) return new ArrayList<>();

        NVGenericMapList list = props.lookup(ADDRESSES);
        if (list == null) return new ArrayList<>();

        return new ArrayList<>(list.getValue());
    }


    public void changeAddressDetails(NVGenericMap address) throws AccessSecurityException {
        requireSignedIn();
        if (address == null) throw new AccessSecurityException(NSAppUtil.SessionText.ADDRESS_INVALID.getDisplayName());

        NVGenericMap props = subjectIdentifier.getProperties();
        NVGenericMapList list = props == null ? null : props.lookup(ADDRESSES);
        boolean stored = list != null && list.getValue().stream().anyMatch(a -> a == address);
        if (!stored) throw new AccessSecurityException(NSAppUtil.SessionText.ADDRESS_NOT_FOUND.getDisplayName());

        domainSecurityManager.updateSubjectID(subjectIdentifier);
    }

    public void addAddress(NVGenericMap address) throws AccessSecurityException {
        requireSignedIn();
        if (address == null) throw new AccessSecurityException(NSAppUtil.SessionText.ADDRESS_INVALID.getDisplayName());

        NVGenericMap props = subjectIdentifier.getProperties();
        if (props == null) {
            props = new NVGenericMap();
            subjectIdentifier.setValue(PropertyImpl.Param.PROPERTIES, props);
        }
        NVGenericMapList list = props.lookup(ADDRESSES);
        if (list == null) {
            list = new NVGenericMapList(ADDRESSES);
            props.add(list);
        }
        list.add(address);
        domainSecurityManager.updateSubjectID(subjectIdentifier);
    }

    public void deleteAddress(NVGenericMap address) throws AccessSecurityException {
        requireSignedIn();
        if (address == null) throw new AccessSecurityException(NSAppUtil.SessionText.ADDRESS_INVALID.getDisplayName());

        NVGenericMap props = subjectIdentifier.getProperties();
        NVGenericMapList list = props == null ? null : props.lookup(ADDRESSES);
        if (list == null) throw new AccessSecurityException(NSAppUtil.SessionText.ADDRESS_NONE.getDisplayName());

        list.getValue().remove(address);
        domainSecurityManager.updateSubjectID(subjectIdentifier);
    }

    /**
     * Fires the {@code "authenticated"} event again, as {@code true}, while a subject is signed in
     * (2026-11-02, the theme switch): the pages are rebuilt on a signed-in session, and every panel
     * loads the subject's rows on that event, so a rebuilt one would otherwise stay empty (the
     * maintainer: "when I change the theme the probe library and history disappear"). Nothing
     * fires when signed out.
     */
    public void replayAuthenticated() {
        if (authenticated) pcs.firePropertyChange("authenticated", false, true);
    }

    /**
     * Drops every listener registered on this session (auth, credentials, MAC vendors): the
     * panels of a shell about to be replaced stop hearing it, so a rebuild does not leave them
     * reacting from the dead shell. The caller registers its own again afterwards.
     */
    public void removeListeners() {
        for (PropertyChangeListener l : pcs.getPropertyChangeListeners()) pcs.removePropertyChangeListener(l);
    }

    /**
     * Registers a listener for the {@code "authenticated"} login/logout change event.
     */
    public void onAuthChange(PropertyChangeListener l) {
        pcs.addPropertyChangeListener("authenticated", l);
    }

    /**
     * Registers a listener for the {@code "credentials"} change event, fired after an API key is
     * stored, edited, rotated, or deleted — including through the AI assistant's credential
     * source. Mutators run off the EDT, so listeners touching Swing must hop to it themselves.
     */
    public void onCredentialsChange(PropertyChangeListener l) {
        pcs.addPropertyChangeListener("credentials", l);
    }

    /**
     * Registers a listener for the {@link #MAC_VENDORS_EVENT} event, fired (off the EDT, with the
     * table's size as the new value) after {@link #loadMacVendors()} filled the vendor table and
     * after every {@link #syncMacVendors()}; the shell's status bar shows the list's state from it.
     */
    public void onMacVendorsChange(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(MAC_VENDORS_EVENT, l);
    }

    /**
     * Upsert by GUID: an existing row is updated (and stamped as modified, since the store only
     * ever sets a timestamp when it is still 0), a new one gets the owner and is inserted with the
     * store assigning its GUID.
     *
     * @throws IllegalStateException if asked to update a row with no content — that means it came
     *                               from {@link #getAllScanResults()}, and saving it would write
     *                               the missing body over the stored one.
     */
    public ReportContent saveScanResult(ReportContent reportContent) {
        if (SUS.isNotEmpty(reportContent.getGUID())) {
            if (SUS.isEmpty(reportContent.getContent())) {
                throw new IllegalStateException("Refusing to save a scan result with no content — "
                        + "re-read it with getScanResult(guid) before saving a row that came from getAllScanResults()");
            }
            reportContent.setLastTimeUpdated(System.currentTimeMillis());
            return ds.update(reportContent);
        }
        reportContent.setSubjectGUID(getSubjectGUID());
        return ds.insert(reportContent);
    }

    public void deleteScanResult(ReportContent reportContent) {
        ds.delete(reportContent, true);
    }

    /** The history page's Delete over a multi-selection (2026-10-25): one delete per row, in order. */
    public void deleteScanResults(Collection<ReportContent> reportContents) {
        for (ReportContent rc : reportContents) deleteScanResult(rc);
    }

    /**
     * Deletes every scan in the signed-in subject's history (the history page's <i>Delete all</i>,
     * 2026-10-25): the projected rows of {@link #getAllScanResults()} carry the GUIDs, one delete
     * each through the subject view, so only this subject's scans go.
     *
     * @return how many were deleted; 0 when signed out
     */
    public int deleteAllScanResults() {
        List<ReportContent> all = getAllScanResults();
        for (ReportContent rc : all) ds.delete(rc, true);
        return all.size();
    }

    public ReportContent getScanResult(String guid) {
        List<ReportContent> found = ds.userSearchByID(getSubjectGUID(), ReportContent.NVC_REPORT_CONTENT, guid);
        return found.isEmpty() ? null : found.getFirst();
    }

    /**
     * <b>A projected read — it omits {@code content}.</b> A single /24 report is ~53 KB of JSON and
     * the list only renders a name, the command and a timestamp, so pulling bodies would mean
     * loading every scan in the account to draw a list.
     * <p>
     * Rows from here are therefore <b>not saveable</b>: {@link #saveScanResult} throws rather than
     * letting {@code ds.update} write the missing content over the stored row. Anything that needs
     * the body — viewing, sending to a chat — must re-read through {@link #getScanResult(String)}
     * and handle a null (deleted meanwhile, or signed out).
     */
    public List<ReportContent> getAllScanResults() {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o)) return List.of();
        return ds.userSearch(o, ReportContent.NVC_REPORT_CONTENT,
                List.of("subject_guid", "name", "description", "creation_ts", "last_update_ts", "properties"));
    }


    public ProbeType saveProbe(ProbeType probeType) {
        if (SUS.isNotEmpty(probeType.getGUID())) {
            probeType.setLastTimeUpdated(System.currentTimeMillis());
            return ds.update(probeType);
        }
        probeType.setSubjectGUID(getSubjectGUID());
        return ds.insert(probeType);
    }

    public void deleteProbe(ProbeType probeType) {
        ds.delete(probeType, true);
    }

    /** Deletes each of the given probes (the library's multi-select Delete), through the subject view. */
    public void deleteProbes(Collection<ProbeType> probeTypes) {
        for (ProbeType p : probeTypes) deleteProbe(p);
    }

    public ProbeType getProbe(String guid) {
        List<ProbeType> found = ds.userSearchByID(getSubjectGUID(), ProbeType.NVC_PROBE_TYPE, guid);
        return found.isEmpty() ? null : found.getFirst();
    }

    public List<ProbeType> getAllProbes() {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o)) return List.of();
        return ds.userSearch(o, ProbeType.NVC_PROBE_TYPE, null);
    }

    /** The property on the subject identifier's bag that records the one-time copy of the bundled probes: the day it ran. */
    public static final String PROBES_SEEDED = "probes-seeded";

    /**
     * One probe source (2026-11-02, {@code PLAN-single-probe-source.md}): copies every bundled
     * probe definition the subject does not have, by name, into their own {@link ProbeType}
     * rows — the definition's name and description, the bundled file's JSON as the content,
     * {@link ProbeSelection#ORIGIN} = {@code bundled} on the row — and returns how many were
     * inserted. Runs once per subject, at their first login: afterwards the marker
     * {@link #PROBES_SEEDED} is set and the call returns 0 without looking, so a probe the
     * subject deleted stays deleted. {@code force} ignores the marker (the library's <i>Restore
     * bundled probes</i>): still only the missing names are added, a row the subject has is
     * never overwritten. The marker is written last, so a copy interrupted half-way completes
     * at the next login.
     *
     * @throws AccessSecurityException {@code "Not signed in"}
     */
    public int seedBundledProbes(boolean force) throws AccessSecurityException {
        requireSignedIn();
        boolean seeded = probesSeeded();
        if (seeded && !force) return 0;
        Set<String> have = new HashSet<>();
        for (ProbeType p : getAllProbes()) {
            if (p.getName() != null) have.add(p.getName());
        }
        int inserted = 0;
        for (ProbeDefinition d : ProbeDefinitionLoader.loadBundled()) {
            if (have.contains(d.getName())) continue;
            ProbeType copy = new ProbeType();
            copy.setName(d.getName());
            if (d.getDescription() != null) copy.setDescription(d.getDescription());
            copy.setDefinition(ProbeDefinitionLoader.bundledSource(d.getName()));
            ProbeSelection.markBundledCopy(copy);
            saveProbe(copy);
            inserted++;
        }
        if (!seeded) saveProfile(Map.of(PROBES_SEEDED, java.time.LocalDate.now().toString()));
        return inserted;
    }

    /** Whether the signed-in subject's bundled probes were copied in already; false when signed out. */
    public boolean probesSeeded() {
        return SUS.isNotEmpty(loadProfile(PROBES_SEEDED).get(PROBES_SEEDED));
    }

    // Probe groups (2026-11-01): named sets of probe names, subject-scoped like the probes.
    // Same shape as the probe methods above; the group never reaches the engine.

    public ProbeGroup saveProbeGroup(ProbeGroup group) {
        if (SUS.isNotEmpty(group.getGUID())) {
            group.setLastTimeUpdated(System.currentTimeMillis());
            return ds.update(group);
        }
        group.setSubjectGUID(getSubjectGUID());
        return ds.insert(group);
    }

    public void deleteProbeGroup(ProbeGroup group) {
        ds.delete(group, true);
    }

    public ProbeGroup getProbeGroup(String guid) {
        List<ProbeGroup> found = ds.userSearchByID(getSubjectGUID(), ProbeGroup.NVC_PROBE_GROUP, guid);
        return found.isEmpty() ? null : found.getFirst();
    }

    /** The signed-in subject's groups; empty when signed out. */
    public List<ProbeGroup> getAllProbeGroups() {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o)) return List.of();
        return ds.userSearch(o, ProbeGroup.NVC_PROBE_GROUP, null);
    }

    // SSH scripts (2026-12-02, step 2 of the SSH control plan): subject-owned DataContent rows
    // whose canonical_id is ScriptModel.CANONICAL_ID. No new entity; same shape as the probes.

    /**
     * Inserts or updates a script. The row must be one {@code ScriptModel.fill} laid out: a
     * {@code DataContent} that is not marked as a script is refused, so this can never write
     * over another kind of content.
     */
    public DataContent saveScript(DataContent script) throws AccessSecurityException {
        requireSignedIn();
        if (!ScriptModel.CANONICAL_ID.equals(script.getCanonicalID()))
            throw new AccessSecurityException(NSAppUtil.SessionText.NOT_A_SCRIPT.getDisplayName());
        if (SUS.isNotEmpty(script.getGUID())) {
            script.setLastTimeUpdated(System.currentTimeMillis());
            return ds.update(script);
        }
        script.setSubjectGUID(getSubjectGUID());
        return ds.insert(script);
    }

    public void deleteScript(DataContent script) throws AccessSecurityException {
        requireSignedIn();
        if (!ScriptModel.CANONICAL_ID.equals(script.getCanonicalID()))
            throw new AccessSecurityException(NSAppUtil.SessionText.NOT_A_SCRIPT.getDisplayName());
        ds.delete(script, true);
    }

    // SSH logins (2026-12-02, step 3 of the SSH control plan): the subject's SubjectCredential
    // rows. A CredentialInfo since 2026-12-03, but its class is not registered with the security
    // manager (addCredentialType), so its credential calls never read these rows and they are
    // never a login to NoSneak; the store seals the secret under the owner's key.

    /** The columns of a {@link SubjectCredential} the list reads: everything but {@code secret}. */
    private static final List<String> SUBJECT_CREDENTIAL_LIST_FIELDS = List.of("subject_guid", "name", "description",
            "subject_id", "credential_type", "credential_status", "public_data", "algorithm", "creation_ts", "last_update_ts", "properties");

    /**
     * Inserts or updates a remote credential. An update must be handed a row read whole through
     * {@link #getSubjectCredential}: a row of {@link #getAllSubjectCredentials()} carries no
     * secret, and saving it would write that absence over the stored one, so it is refused.
     */
    public SubjectCredential saveSubjectCredential(SubjectCredential credential) throws AccessSecurityException {
        requireSignedIn();
        byte[] secret = credential.getSecret();
        if (secret == null || secret.length == 0) throw new AccessSecurityException(NSAppUtil.SessionText.CREDENTIAL_NO_SECRET.getDisplayName());
        // credential_status is mandatory since 2026-12-03; a row from before it has none
        if (credential.getCredentialStatus() == null) credential.setCredentialStatus(SecConst.SecStatus.ACTIVE);
        if (SUS.isNotEmpty(credential.getGUID())) {
            credential.setLastTimeUpdated(System.currentTimeMillis());
            return ds.update(credential);
        }
        credential.setSubjectGUID(getSubjectGUID());
        return ds.insert(credential);
    }

    public void deleteSubjectCredential(SubjectCredential credential) throws AccessSecurityException {
        requireSignedIn();
        ds.delete(credential, true);
    }

    /** The whole row, secret included, opened for its owner; null when it is gone or nobody is signed in. */
    public SubjectCredential getSubjectCredential(String guid) {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o) || SUS.isEmpty(guid)) return null;
        List<SubjectCredential> found = ds.userSearchByID(o, SubjectCredential.NVC_SUBJECT_CREDENTIAL, guid);
        return found.isEmpty() ? null : found.getFirst();
    }

    /**
     * <b>A projected read: it omits {@code secret}</b>, so a list on screen holds no password
     * and no private key. Rows from here are not saveable; see {@link #saveSubjectCredential}.
     * Empty when signed out.
     */
    public List<SubjectCredential> getAllSubjectCredentials() {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o)) return List.of();
        return ds.userSearch(o, SubjectCredential.NVC_SUBJECT_CREDENTIAL, SUBJECT_CREDENTIAL_LIST_FIELDS);
    }

    // SSH hosts (2026-12-02): the hosts the subject keeps to connect to, zoxweb-core's IPAddress
    // rows (name = the label, inet_address, port). A host names no login.

    public org.zoxweb.shared.net.IPAddress saveSshHost(org.zoxweb.shared.net.IPAddress host) throws AccessSecurityException {
        requireSignedIn();
        if (SUS.isNotEmpty(host.getGUID())) return ds.update(host);
        host.setSubjectGUID(getSubjectGUID());
        return ds.insert(host);
    }

    public void deleteSshHost(org.zoxweb.shared.net.IPAddress host) throws AccessSecurityException {
        requireSignedIn();
        ds.delete(host, true);
    }

    // SSH host groups (2026-12-04): subject-owned DataContent rows whose canonical_id is
    // SshHostModel.GROUP_ID (name = the group, data = one host label per line). No new entity;
    // the same shape as the scripts.

    public DataContent saveSshHostGroup(DataContent group) throws AccessSecurityException {
        requireSignedIn();
        if (!SshHostModel.GROUP_ID.equals(group.getCanonicalID()))
            throw new AccessSecurityException(NSAppUtil.SessionText.NOT_A_HOST_GROUP.getDisplayName());
        if (SUS.isNotEmpty(group.getGUID())) {
            group.setLastTimeUpdated(System.currentTimeMillis());
            return ds.update(group);
        }
        group.setSubjectGUID(getSubjectGUID());
        return ds.insert(group);
    }

    public void deleteSshHostGroup(DataContent group) throws AccessSecurityException {
        requireSignedIn();
        if (!SshHostModel.GROUP_ID.equals(group.getCanonicalID()))
            throw new AccessSecurityException(NSAppUtil.SessionText.NOT_A_HOST_GROUP.getDisplayName());
        ds.delete(group, true);
    }

    /** The signed-in subject's host groups; empty when signed out. */
    public List<DataContent> getAllSshHostGroups() {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o)) return List.of();
        return ds.userSearch(o, DataContent.NVC_DATA_CONTENT, null,
                new QueryMatchString("canonical_id", SshHostModel.GROUP_ID, Const.RelationalOperator.EQUAL));
    }

    /** The signed-in subject's saved hosts; empty when signed out. */
    public List<org.zoxweb.shared.net.IPAddress> getAllSshHosts() {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o)) return List.of();
        return ds.userSearch(o, org.zoxweb.shared.net.IPAddress.NVC_IP_ADDRESS, null);
    }

    /** The signed-in subject's scripts, bodies included (a script is small); empty when signed out. */
    public List<DataContent> getAllScripts() {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o)) return List.of();
        return ds.userSearch(o, DataContent.NVC_DATA_CONTENT, null,
                new QueryMatchString("canonical_id", ScriptModel.CANONICAL_ID, Const.RelationalOperator.EQUAL));
    }

    // Mail servers (2026-12-14): the SMTP servers a chat's PDF is sent through, io-xlogistx's
    // SMTPConfig rows (name = the label, host, port, user, password). The password is an ENCRYPT
    // field: the store seals it under the owner's key. A server is only the server; the sender,
    // the recipients and the attachment belong to the message.

    /** The columns of an {@link io.xlogistx.shared.data.SMTPConfig} the list reads: everything but {@code password}. */
    private static final List<String> MAIL_SERVER_LIST_FIELDS = List.of("subject_guid", "name", "description", "user", "host", "port", "trust");

    /**
     * Inserts or updates a mail server. An update must be handed a row read whole through
     * {@link #getMailServer}: a row of {@link #getAllMailServers()} carries no password, and
     * saving it would write that absence over the stored one, so it is refused.
     */
    public io.xlogistx.shared.data.SMTPConfig saveMailServer(io.xlogistx.shared.data.SMTPConfig server) throws AccessSecurityException {
        requireSignedIn();
        if (SUS.isEmpty(server.getPassword())) throw new AccessSecurityException(NSAppUtil.SessionText.MAIL_NO_PASSWORD.getDisplayName());
        if (SUS.isNotEmpty(server.getGUID())) return ds.update(server);
        server.setSubjectGUID(getSubjectGUID());
        return ds.insert(server);
    }

    public void deleteMailServer(io.xlogistx.shared.data.SMTPConfig server) throws AccessSecurityException {
        requireSignedIn();
        ds.delete(server, true);
    }

    /** The whole row, password included, opened for its owner; null when it is gone or nobody is signed in. */
    public io.xlogistx.shared.data.SMTPConfig getMailServer(String guid) {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o) || SUS.isEmpty(guid)) return null;
        List<io.xlogistx.shared.data.SMTPConfig> found = ds.userSearchByID(o, io.xlogistx.shared.data.SMTPConfig.NVC_SMTP_CONFIG, guid);
        return found.isEmpty() ? null : found.getFirst();
    }

    /**
     * <b>A projected read: it omits {@code password}</b>, so a list on screen holds none. Rows
     * from here are not saveable; see {@link #saveMailServer}. Empty when signed out.
     */
    public List<io.xlogistx.shared.data.SMTPConfig> getAllMailServers() {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o)) return List.of();
        return ds.userSearch(o, io.xlogistx.shared.data.SMTPConfig.NVC_SMTP_CONFIG, MAIL_SERVER_LIST_FIELDS);
    }

    // Sent mail and remembered recipients (2026-12-18). A sent message is kept as the
    // SMTPMessage row MailHistory.record makes (no attachment bytes); every SMTPMessage row of a
    // subject is one, the app stores that entity for nothing else. The recipients are one
    // DataContent row marked MailHistory.RECIPIENTS_ID, one address per line. No new entity.

    public io.xlogistx.common.smtp.SMTPMessage saveSentMail(io.xlogistx.common.smtp.SMTPMessage sent) throws AccessSecurityException {
        requireSignedIn();
        sent.setSubjectGUID(getSubjectGUID());
        return ds.insert(sent);
    }

    public void deleteSentMails(Collection<io.xlogistx.common.smtp.SMTPMessage> sent) throws AccessSecurityException {
        requireSignedIn();
        for (io.xlogistx.common.smtp.SMTPMessage m : sent) ds.delete(m, true);
    }

    /** The signed-in subject's sent messages; empty when signed out. */
    public List<io.xlogistx.common.smtp.SMTPMessage> getAllSentMails() {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o)) return List.of();
        return ds.userSearch(o, io.xlogistx.common.smtp.SMTPMessage.NVC_SMTP_MESSAGE, null);
    }

    private DataContent mailRecipientsRow(String owner) {
        List<DataContent> found = ds.userSearch(owner, DataContent.NVC_DATA_CONTENT, null,
                new QueryMatchString("canonical_id", io.xlogistx.nosneak.app.ui.mail.MailHistory.RECIPIENTS_ID, Const.RelationalOperator.EQUAL));
        return found.isEmpty() ? null : found.getFirst();
    }

    /** The addresses the signed-in subject sent to, sorted; empty when signed out. */
    public List<String> getMailRecipients() {
        String o = getSubjectGUID();
        if (SUS.isEmpty(o)) return List.of();
        return io.xlogistx.nosneak.app.ui.mail.MailHistory.recipients(mailRecipientsRow(o));
    }

    /** Replaces the signed-in subject's remembered addresses. */
    public void saveMailRecipients(Collection<String> addresses) throws AccessSecurityException {
        requireSignedIn();
        DataContent stored = mailRecipientsRow(getSubjectGUID());
        DataContent row = io.xlogistx.nosneak.app.ui.mail.MailHistory.fillRecipients(stored, addresses);
        if (stored != null) {
            row.setLastTimeUpdated(System.currentTimeMillis());
            ds.update(row);
        } else {
            row.setSubjectGUID(getSubjectGUID());
            ds.insert(row);
        }
    }

}
