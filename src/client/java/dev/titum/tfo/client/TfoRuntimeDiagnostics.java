package dev.titum.tfo.client;

import net.minecraft.client.Minecraft;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * Low-frequency runtime telemetry plus per-frame wall-clock timing.
 * Collection is opt-in and does not modify game state.
 */
public final class TfoRuntimeDiagnostics {
    private static volatile long previousFrameStartedAt;
    private static volatile long fpsWindowStartedAt;
    private static volatile int framesInWindow;
    private static volatile double measuredFps;
    private static volatile double gpuUtilization = Double.NaN;

    private TfoRuntimeDiagnostics() {}

    /** Called at renderFrame HEAD; measures real intervals between presented-frame attempts. */
    public static void beginFrame() {
        if (!TfoConfig.diagnosticsEnabled()) {
            previousFrameStartedAt = 0L;
            fpsWindowStartedAt = 0L;
            framesInWindow = 0;
            return;
        }
        long now = System.nanoTime();
        long previous = previousFrameStartedAt;
        previousFrameStartedAt = now;
        if (previous != 0L && now > previous) {
            framesInWindow++;
        }
        if (fpsWindowStartedAt == 0L) {
            fpsWindowStartedAt = now;
            framesInWindow = 0;
        } else {
            long elapsed = now - fpsWindowStartedAt;
            if (elapsed >= 1_000_000_000L) {
                measuredFps = framesInWindow * 1_000_000_000.0 / elapsed;
                fpsWindowStartedAt = now;
                framesInWindow = 0;
            }
        }
    }

    public static void endFrame() {
        // Intentionally empty: FPS is based on frame-to-frame intervals, not
        // the execution time of Minecraft.renderFrame().
    }

    /** Called once per second; only reads optional GPU telemetry. */
    public static void sampleRuntime() {
        if (!TfoConfig.diagnosticsEnabled()) return;
        try {
            Minecraft minecraft = Minecraft.getInstance();
            Method method = Minecraft.class.getMethod("getGpuUtilization");
            Object value = method.invoke(minecraft);
            if (value instanceof Number number) {
                double gpu = number.doubleValue();
                gpuUtilization = Double.isFinite(gpu) ? gpu : Double.NaN;
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            gpuUtilization = Double.NaN;
        }
    }

    public static String gpuSummary() {
        if (!Double.isFinite(gpuUtilization)) {
            return String.format(Locale.ROOT, "Measured FPS %.1f | GPU utilization unavailable", measuredFps);
        }
        return String.format(Locale.ROOT, "Measured FPS %.1f | GPU utilization %.1f%%", measuredFps, gpuUtilization * 100.0);
    }

    public static void reset() {
        previousFrameStartedAt = 0L;
        fpsWindowStartedAt = 0L;
        framesInWindow = 0;
        measuredFps = 0.0;
        gpuUtilization = Double.NaN;
    }
}
