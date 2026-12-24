package dev.titum.tfo.client;

import net.minecraft.client.Minecraft;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;

/**
 * Low-frequency runtime telemetry plus per-frame wall-clock timing.
 * Collection is opt-in and does not modify game state.
 */
public final class TfoRuntimeDiagnostics {
    private static final ThreadLocal<Long> FRAME_STARTED_AT = ThreadLocal.withInitial(() -> 0L);
    private static final Metric FRAME_TIME = new Metric();

    private static volatile long heapUsed;
    private static volatile long heapCommitted;
    private static volatile long heapMaximum;
    private static volatile int threadCount = -1;
    private static volatile int processorCount = Runtime.getRuntime().availableProcessors();
    private static volatile long gcCollections = -1L;
    private static volatile long gcTimeMillis = -1L;
    private static volatile double gpuUtilization = Double.NaN;
    private static volatile int fps;
    private static volatile String runtimeStatus = "Waiting for first sample";

    private TfoRuntimeDiagnostics() {}

    public static void beginFrame() {
        FRAME_STARTED_AT.set(TfoConfig.diagnosticsEnabled() ? System.nanoTime() : 0L);
    }

    public static void endFrame() {
        long startedAt = FRAME_STARTED_AT.get();
        FRAME_STARTED_AT.remove();
        if (startedAt != 0L && TfoConfig.diagnosticsEnabled()) {
            FRAME_TIME.record(System.nanoTime() - startedAt);
        }
    }

    /** Called once per second from the client tick, never once per frame. */
    public static void sampleRuntime() {
        if (!TfoConfig.diagnosticsEnabled()) return;

        Runtime runtime = Runtime.getRuntime();
        heapUsed = runtime.totalMemory() - runtime.freeMemory();
        heapCommitted = runtime.totalMemory();
        heapMaximum = runtime.maxMemory();
        processorCount = runtime.availableProcessors();

        try {
            ThreadMXBean threads = ManagementFactory.getThreadMXBean();
            threadCount = threads.getThreadCount();
        } catch (Throwable ignored) {
            threadCount = Thread.activeCount();
        }

        try {
            long count = 0L;
            long time = 0L;
            List<GarbageCollectorMXBean> collectors = ManagementFactory.getGarbageCollectorMXBeans();
            for (GarbageCollectorMXBean collector : collectors) {
                long c = collector.getCollectionCount();
                long t = collector.getCollectionTime();
                if (c >= 0L) count += c;
                if (t >= 0L) time += t;
            }
            gcCollections = count;
            gcTimeMillis = time;
        } catch (Throwable ignored) {
            gcCollections = -1L;
            gcTimeMillis = -1L;
        }

        try {
            Minecraft minecraft = Minecraft.getInstance();
            fps = minecraft.getFps();
            try {
                Method method = Minecraft.class.getMethod("getGpuUtilization");
                Object value = method.invoke(minecraft);
                if (value instanceof Number number) {
                    double gpu = number.doubleValue();
                    gpuUtilization = Double.isFinite(gpu) ? gpu : Double.NaN;
                }
            } catch (ReflectiveOperationException | LinkageError ignored) {
                gpuUtilization = Double.NaN;
            }
            runtimeStatus = "Runtime snapshot refreshed about once/sec";
        } catch (Throwable ignored) {
            runtimeStatus = "Some runtime counters are unavailable on this Java runtime";
        }
    }

    public static String frameSummary() {
        return "Frame time: " + FRAME_TIME.summary();
    }

    public static String runtimeSummary() {
        return String.format(Locale.ROOT,
                "Heap used %.0f / committed %.0f / max %.0f MiB | threads %d | processors %d",
                heapUsed / 1048576.0, heapCommitted / 1048576.0, heapMaximum / 1048576.0,
                threadCount, processorCount);
    }

    public static String gcSummary() {
        if (gcCollections < 0L || gcTimeMillis < 0L) return "GC counters unavailable";
        return "GC collections since launch: " + gcCollections + " | cumulative GC time: " + gcTimeMillis + " ms";
    }

    public static String gpuSummary() {
        if (!Double.isFinite(gpuUtilization)) return "GPU utilization: unavailable on this runtime/backend";
        return String.format(Locale.ROOT, "FPS %d | GPU utilization %.1f%%", fps, gpuUtilization * 100.0);
    }

    public static void appendReport(StringBuilder report) {
        report.append("\n[Frame / Render]\n");
        report.append("FPS snapshot: ").append(fps).append('\n');
        report.append(frameSummary()).append('\n');
        report.append("\n[Runtime / Memory]\n");
        report.append(runtimeSummary()).append('\n');
        report.append("Java: ").append(System.getProperty("java.version", "unknown"))
                .append(" | VM: ").append(System.getProperty("java.vm.name", "unknown")).append('\n');
        report.append("OS: ").append(System.getProperty("os.name", "unknown"))
                .append(" ").append(System.getProperty("os.arch", "unknown")).append('\n');
        report.append("\n[Garbage Collection]\n");
        report.append(gcSummary()).append('\n');
        report.append("\n[GPU]\n");
        report.append(gpuSummary()).append('\n');
        report.append("Runtime status: ").append(runtimeStatus).append('\n');
    }

    public static void reset() {
        FRAME_TIME.reset();
        FRAME_STARTED_AT.remove();
        heapUsed = 0L;
        heapCommitted = 0L;
        heapMaximum = 0L;
        threadCount = -1;
        gcCollections = -1L;
        gcTimeMillis = -1L;
        gpuUtilization = Double.NaN;
        fps = 0;
        runtimeStatus = "Diagnostics reset; waiting for next sample";
    }

    private static final class Metric {
        private static final int BUCKETS = 1025;
        private final AtomicLong samples = new AtomicLong();
        private final AtomicLong totalNanos = new AtomicLong();
        private final AtomicLong maxNanos = new AtomicLong();
        private final AtomicLongArray histogram = new AtomicLongArray(BUCKETS);

        private void record(long nanos) {
            if (nanos < 0L) return;
            samples.incrementAndGet();
            totalNanos.addAndGet(nanos);
            maxNanos.accumulateAndGet(nanos, Math::max);
            histogram.incrementAndGet((int) Math.min(BUCKETS - 1L, nanos / 1_000_000L));
        }

        private double percentile(double fraction, long count) {
            long target = Math.max(1L, (long) Math.ceil(count * fraction));
            long seen = 0L;
            for (int i = 0; i < BUCKETS; i++) {
                seen += histogram.get(i);
                if (seen >= target) return i;
            }
            return maxNanos.get() / 1_000_000.0;
        }

        private String summary() {
            long count = samples.get();
            if (count == 0L) return "no new samples";
            double average = totalNanos.get() / (double) count / 1_000_000.0;
            return String.format(Locale.ROOT, "avg %.2f / max %.2f / p95 ~%.0f / p99 ~%.0f ms / n=%d",
                    average, maxNanos.get() / 1_000_000.0,
                    percentile(0.95, count), percentile(0.99, count), count);
        }

        private void reset() {
            samples.set(0L);
            totalNanos.set(0L);
            maxNanos.set(0L);
            for (int i = 0; i < BUCKETS; i++) histogram.set(i, 0L);
        }
    }
}
