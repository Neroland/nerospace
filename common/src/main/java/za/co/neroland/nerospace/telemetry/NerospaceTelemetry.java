package za.co.neroland.nerospace.telemetry;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;

import io.sentry.Breadcrumb;
import io.sentry.IScopes;
import io.sentry.ITransaction;
import io.sentry.Scope;
import io.sentry.Scopes;
import io.sentry.SentryClient;
import io.sentry.SentryEvent;
import io.sentry.SentryLevel;
import io.sentry.SentryOptions;
import io.sentry.UncaughtExceptionHandlerIntegration;
import io.sentry.SpanStatus;
import io.sentry.protocol.Message;
import io.sentry.protocol.SentryException;
import io.sentry.protocol.SentryStackFrame;
import io.sentry.protocol.SentryStackTrace;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.platform.Services;

/**
 * Crash/error reporting for Nerospace via Sentry (EU ingest), built to satisfy both the CurseForge
 * moderation rule (external analytics must be disclosed and opt-out-able) and POPIA/GDPR
 * data-minimisation:
 *
 * <ul>
 *   <li><b>Opt-out:</b> gated on {@code telemetryEnabled} in {@link NerospaceConfig} (default ON,
 *       disclosed). Set it false to stop reporting (takes effect on restart).</li>
 *   <li><b>Nerospace errors only:</b> {@code beforeSend} drops any event whose stack trace does not
 *       touch {@code za.co.neroland.nerospace}.</li>
 *   <li><b>No personal data:</b> {@code sendDefaultPii=false} (no IP), no server/host name, no user
 *       identity, and OS-account names are scrubbed from file paths. Remaining payload: stack trace,
 *       mod/MC/loader/OS/Java versions.</li>
 *   <li><b>Bounded volume:</b> per-session de-duplication plus a hard cap of
 *       {@value #MAX_EVENTS_PER_SESSION} events per game session.</li>
 * </ul>
 *
 * <p>Cross-loader port note: the root drove start/stop from NeoForge {@code ModConfigEvent} and read
 * FML for version/dist; here {@link #init()} is called once per loader at bootstrap and reads loader
 * facts through {@link Services#PLATFORM}. Reporting is gated only on {@code telemetryEnabled} (default
 * ON); dev/IDE runs report too, tagged {@code environment=development} so they stay out of release
 * metrics. Full disclosure text: {@code PRIVACY.md}.</p>
 */
public final class NerospaceTelemetry {

    /** Sentry DSN — a public client key (write-only ingest), safe to ship in the jar. */
    private static final String DSN =
            "https://05493ad141e6ed1526488f84618ce63d@o4511183823241216.ingest.de.sentry.io/4511509478834256";

    /** Stack traces must contain this package for an event to be sent. */
    private static final String PACKAGE_MARKER = "za.co.neroland.nerospace";

    /** Hard cap on events per game session (data minimisation + noise control). */
    private static final int MAX_EVENTS_PER_SESSION = 10;

    /** Cap on how many mod ids are attached as crash context (payload bound). */
    private static final int MAX_MODS_REPORTED = 300;

    /** Masks OS-account names in Windows/macOS/Linux home-directory paths. */
    private static final Pattern USER_PATH =
            Pattern.compile("(?i)(?:[A-Z]:)?[/\\\\](?:Users|home)[/\\\\][^/\\\\\\s:;,'\"]+");

    private static volatile boolean active;
    /**
     * Nerospace's own scopes; {@code null} until {@link #start()} succeeds. Every Nero mod bundles the same
     * un-relocated Sentry jar, so the static {@code Sentry} API is one shared hub that each global init replaces;
     * Nerospace never touches it and reports only through these isolated scopes.
     */
    private static volatile IScopes scopes;
    /** Process lifetime, never closed (a field so ecj sees it is not leaked). */
    private static UncaughtExceptionHandlerIntegration uncaughtHandler;
    private static final AtomicInteger eventsSent = new AtomicInteger();
    private static final Set<String> seenFingerprints = ConcurrentHashMap.newKeySet();
    private static SentryLogAppender appender;

    private NerospaceTelemetry() {
    }

    /**
     * Called once per loader at bootstrap. Starts reporting iff the player has not opted out
     * ({@code telemetryEnabled=true}, the default). Dev (IDE) runs ALSO report now — so the developer
     * can test error reporting end to end (e.g. the {@code sentry_test} block) — but they are tagged
     * {@code environment=development} / {@code runtime=development} so they are trivially filtered out of
     * production metrics. Set {@code telemetryEnabled=false} to silence everything (incl. dev).
     */
    public static void init() {
        NerospaceConfig.load();
        if (!NerospaceConfig.isTelemetryEnabled()) {
            return;
        }
        start();
    }

    /**
     * Fires a single synthetic Sentry event (a Nerospace-originated {@link IllegalStateException}), used by
     * the give-only {@code sentry_test} block to confirm end-to-end reporting on a real (production) jar. The
     * exception originates in Nerospace code so it passes the package-only {@code beforeSend} filter; the
     * per-session de-dup means repeat calls in one session collapse to one event (restart to test again).
     *
     * @return {@code true} if telemetry is active and the event was dispatched; {@code false} if it was
     *         skipped because telemetry is opted out / not in a production environment.
     */
    public static boolean sendTestEvent(String origin) {
        if (!active) {
            return false;
        }
        capture(new IllegalStateException(
                "Nerospace Sentry test block (" + origin + ") — synthetic event, safe to ignore"));
        return true;
    }

    private static synchronized void start() {
        if (active) {
            return;
        }
        String modVersion = Services.PLATFORM.getModVersion();
        boolean dev = Services.PLATFORM.isDevelopmentEnvironment();
        // Dev/IDE runs report under a dedicated environment so they never mix with real releases.
        SentryOptions options = baseOptions(modVersion, dev ? "development" : environmentOf(modVersion));
        options.setBeforeSend((event, hint) -> ForeignMixinFailure.matches(event) ? null : filterAndScrub(event));
        IScopes own = isolatedScopes(options, "nerospace");
        scopes = own;
        own.configureScope(scope -> {
            scope.setTag("loader", Services.PLATFORM.getPlatformName().toLowerCase(Locale.ROOT));
            scope.setTag("dist", Services.PLATFORM.isClient() ? "client" : "dedicated_server");
            scope.setTag("runtime", dev ? "development" : "production");
            scope.setTag("mc_version", minecraftVersion());
            // Config multipliers — surfaces crashes that only reproduce at non-default balance settings.
            scope.setTag("cfg_energy_rate", fmt(NerospaceConfig.energyRateMultiplier()));
            scope.setTag("cfg_oxygen_drain", fmt(NerospaceConfig.oxygenDrainMultiplier()));
            scope.setTag("cfg_oxygen_capacity", fmt(NerospaceConfig.oxygenCapacityMultiplier()));
            scope.setTag("cfg_fuel_cost", fmt(NerospaceConfig.fuelCostMultiplier()));
            scope.setTag("cfg_machine_speed", fmt(NerospaceConfig.machineSpeedMultiplier()));
            // Loaded-mod list (public manifest ids + versions only) for mod-conflict triage.
            try {
                List<String> mods = Services.PLATFORM.getLoadedModIds();
                if (mods != null && !mods.isEmpty()) {
                    if (mods.size() > MAX_MODS_REPORTED) {
                        mods = mods.subList(0, MAX_MODS_REPORTED);
                    }
                    scope.setTag("mod_count", Integer.toString(mods.size()));
                    java.util.Map<String, Object> modContext = new java.util.HashMap<>();
                    modContext.put("count", mods.size());
                    modContext.put("ids", mods);
                    scope.setContexts("loaded_mods", modContext);
                }
            } catch (RuntimeException | LinkageError e) {
                // Mod list not available this early — skip it; the rest of the report is unaffected.
            }
        });
        // Manual release-health session for this play session; closed on a clean JVM shutdown.
        own.startSession();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                own.endSession();
                own.flush(2000L);
            } catch (RuntimeException ignored) {
                // best-effort flush on shutdown
            }
        }, "nerospace-sentry-shutdown"));
        if (appender == null) {
            appender = new SentryLogAppender();
            appender.start();
            ((org.apache.logging.log4j.core.Logger) LogManager.getRootLogger()).addAppender(appender);
        }
        active = true;
        NerospaceCommon.LOGGER.info(
                "[Nerospace] Telemetry enabled (anonymous error reports, EU servers; opt out via "
                        + "telemetryEnabled=false in config/nerospace.properties).");
    }

    /** Options for Nerospace's own client: the same privacy settings as before, never the global hub's. */
    static SentryOptions baseOptions(String modVersion, String environment) {
        SentryOptions options = new SentryOptions();
        options.setDsn(DSN);
        options.setRelease("nerospace@" + modVersion);
        options.setEnvironment(environment);
        // POPIA/GDPR: never store the sender's IP address or identity.
        options.setSendDefaultPii(false);
        // The machine's hostname is identifying; never attach it.
        options.setAttachServerName(false);
        options.setEnableUncaughtExceptionHandler(true);
        // Flushed by Nerospace's own hook; never close the global hub (it may belong to another mod).
        options.setEnableShutdownHook(false);
        // Release health: we manage the session lifecycle manually (started in start(), ended on JVM
        // shutdown). The session id is random per launch and is NOT linked across sessions; no user/IP.
        options.setEnableAutoSessionTracking(false);
        // Performance: sample a small fraction of traced operations (launch, pipe rebuild,
        // terraform work). Timing data only — no personal data in a transaction.
        options.setTracesSampleRate(0.05D);
        return options;
    }

    /**
     * Isolated scopes bound to a client of Nerospace's own: what the global init does, minus the global hub, so
     * another mod's init cannot replace or silence Nerospace. The uncaught-exception handler chains to the previous
     * one, so every mod still sees crashes and keeps only its own through {@code beforeSend}.
     */
    static IScopes isolatedScopes(SentryOptions options, String creator) {
        options.activate();                        // start Sentry's executors, as the global init would
        Scopes own = new Scopes(new Scope(options), new Scope(options), new Scope(options), creator);
        own.bindClient(new SentryClient(options));
        if (options.isEnableUncaughtExceptionHandler()) {
            uncaughtHandler = new UncaughtExceptionHandlerIntegration();
            uncaughtHandler.register(own, options);
        }
        return own;
    }

    /**
     * Drops a lightweight, non-identifying breadcrumb onto the current scope — a trail of what the mod
     * was doing (entered a dimension, launched a rocket, founded a station) that rides along with the
     * next error report so a stack trace comes with the path that led to it. No-op when telemetry is off.
     * The message is scrubbed of OS-account paths exactly like every other payload.
     */
    public static void breadcrumb(String category, String message) {
        IScopes s = scopes;
        if (!active || s == null) {
            return;
        }
        Breadcrumb crumb = new Breadcrumb();
        crumb.setType("default");
        crumb.setCategory(category);
        crumb.setLevel(SentryLevel.INFO);
        crumb.setMessage(scrub(message));
        s.addBreadcrumb(crumb);
    }

    /**
     * Times a unit of work as a sampled Sentry transaction (performance tracing). Returns the body's
     * value. When telemetry is off the body simply runs untraced, so call sites stay branch-free. Only
     * timing + operation name are recorded — never personal data.
     */
    public static <T> T trace(String operation, String name, java.util.function.Supplier<T> body) {
        IScopes s = scopes;
        if (!active || s == null) {
            return body.get();
        }
        ITransaction tx = s.startTransaction(name, operation);
        try {
            return body.get();
        } catch (RuntimeException | Error e) {
            tx.setThrowable(e);
            tx.setStatus(SpanStatus.INTERNAL_ERROR);
            throw e;
        } finally {
            tx.finish();
        }
    }

    /** {@link #trace(String, String, java.util.function.Supplier)} for a body with no return value. */
    public static void trace(String operation, String name, Runnable body) {
        trace(operation, name, () -> {
            body.run();
            return null;
        });
    }

    /** Formats a config multiplier as a short, stable tag value. */
    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    /**
     * The running Minecraft version (e.g. "26.1.2"), read from the loader's mod list (where "minecraft"
     * is always present) so we stay off version-specific vanilla version APIs. "unknown" if unavailable.
     */
    private static String minecraftVersion() {
        try {
            for (String mod : Services.PLATFORM.getLoadedModIds()) {
                if (mod.startsWith("minecraft ")) {
                    return mod.substring("minecraft ".length());
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // fall through to unknown
        }
        return "unknown";
    }

    /** Maps the mod version's release channel to a Sentry environment. */
    private static String environmentOf(String version) {
        String v = version.toLowerCase(Locale.ROOT);
        if (v.contains("-alpha")) {
            return "alpha";
        }
        if (v.contains("-beta")) {
            return "beta";
        }
        return "production";
    }

    static boolean isActive() {
        return active;
    }

    /** Most throwables {@link #touchesNerospace} inspects; a cause/suppressed graph can be cyclic or very wide. */
    static final int MAX_THROWABLES = 64;

    /**
     * True if any frame of the throwable (or its causes/suppressed) is Nerospace code. Walks the graph
     * iteratively with an identity set, so a cycle (an exception suppressed by its own cause, as log4j and
     * some render mods produce) can never recurse without end.
     */
    static boolean touchesNerospace(Throwable root) {
        if (root == null) {
            return false;
        }
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        ArrayDeque<Throwable> queue = new ArrayDeque<>();
        queue.add(root);
        while (!queue.isEmpty() && seen.size() < MAX_THROWABLES) {
            Throwable t = queue.poll();
            if (!seen.add(t)) {
                continue;
            }
            for (StackTraceElement el : t.getStackTrace()) {
                if (el.getClassName().startsWith(PACKAGE_MARKER)) {
                    return true;
                }
            }
            Throwable cause = t.getCause();
            if (cause != null) {
                queue.add(cause);
            }
            for (Throwable s : t.getSuppressed()) {
                if (s != null) {
                    queue.add(s);
                }
            }
        }
        return false;
    }

    /** Capture an exception already known to touch Nerospace code. */
    static void capture(Throwable t) {
        IScopes s = scopes;
        if (!active || s == null || t == null) {
            return;
        }
        s.captureException(t);
    }

    /** Capture a handled exception if it is still clearly from Nerospace code. */
    public static void captureHandledException(Throwable t) {
        if (t != null && touchesNerospace(t)) {
            capture(t);
        }
    }

    /**
     * Capture a handled exception with a non-identifying source label for triage.
     *
     * <p>The scope is applied through {@code captureException(Throwable, ScopeCallback)} rather than
     * {@code withScope} + a bare capture: under the Sentry 8 scopes API the forked scope in
     * {@code withScope} did not reach the event, so {@code handled} and {@code source} arrived empty
     * (observed on {@code MC-NEROSPACE-J}) and the triage labels were useless.</p>
     *
     * <p>Two further deliberate choices, both about signal rather than data:</p>
     * <ul>
     *   <li><b>Level {@code WARNING}, not {@code ERROR}.</b> Reaching here means a guard caught the
     *       failure and the server carried on. Filing it at error level puts a survived incident in the
     *       same queue as a crash.</li>
     *   <li><b>Fingerprint fixed to source + operation.</b> Foreign-platform failures (Bukkit/Paper
     *       hybrids) produce an endlessly varied stack — one per plugin, per menu, per item — and
     *       without a fingerprint each variation opens a fresh issue for a platform we do not support,
     *       burying real regressions. {@code operation} stays in the key rather than {@code source}
     *       alone because the same guard also catches <em>our</em> bugs: {@code openMenu} builds the
     *       menu inside the guarded call, so a broken menu constructor of ours arrives here too. On
     *       {@code source} alone it would merge into the hybrid noise and inherit its title. Both are
     *       bounded, non-identifying labels, so this cannot leak and cannot explode cardinality.</li>
     * </ul>
     *
     * <p><b>POPIA/GDPR:</b> {@code source} and {@code operation} are caller-supplied labels that must
     * never carry player identity. Callers pass a fixed guard name and a menu/operation name only.</p>
     */
    public static void captureHandledException(Throwable t, String source, String operation) {
        IScopes s = scopes;
        if (!active || s == null || t == null || !touchesNerospace(t)) {
            return;
        }
        String label = operation == null ? "unknown" : scrub(operation);
        s.captureException(t, scope -> {
            scope.setLevel(SentryLevel.WARNING);
            scope.setTag("handled", "true");
            scope.setTag("source", source);
            scope.setExtra("operation", label);
            scope.setFingerprint(List.of("nerospace-handled", source, label));
        });
    }

    /** Capture a (scrubbed, truncated) FATAL log line that names Nerospace without a throwable. */
    static void captureMessage(String message) {
        IScopes s = scopes;
        if (!active || s == null) {
            return;
        }
        String scrubbed = scrub(message);
        if (scrubbed.length() > 4000) {
            scrubbed = scrubbed.substring(0, 4000) + "…[truncated]";
        }
        SentryEvent event = new SentryEvent();
        event.setLevel(SentryLevel.FATAL);
        Message msg = new Message();
        msg.setFormatted(scrubbed);
        event.setMessage(msg);
        s.captureEvent(event);
    }

    /**
     * The single privacy/noise gate every outgoing event passes through: keep only Nerospace-related
     * events, de-duplicate, rate-limit, and scrub PII. Returning {@code null} drops the event.
     */
    private static SentryEvent filterAndScrub(SentryEvent event) {
        if (!isNerospaceRelated(event)) {
            return null;
        }
        if (TelemetryNoise.isNoise(event)) {
            return null; // another mod's bug, or stale world data vanilla already discards
        }
        String fingerprint = fingerprintOf(event);
        if (!seenFingerprints.add(fingerprint)) {
            return null; // already reported this session
        }
        if (eventsSent.incrementAndGet() > MAX_EVENTS_PER_SESSION) {
            return null;
        }
        // POPIA/GDPR scrubbing: no user identity, no hostname, no OS-account names in paths.
        event.setUser(null);
        event.setServerName(null);
        List<SentryException> scrubExceptions = event.getExceptions();
        if (scrubExceptions != null) {
            for (SentryException ex : scrubExceptions) {
                String value = ex.getValue();
                if (value != null) {
                    ex.setValue(scrub(value));
                }
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames != null) {
                    for (SentryStackFrame frame : frames) {
                        frame.setAbsPath(null);
                    }
                }
            }
        }
        Message message = event.getMessage();
        if (message != null && message.getFormatted() != null) {
            message.setFormatted(scrub(message.getFormatted()));
        }
        return event;
    }

    private static boolean isNerospaceRelated(SentryEvent event) {
        Throwable t = event.getThrowable();
        if (t != null && touchesNerospace(t)) {
            return true;
        }
        List<SentryException> exceptions = event.getExceptions();
        if (exceptions != null) {
            for (SentryException ex : exceptions) {
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames == null) {
                    continue;
                }
                for (SentryStackFrame frame : frames) {
                    String module = frame.getModule();
                    if (module != null && module.startsWith(PACKAGE_MARKER)) {
                        return true;
                    }
                }
            }
        }
        Message message = event.getMessage();
        String formatted = message == null ? null : message.getFormatted();
        return formatted != null && formatted.contains(PACKAGE_MARKER);
    }

    private static String fingerprintOf(SentryEvent event) {
        StringBuilder sb = new StringBuilder();
        List<SentryException> exceptions = event.getExceptions();
        Message message = event.getMessage();
        if (exceptions != null) {
            for (SentryException ex : exceptions) {
                sb.append(ex.getType()).append('|');
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames != null) {
                    for (SentryStackFrame frame : frames) {
                        String module = frame.getModule();
                        if (module != null && module.startsWith(PACKAGE_MARKER)) {
                            sb.append(module).append(':').append(frame.getLineno()).append('|');
                        }
                    }
                }
            }
        } else if (message != null) {
            String formatted = message.getFormatted();
            if (formatted != null) {
                sb.append(formatted, 0, Math.min(200, formatted.length()));
            }
        }
        return sb.toString();
    }

    /** Replaces home-directory paths (which contain the OS account name) with a neutral marker. */
    static String scrub(String text) {
        return USER_PATH.matcher(text).replaceAll("/~");
    }
}
