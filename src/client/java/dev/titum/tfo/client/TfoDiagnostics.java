package dev.titum.tfo.client;

import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Collection;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TfoDiagnostics {
    private static final Pattern BUILDER_PATTERN = Pattern.compile(
            "Schd=(\\d+)\\s*\\|\\s*Busy=(\\d+)\\s*\\((\\d+)%\\)\\s*\\|\\s*Total=(\\d+)"
    );
    private static final Pattern TASKS_PATTERN = Pattern.compile(
            "N0=(\\d+)\\s*\\|\\s*N1=(\\d+)\\s*\\|\\s*Def=(\\d+),\\s*Recv=(\\d+)"
    );

    private static final Metric WORLDGEN_TERRAIN_FILL = new Metric();
    private static final Metric WORLDGEN_DENSITY_SAMPLE = new Metric();
    private static final Metric WORLDGEN_BLOCK_PLACEMENT = new Metric();
    private static final Metric SODIUM_PREPARE = new Metric();
    private static final Metric SODIUM_SLICE_COPY = new Metric();
    private static final Metric SODIUM_MESH = new Metric();
    private static final Metric SODIUM_RESULT_PROCESSING = new Metric();

    private static final AtomicInteger ACTIVE_TERRAIN_FILLS = new AtomicInteger();
    private static final AtomicInteger PEAK_ACTIVE_TERRAIN_FILLS = new AtomicInteger();

    private static final ThreadLocal<Long> WORLDGEN_START = ThreadLocal.withInitial(() -> 0L);
    private static final ThreadLocal<Long> WORLDGEN_DENSITY_START = ThreadLocal.withInitial(() -> 0L);
    private static final ThreadLocal<Long> WORLDGEN_POST_SAMPLE_START = ThreadLocal.withInitial(() -> 0L);
    private static final ThreadLocal<Long> SODIUM_PREPARE_START = ThreadLocal.withInitial(() -> 0L);
    private static final ThreadLocal<Long> SODIUM_SLICE_COPY_START = ThreadLocal.withInitial(() -> 0L);
    private static final ThreadLocal<Long> SODIUM_MESH_START = ThreadLocal.withInitial(() -> 0L);
    private static final ThreadLocal<Long> SODIUM_RESULT_START = ThreadLocal.withInitial(() -> 0L);

    private static long tickStartedAt;
    private static volatile long lastTickNanos;
    private static volatile long maxTickNanos;
    private static final RollingAverage CLIENT_TICK_WINDOW = new RollingAverage();
    private static volatile long sampleCount;

    private static long serverTickStartedAt;
    private static volatile long lastServerTickNanos;
    private static volatile long maxServerTickNanos;
    private static final RollingAverage SERVER_TICK_WINDOW = new RollingAverage();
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
        if (tickStartedAt == 0L) return;
        long elapsed = System.nanoTime() - tickStartedAt;
        tickStartedAt = 0L;
        lastTickNanos = elapsed;
        maxTickNanos = Math.max(maxTickNanos, elapsed);
        sampleCount++;
        CLIENT_TICK_WINDOW.record(elapsed);
        if (++sodiumRefreshTicks >= 20) {
            sodiumRefreshTicks = 0;
            refreshSodiumSnapshot();
            TfoRuntimeDiagnostics.sampleRuntime();
        }
    }

    public static void beginServerTick() {
        serverTickStartedAt = TfoConfig.diagnosticsEnabled() ? System.nanoTime() : 0L;
    }

    public static void endServerTick() {
        if (serverTickStartedAt == 0L) return;
        long elapsed = System.nanoTime() - serverTickStartedAt;
        serverTickStartedAt = 0L;
        lastServerTickNanos = elapsed;
        maxServerTickNanos = Math.max(maxServerTickNanos, elapsed);
        serverSampleCount++;
        SERVER_TICK_WINDOW.record(elapsed);
    }

    public static void beginWorldgenTerrainFill() {
        if (!TfoConfig.diagnosticsEnabled()) return;
        WORLDGEN_START.set(System.nanoTime());
        WORLDGEN_DENSITY_START.set(0L);
        WORLDGEN_POST_SAMPLE_START.set(0L);
        int active = ACTIVE_TERRAIN_FILLS.incrementAndGet();
        PEAK_ACTIVE_TERRAIN_FILLS.accumulateAndGet(active, Math::max);
    }

    public static void endWorldgenTerrainFill() {
        long startedAt = WORLDGEN_START.get();
        WORLDGEN_START.remove();
        long postSampleAt = WORLDGEN_POST_SAMPLE_START.get();
        WORLDGEN_POST_SAMPLE_START.remove();
        WORLDGEN_DENSITY_START.remove();
        if (startedAt == 0L) return;

        long now = System.nanoTime();
        if (TfoConfig.diagnosticsEnabled()) {
            WORLDGEN_TERRAIN_FILL.record(now - startedAt);
            if (postSampleAt != 0L) {
                WORLDGEN_BLOCK_PLACEMENT.record(now - postSampleAt);
            }
        }
        ACTIVE_TERRAIN_FILLS.updateAndGet(value -> Math.max(0, value - 1));
    }

    public static void beginWorldgenDensitySample() {
        if (WORLDGEN_START.get() != 0L && TfoConfig.diagnosticsEnabled()) {
            WORLDGEN_DENSITY_START.set(System.nanoTime());
        }
    }

    public static void endWorldgenDensitySample() {
        long startedAt = WORLDGEN_DENSITY_START.get();
        WORLDGEN_DENSITY_START.set(0L);
        if (startedAt == 0L || WORLDGEN_START.get() == 0L) return;
        long now = System.nanoTime();
        if (TfoConfig.diagnosticsEnabled()) {
            WORLDGEN_DENSITY_SAMPLE.record(now - startedAt);
            WORLDGEN_POST_SAMPLE_START.set(now);
        }
    }

    public static void beginSodiumPrepare() { beginTimer(SODIUM_PREPARE_START); }
    public static void endSodiumPrepare() { endTimer(SODIUM_PREPARE_START, SODIUM_PREPARE); }
    public static void beginSodiumSliceCopy() { beginTimer(SODIUM_SLICE_COPY_START); }
    public static void endSodiumSliceCopy() { endTimer(SODIUM_SLICE_COPY_START, SODIUM_SLICE_COPY); }
    public static void beginSodiumMesh() { beginTimer(SODIUM_MESH_START); }
    public static void endSodiumMesh() { endTimer(SODIUM_MESH_START, SODIUM_MESH); }
    public static void beginSodiumResultProcessing() { beginTimer(SODIUM_RESULT_START); }
    public static void endSodiumResultProcessing() { endTimer(SODIUM_RESULT_START, SODIUM_RESULT_PROCESSING); }

    private static void beginTimer(ThreadLocal<Long> timer) {
        timer.set(TfoConfig.diagnosticsEnabled() ? System.nanoTime() : 0L);
    }

    private static void endTimer(ThreadLocal<Long> timer, Metric metric) {
        long startedAt = timer.get();
        timer.remove();
        if (startedAt != 0L && TfoConfig.diagnosticsEnabled()) {
            metric.record(System.nanoTime() - startedAt);
        }
    }

    private static void refreshSodiumSnapshot() {
        if (!FabricLoader.getInstance().isModLoaded("sodium")) {
            sodiumBuilderSummary = "Sodium not detected";
            sodiumTasksSummary = "";
            sodiumStatus = "Sodium integration unavailable";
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
                if (!(value instanceof String line)) continue;
                if (line.startsWith("Chunk Builder:")) {
                    Matcher matcher = BUILDER_PATTERN.matcher(line);
                    if (matcher.find()) {
                        sodiumBuilderSummary = String.format(Locale.ROOT,
                                "Queue %s | busy %s/%s (%s%%)",
                                matcher.group(1), matcher.group(2), matcher.group(4), matcher.group(3));
                    } else {
                        sodiumBuilderSummary = line.substring("Chunk Builder:".length()).trim();
                    }
                    builderFound = true;
                } else if (line.startsWith("Tasks:")) {
                    Matcher matcher = TASKS_PATTERN.matcher(line);
                    if (matcher.find()) {
                        sodiumTasksSummary = String.format(Locale.ROOT,
                                "Now %s | next %s | deferred %s | ready %s",
                                matcher.group(1), matcher.group(2), matcher.group(3), matcher.group(4));
                    } else {
                        sodiumTasksSummary = line;
                    }
                    tasksFound = true;
                }
            }
            sodiumStatus = builderFound
                    ? (tasksFound ? "Sodium snapshot refreshed about once/sec" : "Task queue unavailable")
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

    public static double lastTickMillis() { return lastTickNanos / 1_000_000.0; }
    public static double averageTickMillis() { return CLIENT_TICK_WINDOW.averageMillis(); }
    public static double maxTickMillis() { return maxTickNanos / 1_000_000.0; }
    public static long sampleCount() { return sampleCount; }
    public static double lastServerTickMillis() { return lastServerTickNanos / 1_000_000.0; }
    public static double averageServerTickMillis() { return SERVER_TICK_WINDOW.averageMillis(); }
    public static double maxServerTickMillis() { return maxServerTickNanos / 1_000_000.0; }
    public static long serverSampleCount() { return serverSampleCount; }
    public static String sodiumBuilderSummary() { return sodiumBuilderSummary; }
    public static String sodiumTasksSummary() { return sodiumTasksSummary; }
    public static String sodiumStatus() { return sodiumStatus; }
    public static int activeTerrainFills() { return ACTIVE_TERRAIN_FILLS.get(); }
    public static int peakActiveTerrainFills() { return PEAK_ACTIVE_TERRAIN_FILLS.get(); }

    public static String worldgenTerrainSummary() { return "Terrain fill: " + WORLDGEN_TERRAIN_FILL.summary(); }
    public static String worldgenDensitySummary() { return "Density sampling: " + WORLDGEN_DENSITY_SAMPLE.summary(); }
    public static String worldgenPlacementSummary() { return "Aquifer + block placement: " + WORLDGEN_BLOCK_PLACEMENT.summary(); }
    public static String sodiumPrepareSummary() { return "Sodium prepare: " + SODIUM_PREPARE.summary(); }
    public static String sodiumSliceCopySummary() { return "Slice copy: " + SODIUM_SLICE_COPY.summary(); }
    public static String sodiumMeshSummary() { return "Mesh build: " + SODIUM_MESH.summary(); }
    public static String sodiumResultProcessingSummary() { return "Result processing: " + SODIUM_RESULT_PROCESSING.summary(); }

    public static String createClipboardReport() {
        StringBuilder report = new StringBuilder(1800);
        report.append("Titum's Full Optimizer - Diagnostics\n");
        report.append("Captured: ").append(Instant.now()).append('\n');
        report.append("Diagnostics enabled: ").append(TfoConfig.diagnosticsEnabled()).append("\n\n");
        report.append("[Client Tick]\n");
        appendTickMetrics(report, lastTickMillis(), averageTickMillis(), maxTickMillis(), sampleCount);
        report.append("\n[Integrated Server Tick]\n");
        appendTickMetrics(report, lastServerTickMillis(), averageServerTickMillis(),
                maxServerTickMillis(), serverSampleCount);
        report.append("\n[Sodium Chunk Builder]\n").append(sodiumBuilderSummary).append('\n');
        report.append("\n[Sodium Tasks]\n")
                .append(sodiumTasksSummary.isBlank() ? "No task metrics available" : sodiumTasksSummary).append('\n');
        report.append("\n[Sodium Status]\n").append(sodiumStatus).append('\n');
        report.append("\n[World Generation]\n");
        report.append("Active terrain fills: ").append(activeTerrainFills())
                .append(" | peak concurrent: ").append(peakActiveTerrainFills()).append('\n');
        report.append(worldgenTerrainSummary()).append('\n');
        report.append(worldgenDensitySummary()).append('\n');
        report.append(worldgenPlacementSummary()).append('\n');
        report.append("\n[Sodium Phase Timings]\n");
        report.append(sodiumPrepareSummary()).append('\n');
        report.append(sodiumSliceCopySummary()).append('\n');
        report.append(sodiumMeshSummary()).append('\n');
        report.append(sodiumResultProcessingSummary()).append('\n');
        TfoRuntimeDiagnostics.appendReport(report);
        return report.toString();
    }

    private static void appendTickMetrics(StringBuilder report, double last, double average,
                                          double max, long samples) {
        if (samples == 0L) {
            report.append("No new samples\n");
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
        CLIENT_TICK_WINDOW.reset();
        sampleCount = 0L;
        serverTickStartedAt = 0L;
        lastServerTickNanos = 0L;
        maxServerTickNanos = 0L;
        SERVER_TICK_WINDOW.reset();
        serverSampleCount = 0L;
        sodiumRefreshTicks = 0;
        sodiumBuilderSummary = "Diagnostics disabled";
        sodiumTasksSummary = "";
        sodiumStatus = "Enable diagnostics to collect metrics";
        PEAK_ACTIVE_TERRAIN_FILLS.set(ACTIVE_TERRAIN_FILLS.get());
        WORLDGEN_TERRAIN_FILL.reset();
        WORLDGEN_DENSITY_SAMPLE.reset();
        WORLDGEN_BLOCK_PLACEMENT.reset();
        SODIUM_PREPARE.reset();
        SODIUM_SLICE_COPY.reset();
        SODIUM_MESH.reset();
        SODIUM_RESULT_PROCESSING.reset();
        TfoRuntimeDiagnostics.reset();
        SODIUM_PREPARE_START.remove();
        SODIUM_SLICE_COPY_START.remove();
        SODIUM_MESH_START.remove();
        SODIUM_RESULT_START.remove();
    }

    /** Rolling average over the most recent 15 seconds, independent of enable duration. */
    private static final class RollingAverage {
        private static final long WINDOW_NANOS = 15_000_000_000L;
        private final java.util.ArrayDeque<Sample> samples = new java.util.ArrayDeque<>();
        private long totalNanos;

        synchronized void record(long nanos) {
            long now = System.nanoTime();
            samples.addLast(new Sample(now, nanos));
            totalNanos += nanos;
            prune(now);
        }

        synchronized double averageMillis() {
            prune(System.nanoTime());
            return samples.isEmpty() ? 0.0 : totalNanos / (double) samples.size() / 1_000_000.0;
        }

        synchronized void reset() {
            samples.clear();
            totalNanos = 0L;
        }

        private void prune(long now) {
            long cutoff = now - WINDOW_NANOS;
            while (!samples.isEmpty() && samples.peekFirst().timestampNanos < cutoff) {
                totalNanos -= samples.removeFirst().durationNanos;
            }
        }

        private record Sample(long timestampNanos, long durationNanos) {}
    }

    private static final class Metric {
        private static final int HISTOGRAM_BUCKETS = 1025;
        private final AtomicLong samples = new AtomicLong();
        private final AtomicLong totalNanos = new AtomicLong();
        private final AtomicLong maxNanos = new AtomicLong();
        private final AtomicLongArray histogram = new AtomicLongArray(HISTOGRAM_BUCKETS);

        private void record(long nanos) {
            if (nanos < 0L) return;
            samples.incrementAndGet();
            totalNanos.addAndGet(nanos);
            maxNanos.accumulateAndGet(nanos, Math::max);
            int bucket = (int) Math.min(HISTOGRAM_BUCKETS - 1L, nanos / 1_000_000L);
            histogram.incrementAndGet(bucket);
        }

        private double percentileMillis(double percentile, long count) {
            long target = Math.max(1L, (long) Math.ceil(count * percentile));
            long accumulated = 0L;
            for (int i = 0; i < HISTOGRAM_BUCKETS; i++) {
                accumulated += histogram.get(i);
                if (accumulated >= target) return i;
            }
            return maxNanos.get() / 1_000_000.0;
        }

        private String summary() {
            long count = samples.get();
            if (count == 0L) return "no new samples";
            double average = totalNanos.get() / (double) count / 1_000_000.0;
            double max = maxNanos.get() / 1_000_000.0;
            return String.format(Locale.ROOT,
                    "avg %.2f / max %.2f / p95 ~%.0f / p99 ~%.0f ms / n=%d",
                    average, max, percentileMillis(0.95, count), percentileMillis(0.99, count), count);
        }

        private void reset() {
            samples.set(0L);
            totalNanos.set(0L);
            maxNanos.set(0L);
            for (int i = 0; i < HISTOGRAM_BUCKETS; i++) histogram.set(i, 0L);
        }
    }
}
