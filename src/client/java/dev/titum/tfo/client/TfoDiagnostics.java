package dev.titum.tfo.client;

import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Collection;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TfoDiagnostics {
    private static final Pattern BUILDER_PATTERN = Pattern.compile(
            "Schd=(\\d+)\\s*\\|\\s*Busy=(\\d+)\\s*\\((\\d+)%\\)\\s*\\|\\s*Total=(\\d+)"
    );
    private static final Pattern TASKS_PATTERN = Pattern.compile(
            "N0=(\\d+)\\s*\\|\\s*N1=(\\d+)\\s*\\|\\s*Def=(\\d+),\\s*Recv=(\\d+)"
    );

    private static long tickStartedAt;
    private static volatile long lastTickNanos;
    private static volatile long maxTickNanos;
    private static volatile double averageTickNanos;
    private static volatile long sampleCount;

    // Server callbacks execute on the integrated-server thread.
    private static long serverTickStartedAt;
    private static volatile long lastServerTickNanos;
    private static volatile long maxServerTickNanos;
    private static volatile double averageServerTickNanos;
    private static volatile long serverSampleCount;

    private static int sodiumRefreshTicks;
    private static boolean sodiumReflectionWarningLogged;
    private static volatile String sodiumBuilderSummary = "Waiting for diagnostics";
    private static volatile String sodiumTasksSummary = "";
    private static volatile String sodiumStatus = "Not sampled yet";

    private TfoDiagnostics() {}

    public static void beginTick() {
        tickStartedAt = TfoConfig.diagnosticsEnabled() ? System.nanoTime() : 0L;
    }

    public static void endTick() {
        if (tickStartedAt == 0L) {
            return;
        }

        long elapsed = System.nanoTime() - tickStartedAt;
        tickStartedAt = 0L;
        lastTickNanos = elapsed;
        maxTickNanos = Math.max(maxTickNanos, elapsed);
        sampleCount++;
        averageTickNanos += (elapsed - averageTickNanos) / sampleCount;

        if (++sodiumRefreshTicks >= 20) {
            sodiumRefreshTicks = 0;
            refreshSodiumSnapshot();
        }
    }

    public static void beginServerTick() {
        if (TfoConfig.diagnosticsEnabled()) {
            serverTickStartedAt = System.nanoTime();
        } else {
            serverTickStartedAt = 0L;
        }
    }

    public static void endServerTick() {
        if (serverTickStartedAt == 0L) {
            return;
        }

        long elapsed = System.nanoTime() - serverTickStartedAt;
        serverTickStartedAt = 0L;
        lastServerTickNanos = elapsed;
        maxServerTickNanos = Math.max(maxServerTickNanos, elapsed);
        serverSampleCount++;
        averageServerTickNanos += (elapsed - averageServerTickNanos) / serverSampleCount;
    }

    private static void refreshSodiumSnapshot() {
        if (!FabricLoader.getInstance().isModLoaded("sodium")) {
            sodiumBuilderSummary = "Sodium not detected";
            sodiumTasksSummary = "";
            sodiumStatus = "Install status: unavailable";
            return;
        }

        try {
            Class<?> rendererClass = Class.forName(
                    "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer"
            );
            Method instanceMethod = rendererClass.getMethod("instanceNullable");
            Object renderer = instanceMethod.invoke(null);

            if (renderer == null) {
                sodiumBuilderSummary = "Sodium renderer not ready";
                sodiumTasksSummary = "";
                sodiumStatus = "Waiting for a loaded world";
                return;
            }

            Method debugMethod = rendererClass.getMethod("getDebugStrings", boolean.class);
            Object result = debugMethod.invoke(renderer, true);
            if (!(result instanceof Collection<?> lines)) {
                sodiumBuilderSummary = "Sodium metrics unavailable";
                sodiumTasksSummary = "";
                sodiumStatus = "Unexpected diagnostics response";
                return;
            }

            boolean builderFound = false;
            boolean tasksFound = false;
            for (Object value : lines) {
                if (!(value instanceof String line)) {
                    continue;
                }

                if (line.startsWith("Chunk Builder:")) {
                    Matcher matcher = BUILDER_PATTERN.matcher(line);
                    if (matcher.find()) {
                        sodiumBuilderSummary = String.format(
                                Locale.ROOT,
                                "Builder: queue %s | busy %s/%s (%s%%)",
                                matcher.group(1), matcher.group(2), matcher.group(4), matcher.group(3)
                        );
                    } else {
                        sodiumBuilderSummary = "Builder: " + line.substring("Chunk Builder:".length()).trim();
                    }
                    builderFound = true;
                } else if (line.startsWith("Tasks:")) {
                    Matcher matcher = TASKS_PATTERN.matcher(line);
                    if (matcher.find()) {
                        sodiumTasksSummary = String.format(
                                Locale.ROOT,
                                "Tasks: now %s | next %s | deferred %s | ready %s",
                                matcher.group(1), matcher.group(2), matcher.group(3), matcher.group(4)
                        );
                    } else {
                        sodiumTasksSummary = line;
                    }
                    tasksFound = true;
                }
            }

            sodiumStatus = builderFound
                    ? (tasksFound ? "Sodium metrics updated (about once/sec)" : "Builder metrics available; task queue unavailable")
                    : "Sodium debug metrics not found";
        } catch (ReflectiveOperationException | LinkageError exception) {
            sodiumBuilderSummary = "Sodium metrics unavailable";
            sodiumTasksSummary = "";
            sodiumStatus = "Optional integration failed; game remains unaffected";
            if (!sodiumReflectionWarningLogged) {
                sodiumReflectionWarningLogged = true;
                dev.titum.tfo.TfoMod.LOGGER.warn("Could not read optional Sodium diagnostics.", exception);
            }
        }
    }

    public static double lastTickMillis() {
        return lastTickNanos / 1_000_000.0;
    }

    public static double averageTickMillis() {
        return averageTickNanos / 1_000_000.0;
    }

    public static double maxTickMillis() {
        return maxTickNanos / 1_000_000.0;
    }

    public static long sampleCount() {
        return sampleCount;
    }

    public static double lastServerTickMillis() {
        return lastServerTickNanos / 1_000_000.0;
    }

    public static double averageServerTickMillis() {
        return averageServerTickNanos / 1_000_000.0;
    }

    public static double maxServerTickMillis() {
        return maxServerTickNanos / 1_000_000.0;
    }

    public static long serverSampleCount() {
        return serverSampleCount;
    }

    public static String sodiumBuilderSummary() {
        return sodiumBuilderSummary;
    }

    public static String sodiumTasksSummary() {
        return sodiumTasksSummary;
    }

    public static String sodiumStatus() {
        return sodiumStatus;
    }

    public static String createClipboardReport() {
        StringBuilder report = new StringBuilder(512);
        report.append("Titum's Full Optimizer - Diagnostics\n");
        report.append("Captured: ").append(Instant.now()).append('\n');
        report.append("Diagnostics enabled: ").append(TfoConfig.diagnosticsEnabled()).append("\n\n");

        report.append("[Client Tick]\n");
        appendTickMetrics(report, lastTickMillis(), averageTickMillis(), maxTickMillis(), sampleCount);

        report.append("\n[Integrated Server Tick]\n");
        appendTickMetrics(report, lastServerTickMillis(), averageServerTickMillis(),
                maxServerTickMillis(), serverSampleCount);

        report.append("\n[Sodium Chunk Builder]\n");
        report.append(sodiumBuilderSummary).append('\n');
        report.append("\n[Sodium Tasks]\n");
        report.append(sodiumTasksSummary.isBlank() ? "No task metrics available" : sodiumTasksSummary).append('\n');
        report.append("\n[Sodium Status]\n");
        report.append(sodiumStatus).append('\n');
        return report.toString();
    }

    private static void appendTickMetrics(StringBuilder report, double last, double average,
                                          double max, long samples) {
        if (samples == 0L) {
            report.append("No samples collected\n");
            return;
        }
        report.append(String.format(Locale.ROOT,
                "Last: %.2f ms\nAverage: %.2f ms\nMax: %.2f ms\nSamples: %d\n",
                last, average, max, samples));
    }

    public static void reset() {
        tickStartedAt = 0L;
        lastTickNanos = 0L;
        maxTickNanos = 0L;
        averageTickNanos = 0.0;
        sampleCount = 0L;

        serverTickStartedAt = 0L;
        lastServerTickNanos = 0L;
        maxServerTickNanos = 0L;
        averageServerTickNanos = 0.0;
        serverSampleCount = 0L;

        sodiumRefreshTicks = 0;
        sodiumBuilderSummary = "Diagnostics disabled";
        sodiumTasksSummary = "";
        sodiumStatus = "Enable diagnostics to collect metrics";
    }
}
