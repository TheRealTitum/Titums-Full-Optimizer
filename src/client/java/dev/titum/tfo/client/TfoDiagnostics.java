package dev.titum.tfo.client;

public final class TfoDiagnostics {
    private static long tickStartedAt;
    private static long lastTickNanos;
    private static long maxTickNanos;
    private static double averageTickNanos;
    private static long sampleCount;

    private TfoDiagnostics() {}

    public static void beginTick() {
        if (TfoConfig.diagnosticsEnabled()) {
            tickStartedAt = System.nanoTime();
        } else {
            tickStartedAt = 0L;
        }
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

    public static void reset() {
        tickStartedAt = 0L;
        lastTickNanos = 0L;
        maxTickNanos = 0L;
        averageTickNanos = 0.0;
        sampleCount = 0L;
    }
}
